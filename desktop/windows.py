import html
from portable import open_store, session_id
import os, sys, json, time, traceback, hashlib
from pathlib import Path

base = Path(__file__).resolve().parent
data = base.parent / "Datos"
data.mkdir(exist_ok=True)
sys.stderr = (data / "errores.log").open("a", encoding="utf8", buffering=1)
sys.stdout = sys.stderr
if os.name == "nt":
    qt = base / "PySide6"
    dirs = [os.add_dll_directory(str(d)) for d in (qt, base / "shiboken6")]
    os.environ.update(
        PATH=str(qt) + ";" + str(base / "shiboken6") + ";" + os.environ["PATH"],
        QT_PLUGIN_PATH=str(qt / "plugins"),
        QTWEBENGINEPROCESS_PATH=str(qt / "QtWebEngineProcess.exe"),
        QTWEBENGINE_RESOURCES_PATH=str(qt / "resources"),
        QTWEBENGINE_LOCALES_PATH=str(qt / "translations/qtwebengine_locales"),
    )
from PySide6.QtQml import QJSEngine, QJSValue
from PySide6.QtWidgets import *
from PySide6.QtCore import *
from PySide6.QtGui import QPainter, QColor, QPen, QIcon, QShortcut, QPixmap, QCursor, QDesktopServices, QTextCursor
from PySide6.QtWebEngineCore import (
    QWebEngineProfile,
    QWebEngineSettings,
    QWebEnginePage,
)
from PySide6.QtWebEngineWidgets import QWebEngineView


def unpack(callback):
    def decoded(raw):
        try:value=json.loads(raw)
        except (ValueError,TypeError):value=None
        callback(value)
    return decoded

def asset(n):
    return (base / "assets" / n).read_text("utf8")


REPO="GitHub · daviddoc"
sites = dict(
    x.rsplit(" ", 1)
    for x in asset("catalogo.txt").splitlines()
    if x.strip() and not x.startswith("#")
)


def box(l, vertical=False):
    w = QWidget()
    if not vertical:
        # A toolbar must never compete for the web view's vertical stretch.
        w.setSizePolicy(QSizePolicy.Expanding, QSizePolicy.Fixed)
    l.addWidget(w)
    layout = (QVBoxLayout if vertical else QHBoxLayout)(w)
    layout.setContentsMargins(0, 0, 0, 0)
    return layout


def breeze(b,name):
    b.setProperty("breeze",name)
    reader=QImageReader(str(base/"assets"/("breeze-"+name+".svg")))
    reader.setScaledSize(QSize(44,44))
    px=QPixmap.fromImage(reader.read())
    if not px.isNull():
        px.setDevicePixelRatio(2)
        painter=QPainter(px)
        painter.setCompositionMode(QPainter.CompositionMode_SourceIn)
        role=QPalette.HighlightedText if b.objectName()=="primary" else QPalette.Link if b.objectName()=="splitAction" else QPalette.WindowText
        painter.fillRect(px.rect(),QApplication.palette().color(role))
        painter.end()
        b.setIcon(QIcon(px));b.setIconSize(QSize(20,20))
    return b

def btn(l, title, f, style=""):
    b = QPushButton(title)
    b.setObjectName(style)
    b.clicked.connect(lambda: f())
    l.addWidget(b)
    return b


def saveas(name, s):
    p = QFileDialog.getSaveFileName(None, "Guardar", name)[0]
    if p:
        Path(p).write_bytes(s.encode("utf8"))


