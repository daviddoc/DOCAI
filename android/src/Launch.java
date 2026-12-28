package es.doca.ia;

final class Launch {
 static final int OPEN=0,FAV=1,ALL=2,LAST=3,SITE=4,LOCAL=5,PROMPTS=6,HISTORY=7;
 static final String[] names={"Abiertas","Favoritas","Todas las IA","Última IA abierta","Una IA concreta","Agentes locales","Biblioteca de prompts","Historial"};
 static int resolve(int mode,int count,boolean available){
  if(mode<0||mode>=names.length||mode==LAST&&count==0||mode==SITE&&!available)return FAV;
  return mode;
 }
 // Use the drawer order, independent of recent WebView usage and cache eviction.
 static int cycle(int size,int active,int step){
  if(size<2)return -1;
  if(active<0||active>=size)return step<0?size-1:0;
  return Math.floorMod(active+step,size);
 }
 static int last(int size,int index){return size==0?-1:Math.max(0,Math.min(index,size-1));}
 static boolean mayPrepare(int mode,boolean enabled,boolean foreground,boolean online,boolean pressure,int count){
  return enabled&&foreground&&online&&!pressure&&count>0&&mode>=OPEN&&mode<=ALL;
 }
}
