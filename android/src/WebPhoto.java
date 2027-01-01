package es.doca.ia;
import android.webkit.*;
import java.util.*;
import java.net.URI;
import java.io.*;
import org.json.*;

final class WebPhoto {
 static boolean page(WebView w){return w!=null&&DownloadOrigin.same(w.getUrl(),w.getUrl());}
 static boolean allowed(WebView w,String url){
  try{
   if(url.startsWith("blob:"))return DownloadOrigin.same(w.getUrl(),url.substring(5));
   URI u=URI.create(url);
   return "https".equals(u.getScheme())&&u.getUserInfo()==null&&u.getHost()!=null&&(u.getPort()==-1||u.getPort()==443);
  }catch(Exception e){return false;}
 }
 static boolean press(Main a,Main.Tab t,WebView w){
  if(t!=a.current||w!=t.w||!page(w))return false;
  WebView.HitTestResult hit=w.getHitTestResult();
  if(hit==null||hit.getType()!=WebView.HitTestResult.IMAGE_TYPE||!allowed(w,hit.getExtra()))return false;
  confirm(a,t,w,hit.getExtra());return true;
 }
 static void choose(Main a,Main.Tab t,WebView w,boolean retry){
  if(a.isDestroyed()||a.isFinishing()||a.current!=t||t.w!=w||!page(w))return;
  String pageUrl=w.getUrl();
  w.evaluateJavascript("("+a.js("visible-images.js")+")()",raw->{
   if(a.isDestroyed()||a.isFinishing()||a.current!=t||t.w!=w||!pageUrl.equals(w.getUrl()))return;
   ArrayList<String> urls=new ArrayList<>(),labels=new ArrayList<>();
   try{
    JSONArray items=new JSONArray(raw);
    for(int i=0;i<items.length()&&i<12;i++){
     JSONArray item=items.getJSONArray(i);String url=item.getString(0);
     if(!allowed(w,url))continue;
     labels.add("Imagen "+(urls.size()+1)+" · "+item.getInt(1)+" × "+item.getInt(2)+"\n"+item.optString(3));urls.add(url);
    }
   }catch(Exception ignored){}
   if(urls.isEmpty()){a.toast("Abre la foto en la conversación y elige ⋮ → Guardar imagen visible.");return;}
   new InkDialog.Builder(a).setTitle("Guardar imagen visible")
    .setMessage((retry?"No se pudo leer el original. ":"")+"Elige la foto de arriba abajo. La vista previa puede tener menos resolución.")
    .setItems(labels.toArray(new String[0]),(d,i)->{if(t.w==w&&pageUrl.equals(w.getUrl()))confirm(a,t,w,urls.get(i));})
    .setNegativeButton("Cancelar",null).show();
  });
 }
 static void confirm(Main a,Main.Tab t,WebView w,String url){
  if(t!=a.current||w!=t.w||!page(w)||!allowed(w,url))return;
  String pageUrl=w.getUrl();
  String base=DownloadName.clean(t.s.name)+"-"+new java.text.SimpleDateFormat("yyyyMMdd-HHmmss",Locale.ROOT).format(new Date());
  new InkDialog.Builder(a).setTitle("Guardar imagen de "+t.s.name)
   .setMessage((url.startsWith("https:")?URI.create(url).getHost()+"\n\n":"")+"Se guardará la imagen mostrada en Descargas. Puede tener menos resolución que el original.")
   .setNegativeButton("Cancelar",null).setPositiveButton("Guardar",(d,i)->{
    if(t!=a.current||w!=t.w||!pageUrl.equals(w.getUrl()))return;
    a.toast("Guardando imagen…");
    a.files.request(t,url,null,null,"image/png",base+".png",true);
   }).show();
 }
}
