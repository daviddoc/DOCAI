package es.doca.ia;
import org.commonmark.parser.Parser;
import org.commonmark.ext.gfm.tables.TablesExtension;
import java.util.Collections;
public class TableWidthTest {
 static final Parser parser=Parser.builder().extensions(Collections.singletonList(TablesExtension.create())).build();
 static void check(String md,boolean table){
  CodeBlocks info=new CodeBlocks();
  parser.parse(md).accept(info);
  if(info.fullWidth(true)!=table||!info.fullWidth(false))throw new AssertionError(md);
 }
 public static void main(String[] args){
  String header="| País | Capital |";
  check(header,false);
  String md=header+"\n| :--- | :--- |\n";
  check(md,true);
  for(int n=0;n<27;n++){
   String row="| España | Madrid |\n";
   for(int i=1;i<=row.length();i++)check(md+row.substring(0,i),true);
   md+=row;
  }
  check("Aquí tienes la tabla.\n\n"+md,true);
  check("```md\n"+md+"```",false);
  check("…",false);
  check("¿Sí, Maestro?",false);
  System.out.println("OK · cabecera, separador, 27 filas incrementales, texto mixto, código y reintento");
 }
}
