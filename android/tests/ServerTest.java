package es.doca.ia;
import com.sun.net.httpserver.HttpServer;
import java.net.*;
import org.json.*;
import java.nio.charset.StandardCharsets;
public class ServerTest {
 public static void main(String[] args)throws Exception{
  if(Ollama.valid("http://server.local")||Ollama.valid("https://a@b")||!Ollama.valid("https://example.org"))throw new AssertionError();
  HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
  server.createContext("/api/chat",x->{
   JSONObject q=new JSONObject(new String(x.getRequestBody().readAllBytes(),StandardCharsets.UTF_8));
   JSONArray arr=q.getJSONArray("messages");
   boolean valid=arr.length()==4&&arr.getJSONObject(0).getString("content").equals("Persona")&&arr.getJSONObject(2).getString("role").equals("assistant")&&!q.getBoolean("think");
   String data="{\"message\":{\"content\":\"sí\"},\"done\":false}\n{\"done\":true,\"prompt_eval_count\":31,\"eval_count\":1}\n";
   byte[] out=data.getBytes(StandardCharsets.UTF_8);x.sendResponseHeaders(valid?200:400,out.length);x.getResponseBody().write(out);x.close();
  });server.start();
  try{
   Ollama o=new Ollama();int n=o.chat("http://127.0.0.1:"+server.getAddress().getPort(),Ollama.PREFIX+"gemma3:1b",new String[]{"Persona","Pregunta","Respuesta","Siguiente"},4096,512,50,2,(a,t)->{});
   if(n!=1||o.used!=31||!o.content.equals("sí"))throw new AssertionError();
   System.out.println("Ollama simulated host, roles and streaming OK");
  }finally{server.stop(0);}
 }
}
