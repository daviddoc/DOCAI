// Pane layout, persisted by orientation. Keep the existing web profiles and pages.
QPointer<QSplitter> workspace;
QPointer<QWidget> preview;
QMap<Str,QPointer<QWidget>> panes;
QPointer<QPushButton> sendButton;
QPointer<QWidget> sendRow;
Str spot,dragName;
QPointer<QWidget> dragged;
Str currentPanel(){
    if(!spot.isEmpty())return spot;
    for(auto it=panes.begin();it!=panes.end();++it)
        if(it.value()&&it.value()->isAncestorOf(QApplication::focusWidget()))return it.key();
    return active;
}
QStringList recipients(){
    QStringList result;
    for(auto id:visible)if((spot.isEmpty()||spot==id)&&url(id)!="https://github.com/daviddoc?tab=repositories")result<<id;
    return result;
}
void syncRecipients(){
    auto targets=recipients();
    if(!sendButton||!sendRow)return;
    sendRow->setVisible(!targets.isEmpty());
    sendButton->setText(targets.size()>1?"Enviar a "+Str::number(targets.size()):Str("Enviar"));
    sendButton->setToolTip(targets.join(", "));
    if(auto input=sendRow->findChild<QLineEdit*>("promptInput"))
        input->setPlaceholderText(targets.size()==1?"Consulta para "+targets.first()+"…":"Consulta para las IA visibles…");
}
void expandPane(Str id){
    if(preview){preview->hide();preview->deleteLater();preview=nullptr;}
    spot=spot==id?Str():id;
    for(auto i=panes.begin();i!=panes.end();++i)if(i.value())i.value()->setVisible(spot.isEmpty()||spot==i.key());
    if(workspace&&panes.size()>2)for(int i=0;i<workspace->count();i++){
        auto row=workspace->widget(i);
        row->setVisible(spot.isEmpty()||(panes.value(spot)&&row->isAncestorOf(panes.value(spot))));
    }
    for(auto b:workspace->findChildren<QPushButton*>())if(b->property("expandPanel").toBool())
        breeze(b,spot.isEmpty()?"view-fullscreen":"view-restore");
    syncRecipients();
}
void splitPrefs(QSplitter *sp,Str key){
    sp->setChildrenCollapsible(false);sp->setHandleWidth(6);
    int share=qBound(100,pref(key,"500").toInt(),900);
    sp->setSizes({share,1000-share});
    connect(sp,&QSplitter::splitterMoved,sp,[=]{
        auto sizes=sp->sizes();
        if(!preview&&sizes.size()==2&&sizes.first()&&sizes.last()&&spot.isEmpty())
            put(key,Str::number(1000*sizes.first()/(sizes.first()+sizes.last())));
    });
}
void layouts(){
    QMenu m;
    if(!spot.isEmpty())m.addAction("Restaurar paneles",[this]{expandPane(spot);});
    m.addAction("Dividir vista…  ·  Ctrl+Mayús+S",[this]{compare();});
    if(workspace&&panes.size()==2){
        bool vertical=workspace->orientation()==Qt::Vertical;
        m.addAction(vertical?"Lado a lado":"Arriba y abajo",[=]{
            put("vertical",vertical?"0":"1");
            workspace->setOrientation(vertical?Qt::Horizontal:Qt::Vertical);
        });
        if(!chat.isEmpty())m.addAction("Ampliar agente",[=]{expandPane("_local");});
        else m.addAction("Invertir orden",[this]{web({visible[1],visible[0]});});
    }
    QSettings st(dir+"/session.ini",QSettings::IniFormat);
    auto pairs=st.value("pairs").toStringList();
    if(visible.size()>1||(!visible.isEmpty()&&!chat.isEmpty()))m.addAction("Guardar combinación",[=]{
        QSettings p(dir+"/session.ini",QSettings::IniFormat);
        auto items=p.value("pairs").toStringList();
        Str item=visible.join(" + ");if(!chat.isEmpty())item+="|"+chat;
        if(!items.contains(item))items<<item;
        p.setValue("pairs",items);note("Combinación guardada");
    });
    if(!pairs.isEmpty()){
        m.addSeparator();
        for(auto pair:pairs){
            auto names=pair.section('|',0,0),cid=pair.section('|',1);
            auto text=names;
            if(!cid.isEmpty()){
                auto name=val("select title from chats where id=?",{cid}).toString();
                if(name.isEmpty())continue;
                text+=" + "+name.left(42);
            }
            m.addAction("★  "+text,[=]{web(names.split(" + "),cid);});
        }
        m.addAction("Borrar combinaciones",[this]{QSettings(dir+"/session.ini",QSettings::IniFormat).remove("pairs");});
    }
    m.exec(QCursor::pos());
}
void pickMixed(Str webId){
    QStringList names,keys;
    auto q=sql("select id,title from chats order by stamp desc");
    while(q.next()){
        keys<<q.value(0).toString();
        names<<Str::number(keys.size())+" · "+agent(val("select agent from chats where id=?",{keys.last()}).toString())["name"].toString()+" · "+q.value(1).toString();
    }
    if(keys.isEmpty()){warn("Crea primero una conversación local.");return;}
    bool ok=false;
    auto selected=QInputDialog::getItem(this,"Vista dividida","Conversación local",names,0,false,&ok);
    if(ok&&names.contains(selected))web({webId},keys[names.indexOf(selected)]);
}
void fileList(Str id){
    QPointer<QWebEngineView> v=tabs.value(id);if(!v)return;
    v->page()->runJavaScript(txt("files.js")+"\n;window.__docaiListFiles()",1,[=](QVariant result){
        if(!v)return;
        auto list=result.toList();
        if(list.isEmpty()){note("No hay archivos ni código en los mensajes cargados.");return;}
        QDialog dlg(this);dlg.setWindowTitle("Archivos y código · "+id);dlg.resize(550,420);
        auto l=col(&dlg,12);auto items=new QListWidget;
        for(auto entry:list)items->addItem(entry.toString());
        l->addWidget(items);items->setCurrentRow(0);
        auto h=row();l->addLayout(h);
        h->addWidget(btn("Vista previa HTML",[&]{dlg.done(2);}));
        h->addWidget(btn("Guardar",[&]{dlg.accept();},"primary"));
        connect(items,&QListWidget::itemDoubleClicked,&dlg,&QDialog::accept);
        int action=dlg.exec();int i=items->currentRow();
        if(!v||!action||i<0)return;
        if(action==2&&list[i].toString().startsWith("Descargar")){note("Elige un bloque HTML.");return;}
        v->page()->runJavaScript("window.__docaiSelectFile?.("+Str::number(i)+")",1,[=](QVariant data){
            if(!v)return;
            auto x=data.toList();if(x.size()!=3)return;
            auto name=x[0].toString(),text=x[2].toString();
            auto write=[=]{
                auto p=QFileDialog::getSaveFileName(this,"Guardar código como archivo",name);
                if(!p.isEmpty()&&!save(p,text.toUtf8()))warn("No se pudo guardar el archivo.");
            };
            if(action==1){write();return;}
            if(x[1].toString()!="text/html"){note("Selecciona un bloque HTML.");return;}
            if(!workspace||!panes.contains(id))return;
            if(panes.size()>1&&spot!=id)expandPane(id);
            if(preview){preview->hide();preview->deleteLater();}
            auto host=new QWidget;preview=host;
            auto l=col(host,6);auto h=row();l->addLayout(h);
            h->addWidget(label("HTML · Vista estática"),1);h->addWidget(btn("Guardar",write));
            h->addWidget(icon(0xe5cd,"Cerrar vista previa",[=]{
                host->hide();host->deleteLater();if(!spot.isEmpty())expandPane(spot);
            }));
            auto browser=new Transcript;browser->setOpenLinks(false);browser->setHtml(text);l->addWidget(browser,1);
            workspace->addWidget(host);host->show();
            QList<int> sizes;for(int z=0;z<workspace->count();z++)sizes<<500;
            workspace->setSizes(sizes);
        });
    });
}
void reviewChat(QPointer<QWebEngineView> view, Str id, Str key) {
    auto dialog=new QDialog(this);
    dialog->setAttribute(Qt::WA_DeleteOnClose);
    dialog->setWindowModality(Qt::WindowModal);
    dialog->setWindowTitle("Exportar conversación · "+id);
    dialog->resize(760,720);
    auto layout=new QVBoxLayout(dialog);
    layout->setContentsMargins(0,0,0,0);
    auto profile=new QWebEngineProfile;
    QPointer<QWebEngineView> preview=new QWebEngineView(profile,dialog);
    profile->setParent(dialog); // Destroy the page before its profile.
    layout->addWidget(preview);
    preview->page()->setBackgroundColor(QColor("#191c20"));
    auto bytes=std::make_shared<QByteArray>();
    QPointer<QTimer> timer=new QTimer(dialog);
    timer->setSingleShot(true);
    connect(dialog,&QDialog::finished,this,[=]{
        if(view)view->page()->runJavaScript("window."+key+"?.cancel?.();delete window."+key,1);
        timer->stop();
    });
    connect(timer,&QTimer::timeout,preview,[=]{
        preview->page()->runJavaScript("JSON.stringify(next())",[=](QVariant result){
            if(!timer||!preview||!dialog->isVisible())return;
            auto msg=QJsonDocument::fromJson(result.toString().toUtf8()).array();
            if(msg.isEmpty()){
                if(result.toString().isEmpty()){dialog->reject();note("Vista previa no disponible.");return;}
                timer->start(180);return;
            }
            auto op=msg.at(0).toString();
            if(op=="close"){dialog->reject();return;}
            if(op=="get"&&view){
                auto cmd="window."+key+"?.pull("+Str::number(msg.at(1).toInt())+","+Str::number(msg.at(2).toInt())+")";
                view->page()->runJavaScript("JSON.stringify("+cmd+")",1,[=](QVariant part){
                    if(!timer||!preview||!dialog->isVisible())return;
                    if(part.toString()=="false"){timer->start(100);return;}
                    auto chunk=QJsonDocument::fromJson(part.toString().toUtf8()).array();
                    if(chunk.size()!=2){dialog->reject();note("La pestaña ha cambiado.");return;}
                    preview->page()->runJavaScript("receive("+js(chunk[0].toString())+","+(chunk[1].toBool()?"true":"false")+")");
                    timer->start(0);
                });
                return;
            }
            if(op!="save"){dialog->reject();return;}
            bytes->append(QByteArray::fromBase64(msg.at(3).toString().toLatin1()));
            if(!msg.at(4).toBool()){timer->start(0);return;}
            if(key=="docTest"&&qApp->arguments().contains("--test-export")){
                const auto text=QString::fromUtf8(*bytes);
                const bool valid=text.startsWith("---\n")&&text.contains("mensajes: 2")&&text.contains("Pregunta")&&text.contains("Título");
                dialog->accept();qApp->exit(valid?0:43);return;
            }
            auto name=QFileInfo(msg.at(1).toString()).fileName();
            int missing=msg.at(5).toInt();
            if(missing)QMessageBox::information(dialog,"Adjuntos",Str("No se pudieron incluir %1 recursos. Se conserva el texto.").arg(missing));
            auto path=QFileDialog::getSaveFileName(dialog,"Guardar conversación",name);
            if(!path.isEmpty()&&save(path,*bytes)){dialog->accept();note("Conversación guardada");return;}
            bytes->clear();
            preview->page()->runJavaScript(path.isEmpty()?"ready()":"ready('No se pudo guardar. Elige otra ubicación.')");
            timer->start(180);
        });
    });
    connect(preview,&QWebEngineView::loadFinished,dialog,[=](bool ok){
        if(!ok){dialog->reject();return;}
        preview->page()->runJavaScript("init("+js(id)+","+js(pref("user","Maestro"))+")");
        if(key=="docTest"&&qApp->arguments().contains("--test-export"))
            preview->page()->runJavaScript("const testSave=setInterval(()=>{let b=document.querySelector('#save');if(!b.disabled){clearInterval(testSave);b.click()}},100);");
        timer->start(40);
    });
    dialog->show();
    preview->setHtml(txt("export.html").replace("/*MARKED*/",txt("marked.js")),QUrl("https://docai.invalid/"));
}

