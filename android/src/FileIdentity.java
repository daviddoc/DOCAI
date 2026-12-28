package es.doca.ia;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

final class FileIdentity {
 static String stem(String s){int i=s.lastIndexOf('.');return i>0?s.substring(0,i):s;}
 static boolean opaque(String name){
  return stem(name).matches("(?i)(?:content|archivo|download|file|blob|audio|attachment|unnamed|unknown|descarga|[0-9a-f-]{16,}|(?=[a-z0-9_-]*[0-9])[a-z0-9_-]{24,}|[0-9]{10,})");
 }
 static boolean generic(String name){
  String low=name.toLowerCase(Locale.ROOT);
  return low.isEmpty()||!low.contains(".")||low.endsWith(".bin")||low.endsWith(".dat")||
   (opaque(name)&&low.matches(".*\\.(txt|html?|php|aspx?)"));
 }
 static String better(String a,String b){
  if(b==null||b.isEmpty())return a;
  if(a==null||a.isEmpty())return b;
  int i=(generic(a)?0:4)+(opaque(a)?0:2)+(a.contains(".")?1:0);
  int j=(generic(b)?0:4)+(opaque(b)?0:2)+(b.contains(".")?1:0);
  if(generic(a)&&!opaque(a)&&opaque(b)&&b.matches("(?i).+\\.(wav|apk)"))return rename(a,b.substring(b.lastIndexOf('.')+1).toLowerCase(Locale.ROOT));
  return j>i?b:a;
 }
 static String fromUrl(String url){
  String name="";
  try{
   URI u=new URI(url);
   if(!"https".equalsIgnoreCase(u.getScheme()))return "";
   String q=u.getRawQuery();
   if(q!=null&&q.length()<=32768)for(String item:q.split("&")){
    String[] pair=item.split("=",2);if(pair.length!=2)continue;
    if(pair[0].matches("(?i)filename|file_name|name|download|file|title|response-content-disposition|rscd")){
     String value=URLDecoder.decode(pair[1],"UTF-8");
     if(pair[0].matches("(?i)response-content-disposition|rscd"))value=DownloadName.choose("",value,"");
     name=better(name,DownloadName.clean(value));
    }
   }
   String p=DownloadName.clean(u.getPath());
   if(p.matches("(?i).+\\.[a-z0-9]{1,10}")&&!p.matches("(?i).*\\.(php|asp|aspx|jsp)"))name=better(name,p);
  }catch(Exception ignored){}
  return name;
 }
 static String typed(String name,String mime){
  String t=mime==null?"":mime.split(";",2)[0].trim().toLowerCase(Locale.ROOT);
  if(generic(name)){
   if(t.equals(DownloadAction.APK))return rename(name,"apk");
   if(t.matches("audio/(x-)?(wav|wave)|audio/vnd.wave"))return rename(name,"wav");
  }
  return name;
 }
 static String rename(String name,String ext){
  if(name.toLowerCase(Locale.ROOT).endsWith("."+ext)&&(!opaque(name)||stem(name).length()>20&&stem(name).contains("-")&&!stem(name).matches("(?i)[0-9a-f-]+")))return name;
  String base=opaque(name)||name.isEmpty()?(ext.equals("wav")?"Audio":"Aplicación"):stem(name);
  return DownloadName.clean(base+"."+ext);
 }
 static String image(byte[] head){
  String s=new String(head,StandardCharsets.ISO_8859_1);
  if(s.startsWith("\211PNG\r\n\032\n"))return "png";
  if(s.startsWith("\377\330\377"))return "jpg";
  if(s.startsWith("RIFF")&&s.startsWith("WEBP",8))return "webp";
  if(s.startsWith("GIF87a")||s.startsWith("GIF89a"))return "gif";
  if(s.startsWith("ftypavif",4)||s.startsWith("ftypavis",4))return "avif";
  return "";
 }
 static String media(byte[] head){
  String s=new String(head,StandardCharsets.ISO_8859_1);
  if(s.startsWith("%PDF-"))return "pdf";
  if(s.startsWith("fLaC"))return "flac";
  if(s.startsWith("OggS"))return "ogg";
  if(s.startsWith("ID3")&&head.length>4&&head[3]>=2&&head[3]<=4)return "mp3";
  if(s.startsWith("ftyp",4)&&s.length()>=12){
   String brand=s.substring(8,12);
   if(brand.matches("M4A |M4B "))return "m4a";
   if(brand.matches("isom|iso[2-9]|mp4[12]|avc1|M4V "))return "mp4";
  }
  if(s.startsWith("\032E\337\243")&&s.contains("webm"))return "webm";
  return "";
 }
 static String office(File f){
  try(ZipFile zip=new ZipFile(f)){
   if(zip.getEntry("[Content_Types].xml")==null)return "";
   if(zip.getEntry("word/document.xml")!=null&&zip.getEntry("word/vbaProject.bin")==null)return "docx";
   if(zip.getEntry("xl/workbook.xml")!=null&&zip.getEntry("xl/vbaProject.bin")==null)return "xlsx";
   if(zip.getEntry("ppt/presentation.xml")!=null&&zip.getEntry("ppt/vbaProject.bin")==null)return "pptx";
  }catch(IOException ignored){}
  return "";
 }
 static boolean wave(byte[] head){
  String s=new String(head,StandardCharsets.ISO_8859_1);
  return (s.startsWith("RIFF")||s.startsWith("RF64")||s.startsWith("RIFX")||s.startsWith("BW64"))&&s.startsWith("WAVE",8);
 }
 static boolean apk(File file){
  try(ZipFile zip=new ZipFile(file)){
   ZipEntry manifest=zip.getEntry("AndroidManifest.xml");
   if(manifest==null)return false;
   try(InputStream in=zip.getInputStream(manifest)){
    return in.read()==3&&in.read()==0&&in.read()==8&&in.read()==0;
   }
  }catch(IOException e){return false;}
 }
}
