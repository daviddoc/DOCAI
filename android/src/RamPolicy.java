package es.doca.ia;

/** MiB. The reserve is a target, never allocated by DOC.AI. */
final class RamPolicy {
 static final String[] NAMES={"Ahorro","Equilibrado","Alto rendimiento"};
 static final int[] TABS={1,3,5},MINUTES={1,3,10},RESERVE={1536,1024,768};
 static int profile(int tabs,int minutes,int reserve){
  for(int i=0;i<3;i++)if(TABS[i]==tabs&&MINUTES[i]==minutes&&RESERVE[i]==reserve)return i;
  return -1;
 }
 static int budget(int configured,boolean dynamic,long free,long threshold,boolean low,int reserve,long pending,boolean priority){
  if(!dynamic)return configured;
  long margin=free-Math.max(reserve,threshold)-Math.max(0,pending);
  if(low||margin<256||priority&&pending>0)return 1;
  return (int)Math.min(configured,1+margin/384);
 }
 static boolean defer(long free,long size,long threshold,int reserve,boolean low){
  return low||free<Math.max(threshold,reserve)+size+256;
 }
 static boolean eligible(boolean displayed,boolean loading,boolean generating,boolean pinned,boolean attached,boolean downloading){
  return !(displayed||loading||generating||pinned||attached||downloading);
 }
 static int interval(boolean events,boolean active,boolean foreground,boolean grace){
  if(grace)return 1500;
  if(events)return active?8000:30000;
  return active?2500:foreground?5000:6000;
 }
}
