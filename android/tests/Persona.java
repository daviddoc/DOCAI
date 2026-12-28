package es.doca.ia;
import java.io.ByteArrayOutputStream;
public class Persona {
 public static void main(String[] args)throws Exception{
  String p=args[0];
  for(String name:new String[]{"Luna","Marte"}){
   Engine.reset();ByteArrayOutputStream out=new ByteArrayOutputStream();
   int n=new Engine(b->out.write(b,0,b.length)).run(p,new String[]{"Tu nombre es "+name+". Contesta solo con tu nombre.","¿Cómo te llamas?"},2048,32,3,0);
   String text=out.toString("UTF-8");
   System.out.println(name+" => "+text);
   if(n<1||!text.contains(name))throw new AssertionError();
  }
  Engine.reset();
  int stop=new Engine(b->Engine.cancel()).run(p,new String[]{"Responde en español.","Escribe los números del 1 al 20."},2048,50,3,0);
  if(stop!=-9)throw new AssertionError("stop="+stop);
  System.out.println("Cancelación durante generación OK");
  Engine.release();
 }
}
