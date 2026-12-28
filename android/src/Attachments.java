package es.doca.ia;
import android.content.*;
import android.graphics.*;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.*;
import java.util.*;
import java.util.zip.*;
import java.io.*;
import java.nio.*;
import java.nio.charset.*;
import org.xmlpull.v1.XmlPullParser;

final class Attachments {
 static byte[] read(InputStream in,int max)throws Exception{
  ByteArrayOutputStream data=new ByteArrayOutputStream();
  byte[] buf=new byte[16384];
  for(int n;(n=in.read(buf))!=-1;){if(n+data.size()>max)throw new IOException("El archivo supera el límite");data.write(buf,0,n);}
  return data.toByteArray();
 }
 static String text(ContentResolver cr,Uri uri,String name)throws Exception{
  StringBuilder b=new StringBuilder();
  if(name.endsWith(".pdf")||"application/pdf".equals(cr.getType(uri))){
   if(Build.VERSION.SDK_INT<35)throw new IOException("Extraer texto de PDF requiere Android 15");
   try(PdfRenderer pdf=new PdfRenderer(cr.openFileDescriptor(uri,"r"))){
    if(pdf.getPageCount()>100)throw new IOException("Máximo 100 páginas");
    for(int i=0;i<pdf.getPageCount();i++)try(PdfRenderer.Page page=pdf.openPage(i)){
     for(android.graphics.pdf.content.PdfPageTextContent t:page.getTextContents()){
      b.append(t.getText()).append('\n');if(b.length()>49000)throw new IOException("Selecciona un documento más corto");
     }
    }
   }
  }else if(name.endsWith(".docx")||name.endsWith(".odt")){
   try(ZipInputStream zip=new ZipInputStream(cr.openInputStream(uri))){
    int entries=0,remaining=8388608;
    for(ZipEntry e;(e=zip.getNextEntry())!=null;){
     if(++entries>512)throw new IOException();
     byte[] xml=read(zip,remaining);remaining-=xml.length;
     if(!e.getName().equals("word/document.xml")&&!e.getName().equals("content.xml"))continue;
     XmlPullParser x=android.util.Xml.newPullParser();x.setInput(new ByteArrayInputStream(xml),"UTF-8");
     for(int event=x.next();event!=1;event=x.next()){
      if(event==4)b.append(x.getText());
      if(event==3&&"p".equals(x.getName()))b.append('\n');
     }break;
    }
   }
  }else try(InputStream in=cr.openInputStream(uri)){
   b.append(StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(read(in,196000))));
  }
  String value=b.toString().trim();
  if(value.isEmpty()||value.indexOf(0)>=0||value.length()>49000)throw new IOException("Sin texto legible o más de 49 000 caracteres");
  return value;
 }
 static byte[] jpeg(ContentResolver cr,Uri uri)throws Exception{
  Bitmap b=ImageDecoder.decodeBitmap(ImageDecoder.createSource(cr,uri),(d,info,src)->{
   int w=info.getSize().getWidth(),h=info.getSize().getHeight();float f=Math.min(1f,1024f/Math.max(w,h));
   d.setTargetSize(Math.max(1,(int)(w*f)),Math.max(1,(int)(h*f)));d.setAllocator(1);
  });
  ByteArrayOutputStream out=new ByteArrayOutputStream();b.compress(Bitmap.CompressFormat.JPEG,90,out);b.recycle();return out.toByteArray();
 }
}
