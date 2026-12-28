package es.doca.ia;
import java.io.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import org.json.*;
public class CardTest{
 public static void main(String[] args)throws Exception{
  JSONObject o=new JSONObject();for(String k:"name description scenario mes_example first_mes personality system_prompt".split(" "))o.put(k,"Águila "+k);
  o.put("extensions",new JSONObject().put("docai_memory","Escuela"));
  String json=new JSONObject().put("data",o).put("spec","chara_card_v2").toString();
  ByteArrayOutputStream out=new ByteArrayOutputStream();ImageIO.write(new BufferedImage(32,32,1),"PNG",out);
  byte[] png=Cards.png(out.toByteArray(),json);
  if(ImageIO.read(new ByteArrayInputStream(png)).getWidth()!=32)throw new AssertionError();
  for(byte[] b:new byte[][]{png,json.getBytes("UTF-8")})if(!o.toString().equals(Cards.parse(b).toString()))throw new AssertionError();
  System.out.println("Ficha JSON y PNG OK");
 }
}
