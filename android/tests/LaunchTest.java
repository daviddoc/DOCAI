package es.doca.ia;
public class LaunchTest {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args){
  int checks=0;
  for(int mode=0;mode<8;mode++)for(int count:new int[]{0,1,7})for(boolean available:new boolean[]{false,true}){
   int result=Launch.resolve(mode,count,available);
   int expected=mode==3&&count==0||mode==4&&!available?1:mode;
   check(result==expected);checks++;
   for(int f=0;f<16;f++){
    boolean warm=Launch.mayPrepare(mode,(f&1)!=0,(f&2)!=0,(f&4)!=0,(f&8)!=0,count);
    check(warm==(f==7&&mode<3&&count>0));checks++;
   }
  }
  check(Launch.last(0,0)==-1&&Launch.last(4,8)==3&&Launch.last(4,-1)==0&&Launch.last(4,2)==2);
  check(Launch.resolve(-1,4,true)==1&&Launch.resolve(99,4,true)==1);
  System.out.println(checks+" escenarios de inicio y precarga, límites e índices OK");
 }
}
