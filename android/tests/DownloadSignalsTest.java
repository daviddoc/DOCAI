package es.doca.ia;
public class DownloadSignalsTest {
 public static void main(String[] args){
  DownloadSignals a=new DownloadSignals(),b=new DownloadSignals();
  String x="blob:https://example.org/a",y="blob:https://example.org/b";
  assert a.accept(x,10)&&a.accept(y,20);
  assert !a.accept(x,460)&&b.accept(x,460);
  assert a.accept(x,2010);
  a.clear();
  assert a.accept(x,2011);
  String url="https://example.org/file?signature=1";
  assert a.accept(url,2012)&&!a.accept(url,2013)&&a.accept(url+"2",2014);
  assert a.accept(url,2512);
  assert a.accept("data:,a",2520)&&a.accept("data:,a",2521);
  System.out.println("Señales por documento, duplicados y reintentos OK");
 }
}
