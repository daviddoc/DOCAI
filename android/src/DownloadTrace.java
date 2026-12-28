package es.doca.ia;
import android.content.*;
import java.util.ArrayDeque;

// Opt-in, memory only. Do not retain file names, full URLs, headers or exception text.
final class DownloadTrace {
 private final ArrayDeque<String> lines=new ArrayDeque<>();
 private long expires,lastAt;
 private String last="";
 synchronized void failure(String stage,String route,int status,long bytes,String detail){
  lastAt=android.os.SystemClock.elapsedRealtime();
  last="Último fallo · "+stage+"\n"+route+(status>=100&&status<=599?" · HTTP "+status:"")+" · "+bytes+" B\n"+detail;
 }
 synchronized boolean enabled(){
  if(android.os.SystemClock.elapsedRealtime()<expires)return true;
  lines.clear();return false;
 }
 synchronized void add(String page,String target,String route,int code,String type,long bytes,String event){
  if(!enabled())return;
  String site=DownloadOrigin.host(page),host=DownloadOrigin.host(target);
  String mime=type==null?"":type.split(";",2)[0];
  if(!mime.matches("[a-zA-Z0-9.+-]{1,24}/[a-zA-Z0-9.+-]{1,70}"))mime="—";
  if(lines.size()>=24)lines.removeFirst();
  lines.addLast((site.isEmpty()?"Web":site)+" → "+(host.isEmpty()?"local":host)+"\n"+route+(code>=100&&code<=599?" · HTTP "+code:"")+" · "+mime+" · "+bytes+" B\n"+event);
 }
 synchronized void show(Main a){
  boolean on=enabled();
  if(android.os.SystemClock.elapsedRealtime()-lastAt>600000)last="";
  String report=last+(last.isEmpty()||lines.isEmpty()?"":"\n\n")+String.join("\n\n",lines);
  InkDialog.Builder b=new InkDialog.Builder(a).setTitle("Diagnóstico de descargas")
   .setMessage((on?"Activo durante un máximo de 10 minutos.":"Registro detallado desactivado.")+" Último error disponible durante diez minutos. Solo en memoria. Registra dominios, vía, estado, tipo y bytes de las descargas internas. Al desactivar se borra.\n\n"+report)
   .setPositiveButton(on?"Desactivar y borrar":"Activar 10 min",(d,i)->{
    synchronized(this){lines.clear();if(on)last="";expires=on?0:android.os.SystemClock.elapsedRealtime()+600000;}
    if(!on)a.root.postDelayed(this::enabled,600050);
    a.toast(on?"Diagnóstico borrado":"Repite la descarga y vuelve aquí");
   }).setNegativeButton("Cerrar",null);
  if(!report.isEmpty())b.setNeutralButton("Copiar",(d,i)->a.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Diagnóstico DOC.AI",report)));
  b.show();
 }
}
