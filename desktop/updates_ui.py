from pathlib import Path
import json,time,sys,os,re
from PySide6.QtWidgets import QCheckBox,QPushButton,QLabel,QTextBrowser,QMessageBox
from PySide6.QtCore import QTimer,QProcess,QSettings,QUrl,QLocale,QDate,Qt
from PySide6.QtGui import QDesktopServices,QTextDocument
from updates import WEB
base=Path(__file__).resolve().parent
info=json.loads((base/'assets/build.json').read_text('utf8'))
class Updates:
 def __init__(self,w):
  self.w=w;self.new={};self.form=None;self.proc=None
  self.banner=QPushButton('');self.banner.clicked.connect(self.install)
  w.statusBar().addPermanentWidget(self.banner);self.banner.hide()
  if info['compilacion']:
   self.timer=QTimer(w)
   self.timer.timeout.connect(lambda:self.check(False))
   self.timer.start(900000)
   QTimer.singleShot(12000,lambda:self.check(False))
   from PySide6.QtWidgets import QApplication
   QApplication.instance().applicationStateChanged.connect(self.resume)
 def resume(self,state):
  if state==Qt.ApplicationActive and self.w.isVisible():self.check(False)
 def automatic(self,on):
  self.w.p['autoUpdates']=on
  self.w.save()
 def page(self,form):
  self.form=form
  form.destroyed.connect(lambda *_:setattr(self,'form',None))
  form.addRow(QLabel(info['descripcion']))
  auto=QCheckBox('Buscar automáticamente cada 6 horas')
  auto.setChecked(getattr(self.w,'p',{}).get('autoUpdates',True))
  auto.setEnabled(bool(info['compilacion']))
  auto.toggled.connect(self.automatic)
  form.addRow(auto)
  self.msg=QLabel();self.msg.setTextFormat(Qt.PlainText);self.msg.setWordWrap(True);form.addRow(self.msg)
  self.notes=QTextBrowser();self.notes.setOpenLinks(False);self.notes.hide();form.addRow(self.notes)
  self.btn=QPushButton('Actualizar y reiniciar',clicked=self.install);form.addRow(self.btn);self.btn.hide()
  form.addRow(QPushButton('Buscar actualizaciones',clicked=lambda:self.check(True)))
  form.addRow(QPushButton('Ver las versiones en GitHub',clicked=lambda:QDesktopServices.openUrl(QUrl(WEB))))
  self.refresh()
 def refresh(self):
  if not self.new:return
  text='Versión '+self.new['version']+' disponible'
  self.banner.setText(text+' · Actualizar y reiniciar');self.banner.show()
  if self.form is not None:
   date=QLocale('es_ES').toString(QDate.fromString(self.new['date'],'yyyy-MM-dd'),"d 'de' MMMM 'de' yyyy")
   self.msg.setText(text+' · '+date+' · %.1f MB'%(self.new['size']/1048576))
   self.notes.document().setMarkdown(re.sub(r'!\[[^\]]*\]\([^)]*\)','[imagen]',self.new['notes']),QTextDocument.MarkdownFeature.MarkdownNoHTML)
   self.notes.show();self.btn.show()
 def install(self):
  if self.new and QMessageBox.question(self.w,'Actualizar','¿Actualizar y reiniciar DOC.AI?')==QMessageBox.Yes:self.check(True,True)
 def status(self,text):
  if self.form is not None:self.msg.setText(text)
  if self.banner.isVisible():self.banner.setText(text)
 def check(self,manual,install=False):
  if not info['compilacion']:return self.status('Compilación local sin actualizaciones.')
  if self.proc:return
  if not manual and not self.w.p.get('autoUpdates',True):return
  if install and (self.w.busy or self.w.warming or self.w.activeDownloads):
   return QMessageBox.information(self.w,'DOC.AI','Espera a que terminen las tareas y descargas.')
  prefs=QSettings(str(base.parent/'Datos'/'updates.ini'),QSettings.IniFormat)
  if not manual and time.time()-int(prefs.value('last',0))<21600:return
  prefs.setValue('last',int(time.time()))
  if manual:self.status('Buscando actualizaciones…')
  exe=base.parent/'DOC.AI.exe'
  args=[str(base/'updates.py'),'install' if install else 'check',info['version'],'windows']
  if install:args.extend([self.new['version'],str(exe),str(os.getpid())])
  if install:self.w.setEnabled(False)
  proc=self.proc=QProcess(self.w)
  def result():
   while proc.canReadLine():
    x=json.loads(bytes(proc.readLine()))
    if 'progress' in x:self.status(x['progress'])
    elif 'error' in x:
     if manual:self.status(x['error'])
     if install:QMessageBox.warning(self.w,'Actualizar',x['error'])
    elif 'restart' in x:
     self.status('Reiniciando…')
     from PySide6.QtWidgets import QApplication
     if self.w.close():QApplication.quit()
    elif x:self.new=x;self.refresh()
    elif manual:self.status('Tienes la última versión ('+info['version']+').')
  def done(*_):
   if install:self.w.setEnabled(True)
   if self.proc is proc:self.proc=None;proc.deleteLater()
  proc.readyReadStandardOutput.connect(result)
  proc.finished.connect(done)
  proc.errorOccurred.connect(lambda *_:(self.status('Error al iniciar el actualizador') if manual else None,done()))
  proc.start(str(base/"python.exe") if os.name=="nt" else sys.executable,args)
