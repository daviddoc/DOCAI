package es.doca.ia;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.webkit.WebView;
import java.util.*;
import org.json.*;

final class ActivityWatch implements Runnable {
 final Main m;
 final String token="docai_"+UUID.randomUUID();
 String script;
 final Set<String> hosts=new HashSet<>(Arrays.asList("chatgpt.com","claude.ai","gemini.google.com","chat.deepseek.com","chat.mistral.ai","copilot.cloud.microsoft","aistudio.google.com","chat.z.ai","www.kimi.com","duck.ai"));
 boolean enabled,keep,preview;
 LinearLayout center;
 String drawn="";
 ActivityWatch(Main owner){m=owner;}
 String host(Main.Site s){return Uri.parse(s.url).getHost();}
 String setting(Main.Site s){return "web."+host(s);}
 boolean supported(Main.Site s){return hosts.contains(host(s))&&s.url.startsWith("https://");}
 boolean visible(Main.Tab t){return m.foreground&&m.overlay==null&&(m.current==t||m.second==t);}
 boolean pinned(Main.Tab t){return enabled&&keep&&(t.phase==Alerts.RUN||t.grace>SystemClock.elapsedRealtime());}
 void init(){
  Alerts.recover(m,false);
  for(Main.Tab t:m.tabs)if(t.job>0){
   Ink.Row row=m.one("activitylog",t.job);
   if(row.s("site").equals(t.s.url)&&row.n("seen")==0)t.phase=(int)row.n("state");
   else t.job=0;
  }
  refresh();
 }
 void refresh(){
  enabled=Alerts.on(m,"watch",false);keep=Alerts.on(m,"keepWeb",true);preview=Alerts.on(m,"preview",false);
  for(Main.Tab t:m.tabs){
   t.watch=enabled&&supported(t.s)&&Alerts.on(m,setting(t.s),true);
   if(!t.watch&&t.w!=null){
    if(t.installed)t.w.evaluateJavascript("window['"+token+"']?.stop()",null);
    t.installed=false;t.grace=0;
    interrupt(t,Alerts.STOP);
   }
  }
  schedule();
 }
 void schedule(){m.root.removeCallbacks(this);if(enabled&&!m.isDestroyed())m.root.postDelayed(this,350);}
 void hide(Main.Tab t){
  if(t==null||t.w==null)return;
  if(enabled&&t.watch){t.grace=SystemClock.elapsedRealtime()+5000;sample(t);if(keep)return;}
  if(t.downloads==0)t.w.onPause();
 }
 void bridge(Main.Tab t,WebView web){
  if(!supported(t.s))return;
  try{
   if(!androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.WEB_MESSAGE_LISTENER))return;
   // A pulse is only a request to check this tab. The message body is never consumed.
   androidx.webkit.WebViewCompat.addWebMessageListener(web,"docaiActivityPulse",
    Collections.singleton("https://"+host(t.s)),(view,message,origin,mainFrame,reply)->{
     if(!mainFrame||!enabled||!t.watch||!m.resources.events||t.w!=view||m.isDestroyed()||
        !DownloadOrigin.same(t.s.url,origin.toString())||!DownloadOrigin.same(t.s.url,view.getUrl()))return;
     long now=SystemClock.elapsedRealtime();
     if(now-t.lastEvent<300)return;
     t.lastEvent=now;
     m.root.postDelayed(()->{if(t.w==view&&!m.isDestroyed()){sample(t);schedule();}},90);
    });
   t.bridge=true;
  }catch(RuntimeException|LinkageError ignored){t.bridge=false;}
 }
 public void run(){
  if(!enabled||m.isDestroyed())return;
  read(m.current);read(m.second);
  int delay=Integer.MAX_VALUE;
  for(Main.Tab t:m.tabs){
   if(t.w==null||!t.watch)continue;
   if(t.phase==1&&SystemClock.elapsedRealtime()-t.started>1800000){interrupt(t,Alerts.ERROR);continue;}
   if(t.grace!=0&&t.grace<=SystemClock.elapsedRealtime()){
    t.grace=0;
    if(t.downloads==0&&!pinned(t)&&(!m.foreground||t!=m.current&&t!=m.second))t.w.onPause();
    m.resources.finished(t);m.trim(m.capacity());
   }
   if(t.w==null)continue;
   if(m.foreground&&(t==m.current||t==m.second)||t.phase==1||t.grace>0){
    sample(t);
    delay=Math.min(delay,RamPolicy.interval(t.installed&&t.bridge&&m.resources.events,t.phase==1,m.foreground,t.grace>0));
   }
  }
  if(delay!=Integer.MAX_VALUE)m.root.postDelayed(this,delay);
 }
 void sample(Main.Tab t){
  WebView w=t.w;
  if(w==null||!t.scripts()||!enabled||!t.watch||t.probing||!DownloadOrigin.same(t.s.url,w.getUrl()))return;
  if(script==null)script=m.js("activity.js");
  String page=w.getUrl();
  t.probing=true;
  w.evaluateJavascript("("+script+")("+JSONObject.quote(host(t.s))+",'"+token+"',"+preview+",false,"+(t.bridge&&m.resources.events)+")",value->{
   if(w!=t.w||m.isDestroyed())return;
   t.probing=false;
   if(!enabled||!t.watch||!page.equals(w.getUrl()))return;
   try{
    JSONArray result=new JSONArray(value);t.installed=true;int state=result.getInt(0);
    if(state<1||state>3)return;
    if(t.phase!=1){
     if(t.job!=0)Alerts.read(m,t.job);
     t.job=Alerts.begin(m,t.s.name,t.s.url,0);t.phase=1;t.started=SystemClock.elapsedRealtime();
     if(keep)w.onResume();m.save();changed();schedule();
    }
    if(state!=1){
     String text=result.optString(1,"");
     interrupt(t,state,text.substring(0,Math.min(text.length(),160)));
     if(t.downloads==0&&(!m.foreground||t!=m.current&&t!=m.second))w.onPause();
     m.resources.finished(t);m.trim(m.capacity());
    }
   }catch(JSONException ignored){t.installed=false;}
  });
 }
 void interrupt(Main.Tab t,int state){interrupt(t,state,"");}
 void interrupt(Main.Tab t,int state,String text){
  if(t.phase!=1)return;
  t.grace=0;
  Alerts.end(m,t.job,state,visible(t),m.safe(t),text,setting(t.s));
  t.phase=visible(t)||state==Alerts.STOP?0:state;
  changed();
 }
 void read(Main.Tab t){
  if(t!=null&&t.phase>1&&visible(t)){Alerts.read(m,t.job);t.phase=0;changed();}
 }
 void changed(){
  if(m.scroll!=null&&m.query!=null&&m.section==0)m.render();
  if(center!=null&&center.isAttachedToWindow())draw();
 }
 boolean open(Intent i){
  if(Alerts.CENTER.equals(i.getAction())){center();return true;}
  if(!Alerts.OPEN.equals(i.getAction()))return false;
  long id=i.getLongExtra("resultId",0);Ink.Row r=m.one("activitylog",id);
  if(id<=0||r.id()==0||r.n("cid")!=0)return false;
  for(Main.Tab t:m.tabs)if(t.job==id){
   if(t.w==null&&t.state==null&&!r.s("url").isEmpty()&&DownloadOrigin.same(t.s.url,r.s("url")))t.url=r.s("url");
   m.show(t);return true;
  }
  Main.Site s=m.byUrl(r.s("site"));
  if(s==null)return false;
  Main.Tab t=m.new Tab(s);t.job=id;t.phase=(int)r.n("state");
  if(DownloadOrigin.same(s.url,r.s("url")))t.url=r.s("url");
  m.tabs.add(t);m.show(t);return true;
 }
 void center(){
  center=m.page("Actividad");drawn="";
  draw();m.root.removeCallbacks(update);m.root.postDelayed(update,2200);
 }
 final Runnable update=new Runnable(){public void run(){
  if(center==null||!center.isAttachedToWindow()||m.isDestroyed())return;
  if(m.foreground)draw();
  m.root.postDelayed(this,3000);
 }};
 void draw(){
  String fingerprint=m.rows("SELECT count(*) AS n,max(id) AS last,sum(state) AS st,sum(seen) AS viewed FROM activitylog").toString()+System.currentTimeMillis()/60000;
  if(fingerprint.equals(drawn))return;
  drawn=fingerprint;
  center.removeAllViews();
  m.entry(center,0xe8b8,"Notificaciones",this::settings);
  ArrayList<Ink.Row> tasks=m.rows("SELECT * FROM activitylog ORDER BY state=1 DESC,seen ASC,stamp DESC LIMIT 100");
  if(tasks.isEmpty())center.addView(m.label("Aún no hay tareas. Activa el seguimiento web en Notificaciones o inicia una conversación local.",15,false));
  String previous="";
  for(Ink.Row r:tasks){
   int state=(int)r.n("state");
   String group=state==1?"En curso":r.n("seen")==0?"Sin leer":"Recientes";
   if(!previous.equals(group)){m.heading(center,group);previous=group;}
   String stamp=android.text.format.DateUtils.getRelativeTimeSpanString(r.n("stamp"),System.currentTimeMillis(),60000).toString();
   m.entry(center,state==1?0xe8b5:state==3?0xe5cd:0xe0b7,r.s("name")+" · "+Alerts.labels[state]+"\n"+stamp,()->{
    if(r.n("cid")>0)m.startActivity(new Intent(m,Local.class).putExtra("chat",r.n("cid")));
    else if(!open(new Intent(Alerts.OPEN).putExtra("resultId",r.id())))m.toast("Servicio no disponible");
   });
  }
  if(!tasks.isEmpty())m.entry(center,0xe5cd,"Limpiar tareas terminadas",()->{
   for(Ink.Row r:tasks)if(r.n("state")!=1)Alerts.read(m,r.id());
   for(Main.Tab t:m.tabs)if(t.phase!=1){t.job=0;t.phase=0;}
   for(Ink.Row r:tasks)if(r.n("state")!=1)m.db.delete("activitylog","id=? AND state!=1",new String[]{""+r.id()});m.save();draw();
  });
 }
 void toggle(LinearLayout l,String key,String text,boolean def){
  CheckBox b=m.check(text);b.setChecked(Alerts.on(m,key,def));l.addView(b);
  b.setOnCheckedChangeListener((v,on)->{
   Alerts.set(m,key,on);
   if(key.equals("enabled")&&on&&Build.VERSION.SDK_INT>=33&&m.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)
    m.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},402);
   refresh();
  });
 }
 void testNotice(){
  NotificationManager nm=m.getSystemService(NotificationManager.class);
  if(!nm.areNotificationsEnabled()){m.toast("Permite las notificaciones en Android.");return;}
  String channel=Alerts.channel(m,Alerts.on(m,"sound",true),Alerts.on(m,"vibrate",true));
  if(nm.getNotificationChannel(channel).getImportance()==NotificationManager.IMPORTANCE_NONE){
   m.toast("Activa el canal de respuestas en Android.");return;
  }
  PendingIntent p=PendingIntent.getActivity(m,0,new Intent(m,Main.class).setAction(Alerts.CENTER),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  nm.notify("test",100,new Notification.Builder(m,channel).setSmallIcon(es.doca.ia.mobile.R.drawable.notice)
   .setContentTitle("DOC.AI · Aviso de prueba").setContentText("Toca para abrir el centro de actividad").setAutoCancel(true).setContentIntent(p).build());
 }
 void settings(){
  LinearLayout l=m.page("Notificaciones");
  toggle(l,"enabled","Avisarme al terminar",false);
  toggle(l,"watch","Detectar respuestas en las webs compatibles",false);
  l.addView(m.label("En Android 13 y versiones posteriores debes permitir los avisos del sistema. Los canales de Android tienen prioridad sobre el sonido y la vibración.",13,false));
  toggle(l,"away","Solo si no estoy viendo el chat",true);
  toggle(l,"preview","Incluir una vista previa de la respuesta",false);
  toggle(l,"sound","Sonido",true);
  toggle(l,"vibrate","Vibración",true);
  m.entry(l,0xe8b8,"Permisos y canales de Android",()->m.startActivity(new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,m.getPackageName())));
  m.entry(l,0xe7f4,"Enviar aviso de prueba",this::testNotice);
  m.heading(l,"Generación en segundo plano");
  toggle(l,"keepLocal","Mantener el GGUF activo mientras responde",false);
  l.addView(m.label("Muestra un aviso de progreso. Puede gastar más batería y mantener la CPU despierta hasta 30 minutos.",13,false));
  toggle(l,"keepWeb","Mantener activas las pestañas que generan",true);
  l.addView(m.label("El seguimiento lee señales de la página en el dispositivo. Puede superar temporalmente el límite de pestañas. Android puede pausar las webs. Una web cerrada no emite avisos.",13,false));
  m.heading(l,"Servicios web");
  for(Main.Site s:m.sites)if(supported(s))toggle(l,setting(s),s.name,true);
  m.heading(l,"Agentes locales");
  for(Ink.Row r:m.rows("SELECT id,name FROM agents ORDER BY name"))toggle(l,"agent."+r.id(),r.s("name"),true);
  m.entry(l,0xe8b5,"Ver actividad",this::center);
 }
}
