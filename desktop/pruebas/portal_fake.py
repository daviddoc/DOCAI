"""Portal simulado de una sesión D-Bus de pruebas, nunca el portal del usuario."""
import sys
from pathlib import Path
from gi.repository import Gio, GLib

conn=Gio.bus_get_sync(Gio.BusType.SESSION,None)
assert conn.call_sync("org.freedesktop.DBus","/org/freedesktop/DBus","org.freedesktop.DBus","RequestName",
    GLib.Variant("(su)",("org.freedesktop.portal.Desktop",4)),GLib.VariantType.new("(u)"),Gio.DBusCallFlags.NONE,3000,None).unpack()[0]==1
xml="""<node>
<interface name="org.freedesktop.portal.FileChooser">
 <property name="version" type="u" access="read"/>
 <method name="OpenFile"><arg type="s" direction="in"/><arg type="s" direction="in"/><arg type="a{sv}" direction="in"/><arg type="o" direction="out"/></method>
 <method name="SaveFile"><arg type="s" direction="in"/><arg type="s" direction="in"/><arg type="a{sv}" direction="in"/><arg type="o" direction="out"/></method>
</interface>
<interface name="org.freedesktop.portal.Settings">
 <property name="version" type="u" access="read"/>
 <method name="ReadAll"><arg type="as" direction="in"/><arg type="a{sa{sv}}" direction="out"/></method>
</interface></node>"""
node=Gio.DBusNodeInfo.new_for_xml(xml)
calls=[]
for filename in ("docai-portal-model.gguf","docai-portal-a.txt","docai-portal-b.txt"):
    (Path.home()/filename).touch()
def dispatch(connection,sender,path,iface,method,params,invocation):
    if method=="ReadAll":
        invocation.return_value(GLib.Variant("(a{sa{sv}})",({},)))
        return
    _,title,opts=params.unpack()
    index=len(calls)
    calls.append((method,title,opts))
    print("Portal",method,title,"multiple",opts.get("multiple"),flush=True)
    token=opts.get("handle_token","docai"+str(index))
    req="/org/freedesktop/portal/desktop/request/"+sender[1:].replace(".","_")+"/"+token
    invocation.return_value(GLib.Variant("(o)",(req,)))
    expected=[("OpenFile",["/tmp/docai-portal-model.gguf"]),("SaveFile",["/tmp/docai-portal-chat.md"]),("OpenFile",[]),("OpenFile",["/tmp/docai-portal-a.txt","/tmp/docai-portal-b.txt"])]
    if index>=len(expected) or method!=expected[index][0] or (index==3 and not opts.get("multiple")):
        print("Solicitud inesperada",method,index,flush=True)
        sys.exit(2)
    files=expected[index][1]
    result={"uris":GLib.Variant("as",[(Path.home()/Path(f).name).as_uri() for f in files])} if files else {}
    def reply():
        connection.emit_signal(sender,req,"org.freedesktop.portal.Request","Response",GLib.Variant("(ua{sv})",(0 if files else 1,result)))
        return False
    GLib.timeout_add(100,reply)

def prop(*args):
    return GLib.Variant("u",4)
for iface in node.interfaces:
    conn.register_object("/org/freedesktop/portal/desktop",iface,dispatch,prop,None)
print("LISTO",flush=True)
GLib.MainLoop().run()
