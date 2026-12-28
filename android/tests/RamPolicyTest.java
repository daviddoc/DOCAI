package es.doca.ia;
public class RamPolicyTest {
 static void check(boolean yes){if(!yes)throw new AssertionError();}
 public static void main(String[] args){
  int checks=0;
  for(int p=0;p<3;p++){
   int tabs=RamPolicy.TABS[p],reserve=RamPolicy.RESERVE[p];
   check(RamPolicy.profile(tabs,RamPolicy.MINUTES[p],reserve)==p);
   int prev=0;
   for(int free=0;free<=8192;free+=32){
    int n=RamPolicy.budget(tabs,true,free,512,false,reserve,0,false);
    check(n>=prev&&n>=1&&n<=tabs);prev=n;
    check(RamPolicy.budget(tabs,false,free,512,false,reserve,3072,true)==tabs);
    check(RamPolicy.budget(tabs,true,free,512,false,reserve,3072,true)==1);
    check(RamPolicy.budget(tabs,true,free,512,true,reserve,0,false)==1);
    check(RamPolicy.budget(tabs,true,free,512,false,reserve,3072,false)<=n);
    checks++;
   }
   check(prev==tabs);
  }
  check(RamPolicy.profile(8,15,512)==-1);
  check(RamPolicy.defer(3100,3000,400,1024,false));
  check(!RamPolicy.defer(5500,3000,400,1024,false));
  for(int mask=0;mask<64;mask++)check(RamPolicy.eligible((mask&1)>0,(mask&2)>0,(mask&4)>0,(mask&8)>0,(mask&16)>0,(mask&32)>0)==(mask==0));
  check(RamPolicy.interval(true,false,true,false)==30000);
  check(RamPolicy.interval(true,true,false,false)==8000);
  check(RamPolicy.interval(false,true,false,false)<8000);
  System.out.println("RAM: "+checks+" escenarios de memoria, 64 combinaciones de protección y perfiles OK");
 }
}
