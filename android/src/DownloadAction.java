package es.doca.ia;
import java.util.Locale;

final class DownloadAction {
 static final String APK="application/vnd.android.package-archive";
 static String type(String name,String mime){
  String t=mime==null?"":mime.split(";",2)[0].trim().toLowerCase(Locale.ROOT);
  if(name.trim().toLowerCase(Locale.ROOT).endsWith(".apk"))return APK;
  if(t.equals(APK))return APK;
  return t.isEmpty()||t.equals("application/octet-stream")?"*/*":t;
 }
}
