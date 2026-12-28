// One palette generator for both Qt frontends. Only validated RGB values enter CSS.
(function(name,custom){
var themes={
"Breeze Dark":["#202326","#1b1e20","#141618","#292c30","#fcfcfc","#3daee9"],
"Breeze Light":["#eff0f1","#e3e5e7","#ffffff","#ffffff","#232629","#2980b9"],
"Nord":["#2e3440","#272d38","#242933","#3b4252","#eceff4","#88c0d0"],
"Dracula":["#282a36","#21222c","#191a23","#343646","#f8f8f2","#bd93f9"],
"Grafito":["#171717","#101010","#0c0c0c","#222222","#f4f4f4","#dddddd"],
"Medianoche":["#0d1525","#090f1b","#060b14","#17243a","#e4edff","#70e1c0"]
};
var names=Object.keys(themes);
if(names.indexOf(name)<0)name=names[0];
var p=themes[name], bg=p[0],side=p[1],base=p[2],panel=p[3],fg=p[4];
var a=/^#[0-9a-f]{6}$/i.test(custom)?custom:p[5];
function rgb(h){return [1,3,5].map(function(i){return parseInt(h.substr(i,2),16);});}
function mix(x,y,t){
 var b=rgb(y);
 return '#'+rgb(x).map(function(v,i){return ('0'+Math.round(v*(1-t)+b[i]*t).toString(16)).slice(-2);}).join('');
}
function lum(h){var r=rgb(h).map(function(v){v/=255;return v<=.04045?v/12.92:Math.pow((v+.055)/1.055,2.4);});return .2126*r[0]+.7152*r[1]+.0722*r[2];}
function contrast(x,y){x=lum(x);y=lum(y);return (Math.max(x,y)+.05)/(Math.min(x,y)+.05);}
var ink=lum(a)>.179?'#000000':'#ffffff';
var tint=mix(side,a,.19),bubble=mix(panel,a,.12);
function readable(c,n){
 for(var i=0;i<24 && [bg,base,side,panel,tint,bubble].some(function(b){return contrast(c,b)<n;});i++)c=mix(c,fg,.15);
 return c;
}
return {names:names,name:name,swatches:['#3daee9','#727dff','#b680f0','#ec72a8','#fa7661','#eda644','#61bc78','#20bcab','#d6d8db'],
 colors:{bg:bg,side:side,base:base,panel:panel,fg:fg,accent:a,ink:ink,link:readable(a,4.6),focus:readable(a,3),tint:tint,bubble:bubble,
 muted:readable(mix(panel,fg,.68),4.5),line:mix(panel,fg,.21),edge:mix(side,fg,.14),hover:mix(panel,fg,.09),handle:mix(panel,fg,.36),
 hot:mix(a,ink==='#ffffff'?'#000000':'#ffffff',.12)}};
})
