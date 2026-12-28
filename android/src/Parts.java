package es.doca.ia;
import java.util.Locale;
final class Parts {
 String thought="",answer="";
 private static final String[] OPEN={"<think>","<|channel>thought","<reasoning>"};
 private static final String[] CLOSE={"</think>","<channel|>","</reasoning>"};
 Parts(String raw,boolean streaming){
  String low=raw;
  int pos=0;StringBuilder text=new StringBuilder(),notes=new StringBuilder();
  while(pos<raw.length()){
   int start=-1,kind=-1;
   for(int i=0;i<OPEN.length;i++){int p=low.indexOf(OPEN[i],pos);if(p>=0&&(start<0||p<start)){start=p;kind=i;}}
   if(start<0){
    String tail=raw.substring(pos);
    if(streaming){int lt=tail.lastIndexOf('<');if(lt>=0)for(String tag:OPEN)if(tag.startsWith(tail.substring(lt))){tail=tail.substring(0,lt);break;}}
    text.append(tail);break;
   }
   text.append(raw,pos,start);
   int begin=start+OPEN[kind].length(),end=low.indexOf(CLOSE[kind],begin);
   if(notes.length()>0)notes.append('\n');
   notes.append(raw,begin,end<0?raw.length():end);
   if(end<0)break;
   pos=end+CLOSE[kind].length();
  }
  thought=notes.toString().trim();answer=text.toString().trim();
 }
}
