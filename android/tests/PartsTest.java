package es.doca.ia;
public class PartsTest {
 public static void main(String[] args){
  for(String raw:new String[]{"<think>nota</think> final","<|channel>thought\nnota<channel|>final","<reasoning>nota</reasoning>final"}){
   Parts p=new Parts(raw,false);if(!p.answer.equals("final")||!p.thought.equals("nota"))throw new AssertionError();
  }
  if(!new Parts("<thi",true).answer.isEmpty()||!new Parts("<think>parcial",true).answer.isEmpty())throw new AssertionError();
  System.out.println("Parts OK");
 }
}
