package es.doca.ia;
public class ChatPolicyTest{
 public static void main(String[] args){
  assert ChatPolicy.follow(true,0,1800,8,24);
  assert !ChatPolicy.follow(true,-40,40,8,24);
  assert !ChatPolicy.follow(false,0,2000,8,24);
  assert !ChatPolicy.follow(false,40,300,8,24);
  assert ChatPolicy.follow(false,40,3,8,24);
  assert ChatPolicy.prepareTokens(4096,1024,768)==768;
  assert ChatPolicy.prepareTokens(4096,2048,4096)==1984;
  assert ChatPolicy.prepareTokens(1024,1024,512)==0;
  assert ChatPolicy.prepareTokens(512,400,768)==0;
  System.out.println("Seguimiento y presupuesto de precarga OK");
 }
}
