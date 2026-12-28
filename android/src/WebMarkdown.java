package es.doca.ia;
import android.webkit.WebView;
import java.io.*;
import java.util.UUID;
import org.json.JSONArray;

final class WebMarkdown {
 final Main a;final Main.Tab tab;final WebView web;
 final String url,service,me,key="docai_"+UUID.randomUUID().toString().replace("-",""),ref="window."+key;
 final Runnable timeout=()->stop("La web tardó demasiado. Vuelve a intentarlo.");
 InkDialog progress;
 int count,index,offset;
 boolean stopped,partial;
 String reason;
 File file;
 Writer out;
 WebMarkdown(Main owner){
  a=owner;tab=a.current;web=tab.w;url=web.getUrl();service=tab.s.name;me=a.user();
 }
 void start(){
  if(url==null||!url.startsWith("https://")){a.toast("Abre una conversación primero");return;}
  progress=new InkDialog.Builder(a).setTitle("Preparando Markdown").setMessage("Buscando mensajes anteriores…")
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
  if(!a.isDestroyed()&&web==tab.w)web.evaluateJavascript("(()=>{"+ref+"?.cancel?.();delete "+ref+"})()",null);
  if(out!=null)try{out.close();}catch(IOException ignored){}
  if(file!=null)file.delete();
  if(error!=null&&!a.isDestroyed())a.toast(error);
 }
 void poll(){
  if(!valid())return;
  web.evaluateJavascript("(()=>{const s="+ref+";return s?[s.done,s.count,s.partial,s.title,s.error,s.reason,s.phase]:null})()",raw->{
   if(!valid())return;
   try{
    JSONArray info=new JSONArray(raw);
    count=info.getInt(1);
    if(!info.getBoolean(0)){
     progress.setMessage(info.optString(6,"Buscando el inicio…")+" · "+count+" mensajes");
     a.root.postDelayed(this::poll,300);return;
    }
    if(info.optBoolean(4))throw new IOException();
    if(count==0){stop("No se reconocieron mensajes en esta web. Abre el chat e inténtalo de nuevo.");return;}
    partial=info.optBoolean(2);reason=info.optString(5,"");
    String title=info.optString(3,"").trim().replace('\n',' ');
    if(title.isEmpty())title="Conversación";
    file=MarkdownFile.create(a,service+" - "+title);
    out=new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file),"UTF-8"));
    out.write("# "+title+"\n\n");read();
   }catch(Exception e){stop("No se pudo leer la conversación de esta web.");}
  });
 }
 void read(){
  if(!valid())return;
  web.evaluateJavascript(ref+"?.take("+index+","+offset+")",raw->{
   if(!valid())return;
   try{
    JSONArray piece=new JSONArray(raw);
    String role=piece.getString(0),text=piece.getString(1);
    if(text.isEmpty())throw new IOException();
    if(offset==0)out.write("## "+("user".equals(role)?me:"assistant".equals(role)?service:"Mensaje "+(index+1))+"\n\n");
    out.write(text);offset+=text.length();
    if(piece.getBoolean(2)){out.write("\n\n");index++;offset=0;}
    if(index<count){progress.setMessage("Escribiendo mensajes · "+index+" de "+count);read();return;}
    out.close();out=null;File ready=file;file=null;stop(null);
    MarkdownFile.offer(a,ready,count,(partial?"Posible exportación parcial. "+reason+"\n\n":"")+"Incluye el texto accesible de la rama abierta. La web puede ocultar mensajes antiguos. No se incluyen los archivos adjuntos ni se crea un enlace público.");
   }catch(Exception e){stop("Se interrumpió la exportación. Vuelve a intentarlo.");}
  });
 }
}
