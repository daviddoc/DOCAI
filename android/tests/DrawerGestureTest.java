package es.doca.ia;
public class DrawerGestureTest {
 public static void main(String[] args){
  int checks=0;
  for(float density:new float[]{1,1.5f,2,2.75f,3,4})for(int width:new int[]{280,320,360,420,600}){
   int px=Math.round(width*density);
   DrawerGesture g=new DrawerGesture(8*density,density);
   for(int start:new int[]{50,130,220,width-10}){
    float x=start*density;
    g.begin(x,100);assert !g.move(x-4*density,100);assert !g.close(px,-3000*density);
    g.begin(x,100);assert !g.move(x+18*density,100);assert !g.move(x-150*density,100);
    g.begin(x,100);assert !g.move(x-10*density,100+25*density);assert !g.move(x-170*density,100);
    g.begin(x,100);assert g.move(x-36*density,100);assert !g.close(px,0);assert g.close(px,-800*density);
    g.begin(x,100);assert g.move(x-130*density,100+15*density);assert g.close(px,0);
    assert !g.close(px,800*density);assert g.move(x,100);assert !g.close(px,0);
    g.stop();assert !g.close(px,-1000*density);checks++;
   }
  }
  System.out.println("Gestos: "+checks+" combinaciones de origen, ancho y densidad");
 }
}
