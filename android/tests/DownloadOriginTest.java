package es.doca.ia;
public class DownloadOriginTest {
 public static void main(String[] args){
  String base="https://chatgpt.com/c/abc";
  for(String dest:new String[]{"https://chatgpt.com/download","https://CHATGPT.com:443/a"})
   if(!DownloadOrigin.same(base,dest))throw new AssertionError(dest);
  for(String dest:new String[]{"https://chatgpt.com:444/","http://chatgpt.com/","https://chatgpt.com.example.org","https://other.invalid","https://chatgpt.com@host.invalid/","https://user@chatgpt.com","blob:bad",null})
   if(DownloadOrigin.same(base,dest))throw new AssertionError(dest);
  String gemini="https://gemini.google.com/app", image="https://lh3.googleusercontent.com/path?token=redacted";
  if(!DownloadOrigin.session(gemini,image)||!DownloadOrigin.session(base,base))throw new AssertionError();
  for(String dest:new String[]{"https://googleusercontent.com.evil.example","http://lh3.googleusercontent.com","https://user@lh3.googleusercontent.com","https://lh3.googleusercontent.com:8443","https://evilgoogleusercontent.com","https://files.oaiusercontent.com"})
   if(DownloadOrigin.session(gemini,dest))throw new AssertionError(dest);
  if(DownloadOrigin.session(base,image)||DownloadOrigin.session("https://gemini.google.com.invalid",image))throw new AssertionError();
  assert DownloadOrigin.completeRange("bytes 0-9/10",10);
  assert !DownloadOrigin.completeRange("bytes 0-9/11",10);
  assert !DownloadOrigin.completeRange("bytes 1-9/10",9);
  System.out.println("Origen de descarga OK");
 }
}
