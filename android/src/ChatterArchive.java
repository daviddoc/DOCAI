package es.doca.ia;

import java.io.*;
import java.util.*;
import java.util.zip.*;

final class ChatterArchive implements Closeable {
 static final int MB=1024*1024;
 static final String[] KEYS={"name","description","persona","scenario","examples","greeting","rules"};
 static final String SQL="SELECT name,description,personality,scenario,mes_example,first_mes,system_prompt,type,image_id,post_history_instructions FROM characters WHERE type IN ('character','user') ORDER BY id LIMIT 101";
 final File archive,db;
 ZipFile zip;
 int budget=12*MB;
 ChatterArchive(File dir,InputStream input)throws IOException{
  archive=File.createTempFile("chatter-", ".zip",dir);
  db=new File(archive.getPath()+".sqlite");
  try{
   try(OutputStream out=new FileOutputStream(archive)){copy(input,out,256*MB);}
   zip=new ZipFile(archive);
   if(zip.size()>20000)throw new IOException();
   try(InputStream in=entry("database.sqlite");OutputStream out=new FileOutputStream(db)){
    copy(in,out,128*MB);
   }
  }catch(IOException|RuntimeException e){close();throw e;}
 }
 InputStream entry(String name)throws IOException{
  ZipEntry file=zip.getEntry(name);
  if(file==null||file.isDirectory())throw new IOException();
  return zip.getInputStream(file);
 }
 static void copy(InputStream in,OutputStream out,int remaining)throws IOException{
  byte[] buf=new byte[32768];
  for(int n;(n=in.read(buf))!=-1;){
   if(n>remaining)throw new IOException();
   remaining-=n;out.write(buf,0,n);
  }
 }
 byte[] photo(long id)throws IOException{
  String name="characters/"+id+".png";
  if(zip.getEntry(name)==null)return null;
  try(InputStream in=entry(name);ByteArrayOutputStream out=new ByteArrayOutputStream()){
   copy(in,out,Math.min(4*MB,budget));budget-=out.size();return out.toByteArray();
  }
 }
 static String unique(String name,Set<String> names){
  String result=name;
  for(int i=2;!names.add(result.toLowerCase(Locale.ROOT));i++)result=name+" ("+i+")";
  return result;
 }
 public void close(){
  if(zip!=null)try{zip.close();}catch(IOException ignored){}
  db.delete();archive.delete();
  for(String suffix:new String[]{"-shm","-wal","-journal"})new File(db.getPath()+suffix).delete();
 }
}
