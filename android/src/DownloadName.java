package es.doca.ia;
import java.util.Locale;
import java.util.regex.*;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

final class DownloadName {
 static String clean(String value){
  if(value==null)return "";
  String s=value.substring(1+Math.max(value.lastIndexOf('/'),value.lastIndexOf('\\')))
      .replaceAll("[\\p{Cc}\\p{Cf}<>:\"|?*]","_").trim().replaceAll("[. ]+$","");
  if(s.startsWith("."))s="_"+s;
  int i=s.lastIndexOf('.');
  String suffix=i>0&&s.length()-i<=20?s.substring(i):"";
  String base=s.substring(0,s.length()-suffix.length());
  if(s.getBytes(StandardCharsets.UTF_8).length<=230)return s;
  if(base.length()>230)base=base.substring(0,base.offsetByCodePoints(0,Math.min(230,base.codePointCount(0,base.length()))));
  while((base+suffix).getBytes(StandardCharsets.UTF_8).length>230)base=base.substring(0,base.offsetByCodePoints(base.length(),-1));
  return base+suffix;
 }
 static String choose(String link,String disposition,String fallback){
  String name=clean(link);
  String original=name;name="";
  if(disposition!=null){
   Matcher utf=Pattern.compile("(?i)(?:^|;)\\s*filename\\*\\s*=\\s*UTF-8'[^']*'([^;]+)").matcher(disposition);
   if(utf.find())try{name=clean(URLDecoder.decode(utf.group(1).trim().replace("+","%2B"),"UTF-8"));}catch(Exception ignored){}
   Matcher plain=Pattern.compile("(?i)(?:^|;)\\s*filename\\s*=\\s*(?:\"([^\"]*)\"|([^;]*))").matcher(disposition);
   if(name.isEmpty()&&plain.find())name=clean(plain.group(1)!=null?plain.group(1):plain.group(2));
  }
  return FileIdentity.better(FileIdentity.better(original,name),clean(fallback));
 }
 static String type(String file,String fallback){
  if(file.toLowerCase(Locale.ROOT).endsWith(".apk"))return "application/vnd.android.package-archive";
  if(file.toLowerCase(Locale.ROOT).endsWith(".wav"))return "audio/wav";
  int dot=file.lastIndexOf('.');
  String type=dot<0?null:android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.substring(dot+1).toLowerCase(Locale.ROOT));
  return type==null?fallback:type;
 }
}
