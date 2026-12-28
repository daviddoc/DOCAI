package es.doca.ia;

import android.app.*;
import android.database.*;
import android.database.sqlite.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.webkit.*;
import android.widget.*;
import java.util.*;
import java.io.*;
import org.json.*;

abstract class Ink extends Activity {
 FrameLayout root;
 Typeface face,icons;
 int ink,paper;
 int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
 LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
 LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 void fill(LinearLayout l,View v){l.addView(v,l.getOrientation()==1?new LinearLayout.LayoutParams(-1,0,1):new LinearLayout.LayoutParams(0,-2,1));}
 void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
 TextView label(String t,int size,boolean bold){
  TextView v=new TextView(this);v.setTypeface(face,bold?1:0);v.setTextColor(ink);v.setTextSize(size);v.setText(t);v.setGravity(16);return v;
 }
 Drawable tapFeedback(){return new RippleDrawable(android.content.res.ColorStateList.valueOf(alpha(40)),null,new ColorDrawable(Color.WHITE));}
 void action(View v,Runnable r){v.setOnClickListener(x->r.run());v.setBackground(tapFeedback());}
 void shape(TextView v,boolean selected){
  GradientDrawable d=new GradientDrawable();d.setColor(selected?ink:paper);d.setStroke(dp(1),selected?ink:alpha(105));d.setCornerRadius(dp(12));v.setBackground(d);v.setTextColor(selected?paper:ink);
 }
 int alpha(int a){return (ink&0xffffff)|(a<<24);}
 TextView button(String title,Runnable r,boolean sel){
  TextView b=label(title,14,true);action(b,r);b.setGravity(17);b.setMinHeight(dp(44));pad(b,12,4);shape(b,sel);return b;
 }
 TextView icon(int c,String name,Runnable r){
  TextView b;
  if(c==0xe7f4){
   Drawable bell=getDrawable(es.doca.ia.mobile.R.drawable.bell).mutate();bell.setTint(ink);
   b=new TextView(this){
    protected void onDraw(Canvas canvas){
     int x=getWidth()/2,y=getHeight()/2,r=dp(12);bell.setBounds(x-r,y-r,x+r,y+r);bell.draw(canvas);
    }
   };
  }else{b=label(String.valueOf((char)c),24,false);b.setTypeface(icons);}b.setGravity(17);b.setContentDescription(name);b.setMinWidth(dp(46));b.setMinHeight(dp(48));action(b,r);b.setOnLongClickListener(v->{toast(name);return true;});return b;
 }
 void line(LinearLayout l,boolean dashed){
  View v=new View(this){protected void onDraw(Canvas c){Paint p=new Paint();p.setColor(alpha(dashed?120:62));p.setStrokeWidth(dp(1));if(dashed)p.setPathEffect(new DashPathEffect(new float[]{dp(4),dp(4)},0));c.drawLine(0,0,getWidth(),0,p);}};
  l.addView(v,-1,dp(1));
 }
 void heading(LinearLayout l,String t){TextView v=label(t.toUpperCase(Locale.ROOT),12,true);v.setLetterSpacing(.075f);pad(v,16,15);l.addView(v);}
 EditText edit(String hint){
  EditText e=new EditText(this);e.setTypeface(face);e.setTextSize(16);e.setTextColor(ink);e.setHintTextColor(alpha(160));e.setHint(hint);e.setSingleLine();e.setMinHeight(dp(48));shape(e,false);pad(e,14,6);return e;
 }
 private io.noties.markwon.Markwon renderer;
 String sourceOf(TextView v) {
  Object s=v.getTag(es.doca.ia.mobile.R.id.docai_source);
  return s instanceof String?(String)s:v.getText().toString();
 }
 boolean compactMessages(){return false;}
 void renderMessage(TextView v,String source) {
  v.setTag(es.doca.ia.mobile.R.id.docai_source,source);
  if(renderer==null) {
   final boolean dark=paper==android.graphics.Color.BLACK;
   final int accent=ink;
   renderer=io.noties.markwon.Markwon.builder(this)
    .usePlugin(io.noties.markwon.ext.strikethrough.StrikethroughPlugin.create())
    .usePlugin(io.noties.markwon.ext.tables.TablePlugin.create(theme->theme
     .tableBorderWidth(dp(1)).tableCellPadding(dp(5)).tableBorderColor(alpha(75))
     .tableHeaderRowBackgroundColor(alpha(32)).tableEvenRowBackgroundColor(alpha(10))))
    .usePlugin(new io.noties.markwon.AbstractMarkwonPlugin(){
      @Override public void configureConfiguration(io.noties.markwon.MarkwonConfiguration.Builder b){
       b.linkResolver((view,url)->{
        Uri link=Uri.parse(url);
        if("https".equalsIgnoreCase(link.getScheme())&&link.getHost()!=null)
         new InkDialog.Builder(Ink.this).setTitle("Abrir enlace externo").setMessage(url)
           .setNegativeButton("Cancelar",null).setPositiveButton("Abrir",(d,i)->{
            try{startActivity(new Intent(Intent.ACTION_VIEW,link));}catch(Exception ex){toast("Sin navegador disponible");}
           }).show();
       });
      }
      @Override public void configureTheme(io.noties.markwon.core.MarkwonTheme.Builder b){
       b.linkColor(accent).listItemColor(accent).blockQuoteColor(accent).codeTextColor(ink)
         .codeBlockTextColor(ink).codeBackgroundColor(alpha(22))
         .codeBlockBackgroundColor(dark?0xff181818:0xffeaeaea).codeBlockMargin(dp(8));
      }
    }).build();
  }
  TextView button=(TextView)v.getTag(es.doca.ia.mobile.R.id.docai_code);
  if(button!=null)button.setVisibility(View.GONE);
  try{
   org.commonmark.node.Node document=renderer.parse(source);
   if(button!=null){
    CodeBlocks code=new CodeBlocks();document.accept(code);
    // TableRowSpan only knows its width after drawing. WRAP_CONTENT can collapse to padding.
    android.view.ViewGroup.LayoutParams params=v.getLayoutParams();
    int width=code.fullWidth(compactMessages())?android.view.ViewGroup.LayoutParams.MATCH_PARENT:android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
    if(params!=null&&params.width!=width){params.width=width;v.setLayoutParams(params);}
    if(!code.contents.isEmpty()){
     button.setVisibility(View.VISIBLE);
     action(button,()->{
      if(code.contents.size()==1){copyText(code.contents.get(0));return;}
      String[] choices=new String[code.contents.size()];
      for(int i=0;i<choices.length;i++){
       String first=code.contents.get(i).trim().split("\n",2)[0];
       choices[i]=(i+1)+"   "+first.substring(0,Math.min(first.length(),54));
      }
      new InkDialog.Builder(this).setTitle("Copiar código").setItems(choices,(d,i)->copyText(code.contents.get(i))).show();
     });
    }
   }
   renderer.setParsedMarkdown(v,renderer.render(document));
  }catch(RuntimeException|StackOverflowError failure){v.setText(source);}
 }
 void copyText(CharSequence text){
  if(text==null||text.length()==0){toast("Sin texto");return;}
  try{getSystemService(android.content.ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("DOC.AI",text.toString()));
   if(Build.VERSION.SDK_INT<33)toast("Copiado");
  }catch(Exception e){toast("No se pudo copiar. Selecciona un fragmento.");}
 }
 void pasteText(EditText target){
  if(target==null||!target.isEnabled())return;
  try{
   ClipData data=getSystemService(android.content.ClipboardManager.class).getPrimaryClip();
   CharSequence text=data==null||data.getItemCount()==0?null:data.getItemAt(0).getText();
   if(text==null||text.length()==0){toast("No hay texto en el portapapeles");return;}
   int a=target.getSelectionStart(),b=target.getSelectionEnd();
   if(a<0||b<0)a=b=target.length();
   target.getText().replace(Math.min(a,b),Math.max(a,b),text.toString());target.requestFocus();
  }catch(Exception ex){toast("No se pudo pegar");}
 }
 void changeFavorite(long id){
  db.execSQL("UPDATE agents SET favorite=1-favorite WHERE id=?",new Object[]{id});
 }
 void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_SHORT).show();}
 void hide(){getSystemService(InputMethodManager.class).hideSoftInputFromWindow(root.getWindowToken(),0);}
 protected void onCreate(Bundle b){
  super.onCreate(b);initData();
  boolean dark=(getResources().getConfiguration().uiMode&48)==32;
  ink=dark?Color.WHITE:Color.BLACK;paper=dark?Color.BLACK:Color.WHITE;
  face=Typeface.createFromAsset(getAssets(),"publicsans.ttf");icons=Typeface.createFromAsset(getAssets(),"icons.ttf");
  root=new FrameLayout(this);root.setBackgroundColor(paper);setContentView(root);
  Window win=getWindow();win.setBackgroundDrawable(new ColorDrawable(paper));win.setStatusBarColor(paper);win.setNavigationBarColor(paper);
  if(Build.VERSION.SDK_INT>=30){
   win.setDecorFitsSystemWindows(false);
   root.post(()->{if(win.getInsetsController()!=null)win.getInsetsController().setSystemBarsAppearance(dark?0:24,24);});
   root.setOnApplyWindowInsetsListener((v,i)->{Insets a=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());v.setPadding(a.left,a.top,a.right,a.bottom);return WindowInsets.CONSUMED;});
  }else if(!dark)win.getDecorView().setSystemUiVisibility(8208);
 }
 SQLiteDatabase db;
 static class Row extends HashMap<String,String> {String s(String k){String x=get(k);return x==null?"":x;}long n(String k){return s(k).isEmpty()?0:Long.parseLong(s(k));}long id(){return n("id");}}
 ArrayList<Row> rows(String sql,long... params){
  String[] args=new String[params.length];for(int i=0;i<args.length;i++)args[i]=""+params[i];
  ArrayList<Row> result=new ArrayList<>();
  try(Cursor c=db.rawQuery(sql,args)){
   while(c.moveToNext()){
    Row r=new Row();for(int i=0;i<c.getColumnCount();i++)r.put(c.getColumnName(i),c.getString(i));result.add(r);
   }
  }return result;
 }
 Row one(String table,long id){ArrayList<Row> a=rows("SELECT * FROM "+table+" WHERE id=?",id);return a.isEmpty()?new Row():a.get(0);}
 long add(String table,Object... pairs){
  ContentValues cv=new ContentValues();
  for(int i=0;i<pairs.length;i+=2)cv.put((String)pairs[i],String.valueOf(pairs[i+1]));
  return db.insertOrThrow(table,null,cv);
 }
 void initData(){
  db=openOrCreateDatabase("local.db",0,null);db.setForeignKeyConstraintsEnabled(true);
  db.execSQL("CREATE TABLE IF NOT EXISTS models(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT,source TEXT,size INTEGER)");
  db.execSQL("CREATE TABLE IF NOT EXISTS agents(photo TEXT DEFAULT '',batch INTEGER DEFAULT 256,shift INTEGER DEFAULT 1,id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT,persona TEXT,rules TEXT,greeting TEXT,mid INTEGER DEFAULT 0,temp INTEGER DEFAULT 60,ctx INTEGER DEFAULT 4096,lim INTEGER DEFAULT 1024,threads INTEGER DEFAULT 4)");
  db.execSQL("CREATE TABLE IF NOT EXISTS chats(id INTEGER PRIMARY KEY AUTOINCREMENT,aid INTEGER REFERENCES agents(id) ON DELETE CASCADE,title TEXT,draft TEXT DEFAULT '',updated INTEGER)");
  db.execSQL("CREATE TABLE IF NOT EXISTS turns(stamp INTEGER DEFAULT 0,asked INTEGER DEFAULT 0,used INTEGER DEFAULT 0,generated INTEGER DEFAULT 0,removed INTEGER DEFAULT 0,elapsed INTEGER DEFAULT 0,id INTEGER PRIMARY KEY AUTOINCREMENT,cid INTEGER REFERENCES chats(id) ON DELETE CASCADE,q TEXT,a TEXT)");
  db.execSQL("CREATE TABLE IF NOT EXISTS performance(id INTEGER PRIMARY KEY REFERENCES turns(id) ON DELETE CASCADE,info TEXT)");
  db.execSQL("CREATE TABLE IF NOT EXISTS activitylog(id INTEGER PRIMARY KEY AUTOINCREMENT,cid INTEGER REFERENCES chats(id) ON DELETE CASCADE,site TEXT DEFAULT '',url TEXT DEFAULT '',name TEXT,stamp INTEGER,state INTEGER DEFAULT 1,seen INTEGER DEFAULT 0)");
  db.execSQL("CREATE TABLE IF NOT EXISTS options(k TEXT PRIMARY KEY,v TEXT)");
  db.execSQL("CREATE TABLE IF NOT EXISTS prompts(id INTEGER PRIMARY KEY AUTOINCREMENT,category TEXT,title TEXT,body TEXT)");
  db.execSQL("CREATE TABLE IF NOT EXISTS webhistory(id INTEGER PRIMARY KEY AUTOINCREMENT,site TEXT,q TEXT,a TEXT,stamp INTEGER,state TEXT)");
  db.beginTransaction();
  try{
   if(db.getVersion()<5){
    for(String f:new String[]{"memory TEXT DEFAULT ''","reason INTEGER DEFAULT 0","showthought INTEGER DEFAULT 1","keepthought INTEGER DEFAULT 0","compact INTEGER DEFAULT 1"})db.execSQL("ALTER TABLE agents ADD COLUMN "+f);
    db.execSQL("ALTER TABLE chats ADD COLUMN summary TEXT DEFAULT ''");
    db.execSQL("ALTER TABLE chats ADD COLUMN covered INTEGER DEFAULT 0");
    db.execSQL("ALTER TABLE turns ADD COLUMN thought TEXT DEFAULT ''");
    db.execSQL("ALTER TABLE turns ADD COLUMN engine TEXT DEFAULT ''");
    db.execSQL("CREATE INDEX IF NOT EXISTS chat_turns ON turns(cid,id)");
    db.setVersion(5);
   }
   if(db.getVersion()<6){
    for(String col:new String[]{"description TEXT DEFAULT ''","scenario TEXT DEFAULT ''","examples TEXT DEFAULT ''","autonote INTEGER DEFAULT 0","persist INTEGER DEFAULT 0","fast INTEGER DEFAULT 0","gpu INTEGER DEFAULT 0","embed INTEGER DEFAULT 0"})db.execSQL("ALTER TABLE agents ADD COLUMN "+col);
    db.execSQL("ALTER TABLE models ADD COLUMN projector INTEGER DEFAULT 0");
    db.execSQL("CREATE TABLE IF NOT EXISTS recall(aid INTEGER REFERENCES agents(id) ON DELETE CASCADE,mid INTEGER REFERENCES models(id) ON DELETE CASCADE,note TEXT,vec BLOB,PRIMARY KEY(aid,mid,note))");
    db.setVersion(6);
   }
   if(db.getVersion()<7){
    db.execSQL("ALTER TABLE agents ADD COLUMN favorite INTEGER NOT NULL DEFAULT 0");
    db.setVersion(7);
   }
   db.setTransactionSuccessful();
  }finally{db.endTransaction();}
  if(!getSharedPreferences("schema",0).getBoolean("seed",false)){
   add("prompts","category","Docencia","title","Diseñar actividad","body","Diseña una actividad para [curso] sobre [tema]. Incluye objetivo, pasos, alternativas de acceso y evidencias de aprendizaje.");
   add("prompts","category","Escritura","title","Revisión de estilo","body","Revisa este texto en español de España. Conserva todas las ideas y explica brevemente los cambios.");
   add("agents","name","AIgor","persona","Eres AIgor, un asistente atento, preciso y cercano.","rules","Responde en español de España. Dirígete al usuario como Maestro. Si no sabes algo, dilo.","greeting","Maestro, ¿en qué trabajamos hoy?");
   add("agents","name","Asesor docente","persona","Eres especialista en formación del profesorado y diseño universal para el aprendizaje.","rules","Responde en español. Adapta tus propuestas a la etapa educativa. Explica cómo recoger evidencias de aprendizaje. No inventes normativa ni bibliografía.","greeting","¿Para qué curso y materia preparamos la actividad?");
   getSharedPreferences("schema",0).edit().putBoolean("seed",true).apply();
  }
 }
 String opt(String key,String def){try(Cursor c=db.rawQuery("SELECT v FROM options WHERE k=?",new String[]{key})){return c.moveToFirst()?c.getString(0):def;}}
 void putOpt(String k,String v){db.execSQL("INSERT OR REPLACE INTO options(k,v) VALUES(?,?)",new Object[]{k,v});}
 String user(){return opt("username","Maestro");}
 File pendingMarkdown;
 String markdown;
 void exportMd(String text){
  if(text==null||text.trim().isEmpty()){toast("No hay texto para exportar");return;}
  markdown=text;
  try{startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("text/markdown").putExtra(Intent.EXTRA_TITLE,"DOC.AI-"+System.currentTimeMillis()+".md"),90);}catch(Exception e){toast("No hay selector de documentos");}
 }
 protected void onActivityResult(int code,int result,Intent data){
  super.onActivityResult(code,result,data);
  if(code==91&&pendingMarkdown!=null){
   File f=pendingMarkdown;pendingMarkdown=null;
   if(result==RESULT_OK&&data!=null&&data.getData()!=null)MarkdownFile.copy(this,f,data.getData());
   else f.delete();
   return;
  }
  if(code==90&&result==RESULT_OK&&data!=null&&markdown!=null){
   try(OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){out.write(markdown.getBytes("UTF-8"));toast("Markdown guardado");}
   catch(Exception e){toast("No se pudo guardar");}markdown=null;
  }
 }
}
