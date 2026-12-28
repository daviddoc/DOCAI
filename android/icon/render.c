// Linux: use the stable C ABI of librsvg and Cairo for supersampled export.
#include <stdlib.h>
#include <stdio.h>
extern void *rsvg_handle_new_from_file(const char*,void*);
extern int rsvg_handle_render_cairo(void*,void*);
extern void *cairo_image_surface_create(int,int,int),*cairo_create(void*);
extern void cairo_scale(void*,double,double),cairo_translate(void*,double,double);
extern void cairo_arc(void*,double,double,double,double,double),cairo_fill(void*),cairo_paint(void*);
extern int cairo_surface_write_to_png(void*,const char*);
int main(int argc,char**argv){
 if(argc!=3)return 1;
 int n=1536,round=atoi(argv[1]);
 void *svg=rsvg_handle_new_from_file("icon/docai.svg",NULL);
 void *s=cairo_image_surface_create(0,n,n),*cr=cairo_create(s);
 if(round){cairo_arc(cr,n/2,n/2,n/2,0,6.28318530718);cairo_fill(cr);}
 else cairo_paint(cr);
 double w=n*(round?.66:.82);
 cairo_translate(cr,(n-w)/2,(n-w)/2);cairo_scale(cr,w/48,w/48);
 if(!svg||!rsvg_handle_render_cairo(svg,cr))return 2;
 return cairo_surface_write_to_png(s,argv[2]);
}
