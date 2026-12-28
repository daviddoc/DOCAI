package es.doca.ia;
import java.util.concurrent.*;
/** All releases and model operations share one execution queue. */
final class ModelIdle {
 private final ScheduledExecutorService queue;
 private final Runnable unload;
 private ScheduledFuture<?> timer;
 private long ticket;
 ModelIdle(ScheduledExecutorService q,Runnable r){queue=q;unload=r;}
 synchronized void cancel(){
  ++ticket;
  if(timer!=null){timer.cancel(false);timer=null;}
 }
 synchronized void arm(long ms){
  cancel();long key=ticket;
  timer=queue.schedule(()->expire(key),ms,TimeUnit.MILLISECONDS);
 }
 private void expire(long key){
  synchronized(this){if(key!=ticket)return;timer=null;}
  unload.run();
 }
 static boolean critical(int level){
  // Android TRIM_MEMORY_RUNNING_CRITICAL or TRIM_MEMORY_COMPLETE. UI_HIDDEN is 20.
  return level==15||level>=80;
 }
}
