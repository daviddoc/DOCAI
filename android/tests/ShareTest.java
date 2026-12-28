package es.doca.ia;
public class ShareTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args){
  check(ShareRules.matches("application/pdf","a.pdf",new String[]{"application/pdf,image/*"}));
  check(ShareRules.matches("image/jpeg","a.jpg",new String[]{"image/*"}));
  check(!ShareRules.matches("application/pdf","a.pdf",new String[]{"image/*"}));
  check(ShareRules.matches("","a.DOCX",new String[]{".docx"}));
  check(ShareRules.matches("text/plain","a.txt",new String[]{""}));
  check(ShareRules.local("image/png","a.png")&&ShareRules.local("","a.odt"));
  check(!ShareRules.local("application/zip","a.zip"));
  check(!ShareRules.same("","")&&!ShareRules.same("https://chatgpt.com","https://chatgpt.com.example.org"));
  check(ShareRules.same("https://chatgpt.com","https://chatgpt.com"));
  System.out.println("Tipos, archivos y destino web OK");
 }
}
