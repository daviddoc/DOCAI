package es.doca.ia;
import java.io.*;
public class IdentityTest{
 public static void main(String[] args)throws Exception{
  String path="https://test.invalid/content?filename=Mi%20aplicaci%C3%B3n.apk";
  assert DownloadName.choose("content.txt","attachment; filename=archivo.bin",FileIdentity.fromUrl(path)).equals("Mi aplicación.apk");
  assert DownloadName.choose("content.txt","attachment; filename*=UTF-8''versi%C3%B3n.apk","archivo.bin").equals("versión.apk");
  assert FileIdentity.typed("content.txt",DownloadAction.APK).equals("Aplicación.apk");
  assert FileIdentity.typed("a58bcdef023456789abcdef.bin","audio/x-wav").equals("Audio.wav");
  assert FileIdentity.rename("Grabación.bin","wav").equals("Grabación.wav");
  assert FileIdentity.wave("RIFF1234WAVE".getBytes());
  assert !FileIdentity.wave("RIFF1234WEBP".getBytes());
  assert FileIdentity.apk(new File(args[0]));
  assert !FileIdentity.apk(new File(args[1]));
  assert !FileIdentity.apk(new File("README.md"));
  assert FileIdentity.image("RIFF1234WEBP".getBytes()).equals("webp");
  assert FileIdentity.image(new byte[]{-1,-40,-1,0}).equals("jpg");
  assert FileIdentity.image(new byte[]{-119,80,78,71,13,10,26,10}).equals("png");
  assert FileIdentity.image("<html>login</html>".getBytes()).isEmpty();
  assert FileIdentity.image("RIFF1234WAVE".getBytes()).isEmpty();
  assert FileIdentity.media("%PDF-1.6".getBytes()).equals("pdf");
  assert FileIdentity.media("0000ftypisom".getBytes()).equals("mp4");
  assert FileIdentity.media("0000ftypM4A ".getBytes()).equals("m4a");
  assert FileIdentity.media("OggS".getBytes()).equals("ogg");
  assert FileIdentity.media("fLaC".getBytes()).equals("flac");
  assert FileIdentity.media("<html>".getBytes()).isEmpty();
  for(String[] pair:new String[][]{{"word/document.xml","docx"},{"xl/workbook.xml","xlsx"},{"ppt/presentation.xml","pptx"}}){
   File tmp=File.createTempFile("office",".bin");
   try(java.util.zip.ZipOutputStream z=new java.util.zip.ZipOutputStream(new FileOutputStream(tmp))){
    z.putNextEntry(new java.util.zip.ZipEntry("[Content_Types].xml"));
    z.putNextEntry(new java.util.zip.ZipEntry(pair[0]));
   }
   assert FileIdentity.office(tmp).equals(pair[1]);tmp.delete();
  }
  System.out.println("Identity OK");
 }
}
