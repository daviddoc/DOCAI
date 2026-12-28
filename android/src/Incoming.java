package es.doca.ia;
import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.text.TextUtils;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import java.util.*;
import org.json.JSONObject;

// Pending documents belong to a single tab, never to a web profile or to the clipboard.
final class Incoming {
 static final class Doc {
  final Uri uri;String name="archivo",type="";
  Doc(Uri uri){this.uri=uri;}
  void describe(ContentResolver cr){
   try(Cursor c=cr.query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
    if(c!=null&&c.moveToFirst()&&!c.isNull(0)){
     String n=c.getString(0).replaceAll("[\\p{Cntrl}\\u202A-\\u202E\\u2066-\\u2069]"," ");
     name=n.substring(0,Math.min(n.length(),180));
    }
   }catch(Exception ignored){}
   try{String m=cr.getType(uri);if(m!=null)type=m.toLowerCase(Locale.ROOT);}catch(Exception ignored){}
   if(type.isEmpty()||type.equals("application/octet-stream")){
    String ext=name.substring(name.lastIndexOf('.')+1).toLowerCase(Locale.ROOT);
    String m=MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);if(m!=null)type=m;
   }
  }
 }
 static class Batch { ArrayList<Doc> files=new ArrayList<>();String text=""; }
 final Main a;LinearLayout strip;
 Incoming(Main a){this.a=a;}
 void init(){strip=a.row();a.pad(strip,6,2);strip.setVisibility(View.GONE);strip.setLayoutParams(new LinearLayout.LayoutParams(-1,-2));}
 boolean receive(Intent i){
  String action=i.getAction();
  if(!Intent.ACTION_SEND.equals(action)&&!Intent.ACTION_SEND_MULTIPLE.equals(action))return false;
  try{
   Batch b=new Batch();LinkedHashSet<Uri> uris=new LinkedHashSet<>();
   CharSequence text=i.getCharSequenceExtra(Intent.EXTRA_TEXT);
   if(text!=null)b.text=text.toString();
   if(Intent.ACTION_SEND_MULTIPLE.equals(action)){
    ArrayList<Uri> list=i.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
    if(list!=null)uris.addAll(list);
   }else{
    Uri file=i.getParcelableExtra(Intent.EXTRA_STREAM);if(file!=null)uris.add(file);
   }
   ClipData clip=i.getClipData();
   if(clip!=null)for(int j=0;j<clip.getItemCount();j++){
    ClipData.Item item=clip.getItemAt(j);Uri u=item.getUri();
    if(u!=null)uris.add(u);
    if(b.text.isEmpty()&&item.getText()!=null)b.text=item.getText().toString();
   }
   if(!b.text.isEmpty())uris.removeIf(u->u!=null&&("https".equals(u.getScheme())||"http".equals(u.getScheme()))&&b.text.contains(u.toString()));
   if(uris.size()>8||b.text.length()>50000){error("Comparte hasta 8 archivos y 50 000 caracteres por vez.");return true;}
   for(Uri u:uris){
    if(u==null||!"content".equals(u.getScheme())||TextUtils.isEmpty(u.getAuthority())){error("Comparte el documento desde Archivos de Android.");return true;}
    b.files.add(new Doc(u));
   }
   if(b.files.isEmpty()){
    if(b.text.isEmpty())error("No se recibió el texto ni el archivo.");else review(b);
   }else{
    LinearLayout l=a.page("Compartir con DOC.AI");l.addView(a.label("Consultando los nombres de los archivos…",15,false));View panel=a.overlay;
    new Thread(()->{
     for(Doc doc:b.files)doc.describe(a.getContentResolver());
     a.runOnUiThread(()->{if(!a.isDestroyed()&&panel==a.overlay)review(b);});
    },"DOC-share").start();
   }
  }catch(RuntimeException e){error("No se pudo interpretar el contenido compartido.");}
  return true;
 }
 void error(String msg){a.directory(1,false);a.toast(msg);}
 void review(Batch b){
  LinearLayout l=a.page("Compartir con DOC.AI");
  for(Doc file:b.files){TextView v=a.label(file.name,15,true);a.pad(v,4,6);l.addView(v);}
  EditText e=a.edit(b.files.isEmpty()?"Texto para consultar":"Instrucción opcional");
  e.setSingleLine(false);e.setMinLines(3);e.setMaxLines(8);e.setText(b.text);l.addView(e);
  HorizontalScrollView hs=new HorizontalScrollView(a);LinearLayout buttons=a.row();hs.addView(buttons);l.addView(hs);
  String[] titles={"Resumir","Explicar","Corregir","Traducir al español"};
  String[] instructions={"Resume las ideas principales.","Explica el contenido con un ejemplo.","Corrige la redacción sin cambiar el sentido.","Traduce al español de España."};
  String[] prefix={""};
  for(int j=0;j<titles.length;j++){int k=j;buttons.addView(a.button(titles[j],()->{
   String v=e.getText().toString();if(v.startsWith(prefix[0]))v=v.substring(prefix[0].length());
   prefix[0]=instructions[k]+"\n\n";e.setText(prefix[0]+v);
  },false));}
  l.addView(a.label("Elige el destino y revisa el borrador. En la web, pulsa Adjuntar para usar los archivos compartidos.",14,false));
  l.addView(a.button("Elegir IA",()->{
   String text=e.getText().toString().trim();
   if(text.length()>50000||(b.files.isEmpty()&&text.isEmpty())){a.toast("Revisa el texto · máximo 50 000 caracteres");return;}
   b.text=text;destinations(b);
  },true));
  if(b.files.isEmpty())a.entry(l,0xe3c9,"Abrir en el bloc o consultar varias IA",()->a.notes(e.getText().toString()));
  a.entry(l,0xe5cd,"Descartar",a::back);
 }
 void destinations(Batch b){
  LinearLayout l=a.page("Elegir IA");a.entry(l,0xe3c9,"Revisar contenido",()->review(b));
  int images=0;boolean local=true;
  for(Doc d:b.files){if(ShareRules.image(d.type,d.name))images++;if(!ShareRules.local(d.type,d.name))local=false;}
  a.heading(l,"Agentes locales · chat nuevo");
  if(!local||images>1)l.addView(a.label("El chat local admite documentos de texto, PDF con texto, DOCX, ODT y una imagen por consulta.",14,false));
  else for(Ink.Row r:a.rows("SELECT agents.id,agents.name,agents.mid,models.source AS backend,models.projector AS proj FROM agents LEFT JOIN models ON agents.mid=models.id ORDER BY agents.id")){
   boolean remote=r.s("backend").startsWith("ollama:");
   String reason=r.n("mid")==0?"Asigna un modelo":images>0&&(remote||r.n("proj")==0)?"Requiere visión y mmproj":"";
   a.entry(l,0xe0b7,r.s("name")+(remote?" · Ollama":"")+(reason.isEmpty()?"":" · "+reason),()->{
    if(!reason.isEmpty()){a.toast(reason);return;}
    Intent i=new Intent(a,Local.class).putExtra("incomingAgent",r.id()).putExtra("incomingPrompt",b.text);
    ArrayList<Uri> files=new ArrayList<>();for(Doc d:b.files)files.add(d.uri);
    i.putParcelableArrayListExtra("incomingFiles",files);a.trim(a.capacity());a.startActivity(i);
    if(a.current==null)a.directory(1,false);else a.dismiss();
   });
  }
  a.heading(l,"Webs integradas");
  EditText filter=a.edit("Buscar IA");l.addView(filter);
  ArrayList<Main.Site> sites=new ArrayList<>(a.sites);sites.removeIf(s->a.flag(s,"browser"));
  sites.sort((s,t)->Boolean.compare(a.flag(t,"fav"),a.flag(s,"fav")));
  LinearLayout results=a.col();l.addView(results);
  Runnable draw=()->{
   results.removeAllViews();String term=Main.norm(filter.getText().toString().trim());int count=0;
   for(Main.Site site:sites)if(site.index.contains(term)){
    if(count++==16)break;
    a.entry(results,0xe0e0,site.name+" · "+Uri.parse(site.url).getHost(),()->{
     Main.Tab t=a.new Tab(site);a.tabs.add(t);t.pending=b;a.show(t);
     if(a.current!=t){t.pending=null;a.tabs.remove(t);}
    });
   }
   if(count>16)results.addView(a.label("Escribe el nombre para encontrar otras IA.",14,false));
   if(count==0)results.addView(a.label("No se encontraron webs integradas.",14,false));
  };
  filter.addTextChangedListener(new android.text.TextWatcher(){
   public void onTextChanged(CharSequence s,int i,int j,int k){}
   public void beforeTextChanged(CharSequence s,int i,int j,int k){}
   public void afterTextChanged(android.text.Editable s){draw.run();}
  });draw.run();
 }
 void refresh(){
  Main.Tab t=a.current;Batch b=t==null?null:t.pending;
  strip.removeAllViews();strip.setVisibility(b==null?View.GONE:View.VISIBLE);
  if(b==null)return;
  if(!b.files.isEmpty()){
   TextView v=a.label("Pulsa Adjuntar en "+t.s.name+" · "+b.files.size(),13,true);
   a.action(v,()->new InkDialog.Builder(a).setTitle("Archivos pendientes").setMessage(names(b.files)+"\n\nUsa el botón de archivos de la web. El proveedor decide qué formatos admite.").setPositiveButton("Cerrar",null).show());a.fill(strip,v);
  }
  if(!b.text.isEmpty()){
   TextView paste=a.button("Insertar texto",()->insert(t,b),true);if(b.files.isEmpty())a.fill(strip,paste);else strip.addView(paste);
   strip.addView(a.icon(0xe3c9,"Revisar o copiar texto",()->copy(b)));
  }
  strip.addView(a.icon(0xe5cd,"Descartar contenido pendiente",()->{t.pending=null;refresh();}));
 }
 void copy(Batch b){
  new InkDialog.Builder(a).setTitle("Texto pendiente").setMessage(b.text).setNegativeButton("Cerrar",null).setPositiveButton("Copiar",(d,i)->{
   a.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("DOC.AI",b.text));a.toast("Pega el texto en el campo de la IA");
  }).show();
 }
 void insert(Main.Tab t,Batch b){
  WebView w=t.w;if(w==null||!ShareRules.same(a.origin(t.s.url),a.origin(w.getUrl()))){a.toast("Abre primero la página de la IA");return;}
  String host=Uri.parse(t.s.url).getHost();
  w.evaluateJavascript("("+a.js("send.js")+")("+JSONObject.quote(host)+","+JSONObject.quote(b.text)+",0)",result->{
   if(a.current!=t||t.w!=w||t.pending!=b)return;
   if("\"filled\"".equals(result)){b.text="";finish(t,b);a.toast("Revisa el borrador antes de enviar");}
   else copy(b);
  });
 }
 void finish(Main.Tab t,Batch b){if(b.text.isEmpty()&&b.files.isEmpty())t.pending=null;refresh();}
 String names(List<Doc> files){ArrayList<String> names=new ArrayList<>();for(Doc d:files)names.add(d.name);return TextUtils.join("\n",names);}
 boolean offer(Main.Tab t,WebView w,WebChromeClient.FileChooserParams p){
  Batch b=t.pending;String origin=a.origin(t.s.url);
  if(b==null||b.files.isEmpty()||!ShareRules.same(origin,a.origin(w.getUrl()))||p.getMode()==WebChromeClient.FileChooserParams.MODE_SAVE)return false;
  ArrayList<Doc> allowed=new ArrayList<>();
  for(Doc d:b.files)if(ShareRules.matches(d.type,d.name,p.getAcceptTypes()))allowed.add(d);
  if(allowed.isEmpty()){a.toast("El selector de esta web solicita otro tipo de archivo");return false;}
  boolean multiple=p.getMode()==WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE;
  boolean[] picked=new boolean[allowed.size()];Arrays.fill(picked,multiple);picked[0]=true;
  String[] titles=new String[allowed.size()];for(int j=0;j<titles.length;j++)titles[j]=allowed.get(j).name;
  ValueCallback<Uri[]> cb=a.chooser;
  InkDialog.Builder dialog=new InkDialog.Builder(a).setTitle("Adjuntar a "+Uri.parse(origin).getHost()+"\nLa web podrá leer los archivos");
  if(multiple)dialog.setMultiChoiceItems(titles,picked,(d,i,on)->picked[i]=on);
  else dialog.setSingleChoiceItems(titles,0,(d,i)->{Arrays.fill(picked,false);picked[i]=true;});
  dialog.setNegativeButton("Cancelar",(d,i)->a.cancelFile(cb)).setOnCancelListener(d->a.cancelFile(cb))
   .setNeutralButton("Otro archivo",(d,i)->{if(a.chooser==cb)a.systemFile(cb,p);})
   .setPositiveButton("Adjuntar",(d,i)->{
    if(a.chooser!=cb)return;
    if(a.current!=t||t.w!=w||t.pending!=b||!ShareRules.same(origin,a.origin(w.getUrl()))){a.cancelFile(cb);return;}
    ArrayList<Uri> chosen=new ArrayList<>();
    for(int j=0;j<picked.length;j++)if(picked[j]){Doc file=allowed.get(j);chosen.add(file.uri);b.files.remove(file);}
    a.chooser=null;cb.onReceiveValue(chosen.isEmpty()?null:chosen.toArray(new Uri[0]));finish(t,b);
   }).show();return true;
 }
}
