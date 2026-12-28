// Markdown in a plain JS engine. No DOM, network access or user-supplied HTML.
if (!String.prototype.trimRight) String.prototype.trimRight=function(){return this.replace(/\s+$/,"");};
if (!String.prototype.trimLeft) String.prototype.trimLeft=function(){return this.replace(/^\s+/,"");};
(function(){
    var r = new marked.Renderer(), offset=0;
    function esc(s) {
        return String(s).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/"/g,'&quot;');
    }
    r.html = function(s) {return esc(s);};
    r.image = function(url,title,alt) {return '<i>'+esc(alt||'Imagen')+'</i>';};
    r.link = function(url,title,text) {
        return /^https:\/\//i.test(url) ? '<a style="color:@link" href="'+esc(url)+'">'+text+'</a>' : text;
    };
    r.table = function(h,b) {return '<table width="100%" border="0" cellpadding="8" cellspacing="1" bgcolor="@line">'+h+b+'</table>';};
    r.tablecell = function(t,f) {
        return '<td align="'+(f.align||'left')+'" bgcolor="'+(f.header?'@tint':'@panel')+'">'+
            (f.header?'<b><font color="@link">'+t+'</font></b>':t)+'</td>';
    };
    r.code = function(s,lang) {
        var title=lang?'<div style="font-size:12px;color:@muted">'+esc(lang.split(/\s/)[0])+'&nbsp; &nbsp; · &nbsp; &nbsp;</div>':'';
        var index=offset+format.codes.length;
        format.codes.push(s);
        title+='<a href="doccode:'+index+'" style="color:@link;font-size:12px;text-decoration:none">Copiar código</a>';
        return '<table width="100%" bgcolor="@base" cellpadding="10" cellspacing="0"><tr><td>'+title+
               '<pre style="color:@fg;font-family:monospace">'+esc(s)+'</pre></td></tr></table>';
    };
    r.codespan = function(s) {return '<code style="background-color:@base;color:@link">'+s+'</code>';};
    r.blockquote = function(s){return '<blockquote style="color:@muted">'+s+'</blockquote>';};
    r.checkbox = function(checked){return checked?'☑ ':'☐ ';};
    r.heading = function(s,n) {return '<p style="font-weight:bold;font-size:'+[0,23,20,18,17,16,16][n]+'px;margin-top:12px;margin-bottom:5px">'+s+'</p>';};
    function format(source,first) {
        offset=first||0; format.codes=[];
        return marked.parse(source,{renderer:r,gfm:true,breaks:true,mangle:false,headerIds:false});
    }
    return format;
})()
