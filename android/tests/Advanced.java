package es.doca.ia;
import java.io.*;
public class Advanced {
 public static void main(String[] args)throws Exception{
  Engine.reset();ByteArrayOutputStream o=new ByteArrayOutputStream();
  Engine e=new Engine(b->o.write(b,0,b.length));e.session=1;e.jinja=true;e.reason=2;e.batch=128;
  String[] turns={"Contesta en español.","Cuenta del uno al veinte con números separados por comas."};
  String base=null;
  for(int i=0;i<2;i++){
   e.mtp=i>0;o.reset();
   int n=e.run(args[0],turns,1024,48,4,0);
   String result=o.toString("UTF-8");
   System.out.println("n="+n+" Jinja="+e.templateState+" MTP="+e.mtpState+" hit="+e.hits+"/"+e.tries+" "+result);
   if(n<1||e.templateState!=2||i==1&&(!base.equals(result)||e.mtpState!=Integer.parseInt(args[1])||e.mtpState==2&&e.tries==0))throw new AssertionError();
   base=result;
  }
  Engine.release();
 }
}
