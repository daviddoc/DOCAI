package es.doca.ia;

import android.graphics.*;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.TextView;
import android.util.TypedValue;

/** Same text scale within each row. Icons are paths, independent of the icon font. */
final class DrawerItem extends TextView {
 static final int BOOK=1,CLOCK=2,TAB=3;
 private final Ink host;
 private final int kind;
 private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
 private final float preferred;
 private final String widest;
 private final Path path=new Path();
 private boolean glyph;
 DrawerItem(Ink host,String title,int kind,boolean selected,Runnable run){
  super(host);this.host=host;this.kind=kind;
  setText(title);setTypeface(host.face,kind==TAB&&!selected?Typeface.NORMAL:Typeface.BOLD);
  setTextSize(kind==TAB?15:14);preferred=getTextSize();
  widest=kind==TAB?"Favoritas":"Historial";
  setGravity(Gravity.CENTER);setMinHeight(host.dp(48));setMaxLines(1);
  setFocusable(true);setSelected(selected);host.action(this,run);
  if(kind!=TAB)host.shape(this,false);
  setTextColor(kind==TAB&&!selected?host.alpha(180):host.ink);
  pen.setStyle(Paint.Style.STROKE);pen.setStrokeJoin(Paint.Join.ROUND);pen.setStrokeCap(Paint.Cap.ROUND);
  if(kind==BOOK){
   path.moveTo(5,4);path.lineTo(19,4);path.lineTo(19,21);path.lineTo(12,16);path.lineTo(5,21);path.close();
  }else if(kind==CLOCK){
   path.addCircle(12,12,9,Path.Direction.CW);path.moveTo(12,7);path.lineTo(12,12);path.lineTo(16,14);
  }
 }
 void selectTab(boolean active){
  if(isSelected()==active)return;
  setSelected(active);setTypeface(host.face,active?Typeface.BOLD:Typeface.NORMAL);
  setTextColor(active?host.ink:host.alpha(180));invalidate();
 }
 @Override public CharSequence getAccessibilityClassName(){
  return kind==TAB?"android.app.ActionBar$Tab":"android.widget.Button";
 }
 @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){
  super.onInitializeAccessibilityNodeInfo(info);
  if(kind==TAB)info.setSelected(isSelected());
 }
 @Override protected void onMeasure(int ws,int hs){
  if(MeasureSpec.getMode(ws)!=MeasureSpec.UNSPECIFIED){
   int width=MeasureSpec.getSize(ws);
   Paint p=new Paint(getPaint());p.setTextSize(preferred);p.setTypeface(Typeface.create(host.face,Typeface.BOLD));
   float full=Math.max(p.measureText(widest),p.measureText(getText().toString()));
   glyph=kind!=TAB&&width>=full+host.dp(44);
   int inset=glyph?host.dp(28):0;
   float available=Math.max(1,width-inset-host.dp(kind==TAB?8:12));
   float size=preferred*Math.min(1,available/Math.max(1,full));
   if(Math.abs(size-getTextSize())>.01f)setTextSize(TypedValue.COMPLEX_UNIT_PX,size);
   if(getPaddingLeft()!=inset)setPadding(inset,0,0,0);
  }
  super.onMeasure(ws,hs);
 }
 @Override protected void onDraw(Canvas canvas){
  super.onDraw(canvas);
  if(kind==TAB){
   pen.setColor(host.alpha(60));pen.setStrokeWidth(host.dp(1));
   canvas.drawLine(0,getHeight()-host.dp(.5f),getWidth(),getHeight()-host.dp(.5f),pen);
   if(isSelected()){
    pen.setColor(host.ink);pen.setStrokeWidth(host.dp(3));float y=getHeight()-host.dp(2);
    canvas.drawLine(host.dp(7),y,getWidth()-host.dp(7),y,pen);
   }
  }else if(glyph){
   float left=(getWidth()-getPaint().measureText(getText().toString())-host.dp(28))/2f;
   canvas.save();canvas.translate(left,(getHeight()-host.dp(20))/2f);
   float scale=host.dp(20)/24f;canvas.scale(scale,scale);
   pen.setColor(host.ink);pen.setStrokeWidth(1.9f);canvas.drawPath(path,pen);canvas.restore();
  }
 }
}
