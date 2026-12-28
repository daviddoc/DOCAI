package es.doca.ia;
import java.io.ByteArrayOutputStream;
public class Modes {
 public static void main(String[] args)throws Exception{
  for(String p:args){
   for(int reason:new int[]{2,1}){
    ByteArrayOutputStream output=new ByteArrayOutputStream();
    Engine e=new Engine(b->output.write(b,0,b.length));Engine.reset();e.compact=true;e.reason=reason;
    int n=e.run(p,new String[]{"Responde solo con el nombre de la ciudad.","¿Cuál es la capital de España?"},2048,reason==2?32:12,4,0);
    String out=output.toString("UTF-8");
    boolean marked=out.contains("<think>")||out.contains("<|channel>");
    System.out.println("family="+e.family+" reasoning="+reason+" tokens="+n+" marker="+marked+" answer="+out.contains("Madrid"));
    if(n<=0||e.family==0||reason==2&&marked)throw new AssertionError();
   }
   Engine.release();
  }
 }
}
