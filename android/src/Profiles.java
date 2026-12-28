package es.doca.ia;
import android.content.Context;
import android.content.res.Configuration;
import android.view.ContextThemeWrapper;
import android.webkit.CookieManager;
import android.webkit.WebView;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;
import androidx.webkit.WebSettingsCompat;
import androidx.webkit.Profile;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

final class Profiles {
 static String key(String url){
  return "docia_"+UUID.nameUUIDFromBytes(("service:"+url).getBytes(StandardCharsets.UTF_8)).toString().replace("-","");
 }
 static boolean supported(){return WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE);}
 static WebView open(Context activity,String url,boolean dark){
  if(!supported())throw new UnsupportedOperationException();
  ContextThemeWrapper theme=new ContextThemeWrapper(activity,dark?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar);
  Configuration cfg=new Configuration();
  cfg.uiMode=dark?Configuration.UI_MODE_NIGHT_YES:Configuration.UI_MODE_NIGHT_NO;
  theme.applyOverrideConfiguration(cfg);
  WebView w=new WebView(theme);
  try{
   String name=key(url);
   WebViewCompat.setProfile(w,name);
   Profile profile=WebViewCompat.getProfile(w);
   if(!name.equals(profile.getName()))throw new IllegalStateException("Profile mismatch");
   w.setBackgroundColor(dark?0xff101113:0xffffffff);
   if(WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING))
    WebSettingsCompat.setAlgorithmicDarkeningAllowed(w.getSettings(),dark);
   return w;
  }catch(RuntimeException|LinkageError ex){w.destroy();throw ex;}
 }
 static CookieManager cookies(WebView w){return WebViewCompat.getProfile(w).getCookieManager();}
}
