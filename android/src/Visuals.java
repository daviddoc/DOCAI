package es.doca.ia;
import android.widget.*;
import android.webkit.WebView;
import android.content.SharedPreferences;
import org.json.JSONObject;
import java.util.*;

final class Visuals {
 static final Map<String,String> labels=new LinkedHashMap<>();
 static {
  labels.put("chatgpt.com","ChatGPT");labels.put("gemini.google.com","Gemini");
  labels.put("claude.ai","Claude");labels.put("copilot.cloud.microsoft","Copilot");
  labels.put("notebooklm.google.com","NotebookLM");labels.put("chat.deepseek.com","DeepSeek");
  labels.put("chat.mistral.ai","Mistral Le Chat");labels.put("aistudio.google.com","Google AI Studio");
 }
 final Main a;String script;
 Visuals(Main main){a=main;}
 String host(Main.Site s){return android.net.Uri.parse(s.url).getHost();}
 boolean enabled(String h){return a.prefs.getBoolean("visual:"+h,false);}
 void apply(Main.Tab t){
  WebView w=t.w;if(w==null||!t.scripts())return;
  String h=host(t.s);
  if(!labels.containsKey(h)||!("https://"+h).equals(a.origin(w.getUrl())))return;
  boolean on=enabled(h);if(!on&&!t.styled)return;
  if(script==null)script=a.js("mobile.js");
  t.styled=on;
  w.evaluateJavascript("("+script+")("+JSONObject.quote(h)+","+on+")",result->{
   if("\"blocked\"".equals(result)&&a.current==t&&w==t.w)a.toast("La página bloqueó el estilo. Se mantiene la vista original.");
  });
 }
 void change(String h,boolean on){
  a.change().putBoolean("visual:"+h,on).apply();
  for(Main.Tab t:a.tabs)if(h.equals(host(t.s)))apply(t);
 }
 void reset(){
  SharedPreferences.Editor ed=a.change();for(String h:labels.keySet())ed.remove("visual:"+h);
  ed.apply();for(Main.Tab t:a.tabs)apply(t);
  a.toast("Se han desactivado todas las adaptaciones");
 }
 void quick(LinearLayout l,Main.Site s){
  String h=host(s);if(!labels.containsKey(h))return;
  boolean on=enabled(h);
  a.entry(l,0xe89f,on?"Volver al diseño original":"Probar diseño móvil · "+labels.get(h),()->{
   change(h,!on);a.dismiss();a.toast(on?"Diseño original":"Adaptación activa · vuelve a ⋮ para deshacer");
  });
 }
 void settings(){
  LinearLayout l=a.page("Adaptaciones visuales");
  l.addView(a.label("Opcionales por servicio. Ajustan lectura, código, escritura y botones compatibles. Si algo se ve mal, vuelve a la vista original desde ⋮ sin recargar la web.",15,false));
  l.addView(a.button("Desactivar todas",()->{reset();settings();},true));
  a.heading(l,"Diseño móvil por servicio");
  for(String host:labels.keySet()){
   CheckBox b=a.check(labels.get(host));b.setChecked(enabled(host));
   b.setOnCheckedChangeListener((v,on)->change(host,on));l.addView(b);a.line(l,false);
  }
  l.addView(a.label("Solo se aplican si coinciden el dominio y los elementos previstos. No se exportan al compartir la configuración.",14,false));
 }
}
