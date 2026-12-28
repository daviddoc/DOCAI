package es.doca.ia;
import java.util.Locale;
final class ShareRules {
 static boolean matches(String mime,String name,String[] types){
  if(types==null)return true;
  boolean specified=false;
  for(String group:types)if(group!=null)for(String raw:group.split(",")){
   String type=raw.trim().toLowerCase(Locale.ROOT);
   if(type.isEmpty())continue;specified=true;
   if(type.equals("*/*")||type.equals("*")||type.equals(mime))return true;
   if(type.startsWith(".")&&name.toLowerCase(Locale.ROOT).endsWith(type))return true;
   if(type.endsWith("/*")&&mime.startsWith(type.substring(0,type.length()-1)))return true;
  }
  return !specified;
 }
 static boolean image(String mime,String name){
  return mime.startsWith("image/")||name.toLowerCase(Locale.ROOT).matches(".*[.](jpg|jpeg|png|heic|heif|webp|gif|bmp)");
 }
 static boolean local(String mime,String name){
  return image(mime,name)||mime.startsWith("text/")||mime.equals("application/json")||mime.equals("application/pdf")||name.toLowerCase(Locale.ROOT).matches(".*[.](pdf|docx|odt|md|txt|csv|json|yaml|yml|xml|html|tsv|log)");
 }
 static boolean same(String expected,String actual){return expected!=null&&expected.startsWith("https://")&&expected.length()>8&&expected.equals(actual);}
}
