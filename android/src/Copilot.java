package es.doca.ia;
final class Copilot {
 static final String OLD="https://copilot.microsoft.com";
 static final String BASE="https://copilot.cloud.microsoft/home";
 static final String HOME=BASE+"?auth=2&home=1";
 static String service(String key){return OLD.equals(key)?HOME:key;}
 static String restore(String key,String page){
  if(OLD.equals(key))return HOME;
  if(HOME.equals(key)&&(BASE.equals(page)||(BASE+"/").equals(page)))return HOME;
  return page;
 }
 static String profile(String key){return HOME.equals(key)?OLD:key;}
}
