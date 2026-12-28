package es.doca.ia;
public class DownloadActionTest{
 public static void main(String[] args){
  assert DownloadAction.APK.equals(DownloadAction.type("DOC.AI-0.15.2-arm64.apk","application/octet-stream"));
  assert DownloadAction.APK.equals(DownloadAction.type("Mi aplicación.APK",null));
  assert DownloadAction.APK.equals(DownloadAction.type("archivo.bin",DownloadAction.APK+"; charset=utf-8"));
  assert "application/zip".equals(DownloadAction.type("texto.apk.zip","application/zip"));
  assert "application/pdf".equals(DownloadAction.type("Guía.pdf","APPLICATION/PDF; charset=UTF-8"));
  assert "image/png".equals(DownloadAction.type("foto.png","image/png"));
  assert "*/*".equals(DownloadAction.type("archivo",null));
  assert "*/*".equals(DownloadAction.type("archivo.bin","application/octet-stream"));
  System.out.println("Acciones de descarga OK");
 }
}
