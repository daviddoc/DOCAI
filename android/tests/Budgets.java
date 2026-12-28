package es.doca.ia;
import java.nio.charset.StandardCharsets;
public class Budgets {
 public static void main(String[] args){
  Engine.reset();Engine e=new Engine(bytes->{});e.jinja=true;e.session=99;
  byte[] longText=" palabra".repeat(240).getBytes(StandardCharsets.UTF_8);
  String[] history={"Responde brevemente."," palabra".repeat(200),"Vale.","Di hola."};
  e.personaBudget=e.docBudget=e.memoryBudget=e.historyBudget=128;
  for(int i=1;i<=4;i++){
   e.personaText=i==1?longText:new byte[0];e.memoryText=i==2?longText:new byte[0];e.docText=i==3?longText:new byte[0];e.shift=false;
   int rc=e.run(args[0],history,1024,16,4,0);
   if(rc!=-20-i)throw new AssertionError(i+" "+rc);
  }
  e.shift=true;
  if(e.run(args[0],history,1024,16,4,0)<1||e.removed!=1)throw new AssertionError();
  e.historyBudget=0;
  if(e.run(args[0],history,1024,16,4,0)<1||e.removed!=0)throw new AssertionError();
  Engine.release();System.out.println("Budget checks, shift and disabled mode OK");
 }
}
