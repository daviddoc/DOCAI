package es.doca.ia;
import java.util.concurrent.*;
public final class Warm {
 public static void main(String[] args)throws Exception{
  ScheduledThreadPoolExecutor q=new ScheduledThreadPoolExecutor(1);
  CountDownLatch freed=new CountDownLatch(1);
  ModelIdle timer=new ModelIdle(q,()->{Engine.release();freed.countDown();});
  try{
   Engine e=new Engine(bytes->{});
   Engine.reset();
   if(e.prepare(args[0],1024,4)!=0||e.hot||!Engine.resident())throw new AssertionError();
   timer.arm(200);timer.cancel();
   Thread.sleep(250);
   if(!Engine.resident())throw new AssertionError();
   e.session=42;e.profile=2;
   if(e.run(args[0],new String[]{"Responde en español.","Di hola."},1024,16,4,.5f)<=0||!e.hot||!e.arenaHot||Engine.progress()!=-1)throw new AssertionError();
   timer.arm(200);
   if(!freed.await(5,TimeUnit.SECONDS)||Engine.resident())throw new AssertionError();
   if(e.prepare(args[0],1024,4)!=0||e.hot)throw new AssertionError();
   System.out.println("Cold prepare, cancellation, warm context, idle unload, reload OK");
  }finally{timer.cancel();Engine.release();q.shutdownNow();}
 }
}
