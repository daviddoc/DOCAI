package es.doca.ia;
import java.net.URI;
import java.util.Locale;

final class DirectDownload {
 // Never reconstruct a signed URL, strip query parameters or forward a chat URL as a fallback.
 static boolean automatic(String url){
  String host=DownloadOrigin.host(url);
  if(host.isEmpty())return false;
  String path=URI.create(url).getRawPath().toLowerCase(Locale.ROOT);
  if(host.equals("github.com"))
   return path.matches("/[^/]+/[^/]+/releases/(download/[^/]+|latest/download)/[^/]+");
  return host.equals("release-assets.githubusercontent.com")||
   (path.endsWith(".apk")&&!path.contains("/blob/"));
 }
 static boolean artifact(String url){
  if(!"github.com".equals(DownloadOrigin.host(url)))return false;
  return URI.create(url).getRawPath().matches("/[A-Za-z0-9-]+/[A-Za-z0-9_.-]+/(?:actions/runs/[0-9]+|suites/[0-9]+|actions)/artifacts/[0-9]+/?");
 }
 static boolean release(String url){
  return "github.com".equals(DownloadOrigin.host(url))&&automatic(url);
 }
 // Suggest only for unsigned GitHub release links. Never rewrite a signed asset URL.
 static String suggestedApk(String url){
  if(!release(url)||!url.endsWith(".apkapk"))return null;
  URI uri=URI.create(url);
  if(uri.getRawQuery()!=null||uri.getRawFragment()!=null)return null;
  return url.substring(0,url.length()-3);
 }
 static boolean completeLink(String url){
  return url!=null&&url.length()<=32768&&!DownloadOrigin.host(url).isEmpty();
 }
}
