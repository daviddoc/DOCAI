package es.doca.ia;
import android.webkit.WebView;
import androidx.webkit.*;
import java.util.Collections;
import java.util.concurrent.*;
import java.nio.charset.StandardCharsets;

// The web page cannot initiate a save. Only a live, confirmed transfer receives packets.
final class BinaryPipe {
 private final ConcurrentMap<String,LocalFile> open=new ConcurrentHashMap<>();
 static boolean supported(){
  try{return WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)&&
   WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_ARRAY_BUFFER);}
  catch(RuntimeException|LinkageError failure){return false;}
 }
 void attach(WebView web,String origin){
  if(!supported()||origin.isEmpty())return;
  try{
   WebViewCompat.addWebMessageListener(web,"docaiBytes",Collections.singleton(origin),(v,msg,src,main,reply)->{
    if(!main||v!=web||!DownloadOrigin.same(origin,src.toString()))return;
    if(msg.getType()!=WebMessageCompat.TYPE_ARRAY_BUFFER)return;
    byte[] packet=msg.getArrayBuffer();
    if(packet==null||packet.length<46||packet.length>46+196608)return;
    LocalFile f=open.get(new String(packet,0,42,StandardCharsets.US_ASCII));
    if(f==null||f.view!=v||!f.page.equals(v.getUrl())||f.job.cancelled||!DownloadOrigin.same(f.page,origin))return;
    f.packets.offer(packet);
   });
  }catch(RuntimeException|LinkageError ignored){}
 }
 void register(LocalFile file){open.put(file.id,file);}
 void release(LocalFile file){open.remove(file.id,file);file.packets.clear();}
}
