// Included in App. Preview changes do not write preferences.
Obj scheme;
Str shade(Str key) const {return scheme["colors"].toObject()[key].toString();}
Str styled(Str text) const {
    auto c=scheme["colors"].toObject();
    for(auto i=c.begin();i!=c.end();++i)text.replace("@"+i.key(),i.value().toString());
    return text;
}
void applyLook(Str theme,Str accent,bool update=true){
    scheme=QJsonObject::fromVariantMap(mdEngine.evaluate(txt("theme.js")).call({theme,accent}).toVariant().toMap());
    auto pal=QApplication::palette();
    QMap<QPalette::ColorRole,Str> roles={{QPalette::Window,"bg"},{QPalette::WindowText,"fg"},{QPalette::Base,"base"},{QPalette::AlternateBase,"panel"},{QPalette::Button,"panel"},{QPalette::ButtonText,"fg"},{QPalette::Text,"fg"},{QPalette::PlaceholderText,"muted"},{QPalette::Highlight,"accent"},{QPalette::HighlightedText,"ink"},{QPalette::Link,"link"},{QPalette::ToolTipBase,"panel"},{QPalette::ToolTipText,"fg"}};
    for(auto i=roles.begin();i!=roles.end();++i)pal.setColor(i.key(),QColor(shade(i.value())));
    qApp->setPalette(pal);
    qApp->setStyleSheet(styled(txt("style.qss")));
    md=mdEngine.evaluate(styled(txt("chat.js")));
    if(!update)return;
    syncSidebar();
    for(auto b:findChildren<QPushButton*>())if(b->property("breeze").isValid())breeze(b,b->property("breeze").toString());
    if(log){
        auto scroll=log->verticalScrollBar();int y=scroll->value();bool end=y+30>=scroll->maximum();
        redraw();if(!end)scroll->setValue(y);
    }
}
void appearance(){
    Popup d(this,"Apariencia",460);
    auto theme=new QComboBox;
    for(auto v:scheme["names"].toArray())theme->addItem(v.toString());
    theme->setCurrentText(scheme["name"].toString());
    d.form->addRow("Tema",theme);
    auto colors=row(8);d.l->addWidget(label("Color de acento"));d.l->addLayout(colors);
    auto line=row();auto hex=field(shade("accent"));hex->setClearButtonEnabled(false);hex->setMaxLength(7);
    hex->setAccessibleName("Color hexadecimal");
    Str custom=pref("accent");
    auto preview=[&](Str c){
        custom=c;applyLook(theme->currentText(),custom);
        hex->setText(shade("accent"));
    };
    connect(theme,&QComboBox::currentTextChanged,&d,[&]{preview(custom);});
    for(auto v:scheme["swatches"].toArray()){
        Str c=v.toString();auto b=btn("",[=]{preview(c);});
        b->setFixedSize(32,32);b->setToolTip(c);b->setAccessibleName(c);
        b->setStyleSheet("QPushButton{background:"+c+";border:2px solid transparent;border-radius:16px;padding:0;min-height:28px;max-height:28px;}QPushButton:hover,QPushButton:focus{border-color:palette(window-text);}");
        colors->addWidget(b);
    }
    colors->addStretch();
    auto commitHex=[&]{auto c=hex->text();if(c==shade("accent"))return;if(QRegularExpression("^#[0-9a-fA-F]{6}$").match(c).hasMatch())preview(c);else hex->setText(shade("accent"));};
    connect(hex,&QLineEdit::editingFinished,&d,commitHex);
    line->addWidget(hex,1);
    line->addWidget(btn("Elegir color…",[&]{
        auto c=QColorDialog::getColor(QColor(shade("accent")),&d,"Acento",QColorDialog::DontUseNativeDialog);
        if(c.isValid())preview(c.name());
    }));
    line->addWidget(btn("Usar el del tema",[&]{preview("");}));
    d.l->addLayout(line);
    auto sample=new QFrame;sample->setObjectName("sample");auto sl=col(sample,14,5);
    auto title=label("DOC.AI   ·   Vista previa");title->setObjectName("sampleName");sl->addWidget(title);
    sl->addWidget(label("Las páginas web conservan su propio tema."));d.l->addWidget(sample);
    if(d.go("Guardar")){if(hex->text()!=shade("accent"))commitHex();put("theme",theme->currentText());put("accent",custom);}
    else applyLook(pref("theme"),pref("accent"));
}
