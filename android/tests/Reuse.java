package es.doca.ia;
import java.io.ByteArrayOutputStream;
public class Reuse {
 static ByteArrayOutputStream output=new ByteArrayOutputStream();
 static Engine e=new Engine(b->output.write(b,0,b.length));
 static String run(String file,long session,String[] input,int ctx,int max)throws Exception{
  Engine.reset();e.session=session;output.reset();long start=System.nanoTime();int n=e.run(file,input,ctx,max,4,0);
  System.out.printf("session %d input %d output %d reused %d first %.0fms%n",session,e.used,n,e.reused,(e.firstNs-start)/1e6);
  if(n<=0)throw new AssertionError("error "+n);return output.toString("UTF-8");
 }
 public static void main(String[] args)throws Exception{
  String p=args[0],sys="Responde con una palabra.",question="Contexto: "+"Valladolid es una ciudad. ".repeat(65)+"¿De qué ciudad hablamos?";
  String a=run(p,1,new String[]{sys,question},2048,16);
  String[] more={sys,question,a,"¿En qué país está?"};
  if(e.prepare(p,2048,4)!=0)throw new AssertionError();
  String hot=run(p,1,more,2048,16);
  if(e.reused<100)throw new AssertionError("No reuse");
  String cold=run(p,2,more,2048,16);
  if(!e.arenaHot||e.reused!=0||!hot.equals(cold))throw new AssertionError("Mismatch");
  run(p,2,new String[]{sys,"Di sí."},8192,4096);
  if(e.arenaHot||e.reused!=0)throw new AssertionError();
  Engine.release();
 }
}
