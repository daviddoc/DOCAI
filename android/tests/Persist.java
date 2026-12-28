package es.doca.ia;
public class Persist {
 public static void main(String[] args)throws Exception{
  Engine e=new Engine(b->{});e.session=42;e.disk=java.nio.file.Files.createTempDirectory("doc-test").resolve("kv").toString().getBytes();
  String[] in={"Contesta brevemente","Hola ".repeat(100)+"¿Qué hora es?"};
  for(int i=0;i<2;i++){
   Engine.reset();int n=e.run(args[0],in,1024,16,3,0);
   System.out.println("disk "+e.reused+" generated "+n+" counted "+e.generated);
   if(n<1||n!=e.generated||i==1&&e.reused<90)throw new AssertionError();
   Engine.release();
  }
 }
}
