package es.doca.ia;
public class DownloadNameTest{
 public static void main(String[] args){
  String apk="DOC.AI-0.14.2-arm64.apk";
  assert DownloadName.choose(apk,"attachment; filename=archivo.bin","archivo.bin").equals(apk);
  assert DownloadName.choose("", "attachment; filename=\"Mi versión.apk\"","archivo.bin").equals("Mi versión.apk");
  assert DownloadName.choose("", "attachment; filename=x; filename*=UTF-8''versi%C3%B3n+1.apk","archivo.bin").equals("versión+1.apk");
  assert DownloadName.clean("../foo/"+apk).equals(apk);
  assert DownloadName.clean("a".repeat(300)+".apk").endsWith(".apk");
  assert DownloadName.type(apk,"application/octet-stream").equals("application/vnd.android.package-archive");
  System.out.println("DownloadName OK");
 }
}
