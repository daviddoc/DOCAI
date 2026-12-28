package es.doca.ia;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
public final class ProcessSelection extends Activity {
 protected void onCreate(Bundle b){
  super.onCreate(b);setResult(RESULT_CANCELED);
  try{
   Intent source=getIntent();
   if(b==null&&Intent.ACTION_PROCESS_TEXT.equals(source.getAction())){
    CharSequence text=source.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT);
    if(text!=null&&text.length()>0)startActivity(new Intent(this,Main.class).setAction(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text.toString()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
   }
  }catch(RuntimeException ignored){}
  finish();
 }
}
