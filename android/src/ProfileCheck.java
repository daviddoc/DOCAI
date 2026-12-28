package es.doca.ia;
import android.app.*;
import android.webkit.*;
import android.os.*;
import java.util.UUID;

// Two synthetic profiles, the same reserved origin and independent session markers.
final class ProfileCheck {
 private final Ink host;
 private final Handler timer=new Handler(Looper.getMainLooper());
 private final WebView[] views=new WebView[2];
 private final String origin="https://check.invalid/";
 private final String marker=UUID.randomUUID().toString();
 private boolean finished;
 private int ready;
 ProfileCheck(Ink a){host=a;}
 void run(){
  try{
   timer.postDelayed(()->finish("No se pudo completar la comprobación."),10000);
   for(int i=0;i<2;i++){
    final int index=i;
    WebView w=views[i]=Profiles.open(host,"check_"+i,true);
    w.getSettings().setJavaScriptEnabled(true);w.getSettings().setDomStorageEnabled(true);
    w.getSettings().setBlockNetworkLoads(true);
    w.setWebViewClient(new WebViewClient(){
     boolean written;
     public void onPageFinished(WebView view,String u){
      if(finished||written)return;
      written=true;
      String value=marker+index;
      view.evaluateJavascript("(()=>{document.cookie='docia="+value+"; Secure; Path=/';localStorage.setItem('test','"+value+"');return true})()",x->{
       if(finished)return;
       if(!"true".equals(x)){finish("WebView no permitió guardar los marcadores de prueba.");return;}
       if(++ready==2)verify(0);
      });
     }
    });
    w.loadDataWithBaseURL(origin,"<html><body>DOC.AI</body></html>","text/html","UTF-8",null);
   }
  }catch(RuntimeException|LinkageError e){finish("La versión instalada de WebView no permitió comprobar los perfiles.");}
 }
 private void verify(int i){
  if(finished)return;
  String v=marker+i;
  views[i].evaluateJavascript("document.cookie==='docia="+v+"' && localStorage.getItem('test')==='"+v+"'",r->{
   if(finished)return;
   if(!"true".equals(r)){finish("No se pudo verificar el aislamiento. Revisa Android System WebView antes de iniciar sesión.");return;}
   if(i==0)verify(1);else finish("Los dos perfiles conservaron cookies y almacenamiento local distintos para el mismo dominio de prueba.");
  });
 }
 private void finish(String msg){
  if(finished)return;finished=true;timer.removeCallbacksAndMessages(null);
  for(WebView w:views)if(w!=null){w.stopLoading();w.destroy();}
  if(!host.isFinishing()&&!host.isDestroyed())new InkDialog.Builder(host).setTitle("Prueba de perfiles").setMessage(msg).setPositiveButton("Cerrar",null).show();
 }
}
