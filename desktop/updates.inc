    Obj available;
    QPointer<QLabel> updateMessage;
    QPointer<QTextBrowser> updateNotes;
    QPointer<QPushButton> updateButton;
    QPushButton *updateBanner=nullptr;
    bool updating=false;
    Obj buildInfo(){return parse(txt("build.json"));}
    void updateStatus(Str text){
        if(updateMessage)updateMessage->setText(text);
        if(updateBanner&&updateBanner->isVisible())updateBanner->setText(text);
    }
    void showRelease(){
        if(available.isEmpty())return;
        auto v=available["version"].toString();
        auto when=QLocale(QLocale::Spanish).toString(QDate::fromString(available["date"].toString(),Qt::ISODate),"d 'de' MMMM 'de' yyyy");
        auto text="Versión "+v+" disponible";
        if(updateBanner){updateBanner->setText(text+" · Actualizar y reiniciar");updateBanner->show();}
        if(updateMessage)updateMessage->setText(text+" · "+when+" · "+Str::number(available["size"].toDouble()/1048576,'f',1)+" MB");
        if(updateButton)updateButton->show();
        if(updateNotes){
            auto notes=available["notes"].toString();
            notes.replace(QRegularExpression(R"(!\[[^\]]*\]\([^)]*\))"),"[imagen]");
            updateNotes->setOpenLinks(false);
            updateNotes->document()->setMarkdown(notes,QTextDocument::MarkdownNoHTML);
            updateNotes->show();
        }
    }
    void checkUpdates(bool manual,bool install=false){
        auto info=buildInfo();
        if(!info["compilacion"].toInt()){if(manual)updateStatus("Compilación local sin actualizaciones.");return;}
        if(updating)return;
        auto now=QDateTime::currentSecsSinceEpoch();
        if(!manual&&(pref("autoUpdates","1")!="1"||now-pref("updateAt","0").toLongLong()<21600))return;
        auto path=qEnvironmentVariable("APPIMAGE");
        Str kind=path.isEmpty()?"linux":"linux-appimage";
        if(path.isEmpty())path=qEnvironmentVariable("DOC_NATIVE");
        if(install&&(path.isEmpty()||busy||loading||!transfers.isEmpty())){warn("Espera a que terminen las tareas y descargas o usa el paquete instalado.");return;}
        if(install&&!confirm("¿Actualizar a "+available["version"].toString()+" y reiniciar?"))return;
        updating=true;
        if(install)setEnabled(false);
        if(!install)put("updateAt",Str::number(now));
        if(manual)updateStatus(install?"Descargando…":"Buscando actualizaciones…");
        auto proc=new QProcess(this);
        QStringList args{"-I",bin+"/updates.py",install?"install":"check",info["version"].toString(),kind};
        if(install)args<<available["version"].toString()<<path<<Str::number(QCoreApplication::applicationPid());
        connect(proc,&QProcess::readyReadStandardOutput,this,[=]{
            while(proc->canReadLine()){
                auto line=parse(Str::fromUtf8(proc->readLine()));
                if(line.contains("progress")){updateStatus(line["progress"].toString());continue;}
                proc->setProperty("result",true);
                if(line.contains("error")){
                    if(manual){updateStatus(line["error"].toString());if(install)warn(line["error"].toString());}
                }else if(line.contains("restart")){updateStatus("Reiniciando…");if(close())qApp->quit();}
                else{
                    available=line;
                    if(!line.isEmpty())showRelease();
                    else if(manual)updateStatus("Tienes la última versión ("+info["version"].toString()+").");
                }
            }
        });
        auto finished=[=]{if(install)setEnabled(true);updating=false;if(manual&&!proc->property("result").toBool())updateStatus("No se pudo ejecutar el actualizador. Comprueba Python 3.");proc->deleteLater();};
        connect(proc,&QProcess::finished,this,finished);
        connect(proc,&QProcess::errorOccurred,this,[=](QProcess::ProcessError e){if(e==QProcess::FailedToStart)finished();});
        proc->start("/usr/bin/python3",args);
    }
    void updatesPage(QFormLayout *f){
        f->addRow(label(buildInfo()["descripcion"].toString()));
        auto automatic=new QCheckBox("Buscar automáticamente cada 6 horas");
        automatic->setChecked(pref("autoUpdates","1")=="1");
        automatic->setEnabled(buildInfo()["compilacion"].toInt()!=0);
        connect(automatic,&QCheckBox::toggled,this,[](bool on){put("autoUpdates",on?"1":"0");});
        f->addRow(automatic);
        updateMessage=label("");updateMessage->setTextFormat(Qt::PlainText);updateMessage->setWordWrap(true);f->addRow(updateMessage);
        updateNotes=new QTextBrowser;updateNotes->hide();f->addRow(updateNotes);
        updateButton=btn("Actualizar y reiniciar",[this]{checkUpdates(true,true);});updateButton->hide();f->addRow(updateButton);
        f->addRow(btn("Buscar actualizaciones",[this]{checkUpdates(true);}));
        f->addRow(btn("Ver las versiones en GitHub",[]{QDesktopServices::openUrl(QUrl("https://github.com/daviddoc/DOCAI/releases"));}));
        showRelease();
    }
