// Solo rutas dentro del paquete. Las sesiones web siguen en el perfil del sistema.
Str portableRoot, linuxProfile;
Str resolvePath(Str path) {
    if (!path.startsWith("@docai/") || portableRoot.isEmpty()) return path;
    auto rel=QDir::cleanPath(path.mid(7));
    if (!rel.startsWith("Modelos/") && !rel.startsWith("Datos/avatars/")) return {};
    return portableRoot+"/"+rel;
}
Str storePath(Str path, bool photo=false) {
    if (portableRoot.isEmpty() || !QDir::isAbsolutePath(path)) return path;
    if (photo && !path.startsWith(dir+"/avatars/") && QFileInfo(path).size()<=4*1024*1024) {
        auto bytes=read(path);
        if (!QImage::fromData(bytes).isNull()) {
            auto name=QCryptographicHash::hash(bytes,QCryptographicHash::Sha256).toHex();
            Str file=dir+"/avatars/"+Str::fromLatin1(name);
            QDir().mkpath(dir+"/avatars");
            if (QFile::exists(file)||save(file,bytes)) path=file;
        }
    }
    auto rel=QDir(portableRoot).relativeFilePath(path);
    return rel.startsWith("Modelos/")||rel.startsWith("Datos/avatars/")?"@docai/"+rel:path;
}
QStringList sessionList(Str key) {
    auto raw=pref(key+"Json");
    if (raw.isEmpty()) return QSettings(dir+"/session.ini",QSettings::IniFormat).value(key).toStringList();
    QStringList out;
    for (auto v:QJsonDocument::fromJson(raw.toUtf8()).array()) out<<v.toString();
    return out;
}
void storeList(Str key,QStringList items) {
    put(key+"Json",Str::fromUtf8(QJsonDocument(Arr::fromStringList(items)).toJson(QJsonDocument::Compact)));
}
void selectDataDir() {
    linuxProfile=dir;
    auto path=qEnvironmentVariable("APPIMAGE");
    if(path.isEmpty())path=qEnvironmentVariable("DOC_NATIVE");
    if(path.isEmpty()||!qApp->arguments().filter("--test-").isEmpty())return;
    auto root=QFileInfo(path).absolutePath();
    if(!QDir().mkpath(root+"/Datos")||!QFileInfo(root+"/Datos").isWritable()){
        if(QFile::exists(root+"/Datos/desktop.sqlite")||QFile::exists(root+"/Datos/docai.json")){
            QMessageBox::critical(nullptr,"DOC.AI","Perfil portátil sin escritura. Mueve la carpeta completa a una ubicación con permisos.");exit(1);
        }
        if(QMessageBox::question(nullptr,"DOC.AI","Carpeta sin escritura. ¿Usar el perfil de Linux de este equipo?")!=QMessageBox::Yes)exit(1);
        return;
    }
    portableRoot=root;
    dir=root+"/Datos";
    QDir().mkpath(root+"/Modelos");
}
bool migrateProfile() {
    if(portableRoot.isEmpty()||QFile::exists(dir+"/desktop.sqlite"))return true;
    QStringList args{"-I",bin+"/portable.py",dir};
    if(QFile::exists(linuxProfile+"/desktop.sqlite") &&
       QMessageBox::question(nullptr,"Perfil portátil","¿Copiar el perfil de Linux a "+dir+"? Incluye chats y agentes. Se conservará el original. Si eliges No, se usará solo el perfil de la carpeta.")==QMessageBox::Yes)
        args<<linuxProfile;
    if(args.size()==3&&!QFile::exists(dir+"/docai.json"))return true;
    if(QProcess::execute("/usr/bin/python3",args)!=0){
        QMessageBox::critical(nullptr,"DOC.AI","No se pudo migrar el perfil. Comprueba Python 3, los permisos y el espacio disponible. Se conservan los originales.");
        return false;
    }
    if(args.size()==4){
        QSettings old(linuxProfile+"/session.ini",QSettings::IniFormat);
        QSettings dest(dir+"/session.ini",QSettings::IniFormat);
        for(auto k:{"tabs","layout","sidebarCollapsed"})if(old.contains(k))dest.setValue(k,old.value(k));
    }
    return true;
}