void exportAll(Str id){
    if((id=="_local"||id.isEmpty())&&!chat.isEmpty()){exportText(transcript(true));return;}
    QPointer<QWebEngineView> view=tabs.value(id);if(!view)return;
    Str key="doc"+QUuid::createUuid().toString(QUuid::Id128);
    QPointer<QProgressDialog> d=new QProgressDialog("Recorriendo la conversación…","Cancelar",0,0,this);
    d->setWindowModality(Qt::WindowModal);d->show();
    auto timer=new QTimer(d);timer->setSingleShot(true);
    auto cleanup=[=]{if(view)view->page()->runJavaScript("window."+key+"?.cancel?.();delete window."+key,1);if(d)d->deleteLater();};
    connect(d,&QProgressDialog::canceled,this,cleanup);
    connect(timer,&QTimer::timeout,d,[=]{
        if(!view){cleanup();return;}
        view->page()->runJavaScript("(()=>{const s=window."+key+";return !s||s.error?0:s.done?s.count:'wait'+s.phase+' · '+s.count})()",1,[=](QVariant value){
            if(!d||d->wasCanceled())return;
            if(value.toString().startsWith("wait")){d->setLabelText(value.toString().mid(4)+" mensajes");timer->start(300);return;}
            d->hide();
            if(!value.toInt()||!view){cleanup();note("No se encontraron mensajes accesibles.");return;}
            d->deleteLater();
            reviewChat(view,id,key);
        });
    });
    view->page()->runJavaScript("("+txt("conversation.js")+")('"+key+"')",1);
    timer->start(280);
}
