package es.doca.ia;
import java.util.LinkedHashMap;

// A tab owns its recent signals. Never retain data: payloads or unbounded URLs.
final class DownloadSignals {
 private final LinkedHashMap<String,Long> recent=new LinkedHashMap<>();
 void clear(){recent.clear();}
 boolean accept(String url,long now){
  if(url.startsWith("data:")||url.length()>8192)return true;
  recent.values().removeIf(time->now-time>=2000);
  Long last=recent.get(url);
  if(last!=null&&now-last<(url.startsWith("blob:")?2000:500))return false;
  recent.remove(url);
  if(recent.size()>=16)recent.remove(recent.keySet().iterator().next());
  recent.put(url,now);
  return true;
 }
}
