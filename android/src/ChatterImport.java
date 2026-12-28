package es.doca.ia;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.*;
import android.net.Uri;
import android.util.Base64;
import android.widget.*;
import java.io.*;
import java.util.*;
import org.json.JSONObject;

final class ChatterImport {
 final Local a;
 final ArrayList<Ink.Row> cards=new ArrayList<>();
 final ArrayList<Ink.Row> selected=new ArrayList<>();
 final ArrayList<CheckBox> boxes=new ArrayList<>();
 final HashSet<String> names=new HashSet<>();
 ChatterImport(Local owner){a=owner;}
 void open(Uri uri){
  a.page("chatter","Importar de ChatterUI",a::home);
  a.note("Leyendo fichas y fotografías…");
  LinearLayout page=a.content;
  new Thread(()->{
   boolean ok=false;
   try(InputStream stream=a.getContentResolver().openInputStream(uri);
       ChatterArchive pack=new ChatterArchive(a.getCacheDir(),stream)){
    try(InputStream in=pack.entry("manifest.json")){
     JSONObject manifest=new JSONObject(new String(Attachments.read(in,65536),"UTF-8"));
     if(!"chatterui-backup".equals(manifest.optString("format"))||manifest.optInt("version")!=1)throw new IOException();
    }
    try(SQLiteDatabase source=SQLiteDatabase.openDatabase(pack.db.getPath(),null,
         SQLiteDatabase.OPEN_READONLY|SQLiteDatabase.NO_LOCALIZED_COLLATORS)){
     try(Cursor schema=source.rawQuery("SELECT sql FROM sqlite_master WHERE type='table' AND name='characters'",null)){
      if(!schema.moveToFirst()||!schema.getString(0).toUpperCase(Locale.ROOT).startsWith("CREATE TABLE"))throw new IOException();
     }
     int chars=0;
     try(Cursor c=source.rawQuery(ChatterArchive.SQL,null)){
      while(c.moveToNext()){
       if(cards.size()>=100)throw new IOException();
       Ink.Row row=new Ink.Row();
       for(int i=0;i<ChatterArchive.KEYS.length;i++)row.put(ChatterArchive.KEYS[i],c.getString(i));
       String extra=c.getString(9);
       if(extra!=null&&!extra.trim().isEmpty())row.put("rules",(row.s("rules")+"\n"+extra).trim());
       String name=row.s("name").trim();
       if(name.isEmpty()||name.length()>256)throw new IOException();
       row.put("name",name);row.put("kind",c.getString(7));
       for(String key:ChatterArchive.KEYS){
        int len=row.s(key).length();chars+=len;
        if(len>60000||chars>1500000)throw new IOException();
       }
       byte[] pic=pack.photo(c.getLong(8));
       if(pic!=null)row.put("photo",photo(pic));
       cards.add(row);
      }
     }
     ok=!cards.isEmpty();
    }
   }catch(Exception ignored){}
   boolean valid=ok;
   a.runOnUiThread(()->{
    if(a.isDestroyed()||a.isFinishing()||a.content!=page)return;
    if(valid)preview();
    else{a.home();a.toast("No se pudo leer la copia de ChatterUI. Comprueba el formato ZIP v1 y el tamaño.");}
   });
  },"ChatterUI").start();
 }
 static String photo(byte[] bytes)throws IOException{
  BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;
  BitmapFactory.decodeByteArray(bytes,0,bytes.length,opt);
  int max=Math.max(opt.outWidth,opt.outHeight);
  if(max<=0||max>8192)throw new IOException();
  if(max<=512&&bytes.length<190000&&"image/png".equals(opt.outMimeType))return Base64.encodeToString(bytes,Base64.NO_WRAP);
  opt.inJustDecodeBounds=false;opt.inSampleSize=1;
  while(max/opt.inSampleSize>320)opt.inSampleSize*=2;
  Bitmap bitmap=BitmapFactory.decodeByteArray(bytes,0,bytes.length,opt);
  if(bitmap==null)throw new IOException();
  try(ByteArrayOutputStream out=new ByteArrayOutputStream()){
   if(!bitmap.compress(Bitmap.CompressFormat.JPEG,90,out))throw new IOException();
   return Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP);
  }finally{bitmap.recycle();}
 }
 void preview(){
  a.content.removeAllViews();
  for(Ink.Row old:a.rows("SELECT name FROM agents"))names.add(old.s("name").trim().toLowerCase(Locale.ROOT));
  a.note("Selecciona las fichas que quieres añadir. Se conservarán tus agentes y conversaciones. Los nombres repetidos se numerarán.");
  a.heading(a.content,"Agentes");
  for(Ink.Row r:cards)if("character".equals(r.s("kind")))option(r,false);
  ArrayList<Ink.Row> models=a.rows("SELECT id,name FROM models ORDER BY id");
  int[] index={0};
  if(!models.isEmpty()){
   String[] labels=new String[models.size()+1];labels[0]="Asignar más adelante";
   for(int i=0;i<models.size();i++)labels[i+1]=models.get(i).s("name");
   a.choice("Modelo para los nuevos agentes",labels,index);
  }
  boolean first=true;
  for(Ink.Row r:cards)if("user".equals(r.s("kind"))){
   if(first){a.heading(a.content,"Perfil opcional");a.note("Si lo seleccionas, sustituirá tu nombre y tu foto en DOC.AI.");first=false;}
   option(r,true);
  }
  a.note("Solo se importan fichas y fotos. Los chats, modelos, ajustes y claves de ChatterUI quedan fuera.");
  a.primary("Importar selección",()->save(index[0]==0?0:models.get(index[0]-1).id()));
  a.content.addView(a.button("Cancelar",a::home,false));
 }
 void option(Ink.Row r,boolean profile){
  LinearLayout line=a.row();String name=r.s("name");
  line.addView(a.avatar(r.s("photo"),name,42),a.dp(42),a.dp(42));
  boolean duplicate=!profile&&!names.add(name.toLowerCase(Locale.ROOT));
  CheckBox box=new CheckBox(a);box.setText(name+(duplicate?" · Repetido":""));box.setTextColor(a.ink);
  box.setChecked(!profile&&!duplicate);box.setMinHeight(a.dp(54));a.fill(line,box);
  if(!profile)line.addView(a.icon(0xe8f4,"Revisar ficha",()->{
   String[] labels={"Nombre","Descripción","Personalidad","Escenario","Ejemplos","Saludo","Instrucciones"};
   StringBuilder text=new StringBuilder();
   for(int i=1;i<labels.length;i++){
    String v=r.s(ChatterArchive.KEYS[i]);
    if(!v.isEmpty())text.append(labels[i]).append("\n").append(v).append("\n\n");
   }
   new InkDialog.Builder(a).setTitle(name).setMessage(text.toString()).setPositiveButton("Cerrar",null).show();
  }));
  a.content.addView(line);a.line(a.content,false);boxes.add(box);selected.add(r);
 }
 void save(long mid){
  ArrayList<Ink.Row> agents=new ArrayList<>();Ink.Row user=null;
  for(int i=0;i<boxes.size();i++)if(boxes.get(i).isChecked()){
   Ink.Row r=selected.get(i);
   if("character".equals(r.s("kind")))agents.add(r);
   else if(user!=null){a.toast("Elige un único perfil de usuario.");return;}else user=r;
  }
  if(agents.isEmpty()&&user==null){a.toast("Selecciona al menos una ficha.");return;}
  Ink.Row profile=user;
  a.busy=true;
  a.page("chatter","Importar de ChatterUI",a::home);a.note("Guardando la selección…");
  new Thread(()->{
   boolean done=false;
   try{
    a.db.beginTransaction();
    try{
     names.clear();
     for(Ink.Row old:a.rows("SELECT name FROM agents"))names.add(old.s("name").trim().toLowerCase(Locale.ROOT));
     for(Ink.Row r:agents){
      android.content.ContentValues values=new android.content.ContentValues();
      for(String k:ChatterArchive.KEYS)values.put(k,r.s(k));
      values.put("name",ChatterArchive.unique(r.s("name"),names));
      values.put("mid",mid);values.put("photo",r.s("photo"));
      a.db.insertOrThrow("agents",null,values);
     }
     if(profile!=null){a.putOpt("username",profile.s("name"));a.putOpt("photo",profile.s("photo"));}
     a.db.setTransactionSuccessful();
    }finally{a.db.endTransaction();}
    done=true;
   }catch(RuntimeException ignored){}
   boolean ok=done;
   a.runOnUiThread(()->{
    a.busy=false;if(a.isDestroyed()||a.isFinishing())return;
    a.home();a.toast(ok?"Agentes importados · "+agents.size()+(profile==null?"":" · Perfil actualizado"):"No se pudo guardar la selección.");
   });
  },"Guardar fichas").start();
 }
}
