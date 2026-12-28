package es.doca.ia;
import java.io.ByteArrayOutputStream;
// Run with tests/host.sh and a transformer GGUF. Verify a warm prompt agrees with cold greedy output.
public class Prime {
 public static void main(String[] args)throws Exception{
  String path=args[0],system="Responde en español, sin rodeos. ".repeat(9);
  String[] request={system,"¿Cuál es la capital de España?"};
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();
  Engine.reset();
  Engine e=new Engine(b->bytes.write(b,0,b.length));
  e.session=13;
  if(e.prepare(path,2048,4)!=0)throw new AssertionError();
  if(e.run(path,new String[]{system,""},2048,1,4,0)<0)throw new AssertionError();
  bytes.reset();long start=System.nanoTime();
  if(e.run(path,request,2048,16,4,0)<=0||e.reused<10)throw new AssertionError();
  System.out.println("Reused "+e.reused+" of "+e.used+"; first token after submit (ms) "+(e.firstNs-start)/1e6);
  byte[] hot=bytes.toByteArray();bytes.reset();
  Engine.clearContext();start=System.nanoTime();
  if(e.run(path,request,2048,16,4,0)<=0||!java.util.Arrays.equals(hot,bytes.toByteArray()))throw new AssertionError();
  System.out.println("Without prefix (ms) "+(e.firstNs-start)/1e6+"; byte-for-byte match");Engine.release();
 }
}
