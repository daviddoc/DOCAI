package es.doca.ia;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.webkit.*;
import android.widget.*;
import java.util.*;
import java.io.*;
import org.json.*;

public class Main extends Ink {
 static class Site {
  String name,url,group,index;
  Site(String n,String u,String g){name=n;url=u;group=g;index=norm(n+" "+g+" "+u);}
 }
 final ResourcesPanel resources=new ResourcesPanel(this);
 final ActivityWatch activity=new ActivityWatch(this);
 class Tab {
  Map<String,FrameFile> frameOffers;
  Tab popupSource;
  boolean plain,chatReady;
  boolean chat(){return DownloadOrigin.same(s.url,"https://chatgpt.com");}
  boolean scripts(){return !plain&&(!chat()||chatReady);}
  long document,touched;
  final DownloadSignals requests=new DownloadSignals();
  boolean canDownload(){return this==current||this==second||(touched>0&&SystemClock.elapsedRealtime()-touched<5000);}
  long revision,lastEvent;int downloads;boolean retiring,bridge;
  long job,grace,started;int phase;boolean watch,probing,installed;
  Incoming.Batch pending;boolean styled;
  String lastQuery="",lastAnswer="";long tracked;
  Site s; WebView w; String url,title; Bundle state;
  Tab(Site site){s=site;url=s.url;}
 }
 ArrayList<Site> sites=new ArrayList<>();
 ArrayList<Tab> tabs=new ArrayList<>();
 LinkedList<Tab> recent=new LinkedList<>();
 Tab current;
 final Updates updates=new Updates(this);
 FinishedDownloads finished;
 final BinaryPipe binaryPipe=new BinaryPipe();
 final SavePicker savePicker=new SavePicker();
 final DownloadTrace trace=new DownloadTrace();
 final DownloadCoordinator files=new DownloadCoordinator(this);
 final Transfers transfers=new Transfers(this);
 SharedPreferences prefs;
 FrameLayout stage;
 LinearLayout shell,overlay,bar,findBar,barSlot,toolbarDock;
 View barLine;
 ListView scroll;
 TextView caption,host,progress;
 EditText query;

