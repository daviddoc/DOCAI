package es.doca.ia;
import android.view.*;
import android.widget.*;
import android.graphics.Rect;
import android.view.animation.DecelerateInterpolator;

// Observe raw coordinates before children can disallow interception (ListView, EditText).
final class DrawerPanel extends LinearLayout {
 private final Main owner;
 private final DrawerGesture gesture;
 private final Rect bounds=new Rect();
 private VelocityTracker tracker;
 private boolean tracking,consumed,closing,strip;
 HorizontalScrollView categories;
 DrawerPanel(Main owner){
  super(owner);this.owner=owner;setOrientation(VERTICAL);
  gesture=new DrawerGesture(ViewConfiguration.get(owner).getScaledTouchSlop(),getResources().getDisplayMetrics().density);
 }
 private void recycle(){
  if(tracker!=null){tracker.recycle();tracker=null;}
  tracking=false;gesture.stop();
 }
 @Override protected void onDetachedFromWindow(){
  animate().cancel();recycle();super.onDetachedFromWindow();
 }
 private void settle(boolean close){
  closing=close;
  animate().cancel();
  animate().translationX(close?-getWidth():0).setDuration(close?155:130)
   .setInterpolator(new DecelerateInterpolator()).withEndAction(()->{
    if(close&&getParent()==owner.overlay&&owner.overlay!=null){
     if(owner.current!=null)owner.dismiss();
     else if(!owner.tabs.isEmpty())owner.show(owner.lastTab());
     else{closing=false;setTranslationX(0);}
    }
   }).start();
 }
 @Override public boolean dispatchTouchEvent(MotionEvent event){
  if(closing)return true;
  int action=event.getActionMasked();
  if(action==MotionEvent.ACTION_DOWN){
   recycle();consumed=false;
   if(owner.current!=null||!owner.tabs.isEmpty()){
    tracking=true;tracker=VelocityTracker.obtain();gesture.begin(event.getRawX(),event.getRawY());
    strip=categories!=null&&categories.getVisibility()==VISIBLE&&categories.canScrollHorizontally(1)
      &&categories.getGlobalVisibleRect(bounds)&&bounds.contains((int)event.getRawX(),(int)event.getRawY());
   }
  }
  if(!tracking)return consumed||super.dispatchTouchEvent(event);
  if(action==MotionEvent.ACTION_POINTER_DOWN||action==MotionEvent.ACTION_CANCEL){
   if(consumed)settle(false);
   recycle();return consumed||super.dispatchTouchEvent(event);
  }
  MotionEvent raw=MotionEvent.obtain(event);
  raw.setLocation(event.getRawX(),event.getRawY());tracker.addMovement(raw);raw.recycle();
  if(action==MotionEvent.ACTION_MOVE||action==MotionEvent.ACTION_UP){
   boolean left=gesture.move(event.getRawX(),event.getRawY());
   // Allow short movements within the category strip to scroll its buttons.
   if(left&&!consumed&&(!strip||gesture.distance>=Math.min(getWidth()*.22f,owner.dp(86)))){
    MotionEvent cancel=MotionEvent.obtain(event);cancel.setAction(MotionEvent.ACTION_CANCEL);
    super.dispatchTouchEvent(cancel);cancel.recycle();
    consumed=true;animate().cancel();
   }
   if(consumed)setTranslationX(-Math.min(getWidth(),gesture.distance));
   if(action==MotionEvent.ACTION_UP){
    if(consumed){
     tracker.computeCurrentVelocity(1000);
     settle(gesture.close(getWidth(),tracker.getXVelocity()));
    }
    recycle();
   }
  }
  return consumed||super.dispatchTouchEvent(event);
 }
}
