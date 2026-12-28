package es.doca.ia;
public class FormatTest{
 static String check(String text,String name,String mime,boolean net)throws Exception{
  byte[] bytes=text.getBytes("UTF-8");
  return DownloadFormat.suggest(name,mime,bytes,bytes.length,net);
 }
 public static void main(String[] args)throws Exception{
  String html="<!DOCTYPE html>\n<html lang='es'><title>DOC Suite – Colección Completa</title>";
  assert check(html,"archivo.txt","text/plain",false).equals("DOC Suite – Colección Completa.html");
  assert check(html,"doc_suite.html","text/plain",true).equals("doc_suite.html");
  assert check("{\"ok\":true}","content.txt","application/json",true).equals("Archivo.json");
  assert check("xyz","muestra.xyz","application/octet-stream",true).equals("muestra.xyz");
  assert check("<html><title>Login</title>","demo.html","text/html",false).equals("demo.html");
  try{check("<html><title>Login</title>","archivo.txt","text/html",true);throw new AssertionError();}catch(java.io.IOException expected){}
  System.out.println("Formatos y errores de sesión OK");
 }
}
