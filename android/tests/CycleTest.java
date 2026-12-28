package es.doca.ia;
import java.util.*;
public class CycleTest{
 public static void main(String[] args){
  for(int step:new int[]{1,-1}){
   assert Launch.cycle(0,-1,step)==-1;
   assert Launch.cycle(1,0,step)==-1;
   for(int n=2;n<=100;n++)for(int first=0;first<n;first++){
    int active=first;
    boolean[] seen=new boolean[n];
    for(int k=0;k<n;k++){
     assert !seen[active];seen[active]=true;
     int next=Launch.cycle(n,active,step);
     assert Launch.cycle(n,next,-step)==active;
     active=next;
    }
    assert active==first;
   }
  }
  List<String> open=new ArrayList<>(Arrays.asList("A","B","C","D"));
  open.remove("B");
  assert open.get(Launch.cycle(open.size(),open.indexOf("A"),1)).equals("C");
  open.add("E");
  assert open.get(Launch.cycle(open.size(),open.indexOf("D"),1)).equals("E");
  assert Launch.cycle(4,3,1)==0 && Launch.cycle(4,0,-1)==3;
  System.out.println("Cycle OK");
 }
}
