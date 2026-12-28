package es.doca.ia;
public class LongChat {
 public static void main(String[] args)throws Exception{
  Engine.reset();Engine e=new Engine(b->{});e.compact=true;e.reason=2;
  String[] all=new String[202];all[0]="Asistente breve";all[201]="Di sí.";
  for(int i=1;i<201;i++)all[i]="Turno "+i;
  int n=e.run(args[0],all,2048,16,4,0);
  System.out.println("input "+e.used+" omitted "+e.removed+" output "+n);
  if(n<1||e.removed>=68)throw new AssertionError();
  int m=e.run(args[0],all,1024,512,4,0);
  System.out.println("input "+e.used+" omitted "+e.removed+" output "+m);
  if(m<1||e.removed<=0||e.used>512)throw new AssertionError();
  Engine.release();
 }
}
