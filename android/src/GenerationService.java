package es.doca.ia;
import android.app.*;
import android.os.*;
import android.content.*;
public final class GenerationService extends Service {
 static long current;
 PowerManager.WakeLock cpu;
 static void start(Local a,long id){
  if(!Alerts.on(a,"keepLocal",false))return;
  current=id;
  try{a.startForegroundService(new Intent(a,GenerationService.class).putExtra("id",id).putExtra("cid",a.chat));}
  catch(RuntimeException e){current=0;a.toast("Android no permitió mantener la generación en segundo plano.");}
 }
 static void finish(Local a,long id){
  if(current==id&&id!=0){current=0;a.stopService(new Intent(a,GenerationService.class));}
 }
 public int onStartCommand(Intent i,int flags,int startId){
  long id=i==null?0:i.getLongExtra("id",0);
  NotificationChannel c=new NotificationChannel("generation","Generación local",NotificationManager.IMPORTANCE_LOW);
  c.setSound(null,null);getSystemService(NotificationManager.class).createNotificationChannel(c);
  Notification n=new Notification.Builder(this,"generation").setSmallIcon(es.doca.ia.mobile.R.drawable.notice)
   .setContentTitle("DOC.AI · Generando en el dispositivo").setContentText("Toca para volver al chat o detener la respuesta")
   .setContentIntent(Alerts.target(this,-(id+1),i==null?0:i.getLongExtra("cid",0))).setOngoing(true).build();
  try{
   startForeground(2718,n);
   if(id==0||id!=current){stopSelf(startId);return START_NOT_STICKY;}
   if(cpu==null){cpu=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"DOC.AI:GGUF");cpu.setReferenceCounted(false);}
   cpu.acquire(30*60*1000L);
  }catch(RuntimeException e){stopSelf(startId);}
  return START_NOT_STICKY;
 }
 public void onDestroy(){if(cpu!=null&&cpu.isHeld())cpu.release();stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();}
 public IBinder onBind(Intent intent){return null;}
}
