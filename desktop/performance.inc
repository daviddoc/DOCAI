using State=QWebEnginePage::LifecycleState;
QMap<Str,qint64> inactive;
QSet<Str> eligible, probing;
bool summarizing=false;
int summaryUntil=0, pageTurns=20;
QPointer<QPushButton> previous;
bool lowMemory(qint64 extra=0) {
    auto reserve=pref("reserve","1024").toLongLong();
    if(reserve<=0)return false;
    auto match=QRegularExpression("MemAvailable:\\s*(\\d+)").match(QString::fromLatin1(read("/proc/meminfo")));
    return match.hasMatch() && match.captured(1).toLongLong()*1024 < extra+reserve*1048576;
}
void storeTabs(){
    QSettings session(dir+"/session.ini",QSettings::IniFormat);
    if(pref("restore","1")=="1")session.setValue("tabs",order);
    else session.remove("tabs");
}
void restoreTabs(){
    if(pref("restore","1")!="1")return;
    QSettings session(dir+"/session.ini",QSettings::IniFormat);
    for(const Str &id:session.value("tabs").toStringList())
        if(!url(id).isEmpty()&&!order.contains(id)&&order.size()<pref("max","8").toInt())order.append(id);
}
void wake(Str id){
    inactive.remove(id);eligible.remove(id);
    if(auto v=tabs.value(id))v->page()->setLifecycleState(State::Active);
}
void freezeTabs() {
    int minutes=pref("freeze","5").toInt(), sleep=pref("hibernate","0").toInt();
    bool pressure=lowMemory();
    if(pressure && !busy&&!loading&&!loaded.isEmpty())releaseEngine();
    const auto now=QDateTime::currentMSecsSinceEpoch();
    const auto check=txt("tab-safe.js");
    for(auto id:tabs.keys()){
        auto p=tabs[id]->page();
        if(p->lifecycleState()==State::Discarded)continue;
        if(visible.contains(id)||pref("pin:"+id)=="1"||pref("compatible:"+id)=="1"||p->isVisible()||p->recentlyAudible()||p->isLoading()||(!minutes&&!sleep)){
            wake(id);continue;
        }
        if(!inactive.contains(id))inactive[id]=now;
        auto age=now-inactive[id];
        bool discard=sleep>0 && age>=(pressure?60000LL:sleep*60000LL);
        bool freeze=minutes>0 && age>=(pressure?30000LL:minutes*60000LL);
        if(!discard&&!freeze)continue;
        if(p->lifecycleState()==State::Frozen){
            if(discard&&eligible.contains(id)&&p->recommendedState()==State::Discarded){
                p->setLifecycleState(State::Discarded);nav();
            }
            continue;
        }
        if(probing.contains(id))continue;
        probing.insert(id);
        QPointer<QWebEnginePage> safe=p;
        auto stamp=inactive[id];auto address=p->url();
        QPointer<App> self=this;
        p->runJavaScript(check,1,[self,id,stamp,safe,address,discard,freeze](QVariant result){
            if(!self||!safe)return;
            self->probing.remove(id);
            if(!result.toBool()||self->inactive.value(id)!=stamp||self->visible.contains(id)||
               !self->tabs.contains(id)||self->tabs[id]->page()!=safe||safe->url()!=address||
               safe->isVisible()||safe->isLoading()||safe->recentlyAudible()||pref("pin:"+id)=="1"||pref("compatible:"+id)=="1")return;
            self->eligible.insert(id);
            if(discard&&safe->recommendedState()==State::Discarded)safe->setLifecycleState(State::Discarded);
            else if(freeze)safe->setLifecycleState(State::Frozen);
            self->nav();
        });
    }
}
Str kvPath(const Str &id,const Str &model,int ctx){
    QFileInfo f(model);
    Str identity=json({{"id",id},{"path",f.absoluteFilePath()},{"size",f.size()},{"mtime",f.lastModified().toMSecsSinceEpoch()},{"ctx",ctx}});
    return dir+"/kv04/"+Str::fromLatin1(QCryptographicHash::hash(identity.toUtf8(),QCryptographicHash::Sha256).toHex())+".kv";
}
void trimKV(Str keep=""){
    QDir folder(dir+"/kv04");
    if(!folder.exists())return;
    for(auto file:folder.entryInfoList({"*.kv","*.kv.tmp"},QDir::Files))
        if(file.absoluteFilePath()!=keep)QFile::remove(file.absoluteFilePath());
}
