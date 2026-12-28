package es.doca.ia;

import android.app.Dialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.*;
import android.view.*;
import android.widget.*;

/** Shared DOC.AI dialog. The activity owns the palette and typefaces. */
final class InkDialog extends Dialog {
 static final class Builder {
  final Ink a;
  String title="DOC.AI",message,positive,negative,neutral;
  EditText input;
  DialogInterface.OnClickListener share;
  Builder share(DialogInterface.OnClickListener l){share=l;return this;}
  Builder setInput(EditText field){input=field;return this;}
  String[] items,details;
  int selected=-1;
  boolean[] checked;
  boolean single,autoClose;
  DialogInterface.OnClickListener choice,yes,no,other;
  DialogInterface.OnMultiChoiceClickListener multiple;
  DialogInterface.OnCancelListener canceled;
  Builder(Ink a){this.a=a;}
  Builder setTitle(String s){title=s;return this;}
  Builder setMessage(String s){message=s;return this;}
  Builder setPositiveButton(String s,DialogInterface.OnClickListener l){positive=s;yes=l;return this;}
  Builder setNegativeButton(String s,DialogInterface.OnClickListener l){negative=s;no=l;return this;}
  Builder setNeutralButton(String s,DialogInterface.OnClickListener l){neutral=s;other=l;return this;}
  Builder setOnCancelListener(DialogInterface.OnCancelListener l){canceled=l;return this;}
  Builder setItems(String[] s,DialogInterface.OnClickListener l){items=s;choice=l;autoClose=true;return this;}
  Builder setSingleChoiceItems(String[] s,int i,DialogInterface.OnClickListener l){items=s;selected=i;choice=l;single=true;return this;}
  Builder pick(String[] s,String[] detail,int current,DialogInterface.OnClickListener l){
   details=detail;autoClose=true;return setSingleChoiceItems(s,current,l);
  }
  Builder setMultiChoiceItems(String[] s,boolean[] flags,DialogInterface.OnMultiChoiceClickListener l){
   items=s;checked=flags;multiple=l;return this;
  }
  InkDialog show(){
   InkDialog d=new InkDialog(this);
   if(!a.isFinishing()&&!a.isDestroyed())d.show();
   return d;
  }
 }
 final Ink a;
 final Builder spec;
 final TextView message;
 final LinearLayout list;
 final ScrollView scroller;
 String term="";
 int selected;
 InkDialog(Builder b){
  super(b.a,android.R.style.Theme_Material_Dialog_NoActionBar);
  a=b.a;spec=b;selected=b.selected;
  requestWindowFeature(Window.FEATURE_NO_TITLE);
  setOwnerActivity(a);setCanceledOnTouchOutside(true);setOnCancelListener(b.canceled);
  Window w=getWindow();
  w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));w.setElevation(0);
  w.setDimAmount(.58f);w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);
  LinearLayout frame=a.col();a.pad(frame,12,10);
  frame.setBackground(box(a.paper,a.alpha(170),12));
  scroller=new ScrollView(a);scroller.setVerticalScrollBarEnabled(true);
  LinearLayout body=a.col();scroller.addView(body);
  frame.addView(scroller,-1,-2);
  LinearLayout header=a.row();TextView title=a.label(b.title,18,true);title.setAccessibilityHeading(true);a.pad(title,5,9);a.fill(header,title);
  header.addView(a.icon(0xe5cd,"Cerrar",this::cancel));body.addView(header);a.line(body,true);
  message=a.label("",15,false);message.setTextIsSelectable(true);message.setLineSpacing(a.dp(2),1.04f);a.pad(message,6,14);body.addView(message);
  setMessage(b.message);
  if(b.input!=null)body.addView(b.input);
  list=a.col();
  if(b.items!=null){
   if(b.items.length>=10||b.details!=null&&b.items.length>=5){
    gap(body);EditText filter=a.edit(b.details==null?"Buscar opción…":"Buscar modelo…");
    filter.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
    filter.addTextChangedListener(new TextWatcher(){
     public void beforeTextChanged(CharSequence s,int x,int y,int z){}
     public void onTextChanged(CharSequence s,int x,int y,int z){}
     public void afterTextChanged(Editable s){term=Main.norm(s.toString().trim());populate();}
    });body.addView(filter);
   }
   body.addView(list);populate();
  }
  if(b.share!=null)body.addView(control("Compartir",0,b.share,false));
  if(b.neutral!=null)body.addView(control(b.neutral,BUTTON_NEUTRAL,b.other,false));
  if(b.negative!=null||b.positive!=null){
   gap(body);
   boolean wide=a.getResources().getConfiguration().screenWidthDp>=360&&a.getResources().getConfiguration().fontScale<=1.2f;
   LinearLayout actions=wide?a.row():a.col();
   if(b.negative!=null)addAction(actions,control(b.negative,BUTTON_NEGATIVE,b.no,false),wide);
   if(b.negative!=null&&b.positive!=null)actions.addView(new View(a),a.dp(8),a.dp(8));
   if(b.positive!=null)addAction(actions,control(b.positive,BUTTON_POSITIVE,b.yes,true),wide);
   body.addView(actions);
  }
  setContentView(frame);setTitle(b.title);
 }
 void setMessage(String s){message.setText(s);message.setVisibility(TextUtils.isEmpty(s)?View.GONE:View.VISIBLE);}
 void gap(LinearLayout l){l.addView(new View(a),1,a.dp(8));}
 void addAction(LinearLayout l,View v,boolean side){if(side)a.fill(l,v);else l.addView(v,-1,-2);}
 TextView control(String text,int id,DialogInterface.OnClickListener cb,boolean primary){
  TextView v=a.button(text,()->{dismiss();if(cb!=null)cb.onClick(this,id);},primary);
  v.setMinHeight(a.dp(48));v.setFocusable(true);return v;
 }
 GradientDrawable box(int bg,int border,int radius){
  GradientDrawable d=new GradientDrawable();d.setColor(bg);d.setStroke(a.dp(1),border);d.setCornerRadius(a.dp(radius));return d;
 }
 void populate(){
  list.removeAllViews();
  for(int j=0;j<spec.items.length;j++){
   final int i=j;String detail=spec.details==null?"":spec.details[i];
   if(!term.isEmpty()&&!Main.norm(spec.items[i]+" "+detail).contains(term))continue;
   LinearLayout row=a.row();row.setId(View.generateViewId());row.setTag(i);
   LinearLayout labels=a.col();labels.addView(a.label(spec.items[i],15,false));
   if(!detail.isEmpty())labels.addView(a.label(detail,12,false));
   a.fill(row,labels);
   TextView mark=a.label("",13,true);mark.setGravity(Gravity.CENTER);mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
   row.addView(mark);
   a.action(row,()->{
    if(spec.multiple!=null){
     boolean on=!spec.checked[i];spec.checked[i]=on;paint(row,i);spec.multiple.onClick(this,i,on);
    }else{
     selected=i;
     if(spec.autoClose)dismiss();
     else for(int k=0;k<list.getChildCount();k++){
      View v=list.getChildAt(k);if(v instanceof LinearLayout)paint((LinearLayout)v,(Integer)v.getTag());
     }
     if(spec.choice!=null)spec.choice.onClick(this,i);
    }
   });
   row.setMinimumHeight(a.dp(50));row.setFocusable(true);a.pad(row,10,9);paint(row,i);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=a.dp(5);list.addView(row,lp);
  }
  if(list.getChildCount()==0){TextView empty=a.label("Sin resultados",14,false);a.pad(empty,8,16);list.addView(empty);}
 }
 void paint(LinearLayout row,int i){
  boolean on=spec.multiple!=null?spec.checked[i]:spec.single&&selected==i;
  row.setSelected(on);int fg=on?a.paper:a.ink;
  row.setBackground(box(on?a.ink:a.paper,on?a.ink:a.alpha(75),9));
  row.setForeground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf((fg&0xffffff)|0x33000000),null,box(Color.WHITE,Color.WHITE,9)));
  LinearLayout labels=(LinearLayout)row.getChildAt(0);
  for(int k=0;k<labels.getChildCount();k++){
   TextView t=(TextView)labels.getChildAt(k);t.setTextColor(k==0?fg:(fg&0xffffff)|0xc0000000);t.setTypeface(a.face,on&&k==0?1:0);
  }
  TextView mark=(TextView)row.getChildAt(1);
  if(spec.single||spec.multiple!=null){
   mark.setText(on?"✓":"");mark.setTextColor(on?a.ink:fg);mark.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
   mark.setBackground(box(on?fg:a.paper,fg,spec.single?12:4));mark.setWidth(a.dp(21));mark.setHeight(a.dp(21));
  }else{
   mark.setTextColor(fg);mark.setTypeface(a.icons);mark.setTextSize(20);mark.setText("\ue5c8");
  }
 }
 @Override protected void onStart(){
  super.onStart();
  int available=a.root.getWidth();if(available<=0)available=a.getResources().getDisplayMetrics().widthPixels;
  getWindow().setLayout(Math.min(a.dp(480),Math.max(a.dp(160),available-a.dp(32))),WindowManager.LayoutParams.WRAP_CONTENT);
 }
}
