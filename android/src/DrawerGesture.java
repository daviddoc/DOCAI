package es.doca.ia;

// Distances in pixels. Use the device's touch slop and a density-scaled fling threshold.
final class DrawerGesture {
 private final float slop,density;
 private float x,y;
 private boolean locked;
 boolean dragging;
 float distance;
 DrawerGesture(float slop,float density){this.slop=slop;this.density=density;}
 void begin(float x,float y){this.x=x;this.y=y;locked=dragging=false;distance=0;}
 void stop(){locked=true;dragging=false;distance=0;}
 boolean move(float x,float y){
  if(locked)return false;
  float left=this.x-x,vertical=Math.abs(y-this.y);
  if(!dragging){
   if(Math.max(Math.abs(left),vertical)<=slop)return false;
   if(left<=vertical*1.35f){locked=true;return false;}
   dragging=true;
  }
  distance=Math.max(0,left-slop);return true;
 }
 boolean close(int width,float velocityX){
  return dragging&&width>0&&velocityX<650*density&&
   (distance>=Math.min(width*.26f,108*density)||(distance>=22*density&&velocityX<=-650*density));
 }
}
