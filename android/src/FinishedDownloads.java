package es.doca.ia;

import android.app.DownloadManager;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import java.util.*;
import java.util.concurrent.*;
import org.json.JSONArray;

/** Persist only downloads initiated by DOC.AI, not arbitrary broadcast payloads. */
final class FinishedDownloads {
 static final int SETTINGS=294;
 static final ExecutorService io=Executors.newSingleThreadExecutor();
 static FinishedDownloads active;
 final Main a;
 final SharedPreferences store;
 final DownloadManager manager;
 InkDialog dialog;
 String waiting;
 boolean registered;
 FinishedDownloads(Main owner){
  a=owner;
  store=a.getSharedPreferences("download-actions",0);
  manager=a.getSystemService(DownloadManager.class);
 }
 final BroadcastReceiver receiver=new BroadcastReceiver(){
  public void onReceive(Context c,Intent i){
   long id=i.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID,-1);
   if(id>0&&store.contains("job"+id))check(id);
  }
 };
 void resume(){
  active=this;
  if(!registered)try{
   IntentFilter filter=new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
   if(Build.VERSION.SDK_INT>=33)a.registerReceiver(receiver,filter,Context.RECEIVER_EXPORTED);
   else a.registerReceiver(receiver,filter);
   registered=true;
  }catch(RuntimeException ignored){}
  for(String key:store.getAll().keySet())if(key.startsWith("job"))check(Long.parseLong(key.substring(3)));
  next();
 }
 void pause(){
  if(active==this)active=null;
  if(registered){a.unregisterReceiver(receiver);registered=false;}
 }
 void destroy(){pause();if(dialog!=null)dialog.dismiss();}
 void track(long id,String name,String mime){
  store.edit().putString("job"+id,new JSONArray().put(name).put(mime==null?"":mime).toString()).apply();
  check(id);
 }
 void check(long id){
  io.execute(()->{
   String key="job"+id;
   String value=store.getString(key,null);if(value==null)return;
   try(Cursor c=manager.query(new DownloadManager.Query().setFilterById(id))){
    if(c==null)return;
    if(!c.moveToFirst()){store.edit().remove(key).apply();return;}
    int status=c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
    if(status==DownloadManager.STATUS_FAILED){
     store.edit().remove(key).apply();
     a.runOnUiThread(()->{if(active!=null)active.a.toast("Descarga fallida. Consulta Descargas de Android.");});
    }else if(status==DownloadManager.STATUS_SUCCESSFUL){
     JSONArray item=new JSONArray(value);
     Uri uri=manager.getUriForDownloadedFile(id);
     if(uri==null)return;
     String type=manager.getMimeTypeForDownloadedFile(id);
     enqueue(key,uri,item.getString(0),type==null?item.optString(1):type);
    }
   }catch(Exception ignored){/* Recheck on resume if the provider is unavailable. */}
  });
 }
 void saved(Uri uri,String name,String type){enqueue(null,uri,name,type);}
 void enqueue(String job,Uri uri,String name,String type){
  if(!"content".equals(uri.getScheme()))return;
  String key="ready"+System.currentTimeMillis()+"-"+UUID.randomUUID();
  SharedPreferences.Editor e=store.edit();
  if(job!=null)e.remove(job);
  String mime=DownloadAction.APK.equals(DownloadAction.type(name,type))?DownloadAction.APK:DownloadName.type(name,type);
  e.putString(key,new JSONArray().put(uri.toString()).put(name).put(DownloadAction.type(name,mime)).toString()).apply();
  a.runOnUiThread(()->{if(active!=null)active.next();});
 }
 void done(String key){
  store.edit().remove(key).apply();
  dialog=null;
  a.root.postDelayed(this::next,350);
 }
 void next(){
  if(active!=this||dialog!=null||waiting!=null||a.isFinishing()||a.isDestroyed())return;
  for(String key:new TreeSet<>(store.getAll().keySet())){
   if(!key.startsWith("ready"))continue;
   try{
    JSONArray entry=new JSONArray(store.getString(key,""));
    Uri uri=Uri.parse(entry.getString(0));
    String name=entry.getString(1),type=entry.getString(2);
    boolean apk=DownloadAction.APK.equals(type);
    boolean update=uri.getAuthority()!=null&&uri.getAuthority().equals(a.getPackageName()+".markdown")&&apk;
    String prompt=apk?"\n\nInstala el APK solo si confías en su origen.":"";
    if(apk&&!allowed())prompt+="\n\nPulsa Instalar, permite las instalaciones desde DOC.AI en Ajustes y vuelve para continuar.";
    dialog=new InkDialog.Builder(a).setTitle("Descarga completada")
     .setMessage(name+(update?"\n\nActualización verificada.":"\n\nGuardado en Descargas.")+prompt)
     .setNegativeButton("Cerrar",(d,i)->done(key)).setOnCancelListener(d->done(key))
     .setPositiveButton(apk?"Instalar":"Abrir",(d,i)->{
      dialog=null;
      if(apk&&!allowed()){
       waiting=key;
       try{
        a.startActivityForResult(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+a.getPackageName())),SETTINGS);
       }catch(RuntimeException error){waiting=null;fallback();done(key);}
       return;
      }
      open(key,uri,type);
     }).show();
    return;
   }catch(org.json.JSONException corrupt){store.edit().remove(key).apply();}
  }
 }
 boolean allowed(){
  try{return a.getPackageManager().canRequestPackageInstalls();}
  catch(RuntimeException ignored){return false;}
 }
 void returned(){
  String key=waiting;waiting=null;if(key==null)return;
  if(!allowed()){a.toast("Instalación cancelada. El APK sigue en Descargas.");done(key);return;}
  try{
   JSONArray entry=new JSONArray(store.getString(key,""));
   open(key,Uri.parse(entry.getString(0)),DownloadAction.APK);
  }catch(Exception error){fallback();done(key);}
 }
 void open(String key,Uri uri,String type){
  try{
   Intent intent=new Intent(Intent.ACTION_VIEW).setDataAndType(uri,type)
    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
   a.startActivity(intent);
  }catch(RuntimeException error){fallback();}
  done(key);
 }
 void fallback(){
  a.toast("No se pudo abrir directamente. Busca el archivo en Descargas.");
  try{a.startActivity(new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS));}catch(RuntimeException ignored){}
 }
}
