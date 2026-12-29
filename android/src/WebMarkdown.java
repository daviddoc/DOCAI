package es.doca.ia;
import android.app.Dialog;
import android.net.Uri;
import android.view.*;
import android.webkit.*;
import java.io.*;
import java.util.UUID;
import org.json.*;

final class WebMarkdown {
 final Main a;final Main.Tab tab;final WebView web;
 final String url,service,me,key="docai_"+UUID.randomUUID().toString().replace("-",""),ref="window."+key;
 final Runnable timeout=()->stop("La web tardó demasiado. Vuelve a intentarlo.");
 InkDialog progress;
 Dialog dialog;
 WebView preview;
 boolean stopped,started;
 File file;
 OutputStream out;
 WebMarkdown(Main owner){
  a=owner;tab=a.current;web=tab.w;url=web.getUrl();service=tab.s.name;me=a.user();
 }
 void start(){
  if(url==null||!url.startsWith("https://")){a.toast("Abre una conversación primero");return;}
  progress=new InkDialog.Builder(a).setTitle("Exportar conversación").setMessage("Buscando mensajes anteriores…")
   .setNegativeButton("Cancelar",(d,i)->stop(null)).setOnCancelListener(d->stop(null)).show();
  web.evaluateJavascript("("+a.js("conversation.js")+")('"+key+"')",r->poll());
  if(!stopped)a.root.postDelayed(timeout,300000);
 }
 boolean valid(){
  if(stopped)return false;
  if(a.isDestroyed()||a.isFinishing()||a.current!=tab||web!=tab.w||!url.equals(web.getUrl())){
   stop("La pestaña ha cambiado. Repite la exportación.");return false;
  }
  return true;
 }
 void stop(String error){
  if(stopped)return;
  stopped=true;a.root.removeCallbacks(timeout);progress.dismiss();
  if(dialog!=null)dialog.dismiss();
  if(preview!=null){preview.stopLoading();preview.destroy();}
  if(!a.isDestroyed()&&web==tab.w)web.evaluateJavascript("(()=>{"+ref+"?.cancel?.();delete "+ref+"})()",null);
  if(out!=null)try{out.close();}catch(IOException ignored){}
  if(file!=null)file.delete();
  if(error!=null&&!a.isDestroyed())a.toast(error);
 }
 void poll(){
  if(!valid())return;
  web.evaluateJavascript("(()=>{const s="+ref+";return s?[s.done,s.count,s.error,s.phase]:null})()",raw->{
   if(!valid())return;
   try{
    JSONArray info=new JSONArray(raw);
    if(!info.getBoolean(0)){
     progress.setMessage(info.optString(3,"Buscando el inicio…")+" · "+info.getInt(1)+" mensajes");
     a.root.postDelayed(this::poll,300);return;
    }
    if(info.optBoolean(2))throw new IOException();
    if(info.getInt(1)==0){stop("No se reconocieron mensajes en esta web.");return;}
    a.root.removeCallbacks(timeout);progress.dismiss();review();
   }catch(Exception e){stop("No se pudo leer la conversación de esta web.");}
  });
 }
 void review(){
  dialog=new Dialog(a,android.R.style.Theme_Material_NoActionBar);
  dialog.setOnDismissListener(d->stop(null));
  preview=new WebView(a);
  preview.setBackgroundColor(0xff191c20);
  WebSettings settings=preview.getSettings();
  settings.setJavaScriptEnabled(true);
  settings.setAllowFileAccess(false);
  settings.setBlockNetworkLoads(true);
  preview.setWebChromeClient(new WebChromeClient(){
   @Override public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> cb,FileChooserParams p){
    if(a.chooser!=null)a.cancelFile(a.chooser);
    a.chooser=cb;a.systemFile(cb,p);return true;
   }
  });
  preview.setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return true;}
   @Override public void onPageFinished(WebView w,String u){
    if(started||!valid())return;
    started=true;
    w.evaluateJavascript("init("+JSONObject.quote(service)+","+JSONObject.quote(me)+");true",r->tick());
   }
  });
  dialog.setContentView(preview);dialog.show();
  dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
  preview.loadDataWithBaseURL("https://docai.invalid/",a.js("export.html").replace("/*MARKED*/",a.js("marked.js")),"text/html","UTF-8",null);
 }
 void tick(){
  if(!valid())return;
  preview.evaluateJavascript("next()",raw->{
   if(!valid())return;
   try{
    if("null".equals(raw)){a.root.postDelayed(this::tick,180);return;}
    JSONArray msg=new JSONArray(raw);
    switch(msg.getString(0)){
     case "close":stop(null);break;
     case "get":
      web.evaluateJavascript(ref+"?.pull("+msg.getInt(1)+","+msg.getInt(2)+")",this::receive);break;
     case "save":
      if(out==null){
       String name=DownloadName.clean(msg.getString(1));
       if(!name.matches(".+\\.(md|html|zip)"))throw new IOException();
       file=new File(MarkdownFile.newDirectory(a),name);
       out=new BufferedOutputStream(new FileOutputStream(file));
      }
      out.write(android.util.Base64.decode(msg.getString(3),android.util.Base64.DEFAULT));
      if(!msg.getBoolean(4)){tick();return;}
      out.close();out=null;File ready=file;file=null;stop(null);
      int missing=msg.optInt(5);
      MarkdownFile.offer(a,ready,msg.getInt(2),(missing>0?"Recursos no disponibles: "+missing+". ":"")+
       (ready.getName().endsWith(".zip")?"Extrae el ZIP en tu carpeta de Obsidian.":"Guarda una copia o compártela con otra aplicación."));
      break;
     default:throw new IOException();
    }
   }catch(Exception e){stop("No se pudo preparar el archivo.");}
  });
 }
 void receive(String raw){
  if(!valid())return;
  if("false".equals(raw)){a.root.postDelayed(this::tick,100);return;}
  try{
   JSONArray part=new JSONArray(raw);
   preview.evaluateJavascript("receive("+JSONObject.quote(part.getString(0))+","+part.getBoolean(1)+")",r->tick());
  }catch(Exception e){stop("Se interrumpió la lectura de la conversación.");}
 }
}
