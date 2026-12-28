package es.doca.ia;
import java.io.ByteArrayOutputStream;
public class Smoke {
 public static void main(String[] args)throws Exception{
  ByteArrayOutputStream out=new ByteArrayOutputStream();
  Engine e=new Engine(b->out.write(b,0,b.length));
  for(String p:args){
   Engine.reset();
   String[] turns={"Eres una profesora. Responde en español, solo con el nombre de la ciudad.","Capital de Francia","París","¿Cuál es la capital de España?"};
   int n=e.run(p,turns,2048,60,3,0);
   System.out.println("tokens="+n+" "+out.toString("UTF-8"));
   if(n<1||out.size()==0)throw new AssertionError();
   out.reset();
   Engine.cancel();
   if(e.run(p,turns,2048,12,2,0)!=-9)throw new AssertionError();
   Engine.reset();
   if(e.run(p,new String[]{"Hola"," texto".repeat(2200)},512,30,3,0)!=-4)throw new AssertionError();
   System.out.println("Cancelación y límite OK");
  }
  Engine.release();
 }
}
