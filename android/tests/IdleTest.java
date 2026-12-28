package es.doca.ia;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
public class IdleTest {
 public static void main(String[] args)throws Exception{
  ScheduledThreadPoolExecutor worker=new ScheduledThreadPoolExecutor(1);
  AtomicInteger count=new AtomicInteger();
  ModelIdle idle=new ModelIdle(worker,count::incrementAndGet);
  try{
   if(ModelIdle.critical(20)||ModelIdle.critical(10)||!ModelIdle.critical(15)||!ModelIdle.critical(80))throw new AssertionError();
   idle.arm(200);Thread.sleep(60);idle.arm(300);Thread.sleep(180);if(count.get()!=0)throw new AssertionError();
   Thread.sleep(200);if(count.get()!=1)throw new AssertionError();
   idle.arm(50);idle.cancel();Thread.sleep(100);if(count.get()!=1)throw new AssertionError();
   if(!GenerationCheck.unusable("- "+"2 ".repeat(48))||GenerationCheck.unusable("País | Capital\nEspaña | Madrid"))throw new AssertionError();
   System.out.println("Idle release, renewal, cancellation, UI hidden, critical memory and history OK");
  }finally{worker.shutdownNow();}
 }
}
