package es.doca.ia;
import java.nio.file.*;
public class Vision {
 public static void main(String[] args)throws Exception{
  Engine.reset();Engine e=new Engine(b->System.out.write(b,0,b.length));e.projector=args[1].getBytes();e.media=Files.readAllBytes(Paths.get(args[2]));e.reason=2;e.compact=true;e.batch=128;
  int n=e.run(args[0],new String[]{"Responde en español.","¿De qué color es el círculo? Responde con una palabra."},4096,24,4,0);
  System.out.println(" vision n="+n+" input="+e.used);if(n<1)throw new AssertionError();Engine.release();
 }
}
