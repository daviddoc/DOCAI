#include "llama.h"
#include "loop.h"
#include "advanced.h"
#include "mtmd-helper.h"
#include <chrono>
#include <fstream>
#include <sched.h>
#include <sys/stat.h>
#include <cmath>
#include <cstdio>
#include <jni.h>
#include <atomic>
#include <memory>
#include <string>
#include <vector>
#include <algorithm>
#include <mutex>
#if defined(__ANDROID__) && defined(__aarch64__)
extern "C" int docai_dot_select(int);
#else
static int docai_dot_select(int){return 0;}
#endif
using namespace std;
namespace {
atomic<bool> stopped{false},yieldPrime{false};
bool packed=false;
struct Counts {
 // Exact matches only. Bounded and discarded together with the model.
 vector<pair<string,int>> entries;
 size_t cursor=0;
 int count(const llama_vocab *v,const string &text,bool allow){
  if(text.empty())return 0;
  bool save=allow&&text.size()<=4096;
  if(save)for(auto &entry:entries)if(entry.first==text)return entry.second;
  int n=abs(llama_tokenize(v,text.data(),text.size(),nullptr,0,false,true));
  if(save){
   if(entries.size()<64)entries.emplace_back(text,n);
   else entries[cursor++%64]={text,n};
  }
  return n;
 }
} counts;
mutex serial;
once_flag init;
llama_model * model=nullptr;
string loaded;
int layers=0,requested=0;bool askedHead=false,hasHead=false;
ggml_backend_dev_t cpuOnly[]={nullptr};
struct Affinity {
 cpu_set_t saved;
 bool changed=false;
 Affinity(bool enable,int threads){
#ifdef __ANDROID__
  if(!enable||sched_getaffinity(0,sizeof(saved),&saved))return;
  vector<pair<int,int>> ranked;
  for(int i=0;i<CPU_SETSIZE;i++)if(CPU_ISSET(i,&saved)){
   ifstream f("/sys/devices/system/cpu/cpu"+to_string(i)+"/cpufreq/cpuinfo_max_freq");
   int freq=0;if(!(f>>freq))return;ranked.emplace_back(freq,i);
  }
  if((int)ranked.size()<=threads||threads<1)return;
  sort(ranked.rbegin(),ranked.rend());
  if(ranked.front().first==ranked.back().first)return;
  cpu_set_t selected;CPU_ZERO(&selected);
  int minFreq=ranked[threads-1].first;
  for(auto p:ranked)if(p.first>=minFreq)CPU_SET(p.second,&selected);
  changed=sched_setaffinity(0,sizeof(selected),&selected)==0;
#endif
 }
 ~Affinity(){if(changed)sched_setaffinity(0,sizeof(saved),&saved);}
};
struct Session {
 unique_ptr<llama_context,decltype(&llama_free)> ctx{nullptr,llama_free};
 vector<llama_token> ids;
 bool compatible=false,compact=false,fast=false,dot=false;ggml_type actual=GGML_TYPE_F16;
 int window=0,threads=0,batch=0,promptThreads=0,micro=0,attention=0;
 int64_t key=0;
 void clear(){ctx.reset();ids.clear();}
};
Session cache;
// Cache only completed runs. Never reuse memory from a failed or aborted decode.
struct Guard {
 bool keep=false;
 ~Guard(){if(!keep)cache.clear();}
};
void unload(){counts=Counts{};cache.clear();if(model)llama_model_free(model);model=nullptr;loaded.clear();}
string readBytes(JNIEnv* e,jbyteArray a){
 string s(e->GetArrayLength(a),' ');
 e->GetByteArrayRegion(a,0,s.size(),reinterpret_cast<jbyte*>(s.data()));
 return s;
}
bool aborting(void*){return stopped.load();}
atomic<int> progress{-1};
struct ResetProgress { ~ResetProgress(){progress=-1;} };
bool loading(float part,void* report){
 if(report)progress=int(100*part);
 return !stopped.load();
}
}
#define API extern "C" JNIEXPORT
API jint JNICALL Java_es_doca_ia_Engine_progress(JNIEnv*,jclass){return progress.load();}
API void JNICALL Java_es_doca_ia_Engine_priority(JNIEnv*,jclass,jboolean value){yieldPrime=value;}
API void JNICALL Java_es_doca_ia_Engine_reset(JNIEnv*,jclass){stopped=false;}
API void JNICALL Java_es_doca_ia_Engine_cancel(JNIEnv*,jclass){stopped=true;}
API void JNICALL Java_es_doca_ia_Engine_release(JNIEnv*,jclass){lock_guard<mutex> lock(serial);unload();}
API void JNICALL Java_es_doca_ia_Engine_clearContext(JNIEnv*,jclass){lock_guard<mutex> lock(serial);cache.clear();}
API jboolean JNICALL Java_es_doca_ia_Engine_resident(JNIEnv*,jclass){lock_guard<mutex> lock(serial);return model!=nullptr;}
API jint JNICALL Java_es_doca_ia_Engine_count(JNIEnv* e,jclass,jbyteArray text) try {
 lock_guard<mutex> lock(serial);if(!model)return -1;
 auto str=readBytes(e,text);
 return -llama_tokenize(llama_model_get_vocab(model),str.data(),str.size(),nullptr,0,false,false);
}catch(...){return -1;}
API jfloatArray JNICALL Java_es_doca_ia_Engine_embed(JNIEnv* e,jclass,jbyteArray file,jbyteArray text) try {
 lock_guard<mutex> lock(serial);call_once(init,[]{llama_backend_init();});
 if(stopped)return nullptr;
 static unique_ptr<llama_model,decltype(&llama_model_free)> enc(nullptr,llama_model_free);
 static string current;
 auto path=readBytes(e,file);if(path.empty()){enc.reset();current.clear();return nullptr;}
 if(!enc||current!=path){
  auto p=llama_model_default_params();p.n_gpu_layers=0;p.devices=cpuOnly;p.progress_callback=loading;
  enc.reset();enc.reset(llama_model_load_from_file(path.c_str(),p));current=path;
 }
 char arch[128]={};if(enc)llama_model_meta_val_str(enc.get(),"general.architecture",arch,sizeof(arch));
 if(!enc||string(arch).find("bert")==string::npos){enc.reset();return nullptr;}
 auto str=readBytes(e,text);
 vector<llama_token> ids(8192);
 int n=llama_tokenize(llama_model_get_vocab(enc.get()),str.data(),str.size(),ids.data(),ids.size(),true,false);
 if(n<1)return nullptr;
 auto cp=llama_context_default_params();cp.n_ctx=cp.n_batch=cp.n_ubatch=min(512,llama_model_n_ctx_train(enc.get()));
 cp.n_threads=cp.n_threads_batch=3;cp.embeddings=true;cp.pooling_type=LLAMA_POOLING_TYPE_MEAN;cp.abort_callback=aborting;
 unique_ptr<llama_context,decltype(&llama_free)> c(llama_init_from_model(enc.get(),cp),llama_free);
 if(!c||llama_encode(c.get(),llama_batch_get_one(ids.data(),min(n,(int)cp.n_ctx))))return nullptr;
 float *v=llama_get_embeddings_seq(c.get(),0);if(!v)return nullptr;
 int d=llama_model_n_embd_out(enc.get());auto a=e->NewFloatArray(d);if(a)e->SetFloatArrayRegion(a,0,d,v);return a;
}catch(...){return nullptr;}
API jint JNICALL Java_es_doca_ia_Engine_infer(JNIEnv* e,jobject self,jbyteArray file,jobjectArray input,jint context,jint limit,jint threads,jfloat temp,jint batch,jboolean shift,jlong session,jint reason,jboolean compact) try {
 lock_guard<mutex> lock(serial);
 call_once(init,[]{llama_backend_init();});
 if(stopped)return -9;
 ResetProgress resetProgress;
 auto cls=e->GetObjectClass(self);
 auto checkpoint=chrono::steady_clock::now();
 auto lap=[&](const char *name){
  auto now=chrono::steady_clock::now();
  auto us=chrono::duration_cast<chrono::microseconds>(now-checkpoint).count();
  e->SetLongField(self,e->GetFieldID(cls,name,"J"),us);
  checkpoint=now;
 };
 auto bytes=[&](const char* name){return readBytes(e,(jbyteArray)e->GetObjectField(self,e->GetFieldID(cls,name,"[B")));};
 bool safe=e->GetBooleanField(self,e->GetFieldID(cls,"safe","Z"));
 int gpu=safe?0:e->GetIntField(self,e->GetFieldID(cls,"gpu","I"));
 bool fast=!safe&&e->GetBooleanField(self,e->GetFieldID(cls,"fast","Z"));
 Affinity pin(fast,threads);
 string disk=bytes("disk"),proj=bytes("projector"),media=bytes("media");
 bool vision=!media.empty();
 auto path=readBytes(e,file);
 int n=e->GetArrayLength(input);
 if(batch<32||batch>512)return -4;
 if(n&&(n<2||n%2||context<512||limit<=0||limit>=context))return -4;
 auto flag=[&](const char*k){return bool(e->GetBooleanField(self,e->GetFieldID(cls,k,"Z")));};
 auto integer=[&](const char*k){return e->GetIntField(self,e->GetFieldID(cls,k,"I"));};
 auto put=[&](const char*k,int v){e->SetIntField(self,e->GetFieldID(cls,k,"I"),v);};
 bool prime=flag("priming");
 if(prime&&(yieldPrime||!n||!session||vision||!disk.empty()||flag("mtp")))return 0;
 int pt=integer("promptThreads");
 if(pt<1||pt>16)pt=threads;
 bool pack=flag("repack")&&!safe&&!gpu;
 bool head=flag("mtp")&&!gpu;
 bool autoSafe=flag("stableGemma");
 if(pack&&autoSafe&&path==loaded&&model){
  char name[96]={};llama_model_meta_val_str(model,"general.architecture",name,sizeof(name));
  if(string(name)=="gemma4")pack=false;
 }
 bool hot=path==loaded&&model&&gpu==requested&&head==askedHead&&packed==pack;
 e->SetBooleanField(self,e->GetFieldID(cls,"hot","Z"),hot);
 if(!hot){
  unload();
  auto p=llama_model_default_params();p.progress_callback=loading;p.progress_callback_user_data=&progress;
  packed=p.use_extra_bufts=pack;
  hasHead=p.load_mtp=head&&integratedHead(path);askedHead=head;
  layers=gpu>0&&llama_supports_gpu_offload()?gpu:0;p.n_gpu_layers=layers;if(!layers)p.devices=cpuOnly;
  model=llama_model_load_from_file(path.c_str(),p);
  if(!model&&layers&&!stopped){layers=p.n_gpu_layers=0;p.devices=cpuOnly;model=llama_model_load_from_file(path.c_str(),p);}
  if(!model)return stopped?-9:-1;
  if(autoSafe&&pack){
   char name[96]={};llama_model_meta_val_str(model,"general.architecture",name,sizeof(name));
   if(string(name)=="gemma4"){
    llama_model_free(model);model=nullptr;pack=packed=p.use_extra_bufts=false;
    model=llama_model_load_from_file(path.c_str(),p);
    if(!model)return stopped?-9:-1;
   }
  }
  loaded=path;requested=gpu;
 }
 if(!llama_model_has_decoder(model)||llama_model_has_encoder(model)){unload();return -1;}
 progress=-1;
 lap("loadUs");
 if(n==0&&!context)return 0;
 if(prime&&(yieldPrime||llama_model_is_recurrent(model)||llama_model_is_hybrid(model)||!cache.ids.empty()))return 0;
 if(context<512||threads<1)return -4;
 if(llama_model_n_ctx_train(model)>0&&context>llama_model_n_ctx_train(model))return -7;
 auto vocab=llama_model_get_vocab(model);
 vector<string> values;
 for(int i=0;i<n;++i){
  auto a=(jbyteArray)e->GetObjectArrayElement(input,i);
  values.push_back(readBytes(e,a));e->DeleteLocalRef(a);
 }
 const char * tmpl=llama_model_chat_template(model,nullptr);
 char architecture[96]={};
 llama_model_meta_val_str(model,"general.architecture",architecture,sizeof(architecture));
 string arch=architecture;
 bool speculate=hasHead&&!vision&&llama_model_n_layer_nextn(model)==1&&session>0;
 put("mtpState",flag("mtp")?1:0);
 const bool gem4=arch=="gemma4";
 const bool compatible=safe||(gem4&&gpu==0&&e->GetBooleanField(self,e->GetFieldID(cls,"stableGemma","Z")));
 bool dot=docai_dot_select(flag("dot")&&!compatible&&!layers);
 put("actualDot",dot);
 if(compatible)compact=false;
 e->SetBooleanField(self,e->GetFieldID(cls,"compatible","Z"),compatible);
 const bool q3=(arch=="qwen3"||arch=="qwen3moe")&&tmpl&&string(tmpl).find("enable_thinking")!=string::npos;
 e->SetIntField(self,e->GetFieldID(cls,"actualGpu","I"),layers);
 unique_ptr<mtmd_context,decltype(&mtmd_free)> mm(nullptr,mtmd_free);
 unique_ptr<mtmd_bitmap,decltype(&mtmd_bitmap_free)> bitmap(nullptr,mtmd_bitmap_free);
 unique_ptr<mtmd_input_chunks,decltype(&mtmd_input_chunks_free)> chunks(nullptr,mtmd_input_chunks_free);
 if(vision){
  cache.clear();if(proj.empty())return -11;
  auto mp=mtmd_context_params_default();mp.use_gpu=false;mp.n_threads=threads;mp.warmup=false;
  mm.reset(mtmd_init_from_file(proj.c_str(),model,mp));if(!mm||!mtmd_support_vision(mm.get()))return -11;
  auto w=mtmd_helper_bitmap_init_from_buf(mm.get(),(const unsigned char*)media.data(),media.size(),false,mtmd_helper_init_opt_default());
  bitmap.reset(w.bitmap);if(!bitmap)return -11;
  values.back()=string(mtmd_default_marker())+"\n"+values.back();
 }
 e->SetIntField(self,e->GetFieldID(cls,"family","I"),gem4?4:q3?3:0);
 ModelTemplate renderer;
 bool useJinja=flag("jinja")&&tmpl&&*tmpl&&!vision;
 put("templateState",flag("jinja")?1:0);
 int maxHistory=integer("historyBudget");
 bool memo=flag("memo");
 if(!memo&&!counts.entries.empty())counts=Counts{};
 auto tokens=[&](const string& text){return counts.count(vocab,text,memo);};
 if(n&&integer("personaBudget")>0){
  if(tokens(bytes("personaText"))>integer("personaBudget"))return -21;
  if(tokens(bytes("memoryText"))>integer("memoryBudget"))return -22;
  if(tokens(bytes("docText"))>integer("docBudget"))return -23;
 }
 auto encode=[&](int omit,vector<llama_token>& out)->int{
  if(stopped)return -9;
  int skip=1+2*omit;
  string prompt;
  if(useJinja){
   try{prompt=renderer.render(tmpl,vocab,values,skip,reason);put("templateState",2);}
   catch(...){useJinja=false;put("templateState",1);}
  }
  if(!prompt.empty()){}else if(gem4){
   prompt="<|turn>system\n";
   if(reason==1)prompt+="<|think|>\n";
   prompt+=values[0]+"<turn|>\n";
   for(int i=skip;i<n;i++)prompt+=(i%2?"<|turn>user\n":"<|turn>model\n")+values[i]+"<turn|>\n";
   prompt+="<|turn>model\n";
  }else{
   vector<llama_chat_message> chat={{"system",values[0].c_str()}};
   for(int i=skip;i<n;i++)chat.push_back({i%2?"user":"assistant",values[i].c_str()});
   vector<char> buf(4096);
   int size=llama_chat_apply_template(tmpl,chat.data(),chat.size(),true,buf.data(),buf.size());
   if(size<0)return -5;
   if(size>=(int)buf.size()){
    buf.resize(size+1);
    size=llama_chat_apply_template(tmpl,chat.data(),chat.size(),true,buf.data(),buf.size());
    if(size<0||size>=(int)buf.size())return -5;
   }
   prompt.assign(buf.data(),size);
   if(q3&&reason==2)prompt+="<think>\n\n</think>\n\n";
  }
  bool bos=true;
  auto bid=llama_vocab_bos(vocab);
  if(bid!=LLAMA_TOKEN_NULL){
   auto b=llama_vocab_get_text(vocab,bid);
   if(b&&prompt.find(b)==0)bos=false;
  }
  if(vision){
   chunks.reset(mtmd_input_chunks_init());
   mtmd_input_text text{prompt.c_str(),prompt.size(),bos,true};const mtmd_bitmap *b=bitmap.get();
   if(mtmd_tokenize(mm.get(),chunks.get(),&text,&b,1))return -11;
   int size=mtmd_helper_get_n_tokens(chunks.get());return size>context-limit?-4:size;
  }
  out.resize(context-limit);
  int count=llama_tokenize(vocab,prompt.data(),prompt.size(),out.data(),out.size(),bos,true);
  if(count<0)return -4;
  if(!count)return -5;
  out.resize(count);
  return count;
 };
 vector<llama_token> ids;
 int skipped=0,total=n?(n-2)/2:0;
 if(maxHistory>0&&total){
  int used=0;
  for(int j=n-3;j>=1;j-=2){
   used+=tokens(values[j])+tokens(values[j+1]);
   if(used>maxHistory){skipped=(j+1)/2;break;}
  }
  if(skipped&&!shift)return -24;
 }
 int count=n?encode(skipped,ids):0;
 if(count==-4&&shift&&total){
  // Only test logarithmically many suffixes; retain complete user/assistant pairs.
  int low=skipped+1;skipped=total;
  count=encode(total,ids);
  if(count<0)return count;
  int lo=low,hi=total;
  while(lo<hi){
   int mid=lo+(hi-lo)/2;
   vector<llama_token> candidate;
   int size=encode(mid,candidate);
   if(size==-4){lo=mid+1;continue;}
   if(size<0)return size;
   hi=mid;skipped=mid;ids.swap(candidate);count=size;
  }
 }
 if(count<0)return count;
 if(skipped&&shift&&!vision&&flag("blockShift")&&skipped+1<total){
  // Leave two spare turns, without evicting the latest complete exchange.
  int block=min(total-1,skipped+2);
  vector<llama_token> shorter;
  int len=encode(block,shorter);
  if(len>0&&len<count){ids.swap(shorter);count=len;skipped=block;}
 }
 if(vision&&skipped){count=encode(skipped,ids);if(count<0)return count;}
 if(prime){
  if(yieldPrime)return 0;
  size_t cap=max(0,min(integer("primeCap"),context-limit));
  if(!cap)return 0;
  if(ids.size()>cap)ids.resize(cap);
  count=(int)ids.size();
 }
 lap("tokenUs");
 if(n)e->CallVoidMethod(self,e->GetMethodID(cls,"usage","(II)V"),count,skipped);
 if(e->ExceptionCheck())return -3;
 auto cp=llama_context_default_params();
 cp.n_ctx=context;cp.n_batch=batch;int micro=integer("micro");
 if(micro!=32&&micro!=64&&micro!=128&&micro!=256)micro=128;
 cp.n_ubatch=min(micro,batch);cp.n_threads=threads;cp.n_threads_batch=pt;
 cp.abort_callback=aborting;
 if(hasHead)cp.n_rs_seq=2;
 cp.flash_attn_type=(compatible||flag("noFlash"))?LLAMA_FLASH_ATTN_TYPE_DISABLED:LLAMA_FLASH_ATTN_TYPE_AUTO;
 if(!layers){cp.offload_kqv=false;cp.op_offload=false;}
 if(compatible){cp.type_k=cp.type_v=GGML_TYPE_F16;cp.n_ubatch=std::min(cp.n_ubatch,64u);}
 if(compact)cp.type_k=GGML_TYPE_Q8_0;
 Guard guard;
 const bool canCache=!vision&&session>0&&!llama_model_is_recurrent(model)&&!llama_model_is_hybrid(model);
 size_t reused=0;
 const bool fits=cache.ctx&&compatible==cache.compatible&&dot==cache.dot&&fast==cache.fast&&compact==cache.compact&&context==cache.window&&threads==cache.threads&&batch==cache.batch&&pt==cache.promptThreads&&int(cp.n_ubatch)==cache.micro&&int(cp.flash_attn_type)==cache.attention;
 // Opening another compatible chat must not destroy the live prefix until it actually sends.
 if(!n&&fits){
  e->SetBooleanField(self,e->GetFieldID(cls,"hasPrefix","Z"),!cache.ids.empty());
  e->SetBooleanField(self,e->GetFieldID(cls,"arenaHot","Z"),true);
  guard.keep=true;return 0;
 }
 const bool reuseArena=fits&&!vision&&llama_get_memory(cache.ctx.get())!=nullptr;
 e->SetBooleanField(self,e->GetFieldID(cls,"arenaHot","Z"),reuseArena);
 if(canCache&&reuseArena&&cache.key==session){
  auto mem=llama_get_memory(cache.ctx.get());
  while(reused+1<ids.size()&&reused<cache.ids.size()&&cache.ids[reused]==ids[reused])++reused;
  if(!mem||!reused||llama_memory_seq_pos_max(mem,0)!=(int)cache.ids.size()-1||
     (reused<cache.ids.size()&&(llama_memory_seq_pos_min(mem,0)>0||!llama_memory_seq_rm(mem,0,reused,-1))))reused=0;
 }
 auto &ctx=cache.ctx;
 if(reuseArena){
  cp.type_k=cache.actual;
  if(!reused&&!cache.ids.empty()){
   llama_memory_clear(llama_get_memory(ctx.get()),true);
   cache.ids.clear();
  }
 }else{
  cache.clear();
  ctx.reset(llama_init_from_model(model,cp));
  if(!ctx&&compact){cp.type_k=GGML_TYPE_F16;ctx.reset(llama_init_from_model(model,cp));}
  if(!ctx)return -2;
 }
 cache.compatible=compatible;cache.compact=compact;cache.fast=fast;cache.actual=cp.type_k;
 cache.dot=dot;cache.micro=cp.n_ubatch;cache.promptThreads=pt;cache.attention=cp.flash_attn_type;
 put("actualPromptThreads",pt);put("actualMicro",cp.n_ubatch);
 cache.key=session;cache.threads=threads;cache.window=context;cache.batch=batch;
 if(!n){guard.keep=true;return 0;}
 Lookahead proposal;
 if(speculate){
  if(!proposal.init(model,ctx.get(),cp))return -25;
  put("mtpState",2);
 }
 if(canCache&&!disk.empty()){
  struct stat st{};
  if(dot)disk+=".dot";
  if(pack)disk+=".packed";
  if(flag("noFlash"))disk+=".standard";
  disk+=(compatible?".safe.":".normal.")+to_string(cp.type_k);
  if(!reused&&!stat(disk.c_str(),&st)){
   vector<llama_token> prior(context);size_t got=0;
   if(llama_state_seq_load_file(ctx.get(),disk.c_str(),0,prior.data(),prior.size(),&got)&&got<=prior.size()){
    while(reused+1<ids.size()&&reused<got&&prior[reused]==ids[reused])++reused;
    auto mem=llama_get_memory(ctx.get());
    if(!mem||!got||llama_memory_seq_pos_max(mem,0)!=(int)got-1||
       (reused<got&&(llama_memory_seq_pos_min(mem,0)>0||!llama_memory_seq_rm(mem,0,reused,-1))))reused=0;
   }
   if(!reused)llama_memory_clear(llama_get_memory(ctx.get()),true);
  }
 }
 lap("contextUs");
 if(vision){
  llama_pos pos=0;
  if(mtmd_helper_eval_chunks(mm.get(),ctx.get(),chunks.get(),0,0,batch,true,&pos))return stopped?-9:-11;
  chunks.reset();bitmap.reset();mm.reset();
 }
 e->SetIntField(self,e->GetFieldID(e->GetObjectClass(self),"reused","I"),(jint)reused);
 int stride=prime?min(batch,64):batch;
 for(size_t i=reused;i<ids.size();i+=stride){
  if(prime&&yieldPrime){ids.resize(i);break;}
  if(stopped)return -9;
  progress=1000+int(i*100/ids.size());
  int len=min<size_t>(stride,ids.size()-i);
  if(llama_decode(ctx.get(),llama_batch_get_one(ids.data()+i,len))!=0)return stopped?-9:-3;
  if(speculate&&!proposal.ingest(ctx.get(),ids.data()+i,i,len))return stopped?-9:-25;
 }
 progress=-1;
 llama_synchronize(ctx.get());
 lap("evalUs");
 cache.ids=std::move(ids);
 if(prime){
  // No sampling, no output, no disk writes. Commit only fully decoded blocks.
  guard.keep=canCache;
  return (int)cache.ids.size();
 }
 unique_ptr<llama_sampler,decltype(&llama_sampler_free)> sam(llama_sampler_chain_init(llama_sampler_chain_default_params()),llama_sampler_free);
 LoopGuard repetition;
 const int profile=e->GetIntField(self,e->GetFieldID(cls,"profile","I"));
 if(temp>0){
  llama_sampler_chain_add(sam.get(),llama_sampler_init_penalties(llama_vocab_n_tokens(vocab),profile==1?128:64,profile==1?1.10f:profile==2?1.02f:1.05f,0.0f,0.0f));
  llama_sampler_chain_add(sam.get(),llama_sampler_init_top_k(profile==1?24:profile==2?64:40));
  llama_sampler_chain_add(sam.get(),llama_sampler_init_top_p(profile==1?0.85f:profile==2?0.95f:0.9f,1));
  if(profile==1)llama_sampler_chain_add(sam.get(),llama_sampler_init_min_p(0.05f,1));
  llama_sampler_chain_add(sam.get(),llama_sampler_init_temp(temp));
  llama_sampler_chain_add(sam.get(),llama_sampler_init_dist(LLAMA_DEFAULT_SEED));
 }else llama_sampler_chain_add(sam.get(),llama_sampler_init_greedy());
 auto emit=e->GetMethodID(cls,"emit","([BI)V");
 vector<char> b(256);string pending;
 auto last=chrono::steady_clock::now();
 auto flush=[&](int count){
  if(pending.empty())return true;
  auto arr=e->NewByteArray(pending.size());if(!arr)return false;
  e->SetByteArrayRegion(arr,0,pending.size(),reinterpret_cast<jbyte*>(pending.data()));
  e->CallVoidMethod(self,emit,arr,count);e->DeleteLocalRef(arr);pending.clear();last=chrono::steady_clock::now();
  return !e->ExceptionCheck();
 };
 auto finish=[&](int count){
  put("tries",proposal.tries);put("hits",proposal.hits);
  if(!flush(count))return -3;
  guard.keep=canCache;
  if(canCache&&!disk.empty()&&!stopped){
   string tmp=disk+".tmp";
   if(llama_state_seq_save_file(ctx.get(),tmp.c_str(),0,cache.ids.data(),cache.ids.size())&&rename(tmp.c_str(),disk.c_str())==0)e->SetBooleanField(self,e->GetFieldID(cls,"saved","Z"),true);
   remove(tmp.c_str());
  }
  return count;
 };
 for(int i=0;i<limit;++i){
  if(stopped){
   // Between decoded tokens only. A failed llama_decode still invalidates the arena.
   if(!speculate&&canCache&&llama_get_memory(ctx.get())&&
      llama_memory_seq_pos_max(llama_get_memory(ctx.get()),0)==(int)cache.ids.size()-1)guard.keep=true;
   flush(i);return -9;
  }
  if(proposal.pending==LLAMA_TOKEN_NULL&&(i==0||i%16==0)){
   auto logits=llama_get_logits_ith(ctx.get(),-1);if(!logits)return -12;
   bool valid=false;
   for(int j=0;j<llama_vocab_n_tokens(vocab);j++){
    if(std::isnan(logits[j])||logits[j]==INFINITY)return -12;
    valid|=std::isfinite(logits[j]);
   }
   if(!valid)return -12;
  }
  bool decoded=proposal.accepted;
  auto token=proposal.pending==LLAMA_TOKEN_NULL?llama_sampler_sample(sam.get(),ctx.get(),-1):proposal.pending;
  proposal.pending=LLAMA_TOKEN_NULL;proposal.accepted=false;
  if(i==0)lap("sampleUs");
  if(llama_vocab_is_eog(vocab,token))return finish(i);
  int len=llama_token_to_piece(vocab,token,b.data(),b.size(),0,true);
  if(len<0){b.resize(-len);len=llama_token_to_piece(vocab,token,b.data(),b.size(),0,true);}
  if(len<0)return -3;
  if(repetition.push(b.data(),len))return -13;
  pending.append(b.data(),len);
  if((i==0||pending.size()>=256||chrono::steady_clock::now()-last>=chrono::milliseconds(55))&&!flush(i+1))return -3;
  if(i+1<limit){
   if(!decoded&&speculate&&i+2<limit){
    if(!proposal.verify(ctx.get(),sam.get(),token,cache.ids.size(),llama_vocab_n_tokens(vocab)))return stopped?-9:-25;
   }else if(!decoded&&llama_decode(ctx.get(),llama_batch_get_one(&token,1)))return stopped?-9:-3;
   cache.ids.push_back(token);
  }
 }
 return finish(limit);
}catch(...){return -6;}
