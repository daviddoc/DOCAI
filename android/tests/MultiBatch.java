package es.doca.ia;
import java.io.*;
public class MultiBatch {
 public static void main(String[] args)throws Exception{
  Engine.reset();ByteArrayOutputStream buf=new ByteArrayOutputStream();
  Engine e=new Engine(b->buf.write(b,0,b.length));e.jinja=true;e.batch=256;e.compact=true;e.reason=2;
  for(boolean enabled:new boolean[]{true,true,false}){
   e.mtp=enabled;e.session=13;
   if(e.prepare(args[0],2048,4)!=0)throw new AssertionError();
   buf.reset();
   String[] text={"Responde como asistente.", "Documento de prueba. ".repeat(85)+"\nDi los números del 1 al 20."};
   int n=e.run(args[0],text,2048,40,4,.6f);
   System.out.println("run="+n+" input="+e.used+" hot="+e.hot+" arena="+e.arenaHot+" MTP="+e.mtpState+" hit="+e.hits+"/"+e.tries+" "+buf.toString("UTF-8").replace("\n"," ").substring(0,8));
   if(!e.arenaHot||e.used<256||!e.hot||n<1||e.mtpState!=(enabled?2:0)||enabled&&e.tries==0)throw new AssertionError();
  }
  Engine.release();
 }
}
