package es.doca.ia;
import android.content.Context;
import android.graphics.*;
import android.net.Uri;
import android.util.LruCache;
import android.view.View;
import android.widget.*;
import java.util.concurrent.*;
import java.io.*;
import java.net.*;
import java.util.*;

final class Favicons {
 private static final ExecutorService pool=Executors.newFixedThreadPool(2);
 private static final LruCache<String,Bitmap> cache=new LruCache<>(100);
 private static final Set<String> tried=Collections.synchronizedSet(new HashSet<>());
 static File file(Context c,String key){return new File(c.getCacheDir(),Profiles.key(key)+".png");}
 static Bitmap small(Bitmap b){return Bitmap.createScaledBitmap(b,72,72,true);}
 static void store(Context c,String url,Bitmap b){
  if(b==null||b.isRecycled()||b.getWidth()<8||b.getHeight()<8)return;
  Bitmap icon=small(b);cache.put(url,icon);
  pool.execute(()->{try(FileOutputStream s=new FileOutputStream(file(c,url))){icon.compress(Bitmap.CompressFormat.PNG,100,s);}catch(Exception ignored){}});
 }
 static Bitmap fetch(String key){
  HttpURLConnection con=null;
  try{
   Uri u=Uri.parse(key);if(!"https".equals(u.getScheme())||u.getHost()==null)return null;
   URL url=new URL("https",u.getHost(),"/favicon.ico");
   con=(HttpURLConnection)url.openConnection();con.setInstanceFollowRedirects(false);con.setConnectTimeout(3500);con.setReadTimeout(4500);con.setUseCaches(false);
   if(con.getResponseCode()!=200)return null;
   ByteArrayOutputStream data=new ByteArrayOutputStream();
   try(InputStream s=con.getInputStream()){byte[] raw=new byte[8192];for(int n;(n=s.read(raw))!=-1;){if(data.size()+n>262144)return null;data.write(raw,0,n);}}
   byte[] bytes=data.toByteArray();BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(bytes,0,bytes.length,o);
   if(o.outWidth<8||o.outWidth>1024||o.outHeight<8||o.outHeight>1024)return null;
   return BitmapFactory.decodeByteArray(bytes,0,bytes.length);
  }catch(Exception e){return null;}finally{if(con!=null)con.disconnect();}
 }
 static void display(FrameLayout box,Bitmap bitmap){
  if(bitmap==null)return;
  ImageView icon=new ImageView(box.getContext());icon.setImageBitmap(bitmap);icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
  ColorMatrix grey=new ColorMatrix();grey.setSaturation(0);icon.setColorFilter(new ColorMatrixColorFilter(grey));
  android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(0xfffafafa);d.setStroke(1,0xffa0a0a0);d.setCornerRadius(18);icon.setBackground(d);
  int pad=Math.round(box.getResources().getDisplayMetrics().density*5);icon.setPadding(pad,pad,pad,pad);box.removeAllViews();box.addView(icon,-1,-1);
 }
 static void bind(FrameLayout box,String key,boolean remote){
  Bitmap found=cache.get(key);if(found!=null){display(box,found);return;}
  Context c=box.getContext().getApplicationContext();
  box.post(()->{if(!box.isAttachedToWindow()||!key.equals(box.getTag()))return;
   pool.execute(()->{
    Bitmap b=cache.get(key);File f=file(c,key);
    if(b==null&&f.exists())b=BitmapFactory.decodeFile(f.getPath());
    if(b==null&&remote&&tried.add(key)){b=fetch(key);if(b!=null)store(c,key,b);}
    if(b!=null){Bitmap icon=small(b);cache.put(key,icon);box.post(()->{if(box.isAttachedToWindow()&&key.equals(box.getTag()))display(box,icon);});}
   });
  });
 }
}
