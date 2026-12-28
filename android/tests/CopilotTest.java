package es.doca.ia;
import java.nio.file.*;
public class CopilotTest {
 public static void main(String[] args)throws Exception{
  String url="https://copilot.cloud.microsoft/home?auth=2&home=1";
  String github="https://github.com/copilot";
  assert Files.readAllLines(Paths.get("assets/catalogo.txt")).contains("Copilot "+url.substring(8));
  assert Copilot.HOME.equals(url);
  assert Copilot.service(Copilot.OLD).equals(url);
  assert Copilot.restore(Copilot.OLD,"https://copilot.microsoft.com/").equals(url);
  assert Copilot.profile(url).equals(Copilot.OLD);
  assert Copilot.restore(url,Copilot.BASE).equals(url);
  assert Copilot.restore(url,Copilot.BASE+"/").equals(url);
  String chat="https://copilot.cloud.microsoft/chat/123";
  assert Copilot.restore(url,chat).equals(chat);
  assert Copilot.restore(github,github).equals(github);
  System.out.println("Copilot OK");
 }
}
