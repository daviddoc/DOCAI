"""Run the actual Java ordering code against a strict container double, without Android."""
from pathlib import Path
import tempfile,subprocess
s=Path('src/Main.java').read_text()
body=s[s.index(' void positionBar()'):s.index(' void launchSettings(')]
assert 'incoming.init();positionBar();' in s
assert 'getBoolean("bottomBar",false)' in s
assert 'barSlot.addView(f,0)' in s and 'barSlot.removeView(findBar)' in s
assert '"bottomBar"' in s.split('boolean validKey')[1].split('JSONObject config')[0]
assert 'putBoolean("bottomBar",i==1).apply();positionBar();' in s
code="""import java.util.*;
class Test {
 static class View { LinearLayout parent; LinearLayout getParent(){return parent;} }
 static class LinearLayout extends View {
  static class LayoutParams {LayoutParams(int w,int h){}}
  List<View> children=new ArrayList<>();
  void addView(View v,int index,LayoutParams p){assert v.parent==null;children.add(index,v);v.parent=this;}
  void addView(View v){addView(v,children.size(),null);}
  void removeView(View v){assert children.remove(v);v.parent=null;}
  void removeAllViews(){while(!children.isEmpty())removeView(children.get(0));}
  int getChildCount(){return children.size();}
 }
 boolean bottom; boolean bottomBar(){return bottom;}
 LinearLayout shell=new LinearLayout(),toolbarDock=new LinearLayout(),barSlot=new LinearLayout();
 View progress=new View(),barLine=new View(),stage=new View(),strip=new View();Test incoming=this;
"""+body+"""
 void check(){
  shell.addView(stage);toolbarDock.addView(barLine);toolbarDock.addView(progress);
  for(int i=0;i<100;i++){
   bottom=i%4==1||i%4==2;positionBar();
   assert shell.children.size()==2&&stage.parent==shell;
   assert shell.children.get(bottom?1:0)==toolbarDock;
   List<View> order=Arrays.asList(barSlot,strip,barLine,progress);
   if(bottom)Collections.reverse(order);
   assert toolbarDock.children.equals(order);
  }
 }
 public static void main(String[] args){new Test().check();}
}"""
with tempfile.TemporaryDirectory() as d:
 f=Path(d)/'Test.java';f.write_text(code)
 subprocess.run(['java','-ea',str(f)],check=True)
print('100 cambios de posición OK')
