package es.doca.ia;
import java.net.URI;
final class DownloadOrigin {
 static boolean same(String first,String next){
  try{
   URI a=URI.create(first), b=URI.create(next);
   return "https".equalsIgnoreCase(a.getScheme())&&"https".equalsIgnoreCase(b.getScheme())
    &&a.getUserInfo()==null&&b.getUserInfo()==null&&a.getHost()!=null&&a.getHost().equalsIgnoreCase(b.getHost())
    &&(a.getPort()==-1?443:a.getPort())==(b.getPort()==-1?443:b.getPort());
  }catch(Exception e){return false;}
 }

 static String host(String url){
  try{
   URI u=URI.create(url);
   if(!"https".equalsIgnoreCase(u.getScheme())||u.getUserInfo()!=null||(u.getPort()!=-1&&u.getPort()!=443))return "";
   return u.getHost().toLowerCase(java.util.Locale.ROOT);
  }catch(Exception e){return "";}
 }
 // Select cookies for the actual destination at every hop. Never forward a previous Cookie header.
 static boolean session(String page,String target){
  if(same(page,target))return true;
  String dest=host(target);
  switch(host(page)){
   case "gemini.google.com":case "aistudio.google.com":case "notebooklm.google.com":
   case "flow.google.com":case "labs.google":
    return dest.endsWith(".googleusercontent.com");
   case "chatgpt.com":return dest.equals("files.oaiusercontent.com");
   case "claude.ai":return dest.equals("files.claude.ai");
   case "chat.mistral.ai":return dest.equals("files.mistral.ai");
   case "copilot.cloud.microsoft":case "copilot.microsoft.com":return dest.equals("copilot.microsoft.com");
   default:return false;
  }
 }

 static boolean completeRange(String value,long length){
  if(value==null||length<=0)return false;
  return value.trim().equalsIgnoreCase("bytes 0-"+(length-1)+"/"+length);
 }
}
