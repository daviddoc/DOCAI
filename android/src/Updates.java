package es.doca.ia;
import android.app.DownloadManager;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.security.*;
import java.util.*;
import org.json.*;
import javax.net.ssl.HttpsURLConnection;
final class Updates{
 final Main a;
 static final String WEB="https://github.com/daviddoc/DOCAI/releases",API="https://api.github.com/repos/daviddoc/DOCAI/releases/latest";
 TextView status,banner;boolean busy;Info latest;String message="";
 static class Info{String version,notes,date,url,sha;long size;int code;}
 Updates(Main main){a=main;}
 static void require(boolean b)throws IOException{if(!b)throw new IOException("Datos de actualización incorrectos");}
 static JSONObject read(String url)throws Exception{
  HttpsURLConnection c=(HttpsURLConnection)new URL(url).openConnection();
  c.setConnectTimeout(12000);c.setReadTimeout(20000);c.setRequestProperty("User-Agent","DOCAI-Android");
  try(InputStream in=c.getInputStream()){
   ByteArrayOutputStream o=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;
   while((n=in.read(b))!=-1){require(o.size()+n<=524288);o.write(b,0,n);}
   return new JSONObject(o.toString("UTF-8"));
  }finally{c.disconnect();}
 }
 static JSONObject asset(JSONObject r,String name)throws Exception{
  JSONArray arr=r.getJSONArray("assets");JSONObject found=null;
  for(int i=0;i<arr.length();i++){
   JSONObject x=arr.getJSONObject(i);
   if(x.getString("name").equals(name)){require(found==null&&x.getString("browser_download_url").equals(WEB+"/download/"+r.getString("tag_name")+"/"+name));found=x;}
  }
  require(found!=null);return found;
 }
 static Info lookup()throws Exception{
  JSONObject r=read(API);String tag=r.getString("tag_name");
  require(!r.getBoolean("draft")&&!r.getBoolean("prerelease")&&tag.matches("v[0-9]+[.][0-9]+[.][0-9]+"));
  Info d=new Info();d.version=tag.substring(1);
  if(new SemVer(d.version).compareTo(new SemVer(BuildInfo.VERSION))<=0)return null;
  JSONObject m=read(asset(r,"DOCAI-android-arm64.json").getString("browser_download_url"));
  String name="DOCAI-"+d.version+"-android-arm64.apk";JSONObject file=asset(r,name);
  d.code=m.getInt("version_code");d.sha=m.getString("sha256");d.size=m.getLong("tamano");
  require(d.code>BuildInfo.CODE&&d.size>0&&file.getLong("size")==d.size&&d.sha.matches("[a-fA-F0-9]{64}")&&tag.equals(m.getString("tag"))&&name.equals(m.getString("archivo"))&&d.version.equals(m.getString("version"))&&"estable".equals(m.getString("canal"))&&"android".equals(m.getString("plataforma"))&&"arm64".equals(m.getString("arquitectura")));
  d.url=file.getString("browser_download_url");d.notes=r.optString("body","");d.notes=d.notes.substring(0,Math.min(d.notes.length(),8000));
  d.date=java.time.LocalDate.parse(r.getString("published_at").substring(0,10)).format(java.time.format.DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy",new Locale("es")));
  return d;
 }
 void page(){
  LinearLayout l=a.page("Actualizaciones");
  a.heading(l,BuildInfo.TEXT);
  status=a.label(message,15,false);l.addView(status);
  if(latest!=null){
   a.heading(l,"Versión "+latest.version+" disponible");
   l.addView(a.label(latest.date+" · "+android.text.format.Formatter.formatShortFileSize(a,latest.size),14,false));
   a.entry(l,0xe2c4,"Descargar",this::download);
  }
  a.entry(l,0xe8b6,"Buscar actualizaciones",()->check(true));
  a.entry(l,0xe89e,"Ver las versiones en GitHub",()->a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(WEB))));
  if(latest!=null){
   TextView v=a.label("",15,false);l.addView(v);
   a.renderMessage(v,latest.notes.replace("<","&lt;").replace(">","&gt;"));
  }
 }
 void say(String text){message=text;if(status!=null)status.setText(text);}
 void check(boolean manual){
  if(BuildInfo.RUN==0){if(manual)say("Compilación local sin actualizaciones.");return;}
  if(busy)return;
  long now=System.currentTimeMillis();
  if(!manual&&now-a.prefs.getLong("updateAt",0)<300000)return;
  a.change().putLong("updateAt",now).apply();busy=true;
  if(manual)say("Buscando actualizaciones…");
  new Thread(()->{
   try{
    Info d=lookup();
    a.runOnUiThread(()->{
     if(a.isDestroyed())return;
     busy=false;latest=d;say(d==null?"Tienes la última versión ("+BuildInfo.VERSION+").":"");
     if(banner!=null)a.root.removeView(banner);
     if(d!=null&&!manual){
      banner=a.button("Versión "+d.version+" disponible · Ver",()->{a.root.removeView(banner);page();},true);
      a.root.addView(banner,new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL));
     }
     if(manual&&status!=null&&status.isAttachedToWindow())page();
    });
   }catch(Exception e){a.runOnUiThread(()->{busy=false;if(manual)say("No se pudo consultar GitHub. "+e.getMessage());});}
  }).start();
 }
 void download(){
  if(busy||latest==null)return;
  Info d=latest;busy=true;say("Descargando "+d.version+"…");
  new Thread(()->{
   DownloadManager dm=(DownloadManager)a.getSystemService(Context.DOWNLOAD_SERVICE);
   long id=-1;File verified=null;
   try{
    File dir=a.getExternalFilesDir(null);require(dir!=null);
    String filename="docai-"+UUID.randomUUID()+".apk";
    id=dm.enqueue(new DownloadManager.Request(Uri.parse(d.url)).setTitle("DOC.AI "+d.version).setDestinationInExternalFilesDir(a,null,filename));
    long start=System.currentTimeMillis();
    for(;;){
     Thread.sleep(500);
     if(System.currentTimeMillis()-start>1800000)throw new IOException("Tiempo de descarga agotado");
     try(Cursor c=dm.query(new DownloadManager.Query().setFilterById(id))){
      require(c!=null&&c.moveToFirst());
      int st=c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
      if(st==DownloadManager.STATUS_FAILED)throw new IOException("Error de descarga "+c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON)));
      if(st==DownloadManager.STATUS_SUCCESSFUL)break;
      long percent=100*c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))/d.size;
      a.runOnUiThread(()->say("Descargando "+d.version+" · "+percent+" %"));
     }
    }
    a.runOnUiThread(()->say("Comprobando…"));
    verified=new File(MarkdownFile.newDirectory(a),"DOCAI.apk");
    MessageDigest sha=MessageDigest.getInstance("SHA-256");long size=0;
    try(InputStream in=new FileInputStream(new File(dir,filename));OutputStream out=new FileOutputStream(verified)){
     byte[] b=new byte[65536];int n;
     while((n=in.read(b))!=-1){size+=n;require(size<=d.size);sha.update(b,0,n);out.write(b,0,n);}
    }
    if(size!=d.size||!String.format(Locale.ROOT,"%064x",new java.math.BigInteger(1,sha.digest())).equalsIgnoreCase(d.sha))throw new IOException("Tamaño o SHA-256 incorrecto");
    android.content.pm.PackageInfo pkg=a.getPackageManager().getPackageArchiveInfo(verified.getAbsolutePath(),0);
    require(pkg!=null&&a.getPackageName().equals(pkg.packageName)&&pkg.getLongVersionCode()==d.code);
    Uri uri=new Uri.Builder().scheme("content").authority(a.getPackageName()+".markdown").appendPath(verified.getParentFile().getName()).appendPath(verified.getName()).build();
    a.finished.saved(uri,verified.getName(),DownloadAction.APK);
    a.runOnUiThread(()->say("Descarga comprobada. Confirma la instalación."));
   }catch(Exception e){if(verified!=null)verified.delete();a.runOnUiThread(()->{say("Error de actualización. "+e.getMessage());a.toast(message);});}
   finally{if(id>=0)dm.remove(id);a.runOnUiThread(()->busy=false);}
  }).start();
 }
}
