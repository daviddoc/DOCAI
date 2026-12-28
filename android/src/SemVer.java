package es.doca.ia;
import java.math.BigInteger;
import java.util.regex.*;
final class SemVer implements Comparable<SemVer>{
 static final String N="(0|[1-9][0-9]*)",IDS="[a-zA-Z0-9-]+(?:[.][a-zA-Z0-9-]+)*";
 final BigInteger[] core=new BigInteger[3]; final String[] pre;
 SemVer(String s){
  Matcher m=Pattern.compile(N+"[.]"+N+"[.]"+N+"(?:-("+IDS+"))?(?:[+]"+IDS+")?").matcher(s);
  if(!m.matches())throw new IllegalArgumentException("Versión incorrecta");
  for(int i=0;i<3;i++)core[i]=new BigInteger(m.group(i+1));
  pre=m.group(4)==null?new String[0]:m.group(4).split("[.]");
  for(String p:pre)if(p.matches("0[0-9]+"))throw new IllegalArgumentException("Versión incorrecta");
 }
 public int compareTo(SemVer other){
  for(int i=0;i<3;i++){int c=core[i].compareTo(other.core[i]);if(c!=0)return c;}
  String[] b=other.pre;
  if(pre.length==0||b.length==0)return Integer.compare(b.length,pre.length);
  for(int i=0;i<Math.min(pre.length,b.length);i++){
   boolean x=pre[i].matches("[0-9]+"),y=b[i].matches("[0-9]+");
   int c=x&&y?new BigInteger(pre[i]).compareTo(new BigInteger(b[i])):x?-1:y?1:pre[i].compareTo(b[i]);
   if(c!=0)return c;
  }
  return Integer.compare(pre.length,b.length);
 }
}
