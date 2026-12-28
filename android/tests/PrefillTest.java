package es.doca.ia;
import java.io.ByteArrayOutputStream;
import java.util.Arrays;
public class PrefillTest{
 public static void main(String[] args)throws Exception{
  String path=args[0],system="Responde en español, sin rodeos. ".repeat(48);
  String[] request={system,"Hola","Hola, Maestro.","¿Cuál es la capital de España?"};
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();
  Engine.reset();Engine.priority(false);
  Engine e=new Engine(b->bytes.write(b,0,b.length));
  e.session=13;e.promptThreads=3;e.micro=64;e.batch=256;e.memo=true;
  assert e.prepare(path,2048,2)==0;
  String[] warm=request.clone();warm[3]="";
  int k=e.prefill(path,warm,2048,256,2,512);
  assert k>384&&k<=512&&bytes.size()==0&&e.generated==0:k;
  long start=System.nanoTime();
  assert e.run(path,request,2048,16,2,0)>0;
  assert e.reused>=384&&e.actualMicro==64&&e.actualPromptThreads==3:e.reused;
  System.out.printf("Prefill %d reused %d/%d TTFT %.1f ms; eval %.1f ms%n",k,e.reused,e.used,(e.firstNs-start)/1e6,e.evalUs/1000.);
  byte[] hot=bytes.toByteArray();bytes.reset();
  Engine.clearContext();Engine.priority(true);
  assert e.prefill(path,warm,2048,256,2,512)==0;
  Engine.priority(false);start=System.nanoTime();
  assert e.run(path,request,2048,16,2,0)>0&&e.reused==0;
  System.out.printf("No prefix TTFT %.1f ms; eval %.1f ms%n",(e.firstNs-start)/1e6,e.evalUs/1000.);
  assert Arrays.equals(hot,bytes.toByteArray()):"output changed";
  Engine.release();
  Engine stable=new Engine(b->{});stable.safe=true;stable.dot=true;stable.repack=true;stable.compact=true;stable.micro=256;stable.batch=256;
  assert stable.prepare(path,1024,3)==0&&stable.actualMicro==64&&stable.actualDot==0&&stable.compatible;
  stable.session=21;stable.blockShift=true;stable.historyBudget=100;stable.memo=true;
  String[] conversation={"Contesta.","hola ".repeat(110),"hola","uno","dos","tres","cuatro","cinco","seis","¿Cómo estás?"};
  assert stable.run(path,conversation,1024,4,3,0)>0&&stable.removed==3:stable.removed;
  Engine.release();
  Tuning.Result result=Tuning.calibrate(path,6,false,false,false,false,()->false,System.out::println);
  assert result!=null&&Tuning.parse(result.key())!=null;
  System.out.println("Tuning OK "+result.label()+" "+result.stats());Engine.release();
 }
}
