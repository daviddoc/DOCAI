package es.doca.ia;
public class TestSemVer {
 public static void main(String[] args){
  String[] list={"0.9.1","0.21.1","0.22.0-rc.2","0.22.0-rc.10","0.22.0","1.0.0"};
  for(int i=1;i<list.length;i++) if(new SemVer(list[i]).compareTo(new SemVer(list[i-1]))<=0)throw new AssertionError();
  for(String bad:new String[]{"1.0.0-01","01.0.0","1.1"})try{new SemVer(bad);throw new AssertionError();}catch(IllegalArgumentException ok){}
 }
}
