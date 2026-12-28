package es.doca.ia;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.CRC32;
import org.json.*;
final class Cards {
 static byte[] png(byte[] image,String json)throws Exception{
  byte[] chunk=("tEXtchara\0"+Base64.getEncoder().encodeToString(json.getBytes("UTF-8"))).getBytes("US-ASCII");
  CRC32 crc=new CRC32();crc.update(chunk);
  ByteArrayOutputStream out=new ByteArrayOutputStream();DataOutputStream d=new DataOutputStream(out);
  d.write(image,0,image.length-12);d.writeInt(chunk.length-4);d.write(chunk);d.writeInt((int)crc.getValue());d.write(image,image.length-12,12);
  return out.toByteArray();
 }
 static JSONObject parse(byte[] file)throws Exception{
  String raw=null;
  if(file.length>8&&file[0]==-119){
   DataInputStream d=new DataInputStream(new ByteArrayInputStream(file));if(d.readLong()!=0x89504e470d0a1a0aL)throw new IOException();
   while(d.available()>=12){
    int n=d.readInt(),type=d.readInt();if(n<0||n>d.available()-4)throw new IOException();
    if(type==0x74455874){
     byte[] data=new byte[n];d.readFully(data);String str=new String(data,"US-ASCII");
     if(str.startsWith("chara\0")||str.startsWith("ccv3\0")){raw=new String(Base64.getDecoder().decode(str.substring(str.indexOf(0)+1)),"UTF-8");break;}
    }else d.skipBytes(n);
    d.readInt();
   }
   if(raw==null)throw new IOException();
  }else raw=new String(file,StandardCharsets.UTF_8);
  if(raw.length()>1048576)throw new IOException();
  JSONObject o=new JSONObject(raw);if(o.optJSONObject("data")!=null)o=o.getJSONObject("data");
  if(o.optString("name").trim().isEmpty())throw new IOException();
  return o;
 }
}
