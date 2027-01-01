package es.doca.ia;
import android.app.DownloadManager;
import android.content.*;
import android.database.Cursor;
import android.widget.*;
import java.util.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.lang.ref.WeakReference;
import org.json.JSONArray;

final class Transfers {
 final Main a;
 final List<Job> active=new ArrayList<>();
 final LinkedHashMap<String,Runnable> retry=new LinkedHashMap<>();
 InkDialog dialog;
 Job visible;
 Transfers(Main owner){a=owner;}
 SharedPreferences history(){return a.getSharedPreferences("recent-downloads",0);}
 JSONArray records(){
  try{return new JSONArray(history().getString("list","[]"));}catch(Exception ignored){return new JSONArray();}
 }
 final class Job {
  final String id=UUID.randomUUID().toString(),site;
  final Runnable again;
  volatile long bytes,total;
  volatile String name;
  volatile boolean picking,cancelled,committing,done;
  volatile HttpURLConnection connection;
  volatile Thread worker;
  long system=-1;
  Job(String name,Runnable again){
   this(name,again,a.current);
  }
  Job(String name,Runnable again,Main.Tab source){
   this.name=name;this.again=again;site=source==null?"DOC.AI":source.s.name;
   active.add(this);
   a.root.postDelayed(()->{if(!picking&&!done&&!cancelled&&visible==null&&a.foreground&&a.hasWindowFocus())progress(this);},800);
  }
  void check()throws IOException{if(cancelled)throw new InterruptedIOException();}
  synchronized void commit()throws IOException{check();committing=true;}
  synchronized void cancel(){
   if(done||committing)return;
   cancelled=true;
   if(worker!=null)worker.interrupt();
   HttpURLConnection c=connection;
   if(c!=null)new Thread(c::disconnect,"Cancelar descarga").start();
  }
  String status(){
   String read=android.text.format.Formatter.formatShortFileSize(a,bytes);
   return name+"\n"+site+" · "+(cancelled?"Cancelando…":committing?"Guardando…":total>0?read+" de "+android.text.format.Formatter.formatShortFileSize(a,total)+" · "+Math.min(100,bytes*100/total)+" %":read);
  }
  void finish(boolean ok){
   a.runOnUiThread(()->{
    if(done)return;
    done=true;worker=null;connection=null;active.remove(this);
    if(visible==this)hide();
    JSONArray old=records(),list=new JSONArray();
    String state=ok?"Completada":cancelled?"Cancelada":"Fallida";
    list.put(new JSONArray().put(id).put(name).put(site).put(state).put(System.currentTimeMillis()));
    for(int i=0;i<Math.min(29,old.length());i++)list.put(old.opt(i));
    history().edit().putString("list",list.toString()).apply();
    if(again!=null){retry.put(id,again);while(retry.size()>30)retry.remove(retry.keySet().iterator().next());}
    if(cancelled&&!ok&&!a.isDestroyed())a.toast("Descarga cancelada");
   });
  }
 }
 Runnable repeat(Main.Tab tab,String url,String name,String mime,boolean image){
  if(url.length()>8192||url.startsWith("data:"))return null;
  WeakReference<Main.Tab> ref=new WeakReference<>(tab);
  WeakReference<android.webkit.WebView> view=new WeakReference<>(tab.w);
  String page=tab.w.getUrl();
  if(page==null||page.length()>8192)return null;
  return ()->{
   Main.Tab t=ref.get();
   if(t==null||t.w==null||view.get()!=t.w||!a.tabs.contains(t)||!Objects.equals(page,t.w.getUrl())){
    a.toast("La pestaña cambió. Solicita el archivo de nuevo en la conversación.");return;
   }
   a.show(t);
   if(image)WebPhoto.confirm(a,t,t.w,url);
   else a.download(t,url,t.w.getSettings().getUserAgentString(),"attachment; filename=\""+name+"\"",mime);
  };
 }
 void system(long id,String name,Runnable again){
  Job j=new Job(name,again);j.system=id;
  DownloadManager m=a.getSystemService(DownloadManager.class);
  new Thread(()->{
   try{
    while(!a.isDestroyed()){
     try(Cursor c=m.query(new DownloadManager.Query().setFilterById(id))){
      if(c==null||!c.moveToFirst())break;
      int state=c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
      j.bytes=c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
      j.total=c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
      if(state==DownloadManager.STATUS_SUCCESSFUL){j.finish(true);return;}
      if(state==DownloadManager.STATUS_FAILED)break;
      if(j.cancelled){m.remove(id);break;}
     }
     Thread.sleep(700);
    }
   }catch(Exception ignored){}
   if(!a.isDestroyed())j.finish(false);
  },"Estado de descarga").start();
 }
 void hide(){if(dialog!=null)dialog.dismiss();visible=null;dialog=null;}
 void progress(Job j){
  if(a.isDestroyed()||a.isFinishing())return;
  if(j.done){show();return;}
  hide();visible=j;
  dialog=new InkDialog.Builder(a).setTitle("Descargando").setMessage(j.status())
   .setNegativeButton("Cancelar descarga",(d,i)->{hide();j.cancel();})
   .setPositiveButton("Ocultar",(d,i)->hide()).setOnCancelListener(d->hide()).show();
  a.root.post(new Runnable(){public void run(){
   if(visible!=j||dialog==null||j.done)return;
   dialog.setMessage(j.status());a.root.postDelayed(this,450);
  }});
 }
 void show(){
  LinearLayout l=a.page("Descargas");
  a.entry(l,0xe2c4,"Diagnóstico de descargas",()->a.trace.show(a));
  for(Job j:active)a.entry(l,0xe2c4,j.status(),()->progress(j));
  a.entry(l,0xe8b8,"Configurar descargas",()->{LinearLayout config=a.page("Configurar descargas");a.downloadOptions(config);});
  a.entry(l,0xe2c8,"Abrir Descargas de Android",()->{
   try{a.startActivity(new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS));}catch(Exception e){a.toast("Consulta Archivos de Android.");}
  });
  JSONArray items=records();
  if(items.length()==0)return;
  a.heading(l,"Recientes");
  for(int i=0;i<items.length();i++){
   JSONArray row=items.optJSONArray(i);if(row==null)continue;
   Runnable again=retry.get(row.optString(0));
   String date=java.text.DateFormat.getDateTimeInstance(3,3).format(new Date(row.optLong(4)));
   String text=row.optString(1)+"\n"+row.optString(2)+" · "+row.optString(3)+" · "+date;
   if(again!=null)a.entry(l,0xe5d5,text+"\nReintentar",again);
   else {TextView v=a.label(text,14,false);a.pad(v,8,10);l.addView(v);}
  }
  a.entry(l,0xe5cd,"Borrar historial sin eliminar archivos",()->{history().edit().clear().apply();retry.clear();show();});
 }
}
