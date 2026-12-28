package es.doca.ia;
import java.io.ByteArrayOutputStream;
public class Capitales {
 static final String SYSTEM="El usuario se llama Maestro. Tu nombre es AIgor.\nEres AIgor, un asistente atento, preciso y cercano.\nResponde en español de España. Dirígete al usuario como Maestro. Si no sabes algo, dilo.";
 static final String FIRST="Pon en una tabla las capitales de la Unión Europea y sus países.";
 static final String NEXT="¿Cuál es la capital de España? Responde con una palabra.";
 static String run(String path,String[] turns,int max,boolean safe,boolean warm)throws Exception{
  Engine.reset();ByteArrayOutputStream output=new ByteArrayOutputStream();
  Engine e=new Engine(bytes->output.write(bytes,0,bytes.length));e.profile=1;e.session=7;e.safe=safe;e.stableGemma=safe;e.compact=!safe;e.batch=256;
  long t=System.nanoTime();int n=e.run(path,turns,4096,max,4,.6f);
  String reply=new Parts(output.toString("UTF-8"),false).answer;
  System.out.printf("safe=%s warm=%s input=%d reused=%d response=%d first_ms=%d%n%s%n",e.compatible,e.hot,e.used,e.reused,n,(e.firstNs-t)/1000000,reply);
  if(!e.arenaHot||n<=0||e.hot!=warm||e.compatible!=safe||GenerationCheck.unusable(reply)||(turns.length==2?!reply.contains("|"):!reply.toLowerCase().contains("madrid")))throw new AssertionError();
  if(turns.length==4&&e.reused<60)throw new AssertionError("Cache was not reused");
  return reply;
 }
 public static void main(String[] args)throws Exception{
  String path=args[0];Engine.reset();
  Engine e=new Engine(bytes->{});e.safe=true;
  if(e.prepare(path,4096,4)!=0||e.hot||!Engine.resident())throw new AssertionError("cold load");
  if(e.prepare(path,4096,4)!=0||!e.hot)throw new AssertionError("warm load");
  String first=run(path,new String[]{SYSTEM,FIRST},1024,true,true);
  run(path,new String[]{SYSTEM,FIRST,first,NEXT},64,true,true);
  Engine.clearContext();if(!Engine.resident())throw new AssertionError("Lost weights");
  Engine.release();if(Engine.resident())throw new AssertionError("Did not unload");
  System.out.println("OK");
 }
}
