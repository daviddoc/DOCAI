package es.doca.ia;

import android.net.Uri;
import android.os.SystemClock;
import android.webkit.*;
import java.util.*;
import java.util.concurrent.Semaphore;
import org.json.*;

// One coordinator per activity. Only the UI thread touches requests and WebViews.
final class DownloadCoordinator {
 final Main a;
 final Semaphore saveDialog=new Semaphore(1,true);
 DownloadCoordinator(Main owner){a=owner;}

 void request(Main.Tab tab,String url,String ua,String cd,String mime,String hint){
  request(tab,url,ua,cd,mime,hint,false);
 }
 void request(Main.Tab tab,String url,String ua,String cd,String mime,String hint,boolean photo){
  WebView view=tab.w;
  if(view==null||url==null||a.isDestroyed()||!a.tabs.contains(tab))return;
  String page=view.getUrl();
  if(page==null)return;
  boolean blob=url.startsWith("blob:"),data=url.startsWith("data:");
  if(!blob&&!data&&!a.https(url)){a.toast("Dirección de descarga incompatible");return;}
  if(blob)url=FrameFile.clean(url);
  if(!tab.requests.accept(url,SystemClock.elapsedRealtime()))return;
  if(tab.downloads>=4){a.toast("Hay cuatro descargas en curso en esta pestaña.");return;}
  Request r=new Request(tab,view,page,url,ua,cd,mime,photo);
  tab.downloads++;tab.revision++;
  view.onResume();
  a.trace.add(page,url,blob?"Blob":data?"Datos":"Web",0,mime,0,"Solicitud de descarga");
  if(data||hint!=null){r.resolve(hint);return;}
  String quoted=JSONObject.quote(url);
  String pin=blob&&DownloadOrigin.same(page,url.substring(5))?"window.__docaiPinFile?.("+quoted+");":"";
  // A busy renderer must not prevent a direct HTTP download.
  a.root.postDelayed(()->r.resolve(""),800);
  try{
   view.evaluateJavascript(pin+"window.__docaiFileName?.("+quoted+") || ''",raw->{
    String name="";
    try{if(raw!=null&&raw.length()<4096)name=new JSONArray("["+raw+"]").optString(0,"");}catch(JSONException ignored){}
    r.resolve(name);
   });
  }catch(RuntimeException e){r.resolve("");}
 }

 final class Request {
  final Main.Tab tab;
  final WebView view;
  final String page,url,ua,cd,mime;
  final long document;
  final boolean photo;
  boolean resolved,done;
  Request(Main.Tab t,WebView v,String p,String u,String agent,String disposition,String type,boolean photo){
   this.photo=photo;
   tab=t;view=v;page=p;url=u;ua=agent;cd=disposition;mime=type;document=t.document;
  }
  boolean valid(){
   return !a.isDestroyed()&&!a.isFinishing()&&view==tab.w&&document==tab.document&&page.equals(view.getUrl());
  }
  void finish(){
   if(done)return;
   done=true;tab.downloads--;
   if(tab.downloads==0&&view==tab.w&&tab!=a.current&&tab!=a.second&&!a.activity.pinned(tab))view.onPause();
  }
  void resolve(String hint){
   if(resolved)return;
   resolved=true;
   if(!valid()){finish();return;}
   if(url.startsWith("blob:")&&!DownloadOrigin.same(page,url.substring(5))&&tab.frameOffers!=null){
    // Native notification and frame message can arrive in either order.
    if(!tab.frameOffers.containsKey(url)){
     a.root.postDelayed(()->prepare(hint),350);
     return;
    }
   }
   prepare(hint);
  }
  void prepare(String hint){
   if(done||!valid()){finish();return;}
   boolean web=url.regionMatches(true,0,"https:",0,6);
   if(tab.frameOffers!=null&&tab.frameOffers.containsKey(url))
    hint=FileIdentity.better(hint,tab.frameOffers.get(url).name);
   if(web&&!photo&&tab==a.current&&a.prefs.getBoolean("browserFiles",false)&&DirectDownload.automatic(url)&&a.downloadBrowser(url)){finish();return;}
   String fallback=web?FileIdentity.fromUrl(url):"";
   String name=DownloadName.choose(hint,cd,fallback);
   if(name.isEmpty())name=DownloadName.clean(URLUtil.guessFileName(web?url:"https://local.invalid/archivo",null,mime));
   final String file=FileIdentity.typed(name.isEmpty()?"archivo.bin":name,mime);
   if(web&&!photo&&!DownloadOrigin.session(page,url)&&!DirectDownload.release(url)){
    new InkDialog.Builder(a).setTitle("Descarga externa").setMessage(tab.s.name+" → "+Uri.parse(url).getHost())
     .setNegativeButton("Cancelar",(d,i)->finish()).setOnCancelListener(d->finish())
     .setNeutralButton("Usar navegador",(d,i)->{finish();a.downloadBrowser(url);})
     .setPositiveButton("Continuar",(d,i)->start(file)).show();
   }else start(file);
  }
  void start(String file){
   if(done||!valid()){finish();return;}
   LocalFile target=new LocalFile(a,view,file,mime);
   if(url.startsWith("blob:")&&!DownloadOrigin.same(page,url.substring(5))){
    FrameFile frame=tab.frameOffers==null?null:tab.frameOffers.get(url);
    if(frame!=null&&frame.view==view&&frame.reading==null&&DownloadOrigin.same(page,tab.s.url)){
     target.frame=frame;
     frame.reading=target;
    }
   }
   target.start(tab,url,photo,ua,this::finish);
  }
 }
}
