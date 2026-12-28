package es.doca.ia;
import java.io.ByteArrayOutputStream;
public class Gemma4{
 public static void main(String[] args)throws Exception{
  for(int mode:new int[]{1,2}){
   Engine.reset();
   ByteArrayOutputStream buf=new ByteArrayOutputStream();
   Engine e=new Engine(b->buf.write(b,0,b.length));e.reason=mode;e.compact=true;e.batch=128;
   int n=e.run(args[0],new String[]{"Eres un asistente en español.","En una clase hay 25 personas. 12 leen inglés, 15 francés y 4 no leen ninguno. ¿Cuántas leen los dos idiomas?"},4096,mode==1?40:70,4,0f);
   String raw=buf.toString("UTF-8");
   Parts parts=new Parts(raw,false);
   System.out.println("mode "+mode+" tokens "+n+" thoughtChars "+parts.thought.length()+" answerChars "+parts.answer.length()+" channel="+raw.contains("<|channel>"));
   if(n<1||mode==2&&!parts.thought.isEmpty())throw new AssertionError();
  }
  Engine.release();
 }
}
