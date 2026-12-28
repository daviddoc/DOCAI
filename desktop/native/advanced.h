#include "llama.h"
#pragma once
#include "gguf.h"
#include "jinja/parser.h"
#include "json.h"
#include <cstring>
using namespace std;
struct ModelTemplate {
 string source;
 unique_ptr<jinja::program> prog;
 string render(const char *tmpl,const llama_vocab *v,const vector<string>& msgs,int skip,int reason){
  if(!prog){
   jinja::lexer lex;
   auto tokens=lex.tokenize(tmpl);
   source=tokens.source;
   prog=make_unique<jinja::program>(jinja::parse_from_tokens(tokens));
  }
  jinja::context env(source);
  auto vars=common_json::object(), list=common_json::array();
  for(int i=0;i<(int)msgs.size();i++){
   if(i&&i<skip)continue;
   auto msg=common_json::object();
   msg["role"]=i==0?"system":i%2?"user":"assistant";
   msg["content"]=msgs[i];
   list.push_back(msg);
  }
  vars["messages"]=list;vars["add_generation_prompt"]=true;
  if(reason)vars["enable_thinking"]=reason==1;
  auto special=[&](llama_token id){return id==LLAMA_TOKEN_NULL?"":llama_vocab_get_text(v,id);};
  vars["bos_token"]=special(llama_vocab_bos(v));
  vars["eos_token"]=special(llama_vocab_eos(v));
  jinja::global_from_json(env,vars,0);
  jinja::runtime runtime(env);
  auto out=jinja::runtime::gather_string_parts(runtime.execute(*prog))->as_string().str();
  if(out.empty()||out.size()>2097152||out.find(msgs.back().substr(0,32))==string::npos)throw runtime_error("template");
  return out;
 }
};
inline bool integratedHead(const string &path){
 unique_ptr<gguf_context,decltype(&gguf_free)> g(gguf_init_from_file(path.c_str(),{true,nullptr}),gguf_free);
 if(!g)return false;
 auto idx=gguf_find_key(g.get(),"general.architecture");
 if(idx<0||gguf_get_kv_type(g.get(),idx)!=GGUF_TYPE_STRING||strcmp(gguf_get_val_str(g.get(),idx),"qwen35"))return false;
 for(int64_t i=0;i<gguf_get_n_tensors(g.get());i++){
  string name=gguf_get_tensor_name(g.get(),i);
  auto off=name.find("nextn.eh_proj.weight");
  if(off==string::npos)continue;
  auto base=name.substr(0,off);
  for(auto suffix:{"nextn.hnorm.weight","nextn.enorm.weight","attn_norm.weight","ffn_up.weight"})
   if(gguf_find_tensor(g.get(),(base+suffix).c_str())<0)return false;
  return true;
 }
 return false;
}
struct Lookahead {
 unique_ptr<llama_context,decltype(&llama_free)> draft{nullptr,llama_free};
 unique_ptr<llama_batch_ext,decltype(&llama_batch_ext_free)> b{nullptr,llama_batch_ext_free};
 vector<float> state;
 bool init(llama_model* m,llama_context *target,llama_context_params cp){
  if(!llama_n_rs_seq(target))return false;
  cp.ctx_other=target;cp.ctx_type=LLAMA_CONTEXT_TYPE_MTP;cp.n_rs_seq=0;
  draft.reset(llama_init_from_model(m,cp));if(!draft)return false;
  llama_set_embeddings_nextn(target,true,false);
  llama_set_embeddings_nextn(draft.get(),true,true);
  b.reset(llama_batch_ext_init(draft.get()));
  state.assign(llama_model_n_embd_out(m),0.f);
  return !!b;
 }
 bool feed(const llama_token *tokens,int pos,int count,const float *hidden,bool predict){
  llama_batch_ext_clear(b.get());
  for(int i=0;i<count;i++){
   int idx=llama_batch_ext_add_token(b.get(),0,tokens[i]);llama_pos p=pos+i;
   const float *prev=i?hidden+(i-1)*state.size():state.data();
   if(idx<0||!llama_batch_ext_set_pos(b.get(),idx,&p)||!llama_batch_ext_set_embd_state(b.get(),idx,{prev,1,state.size()})||
      !llama_batch_ext_set_output_logits(b.get(),idx,predict&&i==count-1))return false;
  }
  return llama_process(draft.get(),LLAMA_PROCESS_TYPE_DECODE,b.get())==0;
 }
 bool ingest(llama_context *target,const llama_token *tokens,int pos,int count){
  auto h=llama_get_embeddings_nextn(target);
  if(!h||!feed(tokens,pos,count,h,false))return false;
  copy_n(h+(count-1)*state.size(),state.size(),state.begin());return true;
 }
 llama_token pending=LLAMA_TOKEN_NULL;
 bool accepted=false;
 int tries=0,hits=0;
 bool verify(llama_context *target,llama_sampler *sam,llama_token token,int pos,int vocab){
  if(!feed(&token,pos,1,nullptr,true))return false;
  auto logits=llama_get_logits_ith(draft.get(),-1);if(!logits)return false;
  llama_token guess=max_element(logits,logits+vocab)-logits;
  llama_token pair[]={token,guess};int8_t flags[]={1,1};
  auto batch=llama_batch_get_one(pair,2);batch.logits=flags;
  if(llama_decode(target,batch))return false;
  auto h=llama_get_embeddings_nextn(target);if(!h)return false;
  copy_n(h,state.size(),state.begin());
  pending=llama_sampler_sample(sam,target,0);tries++;
  accepted=pending==guess;
  if(!accepted)return llama_memory_seq_rm(llama_get_memory(target),0,pos+1,-1);
  hits++;
  if(!feed(&guess,pos+1,1,nullptr,false))return false;
  copy_n(h+state.size(),state.size(),state.begin());return true;
 }
};
