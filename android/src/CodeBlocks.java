package es.doca.ia;
import org.commonmark.node.*;
import java.util.ArrayList;

final class CodeBlocks extends AbstractVisitor {
 final ArrayList<String> contents=new ArrayList<>();
 boolean hasTable;
 @Override public void visit(CustomBlock block){
  if(block instanceof org.commonmark.ext.gfm.tables.TableBlock)hasTable=true;
  super.visit(block);
 }
 boolean fullWidth(boolean compact){return !compact||hasTable;}
 void add(String s){
  contents.add(s.endsWith("\n")?s.substring(0,s.length()-1):s);
 }
 @Override public void visit(FencedCodeBlock block){add(block.getLiteral());}
 @Override public void visit(IndentedCodeBlock block){add(block.getLiteral());}
}