import base64,sqlite3,tempfile,zipfile,subprocess
from PySide6.QtGui import QImageReader, QPalette
from PySide6.QtWebEngineCore import QWebEngineDownloadRequest
FIELDS=("name","persona","rules","description","scenario","examples","greeting","memory","photo")
THREADS=max(1,min(8,((os.cpu_count() or 2)+1)//2))

def portrait(raw):
    if not raw:return ""
    if len(raw)>4194304:raise ValueError()
    buf=QBuffer();buf.setData(raw);buf.open(QIODevice.ReadOnly)
    reader=QImageReader(buf);size=reader.size()
    if not size.isValid() or max(size.width(),size.height())>4096:raise ValueError()
    if max(size.width(),size.height())>400:reader.setScaledSize(size.scaled(400,400,Qt.KeepAspectRatio))
    img=reader.read()
    out=QBuffer();out.open(QIODevice.WriteOnly)
    if img.isNull() or not img.save(out,"JPG",90):raise ValueError()
    return base64.b64encode(bytes(out.data())).decode()

def as_v2(a):
    return dict(spec="chara_card_v2",spec_version="2.0",data=dict(name=a["name"],personality=a["persona"],description=a["description"],system_prompt=a["rules"],scenario=a["scenario"],mes_example=a["examples"],first_mes=a["greeting"],extensions=dict(docai_photo=a["photo"],docai_memory=a["memory"])))

def read_cards(path):
    path=Path(path)
    if path.stat().st_size>256<<20:raise ValueError()
    cards=[]
    if path.suffix.lower()!=".zip":
        if path.stat().st_size>32<<20:raise ValueError()
        root=json.loads(path.read_text("utf8"))
        if root.get("spec")=="chara_card_v2":
            d=root["data"];ext=d.get("extensions",{})
            root={"agents":[dict(name=d["name"],persona=d.get("personality"),rules=d.get("system_prompt"),description=d.get("description"),scenario=d.get("scenario"),examples=d.get("mes_example"),greeting=d.get("first_mes"),memory=ext.get("docai_memory"),photo=ext.get("docai_photo"))]}
        for row in root["agents"]:
            if "data" in row:
                row=json.loads(row["data"]);row.pop("photo",None)
            a={k:str(row.get(k) or "") for k in FIELDS}
            a["photo"]=portrait(base64.b64decode(a["photo"]))
            cards.append(a)
    else:
        with zipfile.ZipFile(path) as z,tempfile.TemporaryDirectory() as work:
            def read(name,limit):
                if z.getinfo(name).file_size>limit:raise ValueError()
                return z.read(name)
            m=json.loads(read("manifest.json",65536))
            if m.get("format")!="chatterui-backup" or m.get("version")!=1:raise ValueError()
            file=Path(work)/"db.sqlite"
            file.write_bytes(read("database.sqlite",128<<20))
            db=sqlite3.connect(file.as_uri()+"?mode=ro&immutable=1",uri=True)
            try:
                db.execute("PRAGMA trusted_schema=OFF")
                if not db.execute("SELECT sql FROM sqlite_master WHERE type='table' AND name='characters'").fetchone()[0].upper().startswith("CREATE TABLE"):raise ValueError()
                budget=12<<20
                for row in db.execute("SELECT name,personality,system_prompt,description,scenario,mes_example,first_mes,type,image_id,post_history_instructions FROM characters WHERE type in ('character','user') ORDER BY id LIMIT 101"):
                    a={k:str(v or "") for k,v in zip(FIELDS,row[:7])}
                    if row[9]:a["rules"]+="\n"+row[9]
                    a["userProfile"]=row[7]=="user"
                    name=f"characters/{row[8]}.png"
                    if name in z.NameToInfo:
                        raw=read(name,min(4<<20,budget));budget-=len(raw);a["photo"]=portrait(raw)
                    cards.append(a)
            finally:db.close()
    if not 0<len(cards)<=100 or any(not a["name"].strip() or len(a["name"])>256 or any(len(a.get(k,""))>60000 for k in FIELDS[:-1]) for a in cards):raise ValueError()
    return cards

import re
from urllib.parse import parse_qs,unquote,urlsplit

def opaque_file(name):
    return bool(re.fullmatch(r"content|file|archivo|download|audio|blob|attachment|unnamed|unknown|descarga|[0-9a-f-]{16,}|[0-9]{10,}|(?=[a-z0-9_-]*[0-9])[a-z0-9_-]{24,}",Path(name).stem,re.I))

def weak_file(name):
    ext=Path(name).suffix.lower()
    return ext in {"",".bin",".dat"} or (ext==".txt" and opaque_file(name))

def suggest_file(name,url,mime):
    name=Path(name).name
    u=urlsplit(url)
    query=parse_qs(u.query)
    for value in [query.get(k,[""])[0] for k in ("filename","file_name","name","download","file","title")]+[unquote(u.path)]:
        v=Path(value.replace(chr(92),"/")).name.strip()
        if weak_file(name) and not weak_file(v) and re.fullmatch(r'[^/\\:<>|?*"\x00-\x1f\u202a-\u202e]{1,190}\.([a-z0-9]{1,12})',v,re.I):
            name=v
    if weak_file(name):
        ext=".apk" if mime=="application/vnd.android.package-archive" else ".wav" if mime in ("audio/wav","audio/x-wav","audio/vnd.wave","audio/wave") else ""
        if ext:return (("Audio" if ext==".wav" else "Aplicación") if opaque_file(name) or not name else Path(name).stem)+ext
    return name or "archivo.bin"

def identify_file(path):
    try:
        with path.open("rb") as f:h=f.read(12)
        if h[:4] in (b"RIFF",b"RF64",b"RIFX",b"BW64") and h[8:]==b"WAVE":return ".wav"
        if h.startswith((b"PK\x03\x04",b"PK\x05\x06")):
            with zipfile.ZipFile(path) as z:
                if "AndroidManifest.xml" in z.namelist():
                    with z.open("AndroidManifest.xml") as manifest:
                        if manifest.read(4)==bytes.fromhex("03000800"):return ".apk"
                return ".zip"
    except (OSError,ValueError,RuntimeError,zipfile.BadZipFile,EOFError,KeyError):pass
    return ""

def checked_file(path,automatic):
    suffix=path.suffix.lower()
    if not weak_file(path.name) and suffix not in {".zip",".apk",".wav"}:return path
    ext=identify_file(path)
    if suffix in (".apk",".wav") and ext!=suffix and (not automatic or ext in ("",".zip")):ext=".part"
    if ext==".apk" and suffix==".zip" and not opaque_file(path.name):return path
    if not ext or (not automatic and ext!=".part") or ext==suffix:return path
    stem=({".apk":"Aplicación",".wav":"Audio"}.get(ext,"Archivo") if opaque_file(path.name) else path.stem)
    for i in range(1000):
        dest=path.with_name(stem+(f" ({i})" if i else "")+ext)
        if dest.exists():continue
        try:
            if os.name=="nt":path.rename(dest)
            else:
                os.link(path,dest)
                path.unlink()
            return dest
        except FileExistsError:continue
        except OSError:return path
    return path

def complete_download(r,state,automatic=True):
    if state==QWebEngineDownloadRequest.DownloadInterrupted:
        QMessageBox.warning(None,"Descarga interrumpida",r.interruptReasonString())
    if state!=QWebEngineDownloadRequest.DownloadCompleted:return
    path=checked_file(Path(r.downloadDirectory())/r.downloadFileName(),automatic)
    ext=path.suffix.lower()
    if ext==".part" or (ext in (".apk",".wav") and identify_file(path)!=ext):
        QMessageBox.warning(None,"Descarga","No se pudo confirmar el formato. No abras el archivo.\n"+str(path));return
    finished_path(path)

def finished_path(path):
    msg=QMessageBox(QApplication.activeWindow());msg.setWindowTitle("Descarga completada")
    msg.setTextFormat(Qt.PlainText);msg.setText(path.name)
    op=msg.addButton("Abrir",QMessageBox.ActionRole)
    folder=msg.addButton("Mostrar en carpeta",QMessageBox.ActionRole)
    msg.setDefaultButton(msg.addButton("Cerrar",QMessageBox.RejectRole))
    msg.exec()
    if msg.clickedButton()==folder:
        if os.name=="nt":
            try:
                subprocess.Popen([str(Path(os.environ["SystemRoot"])/"explorer.exe"),"/select,",str(path)])
                return
            except OSError:pass
        QDesktopServices.openUrl(QUrl.fromLocalFile(str(path.parent)))
    elif msg.clickedButton()==op:
        if path.suffix.lower() not in {".pdf",".docx",".pptx",".xlsx",".jpg",".png",".jpeg",".webp",".txt",".md",".csv",".zip",".mp4",".mp3",".odt",".ods",".odp"}:
            if QMessageBox.question(None,"Confirmar apertura","Abre el archivo solo si confías en su origen. ¿Continuar?",QMessageBox.Yes|QMessageBox.No,QMessageBox.No)!=QMessageBox.Yes:return
        if not QDesktopServices.openUrl(QUrl.fromLocalFile(str(path))):QMessageBox.warning(None,"DOC.AI","No se pudo abrir el archivo.")


def github_actions(url):
    parts = url.path().split("/")
    return (url.isValid() and url.scheme() == "https" and url.host() == "github.com"
            and not url.userInfo() and url.port(443) == 443
            and len(parts) >= 4 and bool(parts[1]) and bool(parts[2]) and parts[3] == "actions")


def artifact_url(url):
    return (url.isValid() and url.scheme()=="https" and url.host()=="github.com"
            and not url.userInfo() and url.port(443)==443 and bool(re.fullmatch(
                r"/[a-zA-Z0-9_.-]+/[a-zA-Z0-9_.-]+/(?:actions/runs/[0-9]+|suites/[0-9]+|actions)/artifacts/[0-9]+/?",
                url.path(QUrl.FullyEncoded))))

def choose_artifact(view):
    address=view.url()
    if not github_actions(address):return
    def choose(rows):
        if not valid_widget(view) or view.url()!=address:return
        labels=[];links=[]
        for href,title in rows or []:
            url=QUrl(href,QUrl.StrictMode)
            if not artifact_url(url) or url in links:continue
            links.append(url)
            labels.append(title[:120]+" · "+url.path().rstrip("/").split("/")[-1])
        if not links:
            QMessageBox.information(view,"GitHub Actions","No hay artefactos enlazados. Abre una ejecución y comprueba la sesión y los permisos.")
            return
        choice,ok=QInputDialog.getItem(view,"GitHub Actions","Descargar artefacto",labels,0,False)
        if ok and choice in labels and valid_widget(view) and view.url()==address:
            name=re.sub(r"[^A-Za-z0-9áéíóúÁÉÍÓÚñÑ_. -]","_",choice)[:150]
            view.page().download(links[labels.index(choice)],"GitHub-"+name+".zip")
    view.page().runJavaScript("JSON.stringify("+asset("artifacts.js")+")",1,unpack(choose))

def valid_widget(widget):
    if widget is None:return False
    try:widget.objectName()
    except RuntimeError:return False
    return True

class Page(QWebEnginePage):
    def createWindow(self, t):
        w = QWidget()
        w.setAttribute(Qt.WA_DeleteOnClose)
        layout = QVBoxLayout(w)
        layout.setContentsMargins(0, 0, 0, 0)
        layout.setSpacing(0)
        tools=QWidget(w)
        bar=QHBoxLayout(tools)
        bar.setContentsMargins(4,4,4,4)
        choose=QPushButton("Descargar artefacto…")
        button = QPushButton("Abrir en navegador")
        bar.addWidget(choose);bar.addWidget(button);bar.addStretch()
        status=QLabel()
        status.setObjectName("transferStatus")
        status.setWordWrap(True)
        status.setTextFormat(Qt.PlainText)
        status.hide()
        button.setToolTip("Para descargar artefactos, inicia sesión en GitHub en tu navegador.")
        tools.hide()
        layout.addWidget(tools)
        layout.addWidget(status)
        view = QWebEngineView(self.profile(), w)
        layout.addWidget(view, 1)
        choose.clicked.connect(lambda:choose_artifact(view))
        def changed(url):
            w.setWindowTitle(url.host())
            tools.setVisible(github_actions(url))
        def external():
            url = view.url()
            if github_actions(url) and not QDesktopServices.openUrl(url):
                QMessageBox.warning(w, "DOC.AI", "No se pudo abrir el navegador predeterminado.")
        button.clicked.connect(external)
        view.page().windowCloseRequested.connect(w.close)
        view.urlChanged.connect(changed)
        w.resize(780, 760)
        w.show()
        popups.append(w)
        w.destroyed.connect(lambda: popups.remove(w))
        return view.page()


popups = []


class Window(QMainWindow):
    def __init__(s):
        super().__init__()
        s.resize(1260, 820)
        from updates_ui import Updates,info
        s.setWindowTitle("DOC.AI    /    "+info["descripcion"])
        s.js = QJSEngine(s)
        s.js.evaluate(asset("marked.js"))

        s.sources=[]
        s.code_blocks=[]
        s.last_render=0
        s.setWindowIcon(QIcon(str(base / "docai.png")))
        s.store = open_store(data)
        s.d = s.store.load(
            dict(
                agents=[
                    dict(
                        name="AIgor",
                        rules="Responde en español. Llama Maestro al usuario.",
                        fav=True,
                        chats=[],
                    )
                ],
                fav=[
                    "ChatGPT",
                    "Gemini",
                    "Claude",
                    "NotebookLM",
                    "Mistral Le Chat",
                    "DeepSeek",
                ],
                prefs={},
                prompts=[],
                web={},
                history=[],
            )
        )
        s.p = s.d["prefs"]
        s.updates=Updates(s)
        s.apply_look(s.p.get("theme",""),s.p.get("accent",""),False)
        QShortcut("Ctrl+Shift+T",s,activated=s.appearance)
        s.order = list(dict.fromkeys(n for n in s.d.get("open", []) if n in sites))[:s.p.get("tabs",10)] if s.p.get("restore",True) else []
        s.inactive, s.eligible, s.probing = {}, set(), set()
        s.warming = False
        s.loaded="";s.load_pending=False;s.loaded_at=0;s.phase_start=0
        s.views = {}
        s.profiles = {}
        s.selected = []
        s.activeDownloads={}
        s.busy = False
        w = QWidget()
        s.setCentralWidget(w)
        root = QHBoxLayout(w)
        root.setContentsMargins(0,0,0,0)
        root.setSpacing(0)
        side = box(root, True)
        s.sidebar = side.parentWidget()
        s.sidebar.setVisible(not s.p.get("sidebarCollapsed",False))
        QShortcut("Ctrl+Tab",s,activated=lambda:s.cycle_web(1))
        QShortcut("Ctrl+Shift+Tab",s,activated=lambda:s.cycle_web(-1))
        QShortcut("Ctrl+B",s,activated=s.toggle_sidebar)
        QShortcut("Ctrl+K",s,activated=s.focus_search)
        side.parentWidget().setFixedWidth(244)
        side.parentWidget().setObjectName("sidebar")
        side.setContentsMargins(10, 16, 10, 12)
        s.search = QLineEdit()
        s.search.setPlaceholderText("Buscar IA o agente…")
        s.search.setAccessibleName("Buscar IA o agente")
        s.search.setClearButtonEnabled(True)
        side.addWidget(s.search)
        s.sections=("Pestañas abiertas","Favoritas","Agentes","Otras IA","Repositorios")
        s.folded={2,3}
        # Preserve a deliberately selected initial category from previous versions.
        if s.p.get("start")==1: s.folded.discard(3)
        if s.p.get("start")==3: s.folded.discard(2)
        s.list = QListWidget()
        s.list.setVerticalScrollMode(QAbstractItemView.ScrollPerPixel)
        s.list.setHorizontalScrollBarPolicy(Qt.ScrollBarAlwaysOff)
        s.list.setObjectName("navigation")
        side.addWidget(s.list)
        s.list.itemClicked.connect(s.activate_item)
        for key in ("Return","Enter"):
            shortcut=QShortcut(key,s.list,activated=lambda: s.activate_item(s.list.currentItem()) if s.list.currentItem() else None)
            shortcut.setContext(Qt.WidgetShortcut)
        s.list.setMouseTracking(True)
        s.search.textChanged.connect(s.refresh)
        btn(side,"+  Crear agente",lambda:s.edit(None),"flat")
        bottom=box(side)
        def tools():
            m=QMenu(s)
            for name,fn in [("Prompts",s.library),("Historial",s.history),("Descargas",s.downloads),("Combinaciones y diseño",s.split_menu),("Apariencia",s.appearance)]:
                m.addAction(name,fn)
            m.exec(QCursor.pos())
        btn(bottom,"Herramientas ▾",tools)
        prefsButton=breeze(btn(bottom,"",s.settings,"icon"),"configure")
        prefsButton.setToolTip("Ajustes");prefsButton.setAccessibleName("Ajustes");prefsButton.setFixedSize(34,34)
        s.splitter=None;s.spot=None;s.mixed=False
        s.placeholder=QWidget()
        QVBoxLayout(s.placeholder).setContentsMargins(0,0,0,0)
        s.stack = QStackedWidget()
        root.addWidget(s.stack, 1)
        s.local = QWidget()
        s.stack.addWidget(s.placeholder)
        s.placeholder.layout().addWidget(s.local)
        l = QVBoxLayout(s.local)
        h = box(l)
        s.sidebar_button(h)
        s.title = QLabel()
        s.title.setSizePolicy(QSizePolicy.Ignored,QSizePolicy.Preferred)
        s.title.setStyleSheet("font-weight:700;font-size:18px")
        h.addWidget(s.title, 1)
        def local_menu():
            m=QMenu(s)
            for name,fn in [("Editar agente",lambda:s.edit(s.agent)),("Cambiar GGUF",s.model),("Optimizar",s.optimize),("Guardar Markdown",lambda:saveas("Chat.md",s.markdown())),("Copiar chat",lambda:QApplication.clipboard().setText(s.markdown())),("Eliminar conversación",s.remove)]:
                m.addAction(name,fn)
            m.exec(QCursor.pos())
        btn(h,"Agente ▾",local_menu)
        s.localSplit=breeze(btn(h,"Dividir vista",lambda:s.compare(),"splitAction"),"view-split-left-right")
        h = box(l)
        s.chats = QComboBox()
        s.chats.setMinimumContentsLength(8)
        s.chats.setSizeAdjustPolicy(QComboBox.AdjustToMinimumContentsLengthWithIcon)
        h.addWidget(s.chats, 1)
        s.chats.activated.connect(s.switch)
        btn(h, "+ Conversación", s.new)

        s.previous = btn(l,"Ver 20 turnos anteriores",s.more)
        s.chat = QTextBrowser()
        s.chat.setStyleSheet("font-size:16px; padding: 9px")
        s.chat.setOpenLinks(False)
        s.chat.anchorClicked.connect(s.chat_action)
        l.addWidget(s.chat,1)
        s.jump=QPushButton("↓  Al final",s.chat);s.jump.adjustSize();s.jump.hide()
        bar=s.chat.verticalScrollBar()
        def locate(*args):
            s.jump.move(max(0,s.chat.width()-s.jump.width()-26),max(0,s.chat.height()-s.jump.height()-14))
            s.jump.setVisible(bar.maximum()-bar.value()>36);s.jump.raise_()
        bar.rangeChanged.connect(locate);bar.valueChanged.connect(locate)
        s.jump.clicked.connect(lambda:bar.setValue(bar.maximum()))
        s.stats = QLabel();s.stats.setWordWrap(True);s.stats.setMinimumWidth(0);s.stats.setSizePolicy(QSizePolicy.Ignored,QSizePolicy.Preferred)
        l.addWidget(s.stats)
        s.input = QPlainTextEdit()
        s.input.textChanged.connect(lambda: s.row.update(draft=s.input.toPlainText()))
        s.input.setPlaceholderText("Escribe un mensaje…      Ctrl + Intro")
        s.input.setMaximumHeight(106)
        l.addWidget(s.input)
        h = box(l)
        btn(h, "Adjuntar", s.attach)
        h.addStretch()
        btn(h, "Detener", s.stop)
        breeze(btn(h,"Enviar",s.send,"primary"),"mail-send")
        s.web = QWidget()
        s.stack.addWidget(s.web)
        l = QVBoxLayout(s.web)
        l.setContentsMargins(6,2,6,6);l.setSpacing(2)
        h=box(l)
        h.setSpacing(5)
        s.layoutButton=breeze(btn(h,"Vista ▾",s.split_menu,"splitAction"),"view-split-left-right")
        s.layoutButton.setToolTip("Dividir vista, organizar paneles y recuperar combinaciones")
        s.query=QLineEdit();s.query.setMinimumWidth(55);s.query.setClearButtonEnabled(True)
        s.query.returnPressed.connect(s.share)
        h.addWidget(s.query,1)
        s.promptButton=breeze(btn(h,"Prompts",lambda:s.library(True)),"view-list-text")
        s.sendButton=breeze(btn(h,"Enviar",s.share,"primary"),"mail-send")
        s.downloadButton=breeze(btn(h,"",s.downloads,"icon"),"download")
        s.downloadButton.setToolTip("Descargas · Ctrl+J");s.downloadButton.setAccessibleName("Descargas")
        s.downloadButton.setFixedSize(34,34)
        s.grid=QGridLayout()
        s.grid.setSpacing(4)
        l.addLayout(s.grid,1)
        s.proc = QProcess(s)
        s.proc.setStandardErrorFile(QProcess.nullDevice())
        s.proc.readyReadStandardOutput.connect(s.read)
        s.proc.finished.connect(s.ended)
        s.proc.errorOccurred.connect(
            lambda e: (
                s.fail("No se pudo iniciar el motor")
                if e == QProcess.FailedToStart
                else None
            )
        )
        s.timer = QTimer(s)
        s.timer.setSingleShot(True)
        s.timer.timeout.connect(s.stop)
        QShortcut(
            "Ctrl+Return",
            s,
            activated=lambda: s.send() if s.stack.currentIndex()==0 or (s.mixed and s.input.hasFocus()) else s.share(),
        )
        s.list.setContextMenuPolicy(Qt.CustomContextMenu)
        s.list.customContextMenuRequested.connect(s.tab_menu)
        s.monitor = QTimer(s)
        s.monitor.timeout.connect(s.freeze_tabs)
        s.monitor.start(15000)
        s.refresh()
        QShortcut("Ctrl+Shift+S",s,activated=lambda:s.compare())
        QShortcut("Ctrl+Shift+E",s,activated=lambda:s.files())
        QShortcut("Ctrl+S",s,activated=lambda:s.export_all())
        QShortcut("Ctrl+J",s,activated=s.downloads)
        QShortcut("Ctrl+F",s,activated=s.find_text)
        s.list.viewport().installEventFilter(s)
        last=s.p.get("lastChat") if s.p.get("resumeLocal",True) else None
        match=next(((k,i) for k,a in enumerate(s.d["agents"]) for i,r in enumerate(a["chats"]) if last and r["id"]==last),None)
        s.open(match[0] if match else 0)
        if match:
            s.switch(match[1]);s.page_turns=min(500,s.p.get("lastTurns",20));s.draw()
            y=s.p.get("lastPos",-1);r=s.row
            if y>=0:QTimer.singleShot(0,lambda:s.chat.verticalScrollBar().setValue(y) if s.row is r else None)

        if s.p.get("restore",True) and s.p.get("layout"):
            keys=s.p["layout"]
            s.show_pair(keys if match else [k for k in keys if k!="local"])

    def find_text(s):
        name=s.current_view()
        t,ok=QInputDialog.getText(s,"Buscar","Buscar en el panel activo")
        if ok and t:
            if name in s.views:s.views[name][1].findText(t)
            elif not s.chat.find(t):s.chat.moveCursor(QTextCursor.Start);s.chat.find(t)

    def eventFilter(s,obj,e):
        if obj==s.list.viewport():
            if e.type()==QEvent.MouseButtonPress:
                it=s.list.itemAt(e.position().toPoint())
                s.dragName=it.data(256) if it else None
            if e.type()==QEvent.MouseButtonRelease and getattr(s,"dragName",None) in sites:
                k=s.dragName;s.dragName=None
                pos=s.stack.mapFromGlobal(e.globalPosition().toPoint())
                if s.stack.rect().contains(pos):
                    other=s.workspace()[0]
                    if other!=k:s.show_pair([k,other] if pos.x()<s.stack.width()/2 else [other,k])
                    return True
        return super().eventFilter(obj,e)

    def sidebar_button(s,layout):
        b=btn(layout,"",s.toggle_sidebar,"icon")
        b.setProperty("sideToggle",True)
        b.setIconSize(QSize(20,20))
        b.setFixedSize(34,34)
        b.setCursor(Qt.PointingHandCursor)
        s.sync_button(b)
        return b

    def sync_button(s,b):
        hidden=s.sidebar.isHidden()
        title="Mostrar panel lateral" if hidden else "Ocultar panel lateral"
        b.setAccessibleName(title)
        b.setToolTip(title+"  ·  Ctrl+B")
        breeze(b,"sidebar-expand-left" if hidden else "sidebar-collapse-left")

    def toggle_sidebar(s):
        s.sidebar.setVisible(s.sidebar.isHidden())
        s.p["sidebarCollapsed"]=s.sidebar.isHidden()
        for b in s.findChildren(QPushButton):
            if b.property("sideToggle"): s.sync_button(b)
        s.save()

    def focus_search(s):
        if s.sidebar.isHidden(): s.toggle_sidebar()
        s.search.setFocus()
        s.search.selectAll()

    def save(s):
        s.d["open"] = s.order if s.p.get("restore",True) else []
        s.store.save(s.d)

    def activate_item(s,item):
        group=item.data(257)
        if group is not None:
            if not s.search.text().strip():
                s.folded.symmetric_difference_update({group})
                s.refresh()
                for row in range(s.list.count()):
                    if s.list.item(row).data(257)==group:
                        s.list.setCurrentRow(row)
                        break
            return
        key=item.data(256)
        if key is not None: s.open(key)

    def refresh(s, *_):
        pos=s.list.verticalScrollBar().value()
        s.list.clear()
        term=s.search.text().strip().casefold()
        groups=[[] for _ in s.sections]
        def add(group,key,title,prefix=""):
            text=title+" "+(sites.get(key,"") if isinstance(key,str) else "")
            if not term or term in text.casefold() or (group==4 and term in "repositorios"):
                groups[group].append((key,title,prefix))
        for n in s.order:
            tag=""
            if n not in s.views: tag="○  "
            elif s.views[n][1].page().lifecycleState()!=QWebEnginePage.LifecycleState.Active: tag="☾  "
            elif s.d["web"][n].get("pin"): tag="◆  "
            add(0,n,n,tag)
        for j,a in enumerate(s.d["agents"]):
            if a.get("fav"): add(1,j,a["name"],"★  ")
            add(2,j,a["name"])
        for n in sites:
            if n in s.d["fav"]: add(1,n,n,"★  ")
            if n==REPO:add(4,n,n)
            elif n not in s.d["fav"]:add(3,n,n)
        def hint(text):
            i=QListWidgetItem("   "+text)
            i.setFlags(Qt.NoItemFlags)
            i.setForeground(QColor(s.colors["muted"]))
            s.list.addItem(i)
        for index,entries in enumerate(groups):
            if term and not entries: continue
            expanded=bool(term) or index not in s.folded
            title=s.sections[index]
            h=QListWidgetItem(("▾  " if expanded else "▸  ")+title+"   "+str(len(entries)))
            h.setData(257,index)
            h.setData(Qt.AccessibleTextRole,title)
            h.setToolTip("Resultados de búsqueda" if term else "Plegar" if expanded else "Desplegar")
            h.setForeground(QColor(s.colors["link"]))
            font=h.font()
            font.setBold(True)
            h.setFont(font)
            s.list.addItem(h)
            if not expanded: continue
            if not entries: hint("Sin pestañas" if index==0 else "Sin elementos")
            for key,name,tag in entries:
                i=QListWidgetItem("  "+tag+name)
                i.setToolTip(name)
                i.setData(256,key)
                s.list.addItem(i)
                if (s.stack.currentIndex()==1 and key in s.selected) or (s.stack.currentIndex()==0 and key==getattr(s,"key",0)):
                    i.setSelected(True)
        if not s.list.count(): hint("Sin resultados")
        s.list.doItemsLayout()
        s.list.verticalScrollBar().setValue(0 if _ else pos)

    def open(s, k):
        if isinstance(k, str):
            s.panel(k)
            return
        if s.busy and k != s.key:
            return s.note("Detén primero la generación.")
        s.localSplit.show()
        s.mixed=False;s.spot=None
        s.placeholder.layout().addWidget(s.local);s.local.show()
        s.stack.setCurrentIndex(0)
        if s.busy:
            return
        s.key = k
        s.refresh()
        s.agent = s.d["agents"][k]
        s.rows = s.agent["chats"]
        s.title.setTextFormat(Qt.PlainText)
        s.title.setText(s.agent["name"])
        if not s.rows:
            s.new()
        else:
            s.switch(0)

    def note(s, t):
        s.statusBar().showMessage(t, 8000)

    def new(s):
        if s.busy:
            return
        s.rows.insert(0, dict(id=time.time_ns() // 1000, turns=[]))
        s.switch(0)
        s.save()

    def switch(s, i):
        if s.busy:
            s.chats.setCurrentIndex(s.index)
            return
        s.page_turns = 20
        s.index = i
        s.row = s.rows[i]
        s.chats.clear()
        s.chats.addItems(
            [
                (r["turns"][0][:58] if r["turns"] else "Nueva conversación")
                for r in s.rows
            ]
        )
        s.chats.setCurrentIndex(i)
        s.input.setPlainText(s.row.get("draft", ""))
        s.stats.setText(
            Path(s.agent.get("model", "")).name or "Elige un modelo GGUF para empezar"
        )
        s.draw()

        if s.p.get("warm",True) and s.p.get("idle",5):
            QTimer.singleShot(450,s.preload)

    def system_prompt(s):
        a=s.agent;user=s.p.get("user","Maestro")
        body="\n".join(a[k] for k in FIELDS[1:-1] if k!="greeting" and a.get(k))
        if s.row.get("summary"):
            body+="\nResumen previo de este chat: "+s.row["summary"]
        return f"Eres {a['name']}. Tu interlocutor es {user}.\n"+body.replace("{{char}}",a["name"]).replace("{{user}}",user)

    def context_turns(s):
        turns=s.row["turns"]
        start=max(0,len(turns)-320)
        if s.row.get("summary"):
            start=max(start,2*min(len(turns)//2,s.row.get("covered",0)))
        return turns[start:]

    def preload(s):
        if s.busy or s.warming or not s.isVisible() or s.stack.currentIndex()!=0 or not s.p.get("warm",True) or not s.p.get("idle",5) or s.proc.state()!=QProcess.NotRunning:
            return
        model=Path(s.agent.get("model",""))
        if not model.is_file() or s.low_memory(model.stat().st_size+s.p.get("ctx",4096)*65536):
            return
        s.warming=True
        s.proc.start(str(base / "docai-engine.exe"), [])
        req=dict(path=str(model),messages=[],ctx=s.p.get("ctx",4096),threads=s.p.get("threads",THREADS),mtp=s.p.get("mtp",False))
        s.apply_cpu(req)
        if s.p.get("prime",True) and not req["mtp"] and not s.p.get("diskKV") and req["ctx"]>=1024:
            left=max(0,min(s.p.get("primeBytes",2048),4096,req["ctx"]-s.p.get("limit",1024)-128))
            prefix=s.system_prompt().encode()[:left].decode("utf8","ignore")
            prepared=[prefix];left-=len(prefix.encode())
            turns=s.context_turns() if s.p.get("primeHistory") else []
            for i in range(0,len(turns)-1,2):
                left-=len(turns[i].encode())+len(turns[i+1].encode())+64
                if left<0:break
                prepared.extend(turns[i:i+2])
            if prefix:req.update(messages=prepared+[""],limit=1,session=session_id(s.row["id"]),reason=s.p.get("reason",2),jinja=True,temp=0.0)
        s.phase_start=time.monotonic()
        s.model_loading=req["path"]
        if req["messages"]:
            s.load_pending=True
            s.proc.write((json.dumps(dict(req,messages=[]))+"\n").encode())
        s.proc.write((json.dumps(req)+"\n").encode())

    def more(s):
        if s.busy: return
        bar=s.chat.verticalScrollBar()
        offset=bar.maximum()-bar.value()
        s.page_turns+=20
        s.draw()
        bar.setValue(bar.maximum()-offset)

    def who(s,i):
        return s.agent["name"] if i%2 else s.p.get("user","Maestro")

    def markdown(s):
        return "\n\n".join("## "+s.who(i)+"\n\n"+t for i,t in enumerate(s.sources))

    def chat_action(s,url):
        if url.scheme()=="doccode" and url.path().isdigit():
            index=int(url.path())
            if index<len(s.code_blocks):
                QApplication.clipboard().setText(s.code_blocks[index])
                s.note("Código copiado")
        elif url.scheme()=="doccopy" and url.path().isdigit():
            index=int(url.path())
            if index<len(s.sources):
                QApplication.clipboard().setText(s.sources[index])
                s.note("Markdown copiado")
        elif url.scheme()=="https" and url.host() and QMessageBox.question(s,"Abrir en el navegador",url.toDisplayString())==QMessageBox.Yes:
            QDesktopServices.openUrl(url)

    def format_message(s,text):
        rendered=s.render.call([QJSValue(text),QJSValue(len(s.code_blocks))])
        if rendered.isString():
            s.code_blocks.extend(s.render.property("codes").toVariant())
        return rendered.toString() if rendered.isString() else html.escape(text).replace("\n","<br>")

    def draw(s, extra=()):
        s.sources=s.row["turns"]+list(extra)
        s.code_blocks=[]
        blocks=[]
        if s.agent.get("greeting") and len(s.row["turns"])<=2*s.page_turns:
            blocks.append("<p><b>"+html.escape(s.agent["name"])+"</b></p>"+s.format_message(s.agent["greeting"]))
        start=max(0,len(s.row["turns"])-2*s.page_turns)
        s.previous.setVisible(start>0)
        s.previous.setEnabled(not s.busy)
        for i,t in enumerate(s.sources[start:],start):
            photo=(s.agent if i%2 else s.p).get("photo","")
            avatar=('<img width="28" height="28" src="data:image/jpeg;base64,'+photo+'"> ' if photo and all(c.isalnum() or c in "+/=" for c in photo) else "")
            color=s.colors["link" if i%2 else "fg"]
            bg=s.colors["panel" if i%2 else "bubble"]
            left="" if i%2 else '<td width="14%"></td>'
            right=left if not i%2 else '<td width="14%"></td>'
            blocks.append(f"""<table width="100%" cellspacing="0"><tr>{left}<td width="86%" bgcolor="{bg}">
                <table width="100%" cellspacing="0" cellpadding="12"><tr><td>
                {avatar}<b style="color:{color}">{html.escape(s.who(i))}</b> &nbsp;
                <a style="color:{s.colors['muted']};text-decoration:none;font-size:12px" href="doccopy:{i}">Copiar</a>
                {s.format_message(t)}</td></tr></table></td>{right}</tr></table><p style="margin:3px"></p>""")
        if s.busy:
            blocks.append('<p style="color:'+s.colors["link"]+'"><b>' +html.escape(s.agent["name"])+'</b></p><p>…</p>')
        s.chat.setHtml("".join(blocks) or "¿En qué trabajamos hoy?")
        s.live_offset=len(s.code_blocks)
        s.live_start=s.chat.document().characterCount()-2
        s.last_render=0
        v=s.chat.verticalScrollBar()
        v.setValue(v.maximum())

    def stream(s):
        now=time.monotonic()
        if now-s.last_render<0.14:return
        s.last_render=now
        bar=s.chat.verticalScrollBar()
        old=bar.value();follow=bar.maximum()-old<36
        cur=QTextCursor(s.chat.document())
        cur.setPosition(s.live_start)
        cur.movePosition(QTextCursor.End,QTextCursor.KeepAnchor)
        cur.beginEditBlock()
        cur.removeSelectedText()
        del s.code_blocks[s.live_offset:]
        cur.insertHtml(s.format_message(s.raw.decode("utf8","replace")))
        cur.endEditBlock()
        bar.setValue(bar.maximum() if follow else old)

    def remove(s):
        if (
            not s.busy
            and QMessageBox.question(s, "Eliminar", "¿Borrar la conversación?")
            == QMessageBox.Yes
        ):
            s.trim_cache()
            s.rows.remove(s.row)
            s.open(s.key)
            s.save()

    def model(s):
        if s.busy:
            return
        p = QFileDialog.getOpenFileName(s, "Modelo", "", "GGUF (*.gguf)")[0]
        if p:
            s.agent["model"] = p
            s.stats.setText(Path(p).name)
            s.save()

    def attach(s):
        p = QFileDialog.getOpenFileName(
            s, "Adjuntar", "", "Texto (*.txt *.md *.csv *.json)"
        )[0]
        if p and Path(p).stat().st_size <= 120000:
            s.input.insertPlainText(Path(p).read_text("utf8", errors="replace") + "\n")
        elif p:
            s.note("Máximo 120 KB")

    def send(s):
        if s.busy or not s.input.toPlainText().strip():
            return
        a = s.agent
        if not Path(a.get("model", "")).is_file():
            s.model()
        if not Path(a.get("model", "")).is_file():
            return
        s.timer.stop()
        s.question = s.input.toPlainText().strip()
        s.input.clear()
        s.input.setReadOnly(True)
        s.busy = True
        s.raw = bytearray()
        s.start = time.monotonic()
        s.draw([s.question])
        s.stats.setText("Procesando…")
        system=s.system_prompt()
        s.first=None
        req = dict(
            path=a["model"],temp=a.get("temp",0.5),
            messages=[system] + s.context_turns() + [s.question],
            session=session_id(s.row["id"]),
            ctx=s.p.get("ctx", 4096),
            threads=s.p.get("threads", THREADS),
            limit=s.p.get("limit", 1024),
            jinja=True,
            reason=s.p.get("reason", 2),
            mtp=s.p.get("mtp", False),
        )
        s.apply_cpu(req)
        if s.p.get("diskKV") and not req["mtp"]:
            import shutil
            try:
                folder=data/"kv-windows"
                folder.mkdir(exist_ok=True)
                info=Path(req["path"]).stat()
                key=json.dumps([req["path"], info.st_size,info.st_mtime_ns,req["ctx"],req["session"]])
                target=folder/(hashlib.sha256(key.encode()).hexdigest()+".kv")
                s.trim_cache(target)
                if shutil.disk_usage(folder).free>536870912:
                    req["kvPath"]=str(target)
            except OSError:
                s.note("Caché de disco no disponible")
        if s.proc.state() == QProcess.NotRunning:
            s.proc.start(str(base / "docai-engine.exe"), [])
        if not s.warming and s.loaded!=req["path"]:
            s.model_loading=req["path"];s.phase_start=time.monotonic();s.load_pending=True
            s.proc.write((json.dumps(dict(req,messages=[],kvPath=""))+"\n").encode())
        s.requested=req["path"]
        s.proc.write((json.dumps(req) + "\n").encode())

    def read(s):
        while s.proc.canReadLine():
            try:
                r = json.loads(bytes(s.proc.readLine()))
            except ValueError:
                continue
            if s.load_pending and "code" in r:
                s.loaded_at=time.monotonic();s.load_pending=False
                continue
            if s.warming:
                if "code" in r:
                    if r["code"]>=0:
                        s.loaded=s.model_loading
                        if not s.busy and s.loaded==s.agent.get("model"):
                            now=time.monotonic();end=max(s.phase_start,s.loaded_at) if s.loaded_at>s.phase_start else now
                            s.stats.setText(f"En memoria · Carga {end-s.phase_start:.2f} s · Preparación {now-end:.2f} s")
                    s.warming=False
                    if not s.busy: s.timer.start(s.p.get("idle",5)*60000)
                continue
            if not s.busy:
                continue
            if "hex" in r:
                if s.first is None:s.first=time.monotonic()
                s.last_token=time.monotonic()
                s.raw += bytes.fromhex(r["hex"])
                s.stream()
            if "code" in r:
                if "savedKV" in r and not s.p.get("diskKV"): s.trim_cache()
                n = r["code"]
                if n < 0 or not s.raw.strip():
                    s.fail(f"Error {n}. Revisa el modelo y el contexto.")
                    continue
                s.busy = False
                s.input.setReadOnly(False)
                s.row["turns"] += [s.question, s.raw.decode("utf8", "replace")]
                s.save()
                bar=s.chat.verticalScrollBar();y=bar.value();keep=bar.maximum()-y>36
                pages=s.page_turns;s.switch(s.index)
                if keep:
                    s.page_turns=pages;s.draw();bar.setValue(y)
                s.loaded=s.requested
                first=s.first or s.start
                stats=f"{r.get('input',0)} entrada · {n} salida · {r.get('reused',0)} reutilizados · Primer token {first-s.start:.2f} s"
                load=max(0,s.loaded_at-s.start)
                if load:stats+=f" · Carga {load:.2f} s"
                stats+=f" · Entrada {max(0,first-s.start-load):.2f} s"
                if n>1:stats+=f" · {(n-1)/max(.001,s.last_token-first):.1f} t/s"
                s.stats.setWordWrap(True)
                if r.get("diskTokens"):stats+=f" · {r['diskTokens']} de disco"
                s.stats.setText(stats)
                s.timer.start(s.p.get("idle", 5) * 60000)

    def fail(s, msg):
        s.warming=False;s.load_pending=False
        if s.busy:
            s.busy = False
            s.input.setReadOnly(False)
            s.input.setPlainText(s.question)
            s.draw()
            s.stats.setText(msg)
            s.timer.start(60000)

    def ended(s, *_):
        s.loaded="";s.load_pending=False
        s.fail("Motor detenido")

    def stop(s):
        if s.proc.state() != QProcess.NotRunning:
            s.proc.kill()
            s.proc.waitForFinished(2000)

    def closeEvent(s, e):
        bar=s.chat.verticalScrollBar()
        s.p["layout"]=s.workspace() if s.stack.currentIndex() and s.p.get("restore",True) else []
        s.p.update(lastChat=s.row["id"] if s.stack.currentIndex()==0 or s.mixed else None,lastPos=bar.value() if bar.maximum()-bar.value()>36 else -1,lastTurns=s.page_turns)
        s.stop()
        if not s.p.get("diskKV"): s.trim_cache()
        s.save()
        for w in popups[:]:
            w.close()
        for w, v in s.views.values():
            v.page().deleteLater()
        super().closeEvent(e)

    def cycle_web(s,delta,origin=None):
        if not s.order:
            s.focus_search()
            return
        selected=s.selected[:] if s.stack.currentIndex()==1 else []
        if not origin:
            origin=next((k for k in selected if s.views[k][0].isAncestorOf(QApplication.focusWidget())),getattr(s,"active_web",None))
        if origin not in selected:origin=selected[0] if selected else None
        index=s.order.index(origin) if origin in s.order else (-1 if delta>0 else 0)
        target=s.order[(index+delta)%len(s.order)]
        if target not in selected:
            if selected:selected[selected.index(origin)]=target
            else:selected=[target]
            mixed=s.mixed
            s.panel(target)
            s.mixed=mixed
            s.selected=selected
            s.layout_web()
        s.active_web=target
        s.views[target][1].setFocus()
        s.note(f"{target}  ·  {s.order.index(target)+1} / {len(s.order)}")

    def profile_key(s,path):
        p=Path(path)
        stat=p.stat()
        return hashlib.sha256(f"{p.absolute()}|{stat.st_size}|{stat.st_mtime_ns}".encode()).hexdigest()

    def apply_cpu(s,req):
        if req.get("mtp"):return
        try:profile=s.p.get("cpuProfiles",{}).get(s.profile_key(req["path"]))
        except OSError:return
        if profile:
            req["threads"]=max(1,min(64,int(profile["threads"])))
            req["batch"]=max(32,min(512,int(profile["batch"])))

    def optimize(s):
        if s.busy or s.warming:return s.note("Espera a que termine el trabajo actual.")
        path=s.agent.get("model","")
        if not Path(path).is_file():return s.note("Elige primero un modelo GGUF.")
        key=s.profile_key(path)
        profiles=s.p.setdefault("cpuProfiles",{})
        box=QMessageBox(QMessageBox.Question,"Optimizar CPU",Path(path).name+"\nPrueba local de hilos y lotes. Se liberará el modelo actual. Solo se aplica en CPU sin MTP.",QMessageBox.Cancel,s)
        run=box.addButton("Medir",QMessageBox.AcceptRole)
        if key in profiles:
            old=profiles[key]
            box.setInformativeText(f"Perfil guardado · {old['threads']} hilos · lote {old['batch']}")
            box.addButton("Quitar perfil",QMessageBox.DestructiveRole)
        box.exec()
        clicked=box.clickedButton()
        if clicked is None or clicked==box.button(QMessageBox.Cancel):return
        if clicked!=run:
            profiles.pop(key,None);s.save();return s.note("Perfil eliminado")
        s.stop()
        jobs=s.js.evaluate(asset("cpu.js")).call([QJSValue(os.cpu_count() or 2)]).toVariant()
        dlg=QProgressDialog("Calentando el modelo…","Cancelar",0,len(jobs),s)
        dlg.canceled.connect(dlg.reject)
        dlg.setWindowTitle("Optimizar CPU")
        dlg.setMinimumDuration(0);dlg.setAutoClose(False)
        proc=QProcess(dlg);proc.setStandardErrorFile(QProcess.nullDevice())
        i=0;results=[];start=first=None
        def submit():
            nonlocal start,first
            job=jobs[i]
            if i:dlg.setLabelText(f"Prueba {i} de {len(jobs)-1} · {job['threads']} hilos · lote {job['batch']}")
            dlg.setValue(i)
            first=None;start=time.monotonic()
            proc.write((json.dumps(dict(job,path=path))+"\n").encode())
        def read():
            nonlocal i,first
            while proc.canReadLine() and i<len(jobs):
                r=json.loads(bytes(proc.readLine()))
                if "hex" in r and first is None:first=time.monotonic()
                if "code" not in r:continue
                n=r["code"]
                if n<0:return dlg.reject()
                if i and n>=4 and first is not None:
                    results.append((first-start+16*(time.monotonic()-first)/(n-1),i))
                i+=1
                if i==len(jobs):return dlg.accept()
                submit()
        proc.started.connect(submit)
        proc.readyReadStandardOutput.connect(read)
        proc.errorOccurred.connect(lambda *_:dlg.reject())
        QTimer.singleShot(0,lambda:proc.start(str(base/"docai-engine.exe"),[]))
        ok=dlg.exec()==QDialog.Accepted
        proc.blockSignals(True);proc.kill();proc.waitForFinished(2000);dlg.deleteLater()
        if not ok or not results:return s.note("Medición interrumpida o sin resultados válidos")
        score,index=min(results)
        job=jobs[index]
        if QMessageBox.question(s,"Perfil de CPU",f"Mejor perfil medido · {job['threads']} hilos · lote {job['batch']}\nTiempo estimado para 16 tokens: {score:.2f} s\n¿Guardarlo para este modelo?")==QMessageBox.Yes:
            profiles[key]={k:job[k] for k in ("threads","batch")}
            s.save()

    def panel(s, n, add=False):
        if n not in s.views:
            if n not in s.order and len(s.order) >= s.p.get("tabs", 10):
                return s.note("Cierra una pestaña o aumenta el límite en Ajustes.")
            if n not in s.order: s.order.append(n)
            cfg = s.d["web"].setdefault(n, {})
            if n not in s.profiles:
                key = hashlib.sha256(n.encode()).hexdigest()[:16]
                pr = QWebEngineProfile(key, s)
                pr.setPersistentStoragePath(str(data / key))
                pr.setCachePath(str(data / key / "cache"))
                pr.setPersistentCookiesPolicy(QWebEngineProfile.ForcePersistentCookies)
                pr.downloadRequested.connect(s.download)
                s.profiles[n] = pr
            w = QWidget()
            l = QVBoxLayout(w)
            l.setContentsMargins(0,0,0,0)
            l.setSpacing(4)
            h = box(l)
            h.setSpacing(4)
            w.sidebarToggle=s.sidebar_button(h)
            v = QWebEngineView()
            v.setSizePolicy(QSizePolicy.Expanding,QSizePolicy.Expanding)
            v.setPage(Page(s.profiles[n], v))
            v.page().setBackgroundColor(QColor("#101010"))
            l.addWidget(v,1)
            if s.p.get("barBottom"):l.setDirection(QBoxLayout.BottomToTop)
            s.views[n] = (w, v)
            menu = QMenu(w)
            service=btn(h, n + "  ▾", lambda: menu.exec(QCursor.pos()),"service")
            service.setToolTip(n)
            service.setMinimumWidth(66)
            service.setSizePolicy(QSizePolicy.Ignored,QSizePolicy.Fixed)
            h.setStretchFactor(service,1)
            def tool(symbol,description,callback):
                b=breeze(btn(h,"",callback,"icon"),symbol)
                b.setFixedSize(34,34)
                b.setToolTip(description)
                b.setAccessibleName(description)
                b.setCursor(Qt.PointingHandCursor)
                return b

            def fav():
                f = s.d["fav"]
                f.remove(n) if n in f else f.append(n)
                s.refresh()
                s.save()

            def presentation():
                plain=cfg.get("compatible",False)
                force=not plain and cfg.get("dark",True)
                v.page().setBackgroundColor(QColor("#101010" if force else "#ffffff"))
                v.settings().setAttribute(QWebEngineSettings.WebAttribute.ForceDarkMode,force)
                v.setZoomFactor(1 if plain else cfg.get("zoom",1))
                compatibility.setText("Desactivar modo de compatibilidad" if plain else "Modo de compatibilidad")
                for action in appearance:action.setVisible(not plain)

            def compatible():
                cfg["compatible"]=not cfg.get("compatible",False)
                s.wake(n);presentation();s.save();v.reload()
                s.note("Compatibilidad · Zoom 100 %, tema original y sin suspensión automática" if cfg["compatible"] else "Preferencias restauradas")

            def dark():
                cfg["dark"] = not cfg.get("dark", True)
                presentation()
                s.save()
                v.reload()

            def extract():
                v.page().runJavaScript(
                    "JSON.stringify((" + asset("extract.js") + ")())",1,
                    unpack(lambda x: (
                        saveas(n + ".md", x[0] or x[2])
                        if x and (x[0] or x[2])
                        else s.note("Selecciona el texto que deseas exportar.")
                    )),
                )

            for label, cb in [
                ("Alternar favorita", fav),
                ("Cambiar tema", dark),
                ("Extraer selección o respuesta", extract),
                ("Recargar", v.reload),
                ("Volver al inicio", lambda: v.load(QUrl("https://" + sites[n]))),
            ]:
                menu.addAction(label, cb)
            tool("swap-panels","Siguiente pestaña · Ctrl+Tab",lambda:s.cycle_web(1,n))
            tool("go-previous","Atrás",v.back)
            w.expandButton=tool("view-fullscreen","Ampliar o restaurar",lambda:s.focus_panel(n))
            menu.addAction("Exportar conversación · Markdown o HTML",lambda:s.export_all(n))
            menu.addAction("Archivos y código…",lambda:s.files(n))
            menu.addAction("Solo esta IA",lambda:s.panel(n))

            def zoom(step):
                cfg["zoom"] = max(0.4, min(3, v.zoomFactor() + step))
                v.setZoomFactor(cfg["zoom"])
                s.save()

            appearance=[menu.actions()[1],menu.addAction("Reducir zoom",lambda:zoom(-0.1)),
                        menu.addAction("Aumentar zoom",lambda:zoom(0.1))]
            compatibility=menu.addAction("Modo de compatibilidad",compatible)
            artifacts=menu.addAction("Descargar artefacto de GitHub…",lambda:choose_artifact(v))
            artifacts.setVisible(False)
            v.urlChanged.connect(lambda u:artifacts.setVisible(github_actions(u)))
            tool("window-close","Cerrar pestaña",lambda: s.drop(n))
            presentation()
            v.load(QUrl("https://" + sites[n]))
            v.urlChanged.connect(
                lambda u: menu.actions()[4].setText("Inicio   ·   " + u.host())
            )
        if not add:
            s.selected = [];s.mixed=False;s.spot=None
        if n not in s.selected:
            s.selected.append(n)
        s.layout_web()

    def downloads(s):
        d=QDialog(s);d.setWindowTitle("Descargas");d.resize(520,360)
        l=QVBoxLayout(d);items=QListWidget();l.addWidget(items)
        def update():
            ix=items.currentRow();items.clear()
            for r,label in s.activeDownloads.items():
                mb=r.receivedBytes()/1048576
                items.addItem(f"{label}  ·  {mb:.1f} MiB")
            items.addItems(s.p.get("downloads",[]))
            items.setCurrentRow(max(ix,0))
        def cancel():
            i=items.currentRow()
            if 0<=i<len(s.activeDownloads):list(s.activeDownloads)[i].cancel()
        timer=QTimer(d);timer.timeout.connect(update);timer.start(500);update()
        h=box(l);btn(h,"Cancelar activa",cancel)
        btn(h,"Borrar historial",lambda:s.p.update(downloads=[]));btn(h,"Cerrar",d.accept)
        d.exec();timer.stop();d.deleteLater()

    def download(s,r):
        view=QWebEngineView.forPage(r.page()) if r.page() else None
        parent=view.window() if view else s
        status=parent.findChild(QLabel,"transferStatus")
        def notify(message):
            if valid_widget(status):
                status.setText(message);status.show()
        def progress():
            total=r.totalBytes()
            notify("Descargando · %.1f MiB"%(r.receivedBytes()/1048576)+(" de %.1f MiB"%(total/1048576) if total>0 else ""))
        if status is not None:
            r.receivedBytesChanged.connect(progress)
            progress()
        folder=QTemporaryDir()
        if not folder.isValid():
            r.cancel()
            notify("No se pudo crear el directorio temporal.")
            return s.note("No se pudo crear el directorio temporal.")
        name=suggest_file(r.suggestedFileName(),r.url().toString(),r.mimeType())
        name=re.sub(r'[\x00-\x1f<>:"/\\|?*\u202a-\u202e]',"_",name)[:190].strip(". ") or "Archivo.bin"
        r.setDownloadDirectory(folder.path());r.setDownloadFileName("payload")
        expect_zip=artifact_url(r.url()) or name.lower().endswith(".zip") or r.mimeType()=="application/zip"
        origin=r.url().host() or "Archivo web"
        s.activeDownloads[r]=name;s.note("Descargando · "+name+"  ·  Ctrl+J")
        def done(state):
            if state not in (QWebEngineDownloadRequest.DownloadCompleted,QWebEngineDownloadRequest.DownloadCancelled,QWebEngineDownloadRequest.DownloadInterrupted):return
            s.activeDownloads.pop(r,None)
            def record(label):
                s.p["downloads"]=([origin+" · "+label]+s.p.get("downloads",[]))[:30]
                notify(label);s.note(label)
            try:
                if state!=QWebEngineDownloadRequest.DownloadCompleted:return record("Cancelada" if state==QWebEngineDownloadRequest.DownloadCancelled else r.interruptReasonString())
                path=Path(folder.path())/"payload"
                size=path.stat().st_size
                if size==0 or (r.totalBytes()>0 and size!=r.totalBytes()):return record("Archivo vacío o incompleto")
                ext=identify_file(path)
                if expect_zip and ext not in (".zip",".apk"):
                    return record("ZIP no válido · Comprueba la sesión, los permisos o la caducidad del enlace.")
                notify("Descarga recibida · Elige dónde guardar")
                if Path(name).suffix.lower() in (".apk",".wav") and ext!=Path(name).suffix.lower():return record("Formato incorrecto · "+name)
                proposal=name
                if weak_file(name):
                    with path.open("rb") as f:sample=f.read(16384)
                    kind=QMimeDatabase().mimeTypeForData(QByteArray(sample))
                    suffix=ext or ("."+kind.preferredSuffix() if kind.preferredSuffix() else "")
                    title=""
                    if re.match(br'\s*<(?:!doctype\s+html|html)\b',sample,re.I):
                        suffix=".html"
                        m=re.search(r'<title[^>]*>([^<]{1,140})</title>',sample.decode("utf8","replace"),re.I)
                        if m:title=re.sub(r'[\x00-\x1f<>:"/\\|?*\u202a-\u202e]',"-",html.unescape(m[1])).strip(". ")
                    stem=title or ("Archivo" if opaque_file(name) else Path(name).stem)
                    if suffix and suffix!=".bin":proposal=stem+suffix
                while True:
                    p=QFileDialog.getSaveFileName(parent if valid_widget(parent) else s,f"Guardar · {origin} · {size:,} bytes",proposal)[0]
                    if not p:return record("Cancelada · "+name)
                    if Path(p).suffix.lower()==".apk" and ext!=".apk":record("No se reconoce un APK válido");continue
                    target=QSaveFile(p)
                    try:
                        if not target.open(QIODevice.WriteOnly):raise OSError(target.errorString())
                        with path.open("rb") as f:
                            while chunk:=f.read(1048576):
                                if target.write(chunk)!=len(chunk):raise OSError(target.errorString())
                        if not target.commit():raise OSError(target.errorString())
                        break
                    except OSError as err:
                        target.cancelWriting()
                        if QMessageBox.warning(s,"Error al guardar",str(err),QMessageBox.Retry|QMessageBox.Cancel)==QMessageBox.Cancel:return record("Cancelada")
                record("Guardado · "+Path(p).name)
                finished_path(Path(p))
            except OSError as e:record(str(e))
            finally:folder.remove()
        r.stateChanged.connect(done)
        r.accept()

    def workspace(s):
        return (["local"] if s.mixed else [])+s.selected if s.stack.currentIndex()==1 else ["local"]

    def show_pair(s,keys):
        names=[n for n in keys if n in sites]
        if not names or ("local" in keys and len(keys)>2) or len(keys)>4 or len(set(names+s.order))>s.p.get("tabs",10):
            return s.note("Revisa las IA elegidas y el límite de pestañas.")
        for n in names:
            if n not in s.views:s.panel(n)
        s.mixed="local" in keys
        s.selected=names
        s.spot=None
        s.layout_web()

    def compare(s,n=None):
        keys=s.workspace()
        if "local" in keys and len(keys)>1:return s.note("En vista mixta se admite un agente y una IA web.")
        if len(keys)>=4:return s.note("Máximo cuatro paneles.")
        options=(["Agente local · "+s.agent["name"]] if "local" not in keys and len(keys)==1 else [])+[k for k in sites if k not in keys]
        k,ok=QInputDialog.getItem(s,"Dividir vista","Añadir junto a "+("tu agente" if keys==["local"] else " · ".join(keys)),options,0,False)
        if ok:s.show_pair(keys+[k if k in sites else "local"])

    def focus_panel(s,n):
        s.spot=None if s.spot==n else n
        s.layout_web()

    def layout_web(s):
        s.localSplit.hide()
        s.local.hide()
        s.local.setParent(s.placeholder)
        s.placeholder.layout().addWidget(s.local)
        for w,v in s.views.values():
            w.hide();w.setParent(s.web)
        if s.splitter:
            s.grid.removeWidget(s.splitter);s.splitter.hide();s.splitter.deleteLater()
        keys=(["local"] if s.mixed else [])+s.selected
        if s.spot not in keys or len(keys)<2:s.spot=None
        shown=[s.spot] if s.spot else keys
        vertical=s.p.get("vertical",False)
        s.splitter=QSplitter(Qt.Vertical if vertical or len(shown)>2 else Qt.Horizontal)
        s.grid.addWidget(s.splitter,0,0)
        def setup(sp,key):
            sp.setChildrenCollapsible(False);sp.setHandleWidth(6)
            sp.setSizes(s.p.get(key,[500,500]))
            sp.splitterMoved.connect(lambda *_:s.p.update({key:sp.sizes()}))
        for i,n in enumerate(shown):
            if len(shown)>2:
                if i%2==0:
                    row=QSplitter(Qt.Horizontal);s.splitter.addWidget(row)
                parent=row
            else:parent=s.splitter
            if n=="local":w=s.local
            else:
                s.wake(n)
                w=s.views[n][0]
                w.sidebarToggle.setVisible(i==0)
                w.expandButton.setVisible(len(keys)>1)
                breeze(w.expandButton,"view-restore" if s.spot else "view-fullscreen")
            parent.addWidget(w);w.show()
            if len(shown)>2 and i%2:setup(row,"row"+str(i//2))
        setup(s.splitter,"split"+str(vertical)+str(len(shown)))
        targets=s.recipients()
        for control in (s.promptButton,s.sendButton,s.query):control.setVisible(bool(targets))
        s.sendButton.setText("Enviar a "+str(len(targets)) if len(targets)>1 else "Enviar")
        s.sendButton.setToolTip(", ".join(targets))
        s.query.setPlaceholderText("Consulta para "+targets[0]+"…" if len(targets)==1 else "Consulta para las IA visibles…")
        s.layoutButton.parentWidget().layout().setAlignment(s.layoutButton,Qt.AlignLeft)
        s.stack.setCurrentIndex(1)
        s.refresh()

    def split_menu(s):
        m=QMenu(s)
        if s.spot:m.addAction("Restaurar paneles",lambda:s.focus_panel(s.spot))
        m.addAction("Dividir vista…  ·  Ctrl+Mayús+S",lambda:s.compare())
        if s.stack.currentIndex()==1:
            def rotate():
                s.p["vertical"]=not s.p.get("vertical",False);s.layout_web()
            m.addAction("Lado a lado" if s.p.get("vertical") else "Arriba y abajo",rotate)
            if len(s.workspace())>1:
                if not s.mixed:m.addAction("Invertir orden",lambda:s.show_pair(s.selected[::-1]))
                def pin():
                    pairs=s.p.setdefault("pairs",[])
                    entry=list(s.workspace())
                    if s.mixed:entry[0]="local:"+str(s.row["id"])
                    if entry not in pairs:pairs.append(entry)
                    s.save();s.note("Combinación guardada")
                m.addAction("Guardar combinación",pin)
                if s.mixed:
                    m.addAction("Ampliar agente",lambda:s.focus_panel("local"))
                    m.addAction("Solo agente local",lambda:s.open(s.key))
        for keys in s.p.get("pairs",[]):
            if keys[0].startswith("local:"):
                found=next(((k,i) for k,a in enumerate(s.d["agents"]) for i,r in enumerate(a["chats"]) if str(r["id"])==keys[0][6:]),None)
                if found is None:continue
                k,i=found
                def use(checked=False,agent=k,idx=i,names=keys[1:]):
                    if s.busy:return s.note("Detén primero la generación.")
                    s.open(agent);s.switch(idx);s.show_pair(["local"]+names)
                m.addAction("★  "+s.d["agents"][k]["name"]+" + "+" + ".join(keys[1:]),use)
            else:m.addAction("★  "+" + ".join(keys),lambda checked=False,names=keys:s.show_pair(names))
        if s.p.get("pairs"):m.addAction("Borrar combinaciones",lambda:s.p.update(pairs=[]))
        m.exec(QCursor.pos())

    def current_view(s):
        if s.stack.currentIndex()!=1:return None
        if s.mixed and s.local.isAncestorOf(QApplication.focusWidget()):return "local"
        return next((n for n in s.selected if s.views[n][0].isAncestorOf(QApplication.focusWidget())),s.spot or s.selected[0])

    def files(s,n=None):
        n=n or s.current_view()
        if n not in s.views:return s.note("Abre una IA web.")
        v=s.views[n][1];page=v.page()
        def choose(rows):
            if not rows:return s.note("No hay archivos ni código en los mensajes cargados.")
            d=QDialog(s);d.setWindowTitle("Archivos y código · "+n);d.resize(540,410)
            l=QVBoxLayout(d);items=QListWidget();l.addWidget(items)
            items.addItems(rows);items.setCurrentRow(0)
            h=box(l)
            def take(preview=False):
                i=items.currentRow()
                if i<0:return
                if preview and rows[i].startswith("Descargar"):return s.note("Elige un bloque HTML.")
                d.accept()
                def result(x):
                    if x==[]:return
                    if not x:return s.note("El bloque ya no está disponible.")
                    if not preview:return saveas(x[0],x[2])
                    if x[1]!="text/html":return s.note("Selecciona un bloque HTML.")
                    s.preview_html(n,x[2])
                page.runJavaScript("JSON.stringify(window.__docaiSelectFile?.("+str(i)+"))",1,unpack(result))
            btn(h,"Vista previa HTML",lambda:take(True))
            btn(h,"Guardar",take,"primary")
            items.itemDoubleClicked.connect(lambda *_:take())
            d.exec()
        page.runJavaScript(asset("files.js")+"\n;JSON.stringify(window.__docaiListFiles())",1,unpack(choose))

    def preview_html(s,n,htmltext):
        if n not in s.selected:return
        s.spot=n;s.layout_web()
        host=QWidget();l=QVBoxLayout(host);l.setContentsMargins(5,5,5,5)
        h=box(l);h.addWidget(QLabel("HTML · Vista estática"),1)
        btn(h,"Guardar",lambda:saveas("Vista.html",htmltext))
        def close():
            s.spot=None;s.layout_web()
        btn(h,"×",close,"icon").setToolTip("Cerrar vista previa")
        class Preview(QTextBrowser):
            def loadResource(self,*args):return QByteArray()
        view=Preview();view.setOpenLinks(False);view.setOpenExternalLinks(False)
        view.setHtml(htmltext);l.addWidget(view)
        s.splitter.addWidget(host);s.splitter.setSizes([500,500])

    def export_all(s,n=None):
        n=n or s.current_view()
        if not n:return saveas("Chat.md",s.markdown())
        if n=="local":return saveas("Chat.md",s.markdown())
        page=s.views[n][1].page()
        key="doc"+str(time.monotonic_ns())
        progress=QProgressDialog("Recorriendo la conversación…","Cancelar",0,0,s)
        progress.setWindowModality(Qt.WindowModal);progress.show()
        def stop():page.runJavaScript("window."+key+"?.cancel?.();delete window."+key,1)
        progress.canceled.connect(stop)
        def got(x):
            if progress.wasCanceled():return
            if isinstance(x,str) and x.startswith("wait"):
                progress.setLabelText(x[4:]+" mensajes")
                QTimer.singleShot(280,poll);return
            progress.reset();progress.deleteLater()
            if not x:
                stop();return s.note("No se encontraron mensajes accesibles.")
            s.review_chat(page,n,key,stop)
        def poll():
            if not progress.wasCanceled():
                page.runJavaScript("(()=>{const s=window."+key+";return !s||s.error?0:s.done?s.count:'wait'+s.phase+' · '+s.count})()",1,got)
        page.runJavaScript("("+asset("conversation.js")+")('"+key+"')",1,lambda *_:poll())

    def review_chat(s,page,n,key,stop):
        dialog=QDialog(s)
        dialog.setWindowTitle("Exportar conversación · "+n)
        dialog.setWindowModality(Qt.WindowModal)
        dialog.setAttribute(Qt.WA_DeleteOnClose)
        dialog.resize(760,720)
        layout=QVBoxLayout(dialog);layout.setContentsMargins(0,0,0,0)
        profile=QWebEngineProfile()
        preview=QWebEngineView(profile,dialog)
        profile.setParent(dialog)
        preview.page().setBackgroundColor(QColor("#191c20"))
        layout.addWidget(preview)
        timer=QTimer(dialog);timer.setSingleShot(True)
        data=bytearray()
        closed=False
        def close(*_):
            nonlocal closed
            closed=True;timer.stop()
            try:stop()
            except RuntimeError:pass
        def receive(chunk):
            if closed:return
            if chunk is False:return timer.start(100)
            if not isinstance(chunk,list) or len(chunk)!=2:
                dialog.reject();return s.note("La pestaña ha cambiado.")
            preview.page().runJavaScript("receive("+json.dumps(chunk[0])+","+json.dumps(bool(chunk[1]))+")")
            timer.start(0)
        def handle(msg):
            if closed:return
            if not msg:return timer.start(180)
            if msg[0]=="close":return dialog.reject()
            if msg[0]=="get":
                code="window."+key+"?.pull("+str(int(msg[1]))+","+str(int(msg[2]))+")"
                try:page.runJavaScript("JSON.stringify("+code+")",1,unpack(receive))
                except RuntimeError:dialog.reject()
                return
            if msg[0]!="save":return dialog.reject()
            data.extend(base64.b64decode(msg[3]))
            if not msg[4]:return timer.start(0)
            if msg[5]:QMessageBox.information(dialog,"Adjuntos",f"No se pudieron incluir {msg[5]} recursos. Se conserva el texto.")
            path=QFileDialog.getSaveFileName(dialog,"Guardar conversación",Path(msg[1]).name)[0]
            if path:
                f=QSaveFile(path)
                if f.open(QIODevice.WriteOnly) and f.write(bytes(data))==len(data) and f.commit():
                    dialog.accept();return s.note("Conversación guardada")
                f.cancelWriting()
            data.clear()
            preview.page().runJavaScript("ready('No se pudo guardar. Elige otra ubicación.')" if path else "ready()")
            timer.start(180)
        def loaded(ok):
            if closed:return
            if not ok:return dialog.reject()
            preview.page().runJavaScript("init("+json.dumps(n)+","+json.dumps(s.p.get("user","Maestro"))+")")
            timer.start(40)
        dialog.finished.connect(close)
        timer.timeout.connect(lambda:preview.page().runJavaScript("JSON.stringify(next())",unpack(handle)))
        preview.loadFinished.connect(loaded)
        dialog.show()
        preview.setHtml(asset("export.html").replace("/*MARKED*/",asset("marked.js")),QUrl("https://docai.invalid/"))

    def drop(s, n):
        s.order.remove(n)
        s.inactive.pop(n,None)
        s.eligible.discard(n)
        s.probing.discard(n)
        if n not in s.views: return s.refresh()
        w, v = s.views.pop(n)
        w.hide()
        w.deleteLater()
        if n not in s.selected: return s.refresh()
        s.selected.remove(n)
        if not s.selected and s.mixed:return s.open(s.key)
        if not s.selected and s.views:
            s.selected = [next(iter(s.views))]
        if s.selected:
            s.layout_web()
        else:
            s.refresh()
            s.localSplit.show()
        s.mixed=False;s.spot=None
        s.placeholder.layout().addWidget(s.local);s.local.show()
        s.stack.setCurrentIndex(0)

    def trim_cache(s,keep=None):
        for file in (data/"kv-windows").glob("*.kv*"):
            if file!=keep:
                try: file.unlink()
                except OSError: s.note("No se pudo borrar la caché")

    def tab_menu(s,pos):
        item=s.list.itemAt(pos)
        if not item or item.data(256) not in s.order: return
        n=item.data(256)
        cfg=s.d["web"].setdefault(n,{})
        menu=QMenu(s)
        pin=menu.addAction("Permitir suspensión" if cfg.get("pin") else "Mantener activa")
        menu.addAction("Añadir a vista dividida",lambda:s.show_pair(list(dict.fromkeys(s.workspace()+[n]))))
        close=menu.addAction("Cerrar pestaña")
        action=menu.exec(s.list.mapToGlobal(pos))
        if action==pin:
            cfg["pin"]=not cfg.get("pin")
            if cfg["pin"] and n in s.views: s.wake(n)
            s.refresh()
            s.save()
        elif action==close: s.drop(n)

    def low_memory(s,extra=0):
        reserve=s.p.get("reserve",1024)
        if not reserve or os.name!="nt": return False
        import ctypes
        buf=ctypes.create_string_buffer(64)
        ctypes.c_uint32.from_buffer(buf).value=64
        if not ctypes.windll.kernel32.GlobalMemoryStatusEx(ctypes.byref(buf)): return False
        return ctypes.c_uint64.from_buffer(buf,16).value<reserve*1048576+extra

    def wake(s,n):
        s.inactive.pop(n,None)
        s.eligible.discard(n)
        s.views[n][1].page().setLifecycleState(QWebEnginePage.LifecycleState.Active)

    def protected(s,n,p):
        return ((n in s.selected and s.stack.currentIndex()==1) or p.isVisible() or
                p.isLoading() or p.recentlyAudible() or s.d["web"][n].get("pin") or s.d["web"][n].get("compatible"))

    def freeze_tabs(s):
        state=QWebEnginePage.LifecycleState
        pressure=s.low_memory()
        if pressure and not s.busy and not s.warming: s.stop()
        minutes=s.p.get("freeze",5)
        sleep=s.p.get("hibernate",0)
        now=time.monotonic()
        for n,(_,v) in list(s.views.items()):
            p=v.page()
            if p.lifecycleState()==state.Discarded: continue
            if s.protected(n,p) or not (minutes or sleep):
                s.wake(n)
                continue
            stamp=s.inactive.setdefault(n,now)
            discard=sleep and now-stamp>=(60 if pressure else sleep*60)
            freeze=minutes and now-stamp>=(30 if pressure else minutes*60)
            if not (discard or freeze): continue
            if p.lifecycleState()==state.Frozen:
                if discard and n in s.eligible and p.recommendedState()==state.Discarded:
                    p.setLifecycleState(state.Discarded)
                    s.refresh()
                continue
            if n in s.probing: continue
            s.probing.add(n)
            def checked(ok,n=n,p=p,stamp=stamp,url=p.url(),discard=discard,freeze=freeze):
                s.probing.discard(n)
                if not ok or n not in s.views or s.views[n][1].page()!=p or s.inactive.get(n)!=stamp or p.url()!=url or s.protected(n,p): return
                s.eligible.add(n)
                if discard and p.recommendedState()==state.Discarded: p.setLifecycleState(state.Discarded)
                elif freeze: p.setLifecycleState(state.Frozen)
                s.refresh()
            p.runJavaScript(asset("tab-safe.js"),1,checked)

    def recipients(s):
        return [n for n in s.selected if n!=REPO and (not s.spot or s.spot==n)]

    def share(s):
        targets=s.recipients()
        if not targets or s.stack.currentIndex()!=1:return
        q = s.query.text().strip()
        if (
            not q
            or QMessageBox.question(
                s, "Consulta compartida", "¿Enviar a " + ", ".join(targets) + "?"
            )
            != QMessageBox.Yes
        ):
            return
        for n in targets:
            s.broadcast(n, q, 0)

    def broadcast(s, n, q, phase):
        if n not in s.views:
            return

        def result(x):
            if x == "filled" and phase == 0:
                QTimer.singleShot(500, lambda: s.broadcast(n, q, 1))
            elif x == "clicked":
                s.d["history"].append([n, q])
                s.save()
                s.note(n + " · Enviado")
            else:
                s.note(n + " · Completa el envío manualmente.")

        s.views[n][1].page().runJavaScript(
            "("
            + asset("send.js")
            + ")("
            + json.dumps(sites[n].split("/")[0])
            + ","
            + json.dumps(q)
            + ","
            + str(phase)
            + ")",
            result,
        )

    def edit(s, a):
        if s.busy:
            return
        d = QDialog(s)
        d.setWindowTitle("Agente local")
        d.resize(610,min(770,s.screen().availableGeometry().height()-90))
        outer=QVBoxLayout(d);scroll=QScrollArea();scroll.setWidgetResizable(True)
        body=QWidget();scroll.setWidget(body);outer.addWidget(scroll);f=QFormLayout(body)
        fields = {}
        for k, t in [
            ("name", "Nombre"),
            ("persona", "Personalidad"),
            ("description","Descripción"),("scenario","Escenario"),("examples","Ejemplos"),("greeting","Saludo"),
            ("rules", "Instrucciones"),
            ("memory", "Memoria"),
        ]:
            v = (a or {}).get(k, "")
            fields[k] = QLineEdit(v) if k == "name" else QPlainTextEdit(v)
            if k!="name":fields[k].setFixedHeight(86)
            f.addRow(t, fields[k])
        fav = QCheckBox("Mostrar en Favoritas")
        fav.setChecked((a or {}).get("fav", True))
        f.addRow(fav)
        btn(outer, "Guardar", d.accept, "primary")
        if d.exec() and fields["name"].text().strip():
            if a is None:
                a = dict(chats=[])
                s.d["agents"].append(a)
            a.update(
                {
                    k: v.text().strip() if k == "name" else v.toPlainText()
                    for k, v in fields.items()
                }
            )
            a["fav"] = fav.isChecked()
            s.open(next(i for i, j in enumerate(s.d["agents"]) if j is a))
            s.refresh()
            s.save()

    def paste(s, t):
        if s.stack.currentIndex() and not s.mixed:
            s.query.setText(t)
        else:
            s.input.insertPlainText(t)

    def history(s):
        d = QDialog(s)
        d.resize(760, 560)
        d.setWindowTitle("Historial")
        l = QVBoxLayout(d)
        v = QListWidget()
        l.addWidget(v)
        for n, q in s.d["history"] + [
            (a["name"], q)
            for a in s.d["agents"]
            for r in a["chats"]
            for q in r["turns"][::2]
        ]:
            i = QListWidgetItem(n + "   ·   " + q[:85])
            i.setData(256, q)
            v.addItem(i)
        v.itemDoubleClicked.connect(lambda i: (s.paste(i.data(256)), d.accept()))
        d.exec()

    def library(s,web=False):
        d = QDialog(s)
        d.setWindowTitle("Biblioteca de prompts")
        d.resize(620, 520)
        l = QVBoxLayout(d)
        v = QListWidget()
        l.addWidget(v)
        p = s.d["prompts"]
        title = QLineEdit()
        title.setPlaceholderText("Categoría   /   Título")
        l.addWidget(title)
        body = QPlainTextEdit()
        l.addWidget(body)
        for n, t in p:
            v.addItem(n)
        v.currentRowChanged.connect(
            lambda i: (title.setText(p[i][0]), body.setPlainText(p[i][1]))
        )

        def add():
            if title.text() and body.toPlainText():
                p.append([title.text(), body.toPlainText()])
                v.addItem(title.text())
                s.save()

        h = box(l)
        btn(h, "Guardar copia", add)
        def insert():
            if web:s.query.setText(body.toPlainText());s.query.setFocus()
            else:s.paste(body.toPlainText())
            d.accept()
        btn(h,"Insertar",insert,"primary")
        d.exec()

    def apply_look(s,name,accent,update=True):
        s.scheme=s.js.evaluate(asset("theme.js")).call([str(name),str(accent)]).toVariant()
        s.colors=c=s.scheme["colors"]
        def styled(src):
            text=asset(src)
            for k,v in c.items():text=text.replace("@"+k,v)
            return text
        app=QApplication.instance()
        pal=app.palette()
        for role,key in dict(Window="bg",WindowText="fg",Base="base",AlternateBase="panel",Button="panel",ButtonText="fg",Text="fg",PlaceholderText="muted",Highlight="accent",HighlightedText="ink",Link="link",ToolTipBase="panel",ToolTipText="fg").items():
            pal.setColor(getattr(QPalette,role),QColor(c[key]))
        app.setPalette(pal)
        app.setStyleSheet(styled("style.qss"))
        s.render=s.js.evaluate(styled("chat.js"))
        if not update:return
        s.refresh()
        for b in s.findChildren(QPushButton):
            if b.property("sideToggle"):s.sync_button(b)
            elif b.property("breeze"):breeze(b,b.property("breeze"))
        if hasattr(s,"row"):
            bar=s.chat.verticalScrollBar();pos=bar.value();end=pos+30>=bar.maximum()
            s.draw([s.question] if s.busy else [])
            if s.busy:s.stream()
            if not end:bar.setValue(pos)

    def appearance(s):
        d=QDialog(s);d.setWindowTitle("DOC.AI");d.resize(460,300)
        layout=QVBoxLayout(d);layout.setContentsMargins(22,22,22,22);layout.setSpacing(14)
        title=QLabel("Apariencia");title.setObjectName("sectionTitle");layout.addWidget(title)
        line=box(layout);line.addWidget(QLabel("Tema"))
        theme=QComboBox();theme.addItems(s.scheme["names"]);theme.setCurrentText(s.scheme["name"]);line.addWidget(theme,1)
        layout.addWidget(QLabel("Color de acento"));colors=box(layout);colors.setSpacing(8)
        line=box(layout)
        field=QLineEdit(s.colors["accent"]);field.setAccessibleName("Color hexadecimal");field.setMaxLength(7);line.addWidget(field,1)
        custom=s.p.get("accent","")
        def preview(c):
            nonlocal custom
            custom=c
            s.apply_look(theme.currentText(),custom)
            field.setText(s.colors["accent"])
        theme.currentTextChanged.connect(lambda _:preview(custom))
        for c in s.scheme["swatches"]:
            b=btn(colors,"",lambda c=c:preview(c));b.setFixedSize(32,32)
            b.setAccessibleName(c);b.setToolTip(c)
            b.setStyleSheet("QPushButton{background:"+c+";border:2px solid transparent;border-radius:16px;padding:0;min-height:28px;max-height:28px;}QPushButton:hover,QPushButton:focus{border-color:palette(window-text);}")
        colors.addStretch()
        def commit():
            c=field.text()
            if c==s.colors["accent"]:return
            if len(c)==7 and c.startswith("#") and QColor.isValidColorName(c):preview(c)
            else:field.setText(s.colors["accent"])
        field.editingFinished.connect(commit)
        def pick():
            color=QColorDialog.getColor(QColor(s.colors["accent"]),d,"Acento",QColorDialog.DontUseNativeDialog)
            if color.isValid():preview(color.name())
        btn(line,"Elegir color…",pick);btn(line,"Usar el del tema",lambda:preview(""))
        sample=QFrame();sample.setObjectName("sample");sl=QVBoxLayout(sample);sl.setContentsMargins(14,14,14,14)
        name=QLabel("DOC.AI   ·   Vista previa");name.setObjectName("sampleName");sl.addWidget(name)
        sl.addWidget(QLabel("Las páginas web conservan su propio tema."));layout.addWidget(sample)
        buttons=box(layout);buttons.addStretch()
        btn(buttons,"Cancelar",d.reject);btn(buttons,"Guardar",d.accept,"primary")
        for b in d.findChildren(QPushButton):b.setAutoDefault(False)
        if d.exec():
            commit();s.p.update(theme=theme.currentText(),accent=custom);s.save()
        else:s.apply_look(s.p.get("theme",""),s.p.get("accent",""))

    def settings(s):
        d = QDialog(s)
        d.setWindowTitle("Ajustes   /   DOC.AI")
        layout=QVBoxLayout(d)
        tabs=QTabWidget();layout.addWidget(tabs)
        def section(title):
            scroll=QScrollArea();scroll.setWidgetResizable(True)
            body=QWidget();scroll.setWidget(body);tabs.addTab(scroll,title)
            form=QFormLayout(body);form.setSpacing(10)
            return form
        d.resize(590,min(610,s.screen().availableGeometry().height()-80))
        f=section("General");resources=section("Rendimiento");engine=section("Inferencia");cards=section("Datos")
        s.updates.page(section("Actualizaciones"))
        f.addRow("Apariencia",QPushButton("Tema y color de acento…",clicked=s.appearance))
        opts = {}
        user = QLineEdit(s.p.get("user", "Maestro"))
        f.addRow("Tu nombre", user)
        for k, n, b, lo, hi in [
            ("ctx", "Contexto", 4096, 512, 65536),
            ("limit", "Salida máxima", 1024, 16, 32768),
            ("primeBytes","Adelanto máximo en bytes",2048,256,4096),
            ("threads", "Hilos", THREADS, 1, 64),
            ("idle", "Descargar tras (min)", 5, 0, 120),
            ("freeze","Suspender (min)",5,0,120),
            ("hibernate","Hibernar y recargar (min)",0,0,240),
            ("reserve","Reserva RAM (MiB)",1024,0,16384),
            ("tabs", "Pestañas abiertas", 10, 1, 40),
        ]:
            v = QSpinBox()
            v.setRange(lo, hi)
            v.setValue(s.p.get(k, b))
            opts[k] = v
            group=f if k=="tabs" else engine if k in ("ctx","limit","threads","primeBytes") else resources
            group.addRow(n,v)
        start = QComboBox()
        start.addItems(["Abiertas y favoritas","También otras IA","También agentes"])
        start.setCurrentIndex({1:1,3:2}.get(s.p.get("start"),0))
        f.addRow("Inicio", start)
        r = QComboBox()
        r.addItems(["Automático", "Activado", "Desactivado"])
        r.setCurrentIndex(s.p.get("reason", 2))
        engine.addRow("Razonamiento", r)
        mtp = QCheckBox("MTP para Qwen 3.5 compatible")
        mtp.setChecked(s.p.get("mtp", False))
        engine.addRow(mtp)
        toggles={}
        for key,label in [("barBottom","Barra de navegación web abajo"),("primeHistory","Incluir el inicio del historial en el adelanto"),("prime","Adelantar instrucciones durante la precarga"),("resumeLocal","Reabrir el último chat si estaba visible al salir"),("restore","Recuperar pestañas y abrir la última vista dividida"),("warm","Precargar modelo al abrir el chat"),("diskKV","Caché KV en disco · CPU, sin cifrar")]:
            toggles[key]=QCheckBox(label)
            toggles[key].setChecked(s.p.get(key,key in ("restore","prime","warm","resumeLocal")))
            group=f if key in ("barBottom","resumeLocal","restore") else resources if key in ("warm","diskKV") else engine
            group.addRow(toggles[key])
        warning=QLabel("Con 0 se desactiva el temporizador correspondiente. La hibernación puede descartar borradores.")
        warning.setWordWrap(True);resources.addRow(warning)
        def imp():
            old=s.p.get("user","Maestro")
            s.import_agents()
            if old!=s.p.get("user","Maestro"):user.setText(s.p["user"])
        actions=QHBoxLayout();cards.addRow("Fichas de agentes",actions)
        btn(actions,"Importar…",imp)
        def export():
            cards=[{k:a.get(k,"") for k in FIELDS} for a in s.d["agents"]]
            items=["Todos · colección de escritorio"]+[f"{i+1}. {a['name']} · Android y escritorio" for i,a in enumerate(cards)]
            choice,ok=QInputDialog.getItem(d,"DOC.AI","Exportar con memoria y foto",items,0,False)
            if not ok:return
            idx=items.index(choice)
            root=as_v2(cards[idx-1]) if idx else dict(format="DOC.AI-agents",agents=cards)
            saveas("Agente.json" if idx else "Agentes.json",json.dumps(root,ensure_ascii=False))
        btn(actions,"Exportar…",export)
        info=QLabel("Importa agentes de ChatterUI o DOC.AI. Las fichas exportadas incluyen la foto y la memoria.")
        info.setWordWrap(True);cards.addRow(info)
        bar=QHBoxLayout();layout.addLayout(bar);bar.addStretch()
        btn(bar,"Cancelar",d.reject);btn(bar,"Guardar",d.accept,"primary")
        if d.exec():
            if opts["limit"].value() >= opts["ctx"].value():
                return s.note(
                    "La salida debe ser menor que el contexto. Ajustes descartados."
                )
            for panel,_ in s.views.values():panel.layout().setDirection(QBoxLayout.BottomToTop if toggles["barBottom"].isChecked() else QBoxLayout.TopToBottom)
            old_idle=s.p.get("idle",5)
            s.p.update({k:v.isChecked() for k,v in toggles.items()})
            if not s.p["diskKV"] and not s.busy: s.trim_cache()
            s.p.update({k: v.value() for k, v in opts.items()})
            s.p.update(
                start=(0,1,3)[start.currentIndex()],
                reason=r.currentIndex(),
                mtp=mtp.isChecked(),
                user=user.text(),
            )
            if s.timer.isActive() and s.p["idle"]!=old_idle:
                s.timer.start(s.p["idle"]*60000)
            s.freeze_tabs()
            s.save()

    def import_agents(s):
        path=QFileDialog.getOpenFileName(s,"Importar fichas","","ChatterUI y DOC.AI (*.zip *.json *.docai)")[0]
        if not path:return
        try:cards=read_cards(path)
        except Exception:
            QMessageBox.warning(s,"DOC.AI","Comprueba el ZIP v1 de ChatterUI o las fichas DOC.AI.")
            return
        d=QDialog(s);d.setWindowTitle("Importar agentes");d.resize(560,490)
        layout=QVBoxLayout(d)
        layout.addWidget(QLabel("El perfil opcional sustituye tu nombre y foto. Se conservarán tus agentes."))
        scroll=QScrollArea();scroll.setWidgetResizable(True);layout.addWidget(scroll)
        body=QWidget();scroll.setWidget(body);l=QVBoxLayout(body)
        names={a["name"].casefold() for a in s.d["agents"]};seen=names.copy()
        boxes=[]
        def review(a):
            detail=QDialog(d);detail.setWindowTitle(a["name"]);detail.resize(500,460)
            v=QVBoxLayout(detail);text=QPlainTextEdit();text.setReadOnly(True)
            text.setPlainText("\n\n".join(a[k] for k in FIELDS[1:-1] if a.get(k)))
            v.addWidget(text);btn(v,"Volver",detail.accept);detail.exec()
        for a in cards:
            row=QHBoxLayout();l.addLayout(row)
            user=a.get("userProfile");key=a["name"].casefold();dup=key in seen
            check=QCheckBox(("Perfil · " if user else "")+a["name"]+(" · Repetido" if dup and not user else ""))
            check.setChecked(not user and not dup);boxes.append(check);row.addWidget(check,1)
            if a.get("photo"):
                pic=QPixmap();pic.loadFromData(base64.b64decode(a["photo"]));check.setIcon(QIcon(pic));check.setIconSize(QSize(36,36))
            if not user:
                seen.add(key);btn(row,"Revisar",lambda a=a:review(a))
        l.addStretch()
        model=QLineEdit();model.setPlaceholderText("Modelo opcional");layout.addWidget(model)
        btn(layout,"Elegir modelo común",lambda:model.setText(QFileDialog.getOpenFileName(d,"Modelo","","GGUF (*.gguf)")[0]))
        actions=QHBoxLayout();layout.addLayout(actions)
        btn(actions,"Cancelar",d.reject);btn(actions,"Importar selección",d.accept,"primary")
        if not d.exec():return
        selected=[a for a,b in zip(cards,boxes) if b.isChecked()]
        if sum(bool(a.get("userProfile")) for a in selected)>1:return s.note("Selecciona un solo perfil")
        count=0
        for a in selected:
            if a.pop("userProfile",False):
                s.p.update(user=a["name"],photo=a.get("photo",""));continue
            base_name=a["name"];i=2
            while a["name"].casefold() in names:
                a["name"]=f"{base_name} ({i})";i+=1
            names.add(a["name"].casefold())
            s.d["agents"].append(dict(a,chats=[],fav=False,model=model.text()));count+=1
        s.save();s.refresh();s.note(f"Agentes importados · {count}")


def init():
    app = QApplication(sys.argv)
    app.setStyle("Fusion")
    app.setWindowIcon(QIcon(str(base / "docai.png")))
    from PySide6.QtGui import QFontDatabase,QFont
    families=QFontDatabase.applicationFontFamilies(QFontDatabase.addApplicationFont(str(base/"assets"/"publicsans.ttf")))
    if families:app.setFont(QFont(families[0],10))
    return app


if __name__ == "__main__":
    app = init()
    lock=QLockFile(str(data/"instance.lock"))
    if not lock.tryLock(100):
        QMessageBox.warning(None,"DOC.AI","Perfil ocupado o sin permiso de escritura. Cierra la otra instancia.")
        sys.exit(1)
    try:
        w = Window()
    except Exception:
        traceback.print_exc()
        QMessageBox.critical(None,"DOC.AI","No se pudo abrir el perfil. Revisa Datos/errores.log y las copias de seguridad.")
        sys.exit(1)
    w.show()
    result=app.exec()
    w.store.db.close()
    lock.unlock()
    sys.exit(result)
