package es.doca.ia;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;
final class Engine {
 static {System.loadLibrary("docia");}
 static native void release();
 static native void clearContext();
 static native boolean resident();
 static native int progress();
 boolean arenaHot,hasPrefix;
 int profile;
 boolean mtp,jinja;
 int hits,tries,mtpState,templateState,personaBudget,memoryBudget,docBudget,historyBudget;
 byte[] personaText={},memoryText={},docText={};
 int prepare(String path,int context,int threads){
  return infer(path.getBytes(StandardCharsets.UTF_8),new byte[0][],context,0,decodeThreads>0?decodeThreads:threads,0,batch,shift,0,reason,compact);
 }
 boolean hot,safe,compatible,stableGemma=true,retried;
 int preload(String path){
  return infer(path.getBytes(StandardCharsets.UTF_8),new byte[0][],0,0,1,0,128,true,0,0,false);
 }
 static native void cancel();
 static native void priority(boolean waiting);
 int decodeThreads,promptThreads,micro,actualPromptThreads,actualMicro,primeCap;
 boolean priming,memo,repack,noFlash,dot,blockShift;
 int actualDot;
 int actualDecode;
 long queuedUs,loadUs,tokenUs,contextUs,evalUs,sampleUs;
 int prefill(String path,String[] turns,int context,int reserved,int threads,int cap){
  priming=true;primeCap=cap;
  try{return run(path,turns,context,reserved,threads,0f);}
  finally{priming=false;}
 }
 static native void reset();
 private native int infer(byte[] path,byte[][] messages,int context,int limit,int threads,float temp,int batch,boolean shift,long session,int reason,boolean compact);
 int gpu,actualGpu; boolean fast,saved; byte[] disk={},projector={},media={};
 static native float[] embed(byte[] path, byte[] text);
 static native int count(byte[] text);
 int reason,family;boolean compact;
 long session,firstNs,lastNs;int reused;
 int batch=256,used,removed,generated;boolean shift=true;
 Runnable ready;
 private void usage(int tokens,int skipped){used=tokens;removed=skipped;if(ready!=null)ready.run();}
 private final Consumer<byte[]> sink;
 Engine(Consumer<byte[]> listener){sink=listener;}
 private void emit(byte[] bytes,int tokens){lastNs=System.nanoTime();if(generated==0)firstNs=lastNs;generated=tokens;sink.accept(bytes);}
 int run(String path,String[] turns,int context,int limit,int threads,float temp){
  byte[][] messages=new byte[turns.length][];
  for(int i=0;i<turns.length;i++)messages[i]=turns[i].getBytes(StandardCharsets.UTF_8);
  actualDecode=decodeThreads>0?decodeThreads:threads;
  loadUs=tokenUs=contextUs=evalUs=sampleUs=0;hot=arenaHot=false;
  saved=false;used=removed=generated=reused=0;firstNs=lastNs=0;return infer(path.getBytes(StandardCharsets.UTF_8),messages,context,limit,decodeThreads>0?decodeThreads:threads,temp,batch,shift,session,reason,compact);
 }
}
