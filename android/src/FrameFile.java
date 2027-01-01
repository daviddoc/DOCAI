package es.doca.ia;
import android.webkit.WebView;
import androidx.webkit.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;

// One endpoint per frame. An offer alone cannot create a download or open a dialog.
final class FrameFile {
 final String url;
 final JavaScriptReplyProxy proxy;
 final WebView view;
 volatile LocalFile reading;
 int size;
 String name="";
 FrameFile(WebView v,String u,JavaScriptReplyProxy p){view=v;url=u;proxy=p;}
 static String clean(String u){int i=u.indexOf('#');return i<0?u:u.substring(0,i);}
 static boolean valid(String src,String u){
  if(u==null||u.length()>300||!u.startsWith("blob:"))return false;
  if(u.startsWith("blob:null/"))return u.matches("blob:null/[a-fA-F0-9-]{36}")&&
   ("null".equals(src)||"".equals(src)||"about:blank".equals(src)||!DownloadOrigin.host(src).isEmpty());
  return DownloadOrigin.same(src,u.substring(5))&&!DownloadOrigin.host(src).isEmpty();
 }
 static void install(Main a,Main.Tab tab,WebView w){
  if(!BinaryPipe.supported())return;
  // Sandbox origins cannot be listed in advance. No API for accessing the parent,
  // cookies, network or filesystem. Only reply to the proxy offering its own ID.
  Set<String> allowed=Collections.singleton("*");
  Map<String,FrameFile> offers=new LinkedHashMap<>();
  try{
   WebViewCompat.addWebMessageListener(w,"docaiFrame",allowed,(v,msg,src,main,reply)->{
    if(main||tab.w!=v||!DownloadOrigin.same(v.getUrl(),tab.s.url))return;
    if(msg.getType()==WebMessageCompat.TYPE_STRING){
     String u=msg.getData();
     if(u!=null&&u.startsWith("!")){
      for(FrameFile f:offers.values()){
       LocalFile file=f.reading;
       if(f.proxy==reply&&file!=null&&u.equals("!"+file.id))file.packets.offer(new byte[0]);
      }
      return;
     }
     if(u!=null&&u.startsWith("[")&&u.length()<4096){
      try{
       JSONArray meta=new JSONArray(u);
       FrameFile f=offers.get(meta.getString(0));
       if(f!=null&&f.proxy==reply&&f.reading==null)f.name=DownloadName.clean(meta.getString(1));
      }catch(org.json.JSONException ignored){}
      return;
     }
     if(!valid(String.valueOf(src),u))return;
     FrameFile old=offers.get(u);
     if(old!=null&&(old.reading!=null||old.proxy!=reply))return;
     if(offers.size()>=16){
      String idle=null;
      for(FrameFile f:offers.values())if(f.reading==null){idle=f.url;break;}
      if(idle==null)return;
      offers.remove(idle);
     }
     FrameFile f=new FrameFile(v,u,reply);offers.put(u,f);
     java.lang.ref.WeakReference<FrameFile> ref=new java.lang.ref.WeakReference<>(f);
     v.postDelayed(()->{FrameFile found=ref.get();if(found!=null&&found.reading==null)offers.remove(u,found);},120000);
    }else{
     byte[] packet=msg.getArrayBuffer();
     if(packet==null||packet.length<50||packet.length>196658)return;
     for(FrameFile f:offers.values()){
      LocalFile file=f.reading;
      if(file!=null&&f.proxy==reply&&file.page.equals(v.getUrl())&&!file.job.cancelled&&file.id.equals(new String(packet,0,42,StandardCharsets.US_ASCII))){
       file.packets.offer(packet);return;
      }
     }
    }
   });
   String script=a.js("frame-download.js");
   if(DownloadOrigin.same(tab.s.url,"https://gemini.google.com"))
    script=script.replace("const keepImages=false;","const keepImages=true;");
   WebViewCompat.addDocumentStartJavaScript(w,script,allowed);
   tab.frameOffers=offers;
  }catch(RuntimeException|LinkageError ignored){}
 }
 void request(LocalFile file,int sequence){
  file.owner.runOnUiThread(()->{
   if(reading!=file||file.job.cancelled||!file.page.equals(view.getUrl()))return;
   try{proxy.postMessage(new JSONArray().put(url).put(file.id).put(sequence).toString());}catch(RuntimeException ignored){file.packets.offer(new byte[0]);}
  });
 }
}