 int section=2;
 String group="";
 final Incoming incoming=new Incoming(this);
 final Visuals visuals=new Visuals(this);
 ValueCallback<Uri[]> chooser;
 void dismiss(){root.removeCallbacks(filter);root.removeCallbacks(prepareLast);hide();if(overlay!=null){root.removeView(overlay);overlay=null;}query=null;scroll=null;directoryNav=null;categoryStrip=null;directoryRows=null;resources.display=null;resources.ui.removeCallbacks(resources.sample);activity.center=null;root.removeCallbacks(activity.update);}
 LinearLayout panel(boolean side){return panel(side,false);}
 LinearLayout panel(boolean side,boolean selector){
  dismiss();overlay=col();overlay.setBackgroundColor(0x66000000);action(overlay,this::back);overlay.setBackgroundColor(0x66000000);
  root.addView(overlay,-1,-1);
  LinearLayout p=selector?new DrawerPanel(this):col();p.setBackgroundColor(paper);p.setClickable(true);
  if(side){overlay.addView(p,Math.min(dp(420),Math.max(dp(280),root.getWidth()-dp(32))),-1);p.setTranslationX(-dp(65));p.animate().translationX(0).setDuration(145);}
  else overlay.addView(p,-1,-1);
  return p;
 }
 void header(LinearLayout p,String title){
  LinearLayout h=row();pad(h,8,4);h.addView(icon(0xe5c4,"Volver",this::back));fill(h,label(title,21,true));p.addView(h);line(p,true);
 }
 SharedPreferences.Editor change(){return prefs.edit();}
 boolean flag(Site s,String key){return prefs.getBoolean(key+s.url,false);}
 void toggle(Site s,String key){change().putBoolean(key+s.url,!flag(s,key)).apply();}
 void migrateCopilot(){
  SharedPreferences.Editor ed=change();
  boolean changed=false;
  for(String prefix:new String[]{"fav","desk","light","cookies","browser","zoom","app:"}){
   String from=prefix+Copilot.OLD,to=prefix+Copilot.HOME;
   if(!prefs.contains(from))continue;
   if(!prefs.contains(to)){
    if(prefix.equals("zoom"))ed.putInt(to,prefs.getInt(from,100));
    else if(prefix.equals("app:"))ed.putString(to,prefs.getString(from,""));
    else ed.putBoolean(to,prefs.getBoolean(from,false));
   }
   ed.remove(from);changed=true;
  }
  if(Copilot.OLD.equals(prefs.getString("startSite",""))){ed.putString("startSite",Copilot.HOME);changed=true;}
  if(changed)ed.apply();
 }
 Site byUrl(String u){u=Copilot.service(u);for(Site s:sites)if(s.url.equals(u))return s;return null;}
 boolean fullSelector;
 int startMode(){return prefs.getInt("startMode",Launch.FAV);}
 int drawerMode(){return prefs.getInt("drawerMode",Launch.OPEN);}
 Site startSite(){
  Site s=byUrl(prefs.getString("startSite",""));
  return s==null||flag(s,"browser")?null:s;
 }
 Tab lastTab(){
  int i=Launch.last(tabs.size(),prefs.getInt("last",0));
  return i<0?null:tabs.get(i);
 }
 void startPage(){
  Site site=startSite();
  int mode=Launch.resolve(startMode(),tabs.size(),site!=null);
  if(mode<=Launch.ALL){
   fullSelector=true;directory(mode,false);
   if(current==null&&prefs.getBoolean("prepareLast",false))root.postDelayed(prepareLast,850);
  }else if(mode==Launch.LAST){show(current!=null?current:lastTab());}
  else if(mode==Launch.SITE){launch(site,false);}
  else if(mode==Launch.LOCAL){directory(Launch.FAV,false);local();}
  else if(mode==Launch.PROMPTS)library("");
  else history("",0);
 }
 static boolean warming;
 void warmEngine(){
  if(warming||!prefs.getBoolean("warmEngine",true)||startMode()==Launch.LOCAL)return;
  warming=true;
  try{
   androidx.webkit.WebViewStartUpConfig config=new androidx.webkit.WebViewStartUpConfig.Builder(task->new Thread(()->{
    try{task.run();}catch(RuntimeException|LinkageError ignored){}
   },"DOC-WebView").start()).build();
   androidx.webkit.WebViewCompat.startUpWebView(getApplicationContext(),config,result->{});
  }catch(RuntimeException|LinkageError ignored){}
 }
 boolean lowMemory(){
  ActivityManager am=getSystemService(ActivityManager.class);
  ActivityManager.MemoryInfo info=new ActivityManager.MemoryInfo();am.getMemoryInfo(info);
  return am.isLowRamDevice()||info.lowMemory||info.availMem<Math.max(info.threshold*2,1200L*1048576);
 }
 boolean unmetered(){
  try{
   android.net.ConnectivityManager cm=getSystemService(android.net.ConnectivityManager.class);
   android.net.NetworkCapabilities c=cm.getNetworkCapabilities(cm.getActiveNetwork());
   return c!=null&&c.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED)&&c.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_NOT_METERED);
  }catch(RuntimeException ex){return false;}
 }
 final Runnable prepareLast=()->{
  Tab t=lastTab();
  if(current!=null||query==null||query.length()!=0||t==null||t.w!=null||t.state!=null||flag(t.s,"browser"))return;
  if(!Launch.mayPrepare(startMode(),prefs.getBoolean("prepareLast",false),this.foreground,unmetered(),lowMemory(),tabs.size()))return;
  if(createWeb(t)){recent.remove(t);recent.addLast(t);t.w.loadUrl(safe(t));}
 };
 void selectStart(){
  String[] items=Launch.names.clone();
  if(startSite()!=null)items[Launch.SITE]+=" · "+startSite().name;
  new InkDialog.Builder(this).setTitle("Al abrir DOC.AI").setSingleChoiceItems(items,startMode(),(d,i)->{
   d.dismiss();
   if(i==Launch.SITE)chooseStartSite();
   else{change().putInt("startMode",i).remove("startSite").apply();settings();}
  }).setNegativeButton("Cancelar",null).show();
 }
 void chooseStartSite(){
  ArrayList<Site> all=new ArrayList<>();
  for(Site s:sites)if(!flag(s,"browser"))all.add(s);
  all.sort((a,b)->{int fav=Boolean.compare(flag(b,"fav"),flag(a,"fav"));return fav!=0?fav:a.name.compareToIgnoreCase(b.name);});
  ArrayList<String> names=new ArrayList<>();
  for(Site s:all)names.add((flag(s,"fav")?"★  ":"")+s.name+(s.group.equals("Personales")?" · "+Uri.parse(s.url).getHost():""));
  new InkDialog.Builder(this).setTitle("IA integrada de inicio").setItems(names.toArray(new String[0]),(d,i)->{
   change().putInt("startMode",Launch.SITE).putString("startSite",all.get(i).url).apply();settings();
  }).setNegativeButton("Cancelar",null).show();
 }
 boolean bottomBar(){return prefs.getBoolean("bottomBar",false);}
 void positionBar(){
  // Move only the chrome. Keep the WebViews mounted, including split view.
  boolean below=bottomBar();
  if(toolbarDock.getParent()==shell)shell.removeView(toolbarDock);
  toolbarDock.removeAllViews();
  View[] order=below?new View[]{progress,barLine,incoming.strip,barSlot}
                    :new View[]{barSlot,incoming.strip,barLine,progress};
  for(View view:order)toolbarDock.addView(view);
  shell.addView(toolbarDock,below?shell.getChildCount():0,new LinearLayout.LayoutParams(-1,-2));
 }
 void launchSettings(LinearLayout l){
  heading(l,"Inicio y navegación · "+BuildInfo.VERSION);
  String[] positions={"Arriba","Abajo"};
  entry(l,0xe8b8,"Posición de la barra · "+positions[bottomBar()?1:0],()->new InkDialog.Builder(this)
   .setTitle("Posición de la barra").setSingleChoiceItems(positions,bottomBar()?1:0,(d,i)->{
    if(bottomBar()!=(i==1)){change().putBoolean("bottomBar",i==1).apply();positionBar();}
    d.dismiss();settings();
   }).setNegativeButton("Cancelar",null).show());
  String target=startMode()==Launch.SITE?(startSite()==null?"Favoritas":startSite().name):Launch.names[startMode()];
  entry(l,0xe88a,"Al abrir DOC.AI · "+target,this::selectStart);
  entry(l,0xe5d2,"Menú lateral · "+Launch.names[drawerMode()],()->new InkDialog.Builder(this).setTitle("Al abrir el menú lateral").setSingleChoiceItems(Arrays.copyOf(Launch.names,3),drawerMode(),(d,i)->{
   change().putInt("drawerMode",i).apply();d.dismiss();settings();
  }).setNegativeButton("Cancelar",null).show());
  l.addView(label("El inicio se aplica al arrancar o pulsar el icono. Al volver desde Recientes se conserva la pantalla en uso.",14,false));
  heading(l,"Carga de las webs");
  CheckBox warm=check("Preparar el motor web al iniciar");
  warm.setChecked(prefs.getBoolean("warmEngine",true));warm.setOnCheckedChangeListener((v,on)->{change().putBoolean("warmEngine",on).apply();if(on)warmEngine();});l.addView(warm);
  l.addView(label("Adelanta la inicialización de WebView sin abrir ninguna IA.",14,false));
  CheckBox prepare=check("Precargar la última IA en redes sin coste medido");
  prepare.setChecked(prefs.getBoolean("prepareLast",false));prepare.setOnCheckedChangeListener((v,on)->change().putBoolean("prepareLast",on).apply());l.addView(prepare);
  l.addView(label("En Abiertas, Favoritas o Todas puede contactar con la última web integrada antes de tocarla, usando su propia sesión. Solo con RAM disponible. Consume datos y batería.",14,false));
 }
 protected void onNewIntent(Intent i){
  super.onNewIntent(i);
  if(ResourcesPanel.PAGE.equals(i.getAction())){resources.page();return;}
  if(activity.open(i))return;
  if(Intent.ACTION_MAIN.equals(i.getAction())&&i.hasCategory(Intent.CATEGORY_LAUNCHER)){setIntent(i);return;}
  incoming.receive(i);
 }
 protected void onCreate(Bundle b){
  super.onCreate(b);
  MarkdownFile.cleanup(this);
  finished=new FinishedDownloads(this);
  prefs=getSharedPreferences("docia",0);migrateCopilot();
  warmEngine();
  shell=col();root.addView(shell,-1,-1);
  toolbarDock=col();barSlot=col();
  bar=row();pad(bar,3,2);barSlot.addView(bar);
  bar.addView(icon(0xe5d2,"Pestañas",()->directory(drawerMode(),false)));
  bar.addView(icon(0xe8b6,"Buscar IA",()->directory(2,true)));
  LinearLayout names=col();caption=label("",15,true);host=label("",12,false);host.setTextColor(alpha(190));
  for(TextView v:new TextView[]{caption,host}){v.setSingleLine();v.setEllipsize(TextUtils.TruncateAt.END);v.setGravity(17);names.addView(v);}
  action(names,this::options);names.setOnLongClickListener(v->{previous();return true;});fill(bar,names);
  TextView cycle=icon(0xe8d4,"Pestaña siguiente",()->cycleTab(1));
  cycle.setTooltipText("Siguiente pestaña · Mantén pulsado para retroceder");
  cycle.setOnLongClickListener(v->{cycleTab(-1);return true;});
  cycle.setAccessibilityDelegate(new View.AccessibilityDelegate(){
   public void onInitializeAccessibilityNodeInfo(View v,android.view.accessibility.AccessibilityNodeInfo info){
    super.onInitializeAccessibilityNodeInfo(v,info);
    info.addAction(new android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_LONG_CLICK,"Pestaña anterior"));
   }
  });
  bar.addView(cycle);bar.addView(icon(0xe5d4,"Controles",this::options));
  line(toolbarDock,false);barLine=toolbarDock.getChildAt(0);
  progress=label("",1,false);progress.setBackgroundColor(ink);progress.setPivotX(0);progress.setScaleX(0);toolbarDock.addView(progress,-1,dp(2));
  stage=new FrameLayout(this);stage.setBackgroundColor(paper);fill(shell,stage);
  try(BufferedReader r=new BufferedReader(new InputStreamReader(getAssets().open("catalogo.txt")))){
   String g="",x;while((x=r.readLine())!=null){if(x.startsWith("#"))g=x.substring(1);else{int k=x.lastIndexOf(' ');sites.add(new Site(x.substring(0,k),"https://"+x.substring(k+1),g));}}
   JSONArray extra=new JSONArray(prefs.getString("extra","[]"));for(int i=0;i<extra.length();i++){JSONArray a=extra.getJSONArray(i);if(!Copilot.HOME.equals(a.getString(1)))sites.add(new Site(a.getString(0),a.getString(1),"Personales"));}
   if(!prefs.contains("init")){for(int i:new int[]{0,1,2,3,4,5,6,7,24})toggle(sites.get(i),"fav");change().putBoolean("init",true).apply();}
   if(!prefs.getBoolean("catalog2",false)){
    for(Site s:sites)if(s.name.equals("Google AI Studio")||s.name.equals("Google Flow")||s.name.startsWith("GLM")||s.name.equals("Z.ai"))change().putBoolean("fav"+s.url,true).apply();
    change().putBoolean("catalog2",true).apply();
   }
   if(!prefs.getBoolean("catalog4",false)){
    for(Site s:sites)if(s.name.equals("Euria")||s.name.equals("Lumo"))change().putBoolean("fav"+s.url,true).apply();
    change().putBoolean("catalog4",true).apply();
   }
   JSONArray saved=new JSONArray(prefs.getString("tabs","[]"));
   for(int i=0;i<saved.length();i++){JSONArray a=saved.getJSONArray(i);Site s=byUrl(a.getString(0));if(s!=null){Tab t=new Tab(s);t.url=Copilot.restore(a.getString(0),a.getString(1));t.job=Copilot.OLD.equals(a.getString(0))?0:a.optLong(2);tabs.add(t);}}
  }catch(Exception e){toast("No se pudo leer el catálogo completo");}
  incoming.init();positionBar();resources.init();activity.init();
  if(ResourcesPanel.PAGE.equals(getIntent().getAction())){resources.page();setIntent(new Intent(this,Main.class));return;}
  if(activity.open(getIntent())){setIntent(new Intent(this,Main.class));return;}
  if(b==null&&incoming.receive(getIntent())){setIntent(new Intent(this,Main.class).setAction(Intent.ACTION_MAIN));return;}
  else if(b!=null&&b.getBoolean("resumeWeb",false)&&lastTab()!=null)show(lastTab());
  else startPage();
 }
 protected void onSaveInstanceState(Bundle out){
  out.putBoolean("resumeWeb",current!=null&&overlay==null);super.onSaveInstanceState(out);
 }
 void cycleTab(int step){
  int index=Launch.cycle(tabs.size(),tabs.indexOf(current),step);
  if(index<0){directory(Launch.FAV,false);return;}
  Tab target=tabs.get(index);
  if(second==null)show(target);
  else if(target==second)activate(target);
  else split(target,second);
 }
 void previous(){if(recent.size()>1)show(recent.get(1));else if(tabs.size()>1)show(tabs.get((tabs.indexOf(current)+1)%tabs.size()));else directory(1,false);}
 void local(){hide();trim(capacity());startActivity(new Intent(this,Local.class));}
 final int[] sectionPosition=new int[3],sectionOffset=new int[3];
 LinearLayout directoryNav;
 HorizontalScrollView categoryStrip;
 DirectoryRows directoryRows;
 static final class DirectoryRows extends BaseAdapter {
  ArrayList<java.util.function.Function<View,View>> items=new ArrayList<>();
  public int getCount(){return items.size();}
  public Object getItem(int i){return items.get(i);}
  public long getItemId(int i){return i;}
  public View getView(int i,View unused,ViewGroup parent){return items.get(i).apply(unused);}
 }
 void selectSection(int next){
  if(scroll==null||query==null||directoryNav==null)return;
  if(next==section&&query.length()==0)return;
  if(query.length()==0&&scroll.getChildCount()>0){
   sectionPosition[section]=scroll.getFirstVisiblePosition();
   sectionOffset[section]=scroll.getChildAt(0).getTop();
  }
  if(query.length()!=0)query.setText("");
  root.removeCallbacks(filter);
  section=next;
  for(int i=0;i<directoryNav.getChildCount();i++)
   ((DrawerItem)directoryNav.getChildAt(i)).selectTab(i==section);
  categoryStrip.setVisibility(section==Launch.ALL?View.VISIBLE:View.GONE);
  render();
  scroll.setSelectionFromTop(Math.min(sectionPosition[next],Math.max(0,scroll.getCount()-1)),sectionOffset[next]);
 }
 void directory(int mode,boolean focus){
  section=mode;group="";
  DrawerPanel p=(DrawerPanel)panel(current!=null&&!focus&&!fullSelector,true);fullSelector=false;
  Arrays.fill(sectionPosition,0);Arrays.fill(sectionOffset,0);
  LinearLayout h=row();pad(h,10,5);TextView title=label("DOC.AI",24,true);title.setLetterSpacing(.06f);title.setMaxLines(1);title.setAutoSizeTextTypeUniformWithConfiguration(9,24,1,android.util.TypedValue.COMPLEX_UNIT_DIP);pad(title,6,0);fill(h,title);
  h.addView(icon(0xe8b8,"Herramientas",this::tools));h.addView(icon(0xe3c9,"Bloc de prompts y consulta múltiple",()->notes(null)));h.addView(icon(0xe145,"Añadir web",this::custom));if(current!=null)h.addView(icon(0xe5cd,"Cerrar",this::dismiss));p.addView(h);
  if(!focus&&getResources().getConfiguration().screenHeightDp>420){
   LinearLayout local=row();pad(local,14,4);
   fill(local,button("Agentes locales  ·  GGUF",this::local,true));p.addView(local);
   LinearLayout shortcuts=row();pad(shortcuts,14,2);
   fill(shortcuts,new DrawerItem(this,"Prompts",DrawerItem.BOOK,false,()->library("")));
   shortcuts.addView(new View(this),dp(8),1);
   fill(shortcuts,new DrawerItem(this,"Historial",DrawerItem.CLOCK,false,()->history("",0)));
   p.addView(shortcuts);
  }
  query=edit("Buscar IA o categoría");LinearLayout q=row();pad(q,14,4);fill(q,query);q.addView(icon(0xe7f4,"Centro de actividad",activity::center));p.addView(q);
  LinearLayout nav=row();directoryNav=nav;pad(nav,10,1);p.addView(nav);
  String[] labels={"Abiertas","Favoritas","Todas"};
  for(int i=0;i<labels.length;i++){
   int j=i;
   fill(nav,new DrawerItem(this,labels[i],DrawerItem.TAB,section==i,()->selectSection(j)));
  }
  {
   HorizontalScrollView hs=new HorizontalScrollView(this);categoryStrip=p.categories=hs;
   hs.setVisibility(section==Launch.ALL?View.VISIBLE:View.GONE);hs.setHorizontalScrollBarEnabled(false);LinearLayout cats=row();pad(cats,12,4);hs.addView(cats);p.addView(hs);
   Set<String> gs=new LinkedHashSet<>();gs.add("");for(Site s:sites)gs.add(s.group);
   for(String g:gs){TextView v=button(g.isEmpty()?"Todo":g,()->{group=g;for(int j=0;j<cats.getChildCount();j++){View a=cats.getChildAt(j);if(a instanceof TextView)shape((TextView)a,g.equals(a.getTag()));}render();},g.isEmpty());v.setTag(g);v.setMinHeight(dp(36));cats.addView(v);cats.addView(new View(this),dp(6),1);}
  }
  scroll=new ListView(this);directoryRows=new DirectoryRows();scroll.setAdapter(directoryRows);scroll.setDivider(new ColorDrawable(alpha(62)));scroll.setDividerHeight(dp(1));scroll.setItemsCanFocus(true);fill(p,scroll);
  query.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){}public void afterTextChanged(Editable s){root.removeCallbacks(filter);root.postDelayed(filter,110);}});
  render();
  if(focus){EditText e=query;e.requestFocus();e.postDelayed(()->{if(query==e)getSystemService(InputMethodManager.class).showSoftInput(e,1);},130);}
 }
 final Runnable filter=()->{if(query!=null)render();};
 static String norm(String x){return java.text.Normalizer.normalize(x.toLowerCase(Locale.ROOT),java.text.Normalizer.Form.NFD).replaceAll("\\p{M}","");}
 void render(){
  String term=norm(query.getText().toString().trim());
  boolean search=!term.isEmpty();String prev="";int n=0;
  ArrayList<java.util.function.Function<View,View>> rows=new ArrayList<>();
  if((section==1||search||section==2)&&(section!=Launch.ALL||group.isEmpty())){
   boolean first=true;
   for(Row agent:rows("SELECT id,name,favorite FROM agents ORDER BY favorite DESC,name COLLATE NOCASE")){
    boolean fav=agent.n("favorite")==1;
    if(search?!norm(agent.s("name")).contains(term):section==1&&!fav)continue;
    if(first){rows.add(old->sectionLabel("Mis agentes"));first=false;}
    rows.add(old->{
     LinearLayout line=row();pad(line,14,6);
     Runnable open=()->{hide();trim(capacity());startActivity(new Intent(this,Local.class).putExtra("openAgent",agent.id()));};
     line.addView(icon(0xe0b7,"Abrir agente",open));
     TextView title=label(agent.s("name"),16,true);pad(title,10,12);fill(line,title);action(line,open);
     TextView star=icon(0xe838,fav?"Quitar de favoritas":"Añadir a favoritas",()->{changeFavorite(agent.id());render();});
     star.setTextColor(fav?ink:alpha(75));line.addView(star);return line;
    });n++;
   }
  }
  if(section==0&&!search){
   rows.add(old->sectionLabel("Pestañas · "+tabs.size()));
   for(Tab t:tabs){rows.add(old->item(t.s,t,old));n++;}
  }else for(Site s:sites){
   if(search?!s.index.contains(term):section==1&&!flag(s,"fav"))continue;
   if(section==Launch.ALL&&!group.isEmpty()&&!group.equals(s.group))continue;
   if(!s.group.equals(prev)){rows.add(old->sectionLabel(s.group));prev=s.group;}
   rows.add(old->item(s,null,old));n++;
  }
  if(n==0)rows.add(old->sectionLabel(section==0&&!search?"Sin pestañas abiertas":"Sin resultados"));
  if(n==0||section!=2&&!search)rows.add(old->{
   LinearLayout l=row();pad(l,14,18);fill(l,button("Explorar el catálogo  ·  "+sites.size(),()->selectSection(2),false));return l;
  });
  directoryRows.items=rows;
  directoryRows.notifyDataSetChanged();
 }
 View sectionLabel(String name){LinearLayout l=col();heading(l,name);return l;}
 final class SiteRow extends LinearLayout {
  Tab tab;Site site;
  final FrameLayout logo=new FrameLayout(Main.this);
  final TextView mon=label("",14,true),name=label("",16,true),desc=label("",12,false);
  final ProgressBar running=new ProgressBar(Main.this,null,android.R.attr.progressBarStyleSmall);
  final TextView marker=label("",19,true);
  final TextView star=icon(0xe838,"Cambiar favorito",this::favorite);
  final TextView closeTab=icon(0xe5cd,"Cerrar pestaña",()->close(tab));
  SiteRow(){
   super(Main.this);setGravity(Gravity.CENTER_VERTICAL);pad(this,14,5);
   mon.setGravity(17);shape(mon,true);addView(logo,dp(38),dp(38));
   LinearLayout words=col();pad(words,12,4);words.addView(name);
   desc.setSingleLine();desc.setEllipsize(TextUtils.TruncateAt.END);desc.setTextColor(alpha(185));
   words.addView(desc);fill(this,words);addView(running,dp(22),dp(22));addView(marker);addView(star);addView(closeTab);
   action(this,()->{if(tab!=null)show(tab);else launch(site,false);});
   setOnLongClickListener(v->{siteMenu(site);return true;});
  }
  void favorite(){
   int pos=scroll.getFirstVisiblePosition(),y=scroll.getChildCount()==0?0:scroll.getChildAt(0).getTop();
   toggle(site,"fav");
   if(section==1&&query.length()==0){render();scroll.setSelectionFromTop(pos,y);}
   else bind(site,tab);
  }
  void bind(Site s,Tab t){
   site=s;tab=t;name.setText(s.name);
   desc.setText(t==null?Uri.parse(s.url).getHost():(t==current?"Activa · ":"")+(t.title==null?t.url:t.title));
   int phase=t==null?0:t.phase;
   running.setVisibility(phase==1?VISIBLE:GONE);running.setContentDescription("Generando");
   marker.setVisibility(phase>1?VISIBLE:GONE);marker.setText(Alerts.icons[phase]);
   marker.setContentDescription(Alerts.labels[phase]);marker.setTextColor(phase==2?Color.rgb(26,173,135):Color.rgb(226,115,72));
   if(phase>0)desc.setText(Alerts.labels[phase]);
   logo.setTag(s.url);logo.removeAllViews();
   mon.setText(s.name.substring(0,Math.min(2,s.name.length())).toUpperCase(Locale.ROOT));logo.addView(mon,-1,-1);
   if(prefs.getBoolean("favicons",false))Favicons.bind(logo,s.url,!s.group.equals("Personales"));
   star.setVisibility(t==null?VISIBLE:GONE);closeTab.setVisibility(t==null?GONE:VISIBLE);
   if(t==null){
    boolean fav=flag(s,"fav");
    star.setContentDescription((fav?"Quitar de favoritas · ":"Añadir a favoritas · ")+s.name);
    if(fav)shape(star,true);
    else{star.setTextColor(ink);star.setBackground(tapFeedback());}
   }
  }
 }
 View item(Site s,Tab tab,View old){
  SiteRow row=old instanceof SiteRow?(SiteRow)old:new SiteRow();
  row.bind(s,tab);return row;
 }
 void launch(Site s,boolean fresh){
  if(!fresh&&flag(s,"browser")){external(s,s.url);return;}
  if(!fresh)for(Tab t:recent)if(t.s==s){show(t);return;}
  if(!fresh)for(Tab t:tabs)if(t.s==s){show(t);return;}
  Tab t=new Tab(s);tabs.add(t);show(t);
 }
 boolean https(String u){try{java.net.URI x=new java.net.URI(u);return "https".equalsIgnoreCase(x.getScheme())&&x.getHost()!=null&&x.getUserInfo()==null;}catch(Exception e){return false;}}
 String safe(Tab t){
  if(!https(t.url))return t.s.url;
  Uri a=Uri.parse(t.url);
  if(!a.getHost().equalsIgnoreCase(Uri.parse(t.s.url).getHost())||a.getPath().toLowerCase(Locale.ROOT).matches(".*(auth|login|callback|verify|token|password).*"))return t.s.url;
  return Copilot.restore(t.s.url,a.buildUpon().clearQuery().fragment(null).build().toString());
 }
 final Runnable saveLater=this::save;
 void save(){
  JSONArray a=new JSONArray();for(Tab t:tabs)a.put(new JSONArray().put(t.s.url).put(safe(t)).put(t.job));
  int last=current!=null?tabs.indexOf(current):Launch.last(tabs.size(),prefs.getInt("last",0));
  String value=a.toString();
  if(last!=prefs.getInt("last",-1)||!value.equals(prefs.getString("tabs","[]")))change().putString("tabs",value).putInt("last",last).apply();
 }
 void update(Tab t){
  if(t!=current||t.w==null)return;
  String text=t.s.name+"  ·  "+zoom(t.s)+"%";if(!text.contentEquals(caption.getText()))caption.setText(text);
  String domain=https(t.url)?Uri.parse(t.url).getHost():"Cargando…";if(domain!=null&&!domain.contentEquals(host.getText()))host.setText(domain);
  drawProgress(t.w.getProgress());
 }
 void drawProgress(int value){progress.setScaleX(value>=100?0:value/100f);}
 void show(Tab t){
  boolean create=t.w==null;
  if(create&&!createWeb(t)){blocked(t.s);return;}
  unsplit();
  closeFind();
  dismiss();
  if(current!=null&&current.w!=null&&current!=t)activity.hide(current);
  if(current!=null&&current.w!=null&&current!=t){
   current.w.clearFocus();current.w.setVisibility(View.GONE);
  }
  stage.setBackgroundColor(flag(t.s,"light")?Color.WHITE:Color.BLACK);
  current=t;t.revision++;recent.remove(t);recent.addFirst(t);

  if(t.w.getParent()==null)stage.addView(t.w,-1,-1);
  t.w.setVisibility(View.VISIBLE);t.w.onResume();
  for(int i=2;i<recent.size();i++)if(recent.get(i).downloads==0&&!activity.pinned(recent.get(i)))detach(recent.get(i));
  if(create){
   if(t.state==null||t.w.restoreState(t.state)==null)t.w.loadUrl(t.url);
   t.state=null;
  }
  trim(capacity());update(t);incoming.refresh();save();activity.read(t);activity.schedule();
 }
 void trim(int limit){trimTo(limit,null);}
 int trimTo(int requested,Runnable completed){
  int limit=Math.max(second==null?1:2,resources.limit(requested));
  int count=0;
  for(int i=limit;i<recent.size();i++){
   Tab t=recent.get(i);
   if(t.w!=null&&resources.retire(t,false,requested,completed))count++;
   if(i>=8)t.state=null;
  }
  return count;
 }
 public void onTrimMemory(int level){
  super.onTrimMemory(level);
  if(level==TRIM_MEMORY_UI_HIDDEN){if(lowMemory())trim(1);return;}
  if(level>=TRIM_MEMORY_RUNNING_LOW)trim(1);
 }
 void destroyTab(Tab t){if(t.frameOffers!=null)t.frameOffers.clear();if(t.w!=null){activity.interrupt(t,Alerts.STOP);t.installed=t.probing=false;WebView old=t.w;t.bridge=t.retiring=false;t.revision++;detach(t);t.w=null;old.stopLoading();old.destroy();}}
 void close(Tab t){
  unsplit();
  boolean active=current==t;
  if(current==null&&tabs.indexOf(t)<prefs.getInt("last",0))change().putInt("last",prefs.getInt("last",0)-1).apply();
  if(active){stage.removeAllViews();current=null;drawProgress(0);}
  tabs.remove(t);recent.remove(t);destroyTab(t);
  if(active&&!tabs.isEmpty())show(recent.isEmpty()?tabs.get(0):recent.getFirst());
  incoming.refresh();save();directory(tabs.isEmpty()?1:0,false);
 }
 int zoom(Site s){return prefs.getInt("zoom"+s.url,100);}
 void installPageScripts(Tab t,WebView view){
  if(t.plain)return;
  String helpers=js("retain.js")+"\n;"+js("code.js");
  if(!t.chat()){view.evaluateJavascript(helpers,null);return;}
  if(!DownloadOrigin.same(view.getUrl(),t.s.url))return;
  long document=t.document;
  view.evaluateJavascript("("+js("chat-ready.js")+")(()=>{"+helpers+"})",null);
  checkChat(t,view,document,0);
 }
 void checkChat(Tab t,WebView view,long document,int attempt){
  if(t.w!=view||document!=t.document||t.chatReady||isDestroyed())return;
  view.evaluateJavascript("typeof window.__docaiListFiles==='function'",value->{
   if(t.w!=view||document!=t.document||t.chatReady||isDestroyed())return;
   if("true".equals(value)){
    t.chatReady=true;visuals.apply(t);activity.sample(t);
   }else if(attempt<15)root.postDelayed(()->checkChat(t,view,document,attempt+1),1000);
  });
 }
 void configure(Tab t){
  WebSettings a=t.w.getSettings();boolean desk=!t.plain&&flag(t.s,"desk");
  a.setUseWideViewPort(true);a.setLoadWithOverviewMode(desk);a.setTextZoom(zoom(t.s));
  if(!desk){if(a.getUserAgentString()!=null&&!a.getUserAgentString().equals(WebSettings.getDefaultUserAgent(this)))a.setUserAgentString(null);return;}
  String ua=WebSettings.getDefaultUserAgent(this);
  a.setUserAgentString(ua.replaceFirst("[(]Linux[^)]*[)]","(X11; Linux x86_64)").replace(" Mobile "," "));
 }
 boolean createWeb(Tab t){
  WebView w;
  try{
   w=Profiles.open(this,Copilot.profile(t.s.url),!flag(t.s,"light"));
   Profiles.cookies(w).setAcceptThirdPartyCookies(w,flag(t.s,"cookies"));
   t.w=w;t.watch=activity.enabled&&activity.supported(t.s)&&Alerts.on(this,activity.setting(t.s),true);
  }catch(RuntimeException|LinkageError ex){return false;}
  w.setOnTouchListener((v,e)->{if(e.getActionMasked()==0){t.touched=SystemClock.elapsedRealtime();activate(t);}return false;});WebSettings a=w.getSettings();
  a.setJavaScriptEnabled(true);a.setDomStorageEnabled(true);a.setAllowFileAccess(false);a.setAllowContentAccess(false);a.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
  t.chatReady=false;
  if(!t.plain){binaryPipe.attach(w,origin(t.s.url));FrameFile.install(this,t,w);}
  a.setSupportZoom(true);a.setBuiltInZoomControls(true);a.setDisplayZoomControls(false);a.setSupportMultipleWindows(true);

  configure(t);if(!t.plain)activity.bridge(t,w);
  if(!flag(t.s,"light")){
   // Hide the initial blank surface only, never hide an already visible page.
   w.setAlpha(0f);w.postDelayed(()->{if(t.w==w)w.setAlpha(1f);},2500);
  }
  w.setWebViewClient(new WebViewClient(){
   public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){
    String u=r.getUrl().toString();
    if(!r.isForMainFrame()){
     if(t.w==v&&t==current&&r.hasGesture()&&"GET".equals(r.getMethod())&&DirectDownload.artifact(u)
        &&"github.com".equals(DownloadOrigin.host(v.getUrl()))){githubArtifact(t,u);return true;}
     return false;
    }
    Tab opener=t.popupSource;
    if("about:blank".equals(u)&&opener!=null)return false;
    t.popupSource=null;
    if(t.w==v&&"GET".equals(r.getMethod())&&DirectDownload.artifact(u)){
     Tab source=opener!=null?opener:t;
     if(source.w!=null&&"github.com".equals(DownloadOrigin.host(source.w.getUrl()))&&source.s==t.s
        &&(opener!=null||r.hasGesture()||source.touched>0&&SystemClock.elapsedRealtime()-source.touched<5000)){
      githubArtifact(source,u);
      if(opener!=null)v.post(()->{if(t.w==v&&current==t&&tabs.contains(source)){close(t);show(source);}});
      return true;
     }
    }
    if(current==t&&t.w==v&&(r.hasGesture()||opener!=null)&&"GET".equals(r.getMethod())&&DirectDownload.release(u)){
     // Keep the original public link, before Chromium follows GitHub's short-lived CDN redirect.
     v.post(()->{
      if(current!=t||t.w!=v||isDestroyed())return;
      Tab source=t;
      if(opener!=null&&tabs.contains(opener)&&opener.w!=null){
       close(t);show(opener);source=opener;
      }
      if(source==current&&source.w!=null)githubRelease(source,u);
     });
     return true;
    }
    if(current==t&&t.w==v&&(r.hasGesture()||opener!=null)&&"GET".equals(r.getMethod())&&
       prefs.getBoolean("browserFiles",false)&&DirectDownload.automatic(u)&&downloadBrowser(u)){
     if(opener!=null)v.post(()->{
      if(current==t&&t.w==v&&tabs.contains(opener)){close(t);show(opener);}
     });
     return true;
    }
    if(u.startsWith("blob:")&&current==t&&WebPhoto.allowed(v,u)){
     download(t,u,null,null,null);return true;
    }
    if(!https(u)){if(t==current)toast("Solo se admiten páginas HTTPS");return true;}
    if("accounts.google.com".equals(r.getUrl().getHost())&&current==t&&!"accounts.google.com".equals(Uri.parse(t.url).getHost())){
     new InkDialog.Builder(Main.this).setTitle("Acceso con Google").setMessage("Esta IA tiene un perfil propio. Si Google bloquea el acceso, usa un navegador distinto por cuenta. La sesión externa permanece en ese navegador.").setPositiveButton("Elegir navegador",(d,i)->browsers(t.s)).setNegativeButton("Seguir aquí",(d,i)->{if(t.w==v)v.loadUrl(u);}).show();return true;
    }
    return false;
   }
   public void onPageStarted(WebView v,String u,Bitmap b){if(t.w==v&&u!=null){t.document++;t.chatReady=false;t.requests.clear();t.touched=0;if(t.frameOffers!=null)t.frameOffers.clear();t.revision++;t.installed=false;if(t.phase==1)activity.interrupt(t,Alerts.ERROR);t.url=u;update(t);}}
   public void onPageCommitVisible(WebView v,String u){if(t.w==v){visuals.apply(t);v.setAlpha(1f);}}
   public void doUpdateVisitedHistory(WebView v,String u,boolean reload){if(t.w==v&&u!=null){t.url=u;update(t);visuals.apply(t);}}
   public void onPageFinished(WebView v,String u){if(t.w==v){v.setAlpha(1f);installPageScripts(t,v);update(t);visuals.apply(t);if(t.downloads==0&&t!=current&&t!=second&&!activity.pinned(t))v.onPause();activity.sample(t);root.removeCallbacks(saveLater);root.postDelayed(saveLater,350);}}
   public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError e){if(r.isForMainFrame()&&t.w==v)v.setAlpha(1f);if(r.isForMainFrame()&&t==current)toast("No se pudo cargar. Usa ⋮ para recargar o abrir en el navegador.");}
   public boolean onRenderProcessGone(WebView v,RenderProcessGoneDetail d){
    if(t.w==v){activity.interrupt(t,Alerts.ERROR);t.probing=t.installed=t.retiring=t.bridge=false;if(second!=null&&(t==current||t==second))unsplit();stage.removeView(v);t.w=null;v.destroy();t.url=safe(t);if(current==t){current=null;incoming.refresh();closeFind();directory(0,false);toast("Pestaña suspendida. Tócala para recuperar.");}}return true;
   }
  });
  w.setWebChromeClient(new WebChromeClient(){
   public void onReceivedIcon(WebView v,Bitmap b){
    if(t.w==v&&prefs.getBoolean("favicons",false)&&origin(t.s.url).equals(origin(v.getUrl())))Favicons.store(getApplicationContext(),t.s.url,b);
   }
   public void onProgressChanged(WebView v,int p){if(t.w==v&&t==current)drawProgress(p);}
   public void onReceivedTitle(WebView v,String title){if(t.w==v)t.title=title;}
   public boolean onCreateWindow(WebView v,boolean dialog,boolean gesture,Message m){
    if(!gesture||t!=current)return false;
    Tab child=new Tab(t.s);if(!createWeb(child)){blocked(t.s);return false;}child.popupSource=t;tabs.add(child);show(child);
    ((WebView.WebViewTransport)m.obj).setWebView(child.w);m.sendToTarget();return true;
   }
   public void onCloseWindow(WebView v){if(t.w==v){close(t);if(current!=null)dismiss();}}
   public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams p){
    if(t!=current||chooser!=null)return false;
    chooser=cb;
    if(!incoming.offer(t,v,p))systemFile(cb,p);return true;
   }
  });
  try{
   if(!t.chat()&&!t.plain&&androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.DOCUMENT_START_SCRIPT))
    androidx.webkit.WebViewCompat.addDocumentStartJavaScript(w,js("retain.js")+"\n;"+js("code.js"),Collections.singleton("*"));
  }catch(RuntimeException|LinkageError ignored){}
  w.setOnLongClickListener(v->WebPhoto.press(this,t,w));
  // Some WebViews never signal downloads for short-lived anchors. Accept only
  // a same-origin blob in the current document. Saving still requires confirmation.
  try{
   if(!t.plain&&androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.WEB_MESSAGE_LISTENER))
    androidx.webkit.WebViewCompat.addWebMessageListener(w,"docaiDownloadPulse",
      Collections.singleton(origin(t.s.url)),(view,msg,source,mainFrame,reply)->{
       if(!mainFrame||!t.canDownload()||t.w!=view||isDestroyed()||
          !DownloadOrigin.same(t.s.url,source.toString())||!DownloadOrigin.same(view.getUrl(),source.toString()))return;
       String blob;
       try{blob=msg.getData();}catch(RuntimeException e){return;}
       if(blob==null||blob.length()>256||!blob.startsWith("blob:")||!WebPhoto.allowed(view,blob))return;
       long document=t.document;
       root.postDelayed(()->{
        if(document==t.document&&t.w==view&&!isDestroyed()&&WebPhoto.allowed(view,blob))download(t,blob,null,null,null);
       },450);
      });
  }catch(RuntimeException|LinkageError ignored){}
  w.setDownloadListener((u,ua,cd,mime,len)->{if(t.w==w&&t.canDownload())download(t,u,ua,cd,mime);});return true;
 }
 void cancelFile(ValueCallback<Uri[]> cb){
  if(chooser==cb){chooser=null;cb.onReceiveValue(null);}
 }
 void systemFile(ValueCallback<Uri[]> cb,WebChromeClient.FileChooserParams p){
  try{
   Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE,p.getMode()==WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE);
   startActivityForResult(i,50);
  }catch(Exception e){cancelFile(cb);}
 }
 protected void onActivityResult(int code,int result,Intent data){
  super.onActivityResult(code,result,data);
  if(savePicker.result(code,result,data))return;
  if(code==FinishedDownloads.SETTINGS){finished.returned();return;}
  if((code==81||code==82)&&result==RESULT_OK&&data!=null){configIO(code,data.getData());return;}
  if(code==50&&chooser!=null){
   ArrayList<Uri> uris=new ArrayList<>();
   if(result==RESULT_OK&&data!=null){
    ClipData clip=data.getClipData();if(clip!=null){for(int i=0;i<clip.getItemCount();i++)addUri(uris,clip.getItemAt(i).getUri());}else addUri(uris,data.getData());
   }
   ValueCallback<Uri[]> cb=chooser;chooser=null;cb.onReceiveValue(uris.isEmpty()?null:uris.toArray(new Uri[0]));
  }
 }
 void addUri(ArrayList<Uri> list,Uri u){if(u!=null&&"content".equals(u.getScheme()))list.add(u);}
 void recover(Tab t,WebView w){
  String page=w.getUrl();
  w.evaluateJavascript("window.__docaiOriginals?.() || []",raw->{
   if(t!=current||t.w!=w||!Objects.equals(page,w.getUrl())||isDestroyed())return;
   try{
    JSONArray list=new JSONArray(raw);
    ArrayList<String> labels=new ArrayList<>(),urls=new ArrayList<>(),types=new ArrayList<>(),names=new ArrayList<>();
    for(int i=0;i<Math.min(2,list.length());i++){
     JSONArray row=list.getJSONArray(i);
     String url=row.getString(0),type=row.optString(1);
     if(!url.startsWith("blob:")||!WebPhoto.allowed(w,url)||url.length()>256)continue;
     String name=FileIdentity.typed(DownloadName.choose(row.optString(2),row.optString(3),"archivo.bin"),type);
     urls.add(url);names.add(name);types.add(type);
     labels.add(name+" · "+android.text.format.Formatter.formatShortFileSize(this,row.optLong(4))+" · hace "+row.optInt(5)+" s");
    }
    if(!labels.isEmpty()){
     new InkDialog.Builder(this).setTitle("Archivos recientes de la web").setMessage("Elige el archivo solicitado. Se guardará tal como lo entregó la web.")
      .setItems(labels.toArray(new String[0]),(d,i)->{
       if(t==current&&w==t.w&&Objects.equals(page,w.getUrl()))download(t,urls.get(i),null,"attachment; filename=\""+names.get(i)+"\"",types.get(i));
      }).setNegativeButton("Cancelar",null).show();return;
    }
   }catch(Exception ignored){}
   toast("Sin archivos recuperables. Pulsa Descargar en la web y vuelve antes de un minuto.");
  });
 }
 void download(Tab t,String u,String ua,String cd,String mime){
  files.request(t,u,ua,cd,mime,null);
 }
 void listArtifacts(Tab t,WebView view){
  long document=t.document;
  view.evaluateJavascript(js("github-artifacts.js"),raw->{
   if(t!=current||t.w!=view||document!=t.document||isDestroyed())return;
   ArrayList<String> links=new ArrayList<>(),labels=new ArrayList<>();
   try{
    JSONArray items=new JSONArray(raw);
    for(int i=0;i<Math.min(100,items.length());i++){
     JSONArray row=items.getJSONArray(i);
     String href=row.getString(0);
     if(!DirectDownload.artifact(href)||links.contains(href))continue;
     links.add(href);
     String id=Uri.parse(href).getLastPathSegment();
     labels.add(row.optString(1,"")+" · "+id);
    }
   }catch(JSONException|NullPointerException ignored){}
   if(links.isEmpty()){toast("No hay artefactos enlazados. Abre una ejecución de Actions y comprueba la sesión.");return;}
   new InkDialog.Builder(this).setTitle("Artefactos de GitHub")
    .setItems(labels.toArray(new String[0]),(d,i)->{
     if(t==current&&t.w==view&&document==t.document)githubArtifact(t,links.get(i));
    }).setNegativeButton("Cancelar",null).show();
  });
 }
 void githubArtifact(Tab t,String url){
  files.request(t,url,t.w.getSettings().getUserAgentString(),null,"application/zip","");
 }
 void githubRelease(Tab t,String url){
  String suggestion=DirectDownload.suggestedApk(url);
  if(suggestion!=null){
   WebView view=t.w;
   new InkDialog.Builder(this).setTitle("Posible extensión duplicada")
    .setMessage("El enlace de GitHub acaba en .apkapk. ¿Quieres probar con "+DownloadName.clean(Uri.parse(suggestion).getLastPathSegment())+"?")
    .setNegativeButton("Cancelar",null)
    .setNeutralButton("Abrir enlace original",(d,i)->downloadBrowser(url))
    .setPositiveButton("Probar .apk",(d,i)->{if(current==t&&t.w==view)githubRelease(t,suggestion);}).show();
   return;
  }
  String file=DownloadName.clean(Uri.parse(url).getLastPathSegment());
  String type=DownloadName.type(file,"application/octet-stream");
  files.request(t,url,t.w.getSettings().getUserAgentString(),null,type,file);
 }
 void authenticated(LocalFile target,String u,String ua,CookieManager cookies,String file,String mime)throws IOException{
  String detail="No se pudo conectar. Comprueba la red e inténtalo de nuevo.";
  try{
   String next=u;
   for(int i=0;i<8;i++){
    if(!https(next)){detail="Redirección de descarga no válida.";break;}
    java.net.HttpURLConnection c=(java.net.HttpURLConnection)new java.net.URL(next).openConnection();
    target.job.check();target.job.connection=c;
    c.setInstanceFollowRedirects(false);c.setConnectTimeout(15000);c.setReadTimeout(60000);
    c.setRequestProperty("Accept-Encoding","identity");
    boolean session=DownloadOrigin.session(target.page,next);
    if(session)c.setRequestProperty("Referer",origin(target.page)+"/");
    target.route="HTTPS GET";target.dest=next;target.status=0;
    if(cookies!=null&&session){
     String cookie=cookies.getCookie(next);
     if(cookie!=null&&!cookie.isEmpty())c.setRequestProperty("Cookie",cookie);
    }
    if(ua!=null)c.setRequestProperty("User-Agent",ua);
    try{
     int code=c.getResponseCode();
     target.status=code;target.received=c.getContentType();
     target.record("Respuesta");
     if(code==301||code==302||code==303||code==307||code==308){
      detail="Demasiadas redirecciones o enlace no válido.";
      String location=c.getHeaderField("Location");if(location==null)break;
      next=new java.net.URI(next).resolve(location).toString();continue;
     }
     if(code!=200&&!(code==206&&DownloadOrigin.completeRange(c.getHeaderField("Content-Range"),c.getContentLengthLong()))){
      if(code==206){detail="El servidor solo entregó parte del archivo. Solicita otra descarga.";break;}
      detail=(code==401||code==403)?"Acceso denegado ("+code+"). Revisa la sesión o pide un enlace nuevo.":
       (code==404||code==410)?"El archivo ya no está disponible ("+code+"). Solicita otro enlace.":
       "El servidor no pudo entregar el archivo (HTTP "+code+").";break;
     }
     String type=c.getContentType();
     if(target.artifact&&type!=null&&type.toLowerCase(Locale.ROOT).startsWith("text/html"))
      throw new LocalFile.Problem("GitHub devolvió una página web. Inicia sesión en esta pestaña y comprueba el acceso al artefacto.");
     detail="Descarga incompleta. Revisa la conexión y el espacio disponible.";
     String resolved=FileIdentity.typed(DownloadName.choose(file,c.getHeaderField("Content-Disposition"),FileIdentity.fromUrl(next)),type);
     if(target.artifact){
      String remote=DownloadName.choose("",c.getHeaderField("Content-Disposition"),"");
      resolved=remote.isEmpty()?"Artefacto-"+Uri.parse(u).getLastPathSegment()+".zip":remote;
     }
     try(InputStream in=c.getInputStream()){target.deliver(this,in,target.photo?file:resolved,type==null?mime:type,c.getContentLengthLong(),false);}
     return;
    }finally{target.job.connection=null;c.disconnect();}
   }
  }catch(LocalFile.Problem e){throw e;}
  catch(java.net.SocketTimeoutException e){detail="El servidor tardó demasiado. Vuelve a intentarlo.";}
  catch(Exception ignored){}
  throw new LocalFile.Problem(detail);
 }
 boolean downloadBrowser(String url){
  if(!DirectDownload.completeLink(url))return false;
  try{
   Intent intent=new Intent(Intent.ACTION_VIEW,Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE);
   // Resolve against a generic HTTPS page so an installed GitHub app cannot claim the file.
   android.content.pm.ResolveInfo browser=getPackageManager().resolveActivity(browserIntent(),android.content.pm.PackageManager.MATCH_DEFAULT_ONLY);
   if(browser!=null&&browser.activityInfo!=null&&!"android".equals(browser.activityInfo.packageName)){
    intent.setPackage(browser.activityInfo.packageName);
   }else{
    java.util.List<android.content.pm.ResolveInfo> choices=getPackageManager().queryIntentActivities(browserIntent(),android.content.pm.PackageManager.MATCH_DEFAULT_ONLY);
    if(choices.isEmpty())throw new ActivityNotFoundException();
    Intent[] options=new Intent[choices.size()];
    for(int n=0;n<options.length;n++)options[n]=fileIntent(new Intent(intent).setPackage(choices.get(n).activityInfo.packageName));
    Intent chooser=Intent.createChooser(options[0],"Descargar con");
    if(options.length>1)chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS,Arrays.copyOfRange(options,1,options.length));
    startActivity(chooser);return true;
   }
   startActivity(fileIntent(intent));return true;
  }catch(RuntimeException e){toast("No se pudo abrir un navegador para este archivo.");return false;}
 }
 Intent fileIntent(Intent intent){
  Bundle extras=new Bundle();extras.putBinder("android.support.customtabs.extra.SESSION",null);
  return intent.putExtras(extras).putExtra("android.support.customtabs.extra.TOOLBAR_COLOR",paper);
 }
 void external(Site s,String u){
  if(!https(u))return;
  String pkg=prefs.getString("app:"+s.url,"");
  try{
   Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse(u)).addCategory(Intent.CATEGORY_BROWSABLE);
   Bundle extras=new Bundle();extras.putBinder("android.support.customtabs.extra.SESSION",null);i.putExtras(extras);
   i.putExtra("android.support.customtabs.extra.TOOLBAR_COLOR",paper);
   if(!pkg.isEmpty())i.setPackage(pkg);
   else{
    android.content.pm.ResolveInfo info=getPackageManager().resolveActivity(browserIntent(),android.content.pm.PackageManager.MATCH_DEFAULT_ONLY);
    if(info!=null&&info.activityInfo!=null&&!"android".equals(info.activityInfo.packageName))i.setPackage(info.activityInfo.packageName);
   }
   startActivity(i);
  }catch(Exception e){toast("Selecciona un navegador disponible");browsers(s);}
 }
 Intent browserIntent(){return new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.example.org/")).addCategory(Intent.CATEGORY_BROWSABLE);}
 void browsers(Site s){
  ArrayList<String> names=new ArrayList<>(),pkgs=new ArrayList<>();
  names.add("Predeterminado del teléfono");pkgs.add("");
  for(android.content.pm.ResolveInfo r:getPackageManager().queryIntentActivities(browserIntent(),android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)){
   String pkg=r.activityInfo.packageName;if(pkgs.contains(pkg))continue;
   names.add(r.loadLabel(getPackageManager()).toString()+" · "+pkg);pkgs.add(pkg);
  }
  int index=pkgs.indexOf(prefs.getString("app:"+s.url,""));
  new InkDialog.Builder(this).setTitle("Navegador para "+s.name).setSingleChoiceItems(names.toArray(new String[0]),index,(d,i)->{
   change().putString("app:"+s.url,pkgs.get(i)).apply();d.dismiss();
   new InkDialog.Builder(this).setTitle(names.get(i)).setMessage("La sesión de este navegador es independiente de DOC.AI. Dos IA abiertas con el mismo navegador pueden compartir su cuenta de Google.").setPositiveButton("Usar siempre",(x,j)->{change().putBoolean("browser"+s.url,true).apply();external(s,s.url);}).setNeutralButton("Abrir ahora",(x,j)->external(s,s.url)).setNegativeButton("Cerrar",null).show();
  }).setNegativeButton("Cancelar",null).show();
 }
 void switchTheme(Site s){
  new InkDialog.Builder(this).setTitle("Cambiar tema de "+s.name).setMessage("Las pestañas de este servicio se recargarán. Guarda primero los borradores.").setNegativeButton("Cancelar",null).setPositiveButton("Cambiar",(d,i)->{
   Tab first=current,other=second;dismiss();unsplit();
   toggle(s,"light");
   for(Tab t:tabs)if(t.s==s&&t.w!=null){detach(t);t.state=null;destroyTab(t);}
   if(first!=null&&other!=null)split(first,other);else if(first!=null)show(first);else directory(1,false);
   if(current!=null&&current.w==null){current=null;directory(1,false);}
  }).show();
 }
 void blocked(Site s){
  if(current==null&&overlay==null)directory(1,false);
  new InkDialog.Builder(this).setTitle("Perfil aislado no disponible").setMessage("No se ha abierto "+s.name+" en un perfil compartido. Actualiza Android System WebView o elige un navegador separado para esta IA.").setPositiveButton("Elegir navegador",(d,i)->browsers(s)).setNegativeButton("Cerrar",null).show();
 }
 LinearLayout page(String title){
  LinearLayout p=panel(false);header(p,title);ScrollView sc=new ScrollView(this);fill(p,sc);LinearLayout l=col();pad(l,16,10);sc.addView(l);return l;
 }
 void entry(LinearLayout l,int ic,String text,Runnable run){
  LinearLayout r=row();action(r,run);r.addView(icon(ic,text,run));TextView v=label(text,16,false);pad(v,6,10);fill(r,v);l.addView(r);line(l,false);
 }
 void siteMenu(Site s){
  LinearLayout l=page(s.name);l.addView(label(s.url,14,false));
  if(!flag(s,"browser"))entry(l,0xe88a,"Abrir esta IA al iniciar",()->{change().putInt("startMode",Launch.SITE).putString("startSite",s.url).apply();toast("Inicio · "+s.name);});
  entry(l,0xe145,"Nueva pestaña integrada",()->launch(s,true));
  entry(l,0xe89e,"Abrir en el navegador",()->external(s,s.url));
  preference(l,s);
  if(s.group.equals("Personales"))entry(l,0xe5cd,"Eliminar del catálogo",()->{sites.remove(s);saveSites();directory(2,false);});
 }
 void preference(LinearLayout l,Site s){
  entry(l,0xe89e,"Elegir navegador para "+s.name,()->browsers(s));
  entry(l,0xe89d,flag(s,"browser")?"Preferir vista integrada":"Usar siempre el navegador",()->{toggle(s,"browser");directory(2,false);});
  TextView info=label("El navegador usa su propia sesión y sus controles. Mantén pulsada la IA en el catálogo para cambiar esta elección.",14,false);pad(info,6,12);l.addView(info);
 }
 void conversationFiles(Tab t,WebView w){
  String page=w.getUrl();
  w.evaluateJavascript("window.__docaiListFiles?.()",raw->{
   if(t!=current||t.w!=w||!Objects.equals(page,w.getUrl())||isDestroyed())return;
   try{
    JSONArray items=new JSONArray(raw);
    if(items.length()==0||items.length()>200){toast("No hay bloques de código ni enlaces de descarga visibles.");return;}
    String[] labels=new String[items.length()];
    for(int i=0;i<labels.length;i++)labels[i]=items.optString(i);
    new InkDialog.Builder(this).setTitle("Archivos y código de esta conversación")
     .setNegativeButton("Cerrar",null).setItems(labels,(d,i)->{
      if(t!=current||t.w!=w||!Objects.equals(page,w.getUrl()))return;
      w.evaluateJavascript("window.__docaiSelectFile?.("+i+")",result->{
       if(t!=current||t.w!=w||!Objects.equals(page,w.getUrl())||isDestroyed())return;
       try{
        JSONArray data=new JSONArray(result);
        if(data.length()==0)return;
        String u=data.getString(0);
        if(!u.startsWith("blob:")||!DownloadOrigin.same(page,u.substring(5)))throw new IOException();
        files.request(t,u,null,null,data.getString(2),data.getString(1));
       }catch(Exception e){toast("El bloque ha cambiado. Abre otra vez la lista.");}
      });
     }).show();
   }catch(Exception e){toast("No se pudo leer la conversación.");}
  });
 }
 void options(){
  Tab t=current;if(t==null)return;Site s=t.s;WebView w=t.w;
  LinearLayout l=page(s.name);TextView url=label(t.url,13,false);url.setMaxLines(3);url.setEllipsize(TextUtils.TruncateAt.END);url.setTextIsSelectable(true);l.addView(url);
  if(t.chat()){
   entry(l,0xe5d5,t.plain?"Volver a ChatGPT normal":"Reintentar ChatGPT sin adaptaciones",()->{
    if(t.downloads>0){toast("Espera a que termine la descarga.");return;}
    String address=safe(t);
    unsplit();destroyTab(t);t.state=null;t.plain=!t.plain;t.url=address;show(t);
   });
   if(t.plain)l.addView(label("Modo temporal móvil. Se conservan las cookies. Las mejoras de descarga y los avisos se reactivan al volver al modo normal.",14,false));
  }
  if(!t.plain)visuals.quick(l,s);
  entry(l,0xe8f4,flag(s,"light")?"Usar tema oscuro":"Usar tema claro",()->switchTheme(s));
  entry(l,0xe8b8,"Perfil aislado · "+s.name,()->new InkDialog.Builder(this).setTitle("Sesión integrada").setMessage("Las pestañas de "+s.name+" comparten sus cookies y almacenamiento. Los otros servicios usan perfiles diferentes. El navegador externo conserva su propia sesión.").setPositiveButton("Cerrar",null).show());
  LinearLayout nav=row();pad(nav,0,8);l.addView(nav);
  fill(nav,icon(0xe5c4,"Atrás",()->{dismiss();if(w.canGoBack())w.goBack();}));
  fill(nav,icon(0xe5c8,"Adelante",()->{dismiss();if(w.canGoForward())w.goForward();}));
  fill(nav,icon(0xe88a,"Inicio de la IA",()->{dismiss();w.loadUrl(s.url);}));
  fill(nav,icon(0xe5d5,"Recargar",()->{dismiss();w.reload();}));
  fill(nav,icon(0xe80d,"Compartir enlace",()->startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,t.url),"Compartir enlace"))));
  if("github.com".equals(DownloadOrigin.host(w.getUrl())))
   entry(l,0xe2c4,"Descargar artefactos de GitHub",()->{dismiss();listArtifacts(t,w);});
  entry(l,0xe86f,"Archivos y código de esta conversación",()->{dismiss();conversationFiles(t,w);});
  entry(l,0xe2c4,"Descargas · progreso e historial",transfers::show);
  if(DownloadOrigin.same(w.getUrl(),"https://chatgpt.com"))
   entry(l,0xe2c4,"Biblioteca de archivos de ChatGPT",()->{dismiss();if(t==current&&w==t.w)w.loadUrl("https://chatgpt.com/library");});
  if(WebPhoto.page(w))entry(l,0xe2c4,"Recuperar archivo original",()->{dismiss();recover(t,w);});
  if(WebPhoto.page(w))entry(l,0xe2c4,"Guardar imagen visible",()->{dismiss();WebPhoto.choose(this,t,w,false);});
  line(l,true);heading(l,"Zoom de texto · "+s.name);
  LinearLayout z=row();l.addView(z);
  z.addView(icon(0xe15b,"Reducir",()->scale(s,-10)));fill(z,button(zoom(s)+"%   ·   Restablecer",()->scale(s,0),true));z.addView(icon(0xe145,"Ampliar",()->scale(s,10)));
  LinearLayout magnify=row();pad(magnify,0,9);l.addView(magnify);
  fill(magnify,button("Página −",()->{dismiss();w.zoomBy(0.8f);},false));
  magnify.addView(new View(this),dp(8),1);
  fill(magnify,button("Página +",()->{dismiss();w.zoomBy(1.25f);},false));
  if(!t.plain)entry(l,0xe89f,flag(s,"desk")?"Cambiar a móvil":"Cambiar a escritorio",()->{
   toggle(s,"desk");dismiss();for(Tab a:tabs)if(a.s==s&&a.w!=null){configure(a);a.w.reload();}
  });
  entry(l,0xe8d4,second==null?"Dividir pantalla":"Salir de pantalla dividida",()->{if(second==null)chooseSplit();else show(current);});
  entry(l,0xe80d,"Compartir conversación · MD o HTML",this::shareChat);
  entry(l,0xe89e,"AI Exporter · Abrir en navegador",()->exportBrowser(w));
  entry(l,0xe2c4,"Extraer respuesta a Markdown",this::extract);entry(l,0xe8b8,"Herramientas",this::tools);
  entry(l,0xe838,flag(s,"fav")?"Quitar de favoritas":"Añadir a favoritas",()->{toggle(s,"fav");dismiss();});
  entry(l,0xe145,"Otra pestaña de "+s.name,()->launch(s,true));
  entry(l,0xe8b6,"Buscar en la página",()->find(w));
  entry(l,0xe0b7,"Agentes locales · GGUF",this::local);
  entry(l,0xe3c9,"Bloc de prompts",()->notes(null));
  entry(l,0xe89e,"Abrir página en el navegador",()->external(t.s,t.url));

  entry(l,0xe5cd,"Cerrar pestaña",()->close(t));
  heading(l,"Acceso y sesión");
  entry(l,0xe89d,"Iniciar desde el navegador",()->external(s,s.url));
  preference(l,s);
  entry(l,0xe8b8,flag(s,"cookies")?"Bloquear cookies de terceros":"Permitir cookies de terceros en "+s.name,()->{
   toggle(s,"cookies");for(Tab a:tabs)if(a.s==s&&a.w!=null)Profiles.cookies(a.w).setAcceptThirdPartyCookies(a.w,flag(s,"cookies"));dismiss();toast("Cambio aplicado. Recarga si es necesario.");
  });
 }
 void scale(Site s,int delta){
  int value=delta==0?100:Math.max(50,Math.min(250,zoom(s)+delta));
  change().putInt("zoom"+s.url,value).apply();
  for(Tab t:tabs)if(t.s==s&&t.w!=null)t.w.getSettings().setTextZoom(value);
  update(current);dismiss();
 }
 void closeFind(){
  if(findBar==null)return;
  hide();
  if(current!=null&&current.w!=null)current.w.clearMatches();
  barSlot.removeView(findBar);findBar=null;bar.setVisibility(View.VISIBLE);
 }
 void find(WebView w){
  closeFind();
  dismiss();LinearLayout f=row();EditText e=edit("Buscar en la página");fill(f,e);
  f.addView(icon(0xe5ce,"Anterior",()->w.findNext(false)));f.addView(icon(0xe5cf,"Siguiente",()->w.findNext(true)));
  f.addView(icon(0xe5cd,"Terminar",this::closeFind));
  e.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){}public void afterTextChanged(Editable s){if(s.length()==0)w.clearMatches();else w.findAllAsync(s.toString());}});
  bar.setVisibility(View.GONE);findBar=f;barSlot.addView(f,0);e.requestFocus();e.post(()->getSystemService(InputMethodManager.class).showSoftInput(e,1));
 }
 void notes(String incoming){
  LinearLayout l=page("Bloc de prompts");EditText e=edit("Escribe o pega tu consulta…");e.setSingleLine(false);e.setGravity(48);e.setMinLines(7);e.setMaxLines(14);
  e.setText(incoming==null?prefs.getString("draft",""):incoming);l.addView(e);l.addView(button("Elegir IA y enviar",()->targets(e),true));
  LinearLayout clip=row();fill(clip,button("Copiar",()->copyText(e.getText()),false));fill(clip,button("Pegar",()->pasteText(e),false));l.addView(clip);
  entry(l,0xe161,"Guardar en la biblioteca",()->editPrompt(new Row(),e.getText().toString()));
  entry(l,0xe0e0,"Biblioteca por categorías",()->library(""));
  l.addView(button("Copiar y elegir IA",()->{storeText(e);getSystemService(android.content.ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Prompt",e.getText().toString()));directory(1,false);toast("Pega el texto en la IA que elijas");},true));
  entry(l,0xe161,"Guardar borrador",()->{storeText(e);back();});
  entry(l,0xe5cd,"Vaciar y borrar borrador",()->{e.setText("");storeText(e);});
 }
 void storeText(EditText e){change().putString("draft",e.getText().toString()).apply();}
 void saveSites(){JSONArray arr=new JSONArray();for(Site s:sites)if(s.group.equals("Personales"))arr.put(new JSONArray().put(s.name).put(s.url));change().putString("extra",arr.toString()).apply();}
 void custom(){
  LinearLayout l=page("Añadir web");EditText name=edit("Nombre"),web=edit("https://…");heading(l,"Servicio");l.addView(name);heading(l,"Dirección HTTPS");l.addView(web);heading(l,"Se guardará en Personales");
  l.addView(button("Añadir y abrir",()->{
   String n=name.getText().toString().trim(),u=web.getText().toString().trim();if(!u.contains("://"))u="https://"+u;
   if(n.isEmpty()||!https(u)){toast("Indica nombre y una dirección HTTPS válida");return;}
   Site s=byUrl(u);if(s==null){s=new Site(n,u,"Personales");sites.add(s);saveSites();}launch(s,false);
  },true));
 }
 void back(){
  if(overlay!=null){if(current!=null)dismiss();else if(query==null||section!=(startMode()<=2?startMode():1)||query.length()>0)directory(startMode()<=2?startMode():1,false);else moveTaskToBack(true);return;}
  if(findBar!=null){closeFind();return;}
  if(current!=null&&current.w.canGoBack())current.w.goBack();else moveTaskToBack(true);
 }
 public void onBackPressed(){back();}
 static final java.util.concurrent.ExecutorService cookieWriter=java.util.concurrent.Executors.newSingleThreadExecutor();
 void flushCookies(){
  HashSet<CookieManager> managers=new HashSet<>();
  for(Tab t:tabs)if(t.w!=null)managers.add(Profiles.cookies(t.w));
  if(!managers.isEmpty())cookieWriter.execute(()->{for(CookieManager m:managers)try{m.flush();}catch(RuntimeException ignored){}});
 }
 protected void onPause(){finished.pause();foreground=false;root.removeCallbacks(scan);root.removeCallbacks(prepareLast);root.removeCallbacks(saveLater);super.onPause();save();flushCookies();activity.hide(current);activity.hide(second);activity.schedule();}
 public void onRequestPermissionsResult(int code,String[] permissions,int[] grants){
  super.onRequestPermissionsResult(code,permissions,grants);
  if(code==402&&(grants.length==0||grants[0]!=0))toast("Avisos bloqueados. Puedes consultar Actividad.");
 }
 protected void onResume(){super.onResume();foreground=true;finished.resume();updates.check(false);resources.review();activity.read(current);activity.read(second);activity.schedule();if(query!=null&&scroll!=null)render();if(prefs.getBoolean("capture",false))root.postDelayed(scan,2500);if(current!=null&&current.w!=null)current.w.onResume();if(second!=null&&second.w!=null)second.w.onResume();}
 protected void onDestroy(){for(Transfers.Job j:transfers.active)j.cancel();savePicker.close();transfers.hide();finished.destroy();resources.dispose();root.removeCallbacks(activity);root.removeCallbacks(activity.update);root.removeCallbacks(prepareLast);root.removeCallbacks(saveLater);root.removeCallbacks(filter);unsplit();stage.removeAllViews();for(Tab t:tabs)destroyTab(t);super.onDestroy();}
 Tab second;
 LinearLayout splitBox;
 int capacity(){return prefs.getInt("capacity",3);}
 void detach(Tab t){if(t!=null&&t.w!=null&&t.w.getParent() instanceof ViewGroup)((ViewGroup)t.w.getParent()).removeView(t.w);}
 void unsplit(){
  if(second==null)return;
  detach(current);detach(second);activity.hide(second);
  second=null;splitBox=null;stage.removeAllViews();
  if(current!=null&&current.w!=null){current.w.setVisibility(View.VISIBLE);stage.addView(current.w,-1,-1);}
 }
 void chooseSplit(){
  LinearLayout l=page("Segunda IA");
  for(Tab t:tabs)if(t!=current)entry(l,0xe0b7,t.s.name+" · abierta",()->split(current,t));
  heading(l,"Nueva pestaña");
  for(Site s:sites)entry(l,0xe145,s.name,()->{Tab b=new Tab(s);tabs.add(b);split(current,b);});
 }
 void split(Tab a,Tab b){
  if(a==null||a==b||!tabs.contains(a)||!tabs.contains(b))return;
  unsplit();show(a);if(current!=a||a.w==null)return;
  boolean fresh=b.w==null;if(fresh&&!createWeb(b)){blocked(b.s);return;}
  detach(a);detach(b);stage.removeAllViews();a.w.setVisibility(View.VISIBLE);b.w.setVisibility(View.VISIBLE);second=b;b.revision++;recent.remove(b);recent.add(1,b);
  splitBox=col();splitBox.setOrientation(getResources().getConfiguration().orientation==2?0:1);stage.addView(splitBox,-1,-1);
  for(Tab t:new Tab[]{a,b}){
   LinearLayout box=col(),h=row();TextView name=label(t.s.name,14,true);pad(name,8,4);fill(h,name);action(name,()->{activate(t);options();});
   h.addView(icon(0xe5d0,"Ampliar panel",()->show(t)));h.addView(icon(0xe5cd,"Ocultar panel",()->show(t==a?b:a)));
   box.addView(h,-1,dp(36));line(box,false);fill(box,t.w);splitBox.addView(box,params());
  }
  b.w.onResume();activity.read(b);if(fresh){if(b.state==null||b.w.restoreState(b.state)==null)b.w.loadUrl(b.url);b.state=null;}trim(capacity());
 }
 LinearLayout.LayoutParams params(){return splitBox.getOrientation()==1?new LinearLayout.LayoutParams(-1,0,1):new LinearLayout.LayoutParams(0,-1,1);}
 public void onConfigurationChanged(android.content.res.Configuration c){
  super.onConfigurationChanged(c);if(splitBox!=null){splitBox.setOrientation(c.orientation==2?0:1);for(int i=0;i<2;i++)splitBox.getChildAt(i).setLayoutParams(params());}
 }
 void activate(Tab t){if(t==second){second=current;current=t;recent.remove(t);recent.addFirst(t);update(t);incoming.refresh();save();}}
 void tools(){
  LinearLayout l=page("Herramientas");
  entry(l,0xe2c4,"Descargas · progreso e historial",transfers::show);
  entry(l,0xe8a0,"Rendimiento y RAM",resources::page);
  entry(l,0xe7f4,"Centro de actividad",activity::center);
  entry(l,0xe8b8,"Notificaciones",activity::settings);
  entry(l,0xe0b7,"Agentes locales",this::local);
  entry(l,0xe3c9,"Consulta a varias IA",()->notes(null));
  entry(l,0xe0e0,"Biblioteca de prompts",()->library(""));
  entry(l,0xe8b5,"Historial unificado",()->history("",0));
  if(current!=null){
   entry(l,0xe8d4,second==null?"Dividir pantalla":"Salir de pantalla dividida",()->{if(second==null)chooseSplit();else show(current);});
   entry(l,0xe80d,"Compartir conversación · MD o HTML",this::shareChat);
  entry(l,0xe89e,"AI Exporter · Abrir en navegador",()->exportBrowser(current.w));
  entry(l,0xe2c4,"Extraer respuesta a Markdown",this::extract);
  }
  entry(l,0xe89f,"Adaptaciones visuales",visuals::settings);
  entry(l,0xe8b8,"Pestañas y configuración",this::settings);
 }
 void library(String filter){
  LinearLayout l=page("Biblioteca de prompts");
  l.addView(button("Nuevo prompt",()->editPrompt(new Row(),""),true));
  ArrayList<Row> ps=rows("SELECT * FROM prompts ORDER BY category COLLATE NOCASE,title COLLATE NOCASE");
  ArrayList<String> cats=new ArrayList<>();cats.add("Todas");for(Row p:ps)if(!cats.contains(p.s("category")))cats.add(p.s("category"));
  entry(l,0xe8b6,filter.isEmpty()?"Todas las categorías":filter,()->new InkDialog.Builder(this).setTitle("Categorías").pick(cats.toArray(new String[0]),null,filter.isEmpty()?0:cats.indexOf(filter),(d,i)->library(i==0?"":cats.get(i))).show());
  String last="";for(Row p:ps){
   String cat=p.s("category");if(!filter.isEmpty()&&!filter.equals(cat))continue;
   if(!last.equals(cat)){heading(l,cat);last=cat;}
   LinearLayout r=row();TextView title=label(p.s("title"),16,true);pad(title,6,12);action(title,()->notes(p.s("body")));fill(r,title);r.addView(button("Copiar",()->copyText(p.s("body")),false));r.addView(icon(0xe3c9,"Editar",()->editPrompt(p,p.s("body"))));l.addView(r);line(l,false);
  }
 }
 void editPrompt(Row p,String text){
  LinearLayout l=page("Guardar prompt");EditText cat=edit("Categoría"),name=edit("Título"),body=edit("Consulta");
  cat.setText(p.s("category"));name.setText(p.s("title"));body.setSingleLine(false);body.setMinLines(5);body.setText(text);
  for(EditText t:new EditText[]{cat,name,body}){l.addView(t);l.addView(new View(this),1,dp(10));}
  l.addView(button("Guardar",()->{
   String a=cat.getText().toString().trim(),b=name.getText().toString().trim(),c=body.getText().toString().trim();
   if(a.isEmpty()||b.isEmpty()||c.isEmpty()){toast("Completa los tres campos");return;}
   if(p.id()==0)add("prompts","category",a,"title",b,"body",c);else db.execSQL("UPDATE prompts SET category=?,title=?,body=? WHERE id=?",new Object[]{a,b,c,p.id()});
   library(a);
  },true));
  if(p.id()>0)entry(l,0xe5cd,"Eliminar prompt",()->new InkDialog.Builder(this).setTitle("Eliminar prompt").setMessage("¿Eliminar este prompt?").setPositiveButton("Eliminar",(d,i)->{db.delete("prompts","id=?",new String[]{""+p.id()});library("");}).setNegativeButton("Cancelar",null).show());
 }
 void history(String term,int offset){
  LinearLayout l=page("Historial unificado");LinearLayout search=row();EditText e=edit("Buscar en preguntas y respuestas");e.setText(term);fill(search,e);search.addView(icon(0xe8b6,"Buscar",()->history(e.getText().toString(),0)));l.addView(search);
  String sql="SELECT * FROM (SELECT turns.id AS id,cid,agents.name AS site,q,a,stamp,CASE WHEN engine LIKE 'Ollama · %' THEN 'Ollama' ELSE 'Local' END AS state FROM turns JOIN chats ON chats.id=turns.cid JOIN agents ON agents.id=chats.aid UNION ALL SELECT id,0,site,q,a,stamp,state FROM webhistory) WHERE (q LIKE ? OR a LIKE ? OR site LIKE ?) ORDER BY stamp DESC LIMIT 41 OFFSET "+offset;
  String key="%"+term+"%";int n=0;
  try(android.database.Cursor c=db.rawQuery(sql,new String[]{key,key,key})){
   while(c.moveToNext()&&++n<=40){
    long id=c.getLong(0),cid=c.getLong(1);String site=c.getString(2),q=c.getString(3),ans=c.getString(4),state=c.getString(6);
    TextView title=label(site+" · "+state+"\n"+java.text.DateFormat.getDateTimeInstance(3,3).format(new Date(c.getLong(5))),13,true);pad(title,5,8);l.addView(title);
    TextView text=label(q,16,false);text.setMaxLines(3);text.setEllipsize(TextUtils.TruncateAt.END);pad(text,5,8);action(text,()->{
     LinearLayout v=page(site);TextView full=label(q+"\n\n"+ans,16,false);full.setTextIsSelectable(true);renderMessage(full,q+"\n\n"+ans);v.addView(full);
     if(cid!=0)entry(v,0xe0b7,"Abrir chat",()->startActivity(new Intent(this,Local.class).putExtra("chat",cid)));
     v.addView(button("Copiar consulta",()->copyText(q),false));
     if(!ans.isEmpty())v.addView(button("Copiar respuesta",()->copyText(ans),false));
     entry(v,0xe3c9,"Reutilizar consulta",()->notes(q));
     entry(v,0xe2c4,"Exportar Markdown",()->exportMd("# "+site+"\n\n"+q+"\n\n"+ans));
     if(cid==0)entry(v,0xe5cd,"Eliminar entrada web",()->{db.delete("webhistory","id=?",new String[]{""+id});history(term,0);});
     entry(v,0xe5c4,"Volver al historial",()->history(term,offset));
    });l.addView(text);line(l,false);
   }
  }
  if(n==0)heading(l,"Sin resultados");
  if(n>40)entry(l,0xe5c8,"Siguientes",()->history(term,offset+40));
  if(offset>0)entry(l,0xe5c4,"Anteriores",()->history(term,offset-40));
 }
 String js(String file){
  try(BufferedReader br=new BufferedReader(new InputStreamReader(getAssets().open(file)))){StringBuilder out=new StringBuilder();String x;while((x=br.readLine())!=null)out.append(x).append('\n');return out.toString();}catch(Exception e){return "()=>null";}
 }
 void exportBrowser(WebView view){
  dismiss();
  String url=view==null?null:view.getUrl();
  if(url==null||!url.startsWith("https://")||Uri.parse(url).getHost()==null||Uri.parse(url).getUserInfo()!=null){
   toast("Abre primero la conversación web");return;
  }
  ArrayList<String> names=new ArrayList<>(),packages=new ArrayList<>();
  for(android.content.pm.ResolveInfo r:getPackageManager().queryIntentActivities(browserIntent(),android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)){
   String pkg=r.activityInfo.packageName;
   if(packages.contains(pkg)||getPackageName().equals(pkg))continue;
   int pos=pkg.startsWith("com.vivaldi.")?0:names.size();
   names.add(pos,r.loadLabel(getPackageManager()).toString());packages.add(pos,pkg);
  }
  if(names.isEmpty()){toast("No hay navegadores disponibles");return;}
  int selected=Math.max(0,packages.indexOf(prefs.getString("exportBrowser","")));
  int[] choice={selected};
  new InkDialog.Builder(this).setTitle("AI Exporter · "+Uri.parse(url).getHost())
   .setMessage("Abre el chat en un navegador con la extensión instalada. Accede con la misma cuenta y pulsa AI Exporter allí. Solo se abre la dirección de la página. Se recordará el navegador elegido.")
   .setSingleChoiceItems(names.toArray(new String[0]),selected,(d,i)->choice[0]=i)
   .setPositiveButton("Abrir chat",(d,i)->openExportUrl(packages.get(choice[0]),url))
   .setNeutralButton("Ver extensión",(d,i)->openExportUrl(packages.get(choice[0]),"https://chromewebstore.google.com/detail/ai-exporter-save-chatgpt/kagjkiiecagemklhmhkabbalfpbianbe"))
   .setNegativeButton("Cancelar",null).show();
 }
 void openExportUrl(String pkg,String url){
  try{
   startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE).setPackage(pkg));
   change().putString("exportBrowser",pkg).apply();
  }catch(RuntimeException e){toast("No se pudo abrir la página. Elige otro navegador.");}
 }
 void shareChat(){
  if(current==null||current.w==null){toast("Abre una conversación primero");return;}
  dismiss();new WebMarkdown(this).start();
 }
 void extract(){
  Tab t=current;dismiss();t.w.evaluateJavascript("("+js("extract.js")+")()",x->{
   if(t!=current)return;
   try{
    JSONArray a=new JSONArray(x);String q=a.optString(1),ans=a.optString(0).isEmpty()?a.optString(2):a.optString(0);
    LinearLayout l=page("Extraer a Markdown");
    EditText question=edit("Pregunta opcional"),body=edit("Pega aquí la respuesta si la web no permite leerla");question.setText(q);body.setSingleLine(false);body.setMinLines(6);body.setText(ans);
    l.addView(question);l.addView(body);
    entry(l,0xe2c4,"Guardar archivo .md",()->exportMd(body.getText().toString()));
    entry(l,0xe8b5,"Guardar en el historial",()->{if(body.length()==0)return;record(t.s,question.length()>0?question.getText().toString():"Respuesta guardada",body.getText().toString(),"Extraída");history("",0);});
   }catch(Exception ex){toast("No se pudo leer la página");}
  });
 }
 long record(Site s,String q,String a,String state){return add("webhistory","site",s.name,"q",q,"a",a,"stamp",System.currentTimeMillis(),"state",state);}
 void targets(EditText e){
  String q=e.getText().toString().trim();if(q.isEmpty()||q.length()>50000){toast("Escribe entre 1 y 50 000 caracteres");return;}storeText(e);
  LinearLayout l=page("Elegir destinatarios");
  LinkedHashSet<Long> localIds=new LinkedHashSet<>();LinkedHashSet<Site> web=new LinkedHashSet<>();
  l.addView(label("Los agentes locales responden por turnos. Las dos webs elegidas se abrirán en pestañas nuevas. Comprueba los envíos en pantalla.",14,false));
  l.addView(button("Revisar envío",()->{
   ArrayList<String> names=new ArrayList<>();for(long id:localIds){Row ag=one("agents",id);names.add(ag.s("name")+(one("models",ag.n("mid")).s("source").startsWith("ollama:")?" · Ollama":" · local"));}for(Site s:web)names.add(s.name+" · "+Uri.parse(s.url).getHost());
   if(names.isEmpty()){toast("Elige al menos una IA");return;}
   new InkDialog.Builder(this).setTitle("Enviar a "+names.size()+" IA").setMessage(TextUtils.join("\n",names)+"\n\n"+q+"\n\nLa consulta se guardará en el historial. En las webs compatibles DOC.AI intentará pulsar Enviar.").setNegativeButton("Cancelar",null).setPositiveButton("Enviar",(d,i)->dispatch(q,web,localIds)).show();
  },true));
  heading(l,"Agentes locales");
  for(Row r:rows("SELECT agents.id,agents.name,agents.mid,models.source AS backend FROM agents LEFT JOIN models ON agents.mid=models.id")){
   CheckBox b=check(r.s("name")+(r.n("mid")==0?" · asigna un modelo":r.s("backend").startsWith("ollama:")?" · Ollama":""));b.setEnabled(r.n("mid")>0);b.setOnCheckedChangeListener((v,on)->{if(on)localIds.add(r.id());else localIds.remove(r.id());});l.addView(b);
  }
  heading(l,"Web · hasta dos");
  for(Site s:sites)if(!s.group.equals("Repositorios")&&(s.group.equals("Asistentes")||flag(s,"fav")||s.name.equals("Perplexity"))){
   boolean auto=Arrays.asList("chatgpt.com","claude.ai","gemini.google.com","chat.deepseek.com","chat.mistral.ai","chat.z.ai","www.kimi.com","duck.ai").contains(Uri.parse(s.url).getHost());
   CheckBox b=check(s.name+(auto?"":" · manual"));l.addView(b);
   b.setOnCheckedChangeListener((v,on)->{if(on&&web.size()>=2){v.setChecked(false);toast("Máximo dos webs por envío");}else if(on)web.add(s);else web.remove(s);});
  }
 }
 CheckBox check(String name){CheckBox b=new CheckBox(this);b.setText(name);b.setTypeface(face);b.setTextColor(ink);b.setMinHeight(dp(44));b.setButtonTintList(android.content.res.ColorStateList.valueOf(ink));return b;}
 void dispatch(String q,Set<Site> web,Set<Long> ids){
  ArrayList<Tab> list=new ArrayList<>();for(Site site:web){Tab t=new Tab(site);tabs.add(t);list.add(t);}
  if(list.size()==2)split(list.get(0),list.get(1));else if(list.size()==1)show(list.get(0));
  for(Tab t:list)attempt(t,q,record(t.s,q,"","Pendiente"),0,0);
  if(!ids.isEmpty()){
   long[] agents=new long[ids.size()];int i=0;for(long id:ids)agents[i++]=id;
   startActivity(new Intent(this,Local.class).putExtra("agents",agents).putExtra("question",q));
  }
 }
 void attempt(Tab t,String q,long id,int phase,int tries){
  WebView w=t.w;
  if(w==null||isDestroyed()||!(t==current||t==second)||tries>24){
   db.execSQL("UPDATE webhistory SET state='Pendiente · manual' WHERE id=?",new Object[]{id});if(!isDestroyed())toast(t.s.name+" · usa el borrador para pegar");return;
  }
  String host=Uri.parse(t.s.url).getHost();
  if(!("https://"+host).equals(origin(w.getUrl()))){root.postDelayed(()->attempt(t,q,id,phase,tries+1),500);return;}
  w.evaluateJavascript("("+js("send.js")+")("+JSONObject.quote(host)+","+JSONObject.quote(q)+","+phase+")",result->{
   if("\"clicked\"".equals(result)){db.execSQL("UPDATE webhistory SET state='Envío pulsado' WHERE id=?",new Object[]{id});toast(t.s.name+" · envío pulsado");}
   else if("\"filled\"".equals(result))root.postDelayed(()->attempt(t,q,id,1,0),400);
   else if("\"wait\"".equals(result))root.postDelayed(()->attempt(t,q,id,phase,tries+1),500);
   else attempt(t,q,id,phase,25);
  });
 }
 String origin(String u){if(!https(u))return "";Uri a=Uri.parse(u);return a.getScheme()+"://"+a.getAuthority();}
 void downloadOptions(LinearLayout l){
  String[] modes={"Automático","ArrayBuffer","Base64 · anterior"};
  int selected=Math.max(0,Math.min(2,prefs.getInt("downloadMode",0)));
  entry(l,0xe2c4,"Transferencia web · "+modes[selected],()->new InkDialog.Builder(this).setTitle("Transferencia web")
   .setMessage("Se aplica a archivos temporales y lecturas dentro de la web. Automático permite pasar a Base64 si falla el canal binario.")
   .pick(modes,null,selected,(d,i)->{change().putInt("downloadMode",i).apply();d.dismiss();settings();}).show());
  l.addView(label(BinaryPipe.supported()?"WebView admite transferencia binaria.":"Este WebView necesita Base64. Usa el modo automático.",14,false));
  CheckBox picker=check("Priorizar «Guardar como…»");
  picker.setChecked(prefs.getBoolean("pickFile",false));
  picker.setOnCheckedChangeListener((v,on)->change().putBoolean("pickFile",on).apply());l.addView(picker);
 }
 void settings(){
  LinearLayout l=page("Configuración");entry(l,0xe2c4,"Actualizaciones",updates::page);entry(l,0xe8a0,"Rendimiento y RAM",resources::page);entry(l,0xe7f4,"Notificaciones",activity::settings);launchSettings(l);
  entry(l,0xe8a0,"Pestañas en memoria · "+capacity(),()->new InkDialog.Builder(this).setTitle("Pestañas en memoria").pick(new String[]{"1","2","3","4","5","6","7","8"},null,capacity()-1,(d,i)->{change().putInt("capacity",i+1).apply();trim(capacity());settings();}).show());
  l.addView(label("Las demás se suspenden. La vista dividida mantiene al menos dos. Android puede liberar memoria antes.",14,false));
  heading(l,"Diseño de las webs");
  entry(l,0xe89f,"Adaptaciones visuales · 8 servicios",visuals::settings);
  l.addView(label("Desactivadas inicialmente. Puedes volver al diseño original desde cada web o desactivarlas todas a la vez.",14,false));
  heading(l,"Selector de IA");
  CheckBox iconsOption=check("Favicons en blanco y negro");
  iconsOption.setChecked(prefs.getBoolean("favicons",false));iconsOption.setOnCheckedChangeListener((v,on)->change().putBoolean("favicons",on).apply());l.addView(iconsOption);
  l.addView(label("Se consultan los iconos directamente en las webs del catálogo y se guardan en caché. Los sitios personales usan el icono recibido al visitarlos. Si no está disponible se muestran iniciales.",14,false));
  heading(l,"Descargas");
  downloadOptions(l);
  CheckBox files=check("Abrir APK y descargas de GitHub en el navegador");
  files.setChecked(prefs.getBoolean("browserFiles",false));
  files.setOnCheckedChangeListener((v,on)->change().putBoolean("browserFiles",on).apply());l.addView(files);
  l.addView(label("Para enlaces directos. El navegador usa su propia sesión. Los archivos temporales se guardan desde DOC.AI.",14,false));
  entry(l,0xe2c4,"Diagnóstico de descargas",()->trace.show(this));
  heading(l,"Privacidad de las webs");
  l.addView(label("Cada IA integrada usa un perfil independiente. Las cuentas externas dependen del navegador elegido. Mantén pulsada una IA para elegir el suyo.",14,false));
  entry(l,0xe8b8,"Comprobar aislamiento de perfiles",()->{toast("Probando con dos perfiles locales…");new ProfileCheck(this).run();});
  heading(l,"Historial de las webs");
  CheckBox save=check("Guardar consultas visibles");save.setChecked(prefs.getBoolean("capture",false));save.setOnCheckedChangeListener((v,on)->{change().putBoolean("capture",on).apply();root.removeCallbacks(scan);if(on&&foreground)root.postDelayed(scan,2500);});l.addView(save);
  l.addView(label("Opcional. En ChatGPT, Claude y Gemini intenta guardar la última pregunta y respuesta visibles, incluso al abrir un chat anterior. Las consultas lanzadas desde DOC.AI siempre figuran en el historial.",14,false));
  entry(l,0xe5cd,"Borrar historial web",()->new InkDialog.Builder(this).setTitle("Borrar historial web").setMessage("Se borrará el historial web de DOC.AI y se desactivará la captura. Los chats locales se conservan.").setPositiveButton("Borrar",(d,i)->{db.delete("webhistory",null,null);change().putBoolean("capture",false).apply();for(Tab t:tabs)t.lastQuery="";settings();}).setNegativeButton("Cancelar",null).show());
  heading(l,"Configuración portátil");
  l.addView(label("El JSON contiene preferencias web, sitios añadidos, prompts, perfiles, fotos, memoria e instrucciones de agentes. Guárdalo en privado. Se excluyen sesiones, modelos, borradores e historiales.",14,false));
  entry(l,0xe2c4,"Exportar configuración",()->startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").putExtra(Intent.EXTRA_TITLE,"DOC.AI-ajustes.json"),81));
  entry(l,0xe89d,"Importar configuración",()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),82));
 }
 boolean validKey(String k){return Arrays.asList("drawerMode","startMode","startSite","warmEngine","bottomBar").contains(k)||k.equals("capacity")||k.equals("extra")||k.equals("favicons")||k.matches("(zoom|fav|desk|browser|cookies|light)https://.+");}
 JSONObject config()throws Exception{
  JSONObject o=new JSONObject(),p=new JSONObject();o.put("format","DOCIA-3");
  for(Map.Entry<String,?> entry:prefs.getAll().entrySet())if(validKey(entry.getKey()))p.put(entry.getKey(),entry.getValue());
  o.put("web",p);
  for(String table:new String[]{"agents","prompts","options"}){
   JSONArray a=new JSONArray();for(Row r:rows(table.equals("agents")?"SELECT agents.*,models.name AS model FROM agents LEFT JOIN models ON agents.mid=models.id":"SELECT * FROM "+table)){
    if(table.equals("options")&&r.s("k").startsWith("cpu.local."))continue;
    r.remove("id");r.remove("mid");r.remove("embed");a.put(new JSONObject(r));
   }o.put(table,a);
  }return o;
 }
 int number(JSONObject o,String k,int... allowed)throws Exception{int n=o.getInt(k);for(int x:allowed)if(x==n)return n;throw new IOException();}
 void validatePhoto(String v)throws Exception{
  if(v.isEmpty())return;
  if(v.length()>260000)throw new IOException();
  byte[] bytes=android.util.Base64.decode(v,2);
  BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;
  BitmapFactory.decodeByteArray(bytes,0,bytes.length,bounds);
  if(bounds.outWidth!=256||bounds.outHeight!=256)throw new IOException();
 }
 void applyConfig(JSONObject o)throws Exception{
  JSONObject p=o.getJSONObject("web");SharedPreferences.Editor ed=change();
  for(String k:prefs.getAll().keySet())if(validKey(k))ed.remove(k);
  Iterator<String> keys=p.keys();
  while(keys.hasNext()){
   String k=keys.next();if(!validKey(k))continue;
   if(k.equals("startMode"))ed.putInt(k,number(p,k,0,1,2,3,4,5,6,7));
   else if(k.equals("drawerMode"))ed.putInt(k,number(p,k,0,1,2));
   else if(k.equals("startSite")){String u=p.getString(k);if(!https(u))throw new IOException();ed.putString(k,u);}
   else if(k.equals("capacity"))ed.putInt(k,number(p,k,1,2,3,4,5,6,7,8));
   else if(k.equals("extra")){
    JSONArray a=new JSONArray(p.getString(k));for(int j=0;j<a.length();j++){JSONArray pair=a.getJSONArray(j);if(pair.getString(0).isEmpty()||!https(pair.getString(1)))throw new IOException();}ed.putString(k,a.toString());
   }else if(k.startsWith("zoom"))ed.putInt(k,Math.max(50,Math.min(250,p.getInt(k))));
   else ed.putBoolean(k,p.getBoolean(k));
  }
  db.beginTransaction();try{
   for(String table:new String[]{"agents","prompts","options"}){
    JSONArray a=o.getJSONArray(table);for(int i=0;i<a.length();i++){
     JSONObject x=a.getJSONObject(i);
     if(table.equals("options")){
      String key=x.getString("k");if(key.equals("photo"))validatePhoto(x.getString("v"));if(Arrays.asList("jinja","mtp","limits","warmLocal","primeLocal","gemmaSafe","memo","repack","dot","timing","primeHistory","noFlash","blockShift").contains(key))putOpt(key,""+number(x,"v",0,1));
      if(key.equals("inputThreads"))putOpt(key,""+number(x,"v",0,2,3,4,5,6,8));
      if(key.equals("micro"))putOpt(key,""+number(x,"v",0,32,64,128,256));
      if(key.equals("primeCap"))putOpt(key,""+number(x,"v",256,512,768,1024,1536,2048,4096));
      if(key.equals("samplerProfile"))putOpt(key,""+number(x,"v",0,1,2));
      if(Arrays.asList("ram.dynamic","ram.events","ram.priority","ram.sleep","ram.preload").contains(key))putOpt(key,""+number(x,"v",0,1));
      if(key.equals("ram.reserve"))putOpt(key,""+number(x,"v",512,768,1024,1536,2048));
      if(key.equals("idleModel"))putOpt(key,""+number(x,"v",1,3,5,10,15,30));
      if(Arrays.asList("personaCap","memoryCap","docCap","historyCap").contains(key))putOpt(key,""+number(x,"v",128,256,512,768,1024,1536,2048,3072,4096,8192,16384));
      if(Arrays.asList("photo","username","style").contains(key))putOpt(key,x.getString("v"));continue;
     }
     ContentValues cv=new ContentValues();boolean agent=table.equals("agents");
     for(String k:(agent?"name persona rules greeting photo":"category title body").split(" "))cv.put(k,x.getString(k));
     if(agent){
      validatePhoto(x.getString("photo"));
      for(String k:new String[]{"description","scenario","examples"})if(x.has(k))cv.put(k,x.getString(k));
      if(x.has("gpu"))cv.put("gpu",number(x,"gpu",0,1,2,3));
      for(String k:new String[]{"autonote","persist","fast","favorite"})if(x.has(k))cv.put(k,number(x,k,0,1));
      if(x.has("memory"))cv.put("memory",x.getString("memory"));
      for(String k:new String[]{"reason","showthought"})if(x.has(k))cv.put(k,number(x,k,0,1,2));
      for(String k:new String[]{"compact","keepthought"})if(x.has(k))cv.put(k,number(x,k,0,1));
      cv.put("ctx",number(x,"ctx",1024,2048,4096,8192,16384,32768));cv.put("lim",number(x,"lim",128,256,512,1024,2048,3072,4096,6144,8192,12288,16384));if(x.getInt("lim")>=x.getInt("ctx"))throw new IOException();
      cv.put("threads",number(x,"threads",1,2,3,4,5,6,7,8));cv.put("temp",number(x,"temp",0,20,40,60,80,100,120));cv.put("batch",number(x,"batch",32,64,128,256,512));cv.put("shift",number(x,"shift",0,1));
      for(Row m:rows("SELECT id,name FROM models"))if(m.s("name").equals(x.optString("model")))cv.put("mid",m.id());
     }
     String where=agent?"name=?":"category=? AND title=?";
     String[] args=agent?new String[]{x.getString("name")}:new String[]{x.getString("category"),x.getString("title")};
     if(db.update(table,cv,where,args)==0)db.insertOrThrow(table,null,cv);
    }
   }
   db.setTransactionSuccessful();
  }finally{db.endTransaction();}
  ed.putBoolean("prepareLast",false).apply();recreate();
 }
 void configIO(int code,Uri u){
  try{
   if(code==81){byte[] bytes=config().toString(2).getBytes("UTF-8");if(bytes.length>16777216)throw new IOException();try(OutputStream out=getContentResolver().openOutputStream(u,"wt")){out.write(bytes);}toast("Configuración exportada");return;}
   ByteArrayOutputStream data=new ByteArrayOutputStream();try(InputStream in=getContentResolver().openInputStream(u)){byte[] b=new byte[16384];for(int n;(n=in.read(b))!=-1;){if(data.size()+n>16777216)throw new IOException();data.write(b,0,n);}}
   JSONObject o=new JSONObject(data.toString("UTF-8"));if(!"DOCIA-3".equals(o.getString("format")))throw new IOException();
   new InkDialog.Builder(this).setTitle("Importar ajustes").setMessage("Se sustituirán las preferencias web y el perfil. Se combinarán los agentes por nombre y los prompts por categoría y título. Las pestañas se recargarán. Usa solo archivos de confianza.").setNegativeButton("Cancelar",null).setPositiveButton("Importar",(d,i)->{try{applyConfig(o);}catch(Exception e){toast("Configuración no válida");}}).show();
  }catch(Exception e){toast("Comprueba el archivo JSON y su tamaño (máximo 16 MiB)");}
 }
 boolean foreground;
 final Runnable scan=new Runnable(){public void run(){
  if(!foreground)return;
  if(overlay==null&&prefs.getBoolean("capture",false)){capture(current);capture(second);}
  if(prefs.getBoolean("capture",false))root.postDelayed(this,3500);
 }};
 void capture(Tab t){
  if(t==null||t.w==null||!origin(t.s.url).equals(origin(t.w.getUrl())))return;
  String h=Uri.parse(t.s.url).getHost();
  if(!Arrays.asList("chatgpt.com","gemini.google.com","claude.ai").contains(h))return;
  WebView w=t.w;
  String code="(()=>{if(location.origin!=="+JSONObject.quote(origin(t.s.url))+"||document.querySelector('input[type=password]'))return null;const q=Array.from(document.querySelectorAll('[data-message-author-role=user],user-query .query-text,[data-testid=user-message]')).pop();const a=Array.from(document.querySelectorAll('[data-message-author-role=assistant] .markdown,model-response .markdown,.font-claude-response,[data-message-author-role=assistant]')).pop();if(!q)return null;return [q.innerText.slice(0,50000),a&&(q.compareDocumentPosition(a)&4)?a.innerText.slice(0,100000):''];})()";
  w.evaluateJavascript(code,res->{
   if(!foreground||!prefs.getBoolean("capture",false)||w!=t.w)return;
   try{
    JSONArray pair=new JSONArray(res);String q=pair.getString(0).trim(),a=pair.getString(1).trim();
    if(q.isEmpty())return;
    if(!q.equals(t.lastQuery)){
     t.lastQuery=q;t.tracked=0;
     try(android.database.Cursor c=db.rawQuery("SELECT id FROM webhistory WHERE site=? AND q=? ORDER BY stamp DESC LIMIT 1",new String[]{t.s.name,q})){
      if(c.moveToFirst())t.tracked=c.getLong(0);
     }
     if(t.tracked==0)t.tracked=record(t.s,q,a,"Web");
     t.lastAnswer="";
    }
    if(!a.isEmpty()&&!a.equals(t.lastAnswer)){db.execSQL("UPDATE webhistory SET a=?,state='Web' WHERE id=?",new Object[]{a,t.tracked});t.lastAnswer=a;}
   }catch(Exception ignored){}
  });
 }
}
