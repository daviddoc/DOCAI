package es.doca.ia;

import java.io.ByteArrayOutputStream;
import java.util.*;
import java.util.function.*;

/** Local synthetic benchmark. A configuration is accepted only after two valid runs. */
final class Tuning {
 static final class Result {
  final int prompt,decode,batch,micro;
  double first,rate,score;
  Result(int p,int d,int b,int m){prompt=p;decode=d;batch=b;micro=m;}
  String key(){return prompt+","+decode+","+batch+","+micro;}
  String label(){return prompt+" hilos de entrada · "+decode+" de salida · lote "+batch+" / "+micro;}
  String stats(){return String.format(Locale.getDefault(),"%.2f s al primer token · %.1f t/s",first,rate);}
  void apply(Engine e){e.promptThreads=prompt;e.decodeThreads=decode;e.batch=batch;e.micro=micro;}
 }
 static Result parse(String s){
  String[] f=s.split(",");
  if(f.length==4)try{
   Result r=new Result(Integer.parseInt(f[0]),Integer.parseInt(f[1]),Integer.parseInt(f[2]),Integer.parseInt(f[3]));
   if(r.prompt>=1&&r.prompt<=8&&r.decode>=1&&r.decode<=8&&Arrays.asList(32,64,128,256,512).contains(r.batch)&&Arrays.asList(32,64,128,256).contains(r.micro))return r;
  }catch(NumberFormatException ignored){}
  return null;
 }
 static final String[] SAMPLE={"Contesta en español de forma clara. Sigue el formato que pide el usuario. Trabaja únicamente con los datos del enunciado. Cuida la ortografía y la puntuación. Utiliza números arábigos al principio de cada línea y separa el número de su nombre con un guion. Evita las abreviaturas, conserva los acentos y organiza el resultado en orden creciente. En cada línea debe aparecer una única pareja. No repitas elementos ni añadas comentarios.",
 "Prepara una lista numerada del uno al veinte con los nombres de los números escritos en español. Escribe todos los elementos en orden, uno por línea. Empieza por el primer número y continúa sin omitir ninguno. No incluyas una introducción ni una conclusión."};
 static Result calibrate(String file,int cores,boolean safe,boolean packed,boolean noFlash,boolean dot,BooleanSupplier stop,Consumer<String> report)throws Exception{
  int hi=Math.max(1,Math.min(cores,6)),lo=Math.min(hi,4),m=safe?64:128;
  Result[] profiles={new Result(lo,lo,128,64),new Result(hi,Math.min(lo,3),256,m),
    new Result(hi,lo,256,64),new Result(Math.min(hi,3),Math.min(hi,3),128,m)};
  Result best=null;
  try{
   Engine.clearContext();
   ByteArrayOutputStream output=new ByteArrayOutputStream();
   Engine e=new Engine(b->output.write(b,0,b.length));
   e.dot=dot;e.safe=safe;e.stableGemma=safe;e.repack=packed;e.noFlash=noFlash;e.reason=2;
   if(stop.getAsBoolean())return null;
   // Prime mapped pages before measuring. No session, disk state or user data.
   if(e.run(file,SAMPLE,1024,2,lo,0)<0)return null;
   for(int i=0;i<profiles.length;i++){
    Result r=profiles[i];r.apply(e);
    report.accept("Prueba "+(i+1)+" de "+profiles.length+"\n"+r.label());
    if(stop.getAsBoolean())return null;
    Engine.clearContext();
    if(e.prepare(file,1024,r.decode)!=0)continue;
    int valid=0;
    for(int j=0;j<2;j++){
     if(stop.getAsBoolean())return null;
     output.reset();long start=System.nanoTime();
     int n=e.run(file,SAMPLE,1024,12,r.decode,0);
     if(n<3||e.generated<3||e.lastNs<=e.firstNs||output.size()==0||GenerationCheck.unusable(output.toString("UTF-8")))break;
     double first=(e.firstNs-start)/1e9,rate=(e.generated-1)*1e9/(e.lastNs-e.firstNs);
     r.first+=first/2;r.rate+=rate/2;r.score+=(first+16/rate)/2;valid++;
    }
    if(valid==2&&(best==null||r.score<best.score))best=r;
   }
   return stop.getAsBoolean()?null:best;
  }finally{Engine.clearContext();}
 }
}
