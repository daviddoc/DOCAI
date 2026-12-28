package es.doca.ia;
import java.io.ByteArrayOutputStream;
import java.util.Arrays;
public class PrefixSafety {
 public static void main(String[] args)throws Exception{
  Engine.reset();Engine.priority(false);
  String sys="Responde con precisión en español. ".repeat(9);
  String[] in={sys,"¿Cuánto suman tres y cuatro?"};
  ByteArrayOutputStream buf=new ByteArrayOutputStream();
  Engine e=new Engine(b->buf.write(b,0,b.length));e.session=5;e.safe=true;e.promptThreads=4;e.batch=128;
  int k=e.prefill(args[0],new String[]{sys,""},1024,128,3,100);
  assert k>0&&e.generated==0&&buf.size()==0;
  assert e.run(args[0],in,1024,12,3,0)>0&&e.reused>0;
  int n=e.reused;byte[] first=buf.toByteArray();buf.reset();Engine.clearContext();
  assert e.run(args[0],in,1024,12,3,0)>0&&e.reused==0;
  assert Arrays.equals(first,buf.toByteArray());
  System.out.println("Coincidencia exacta con "+n+" tokens de entrada reutilizados");
  Engine.release();
 }
}
