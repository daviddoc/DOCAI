package es.doca.ia;
public class Context {
 public static void main(String[] args){
  Engine e=new Engine(bytes->{});
  String[] turns={"Responde brevemente."," texto".repeat(900),"sí","Di hola."};
  Engine.reset();e.batch=64;e.shift=false;
  if(e.run(args[0],turns,512,16,2,0)!=-4)throw new AssertionError();
  e.shift=true;
  int n=e.run(args[0],turns,512,16,2,0);
  System.out.println("Input "+e.used+" output "+n+" omitted "+e.removed);
  if(e.used<=0||e.removed!=1||n<1||n!=e.generated||e.used+n>512)throw new AssertionError();
  Engine.release();
 }
}
