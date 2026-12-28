static QByteArray member(unzFile z,Str key,int limit){
    if(unzLocateFile(z,key.toUtf8(),1)!=UNZ_OK)return {};
    unz_file_info64 inf{};
    if(unzGetCurrentFileInfo64(z,&inf,nullptr,0,nullptr,0,nullptr,0)!=0||inf.uncompressed_size>quint64(limit)||unzOpenCurrentFile(z))throw 1;
    QByteArray bytes;char buf[32768];int n;
    while((n=unzReadCurrentFile(z,buf,sizeof buf))>0){
        if(bytes.size()+n>limit)throw 1;
        bytes.append(buf,n);
    }
    if(unzCloseCurrentFile(z)||n<0)throw 1;
    return bytes;
}
static QByteArray portrait(QByteArray raw){
    if(raw.isEmpty())return {};
    QBuffer b(&raw);b.open(QIODevice::ReadOnly);QImageReader im(&b);
    auto sz=im.size();if(!sz.isValid()||sz.width()>4096||sz.height()>4096)throw 1;
    if(sz.width()>400||sz.height()>400)im.setScaledSize(sz.scaled(400,400,Qt::KeepAspectRatio));
    auto pic=im.read();if(pic.isNull())throw 1;
    QByteArray bytes;QBuffer out(&bytes);out.open(QIODevice::WriteOnly);
    if(!pic.save(&out,"JPG",90))throw 1;
    return bytes;
}
static Arr readBackup(Str path){
    if(QFileInfo(path).size()>256LL*1024*1024)throw 1;
    if(!path.endsWith(".zip",Qt::CaseInsensitive)){
        if(QFileInfo(path).size()>32*1024*1024)throw 1;
        Arr list;
        auto root=QJsonDocument::fromJson(read(path)).object();
        if(root["spec"]=="chara_card_v2") {
            auto d=root["data"].toObject(),ext=d["extensions"].toObject();
            return Arr{Obj{{"name",d["name"]},{"persona",d["personality"]},{"rules",d["system_prompt"]},{"description",d["description"]},{"scenario",d["scenario"]},{"examples",d["mes_example"]},{"greeting",d["first_mes"]},{"memory",ext["docai_memory"]},{"photo",ext["docai_photo"]}}};
        }
        for(auto v:root["agents"].toArray()){
            auto a=v.toObject();
            if(a.contains("data")){a=parse(a["data"].toString());a.remove("photo");}
            a.remove("userProfile");list.append(a);
        }
        return list;
    }
    unzFile z=unzOpen64(QFile::encodeName(path).constData());if(!z)throw 1;
    auto guard=qScopeGuard([&]{unzClose(z);});
    auto manifest=QJsonDocument::fromJson(member(z,"manifest.json",65536)).object();
    if(manifest["format"]!="chatterui-backup"||manifest["version"].toInt()!=1)throw 1;
    QTemporaryDir tmp;if(!tmp.isValid())throw 1;
    auto file=tmp.filePath("db.sqlite");auto bytes=member(z,"database.sqlite",128<<20);
    if(!bytes.startsWith("SQLite format 3")||!save(file,bytes))throw 1;
    bytes.clear();
    auto key=uid();auto cleanup=qScopeGuard([&]{QSqlDatabase::removeDatabase(key);});
    auto db=QSqlDatabase::addDatabase("QSQLITE",key);db.setConnectOptions("QSQLITE_OPEN_READONLY");db.setDatabaseName(file);
    if(!db.open())throw 1;
    QSqlQuery q(db);q.exec("PRAGMA trusted_schema=OFF");
    if(!q.exec("SELECT sql FROM sqlite_master WHERE name='characters' AND type='table'")||!q.next()||!q.value(0).toString().startsWith("CREATE TABLE",Qt::CaseInsensitive))throw 1;
    if(!q.exec("SELECT name,personality,system_prompt,description,scenario,mes_example,first_mes,type,image_id,post_history_instructions FROM characters WHERE type in ('character','user') ORDER BY id LIMIT 101"))throw 1;
    Arr list;int budget=12<<20;
    while(q.next()){
        if(list.size()>=100)throw 1;
        Obj a;int i=0;
        for(Str k:QStringList{"name","persona","rules","description","scenario","examples","greeting"}){
            auto s=q.value(i++).toString();if(s.size()>60000)throw 1;a[k]=s;
        }
        if(!q.value(9).toString().isEmpty())a["rules"]=a["rules"].toString()+"\n"+q.value(9).toString();
        a["userProfile"]=q.value(7)=="user";
        auto pic=member(z,"characters/"+Str::number(q.value(8).toLongLong())+".png",qMin(budget,4<<20));
        budget-=pic.size();a["photo"]=Str::fromLatin1(portrait(pic).toBase64());list.append(a);
    }
    return list;
}
void cardPicker(){
    auto file=QFileDialog::getOpenFileName(this,"Importar agentes",{},"ChatterUI y DOC.AI (*.zip *.json *.docai)");
    if(file.isEmpty())return;
    QStringList files;
    try{
        auto cards=readBackup(file);if(cards.isEmpty()||cards.size()>100)throw 1;
        Popup d(this,"Importar agentes",570);
        d.l->addWidget(label("Revisa las fichas. El perfil seleccionado sustituye tu nombre y foto."));
        QVBoxLayout *layout;auto scroll=scroller(layout,5);scroll->setMinimumHeight(265);d.l->addWidget(scroll);
        QSet<Str> existing;auto q=sql("select data from agents");while(q.next())existing.insert(parse(q.value(0).toString())["name"].toString().toCaseFolded());
        auto seen=existing;QList<QCheckBox*> boxes;QList<QByteArray> pics;
        for(auto v:cards){
            auto a=v.toObject();Str name=a["name"].toString().trimmed();if(name.isEmpty()||name.size()>256)throw 1;
            bool user=a["userProfile"].toBool(),dup=seen.contains(name.toCaseFolded());if(!user)seen.insert(name.toCaseFolded());
            auto b=new QCheckBox((user?"Perfil · ":"")+name+(!user&&dup?" · Repetido":""));
            b->setChecked(!user&&!dup);boxes<<b;
            auto pic=portrait(QByteArray::fromBase64(a["photo"].toString().toLatin1()));pics<<pic;
            if(!pic.isEmpty()){QPixmap image;image.loadFromData(pic);b->setIcon(QIcon(image));b->setIconSize({36,36});}
            auto h=row();h->addWidget(b,1);layout->addLayout(h);
            if(!user)h->addWidget(btn("Revisar",[&,a,name]{
                Popup info(&d,name,530);auto text=new QPlainTextEdit(personality(a)+"\n"+a["memory"].toString()+"\n"+a["greeting"].toString());
                text->setReadOnly(true);info.l->addWidget(text);info.go("Volver");
            }));
        }
        auto model=field("","Modelo opcional");d.l->addWidget(model);
        d.l->addWidget(btn("Elegir modelo común",[&]{model->setText(QFileDialog::getOpenFileName(&d,"Modelo",{},"GGUF (*.gguf)"));}));
        if(!d.go("Importar selección"))return;
        int profiles=0,count=0;
        for(int i=0;i<boxes.size();++i)if(boxes[i]->isChecked()&&cards[i].toObject()["userProfile"].toBool())++profiles;
        if(profiles>1){warn("Selecciona un único perfil.");return;}
        if(!QSqlDatabase::database().transaction())throw 1;
        try{
            for(int i=0;i<boxes.size();++i)if(boxes[i]->isChecked()){
                auto a=cards[i].toObject();auto id=uid();Str name=a["name"].toString().trimmed(),pic;
                if(!pics[i].isEmpty()){pic=dir+"/"+id+".jpg";if(!save(pic,pics[i]))throw 1;files<<pic;}
                if(a["userProfile"].toBool()){put("user",name);put("photo",pic);continue;}
                Str n=name;int j=2;while(existing.contains(n.toCaseFolded()))n=name+" ("+Str::number(j++)+")";
                existing.insert(n.toCaseFolded());Obj card{{"name",n},{"photo",pic},{"model",model->text()},{"temp",.5}};
                for(Str k:cardFields())card[k]=a[k].toString();
                putAgent(id,card);count++;
            }
            if(!QSqlDatabase::database().commit())throw 1;
        }catch(...){QSqlDatabase::database().rollback();throw;}
        nav();note(Str("Agentes importados · %1").arg(count)+(profiles?" · Perfil actualizado":""));
    }catch(...){for(auto p:files)QFile::remove(p);warn("No se pudo importar. Comprueba el formato, las fotos y el tamaño.");}
}
static QStringList cardFields(){return {"persona","rules","description","scenario","examples","greeting","memory"};}
static Str personality(Obj a){
    QStringList parts;for(Str key:QStringList{"persona","rules","description","scenario","examples"})if(!a[key].toString().isEmpty())parts<<a[key].toString();
    return parts.join("\n");
}
void exportCards(){

    Arr list;auto q=sql("select data from agents");
    try{while(q.next()){
        auto a=parse(q.value(0).toString());Obj o{{"name",a["name"]}};
        for(auto k:cardFields())o[k]=a[k].toString();
        auto f=a["photo"].toString();if(!f.isEmpty()&&QFileInfo(f).size()<=4<<20)o["photo"]=Str::fromLatin1(portrait(read(f)).toBase64());
        list.append(o);
    }
    Popup dlg(this,"Exportar con memoria y foto",440);
    auto pick=new QComboBox;pick->addItem("Todos · colección de escritorio");
    for(auto v:list)pick->addItem(v.toObject()["name"].toString()+" · Android y escritorio");
    dlg.form->addRow(pick);dlg.form->addRow(btn("Continuar",[&]{dlg.accept();}));
    if(!dlg.exec())return;
    int i=pick->currentIndex();
    Obj root{{"agents",list},{"format","DOC.AI-agents"}};
    if(i>0){
        auto a=list.at(i-1).toObject();
        Obj d{{"name",a["name"]},{"personality",a["persona"]},{"description",a["description"]},{"system_prompt",a["rules"]},{"scenario",a["scenario"]},{"mes_example",a["examples"]},{"first_mes",a["greeting"]},{"extensions",Obj{{"docai_photo",a["photo"].toString()},{"docai_memory",a["memory"]}}}};
        root=Obj{{"spec","chara_card_v2"},{"spec_version","2.0"},{"data",d}};
    }
    auto path=QFileDialog::getSaveFileName(this,"Exportar fichas con memoria y fotos",i?"Agente.json":"Agentes.json","JSON (*.json)");if(path.isEmpty())return;
    if(!save(path,QJsonDocument(root).toJson()))throw 1;
    note("Fichas exportadas");}catch(...){warn("Error al exportar las fichas.");}
}
