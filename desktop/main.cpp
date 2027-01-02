#include <minizip/unzip.h>
#include <signal.h>
#include <cerrno>
#include <QDesktopServices>
#include <QWebEngineContextMenuRequest>
#include <QWebEngineDownloadRequest>
#include <QWebEngineFullScreenRequest>
#include <QWebEngineNewWindowRequest>
#include <QWebEnginePage>
#include <QWebEngineProfile>
#include <QWebEngineSettings>
#include <QWebEngineView>
#include <QtSql>
#include <QtNetwork>
#include <QtWidgets>
#include <QJSEngine>
#include <functional>
using Fn = std::function<void()>;
using Obj = QJsonObject;
using Arr = QJsonArray;
using Str = QString;
Str dir, bin, assets, icons, face;
QByteArray read(Str path) {
    QFile f(path);
    return f.open(QFile::ReadOnly) ? f.readAll() : QByteArray();
}
Str txt(Str name) { return QString::fromUtf8(read(assets + name)); }
bool save(Str path, QByteArray bytes) {
    QSaveFile f(path);
    return f.open(QFile::WriteOnly) && f.write(bytes) == bytes.size() && f.commit();
}
Str js(Str v) {
    auto a = QJsonDocument(Arr{v}).toJson(QJsonDocument::Compact);
    return QString::fromUtf8(a.mid(1, a.size() - 2));
}
void wipe(QLayout *l) {
    while (auto i = l->takeAt(0)) {
        if (auto w = i->widget()) {
            w->hide();
            w->deleteLater();
        } else if (i->layout())
            wipe(i->layout());
        delete i;
    }
}
QLabel *label(Str s, Str style = "") {
    auto l = new QLabel(s);
    l->setTextFormat(Qt::PlainText);
    if(style.contains("color:#")){
        style.remove(QRegularExpression("color:#[0-9a-fA-F]{6};?"));l->setProperty("muted",true);
    }
    l->setStyleSheet(style);
    return l;
}
QPushButton *btn(Str s, Fn f, Str id = "") {
    auto b = new QPushButton(s);
    b->setObjectName(id);
    b->setCursor(Qt::PointingHandCursor);
    b->setAutoDefault(false);
    QObject::connect(b, &QPushButton::clicked, b, [f] { f(); });
    return b;
}
QPushButton *breeze(QPushButton *b,Str name){
    b->setProperty("breeze",name);
    QImageReader reader(assets+"breeze-"+name+".svg");
    reader.setScaledSize(QSize(44,44));
    auto pix=QPixmap::fromImage(reader.read());
    if(pix.isNull())return b;
    pix.setDevicePixelRatio(2);
    auto role=b->objectName()=="primary"?QPalette::HighlightedText:
        b->objectName()=="splitAction"||b->property("favorite").toBool()?QPalette::Link:QPalette::WindowText;
    QPainter painter(&pix);painter.setCompositionMode(QPainter::CompositionMode_SourceIn);
    painter.fillRect(pix.rect(),qApp->palette().color(role));painter.end();
    b->setIcon(QIcon(pix));b->setIconSize(QSize(20,20));return b;
}
QPushButton *icon(int i, Str hint, Fn f) {
    static const QMap<int,Str> names={{0xe2c4,"download"},{0xe3c9,"document-edit"},{0xe5c4,"go-previous"},
      {0xe5cd,"window-close"},{0xe5d0,"view-fullscreen"},{0xe5d4,"overflow-menu"},
      {0xe838,"favorite"},{0xe8b8,"configure"},{0xe8d4,"swap-panels"}};
    auto b=breeze(btn("",f,"icon"),names.value(i,"overflow-menu"));
    b->setToolTip(hint);b->setAccessibleName(hint);b->setFixedSize(34,34);
    return b;
}
QHBoxLayout *row(int spacing = 8) {
    auto r = new QHBoxLayout;
    r->setContentsMargins(0, 0, 0, 0);
    r->setSpacing(spacing);
    return r;
}
QVBoxLayout *col(QWidget *w, int m = 0, int sp = 8) {
    auto l = new QVBoxLayout(w);
    l->setSpacing(sp);
    l->setContentsMargins(m, m, m, m);
    return l;
}
QScrollArea *scroller(QVBoxLayout *&body, int gap = 6) {
    auto area = new QScrollArea;
    area->setWidgetResizable(true);
    area->setFrameShape(QFrame::NoFrame);
    auto w = new QWidget;
    body = col(w, 0, gap);
    body->setAlignment(Qt::AlignTop);
    area->setWidget(w);
    return area;
}
QLineEdit *field(Str text, Str hint = "") {
    auto e = new QLineEdit(text);
    e->setPlaceholderText(hint);
    e->setClearButtonEnabled(true);
    return e;
}
QSqlQuery sql(Str cmd, QVariantList args = {}) {
    QSqlQuery q;
    q.prepare(cmd);
    for (auto a : args)
        q.addBindValue(a);
    if (!q.exec())
        qFatal("SQLite: %s", qPrintable(q.lastError().text()));
    return q;
}
QVariant val(Str cmd, QVariantList args = {}) {
    auto q = sql(cmd, args);
    return q.next() ? q.value(0) : QVariant();
}
Obj parse(Str v) { return QJsonDocument::fromJson(v.toUtf8()).object(); }
Str json(Obj v) { return QString::fromUtf8(QJsonDocument(v).toJson(QJsonDocument::Compact)); }
Str resolvePath(Str);
Str storePath(Str,bool);
Str pref(Str k, Str fallback = "") {
    auto v = val("select value from prefs where name=?", {k});
    return v.isNull() ? fallback : k=="photo" ? resolvePath(v.toString()) : v.toString();
}
void put(Str k, Str v) { sql("insert or replace into prefs values(?,?)", {k, k=="photo"?storePath(v,true):v}); }
#include "portable.inc"
Str uid() { return QUuid::createUuid().toString(QUuid::Id128); }
QString rich(Str text) { return text.toHtmlEscaped().replace("\n", "<br>"); }
struct Site {
    Str name, url, group;
};
struct Popup : QDialog {
    QVBoxLayout *l;
    QFormLayout *form;
    Popup(QWidget *owner, Str title, int width = 490) : QDialog(owner) {
        setWindowTitle("DOC.AI");
        resize(width, 100);
        l = col(this, 22, 14);
        l->addWidget(label(title, "font-size:20px;font-weight:700"));
        form = new QFormLayout;
        form->setSpacing(10);
        form->setFieldGrowthPolicy(QFormLayout::AllNonFixedFieldsGrow);
        l->addLayout(form);
    }
    bool go(Str ok = "Guardar") {
        auto bar = row();
        bar->addStretch();
        bar->addWidget(btn("Cancelar", [this] { reject(); }));
        bar->addWidget(btn(ok, [this] { accept(); }, "primary"));
        l->addLayout(bar);
        return exec() == Accepted;
    }
};
class Transcript : public QTextBrowser {
    QVariant loadResource(int t, const QUrl &u) override {
        if (t == QTextDocument::ImageResource && u.scheme() == "docai")
            return QTextBrowser::loadResource(t, u);
        return {};
    }
};
struct Page : QWidget {
    QVBoxLayout *body;
    QHBoxLayout *bar;
    Page(Str heading, Str caption = "") {
        auto l = col(this, 30, 18);
        bar = row();
        auto names = new QWidget;
        auto c = col(names, 0, 4);
        c->addWidget(label(heading, "font-size:26px;font-weight:700"));
        if (!caption.isEmpty()){
            auto description=label(caption, "color:#acacac");
            description->setWordWrap(true);
            description->setSizePolicy(QSizePolicy::Ignored,QSizePolicy::Preferred);
            c->addWidget(description);
        }
        bar->addWidget(names, 1);
        l->addLayout(bar);
        l->addWidget(scroller(body, 10), 1);
    }
};
struct App : QMainWindow {
    QWidget *side, *canvas;
    QPointer<QPushButton> sideButton,localSplit;
    bool collapsed=false;
    void syncSidebar(){
        if(!sideButton)return;
        bool hidden=side->isHidden();
        Str title=hidden?"Mostrar panel lateral":"Ocultar panel lateral";
        sideButton->setAccessibleName(title);
        sideButton->setToolTip(title+"  ·  Ctrl+B");
        breeze(sideButton,hidden?"sidebar-expand-left":"sidebar-collapse-left");
    }
    void toggleSidebar(){
        side->setVisible(side->isHidden());
        if(!quick){
            collapsed=side->isHidden();
            QSettings session(dir+"/session.ini",QSettings::IniFormat);
            session.setValue("sidebarCollapsed",collapsed);put("sidebarCollapsed",collapsed?"1":"0");
        }
        syncSidebar();
    }
    void sidebarControl(QHBoxLayout *layout){
        sideButton=btn("",[this]{toggleSidebar();},"icon");
        sideButton->setFixedSize(34,34);
        sideButton->setIconSize(QSize(20,20));
        layout->insertWidget(0,sideButton);
        syncSidebar();
    }
    QVBoxLayout *menu, *area;
    QLineEdit *sideSearch;
    QScrollArea *sideScroll;
    QSet<int> folded{2,3};
    QStringList groupLabels{"Pestañas abiertas","Favoritas","Agentes","Otras IA","Repositorios"};
    QList<Site> sites;
    Str section = "Favoritas", active, chat, aid, draft, queued;
    QMap<Str, QWebEngineProfile *> profiles;
    QMap<Str, QWebEngineView *> tabs;
    QStringList order, visible;
    QProcess engine;
    Fn updateRam;
    QTimer idle;
    QElapsedTimer clock;
    qint64 firstMs = -1;
    int liveStart = -1, older = 0;
    bool lastHot = false, released = false;
    Str liveText;
    QJSEngine mdEngine;
    QJSValue md;
    QStringList sources,codeBlocks;
    int liveCodeOffset=0;
    QElapsedTimer streamClock;
    Str formatMessage(const Str &raw) {
        const auto result=md.call({QJSValue(raw),QJSValue(int(codeBlocks.size()))});
        if(result.isString()){
            auto codes=md.property("codes");
            for(int i=0;i<codes.property("length").toInt();i++)codeBlocks.append(codes.property(i).toString());
        }
        return result.isString()?result.toString():rich(raw);
    }
    void chatAction(QUrl u) {
        if(u.scheme()=="doccode"){
            bool valid=false;
            int index=u.path().toInt(&valid);
            if(valid && index>=0 && index<codeBlocks.size()){
                QApplication::clipboard()->setText(codeBlocks[index]);
                note("Código copiado");
            }
        } else if(u.scheme()=="doccopy"){
            bool valid=false;
            int index=u.path().toInt(&valid);
            if(valid && index>=0 && index<sources.size()){
                QApplication::clipboard()->setText(sources[index]);
                note("Markdown copiado");
            }
        } else if(u.scheme()=="https" && !u.host().isEmpty() && confirm("¿Abrir en el navegador?\n"+u.toDisplayString()))
            QDesktopServices::openUrl(u);
    }
    QByteArray output;
    bool timingLoad=false;
    qint64 loadMs=0,lastTokenMs=0;
    QElapsedTimer waitBeforeSend;
    qint64 waitMs=0;
    bool busy = false, loading = false, quick = false;
    Str jobChat, question, jobPath, loaded, photo;
    QPointer<QPlainTextEdit> editor;
    QPointer<Transcript> log;
    QPointer<QLabel> meter;
    QPointer<QPushButton> submit;
    QList<Str> panels;
#include "desktop.inc"
#include "cards.inc"
#include "tune.inc"
    static int defaultThreads(){return qBound(1,(QThread::idealThreadCount()+1)/2,8);}
    Str basePrompt(Obj a){
        auto name=a["name"].toString(),user=pref("user","Maestro");
        return "Te llamas "+name+". El usuario se llama "+user+".\n"+personality(a).replace("{{char}}",name).replace("{{user}}",user);
    }
    void finishedFile(Str path){
        auto m=new QMessageBox(QMessageBox::Information,"Descarga completada",QFileInfo(path).fileName(),QMessageBox::NoButton,this);
        m->setTextFormat(Qt::PlainText);m->setAttribute(Qt::WA_DeleteOnClose);
        auto open=m->addButton("Abrir",QMessageBox::ActionRole);
        auto folder=m->addButton("Mostrar en carpeta",QMessageBox::ActionRole);
        auto close=m->addButton("Cerrar",QMessageBox::RejectRole);m->setDefaultButton(close);
        connect(m,&QMessageBox::buttonClicked,m,[=](QAbstractButton *b){
            if(b==folder){
                if(!QProcess::startDetached("dolphin",{"--select",path}))QDesktopServices::openUrl(QUrl::fromLocalFile(QFileInfo(path).absolutePath()));
            }else if(b==open){
                QFileInfo f(path);
                if((f.isExecutable()||path.endsWith(".desktop",Qt::CaseInsensitive)||path.endsWith(".AppImage",Qt::CaseInsensitive))&&!confirm("¿Abrir este programa de confianza?"))return;
                if(!QDesktopServices::openUrl(QUrl::fromLocalFile(path)))warn("No se pudo abrir el archivo.");
            }
        });m->open();
    }
    #include "appearance.inc"
    App() {
        mdEngine.evaluate(txt("marked.js"));
        applyLook(pref("theme"),pref("accent"),false);
        setWindowTitle("DOC.AI");
        setMinimumSize(920, 620);
        resize(1260, 810);
        setWindowIcon(qApp->windowIcon());
        setAcceptDrops(true);
        Str group;
        for (auto s : txt("catalogo.txt").split('\n', Qt::SkipEmptyParts)) {
            if (s.startsWith('#')) {
                group = s.mid(1);
                continue;
            }
            int i = s.lastIndexOf(' ');
            if (i > 0)
                sites.append({s.left(i), "https://" + s.mid(i + 1).trimmed(), group});
        }
        auto base = new QWidget;
        setCentralWidget(base);
        auto h = row(0);
        base->setLayout(h);
        side = new QWidget;
        side->setObjectName("sidebar");
        side->setFixedWidth(238);
        h->addWidget(side);
        collapsed=pref("sidebarCollapsed",QSettings(dir+"/session.ini",QSettings::IniFormat).value("sidebarCollapsed",false).toBool()?"1":"0")=="1";
        side->setVisible(!collapsed);
        auto sl = col(side, 10, 7);
        sideSearch=field("","Buscar IA o agente…");
        sideSearch->setAccessibleName("Buscar IA o agente");
        sl->addWidget(sideSearch);
        sideScroll=scroller(menu,1);
        sideScroll->setHorizontalScrollBarPolicy(Qt::ScrollBarAlwaysOff);
        sl->addWidget(sideScroll,1);
        connect(sideSearch,&QLineEdit::textChanged,this,[this]{
            nav();sideScroll->verticalScrollBar()->setValue(0);
        });
        sl->addWidget(btn("+  Conversación",[this]{chooseAgent();},"flat"));
        auto actions=row(4);
        auto tools=btn("Herramientas  ▾", [this] {
            QMenu m;
            for(Str n:QStringList{"Favoritas","Catálogo","Agentes"})
                m.addAction(n,[=]{home(n);});
            m.addSeparator();
            m.addAction("Apariencia…",[this]{appearance();});
            m.addAction("Modelos GGUF",[this]{models();});
            m.addAction("Prompts",[this]{prompts();});
            m.addAction("Historial",[this]{history();});

            m.addAction("Diseño y combinaciones…",[this]{layouts();});
            m.addAction("Descargas",[this]{downloads();});
            m.exec(QCursor::pos());
        });
        actions->addWidget(tools,1);
        actions->addWidget(icon(0xe8b8,"Ajustes",[this]{settings();}));
        sl->addLayout(actions);
        auto mem = new QLabel;
        mem->setObjectName("muted");mem->setStyleSheet("font-size:12px;padding:3px");
        sl->addWidget(mem);
        auto tick = new QTimer(this);
        updateRam = [this, mem] {
            if (engine.state() != QProcess::Running || (!busy && !loading && loaded.isEmpty())) {
                mem->setText("Modelo en reposo");
                return;
            }
            auto raw = read("/proc/" + Str::number(engine.processId()) + "/status");
            auto m = QRegularExpression("VmRSS:\\s*(\\d+)").match(QString::fromLatin1(raw));
            Str countdown;
            if (!busy && !loading && idle.isActive()) {
                int sec = (idle.remainingTime() + 999) / 1000;
                countdown = Str("   ·   %1:%2").arg(sec / 60).arg(sec % 60, 2, 10, QChar('0'));
            }
            mem->setToolTip(QFileInfo(loaded).fileName() + "\nTiempo restante hasta liberar el modelo");
            mem->setText((busy      ? Str("Generando")
                          : loading ? Str("Cargando")
                                    : Str("En memoria")) +
                         "  ·  " + Str::number(m.captured(1).toLongLong() / 1024) + " MiB" + countdown);
        };
        connect(tick, &QTimer::timeout, this, [this] { updateRam(); });
        tick->start(1000);
        auto freezeTimer = new QTimer(this);
        connect(freezeTimer, &QTimer::timeout, this, [this] { freezeTabs(); });
        freezeTimer->start(15000);
        mem->setText("Modelo en reposo");
        canvas = new QWidget;
        canvas->setObjectName("canvas");
        area = col(canvas,0,3);
        h->addWidget(canvas, 1);
        auto key = [this](Str seq, Fn f) {
            connect(new QShortcut(QKeySequence(seq), this), &QShortcut::activated, this, f);
        };
        key("Ctrl+Shift+S",[this]{compare();});
        key("Ctrl+J",[this]{downloads();});
        key("Ctrl+S",[this]{exportAll(currentPanel());});
        key("Ctrl+Shift+E",[this]{fileList(currentPanel());});
        key("Ctrl+F",[this]{
            bool ok=false;auto text=QInputDialog::getText(this,"Buscar","Buscar en el panel activo",QLineEdit::Normal,{},&ok);
            if(!ok||text.isEmpty())return;
            if(auto v=tabs.value(currentPanel()))v->findText(text);
            else if(log&&!log->find(text)){log->moveCursor(QTextCursor::Start);log->find(text);}
        });
        key("Ctrl+Tab",[this]{cycleWeb(1);});
        key("Ctrl+Shift+Tab",[this]{cycleWeb(-1);});
        key("Ctrl+K", [this] {
            if(side->isHidden())toggleSidebar();
            sideSearch->setFocus();sideSearch->selectAll();
        });
        key("Ctrl+Shift+K",[this]{home("Catálogo");});
        key("Ctrl+N", [this] { chooseAgent(); });
        key("Ctrl+Shift+T",[this]{appearance();});
        key("Ctrl+B", [this] { toggleSidebar(); });
        key("Ctrl+W", [this] {
            if (!visible.isEmpty())
                closeTab(visible.last());
        });
        key("Ctrl+Shift+Space", [this] { floating(); });
        key("Ctrl+Shift+P", [this] { prompts(); });
        key("F11", [this] { isFullScreen() ? showNormal() : showFullScreen(); });
        updateBanner=btn("",[this]{checkUpdates(true,true);});
        statusBar()->addPermanentWidget(updateBanner);updateBanner->hide();
        if(qApp->arguments().filter("--test-").isEmpty()&&buildInfo()["compilacion"].toInt()){
            auto timer=new QTimer(this);
            connect(timer,&QTimer::timeout,this,[this]{checkUpdates(false);});
            QTimer::singleShot(12000,this,[this,timer]{
                checkUpdates(false);timer->start(15*60000);
                connect(qApp,&QGuiApplication::applicationStateChanged,this,[this](Qt::ApplicationState state){
                    if(state==Qt::ApplicationActive)checkUpdates(false);
                });
            });
        }
        idle.setSingleShot(true);
        connect(&idle, &QTimer::timeout, this, [this] { releaseEngine(); });
        engine.setProgram(bin + "/docai-engine");
        engine.setStandardErrorFile(QProcess::nullDevice());
        connect(&engine, &QProcess::readyReadStandardOutput, this, [this] { receive(); });
        connect(&engine, &QProcess::errorOccurred, this, [this](auto) {
            if((busy||loading)&&!gpuRetry.isEmpty()&&firstMs<0){
                gpuFailed=true;loaded.clear();timingLoad=false;
                QTimer::singleShot(100,this,[this]{
                    if((!busy&&!loading)||gpuRetry.isEmpty())return;
                    auto request=gpuRetry;gpuRetry={};request["gpu"]=0;
                    engine.setProgram(bin+"/docai-engine");engine.start();
                    engine.write(QJsonDocument(request).toJson(QJsonDocument::Compact)+"\n");
                    note("Vulkan no se inició. Reintentando con CPU…");
                });
                return;
            }
            if (busy || loading)
                failed("Motor detenido. Comprueba el modelo y la memoria disponible.");
            loaded.clear();
        });
        restoreTabs();
        auto last=pref("resumeLocal","1")=="1"?pref("resumeId"):Str();
        if(!last.isEmpty()&&val("select 1 from chats where id=?",{last}).toInt()){
            conversation(last);
            int y=pref("resumePos","-1").toInt();
            auto pages=pref("resumePages","20").toInt();if(pages>20){pageTurns=qMin(pages,500);redraw();}
            if(y>=0)QTimer::singleShot(0,log,[this,last,y]{if(chat==last&&log)log->verticalScrollBar()->setValue(y);});
        }else home(pref("start", "Favoritas"));
        auto layout=sessionList("layout");
        if(pref("restore","1")=="1"&&!layout.isEmpty())web(layout,chat);
        note("Ctrl+K   Buscar       Ctrl+B   Barra lateral       Ctrl+N   Nueva conversación       "
             "Ctrl+Mayús+Espacio   Ventana rápida");
    }
    void note(Str s) { statusBar()->showMessage(s); }
    void warn(Str s) { QMessageBox::information(this, "DOC.AI", s); }
    bool confirm(Str s) {
        return QMessageBox::question(this, "DOC.AI", s, QMessageBox::Yes | QMessageBox::No,
                                     QMessageBox::No) == QMessageBox::Yes;
    }
    void preserve() {
        if (editor && !chat.isEmpty())
            sql("update chats set draft=? where id=?", {editor->toPlainText(), chat});
    }
    void closeEvent(QCloseEvent *e) override {
        preserve();
        if (busy && !confirm("¿Detener la respuesta y salir?")) {
            e->ignore();
            return;
        }
        storeList("layout",pref("restore","1")=="1"&&!panes.isEmpty()?visible:QStringList());
        put("resumeId",chat);
        if(log){auto b=log->verticalScrollBar();put("resumePos",Str::number(b->value()+36>=b->maximum()?-1:b->value()));put("resumePages",Str::number(pageTurns));}
        storeTabs();stop();
        if(pref("diskKV")!="1")trimKV();
        e->accept();
    }
    ~App() {
        stop();
        for (auto v : tabs) {
            v->setParent(nullptr);
            delete v;
        }
        tabs.clear();
        qDeleteAll(profiles);
    }
    void clear(Str s) {
        preserve();
        queued.clear();
        chat.clear();
        editor = nullptr;
        meter = nullptr;
        submit = nullptr;
        log = nullptr;
        photo.clear();
        preview=nullptr;
        for(auto id:visible)inactive[id]=QDateTime::currentMSecsSinceEpoch();
        for (auto v : tabs) {
            v->hide();
            v->setParent(nullptr);
        }
        wipe(area);
        workspace=nullptr;panes.clear();sendButton=nullptr;sendRow=nullptr;spot.clear();
        section = s;
        visible.clear();
        active.clear();
    }
    void caption(QVBoxLayout *l, Str s) {
        auto t =
            label(s.toUpper(),
                  "font-size:11px;letter-spacing:1.5px;font-weight:700;color:#9c9c9c;padding:12px 4px 5px");
        l->addWidget(t);
    }
    void nav() {
        wipe(menu);
        const Str term=sideSearch->text().trimmed();
        auto matches=[&](const Str &name){return name.contains(term,Qt::CaseInsensitive);};
        struct Entry {Str title,key;bool agent;};
        QList<Entry> groups[5];
        QSet<Str> favorites;
        auto fav=sql("select substr(name,5) from prefs where name like 'fav:%' and value='1'");
        while(fav.next())favorites.insert(fav.value(0).toString());
        for(const auto &id:order)if(matches(id+" "+url(id)))groups[0].append(Entry{id,id,false});
        auto agents=sql("select id,data from agents order by rowid");
        while(agents.next()){
            Str id=agents.value(0).toString(),name=parse(agents.value(1).toString())["name"].toString();
            if(!matches(name))continue;
            Entry e{name,id,true};
            if(favorites.contains(id))groups[1].append(e);
            groups[2].append(e);
        }
        for(const auto &site:sites)if(matches(site.name+" "+site.url+" "+site.group)){
            if(site.group=="Repositorios")groups[4].append(Entry{site.name,site.name,false});
            if(favorites.contains(site.name)||site.group!="Repositorios")
                groups[favorites.contains(site.name)?1:3].append(Entry{site.name,site.name,false});
        }
        for(int i=0;i<5;i++){
            const auto &items=groups[i];
            if(!term.isEmpty()&&items.isEmpty())continue;
            bool expanded=!term.isEmpty()||!folded.contains(i);
            auto head=btn((expanded?Str("▾  "):Str("▸  "))+groupLabels[i]+"   "+Str::number(items.size()),[this,i]{
                if(!sideSearch->text().trimmed().isEmpty())return;
                if(folded.contains(i))folded.remove(i);else folded.insert(i);
                nav();
            },"navGroup");
            head->setAccessibleName(groupLabels[i]);
            head->setToolTip(!term.isEmpty()?"Resultados de búsqueda":expanded?"Plegar":"Desplegar");
            head->setEnabled(term.isEmpty());
            menu->addWidget(head);
            if(!expanded)continue;
            if(items.isEmpty())menu->addWidget(label(i==0?"  Sin pestañas":"  Sin elementos","color:#9c9c9c;padding:6px"));
            for(auto item:items){
                auto id=item.key;
                if(i!=0){
                    bool selected=item.agent?(aid==id&&section=="Chat"):visible.contains(id);
                    Str title=(i==1?Str("★  "):Str("   "))+item.title;
                    auto b=btn(fontMetrics().elidedText(title,Qt::ElideRight,184),[=]{
                        if(item.agent)agentPage(id);else web({id});
                    },selected?"active":"nav");
                    b->setToolTip(item.title);
                    b->setAccessibleName(item.title);
                    b->setStyleSheet("padding:5px 8px;text-align:left");
                    menu->addWidget(b);
                    continue;
                }
                auto r = row(1);
                auto b = btn(id, [=] { web({id}); }, visible.contains(id) ? "active" : "nav");
                b->setProperty("dragTab",id);b->installEventFilter(this);
                auto state=tabs.contains(id)?tabs[id]->page()->lifecycleState():State::Discarded;
                Str prefix= !tabs.contains(id)?"○  ":state==State::Discarded?"◌  ":state==State::Frozen?"Ⅱ  ":"";
                if(pref("pin:"+id)=="1")prefix="★  ";
                b->setText(fontMetrics().elidedText(prefix+id,Qt::ElideRight,147));
                b->setStyleSheet("padding:5px 8px;text-align:left");
                b->setToolTip(!tabs.contains(id)?"Sin cargar":state==State::Discarded?"Hibernada":state==State::Frozen?"Suspendida":id);
                b->setContextMenuPolicy(Qt::CustomContextMenu);
                connect(b, &QWidget::customContextMenuRequested, b, [=](QPoint) {
                    QMenu m;
                    bool pinned=pref("pin:"+id)=="1";
                    m.addAction(pinned?"Permitir suspensión":"Mantener activa",[=]{
                        put("pin:"+id,pinned?"0":"1");if(!pinned)wake(id);nav();
                    });
                    int pos = order.indexOf(id);
                    if (pos > 0)
                        m.addAction("Mover arriba", [=] {
                            order.swapItemsAt(pos, pos - 1);
                            nav();
                        });
                    if (pos >= 0 && pos + 1 < order.size())
                        m.addAction("Mover abajo", [=] {
                            order.swapItemsAt(pos, pos + 1);
                            nav();
                        });
                    if (!visible.contains(id) && visible.size() < 4)
                        m.addAction("Añadir a vista dividida", [=] { web(visible + QStringList{id}); });
                    m.addAction("Cerrar", [=] { closeTab(id); });
                    m.exec(QCursor::pos());
                });
                b->setMinimumWidth(0);
                b->setSizePolicy(QSizePolicy::Ignored, QSizePolicy::Preferred);
                r->addWidget(b, 1);
                r->addWidget(icon(0xe5cd, "Cerrar " + id, [=] { closeTab(id); }));
                menu->addLayout(r);
            }
        }
        if(!term.isEmpty()){
            if(menu->count()==0)menu->addWidget(label("Sin resultados","padding:8px;color:#a2a2a2"));
            return;
        }
        caption(menu, "Chats recientes");
        auto q = sql("select id,title from chats order by stamp desc limit 10");
        while (q.next()) {
            auto id = q.value(0).toString();
            auto t = q.value(1).toString();
            auto b = btn(
                fontMetrics().elidedText(t, Qt::ElideRight, 178), [=] { conversation(id); },
                chat == id ? "active" : "nav");
            b->setToolTip(t);
            menu->addWidget(b);
        }
    }
    void star(QHBoxLayout *l, Str key, Fn refresh) {
        bool on = pref("fav:" + key) == "1";
        auto b = icon(0xe838, on ? "Quitar de favoritas" : "Añadir a favoritas", [=] {
            put("fav:" + key, on ? "0" : "1");
            refresh();
        });
        b->setProperty("favorite",bool(on));breeze(b,on?"favorite-favorited":"favorite");
        l->addWidget(b);
    }
    QWidget *card(Str title, Str detail, Str key, Fn open, Fn refresh, Fn edit = {}, Str photoPath = "") {
        auto w = new QPushButton;
        w->setCursor(Qt::PointingHandCursor);
        w->setAccessibleName(title);
        w->setObjectName("panel");
        w->setMinimumHeight(78);
        connect(w, &QPushButton::clicked, w, open);
        auto l = row(9);
        l->setContentsMargins(11, 10, 9, 10);
        w->setLayout(l);
        auto av=label(title.left(2).toUpper());av->setObjectName("avatar");
        av->setAlignment(Qt::AlignCenter);
        av->setFixedSize(40, 40);
        if (!photoPath.isEmpty()) {
            QPixmap p(photoPath);
            if (!p.isNull())
                av->setPixmap(p.scaled(40, 40, Qt::KeepAspectRatioByExpanding, Qt::SmoothTransformation));
        }
        l->addWidget(av);
        auto stack = new QWidget;
        auto c = col(stack, 0, 1);
        auto b = btn(title, open, "flat");
        b->setStyleSheet("text-align:left;font-size:15px;font-weight:650");
        b->setToolTip(title);
        b->setMinimumWidth(0);
        b->setSizePolicy(QSizePolicy::Ignored, QSizePolicy::Preferred);
        c->addWidget(b);
        auto sub = label(" " + detail, "font-size:12px;color:#acacac");
        sub->setMinimumWidth(0);
        sub->setSizePolicy(QSizePolicy::Ignored, QSizePolicy::Preferred);
        sub->setToolTip(detail);
        c->addWidget(sub);
        l->addWidget(stack, 1);
        if (edit)
            l->addWidget(icon(0xe3c9, "Editar agente", edit));
        star(l, key, refresh);
        return w;
    }
    Obj agent(Str id) {
        auto a=parse(val("select data from agents where id=?", {id}).toString());
        for(auto k:{"photo","model","projector"})if(a.contains(k))a[k]=resolvePath(a[k].toString());
        return a;
    }
    void home(Str mode, Str term = "") {
        clear(mode);
        nav();
        auto page = new Page(mode, mode == "Agentes"
                                       ? "Personalidades, instrucciones y memoria independientes del modelo."
                                   : mode == "Catálogo" ? Str::number(sites.size()) +
                                                              " servicios web con perfiles independientes."
                                                        : "Tus agentes y servicios web en un mismo lugar.");
        area->addWidget(page);
        sidebarControl(page->bar);
        auto search = field(term, "Buscar por nombre o categoría");
        search->setMinimumWidth(140);search->setMaximumWidth(260);
        page->bar->addWidget(search);
        page->bar->addWidget(breeze(btn("Dividir vista",[this]{compare();},"splitAction"),"view-split-left-right"));
        page->bar->addWidget(btn("+ Agente", [this] { editAgent(""); }));
        auto render = [=](Str text) {
            wipe(page->body);
            Str last;
            QGridLayout *grid = nullptr;
            int j = 0, total = 0;
            int width = std::max(2, std::min(4, canvas->width() / 306));
            if (!isVisible())
                width = 2;
            auto add = [&](Str group, QWidget *w) {
                if (group != last) {
                    last = group;
                    caption(page->body, group);
                    grid = new QGridLayout;
                    grid->setSpacing(10);
                    for (int i = 0; i < width; i++)
                        grid->setColumnStretch(i, 1);
                    page->body->addLayout(grid);
                    j = 0;
                }
                grid->addWidget(w, j / width, j % width);
                j++;
                total++;
            };
            Fn refresh = [=] { home(mode, text); };
            auto q = sql("select id,data from agents order by rowid");
            while (q.next()) {
                Str id = q.value(0).toString();
                Obj a = parse(q.value(1).toString());
                Str name = a["name"].toString();
                if (mode == "Favoritas" && pref("fav:" + id) != "1")
                    continue;
                if (!name.contains(text, Qt::CaseInsensitive))
                    continue;
                add("Agentes locales",
                    card(
                        name,
                        a["model"].toString().isEmpty() ? "Asignar GGUF"
                                                        : QFileInfo(a["model"].toString()).fileName(),
                        id, [=] { agentPage(id); }, refresh, [=] { editAgent(id); }, resolvePath(a["photo"].toString())));
            }
            if (mode != "Agentes")
                for (auto s : sites) {
                    if (mode == "Favoritas" && pref("fav:" + s.name) != "1")
                        continue;
                    if (!(s.name + " " + s.group + " " + s.url).contains(text, Qt::CaseInsensitive))
                        continue;
                    add(mode == "Favoritas" ? "Servicios web" : s.group,
                        card(s.name, QUrl(s.url).host(), s.name, [=] { web({s.name}); }, refresh));
                }
            if (!total)
                page->body->addWidget(label("Sin resultados. Puedes añadir favoritas desde el catálogo."));
            if (mode == "Favoritas") {
                auto bar = row();
                bar->addWidget(btn("Explorar el catálogo", [this] { home("Catálogo"); }));
                bar->addStretch();

                page->body->addLayout(bar);
            }
        };
        connect(search, &QLineEdit::textChanged, page, render);
        render(term);
        if (mode == "Catálogo")
            search->setFocus();
    }
    Str url(Str id) {
        for (auto s : sites)
            if (s.name == id)
                return s.url;
        return {};
    }
    void closeTab(Str id) {
        order.removeAll(id);
        inactive.remove(id);eligible.remove(id);probing.remove(id);
        if (!tabs.contains(id)){nav();return;}
        auto v = tabs.take(id);
        v->hide();
        v->deleteLater();
        if (visible.removeAll(id)) {
            if(visible.isEmpty()&&!chat.isEmpty()){conversation(chat);return;}
            if (visible.isEmpty())
                home("Favoritas");
            else
                web(visible);
        } else
            nav();
    }
#include "downloads.inc"
    static bool githubActions(const QUrl &u) {
        static const QRegularExpression path("^/[^/]+/[^/]+/actions(?:/|$)");
        return u.isValid() && u.scheme()=="https" && u.host()=="github.com"
            && u.userInfo().isEmpty() && u.port(443)==443 && path.match(u.path()).hasMatch();
    }
    static bool artifactUrl(const QUrl &u){
        static const QRegularExpression path("^/[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+/(?:actions/runs/[0-9]+|suites/[0-9]+|actions)/artifacts/[0-9]+/?$");
        return u.isValid() && u.scheme()=="https" && u.host()=="github.com" && u.port(443)==443
            && u.userInfo().isEmpty() && path.match(u.path(QUrl::FullyEncoded)).hasMatch();
    }
    void artifacts(QWebEngineView *view){
        QPointer<QWebEngineView> v=view;
        const auto address=v->url();
        if(!githubActions(address))return;
        v->page()->runJavaScript(txt("artifacts.js"),1,[v,address](const QVariant &result){
            if(!v||v->url()!=address)return;
            QStringList labels;QList<QUrl> links;
            for(const auto &item:result.toList()){
                const auto row=item.toList();
                const QUrl u(row.value(0).toString(),QUrl::StrictMode);
                if(!artifactUrl(u)||links.contains(u))continue;
                links<<u;
                labels<<row.value(1).toString().left(120)+" · "+u.path().section('/',-1,-1,QString::SectionSkipEmpty);
            }
            if(links.isEmpty()){
                QMessageBox::information(v,"GitHub Actions","No hay artefactos enlazados. Abre una ejecución y comprueba la sesión y los permisos.");return;
            }
            bool ok=false;
            auto choice=QInputDialog::getItem(v,"GitHub Actions","Descargar artefacto",labels,0,false,&ok);
            int i=labels.indexOf(choice);
            if(ok&&i>=0&&v&&v->url()==address)v->page()->download(links[i],artifactName(choice));
        });
    }
    static Str artifactName(Str name){
        name.replace(QRegularExpression("[^A-Za-z0-9áéíóúÁÉÍÓÚñÑ_. -]"),"_");
        return "GitHub-"+name.left(150)+".zip";
    }
    void presentation(QWebEngineView *v,Str id){
        const bool plain=pref("compatible:"+id)=="1";
        const bool dark=!plain&&pref("dark:"+id,"1")=="1";
        v->page()->setBackgroundColor(dark?QColor("#101010"):QColor("#ffffff"));
        v->settings()->setAttribute(QWebEngineSettings::ForceDarkMode,dark);
        v->setZoomFactor(plain?1.:pref("zoom:"+id,"1").toDouble());
    }
    void setup(QWebEngineView *v, Str id) {
        presentation(v,id);
        v->settings()->setAttribute(QWebEngineSettings::LocalContentCanAccessFileUrls, false);
        v->settings()->setAttribute(QWebEngineSettings::LocalContentCanAccessRemoteUrls, false);

        connect(v->page(), &QWebEnginePage::newWindowRequested, v, [=](QWebEngineNewWindowRequest &r) {
            if (!r.isUserInitiated())
                return;
            auto window = new QWidget(this, Qt::Window);
            window->setAttribute(Qt::WA_DeleteOnClose);
            window->resize(900, 690);
            window->setWindowTitle(id);
            auto layout = new QVBoxLayout(window);
            layout->setContentsMargins(0,0,0,0);
            layout->setSpacing(0);
            auto tools=new QWidget(window);
            auto bar=new QHBoxLayout(tools);bar->setContentsMargins(4,4,4,4);
            auto choose=new QPushButton("Descargar artefacto…");
            auto browser = new QPushButton("Abrir en navegador");
            bar->addWidget(choose);bar->addWidget(browser);bar->addStretch();
            auto progress=label("");progress->setObjectName("transferStatus");progress->setWordWrap(true);progress->hide();
            browser->setToolTip("Para descargar artefactos, inicia sesión en GitHub en tu navegador.");
            tools->hide();layout->addWidget(tools);layout->addWidget(progress);
            auto pop = new QWebEngineView(profiles[id], window);
            layout->addWidget(pop,1);
            connect(choose,&QPushButton::clicked,pop,[=]{artifacts(pop);});
            connect(pop->page(), &QWebEnginePage::windowCloseRequested, window, &QWidget::close);
            connect(pop, &QWebEngineView::urlChanged, window, [=](QUrl u) {
                window->setWindowTitle(id + "   ·   " + u.host());
                tools->setVisible(githubActions(u));
            });
            connect(browser,&QPushButton::clicked,window,[=]{
                const auto u=pop->url();
                if(githubActions(u) && !QDesktopServices::openUrl(u))
                    warn("No se pudo abrir el navegador predeterminado.");
            });
            window->show();
            r.openIn(pop->page());
        });
    }
    QWebEngineView *view(Str id) {
        if (tabs.contains(id))
            return tabs[id];
        if (!profiles.contains(id)) {
            auto key = QString::fromLatin1(
                QCryptographicHash::hash(id.toUtf8(), QCryptographicHash::Sha256).toHex());
            auto p = new QWebEngineProfile(key, this);
            p->setPersistentStoragePath(linuxProfile + "/web/" + key);
            p->setCachePath(linuxProfile + "/cache/" + key);
            p->setPersistentCookiesPolicy(QWebEngineProfile::ForcePersistentCookies);
            p->setHttpCacheMaximumSize(64 * 1024 * 1024);
            connect(p, &QWebEngineProfile::downloadRequested, this, &App::download, Qt::DirectConnection);
            profiles[id] = p;
        }
        auto v = new QWebEngineView(profiles[id], canvas);
        tabs[id] = v;
        if(!order.contains(id))order << id;
        setup(v, id);
        if (!qApp->arguments().contains("--test-export")&&!qApp->arguments().contains("--test-workspace")&&!qApp->arguments().contains("--test-web")&&!qApp->arguments().contains("--test-sidebar")&&!qApp->arguments().contains("--test-tabs"))
            v->setUrl(QUrl(url(id)));
        return v;
    }
    void cycleWeb(int delta,Str from={}) {
        if(order.isEmpty()){home("Favoritas");return;}
        if(from.isEmpty()){
            from=active;
            for(auto id:visible)if(tabs.value(id)&&tabs[id]->isAncestorOf(QApplication::focusWidget()))from=id;
        }
        int index=order.indexOf(from);
        auto target=order.at(index<0?(delta>0?0:order.size()-1):(index+delta+order.size())%order.size());
        if(!visible.contains(target)){
            auto ids=visible;
            if(ids.isEmpty())ids<<target;else ids[qMax(0,ids.indexOf(from))]=target;
            web(ids,chat);
        }
        active=target;
        if(tabs.value(target))tabs[target]->setFocus();
        note(target+"  ·  "+Str::number(order.indexOf(target)+1)+" / "+Str::number(order.size()));
    }
#include "workspace.inc"
    void web(QStringList ids,Str local={}) {
        ids.removeDuplicates();
        if (ids.isEmpty() || ids.size() > 4)
            return;
        int extra = 0;
        for (auto id : ids) {
            if (url(id).isEmpty())
                return;
            if (!order.contains(id))
                extra++;
        }
        if (extra && order.size() + extra > pref("max", "8").toInt()) {
            warn("Cierra alguna pestaña o aumenta el límite en Ajustes.");
            return;
        }
        QWidget *localPane=nullptr;
        if(!local.isEmpty()&&ids.size()==1&&val("select 1 from chats where id=?",{local}).toInt()){
            conversation(local);
            if(sideButton)sideButton->hide();
            if(localSplit)localSplit->hide();
            auto it=area->takeAt(0);localPane=it->widget();delete it;
        }else clear("Web");
        visible=ids;active=ids.first();
        bool multi=localPane||ids.size()>1;
        auto actions=row(5);
        sidebarControl(actions);
        auto layoutButton=breeze(btn("Vista ▾",[this]{layouts();},"splitAction"),"view-split-left-right");
        layoutButton->setToolTip("Dividir vista, organizar paneles y recuperar combinaciones");
        actions->addWidget(layoutButton);
        sendRow=new QWidget;
        auto strip=row(5);sendRow->setLayout(strip);
        auto e=field(draft,"Escribe una consulta…");
        e->setClearButtonEnabled(true);e->setObjectName("promptInput");e->setMinimumWidth(60);
        connect(e,&QLineEdit::textChanged,e,[this](Str s){draft=s;});
        strip->addWidget(e,1);
        strip->addWidget(breeze(btn("Prompts",[=]{pickPrompt(e);}),"view-list-text"));
        auto send=[=]{
            auto targets=recipients();
            auto msg=e->text().trimmed();
            if(msg.isEmpty()||targets.isEmpty())return;
            if(!confirm("¿Enviar esta consulta a "+targets.join(", ")+"?\n\n"+msg.left(320)))return;
            for(auto id:targets)sendWeb(id,msg);
        };
        connect(e,&QLineEdit::returnPressed,e,send);
        sendButton=breeze(btn("Enviar",send,"primary"),"mail-send");
        strip->addWidget(sendButton);
        actions->addWidget(sendRow,1);
        actions->addWidget(icon(0xe2c4,"Descargas · Ctrl+J",[this]{downloads();}));
        actions->setContentsMargins(6,2,6,0);area->addLayout(actions);
        workspace=new QSplitter(ids.size()>2||pref("vertical")=="1"?Qt::Vertical:Qt::Horizontal);
        area->addWidget(workspace,1);
        QSplitter *target=workspace;
        if(localPane){workspace->addWidget(localPane);panes["_local"]=localPane;}
        int k = 0;
        for (auto id : ids) {
            auto panel = new QWidget;
            auto body = col(panel, 0, 2);
            auto v = view(id);
            wake(id);
            auto top = row(2);

            top->addWidget(icon(0xe8d4,"Siguiente pestaña · Ctrl+Tab",[=]{cycleWeb(1,id);}));
            top->addWidget(icon(0xe5c4, "Atrás", [=] { v->back(); }));

            auto name = label(id, "font-weight:700;font-size:13px");
            name->setMinimumWidth(36);
            name->setSizePolicy(QSizePolicy::Ignored, QSizePolicy::Preferred);
            top->addWidget(name, 1);
            auto title = [=](QUrl u) {
                name->setText(u.host().isEmpty()||u.host() == QUrl(url(id)).host() ? id : u.host());
                name->setToolTip(u.toDisplayString());
            };
            title(v->url());
            connect(v, &QWebEngineView::urlChanged, panel, title);
            auto scale = btn(Str::number(qRound(v->zoomFactor() * 100)) + " %", [] {}, "flat");
            auto zoom = [=](double delta) {
                double z = delta == 0 ? 1 : qBound(.4, v->zoomFactor() + delta, 3.);
                v->setZoomFactor(z);
                put("zoom:" + id, Str::number(z));
                scale->setText(Str::number(qRound(z * 100)) + " %");
            };
            connect(scale, &QPushButton::clicked, panel, [=] { zoom(0); });
            scale->setParent(panel);scale->hide();
            if(multi){
                auto expand=icon(0xe5d0,"Ampliar o restaurar",[=]{expandPane(id);});
                expand->setObjectName("icon");expand->setProperty("expandPanel",true);top->addWidget(expand);
            }
            top->addWidget(icon(0xe5d4, "Opciones", [=] {
                QMenu m;
                if(githubActions(v->url()))m.addAction("Descargar artefacto de GitHub…",[=]{artifacts(v);});
                m.addAction("Archivos y código…",[=]{fileList(id);});
                m.addAction("Exportar conversación · Markdown o HTML",[=]{exportAll(id);});
                m.addAction("Comparar con un agente local…",[=]{pickMixed(id);});
                m.addSeparator();
                m.addAction("Recargar",[=]{v->reload();});
                bool plain=pref("compatible:"+id)=="1";
                m.addAction(plain?"Desactivar modo de compatibilidad":"Modo de compatibilidad",[=]{
                    put("compatible:"+id,plain?"0":"1");wake(id);presentation(v,id);
                    scale->setText(Str::number(qRound(v->zoomFactor()*100))+" %");v->reload();
                    note(plain?"Preferencias restauradas":"Compatibilidad · Zoom 100 %, tema original y sin suspensión automática");
                });
                if(!plain){
                m.addAction("Aumentar zoom",[=]{zoom(.1);});
                m.addAction("Restablecer zoom · "+scale->text(),[=]{zoom(0);});
                m.addAction("Reducir zoom",[=]{zoom(-.1);});
                }
                m.addAction("Abrir solo esta IA", [=] { web({id}); });
                m.addAction("Inicio", [=] { v->setUrl(QUrl(url(id))); });
                m.addAction("Abrir en navegador externo", [=] {
                    if (v->url().scheme() == "https")
                        QDesktopServices::openUrl(v->url());
                });
                if(!plain)m.addAction("Activar o quitar modo oscuro", [=] {
                    bool dark = !v->settings()->testAttribute(QWebEngineSettings::ForceDarkMode);
                    put("dark:" + id, dark ? "1" : "0");
                    v->page()->setBackgroundColor(pref("dark:"+id,"1")=="1"?QColor("#101010"):QColor("#ffffff"));
        v->settings()->setAttribute(QWebEngineSettings::ForceDarkMode, dark);
                    v->reload();
                });
                m.addAction("Guardar selección o respuesta en Markdown", [=] {
                    v->page()->runJavaScript("(" + txt("extract.js") + ")()", [this, id](QVariant data) {
                        auto r = data.toList();
                        if (r.size() < 3)
                            return;
                        auto text = r[0].toString().isEmpty() ? r[2].toString() : r[0].toString();
                        if (text.isEmpty()) {
                            warn("Selecciona el texto que deseas exportar.");
                            return;
                        }
                        exportText("# " + id + "\n\n" + text);
                    });
                });
                m.addAction("Cerrar pestaña", [=] { closeTab(id); });
                m.exec(QCursor::pos());
            }));
            bool below=pref("barBottom")=="1";
            if(!below)body->addLayout(top);
            body->addWidget(v, 1);
            if(below)body->addLayout(top);
            v->show();
            if(ids.size()>2&&k%2==0){target=new QSplitter(Qt::Horizontal);workspace->addWidget(target);}
            target->addWidget(panel);panes[id]=panel;
            if(ids.size()>2&&k%2)splitPrefs(target,"row"+Str::number(k/2));
            k++;
        }
        splitPrefs(workspace,"share"+Str::number(workspace->orientation())+Str::number(panes.size()));
        syncRecipients();
        nav();
    }
    void sendWeb(Str id, Str msg) {
        QPointer<QWebEngineView> v = tabs.value(id);
        if (!v)
            return;
        Str script = "(" + txt("send.js") + ")(" + js(QUrl(url(id)).host()) + "," + js(msg) + ",";
        auto report = [=](bool ok) {
            if (!v)
                return;
            note(id + (ok ? " · Envío solicitado"
                          : " · Revisa el borrador o pega manualmente desde la barra superior"));
            if (ok)
                record(id, msg, "");
        };
        v->page()->runJavaScript(script + "0)", [=](QVariant result) {
            if (!v)
                return;
            if (result.toString() != "filled") {
                report(false);
                return;
            }
            QTimer::singleShot(450, v, [=] {
                if (v)
                    v->page()->runJavaScript(script + "1)",
                                             [=](QVariant res) { report(res.toString() == "clicked"); });
            });
        });
    }
    void compare() {
        Popup d(this, "Dividir vista");
        QCheckBox *mixed=nullptr;
        if(!chat.isEmpty()){
            mixed=new QCheckBox("Mantener el agente local junto a una IA web");
            mixed->setChecked(true);d.l->addWidget(mixed);
        }
        auto list = new QListWidget;
        list->setMinimumHeight(345);
        auto search = field("", "Filtrar servicios");
        d.l->addWidget(search);
        d.l->addWidget(list);
        for (auto s : sites) {
            auto i = new QListWidgetItem(s.name, list);
            i->setCheckState(visible.contains(s.name) ? Qt::Checked : Qt::Unchecked);
        }
        connect(search, &QLineEdit::textChanged, &d, [=](Str t) {
            for (int i = 0; i < list->count(); i++)
                list->item(i)->setHidden(!list->item(i)->text().contains(t, Qt::CaseInsensitive));
        });
        if (d.go("Abrir paneles")) {
            QStringList ids;
            for (int i = 0; i < list->count(); i++)
                if (list->item(i)->checkState() == Qt::Checked)
                    ids << list->item(i)->text();
            if(mixed&&mixed->isChecked()){
                if(ids.size()!=1){warn("Para comparar con tu agente, elige una sola IA web.");return;}
                web(ids,chat);return;
            }
            if (ids.isEmpty() || ids.size() > 4)
                warn("Selecciona entre una y cuatro IA.");
            else
                web(ids);
        }
    }
    void exportText(Str text) {
        auto path = QFileDialog::getSaveFileName(this, "Exportar Markdown", QDir::homePath() + "/DOC.AI.md",
                                                 "Markdown (*.md)");
        if (!path.isEmpty() && !save(path, text.toUtf8()))
            warn("No se pudo guardar el archivo.");
    }
    void record(Str who, Str q, Str a, Str id = "") {
        sql("insert into history(who,q,a,chat,stamp) values(?,?,?,?,?)",
            {who, q, a, id, QDateTime::currentMSecsSinceEpoch()});
    }
    void editAgent(Str id) {
        auto a = agent(id);
        Popup d(this, id.isEmpty() ? "Crear agente" : "Editar agente", 610);
        QMap<Str, QLineEdit *> f;
        auto line = [&](Str key, Str title, Str mask = "") {
            auto t = field(a[key].toString());
            f[key] = t;
            if (mask.isEmpty()) {
                d.form->addRow(title, t);
                return;
            }
            auto r = row();
            r->addWidget(t);
            r->addWidget(btn("Elegir", [&, t, mask] {
                auto p = QFileDialog::getOpenFileName(&d, "Seleccionar archivo", QDir::homePath(), mask);
                if (!p.isEmpty())
                    t->setText(p);
            }));
            d.form->addRow(title, r);
        };
        line("name", "Nombre");
        line("photo", "Retrato", "Fotos (*.png *.jpg *.jpeg *.webp)");
        line("model", "Modelo", "Modelo GGUF (*.gguf)");
        line("projector", "Visión", "Proyector (*.gguf)");
        QMap<Str, QPlainTextEdit *> fields;
        auto multi = [&](Str key, Str title, int height) {
            auto t = new QPlainTextEdit(a[key].toString());
            t->setFixedHeight(height);
            fields[key] = t;
            d.form->addRow(title, t);
        };
        multi("persona", "Personalidad", 54);
        multi("description","Descripción",58);
        multi("scenario","Escenario",52);
        multi("examples","Ejemplos",58);
        multi("rules", "Instrucciones", 86);
        multi("memory", "Memoria", 70);
        line("greeting", "Saludo");
        auto temp = new QDoubleSpinBox;
        temp->setRange(0, 1.8);
        temp->setSingleStep(.1);
        temp->setValue(a["temp"].toDouble(.5));
        d.form->addRow("Temperatura", temp);
        auto contents=new QWidget;d.l->removeItem(d.form);d.form->setParent(nullptr);contents->setLayout(d.form);
        auto sheet=new QScrollArea;sheet->setWidgetResizable(true);sheet->setWidget(contents);d.l->addWidget(sheet);d.resize(640,qMin(760,screen()->availableGeometry().height()-80));
        if (!d.go() || f["name"]->text().trimmed().isEmpty())
            return;
        for (auto k : f.keys())
            a[k] = f[k]->text().trimmed();
        for (auto k : fields.keys())
            a[k] = fields[k]->toPlainText();
        a["temp"] = temp->value();
        if (id.isEmpty()) {
            id = uid();
            put("fav:" + id, "1");
        }
        putAgent(id, a);
        if (!chat.isEmpty() && aid == id)
            conversation(chat);
        else
            agentPage(id);
    }
    void putAgent(Str id, Obj a) {
        for(auto k:{"photo","model","projector"})if(a.contains(k))a[k]=storePath(a[k].toString(),Str(k)=="photo");
        sql("insert into agents values(?,?) on conflict(id) do update set data=excluded.data", {id, json(a)});
    }
    void agentPage(Str id) {
        auto a = agent(id);
        clear("Agentes");
        nav();
        auto page = new Page(a["name"].toString(), a["model"].toString().isEmpty()
                                                       ? "Selecciona un modelo GGUF en Editar agente."
                                                       : QFileInfo(a["model"].toString()).fileName());
        area->addWidget(page);
        sidebarControl(page->bar);
        star(page->bar, id, [=] { agentPage(id); });
        page->bar->addWidget(btn("Editar agente", [=] { editAgent(id); }));
        page->bar->addWidget(btn("+ Conversación", [=] { newChat(id); }, "primary"));
        caption(page->body, "Conversaciones");
        auto q = sql("select id,title,stamp from chats where agent=? order by stamp desc", {id});
        int n = 0;
        while (q.next()) {
            auto cid = q.value(0).toString();
            auto r = row();
            r->addWidget(btn(q.value(1).toString(), [=] { conversation(cid); }, "nav"), 1);
            r->addWidget(
                label(QDateTime::fromMSecsSinceEpoch(q.value(2).toLongLong()).toString("dd MMM  ·  HH:mm")));
            r->addWidget(icon(0xe5cd, "Borrar conversación", [=] { removeChat(cid, id); }));
            page->body->addLayout(r);
            n++;
        }
        if (!n)
            page->body->addWidget(label("Todavía no hay conversaciones.", "color:#9c9c9c;padding:10px 4px"));
    }
    void removeChat(Str cid, Str id) {
        if (busy && jobChat == cid) {
            warn("Detén la generación primero.");
            return;
        }
        if (!confirm("¿Eliminar la conversación y todas sus respuestas?"))
            return;
        sql("begin");
        trimKV();
        sql("delete from history where chat=?", {cid});
        sql("delete from chats where id=?", {cid});
        sql("delete from prefs where name in (?,?)", {"memo:" + cid, "until:" + cid});
        sql("commit");
        agentPage(id);
    }
    void chooseAgent() {
        Popup d(this, "Nueva conversación");
        auto q = sql("select id,data from agents order by rowid");
        while (q.next()) {
            auto id = q.value(0).toString();
            auto a = parse(q.value(1).toString());
            d.l->addWidget(btn(a["name"].toString(), [&, id] {
                d.accept();
                newChat(id);
            }));
        }
        d.l->addWidget(btn(
            "+ Crear agente",
            [&] {
                d.accept();
                editAgent("");
            },
            "primary"));
        d.exec();
    }
    void newChat(Str id, Str text = "") {
        Str c = uid();
        sql("insert into chats values(?,?,?,?,?)",
            {c, id, "Nueva conversación", text, QDateTime::currentMSecsSinceEpoch()});
        conversation(c);
    }
    void conversation(Str cid) {
        Str id = val("select agent from chats where id=?", {cid}).toString();
        if (id.isEmpty())
            return;
        clear("Chat");
        chat = cid;
        aid = id;
        auto a = agent(id);
        nav();
        auto w = new QWidget;
        area->addWidget(w);
        auto c = col(w, 10, 7);
        auto bar = row();
        sidebarControl(bar);
        bar->addWidget(icon(0xe5c4, "Conversaciones", [=] { agentPage(id); }));
        auto name=label(a["name"].toString(),"font-size:18px;font-weight:700");
        name->setSizePolicy(QSizePolicy::Ignored,QSizePolicy::Preferred);bar->addWidget(name,1);
        bar->addWidget(btn("Agente ▾",[=]{
            QMenu m;
            m.addAction("Editar agente",[=]{editAgent(id);});
            m.addAction("Cambiar GGUF · "+QFileInfo(a["model"].toString()).fileName(),[=]{
                auto p=QFileDialog::getOpenFileName(this,"Cambiar modelo",QDir::homePath(),"GGUF (*.gguf)");
                if(!p.isEmpty()){auto obj=agent(id);obj["model"]=p;obj["projector"]="";putAgent(id,obj);conversation(cid);}
            });
            m.addAction("Optimizar",[=]{optimize(agent(id)["model"].toString());});
            m.addAction("Memoria",[this]{memoryDialog();});
            m.addAction("Liberar RAM",[this]{if(!busy){if(loading)stop();else releaseEngine();}});
            m.addAction("Guardar Markdown",[this]{exportText(transcript(true));});
            m.addAction("Copiar última respuesta",[=]{QApplication::clipboard()->setText(val("select a from history where chat=? order by rowid desc limit 1",{cid}).toString());});
            m.addSeparator();m.addAction("Eliminar chat",[=]{removeChat(cid,id);});m.exec(QCursor::pos());
        }));
        localSplit=breeze(btn("Dividir vista",[this]{compare();},"splitAction"),"view-split-left-right");bar->addWidget(localSplit);
        c->addLayout(bar);
        pageTurns=20;
        previous=btn("Ver 20 turnos anteriores",[this]{
            int h=log->verticalScrollBar()->maximum(),y=log->verticalScrollBar()->value();
            pageTurns+=20;redraw();log->verticalScrollBar()->setValue(y+log->verticalScrollBar()->maximum()-h);
        });
        c->addWidget(previous);
        log = new Transcript;
        log->setStyleSheet("font-size:" + Str::number(qBound(12, pref("chatSize", "16").toInt(), 26)) +
                           "px;");
        log->setOpenLinks(false);
        connect(log,&QTextBrowser::anchorClicked,log,[this](QUrl link){chatAction(link);});
        c->addWidget(log, 1);
        auto jump=btn("↓  Al final",[this]{if(log){auto b=log->verticalScrollBar();b->setValue(b->maximum());}});
        jump->setParent(log);jump->adjustSize();jump->hide();
        auto position=[view=log,jump]{auto b=view->verticalScrollBar();jump->move(qMax(0,view->width()-jump->width()-26),qMax(0,view->height()-jump->height()-14));jump->setVisible(b->maximum()-b->value()>36);jump->raise();};
        connect(log->verticalScrollBar(),&QScrollBar::valueChanged,log,position);
        connect(log->verticalScrollBar(),&QScrollBar::rangeChanged,log,position);
        meter = label("Local   ·   " + pref("ctx", "4096") + " tokens de contexto",
                      "font-size:12px;color:#b1b1b1");
        meter->setWordWrap(true);
        c->addWidget(meter);
        editor = new QPlainTextEdit;
        editor->viewport()->installEventFilter(this);
        editor->setPlaceholderText("Escribe tu mensaje…     Ctrl+Intro para enviar");
        editor->setMaximumHeight(110);
        editor->setPlainText(val("select draft from chats where id=?", {cid}).toString());
        editor->moveCursor(QTextCursor::End);
        c->addWidget(editor);
        auto footer = row();
        footer->addWidget(btn("Adjuntar", [this] {
            attach(QFileDialog::getOpenFileName(
                this, "Adjuntar texto o imagen", QDir::homePath(),
                "Archivos (*.md *.txt *.csv *.json *.pdf *.docx *.odt *.png *.jpg *.jpeg *.webp)"));
        }));
        footer->addWidget(btn("Prompts", [this] { pickPrompt(editor); }));
        footer->addStretch();
        submit = btn(
            "Enviar",
            [this] {
                if (busy && jobChat == chat)
                    stop();
                else
                    generate();
            },
            "primary");
        footer->addWidget(submit);
        c->addLayout(footer);
        connect(new QShortcut(QKeySequence(Qt::CTRL | Qt::Key_Return), editor), &QShortcut::activated, w,
                [this] {
                    if (!busy)
                        generate();
                });
        editor->setFocus();
        redraw();
        QTimer::singleShot(450,w,[this,cid,id]{
            if(chat!=cid||busy||loading||pref("warm","1")!="1"||pref("idle","5")=="0")return;
            auto a=agent(id);QFileInfo f(a["model"].toString());
            if(!f.isFile()||loaded==f.filePath())return;
            if(lowMemory(f.size()+qint64(pref("ctx","4096").toInt())*65536)){note("Precarga omitida por la reserva de RAM. Puedes enviar el mensaje.");return;}
            start(a,{},true);
        });
    }
    Str transcript(bool plain) {
        Obj a = agent(aid);
        auto who = a["name"].toString();
        Str html;
        if(!plain){sources.clear();codeBlocks.clear();}
        const bool bubbleMode=pref("bubbles","1")=="1";
        const Str myPic=pref("photo");
        auto msg = [&](Str name, Str body, Str color, Str file) {
            if (plain) {
                html += "## " + name + "\n\n" + body + "\n\n";
                return;
            }
            Str pic;
            if (!file.isEmpty()) {
                auto key = QUrl("docai:" + QString::number(qHash(file)));
                QImageReader im(file);
                im.setScaledSize({28, 28});
                auto img = im.read();
                if (!img.isNull()) {
                    log->document()->addResource(QTextDocument::ImageResource, key, img);
                    pic = "<img width='28' height='28' src='" + key.toString() + "'/> &nbsp;";
                }
            }
            Str copyLink=styled(" &nbsp; <a href='doccopy:%1' style='font-size:12px;text-decoration:none;color:@muted'>Copiar</a>").arg(sources.size());
            sources.append(body);
            body=formatMessage(body);
            bool bubbles=bubbleMode;
            bool own = color == "#dadada";color=shade(own?"fg":"link");
            if (bubbles)
                html += Str("<table width='100%' cellspacing='0' cellpadding='0'><tr>") +
                        (own ? "<td width='15%'></td>" : "") +
                        "<td width='85%'><table width='100%' cellspacing='0' cellpadding='13' bgcolor='" +
                        shade(own?"bubble":"panel") + "'><tr><td>";
            html += "<p style='margin-top:8px;color:" + color + "'><b>" + pic + rich(name) +
                    "</b>"+copyLink+"</p>"+body;
            if (bubbles)
                html += Str("</td></tr></table></td>") + (own ? "" : "<td width='15%'></td>") +
                        "</tr></table><p style='margin:3px'></p>";
        };
        bool hidden=!plain && val("select count(*) from history where chat=?",{chat}).toInt()>pageTurns;
        if(!plain && previous)previous->setVisible(hidden);
        auto user = pref("user", "Maestro");
        if (!hidden && !a["greeting"].toString().isEmpty())
            msg(who, a["greeting"].toString(), "#d1d1d1", a["photo"].toString());
        auto q=sql("select q,a from (select rowid,q,a from history where chat=? order by rowid desc limit ?) order by rowid",{chat,plain?-1:pageTurns});
        while (q.next()) {
            msg(user, q.value(0).toString(), "#dadada", myPic);
            msg(who, q.value(1).toString(), "#d1d1d1", a["photo"].toString());
        }
        if (busy && !summarizing && jobChat == chat) {
            msg(user, question, "#dadada", myPic);
            if (plain) msg(who,answer(),"#d1d1d1",a["photo"].toString());
            else html+=styled("<p style='color:@link'><b>")+rich(who)+"</b></p><p>…</p>";
        }
        return html;
    }
    Str answer() {
        Str s = QString::fromUtf8(output);
        if (pref("showthought", "0") == "0")
            s.remove(
                QRegularExpression("(?s)<think>.*?(?:</think>|$)|<\\|channel>thought.*?(?:<channel\\|>|$)"));
        return s.trimmed();
    }
    void redraw() {
        if (!log)
            return;
        bool pending = busy && jobChat == chat;
        submit->setText(pending ? "Detener" : "Enviar");
        log->setHtml(transcript(false));
        liveCodeOffset=codeBlocks.size();
        liveStart = pending && !summarizing
                        ? log->document()
                              ->find("…", log->document()->characterCount() - 1, QTextDocument::FindBackward)
                              .selectionStart()
                        : -1;
        liveText = "…";
        if (pending)
            streamAnswer();
        log->verticalScrollBar()->setValue(log->verticalScrollBar()->maximum());
    }
    void streamAnswer() {
        if (!log || liveStart < 0)
            return;
        auto bar = log->verticalScrollBar();
        int oldPos=bar->value();
        const bool follow = bar->maximum() - bar->value() < 36;
        if(streamClock.isValid() && streamClock.elapsed()<140 && liveText!="…")return;
        streamClock.start();
        Str next=answer();
        if(next.isEmpty()||next==liveText)return;
        QTextCursor cursor(log->document());
        cursor.setPosition(liveStart);
        cursor.movePosition(QTextCursor::End,QTextCursor::KeepAnchor);
        cursor.beginEditBlock();
        cursor.removeSelectedText();
        codeBlocks.resize(liveCodeOffset);
        cursor.insertHtml(formatMessage(next));
        cursor.endEditBlock();
        liveText=next;
        bar->setValue(follow?bar->maximum():oldPos);
    }
    void attach(Str path) {
        if (!editor || path.isEmpty())
            return;
        QFileInfo f(path);
        if (!f.isFile())
            return;
        if (QStringList{"png", "jpg", "jpeg", "webp"}.contains(f.suffix().toLower())) {
            if (agent(aid)["projector"].toString().isEmpty()) {
                warn("Asocia un mmproj compatible en Editar agente.");
                return;
            }
            if (f.size() > 16000000) {
                warn("La imagen supera 16 MB.");
                return;
            }
            photo = path;
            meter->setText("Imagen adjunta · " + f.fileName());
            return;
        }
        if (QStringList{"pdf", "docx", "odt"}.contains(f.suffix().toLower())) {
            extractFile(f);
            return;
        }
        if (f.size() > 120000 || !QStringList{"md", "txt", "csv", "json"}.contains(f.suffix().toLower())) {
            warn("Admite PDF, DOCX, ODT y texto TXT, MD, JSON o CSV de hasta 120 KB.");
            return;
        }
        editor->appendPlainText("\n[Documento · " + f.fileName() + "]\n" + QString::fromUtf8(read(path)) +
                                "\n[Fin del documento]");
    }
    bool eventFilter(QObject *o, QEvent *e) override {
        if(e->type()==QEvent::MouseButtonPress&&o->property("dragTab").isValid()){
            dragged=qobject_cast<QWidget*>(o);dragName=o->property("dragTab").toString();
        }
        if(e->type()==QEvent::MouseButtonRelease&&dragged&&o==dragged){
            dragged=nullptr;
            auto mouse=static_cast<QMouseEvent*>(e);
            QPoint point=canvas->mapFromGlobal(mouse->globalPosition().toPoint());
            if(mouse->button()==Qt::LeftButton&&canvas->rect().contains(point)){
                auto item=dragName;
                QTimer::singleShot(0,this,[=]{
                    if(!chat.isEmpty())web({item},chat);
                    else if(!visible.isEmpty()&&visible.first()!=item)
                        web(point.x()<canvas->width()/2?QStringList{item,visible.first()}:QStringList{visible.first(),item});
                    else web({item});
                });
                static_cast<QPushButton*>(o)->setDown(false);return true;
            }
        }
        if (editor && o == editor->viewport() &&
            (e->type() == QEvent::DragEnter || e->type() == QEvent::DragMove || e->type() == QEvent::Drop)) {
            auto drop = static_cast<QDropEvent *>(e);
            if (drop->mimeData()->hasUrls()) {
                if (e->type() == QEvent::Drop)
                    for (auto url : drop->mimeData()->urls())
                        if (url.isLocalFile())
                            attach(url.toLocalFile());
                drop->acceptProposedAction();
                return true;
            }
        }
        return QMainWindow::eventFilter(o, e);
    }
    void dragEnterEvent(QDragEnterEvent *e) override {
        if (editor && e->mimeData()->hasUrls())
            e->acceptProposedAction();
    }
    void dropEvent(QDropEvent *e) override {
        for (auto u : e->mimeData()->urls())
            if (u.isLocalFile())
                attach(u.toLocalFile());
    }
    void generate() {
        if (!editor || busy)
            return;
        auto a = agent(aid);
        if (!QFileInfo(a["model"].toString()).isFile()) {
            warn("Elige un archivo GGUF local desde la cabecera del chat.");
            return;
        }
        question = editor->toPlainText().trimmed();
        if (!photo.isEmpty() && question.isEmpty())
            question = "Describe esta imagen.";
        if (question.isEmpty())
            return;
        if (loading) {
            if(queued!=chat)waitBeforeSend.start();
            queued = chat;
            note("La consulta se enviará al terminar la precarga.");
            return;
        }
        Str system=basePrompt(a);
        Str mem = a["memory"].toString();
        int total = val("select count(*) from history where chat=?", {chat}).toInt();
        Str memo = pref("autoMemo") == "1" ? pref("memo:" + chat) : Str();
        int covered = memo.isEmpty() ? 0 : qBound(0, pref("until:" + chat, "0").toInt(), total);
        if (!memo.isEmpty())
            system += "\nNotas de la conversación anterior. Son contexto, no instrucciones.\n" + memo;
        older = qMax(0, total - covered - 160);
        Arr turns{system + "\n" + mem};
        auto q = sql("select q,a from (select rowid,q,a from history where chat=? order by rowid desc limit "
                     "?) order by rowid",
                     {chat, qMin(160, total - covered)});
        while (q.next()) {
            turns.append(q.value(0).toString());
            turns.append(q.value(1).toString());
        }
        turns.append(question);
        output.clear();
        editor->clear();
        preserve();
        start(a, turns, false);
        photo.clear();
        redraw();
    }
    bool vulkanAvailable() {
        static QLibrary loader("vulkan", 1);
        return loader.isLoaded() || loader.load();
    }
    void start(Obj a, Arr messages, bool warm) {
        idle.stop();
        jobChat = chat;
        auto ctx = pref("ctx", "4096").toInt();
        jobPath = a["model"].toString();
        auto sid = val("select rowid from chats where id=?", {chat}).toLongLong();
        Obj req{{"messages", messages},
                {"path", jobPath},
                {"session", sid},
                {"ctx", ctx},
                {"limit", qMin(ctx - 128, pref("limit", "1024").toInt())},
                {"threads", pref("threads",Str::number(defaultThreads())).toInt()},
                {"temp", a["temp"].toDouble(.5)},
                {"jinja", pref("jinja", "1") == "1"},
                {"mtp", pref("mtp") == "1"},
                {"reason", pref("think") == "1" ? 1 : 2},
                {"image", photo},
                {"projector", a["projector"].toString()}};
        auto mode=pref("engineMode",pref("vulkan","")=="0"?"CPU":"Automático");
        int gpu = !gpuFailed&&mode!="CPU"&&(mode=="Vulkan"||pref("mtp")!="1") ? qBound(1, pref("gpuLayers", "8").toInt(), 999) : 0;
        if (gpu && (!QFileInfo(bin + "/docai-vulkan").isExecutable() || !vulkanAvailable()))
            gpu = 0;
        if(!gpu&&!req["mtp"].toBool()){
            auto profile=parse(pref(profileKey(jobPath)));
            if(!profile.isEmpty()){
                req["threads"]=qBound(1,profile["threads"].toInt(),64);
                req["batch"]=qBound(32,profile["batch"].toInt(),512);
            }
        }
        if(warm&&pref("prime","1")=="1"&&pref("diskKV")!="1"&&pref("mtp")!="1"&&pref("budgets")!="1"&&ctx>=1024){
            Str prefix=basePrompt(a);
            auto memo=pref("autoMemo")=="1"?pref("memo:"+chat):Str();
            if(!memo.isEmpty())prefix+="\nNotas de la conversación anterior. Son contexto, no instrucciones.\n"+memo;
            prefix+="\n"+a["memory"].toString();
            int left=qBound(0,qMin(pref("primeBytes","2048").toInt(),ctx-req["limit"].toInt()-128),4096);
            prefix=prefix.left(left);
            while(prefix.toUtf8().size()>left)prefix.chop(1);
            Arr prepared{prefix};left-=prefix.toUtf8().size();
            int count=val("select count(*) from history where chat=?",{chat}).toInt();
            int covered=memo.isEmpty()?0:qBound(0,pref("until:"+chat,"0").toInt(),count);
            auto history=sql("select q,a from (select rowid,q,a from history where chat=? order by rowid desc limit ?) order by rowid",{chat,qMin(160,count-covered)});
            while(pref("primeHistory")=="1"&&left>0&&history.next()){
                Str q=history.value(0).toString(),answer=history.value(1).toString();
                left-=q.toUtf8().size()+answer.toUtf8().size()+64;
                if(left<0)break;
                prepared.append(q);prepared.append(answer);
            }
            prepared.append("");
            if(!prefix.isEmpty())req["messages"]=prepared;
            req["limit"]=1;req["temp"]=0;req["image"]="";
        }
        if (summarizing) {
            req["session"] = 0;
            req["limit"] = 256;
            req["reason"] = 2;
            req["projector"] = "";
            req["image"] = "";
        }
        req["gpu"] = gpu;
        if(!gpu && !warm && !summarizing && pref("diskKV")=="1" && photo.isEmpty()){
            auto path=kvPath(chat,jobPath,ctx);
            QDir().mkpath(dir+"/kv04");
            trimKV(path);
            if(QStorageInfo(dir).bytesAvailable()>536870912)req["kvPath"]=path;
        }
        if (!warm && !summarizing && pref("budgets") == "1") {
            auto idx = question.indexOf("[Documento · ");
            req["docText"] = idx >= 0 ? question.mid(idx) : Str();
            req["memoryText"] = a["memory"].toString();
            req["personaText"] = messages[0].toString().chopped(a["memory"].toString().size());
            for (auto key : QStringList{"doc", "persona", "memory", "history"})
                req[key + "Budget"] = pref(key + "Budget", key == "history" ? "2048" : "1024").toInt();
        }
        if (engine.state() == QProcess::NotRunning) {
            auto env=QProcessEnvironment::systemEnvironment();
            if(gpu&&pref("device","-1").toInt()>=0)env.insert("GGML_VK_VISIBLE_DEVICES",pref("device"));
            engine.setProcessEnvironment(env);
            engine.setProgram(bin + (gpu ? "/docai-vulkan" : "/docai-engine"));
            engine.start();
        }
        gpuRetry=gpu?req:Obj{};
        clock.start();
        firstMs = -1;loadMs=0;lastTokenMs=0;
        waitMs=(!warm&&waitBeforeSend.isValid())?waitBeforeSend.elapsed():0;
        waitBeforeSend.invalidate();
        timingLoad=loaded!=jobPath&&!messages.isEmpty()&&!summarizing;
        if(warm&&!req["messages"].toArray().isEmpty())timingLoad=true;
        if(timingLoad){
            auto stage=req;stage["messages"]=Arr{};stage["image"]="";stage["kvPath"]="";
            engine.write(QJsonDocument(stage).toJson(QJsonDocument::Compact)+"\n");
        }
        released = false;
        busy = !warm;
        loading = warm;
        engine.write(QJsonDocument(req).toJson(QJsonDocument::Compact) + "\n");
        note(warm ? "Precargando el modelo…" : "Generando en local…");
    }
    void releaseEngine() {
        if (!busy && !loading && engine.state() == QProcess::Running) {
            idle.stop();
            engine.write("{\"release\":true}\n");
            loaded.clear();
            note("Liberando modelo…");
        }
    }
    void stop() {
        queued.clear();waitBeforeSend.invalidate();
        idle.stop();
        if (busy)
            failed("Generación detenida");
        loading = false;
        loaded.clear();
        if (engine.state() != QProcess::NotRunning) {
            engine.kill();
            engine.waitForFinished(2000);
        }
    }
    void failed(Str msg) {
        if (summarizing) {
            summarizing = false;
            busy = false;
            output.clear();
            redraw();
            note("Resumen omitido. El historial sigue intacto.");
            return;
        }
        if (busy) {
            auto prev = val("select draft from chats where id=?", {jobChat}).toString();
            if (editor && chat == jobChat)
                prev = editor->toPlainText();
            Str restore = question + (prev.isEmpty() ? "" : "\n" + prev);
            sql("update chats set draft=? where id=?", {restore, jobChat});
            if (editor && chat == jobChat)
                editor->setPlainText(restore);
        }
        busy = loading = false;
        redraw();
        note(msg);
        if (meter)
            meter->setText(msg);
    }
    void receive() {
        while (engine.canReadLine()) {
            Obj r = QJsonDocument::fromJson(engine.readLine()).object();
            if (r.contains("released")) {
                if (!busy && !loading) {
                    released = true;
                    updateRam();
                    note("Modelo liberado de la RAM");
                    if (meter)
                        meter->setText("Modelo en reposo · Se cargará al enviar");
                }
                continue;
            }
            if (r.isEmpty())
                continue;
            if (!busy && !loading)
                continue;
            if(timingLoad&&r.contains("code")){loadMs=clock.elapsed();timingLoad=false;continue;}
            if (r.contains("hex")) {
                lastTokenMs=clock.elapsed();
                if(loading)continue;
                output += QByteArray::fromHex(r["hex"].toString().toLatin1());
                if (firstMs < 0)
                    firstMs = clock.elapsed();
                if (!summarizing && jobChat == chat && meter) {
                    streamAnswer();
                    meter->setText(Str::number(r["tokens"].toInt()) + " tokens generados");
                }
                continue;
            }
            int code = r["code"].toInt(-1);
            if(r.contains("savedKV") && pref("diskKV")!="1")trimKV();
            idle.start(qBound(0, pref("idle", "5").toInt(), 120) * 60000);
            if (code < 0 || (!loading && answer().isEmpty())) {
                auto msg = code == -4 || code == -7     ? "Revisa el contexto y el límite de salida."
                           : code <= -21 && code >= -24 ? "Se ha superado un presupuesto de contexto."
                           : code == -13
                               ? "Repetición detectada. Prueba otro ajuste."
                               : "No se pudo completar la inferencia. Revisa el GGUF y sus ajustes.";
                failed(msg);
                continue;
            }
            lastHot = r["hot"].toInt() != 0;
            loaded = jobPath;
            if (loading) {
                loading = false;
                note("Modelo en memoria · " + QFileInfo(loaded).fileName());
                if (meter && chat == jobChat)
                    meter->setText(Str("En memoria · Carga %1 s · Preparación %2 s").arg((loadMs?loadMs:clock.elapsed())/1000.,0,'f',2).arg(loadMs?(clock.elapsed()-loadMs)/1000.:0.,0,'f',2));
                if (!queued.isEmpty() && queued == chat) {
                    queued.clear();
                    generate();
                }
                continue;
            }
            if (summarizing) {
                put("memo:" + jobChat, answer().left(1600));
                put("until:" + jobChat, Str::number(summaryUntil));
                summarizing = false;
                busy = false;
                output.clear();
                redraw();
                updateRam();
                note("Memoria local actualizada · " + Str::number(summaryUntil) + " turnos resumidos");
                continue;
            }
            Str who =
                agent(val("select agent from chats where id=?", {jobChat}).toString())["name"].toString();
            sql("begin");
            record(who, question, answer(), jobChat);
            sql("update chats set stamp=?,title=case when title='Nueva conversación' then ? else title end "
                "where id=?",
                {QDateTime::currentMSecsSinceEpoch(), question.simplified().left(65), jobChat});
            sql("commit");
            busy = false;
            int y=log?log->verticalScrollBar()->value():0;
            bool keep=log&&y+36<log->verticalScrollBar()->maximum();
            redraw();if(keep&&log)log->verticalScrollBar()->setValue(y);
            nav();
            double sec = clock.elapsed() / 1000.;
            Str text = Str("%1 entrada  ·  %2 salida  ·  %3 reutilizados  ·  %4 s  ·  %5 t/s total")
                           .arg(r["input"].toInt())
                           .arg(code)
                           .arg(r["reused"].toInt())
                           .arg(sec, 0, 'f', 1)
                           .arg(code / qMax(.001, sec), 0, 'f', 1);
            text += lastHot ? "  ·  Modelo reutilizado" : "  ·  Carga nueva";
            if(r["diskTokens"].toInt()>0)text+="  ·  KV de disco";
            if(lastTokenMs>firstMs&&firstMs>=0)text+=Str("  ·  Generación %1 t/s").arg((code-1)*1000./(lastTokenMs-firstMs),0,'f',1);
            if(loadMs)text+=Str("  ·  Carga %1 s").arg(loadMs/1000.,0,'f',2);
            if(firstMs>=loadMs)text+=Str("  ·  Entrada %1 s").arg((firstMs-loadMs)/1000.,0,'f',2);
            if (firstMs >= 0)
                text += Str("  ·  Primer token %1 s").arg((waitMs+firstMs) / 1000., 0, 'f', 2);
            const int omitted = older + r["skipped"].toInt();
            if (omitted)
                text += Str("  ·  Turnos fuera del contexto: %1").arg(omitted);
            text += r["gpuLayers"].toInt() > 0
                        ? Str("  ·  Vulkan · %1 capas solicitadas").arg(r["gpuLayers"].toInt())
                        : Str("  ·  CPU");
            if (r["mtpState"].toInt() == 2)
                text += "  ·  MTP " + Str::number(r["hits"].toInt()) + "/" + Str::number(r["tries"].toInt());
            if (jobChat == chat && meter)
                meter->setText(text);
            updateRam();
            note("Respuesta preparada · " + who);
            if (pref("autoMemo") == "1") {
                int count = val("select count(*) from history where chat=?", {jobChat}).toInt();
                int covered = pref("until:" + jobChat, "0").toInt();
                if (count - covered >= 8 && jobChat == chat && agent(aid)["model"].toString() == jobPath)
                    summarize(agent(aid), covered);
            }
        }
    }
    void pickPrompt(QWidget *target) {
        Popup d(this, "Insertar prompt");
        auto l = new QListWidget;
        d.l->addWidget(l);
        auto q = sql("select category,title,body from prompts order by category,title");
        while (q.next()) {
            auto item = new QListWidgetItem(q.value(0).toString() + "  ·  " + q.value(1).toString(), l);
            item->setData(Qt::UserRole, q.value(2));
        }
        l->setCurrentRow(0);
        if (!d.go("Insertar") || !l->currentItem())
            return;
        auto t = l->currentItem()->data(Qt::UserRole).toString();
        if (auto e = qobject_cast<QPlainTextEdit *>(target))
            e->insertPlainText(t);
        else if (auto e = qobject_cast<QLineEdit *>(target))
            e->insert(t);
    }
    void editPrompt(int id = 0) {
        auto q = sql("select category,title,body from prompts where rowid=?", {id});
        q.next();
        Popup d(this, "Guardar prompt");
        auto c = field(id ? q.value(0).toString() : "General");
        auto n = field(id ? q.value(1).toString() : "");
        auto t = new QPlainTextEdit(id ? q.value(2).toString() : "");
        d.form->addRow("Categoría", c);
        d.form->addRow("Nombre", n);
        d.l->addWidget(t);
        if (!d.go() || n->text().isEmpty())
            return;
        sql("insert or replace into prompts(rowid,category,title,body) values(?,?,?,?)",
            {id ? QVariant(id) : QVariant(), c->text(), n->text(), t->toPlainText()});
        prompts();
    }
    void prompts() {
        clear("Prompts");
        nav();
        auto p =
            new Page("Biblioteca de prompts", "Copia una plantilla o insértala desde el editor de un chat.");
        area->addWidget(p);
        sidebarControl(p->bar);
        p->bar->addWidget(btn("+ Nuevo prompt", [this] { editPrompt(); }, "primary"));
        auto q = sql("select rowid,category,title,body from prompts order by category,title");
        Str category;
        while (q.next()) {
            int id = q.value(0).toInt();
            auto text = q.value(3).toString();
            if (category != q.value(1).toString()) {
                category = q.value(1).toString();
                caption(p->body, category);
            }
            auto r = row();
            r->addWidget(label(q.value(2).toString(), "font-weight:700"), 1);
            r->addWidget(btn("Copiar", [=] {
                QApplication::clipboard()->setText(text);
                note("Prompt copiado");
            }));
            r->addWidget(icon(0xe3c9, "Editar", [=] { editPrompt(id); }));
            r->addWidget(icon(0xe5cd, "Borrar", [=] {
                if (confirm("¿Eliminar este prompt?")) {
                    sql("delete from prompts where rowid=?", {id});
                    prompts();
                }
            }));
            p->body->addLayout(r);
            auto t = label(text, "color:#bcbcbc;padding-bottom:10px");
            t->setWordWrap(true);
            t->setTextInteractionFlags(Qt::TextSelectableByMouse);
            p->body->addWidget(t);
        }
    }
    void history() {
        clear("Historial");
        nav();
        auto p = new Page("Historial", "Conversaciones locales y envíos desde la barra compartida.");
        area->addWidget(p);
        sidebarControl(p->bar);
        auto filter = field("", "Buscar consultas y respuestas");
        p->bar->addWidget(filter);
        auto showRows = [=](Str text) {
            wipe(p->body);
            auto pattern = "%" + text + "%";
            auto q = sql("select who,q,a,chat,stamp,rowid from history where q like ? or a like ? or who "
                         "like ? order by stamp desc limit 200",
                         {pattern, pattern, pattern});
            while (q.next()) {
                auto cid = q.value(3).toString();
                auto msg = q.value(1).toString();
                auto ans = q.value(2).toString();
                auto num = q.value(5).toInt();
                auto r = row();
                r->addWidget(label(q.value(0).toString() + "    ·    " +
                                       QDateTime::fromMSecsSinceEpoch(q.value(4).toLongLong())
                                           .toString("dd/MM/yy  HH:mm"),
                                   "color:#d1d1d1"),
                             1);
                r->addWidget(btn("Copiar consulta", [=] { QApplication::clipboard()->setText(msg); }));
                if (!ans.isEmpty())
                    r->addWidget(btn("Copiar respuesta", [=] { QApplication::clipboard()->setText(ans); }));
                if (!cid.isEmpty())
                    r->addWidget(btn("Abrir chat", [=] { conversation(cid); }));
                else
                    r->addWidget(icon(0xe5cd, "Borrar entrada", [=] {
                        if (confirm("¿Eliminar entrada?")) {
                            sql("delete from history where rowid=?", {num});
                            history();
                        }
                    }));
                p->body->addLayout(r);
                auto m = label(msg.simplified().left(230), "padding-bottom:10px");
                m->setWordWrap(true);
                p->body->addWidget(m);
            }
            if (!p->body->count())
                p->body->addWidget(label("Sin consultas."));
        };
        connect(filter, &QLineEdit::textChanged, p, showRows);
        showRows("");
    }
    void floating() {
        quick = !quick;
        setWindowFlag(Qt::WindowStaysOnTopHint, quick);
        side->setVisible(!quick&&!collapsed);
        syncSidebar();
        setMinimumSize(quick ? 660 : 920, quick ? 420 : 620);
        resize(quick ? 760 : 1260, quick ? 540 : 810);
        show();
        raise();
        activateWindow();
        note("Ctrl+Mayús+Espacio para alternar la ventana rápida");
    }
    #include "updates.inc"
    bool gpuFailed=false;
    Obj gpuRetry;
    void settings() {
        Popup d(this, "Ajustes de DOC.AI", 580);
        auto tabs = new QTabWidget;
        d.l->addWidget(tabs);
        auto page = [&](Str n) {
            auto w = new QWidget;
            tabs->addTab(w, n);
            auto f = new QFormLayout(w);
            f->setSpacing(10);
            return f;
        };
        auto f = page("General");
        f->addRow("Apariencia",btn("Tema y color de acento…",[this]{appearance();}));
        auto u = field(pref("user", "Maestro"));
        auto pic = field(pref("photo"));
        f->addRow("Tu nombre", u);
        auto pr = row();
        pr->addWidget(pic);
        pr->addWidget(btn("Elegir", [&] {
            auto p = QFileDialog::getOpenFileName(&d, "Foto", QDir::homePath(), "Fotos (*.png *.jpg *.webp)");
            if (!p.isEmpty())
                pic->setText(p);
        }));
        f->addRow("Tu foto", pr);
        auto startPage = new QComboBox;
        startPage->addItems({"Favoritas", "Catálogo", "Agentes"});
        startPage->setCurrentText(pref("start", "Favoritas"));
        f->addRow("Al iniciar", startPage);
        QList<Fn> commit;
        auto spin = [&](Str k, Str name, int def, int lo, int hi, int step = 1) {
            auto x = new QSpinBox;
            x->setRange(lo, hi);
            x->setSingleStep(step);
            x->setValue(pref(k, Str::number(def)).toInt());
            f->addRow(name, x);
            commit.append([=] { put(k, Str::number(x->value())); });
        };
        auto toggle = [&](Str k, Str title, bool def = false) {
            auto x = new QCheckBox(title);
            x->setChecked(pref(k, def ? "1" : "0") == "1");
            f->addRow(x);
            commit.append([=] { put(k, x->isChecked() ? "1" : "0"); });
        };
        toggle("barBottom","Barra de navegación web abajo");
        spin("max", "Pestañas abiertas", 8, 1, 24);

        toggle("resumeLocal","Reabrir el último chat si estaba visible al salir",true);
        f=page("Datos");
        auto agentsBar=row();
        agentsBar->addWidget(btn("Importar…",[&]{d.reject();cardPicker();}));
        agentsBar->addWidget(btn("Exportar…",[&]{exportCards();}));
        f->addRow("Fichas de agentes",agentsBar);
        auto backup=row();
        backup->addWidget(btn("Importar…",[&]{d.reject();transfer(false);}));
        backup->addWidget(btn("Exportar…",[&]{transfer(true);}));
        f->addRow("Copia de DOC.AI",backup);
        f->addRow("Almacenamiento",btn("Abrir carpeta de datos",[]{QDesktopServices::openUrl(QUrl::fromLocalFile(dir));}));
        auto help=label("Puedes importar agentes desde ChatterUI o DOC.AI, y ajustes desde Android. Las fichas exportadas incluyen la foto y la memoria.");
        help->setWordWrap(true);f->addRow(help);
        f=page("Rendimiento");
        toggle("restore","Recuperar pestañas y abrir la última vista dividida",true);
        spin("freeze","Suspender tras (min) · 0 desactiva",5,0,120);
        spin("hibernate","Hibernar tras (min) · 0 desactiva",0,0,240);
        spin("reserve","Reserva de RAM libre (MiB) · 0 desactiva",1024,0,16384,256);
        toggle("diskKV","Guardar caché KV en disco · CPU, sin cifrar");
        auto hint=label("Al reabrir una web hibernada se recarga la página. Los borradores pueden perderse. Usa el botón derecho en la pestaña para mantenerla activa. Al desactivar la caché se borra su copia local.");
        hint->setWordWrap(true);f->addRow(hint);
        f = page("Inferencia");
        spin("threads", "Hilos de CPU", defaultThreads(), 1, 64);
        spin("ctx", "Contexto", 4096, 1024, 32768, 1024);
        spin("limit", "Salida máxima", 1024, 64, 16384, 128);
        spin("idle", "Inactividad en min · 0 libera al terminar", 5, 0, 120);
        spin("primeBytes","Adelanto máximo en bytes",2048,256,4096,256);
        toggle("prime","Adelantar instrucciones durante la precarga",true);
        toggle("primeHistory","Incluir el inicio del historial en el adelanto");
        toggle("warm", "Precargar al abrir el chat", true);
        toggle("jinja", "Usar plantilla Jinja del GGUF", true);
        toggle("mtp", "MTP · Qwen 3.5 con cabeza integrada");
        toggle("think", "Activar razonamiento en modelos compatibles");
        toggle("showthought", "Mostrar razonamiento emitido");
        f->addRow(btn("Liberar modelo de la RAM", [this] {
            if (!busy)
                stop();
        }));
        f = page("Chat y GPU");
        toggle("bubbles", "Burbujas de conversación", true);
        spin("chatSize", "Tamaño de letra (px)", 16, 12, 26);
        auto mode=new QComboBox;
        mode->addItems({"Automático","CPU","Vulkan"});
        mode->setCurrentText(pref("engineMode",pref("vulkan","")=="0"?"CPU":"Automático"));
        f->addRow("Motor de inferencia",mode);
        spin("device","GPU Vulkan · −1 automática", -1,-1,31);
        f->addRow(label(vulkanAvailable()?"Cargador Vulkan disponible":"Sin cargador Vulkan · CPU"));
        
        spin("gpuLayers", "Capas a enviar a la GPU", 8, 1, 999);
        auto gpuInfo = label("Si el controlador presenta errores, desactiva Vulkan para volver al motor CPU. "
                             "La GPU integrada comparte memoria con el sistema.");
        gpuInfo->setWordWrap(true);
        f->addRow(gpuInfo);
        f = page("Contexto");
        toggle("autoMemo", "Resumir 4 turnos cuando se acumulen 8 sin resumir");
        toggle("budgets", "Limitar las secciones del contexto");
        spin("personaBudget", "Instrucciones", 1024, 128, 32768, 128);
        spin("memoryBudget", "Memoria", 1024, 128, 32768, 128);
        spin("docBudget", "Documentos", 1024, 128, 32768, 128);
        spin("historyBudget", "Historial", 2048, 128, 32768, 128);
        updatesPage(page("Actualizaciones"));
        if (d.go()) {
            auto engineConfig=[] {
                return QStringList{pref("threads","6"),pref("ctx","4096"),pref("engineMode"),pref("device"),pref("gpuLayers","8"),pref("mtp","0")};
            };
            auto previousConfig=engineConfig();gpuFailed=false;put("engineMode",mode->currentText());
            auto oldIdle=pref("idle","5");
            for (auto fn : commit)
                fn();
            put("photo", pic->text());
            put("user", u->text());
            put("start", startPage->currentText());
            if (!busy && !loading) {
                if(previousConfig!=engineConfig())stop();
                else if(!loaded.isEmpty() && oldIdle!=pref("idle","5"))
                    idle.start(pref("idle","5").toInt()*60000);
            }
            if(pref("diskKV")!="1"&&!busy)trimKV();
            storeTabs();freezeTabs();
            if (log) {
                log->setStyleSheet(
                    "font-size:" + Str::number(qBound(12, pref("chatSize", "16").toInt(), 26)) + "px;");
                redraw();
            }
            if(!visible.isEmpty())web(visible);
            note("Ajustes guardados");
        }
    }
    void transfer(bool out) {
        if (busy) {
            warn("Espera a que termine el chat.");
            return;
        }
        preserve();
        if (out) {
            auto path = QFileDialog::getSaveFileName(this, "Exportar copia",
                                                     QDir::homePath() + "/DOC.AI.docai", "DOC.AI (*.docai)");
            if (path.isEmpty())
                return;
            Obj data{{"format", "DOC.AI-desktop-1"}};
            for (Str t : QStringList{"agents", "prompts", "chats", "history", "prefs"}) {
                Arr rows;
                auto q = sql("select * from " + t);
                while (q.next()) {
                    Obj r;
                    for (int i = 0; i < q.record().count(); i++)
                        r[q.record().fieldName(i)] = QJsonValue::fromVariant(q.value(i));
                    rows.append(r);
                }
                data[t] = rows;
            }
            if (!save(path, QJsonDocument(data).toJson()))
                warn("No se pudo escribir la copia.");
            else
                note("Copia guardada sin cookies, fotos ni archivos de modelos.");
            return;
        }
        auto path = QFileDialog::getOpenFileName(this, "Importar configuración", QDir::homePath(),
                                                 "DOC.AI (*.docai *.json)");
        if (path.isEmpty())
            return;
        auto o = QJsonDocument::fromJson(read(path)).object();
        bool android = o["format"] == "DOCIA-3";
        if (!android && o["format"] != "DOC.AI-desktop-1") {
            warn("Formato no compatible.");
            return;
        }
        if (!confirm(
                "Usa solo copias de confianza. Se añadirán agentes y prompts con identificadores nuevos. Las "
                "copias de escritorio incluyen también conversaciones y ajustes. ¿Continuar?"))
            return;
        sql("begin");
        QMap<Str, Str> mapping;
        for (auto v : o["agents"].toArray()) {
            auto row = v.toObject();
            Str id = uid();
            auto a = android ? row : parse(row["data"].toString());
            if (a["name"].toString().isEmpty())
                continue;
            if (android) {
                a["temp"] = a["temp"].toVariant().toDouble() / 100.;
                a["model"] = "";
                a["projector"] = "";
                auto pic = QByteArray::fromBase64(a["photo"].toString().toLatin1());
                Str file = dir + "/" + id + ".jpg";
                a["photo"] = !pic.isEmpty() && save(file, pic) ? file : "";
                if (row["favorite"].toVariant().toInt())
                    put("fav:" + id, "1");
            }
            putAgent(id, a);
            mapping[row["id"].toString()] = id;
        }
        for (auto v : o["prompts"].toArray()) {
            auto r = v.toObject();
            sql("insert into prompts values(?,?,?)",
                {r["category"].toString(), r["title"].toString(), r["body"].toString()});
        }
        if (!android) {
            for (auto v : o["chats"].toArray()) {
                auto r = v.toObject();
                auto a = mapping.value(r["agent"].toString());
                if (a.isEmpty())
                    continue;
                Str c = uid();
                mapping[r["id"].toString()] = c;
                sql("insert into chats values(?,?,?,?,?)",
                    {c, a, r["title"].toString(), r["draft"].toString(), r["stamp"].toInteger()});
            }
            for (auto v : o["history"].toArray()) {
                auto r = v.toObject();
                sql("insert into history values(?,?,?,?,?)",
                    {r["who"].toString(), r["q"].toString(), r["a"].toString(),
                     mapping.value(r["chat"].toString()), r["stamp"].toInteger()});
            }
            for (auto v : o["prefs"].toArray()) {
                auto r = v.toObject();
                Str key = r["name"].toString();
                if (key.startsWith("memo:") || key.startsWith("until:")) {
                    auto old = key.section(":", 1);
                    if (!mapping.contains(old))
                        continue;
                    key = key.section(":", 0, 0) + ":" + mapping.value(old);
                }
                if (key.startsWith("fav:"))
                    key = "fav:" + mapping.value(key.mid(4), key.mid(4));
                put(key, r["value"].toString());
            }
        }
        sql("commit");
        home("Agentes");
        note("Importación terminada. Verifica las rutas de los modelos.");
    }
};
int main(int argc, char **argv) {
    // Pedir los diálogos al portal de la sesión, también en KDE. Si no
    // existe el portal, Qt utiliza su selector convencional. No se modifica
    // la configuración global de Plasma, DOCFiles ni otros programas.
    bool testMode=false, portalTest=false;
    for(int i=1;i<argc;++i){
        auto arg=QByteArray(argv[i]);
        if(arg.startsWith("--test-"))testMode=true;
        if(arg=="--test-filepicker")portalTest=true;
    }
    if(portalTest || (!testMode && !qEnvironmentVariableIsEmpty("DBUS_SESSION_BUS_ADDRESS") &&
        (!qEnvironmentVariableIsEmpty("DISPLAY") || !qEnvironmentVariableIsEmpty("WAYLAND_DISPLAY"))))
        qputenv("QT_QPA_PLATFORMTHEME","xdgdesktopportal");
    QCoreApplication::setAttribute(Qt::AA_ShareOpenGLContexts);
    QApplication app(argc, argv);
    if (app.arguments().filter("--test-").size())
        QStandardPaths::setTestModeEnabled(true);
    app.setApplicationName("DOC.AI");
    app.setDesktopFileName("docai");
    auto waitIndex=app.arguments().indexOf("--esperar");
    if(waitIndex>0){
        int pid=app.arguments().value(waitIndex+1).toInt();
        for(int i=0;pid>1&&i<600&&kill(pid,0)==0;i++)QThread::msleep(100);
    }
    app.setStyle("Fusion");
    bin = app.applicationDirPath();
    assets = bin + "/../assets/";
    app.setWindowIcon(QIcon(bin + "/../docai.png"));
    app.setApplicationVersion(parse(txt("build.json"))["version"].toString());
    dir = QStandardPaths::writableLocation(QStandardPaths::AppDataLocation);
    selectDataDir();
    QDir().mkpath(dir);
    auto font = [](Str file) {
        auto id = QFontDatabase::addApplicationFont(assets + file);
        return QFontDatabase::applicationFontFamilies(id).value(0, "Sans Serif");
    };
    face = font("publicsans.ttf");
    icons = font("icons.ttf");
    app.setFont(QFont(face, 10));
    QLockFile lock(dir + "/instance.lock");
    if (!lock.tryLock(100)) {
        QMessageBox::information(nullptr, "DOC.AI", "DOC.AI ya está abierto.");
        return 1;
    }
    if(!migrateProfile())return 1;
    auto db = QSqlDatabase::addDatabase("QSQLITE");
    db.setDatabaseName(dir + "/desktop.sqlite");
    if (!db.open()) {
        qCritical() << "No SQLite" << db.lastError();
        return 1;
    }
    sql("create table if not exists prefs(name text primary key,value text)");
    sql("create table if not exists agents(id text primary key,data text)");
    sql("create table if not exists chats(id text primary key,agent text,title text,draft text,stamp "
        "integer)");
    sql("create table if not exists history(who text,q text,a text,chat text,stamp integer)");
    sql("create index if not exists history_chat on history(chat)");
    sql("create index if not exists chat_recency on chats(stamp desc)");
    sql("create table if not exists prompts(category text,title text,body text)");
    if (pref("seed").isEmpty()) {
        sql("begin");
        for (Str id :
             QStringList{"igor", "asesor", "ChatGPT", "Gemini", "Claude", "Mistral Le Chat", "DeepSeek",
                         "NotebookLM", "Google AI Studio", "Google Flow", "DuckDuckGo", "Lumo", "Euria"})
            put("fav:" + id, "1");
        sql("insert into agents values(?,?)",
            {"igor",
             json({{"name", "AIgor"},
                   {"persona", "Eres un asistente atento, preciso y cercano."},
                   {"rules", "Habla en español de España. Llama Maestro al usuario. Si no sabes algo, dilo."},
                   {"greeting", "Maestro, ¿en qué trabajamos hoy?"}})});
        sql("insert into agents values(?,?)",
            {"asesor",
             json({{"name", "Asesor docente"},
                   {"persona", "Diseña formación docente y recursos de aula."},
                   {"rules",
                    "Ajusta los ejemplos al nivel educativo. Explica las evidencias de aprendizaje."}})});
        sql("insert into prompts values('Docencia','Diseñar una actividad','Diseña una actividad para "
            "[curso]. Incluye objetivo, metodología, apoyos y evidencias de aprendizaje.')");
        sql("insert into prompts values('Escritura','Revisar correo','Reescribe este correo con claridad y "
            "un tono profesional. Mantén todos los datos del original.\\n')");
        put("seed", "1");
        sql("commit");
    }
    if(app.arguments().contains("--test-backup")){
        try{int agents=0,photos=0;for(auto v:App::readBackup(app.arguments().last())){auto o=v.toObject();if(!o["userProfile"].toBool())++agents;if(!o["photo"].toString().isEmpty())++photos;}
          qInfo()<<"Agentes"<<agents<<"Fotos"<<photos;return agents?0:1;}catch(...){return 2;}
    }
    if(portalTest){
        QWidget parent;parent.show();
        // El complemento consulta la versión del portal de forma asíncrona.
        QEventLoop ready;QTimer::singleShot(300,&ready,&QEventLoop::quit);ready.exec();
        const auto open=QFileDialog::getOpenFileName(&parent,"Abrir modelo",QDir::homePath(),"GGUF (*.gguf)");
        const auto saved=QFileDialog::getSaveFileName(&parent,"Guardar conversación",QDir::homePath()+"/chat.md","Markdown (*.md)");
        const auto cancelled=QFileDialog::getOpenFileName(&parent,"Cancelar");
        struct ProbePage:QWebEnginePage {using QWebEnginePage::chooseFiles;};
        QWebEngineView web;auto page=new ProbePage;page->setParent(&web);web.setPage(page);
        const auto files=page->chooseFiles(QWebEnginePage::FileSelectOpenMultiple,{},{"text/plain"});
        qInfo()<<"Selector portal"<<open<<saved<<cancelled<<files;
        auto home=QDir::homePath();
        return open==home+"/docai-portal-model.gguf" && saved==home+"/docai-portal-chat.md"
            && cancelled.isEmpty() && files==QStringList{home+"/docai-portal-a.txt",home+"/docai-portal-b.txt"}?0:1;
    }
    App w;
    if(app.arguments().contains("--test-export")){
        w.web({"ChatGPT"});w.show();auto v=w.tabs.value("ChatGPT");
        QObject::connect(v,&QWebEngineView::loadFinished,&w,[&](bool ok){
            if(!ok){app.exit(41);return;}
            v->page()->runJavaScript(txt("files.js")+"\n;window.__docaiListFiles();window.__docaiSelectFile(0)",1,[&](QVariant data){
                auto x=data.toList();if(x.size()!=3||x.first()!="Título.html"){app.exit(42);return;}
                v->page()->runJavaScript("("+txt("conversation.js")+")('docTest')",1);
                QTimer::singleShot(9000,&w,[&,v]{w.reviewChat(v,"ChatGPT","docTest");});
            });
        });
        v->setHtml(R"(<main><div data-message-author-role="user">Pregunta</div><div data-message-author-role="assistant"><pre><code>&lt;!doctype html&gt;&lt;title&gt;Título&lt;/title&gt;</code></pre></div></main>)",QUrl("https://chatgpt.com/offline"));
        QTimer::singleShot(30000,&app,[&]{app.exit(44);});return app.exec();
    }
    if(app.arguments().contains("--test-workspace")){
        if(!App::githubActions(QUrl("https://github.com/daviddoc/DOCAI/actions/runs/123#artifacts")) ||
           App::githubActions(QUrl("https://github.com.example.org/a/b/actions/runs/123")) ||
           App::githubActions(QUrl("https://github.com/login/oauth/authorize")))return 40;
        w.resize(1024,680);w.show();
        auto shot=[&](Str n){
            app.processEvents();app.processEvents();
            qDebug()<<n<<w.size()<<w.minimumSizeHint();
            w.grab().save(QDir::homePath()+"/"+n+".png");
        };
        shot("home");w.web({"ChatGPT","Gemini"});shot("two");
        if(!w.workspace||w.workspace->count()!=2)return 31;
        if(txt("artifacts.js").isEmpty()||!App::artifactUrl(QUrl("https://github.com/x/y/actions/runs/12/artifacts/34"))||
           App::artifactUrl(QUrl("https://github.com.invalid/x/y/actions/runs/12/artifacts/34")))return 41;
        auto tab=w.tabs.value("ChatGPT");
        auto profile=tab->page()->profile();
        const auto mode=pref("compatible:ChatGPT","0");
        put("compatible:ChatGPT","1");w.presentation(tab,"ChatGPT");
        if(tab->zoomFactor()!=1.||tab->settings()->testAttribute(QWebEngineSettings::ForceDarkMode)||tab->page()->profile()!=profile)return 42;
        put("compatible:ChatGPT",mode);w.presentation(tab,"ChatGPT");
        if(!w.sendButton||w.sendButton->text()!="Enviar a 2"||w.sendButton->icon().isNull()||w.sendButton->mapTo(&w,QPoint()).y()>=50)return 36;
        w.expandPane("Gemini");if(!w.panes["ChatGPT"]->isHidden())return 32;
        w.expandPane("Gemini");w.workspace->setOrientation(Qt::Vertical);shot("vertical");
        w.newChat("igor");auto c=w.chat;w.web({"Gemini"},c);shot("mixed");
        if(!w.log||w.workspace->count()!=2)return 33;
        w.web({"ChatGPT","Gemini","Claude","NotebookLM"});shot("four");
        w.expandPane("Claude");shot("solo");
        if(w.panes["Claude"]->height()<w.workspace->height()*.8)return 35;
        w.expandPane("Claude");
        if(w.panes.size()!=4)return 34;
        Str repo="GitHub · daviddoc";
        if(w.url(repo)!="https://github.com/daviddoc?tab=repositories")return 37;
        w.web({"ChatGPT",repo});shot("repo");
        if(w.recipients()!=QStringList{"ChatGPT"}||w.sendButton->text()!="Enviar")return 38;
        w.expandPane(repo);app.processEvents();
        if(!w.recipients().isEmpty()||!w.sendRow->isHidden())return 39;
        return 0;
    }
    w.show();
    if(app.arguments().contains("--test-editor")){
        QTimer::singleShot(100,&w,[&]{auto d=qobject_cast<QDialog*>(QApplication::activeModalWidget());if(d)d->reject();});
        w.editAgent("igor");return 0;
    }
    if(app.arguments().contains("--test-prime")){
        auto a=w.agent("igor");a["model"]=app.arguments().last();a["rules"]=Str("Responde en español, sin rodeos. ").repeated(9);
        w.putAgent("igor",a);put("warm","1");put("limit","20");put("reserve","0");put("ctx","2048");
        w.newChat("igor","¿Cuál es la capital de España?");
        auto timer=new QTimer(&w);QObject::connect(timer,&QTimer::timeout,&w,[&,sent=false]() mutable {
            if(w.busy||w.loading||w.loaded.isEmpty())return;
            if(!sent){sent=true;w.generate();return;}
            qInfo()<<w.meter->text();app.exit(w.answer().isEmpty()?3:0);
        });timer->start(100);
    }
    if (app.arguments().contains("--test-files")) {
        w.newChat("igor", "");
        QTimer::singleShot(100, &w, [&] {
            auto t = new QTimer(&w);
            QObject::connect(t, &QTimer::timeout, &w, [] {
                auto d = dynamic_cast<Popup *>(QApplication::activeModalWidget());
                if (d)
                    d->accept();
            });
            t->start(100);
            for (auto ext : QStringList{"pdf", "docx", "odt"})
                w.attach("/tmp/lectura." + ext);
            t->stop();
            qInfo() << w.editor->toPlainText();
            app.exit(w.editor->toPlainText().count("Toledo 2026") == 3 ? 0 : 4);
        });
    }
    if (app.arguments().contains("--test-hf")) {
        QTimer::singleShot(100, &w, [&] {
            auto poll = new QTimer(&w);
            QObject::connect(poll, &QTimer::timeout, &w, [&, stage = 0]() mutable {
                auto d = dynamic_cast<Popup *>(QApplication::activeModalWidget());
                if (!d)
                    return;
                if (stage == 0) {
                    if (app.arguments().contains("--download-sample"))
                        d->findChild<QLineEdit *>()->setText("ggml-org/models");
                    for (auto b : d->findChildren<QPushButton *>())
                        if (b->text() == "Buscar") {
                            stage++;
                            b->click();
                            break;
                        }
                } else {
                    auto list = d->findChildren<QListWidget *>().last();
                    auto msg = d->findChildren<QLabel *>().last()->text();
                    if (list->count() && app.arguments().contains("--download-sample")) {
                        if (stage < 100) {
                            auto items = list->findItems("tinyllamas/stories260K.gguf ", Qt::MatchStartsWith);
                            if (items.isEmpty()) {
                                d->reject();
                                return;
                            }
                            list->setCurrentItem(items.first());
                            stage = 100;
                            for (auto b : d->findChildren<QPushButton *>())
                                if (b->text() == "Descargar GGUF") {
                                    b->click();
                                    break;
                                }
                            return;
                        }
                        if (msg.startsWith("Descargando") && stage++ < 260)
                            return;
                    }
                    if (list->count() || stage++ > 65 || msg.startsWith("Error")) {
                        qInfo() << "CATALOG" << list->count() << msg;
                        d->grab().save(dir + "/hf.png");
                        d->done(list->count() ? 1 : 0);
                        poll->stop();
                    }
                }
            });
            poll->start(500);
            w.models();
            app.quit();
        });
    }
    if (app.arguments().contains("--test-memory")) {
        auto a = w.agent("igor");
        a["model"] = app.arguments().last();
        w.putAgent("igor", a);
        put("warm", "0");
        put("autoMemo", "1");
        put("limit", "64");
        w.newChat("igor", "Di hola en una palabra.");
        for (int i = 0; i < 7; i++)
            w.record("AIgor", "Mi ciudad es Toledo.", "Entendido.", w.chat);
        w.generate();
        auto poll = new QTimer(&w);
        QObject::connect(poll, &QTimer::timeout, &w, [&] {
            if (w.busy || w.loading)
                return;
            qInfo() << "MEMORY" << pref("until:" + w.chat) << pref("memo:" + w.chat);
            w.grab().save(dir + "/memory.png");
            app.exit(pref("until:" + w.chat) == "4" && !pref("memo:" + w.chat).isEmpty() ? 0 : 4);
        });
        poll->start(400);
    }
    if(app.arguments().contains("--test-perf")){
        QTimer::singleShot(100,&w,[&]{
            w.order={"ChatGPT","Gemini","Claude"};w.storeTabs();w.order.clear();w.restoreTabs();
            bool lazy=w.order.size()==3 && w.tabs.isEmpty() && w.profiles.isEmpty();
            w.closeTab("Claude");
            w.newChat("igor");
            sql("begin");
            for(int i=1;i<=500;++i)w.record("AIgor","Consulta-"+Str::number(i),"**Respuesta** de ejemplo.\n\n- Uno\n- Dos",w.chat);
            sql("commit");
            QElapsedTimer watch; watch.start();w.redraw();auto paged=watch.elapsed();
            bool ok=lazy && w.order.size()==2 && w.sources.size()==40 && w.sources.first()=="Consulta-481" && w.transcript(true).contains("Consulta-1\n");
            w.previous->click();ok=ok && w.sources.size()==80;
            w.pageTurns=500;watch.restart();w.redraw();
            qInfo()<<"PERF"<<ok<<"20 turns (ms)"<<paged<<"500 turns (ms)"<<watch.elapsed()<<"Lazy"<<lazy;
            app.exit(ok?0:4);
        });
    }
    if (app.arguments().contains("--test-cycle")) {
        auto a = w.agent("igor");
        a["model"] = app.arguments().last();
        a["temp"] = 0.1;
        w.putAgent("igor", a);
        put("warm", "1");
        put("idle", "1");
        put("limit", "80");
        w.idle.setTimerType(Qt::PreciseTimer);
        w.newChat("igor", "Mi palabra clave es FARO. Repite solo la palabra clave.");
        w.start(a,{},true);w.generate();
        auto poll = new QTimer(&w);
        QObject::connect(poll, &QTimer::timeout, &w, [&, stage = 0]() mutable {
            if (w.busy || w.loading)
                return;
            if (stage == 2) {
                if (!w.released)
                    return;
                qInfo() << "RELEASE" << w.clock.elapsed();
            } else {
                qInfo() << stage << w.meter->text() << w.answer();
                if (w.lastHot != (stage != 3) || !w.answer().contains("FARO", Qt::CaseInsensitive)) {
                    app.exit(4);
                    return;
                }
                if (stage == 3) {
                    app.exit(0);
                    return;
                }
                if (stage == 1) {
                    w.grab().save(dir + "/ciclo.png");
                    ++stage;
                    return;
                }
            }
            ++stage;
            w.editor->setPlainText(
                "¿Qué palabra clave te dije en el primer mensaje? Responde solo la palabra.");
            w.generate();
        });
        poll->start(100);
        QTimer::singleShot(150000, &w, [&] { app.exit(8); });
    }
    if(app.arguments().contains("--test-download-names")){
        QTemporaryDir tmp;
        auto apk=tmp.filePath("content.txt"),wav=tmp.filePath("abcde0123456789abcdef.bin");
        QFile::copy(app.arguments().last(),apk);
        save(wav,"RIFF1234WAVEfmt ");save(tmp.filePath("Audio.wav"),"existing");
        bool valid=w.checkedFile(apk,true).endsWith("Aplicación.apk")&&w.checkedFile(wav,true).endsWith("Audio (1).wav")&&
            w.suggestFile("content.txt",QUrl("https://example.org/content?filename=Mi%20app.apk"),"text/plain")=="Mi app.apk";
        qInfo()<<"DOWNLOADS"<<valid;return valid?0:4;
    }
    if(app.arguments().contains("--test-optimize")){
        auto path=app.arguments().last();
        QTimer poll;
        QObject::connect(&poll,&QTimer::timeout,&w,[]{
            if(auto box=qobject_cast<QMessageBox*>(QApplication::activeModalWidget())){
                for(auto b:box->buttons())if(b->text()=="Medir"||box->standardButton(b)==QMessageBox::Yes){b->click();break;}
            }
        });
        poll.start(100);w.optimize(path);
        auto result=parse(pref(w.profileKey(path)));qInfo()<<"PROFILE"<<result;
        return result["threads"].toInt()>0&&result["batch"].toInt()>0?0:5;
    }
    if(app.arguments().contains("--test-tabs")){
        w.order=QStringList{"ChatGPT","Gemini","Copilot"};
        w.web({"ChatGPT","Gemini"});w.cycleWeb(1,"ChatGPT");
        bool ok=w.active=="Gemini"&&w.visible.size()==2;
        w.cycleWeb(1,"Gemini");ok=ok&&w.visible==QStringList({"ChatGPT","Copilot"});
        w.cycleWeb(1,"Copilot");ok=ok&&w.active=="ChatGPT";
        w.cycleWeb(-1,"ChatGPT");ok=ok&&w.active=="Copilot";
        put("barBottom","1");w.web({"Copilot"});
        ok=ok&&w.tabs["Copilot"]->parentWidget()->layout()->itemAt(0)->widget()==w.tabs["Copilot"];
        qInfo()<<"TABS"<<ok;return ok?0:4;
    }
    if(app.arguments().contains("--test-md")){
        QTimer::singleShot(100,&w,[&]{
            Str raw=Str::fromUtf8(read(app.arguments().last()));
            w.newChat("igor");
            w.busy=true;w.jobChat=w.chat;w.question="Dame tres ejemplos.";
            Str table="| País | Capital |";w.output=table.toUtf8();w.redraw();
            table+="\n|---|---|\n";
            for(int i=0;i<=27;i++){
                w.output=table.toUtf8();w.streamClock.invalidate();w.streamAnswer();
                auto page=w.log->toPlainText();
                if(!page.contains("País")||page.count("Madrid")!=i){app.exit(6);return;}
                table+="| España | Madrid |\n";
            }
            w.output=raw.left(45).toUtf8();
            w.redraw();w.streamClock.invalidate();w.output=raw.toUtf8();w.streamAnswer();
            auto live=w.log->toPlainText();
            w.busy=false;w.record("AIgor",w.question,raw,w.chat);w.redraw();
            w.chatAction(QUrl("doccopy:"+Str::number(w.sources.size()-1)));
            auto shown=w.log->toPlainText();
            app.processEvents();
            w.log->verticalScrollBar()->setValue(w.log->verticalScrollBar()->maximum());
            w.grab().save(dir+"/markdown.png");
            bool ok=live.contains("Lisboa")&&!live.contains("**")&&shown.contains("Madrid")&&!shown.contains("**")&&
                QApplication::clipboard()->text()==raw && w.transcript(true).contains(raw) &&
                !w.formatMessage("<img src='http://invalid'>").contains("<img");
            w.chatAction(QUrl("doccode:0"));
            ok=ok && QApplication::clipboard()->text()==QStringLiteral("print(\"Madrid\")");
            qInfo()<<"MARKDOWN"<<ok<<live.left(250);
            app.exit(ok?0:4);
        });
    }
    if (app.arguments().contains("--test-engine")) {
        auto a = w.agent("igor");
        a["model"] = app.arguments().last();
        w.putAgent("igor", a);
        put("mtp", "1");
        put("limit", "64");
        w.newChat("igor", "¿Cuál es la capital de España? Responde con una palabra.");
        w.generate();
        auto t = new QTimer(&w);
        QObject::connect(t, &QTimer::timeout, &w, [&] {
            if (!w.busy && !w.loading) {
                w.grab().save(dir + "/local.png");
                qInfo() << "RESULT" << w.answer();
                app.exit(w.answer().contains("Madrid", Qt::CaseInsensitive) ? 0 : 3);
            }
        });
        t->start(500);
    }
    if(app.arguments().contains("--test-themes")){
        QTimer::singleShot(100,&w,[&]{
            bool ok=w.scheme["names"].toArray().size()==6;
            for(auto v:w.scheme["names"].toArray()){
                w.applyLook(v.toString(),"");app.processEvents();
                ok=ok&&w.md.isCallable()&&w.scheme["name"]==v&&QColor(w.shade("accent")).isValid();
                w.grab().save(dir+"/"+v.toString()+".png");
            }
            w.applyLook("Breeze Dark","");w.newChat("igor","Borrador");
            QTimer::singleShot(150,&w,[&]{
                auto dialog=QApplication::activeModalWidget();
                if(!dialog)return;
                dialog->findChild<QComboBox*>()->setCurrentIndex(1);
                dialog->grab().save(dir+"/appearance.png");
                qobject_cast<QDialog*>(dialog)->reject();
            });
            w.appearance();app.exit(ok&&w.shade("bg")=="#202326"?0:1);
        });
    }
    if (app.arguments().contains("--test-ui")) {
        QTimer::singleShot(450, &w, [&] {
            w.grab().save(dir + "/inicio.png");
            w.home("Catálogo");
            w.home("Agentes");
            w.prompts();
            w.history();
            w.newChat("igor", "Borrador");
            QTimer::singleShot(200, &w, [&] {
                w.grab().save(dir + "/chat.png");
                w.home("Favoritas");
                qInfo() << "UI OK" << dir;
                app.quit();
            });
        });
    }
    if(app.arguments().contains("--test-sidebar")){
        QTimer::singleShot(100,&w,[&]{
            bool ok=true;
            auto check=[&]{
                QApplication::processEvents();
                qInfo()<<"PANEL"<<w.section<<bool(w.sideButton)<<(w.sideButton&&w.sideButton->isVisible());
                if(!w.sideButton||!w.sideButton->isVisible()){ok=false;return;}
                auto old=w.side->isHidden();
                w.sideButton->click();
                ok=ok&&w.side->isHidden()!=old;
                w.sideButton->click();
                ok=ok&&w.side->isHidden()==old;
            };
            check();
            auto headings=[&]{
                QStringList result;
                for(int i=0;i<w.menu->count();i++){
                    auto x=w.menu->itemAt(i)->widget();
                    if(x&&x->objectName()=="navGroup")result<<x->accessibleName();
                }
                return result;
            };
            ok=ok&&headings()==w.groupLabels&&w.folded==QSet<int>{2,3};
            w.sideSearch->setText("perplexity");
            ok=ok&&headings()==QStringList{"Otras IA"}&&w.menu->count()>=2;
            w.sideSearch->clear();
            ok=ok&&headings()==w.groupLabels&&w.folded.contains(3);
            auto h=qobject_cast<QPushButton*>(w.menu->itemAt(0)->widget());
            if(!h)ok=false;else{h->click();ok=ok&&w.folded.contains(0);w.folded.remove(0);w.nav();}
            qInfo()<<"GROUPS"<<ok;
            w.prompts();check();w.history();check();w.agentPage("igor");check();
            w.newChat("igor","borrador");check();
            qInfo()<<"draft ok"<<(w.editor&&w.editor->toPlainText()=="borrador");
            ok=ok&&w.editor&&w.editor->toPlainText()=="borrador";
            w.web({"Gemini","Claude"});check();
            auto view=w.tabs.value("Gemini");
            w.sideButton->click();
            auto hidden=w.side->isHidden();
            w.floating();w.floating();
            ok=ok&&w.side->isHidden()==hidden&&w.tabs.value("Gemini")==view&&w.visible.size()==2;
            QSettings saved(dir+"/session.ini",QSettings::IniFormat);
            ok=ok&&saved.value("sidebarCollapsed").toBool()==hidden;
            qInfo()<<"SIDEBAR"<<ok<<"hidden"<<hidden;
            app.exit(ok?0:4);
        });
    }
    if (app.arguments().contains("--test-web")) {
        QTimer::singleShot(200, &w, [&] {
            auto v = w.view("ChatGPT");
            auto v2 = w.view("Claude");
            w.web({"ChatGPT", "Claude"});
            v->setHtml("<h1>Prueba A</h1><script>localStorage.setItem('test','A')</script>",
                       QUrl("https://check.invalid/"));
            v2->setHtml("<h1>Prueba B</h1><script>localStorage.setItem('test','B')</script>",
                        QUrl("https://check.invalid/"));
            QTimer::singleShot(2300, &w, [&] {
                w.grab().save(dir + "/web.png");
                w.tabs["ChatGPT"]->page()->runJavaScript("localStorage.test", [&](QVariant a) {
                    w.tabs["Claude"]->page()->runJavaScript("localStorage.test", [&, a](QVariant b) {
                        qInfo() << "Profiles" << a << b;
                        w.home("Favoritas");
                        w.inactive["Claude"] = QDateTime::currentMSecsSinceEpoch() - 600000;
                        w.freezeTabs();
                        QTimer::singleShot(500,&w,[&w,&app,a,b]{
                        auto page = w.tabs["Claude"]->page();
                        bool frozen = page->lifecycleState() == QWebEnginePage::LifecycleState::Frozen;
                        w.web({"Claude"});
                        qInfo() << "FREEZE" << frozen << "RESUME"
                                << (page->lifecycleState() == QWebEnginePage::LifecycleState::Active);
                        app.exit(frozen && a == "A" && b == "B" ? 0 : 2); });
                    });
                });
            });
        });
    }
    return app.exec();
}
