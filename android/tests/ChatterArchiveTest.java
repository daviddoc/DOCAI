package es.doca.ia;
import java.io.*;
import java.util.*;
import java.nio.file.*;
public class ChatterArchiveTest{
 public static void main(String[] args)throws Exception{
  File root=new File(args[1]);
  Set<String> names=new HashSet<>();names.add("igor");
  assert ChatterArchive.unique("Igor",names).equals("Igor (2)");
  assert ChatterArchive.unique("Igor",names).equals("Igor (3)");
  try(InputStream in=new FileInputStream(args[0]);ChatterArchive a=new ChatterArchive(root,in)){
   Files.copy(a.db.toPath(),new File(root,"test.sqlite").toPath());
   for(int i=2;i<args.length;i++)Files.write(new File(root,args[i]+".png").toPath(),a.photo(Long.parseLong(args[i])));
   System.out.println(ChatterArchive.SQL);
   System.out.println(String.join(",",ChatterArchive.KEYS));
  }
  assert root.listFiles((d,n)->n.startsWith("chatter-")).length==0;
 }
}
