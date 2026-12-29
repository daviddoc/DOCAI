package es.doca.ia;
import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;
import java.util.*;

public final class MarkdownFile extends ContentProvider {
 static final String MIME="text/markdown";
 static final long TTL=24*60*60*1000L;
 static File folder(Context c){return new File(c.getCacheDir(),"shared-markdown");}
 static void cleanup(Context c){
  File root=folder(c);
  File[] prior=root.listFiles();
  if(prior!=null)for(File d:prior)if(d.lastModified()<System.currentTimeMillis()-TTL){
   File[] children=d.listFiles();if(children!=null)for(File f:children)f.delete();
   d.delete();
  }
 }
 static File newDirectory(Context c)throws IOException{
  cleanup(c);
  File root=folder(c);
  File dir=new File(root,UUID.randomUUID().toString());
  if(!dir.mkdirs())throw new IOException();
  return dir;
 }
 static File create(Context c,String title)throws IOException{
  File dir=newDirectory(c);
  String safe=DownloadName.clean(title.replace('/','-').replace('\\','-'));
  return new File(dir,DownloadName.clean((safe.isEmpty()?"Conversación":safe)+".md"));
 }
 public boolean onCreate(){return true;}
 public String getType(Uri uri){File f=resolve(uri);return f==null?null:f.getName().endsWith(".md")?MIME:DownloadName.type(f.getName(),"application/octet-stream");}
 private File resolve(Uri uri){
  List<String> s=uri.getPathSegments();
  if(s.size()!=2||!s.get(0).matches("[a-f0-9-]{36}")||s.get(1).contains("/")||!s.get(1).equals(DownloadName.clean(s.get(1))))return null;
  File f=new File(new File(folder(getContext()),s.get(0)),s.get(1));
  return f.isFile()&&f.lastModified()>System.currentTimeMillis()-TTL?f:null;
 }
 public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
  File f=resolve(uri);
  if(f==null||!"r".equals(mode))throw new FileNotFoundException();
  return ParcelFileDescriptor.open(f,ParcelFileDescriptor.MODE_READ_ONLY);
 }
 public Cursor query(Uri uri,String[] columns,String selection,String[] args,String order){
  File f=resolve(uri);
  if(columns==null)columns=new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE};
  MatrixCursor c=new MatrixCursor(columns);
  if(f!=null){
   MatrixCursor.RowBuilder row=c.newRow();
   for(String col:columns){
    if(OpenableColumns.DISPLAY_NAME.equals(col))row.add(f.getName());
    else if(OpenableColumns.SIZE.equals(col))row.add(f.length());
    else row.add(null);
   }
  }
  return c;
 }
 public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
 public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
 public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
 static void offer(Ink a,File f,int count,String detail){
  if(a.isDestroyed()||a.isFinishing())return;
  String mime=f.getName().endsWith(".zip")?"application/zip":f.getName().endsWith(".html")?"text/html":MIME;
  new InkDialog.Builder(a).setTitle("Exportar conversación")
   .setMessage(f.getName()+"\n"+count+" mensajes · "+android.text.format.Formatter.formatShortFileSize(a,f.length())+"\n\n"+detail)
   .setNegativeButton("Cancelar",(d,i)->f.delete()).setOnCancelListener(d->f.delete())
   .setNeutralButton("Guardar",(d,i)->{
    a.pendingMarkdown=f;
    try{a.startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
     .setType(mime).putExtra(Intent.EXTRA_TITLE,f.getName()),91);}
    catch(Exception e){a.pendingMarkdown=null;a.toast("No se pudo abrir el selector de archivos");}
   }).setPositiveButton("Compartir",(d,i)->{
    Uri uri=new Uri.Builder().scheme("content").authority(a.getPackageName()+".markdown")
      .appendPath(f.getParentFile().getName()).appendPath(f.getName()).build();
    Intent send=new Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM,uri)
      .putExtra(Intent.EXTRA_TITLE,f.getName()).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
    send.setClipData(ClipData.newUri(a.getContentResolver(),f.getName(),uri));
    try{a.startActivity(Intent.createChooser(send,"Compartir conversación"));}
    catch(Exception e){a.toast("No hay una aplicación compatible. Usa Guardar.");}
   }).show();
 }
 static void copy(Ink a,File f,Uri to){
  new Thread(()->{
   try(InputStream in=new FileInputStream(f);OutputStream out=a.getContentResolver().openOutputStream(to,"wt")){
    byte[] b=new byte[32768];int n;while((n=in.read(b))!=-1)out.write(b,0,n);
   }catch(Exception e){a.runOnUiThread(()->a.toast("No se pudo guardar el archivo"));return;}
   f.delete();a.runOnUiThread(()->a.toast("Conversación guardada"));
  },"Guardar MD").start();
 }
}
