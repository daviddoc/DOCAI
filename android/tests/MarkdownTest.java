package es.doca.ia;
import org.commonmark.parser.Parser;
import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension;
import org.commonmark.node.*;
import java.util.*;
import java.nio.file.*;
public class MarkdownTest {
 public static void main(String[] args)throws Exception{
  String raw=new String(Files.readAllBytes(Paths.get(args[0])),"UTF-8");
  Node doc=Parser.builder().extensions(Arrays.asList(TablesExtension.create(),StrikethroughExtension.create())).build().parse(raw);
  CodeBlocks code=new CodeBlocks();doc.accept(code);
  if(!code.contents.equals(Arrays.asList("print(\"Madrid\")")))throw new AssertionError();
  List<String> kinds=new ArrayList<>();
  for(Node n=doc.getFirstChild();n!=null;n=n.getNext())kinds.add(n.getClass().getSimpleName());
  System.out.println(kinds);
  if(!kinds.containsAll(Arrays.asList("Heading","TableBlock","BulletList","FencedCodeBlock")))throw new AssertionError();
 }
}
