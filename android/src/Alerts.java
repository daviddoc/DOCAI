package es.doca.ia;
import android.app.*;
import android.content.*;
import android.os.*;
import android.provider.Settings;
import android.net.Uri;
import java.util.*;

final class Alerts {
 static final int RUN=1,DONE=2,ERROR=3,STOP=4;
 static final String CENTER="es.doca.ia.ACTIVITY";
 static final String OPEN="es.doca.ia.OPEN_RESULT";
 static final String[] labels={"","Generando…","Respuesta lista","Interrumpida o con error","Detenida"};
 static final String[] icons={"","◌  ","●  ","!  ","–  "};
 static boolean on(Ink a,String key,boolean def){return a.opt("alert."+key,def?"1":"0").equals("1");}
 static void set(Ink a,String key,boolean val){a.putOpt("alert."+key,val?"1":"0");}
 static void recover(Ink a,boolean local){
  a.db.execSQL("UPDATE activitylog SET state=3 WHERE state=1 AND cid IS "+(local?"NOT NULL":"NULL"));
 }
 static long begin(Ink a,String name,String site,long cid){
  long now=System.currentTimeMillis();
  a.db.execSQL("DELETE FROM activitylog WHERE state!=1 AND id IN (SELECT id FROM activitylog WHERE state!=1 ORDER BY id DESC LIMIT -1 OFFSET 99)");
  return cid>0?a.add("activitylog","name",name,"cid",cid,"stamp",now):a.add("activitylog","name",name,"site",site,"stamp",now);
 }
 static void read(Ink a,long id){
  if(id<=0)return;
  a.db.execSQL("UPDATE activitylog SET seen=1 WHERE id=? AND state!=1 AND seen=0",new Object[]{id});
  a.getSystemService(NotificationManager.class).cancel("result",(int)id);
 }
 static void readChat(Ink a,long cid){
  for(Ink.Row r:a.rows("SELECT id FROM activitylog WHERE cid=? AND seen=0 AND state!=1",cid))read(a,r.id());
 }
 static String channel(Context a,boolean sound,boolean vibrate){
  String id="results"+(sound?"S":"")+(vibrate?"V":"");
  NotificationChannel c=new NotificationChannel(id,"Respuestas · "+(sound?"sonido":"sin sonido")+(vibrate?" y vibración":""),NotificationManager.IMPORTANCE_DEFAULT);
  if(!sound)c.setSound(null,null);
  c.enableVibration(vibrate);
  c.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
  a.getSystemService(NotificationManager.class).createNotificationChannel(c);return id;
 }
 static PendingIntent target(Context a,long id,long cid){
  Intent i=cid>0?new Intent(a,Local.class).putExtra("chat",cid):new Intent(a,Main.class);
  i.setAction(OPEN).putExtra("resultId",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP);
  return PendingIntent.getActivity(a,(int)id,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
 }
 static void end(Ink a,long id,int state,boolean visible,String url,String preview,String setting){
  if(id==0)return;
  Ink.Row r=a.one("activitylog",id);
  if(r.n("state")!=RUN)return;
  a.db.execSQL("UPDATE activitylog SET state=?,seen=?,url=?,stamp=? WHERE id=?",new Object[]{state,(visible||state==STOP)?1:0,url,System.currentTimeMillis(),id});
  if(state==STOP||!on(a,"enabled",false)||!on(a,setting,true)||(visible&&on(a,"away",true)))return;
  try{
   NotificationManager nm=a.getSystemService(NotificationManager.class);
   if(!nm.areNotificationsEnabled())return;
   String channel=channel(a,on(a,"sound",true),on(a,"vibrate",true));
   String body=state==DONE&&on(a,"preview",false)&&!preview.trim().isEmpty()?preview.substring(0,Math.min(preview.length(),160)):"Toca para abrir la conversación";
   Notification n=new Notification.Builder(a,channel).setSmallIcon(es.doca.ia.mobile.R.drawable.notice)
    .setContentTitle(r.s("name")+" · "+labels[state]).setContentText(body)
    .setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(true)
    .setContentIntent(target(a,id,r.n("cid"))).build();
   nm.notify("result",(int)id,n);
  }catch(RuntimeException ignored){}
 }
}
