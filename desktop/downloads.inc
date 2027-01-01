    static bool opaqueFile(Str n){
        return QRegularExpression("(?i)^(content|file|archivo|download|audio|blob|attachment|unnamed|unknown|descarga|[0-9a-f-]{16,}|[0-9]{10,}|(?=[a-z0-9_-]*[0-9])[a-z0-9_-]{24,})$").match(QFileInfo(n).completeBaseName()).hasMatch();
    }
    static bool weakFile(Str n){
        auto ext=QFileInfo(n).suffix().toLower();
        return ext.isEmpty()||ext=="bin"||ext=="dat"||(ext=="txt"&&opaqueFile(n));
    }
    static Str suggestFile(Str name,QUrl url,Str mime){
        name=QFileInfo(name).fileName();
        QUrlQuery q(url);
        for(auto key:{"filename","file_name","name","download","file","title","path"}){
            auto v=key==Str("path")?url.fileName(QUrl::FullyDecoded):q.queryItemValue(key,QUrl::FullyDecoded);
            v=QFileInfo(v).fileName().trimmed();
            if(weakFile(name)&&!weakFile(v)&&QRegularExpression("(?i)^[^/\\\\:<>|?*\\p{C}]{1,190}\\.([a-z0-9]{1,12})$").match(v).hasMatch())name=v;
        }
        if(weakFile(name)){
            Str ext=mime=="application/vnd.android.package-archive"?"apk":QStringList{"audio/wav","audio/x-wav","audio/wave","audio/vnd.wave"}.contains(mime)?"wav":"";
            if(!ext.isEmpty())return (opaqueFile(name)||name.isEmpty()?(ext=="wav"?Str("Audio"):Str("Aplicación")):QFileInfo(name).completeBaseName())+"."+ext;
        }
        return name.isEmpty()?Str("archivo.bin"):name;
    }
    static Str identifyFile(Str path){
        QFile f(path);if(!f.open(QIODevice::ReadOnly))return {};
        auto h=f.read(12);f.close();
        if((h.startsWith("RIFF")||h.startsWith("RF64")||h.startsWith("RIFX")||h.startsWith("BW64"))&&h.mid(8,4)=="WAVE")return "wav";
        if(h.startsWith("PK\003\004")||h.startsWith("PK\005\006")){
            unzFile zip=unzOpen64(QFile::encodeName(path).constData());
            if(!zip)return {};
            char b[4];bool apk=false;
            if(unzLocateFile(zip,"AndroidManifest.xml",1)==UNZ_OK&&unzOpenCurrentFile(zip)==UNZ_OK){
                apk=unzReadCurrentFile(zip,b,4)==4&&QByteArray(b,4)==QByteArray::fromHex("03000800");
                unzCloseCurrentFile(zip);
            }
            unzClose(zip);return apk?"apk":"zip";
        }
        return {};
    }
    static Str checkedFile(Str path,bool automatic){
        QFileInfo info(path);auto n=info.fileName(),suffix=info.suffix().toLower();
        if(!weakFile(n)&&suffix!="zip"&&suffix!="apk"&&suffix!="wav")return path;
        auto ext=identifyFile(path);
        if((suffix=="apk"||suffix=="wav")&&ext!=suffix&&(!automatic||ext.isEmpty()||ext=="zip"))ext="part";
        if(ext=="apk"&&suffix=="zip"&&!opaqueFile(n))return path;
        if(ext.isEmpty()||(!automatic&&ext!="part")||ext==suffix)return path;
        auto base=opaqueFile(n)?(ext=="wav"?Str("Audio"):ext=="apk"?Str("Aplicación"):Str("Archivo")):info.completeBaseName();
        for(int i=0;i<1000;i++){
            auto to=info.dir().filePath(base+(i?Str(" (%1)").arg(i):Str())+"."+ext);
            if(to==path)return path;
            if(QFileInfo::exists(to))continue;
            return QFile::rename(path,to)?to:path;
        }
        return path;
    }
    QMap<QWebEngineDownloadRequest*,Str> transfers;
    QStringList recentFiles(){return QSettings(dir+"/session.ini",QSettings::IniFormat).value("recentFiles").toStringList();}
    void recordFile(Str line){
        auto list=recentFiles();list.prepend(line);
        QSettings(dir+"/session.ini",QSettings::IniFormat).setValue("recentFiles",list.mid(0,30));
        note(line);
    }
    void downloads(){
        QDialog d(this);d.setWindowTitle("Descargas");d.resize(520,360);
        auto l=col(&d,12);auto items=new QListWidget;l->addWidget(items);
        auto update=[=]{
            auto idx=items->currentRow();items->clear();
            for(auto r:transfers.keys())items->addItem(transfers[r]+" · "+Str::number(r->receivedBytes()/1048576.,'f',1)+" MiB");
            items->addItems(recentFiles());items->setCurrentRow(qMax(0,idx));
        };
        auto h=row();l->addLayout(h);
        h->addWidget(btn("Cancelar activa",[=]{auto i=items->currentRow();if(i>=0&&i<transfers.size())transfers.keys()[i]->cancel();}));
        h->addWidget(btn("Borrar historial",[=]{QSettings(dir+"/session.ini",QSettings::IniFormat).remove("recentFiles");update();}));
        h->addWidget(btn("Cerrar",[&]{d.accept();}));
        QTimer timer;connect(&timer,&QTimer::timeout,&d,update);timer.start(500);update();d.exec();
    }
    void download(QWebEngineDownloadRequest *d){
        auto view=d->page()?QWebEngineView::forPage(d->page()):nullptr;
        QPointer<QWidget> parent=view?view->window():this;
        QPointer<QLabel> status=parent&&parent!=this?parent->findChild<QLabel*>("transferStatus"):nullptr;
        if(status){
            status->show();status->setText("Preparando descarga…");
            connect(d,&QWebEngineDownloadRequest::receivedBytesChanged,status,[d,status]{
                status->setText("Descargando · "+QLocale().formattedDataSize(d->receivedBytes())+
                    (d->totalBytes()>0?" de "+QLocale().formattedDataSize(d->totalBytes()):Str()));
            });
        }
        auto report=[=](Str text){if(status)status->setText(text);recordFile(text);};
        auto temp=QSharedPointer<QTemporaryDir>::create();
        if(!temp->isValid()){d->cancel();report("No se pudo crear el directorio temporal.");return;}
        auto name=suggestFile(d->downloadFileName(),d->url(),d->mimeType());
        name.replace(QRegularExpression("[\\\\/:*?\"<>|\\p{C}]"),"_");
        const bool zip=artifactUrl(d->url())||name.endsWith(".zip",Qt::CaseInsensitive)||d->mimeType()=="application/zip";
        Str origin=d->url().host();if(origin.isEmpty())origin="Archivo web";
        d->setDownloadDirectory(temp->path());d->setDownloadFileName("payload");
        transfers[d]=name;note("Descargando · "+name+" · Ctrl+J");
        connect(d,&QObject::destroyed,this,[=]{transfers.remove(d);});
        connect(d,&QWebEngineDownloadRequest::stateChanged,this,[=](auto st){
            if(st==QWebEngineDownloadRequest::DownloadCancelled||st==QWebEngineDownloadRequest::DownloadInterrupted){
                temp->remove();
                transfers.remove(d);report(origin+" · "+(st==QWebEngineDownloadRequest::DownloadCancelled?"Cancelada":d->interruptReasonString()));return;
            }
            if(st!=QWebEngineDownloadRequest::DownloadCompleted)return;
            transfers.remove(d);
            auto total=d->totalBytes();
            QTimer::singleShot(0,this,[=]{
                auto cleanup=qScopeGuard([&]{temp->remove();});
                Str src=temp->filePath("payload");
                QFile input(src);
                if(!input.open(QIODevice::ReadOnly)||input.size()<=0||(total>0&&input.size()!=total)){report("Archivo vacío o incompleto · "+name);return;}
                auto ext=identifyFile(src),suffix=QFileInfo(name).suffix().toLower();
                if(zip&&ext!="zip"&&ext!="apk"){
                    report("ZIP no válido · Comprueba la sesión, los permisos o la caducidad del enlace.");return;
                }
                if((suffix=="apk"||suffix=="wav")&&ext!=suffix){report("Formato incorrecto · "+name);return;}
                if(status)status->setText("Descarga recibida · Elige dónde guardar");
                Str proposal=name;
                if(weakFile(name)){
                    auto bytes=input.peek(16384);auto text=Str::fromUtf8(bytes).trimmed();
                    if(ext.isEmpty())ext=QMimeDatabase().mimeTypeForData(bytes).preferredSuffix();
                    Str base=opaqueFile(name)?"Archivo":QFileInfo(name).completeBaseName();
                    if(QRegularExpression("(?i)^<(?:!doctype\\s+html|html)\\b").match(text).hasMatch()){
                        ext="html";
                        Str title=QRegularExpression("(?i)<title[^>]*>([^<]{1,140})</title>").match(text).captured(1).trimmed();
                        if(!title.isEmpty())base=title.replace(QRegularExpression("[\\\\/:*?\"<>|\\p{C}]"),"-");
                    }
                    if(!ext.isEmpty()&&ext!="bin")proposal=base+"."+ext;
                }
                while(true){
                    auto dest=QFileDialog::getSaveFileName(parent?parent.data():this,"Guardar · "+origin+" · "+QLocale().formattedDataSize(input.size()),QDir(QStandardPaths::writableLocation(QStandardPaths::DownloadLocation)).filePath(proposal));
                    if(dest.isEmpty()){report("Cancelada · "+name);return;}
                    if(dest.endsWith(".apk",Qt::CaseInsensitive)&&ext!="apk"){warn("No se reconoce un APK válido.");continue;}
                    QSaveFile out(dest);bool ok=input.seek(0)&&out.open(QIODevice::WriteOnly);
                    while(ok&&!input.atEnd()){
                        auto chunk=input.read(1048576);
                        ok=!chunk.isEmpty()&&out.write(chunk)==chunk.size();
                    }
                    if(ok&&out.size()==input.size()&&out.commit()){
                        report(origin+" · Guardado · "+QFileInfo(dest).fileName());finishedFile(dest);return;
                    }
                    if(!confirm("No se pudo guardar el archivo. ¿Probar otro destino?")){report("Error de escritura · "+name);return;}
                }
            });
        });
        d->accept();
    }
