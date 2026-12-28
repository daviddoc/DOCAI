package es.doca.ia;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.*;

final class DownloadFormat {
 static String suggest(String file,String mime,byte[] prefix,int count,boolean remote)throws java.io.IOException{
  String text=new String(prefix,0,count,StandardCharsets.UTF_8).replaceFirst("^\uFEFF","").trim();
  String lower=text.toLowerCase(Locale.ROOT);
  String type=mime==null?"":mime.split(";",2)[0].trim().toLowerCase(Locale.ROOT);
  boolean html=lower.matches("(?s)^(?:<!--.*?-->\\s*)?<(?:!doctype\\s+html|html|head|body)\\b.*");
  boolean json=lower.startsWith("{")||lower.startsWith("[");
  if(remote&&(html&&Pattern.compile("(?is)<title[^>]*>\\s*(?:sign in|login|log in|iniciar sesión|access denied|just a moment|unauthorized|forbidden|403 forbidden|404 not found)\\b").matcher(lower).find()
     ||json&&lower.matches("(?s)^\\{\\s*\"(?:error|detail|message)\"\\s*:\\s*.{0,180}(unauthorized|forbidden|access denied|login required|not authenticated|token expired|session expired).*")))
   throw new java.io.IOException("El servidor solicita acceso o ha devuelto un error. Revisa la sesión.");
  if(!FileIdentity.generic(file)&&!file.matches("(?i)(?:code|código|codigo|snippet|untitled|document|output)\\.txt"))return file;
  String ext="";
  if(html)ext="html";
  else if(lower.matches("(?s)^(?:<\\?xml[^>]*>\\s*)?<svg\\b.*"))ext="svg";
  else if(lower.startsWith("<?xml"))ext="xml";
  else if(json&&(type.endsWith("json")||lower.matches("(?s)^\\{\\s*\"[^\"]+\"\\s*:.*\\}$")))ext="json";
  else if(lower.startsWith("%pdf-"))ext="pdf";
  else if(text.indexOf(0)<0){
   switch(type){
    case "text/html":ext="html";break;
    case "text/css":ext="css";break;
    case "application/javascript":case "text/javascript":ext="js";break;
    case "text/csv":ext="csv";break;
    case "text/markdown":ext="md";break;
    case "text/plain":if(FileIdentity.opaque(file))ext="txt";break;
   }
  }
  if(ext.isEmpty())return file.isEmpty()?"Archivo.bin":file;
  String base=FileIdentity.opaque(file)?"Archivo":FileIdentity.stem(file);
  if(html&&FileIdentity.opaque(file)){
   Matcher title=Pattern.compile("(?is)<title\\b[^>]*>([^<]{1,512})</title\\s*>").matcher(text);
   if(title.find()){
    String value=title.group(1).replace("&amp;","&").replaceAll("[/\\\\]","-").replaceAll("\\s+"," ").trim();
    if(!value.isEmpty())base=value;
   }
  }
  return DownloadName.clean(base+"."+ext);
 }
}
