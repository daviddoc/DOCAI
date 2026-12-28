package es.doca.ia;
public class Embedding{
 public static void main(String[] args){
  Engine.reset();float[] x=Engine.embed(args[0].getBytes(),"educación y escuela".getBytes());if(x==null||x.length<64)throw new AssertionError();
  double norm=0;for(float v:x)norm+=v*v;
  if(!Double.isFinite(norm)||norm<1e-8)throw new AssertionError();
  System.out.println("Embedding OK "+x.length);Engine.embed(new byte[0],new byte[0]);
 }
}
