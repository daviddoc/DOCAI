    Str profileKey(Str path) {
        QFileInfo f(path);
        auto id=f.absoluteFilePath()+"|"+Str::number(f.size())+"|"+Str::number(f.lastModified().toMSecsSinceEpoch());
        return "cpu:"+Str::fromLatin1(QCryptographicHash::hash(id.toUtf8(),QCryptographicHash::Sha256).toHex());
    }
    void optimize(Str path) {
        if(busy||loading){warn("Espera a que termine el trabajo actual.");return;}
        if(!QFileInfo(path).isFile()){warn("Elige primero un modelo GGUF.");return;}
        Str key=profileKey(path);
        QMessageBox choose(QMessageBox::Question,"Optimizar CPU",QFileInfo(path).fileName()+
            "\nPrueba local de hilos y lotes. Se liberará el modelo actual. Solo se aplica en CPU sin MTP.",QMessageBox::Cancel,this);
        auto run=choose.addButton("Medir",QMessageBox::AcceptRole);
        if(!pref(key).isEmpty()){
            auto old=parse(pref(key));
            choose.setInformativeText(Str("Perfil guardado · %1 hilos · lote %2").arg(old["threads"].toInt()).arg(old["batch"].toInt()));
            choose.addButton("Quitar perfil",QMessageBox::DestructiveRole);
        }
        choose.exec();
        auto clicked=choose.clickedButton();
        if(!clicked||clicked==choose.button(QMessageBox::Cancel))return;
        if(clicked!=run){put(key,"");note("Perfil eliminado");return;}
        stop();
        auto jobs=mdEngine.evaluate(txt("cpu.js")).call({qMax(1,QThread::idealThreadCount())}).toVariant().toList();
        if(jobs.isEmpty())return;
        QProgressDialog progress("Calentando el modelo…","Cancelar",0,jobs.size(),this);
        connect(&progress,&QProgressDialog::canceled,&progress,&QDialog::reject);
        progress.setWindowTitle("Optimizar CPU");progress.setMinimumDuration(0);progress.setAutoClose(false);
        QProcess p;QElapsedTimer timer;int i=0,first=-1;double best=1e30;Obj result;
        p.setStandardErrorFile(QProcess::nullDevice());
        auto next=[&]{
            auto req=Obj::fromVariantMap(jobs[i].toMap());req["path"]=path;
            if(i)progress.setLabelText(Str("Prueba %1 de %2 · %3 hilos · lote %4").arg(i).arg(jobs.size()-1).arg(req["threads"].toInt()).arg(req["batch"].toInt()));
            progress.setValue(i);first=-1;timer.start();
            p.write(QJsonDocument(req).toJson(QJsonDocument::Compact)+"\n");
        };
        connect(&p,&QProcess::started,&progress,next);
        connect(&p,&QProcess::errorOccurred,&progress,[&]{progress.reject();});
        connect(&p,&QProcess::readyReadStandardOutput,&progress,[&]{
            while(p.canReadLine()&&i<jobs.size()){
                auto msg=QJsonDocument::fromJson(p.readLine()).object();
                if(msg.contains("hex")&&first<0)first=timer.elapsed();
                if(!msg.contains("code"))continue;
                int n=msg["code"].toInt();
                if(i&&first>=0&&n>=4){
                    double score=first+16.*(timer.elapsed()-first)/(n-1);
                    if(score<best){
                        best=score;auto job=jobs[i].toMap();
                        result=Obj{{"threads",job["threads"].toInt()},{"batch",job["batch"].toInt()}};
                    }
                }
                if(n<0){progress.reject();return;}
                if(++i==jobs.size()){progress.accept();return;}
                next();
            }
        });
        QTimer::singleShot(0,&progress,[&]{p.start(bin+"/docai-engine",QStringList{});});
        bool ok=progress.exec()==QDialog::Accepted;
        p.disconnect();p.kill();p.waitForFinished(2000);
        if(!ok||result.isEmpty()){note("Medición interrumpida o sin resultados válidos");return;}
        if(confirm(Str("Mejor perfil medido · %1 hilos · lote %2\nTiempo estimado para 16 tokens: %3 s\n¿Guardarlo para este modelo?").arg(result["threads"].toInt()).arg(result["batch"].toInt()).arg(best/1000.,0,'f',2)))
            put(key,Str::fromUtf8(QJsonDocument(result).toJson(QJsonDocument::Compact)));
    }
