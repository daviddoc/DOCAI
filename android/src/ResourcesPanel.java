package es.doca.ia;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.webkit.WebView;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;

final class ResourcesPanel extends BroadcastReceiver {
 static final long M=1048576L;
 static final String PAGE="es.doca.ia.RAM";
 static final String LOAD="es.doca.ia.PREPARE_GGUF",PROFILE="es.doca.ia.MEMORY_SETTINGS";
 static final String PERMISSION="es.doca.ia.mobile.MEMORY_INTERNAL";
 final Main m;
 final Handler ui=new Handler(Looper.getMainLooper());
 static final ExecutorService meter=Executors.newSingleThreadExecutor();
 long pending,deadline;
 boolean dynamic,priority,sleep,events;
 int reserve;
 String script;
 TextView display;
 ResourcesPanel(Main owner){m=owner;}
 static void listen(Context c,BroadcastReceiver r,String action){
  IntentFilter f=new IntentFilter(action);
  if(Build.VERSION.SDK_INT>=33)c.registerReceiver(r,f,PERMISSION,null,Context.RECEIVER_NOT_EXPORTED);
  else c.registerReceiver(r,f,PERMISSION,null);
 }
 static boolean on(Ink a,String key){return a.opt("ram."+key,"1").equals("1");}
 static int reserve(Ink a){
  String v=a.opt("ram.reserve","1024");
  return Arrays.asList("512","768","1024","1536","2048").contains(v)?Integer.parseInt(v):1024;
 }
 static ActivityManager.MemoryInfo info(Context a){
  ActivityManager.MemoryInfo i=new ActivityManager.MemoryInfo();
  a.getSystemService(ActivityManager.class).getMemoryInfo(i);return i;
 }
 void init(){script=m.js("idle.js");listen(m,this,LOAD);refresh();}
 void refresh(){
  dynamic=on(m,"dynamic");priority=on(m,"priority");sleep=on(m,"sleep");events=on(m,"events");reserve=reserve(m);
 }
 void dispose(){m.unregisterReceiver(this);ui.removeCallbacksAndMessages(null);display=null;}
 int limit(int requested){
  if(!dynamic)return requested;
  ActivityManager.MemoryInfo i=info(m);
  return RamPolicy.budget(requested,true,i.availMem/M,i.threshold/M,i.lowMemory,reserve,SystemClock.elapsedRealtime()<deadline?pending:0,priority);
 }
 final Runnable pressure=new Runnable(){public void run(){
  if(!dynamic||m.isDestroyed())return;
  m.trim(m.capacity());
  if(m.foreground)ui.postDelayed(this,20000);
 }};
 void review(){
  ui.removeCallbacks(pressure);
  if(dynamic)ui.postDelayed(pressure,600);
 }
 static void beforeLoad(Local a,long bytes){
  if(!on(a,"dynamic"))return;
  CountDownLatch ack=new CountDownLatch(1);
  ResultReceiver result=new ResultReceiver(null){protected void onReceiveResult(int code,Bundle bundle){ack.countDown();}};
  Intent i=new Intent(LOAD).setPackage(a.getPackageName()).putExtra("size",Math.max(1,bytes/M)).putExtra("ack",result);
  try{
   a.sendBroadcast(i,PERMISSION);
   // Only the inference worker waits. A missing web process must never block generation.
   ack.await(550,TimeUnit.MILLISECONDS);
  }catch(InterruptedException e){Thread.currentThread().interrupt();}catch(RuntimeException ignored){}
 }
 public void onReceive(Context c,Intent i){
  ResultReceiver ack=i.getParcelableExtra("ack");
  pending=i.getLongExtra("size",1);deadline=SystemClock.elapsedRealtime()+12000;
  int[] remaining={0};
  Runnable completed=()->{if(--remaining[0]==0&&ack!=null)ack.send(0,null);};
  remaining[0]=m.trimTo(m.capacity(),completed);
  if(remaining[0]==0&&ack!=null)ack.send(0,null);
 }
 boolean eligible(Main.Tab t){
  WebView w=t.w;
  return w!=null&&RamPolicy.eligible(t==m.current||t==m.second,w.getProgress()<100,t.phase==Alerts.RUN,m.activity.pinned(t),t.pending!=null,t.downloads>0);
 }
 boolean retire(Main.Tab t,boolean finished,int requested,Runnable completed){
  if(!eligible(t)||t.retiring||!m.https(t.w.getUrl()))return false;
  WebView w=t.w;String address=w.getUrl();long rev=t.revision;
  t.retiring=true;
  w.evaluateJavascript(script,ok->{
   try{
   if(t.w!=w||m.isDestroyed())return;
   t.retiring=false;
   if(!"true".equals(ok)||rev!=t.revision||!eligible(t)||!address.equals(w.getUrl()))return;
   if(finished&&(!sleep||t.phase!=Alerts.DONE))return;
   if(!finished&&m.recent.indexOf(t)<Math.max(m.second==null?1:2,limit(Math.min(m.capacity(),requested))))return;
   t.state=new Bundle();
   try{if(w.saveState(t.state)==null)t.state=null;}catch(RuntimeException ex){t.state=null;}
   if(m.recent.indexOf(t)>=8)t.state=null;
   m.destroyTab(t);m.save();
   }finally{if(completed!=null)completed.run();}
  });
  return true;
 }
 void finished(Main.Tab t){
  if(sleep&&t.phase==Alerts.DONE&&t!=m.current&&t!=m.second)retire(t,true,m.capacity(),null);
 }
 void toggle(LinearLayout l,String key,String title){
  CheckBox b=m.check(title);b.setChecked(on(m,key));l.addView(b);
  b.setOnCheckedChangeListener((v,checked)->{
   m.putOpt("ram."+key,checked?"1":"0");refresh();m.activity.refresh();review();
  });
 }
 void choose(int i){
  m.change().putInt("capacity",RamPolicy.TABS[i]).apply();
  m.putOpt("idleModel",""+RamPolicy.MINUTES[i]);m.putOpt("ram.reserve",""+RamPolicy.RESERVE[i]);
  m.sendBroadcast(new Intent(PROFILE).setPackage(m.getPackageName()),PERMISSION);
  refresh();m.trim(m.capacity());page();
 }
 void page(){
  LinearLayout l=m.page("Rendimiento y RAM");
  display=m.label("Midiendo memoria…",15,true);m.pad(display,6,12);l.addView(display);
  l.addView(m.label("Memoria proporcional (PSS) de cada proceso. El motor local incluye el chat y el GGUF residente. Android puede actualizar estas cifras con retraso. Los procesos aislados de WebView quedan fuera.",13,false));
  m.heading(l,"Perfil de rendimiento");
  int active=RamPolicy.profile(m.capacity(),Integer.parseInt(m.opt("idleModel","3")),reserve);
  if(active<0)l.addView(m.label("Personalizado · "+m.capacity()+" pestañas · "+m.opt("idleModel","3")+" min",15,true));
  for(int i=0;i<3;i++){
   int idx=i;
   TextView option=m.button(RamPolicy.NAMES[i]+" · "+RamPolicy.TABS[i]+(i==0?" pestaña":" pestañas")+" · "+RamPolicy.MINUTES[i]+" min",()->choose(idx),i==active);
   l.addView(option,-1,-2);l.addView(new View(m),1,m.dp(6));
  }
  l.addView(m.label("El perfil ajusta las pestañas residentes, el tiempo de inactividad del GGUF y el margen de RAM. Conserva los interruptores que elijas.",13,false));
  m.heading(l,"Gestión automática");
  toggle(l,"dynamic","Ajustar las pestañas a la RAM disponible");
  toggle(l,"priority","Priorizar el GGUF con el ajuste automático");
  toggle(l,"preload","Evitar precargas si queda poca RAM");
  toggle(l,"sleep","Liberar webs ocultas al recibir la respuesta");
  toggle(l,"events","Detectar cambios por eventos cuando sea posible");
  m.entry(l,0xe8a0,"Margen de RAM · "+reserve+" MiB",()->{
   String[] values={"512","768","1024","1536","2048"};
   new InkDialog.Builder(m).setTitle("Margen en MiB").pick(values,null,Arrays.asList(values).indexOf(""+reserve),(d,i)->{
    m.putOpt("ram.reserve",values[i]);refresh();review();page();
   }).show();
  });
  l.addView(m.label("El margen es orientativo. Se protegen las webs visibles, las respuestas en curso y los borradores detectables. Una web liberada vuelve a cargarse al abrirla. Algunos editores personalizados pueden perder cambios.",13,false));
  m.entry(l,0xe7f4,"Notificaciones",m.activity::settings);
  ui.removeCallbacks(sample);ui.post(sample);
 }
 final Runnable sample=new Runnable(){public void run(){
  final TextView label=display;
  if(label==null||m.isDestroyed())return;
  if(!m.foreground){ui.postDelayed(this,3000);return;}
  int live=0;
  for(Main.Tab t:m.tabs)if(t.w!=null)live++;
  final String tabs="Pestañas residentes · "+live+" de "+m.tabs.size()+"   Objetivo · "+Math.max(limit(m.capacity()),m.second==null?1:2);
  meter.execute(()->{
   ActivityManager.MemoryInfo i=info(m);
   String web="sin dato",local="sin proceso";
   try{
    ActivityManager am=m.getSystemService(ActivityManager.class);
    List<ActivityManager.RunningAppProcessInfo> all=am.getRunningAppProcesses();
    ArrayList<Integer> pids=new ArrayList<>();int engine=-1;
    pids.add(android.os.Process.myPid());
    if(all!=null)for(ActivityManager.RunningAppProcessInfo p:all)if(p.uid==android.os.Process.myUid()&&p.processName.equals(m.getPackageName()+":local")){engine=pids.size();pids.add(p.pid);}
    int[] ids=new int[pids.size()];for(int j=0;j<ids.length;j++)ids[j]=pids.get(j);
    Debug.MemoryInfo[] mem=am.getProcessMemoryInfo(ids);
    web=pss(mem[0]);if(engine>=0)local=pss(mem[engine]);
   }catch(RuntimeException ignored){local="sin dato";}
   final String text=String.format(Locale.getDefault(),"RAM disponible · %.1f de %.1f GiB\nDOC.AI · %s\nMotor local · %s\n%s",i.availMem/1073741824d,i.totalMem/1073741824d,web,local,tabs);
   ui.post(()->{if(display==label&&label.isAttachedToWindow()&&!m.isDestroyed()){label.setText(text);ui.postDelayed(sample,5000);}});
  });
 }};
 static String pss(Debug.MemoryInfo i){return i.getTotalPss()>0?Math.round(i.getTotalPss()/1024d)+" MiB":"sin dato";}
}
