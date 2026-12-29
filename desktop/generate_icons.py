"""Regenera los recursos de escritorio en Linux con librsvg, Cairo y Pillow."""
import ctypes as C
from pathlib import Path
from tempfile import TemporaryDirectory
from PIL import Image

root = Path(__file__).resolve().parent
rsvg=C.CDLL("librsvg-2.so.2")
cairo=C.CDLL("libcairo.so.2")
rsvg.rsvg_handle_new_from_file.argtypes=[C.c_char_p,C.c_void_p]
rsvg.rsvg_handle_new_from_file.restype=C.c_void_p
rsvg.rsvg_handle_render_cairo.argtypes=[C.c_void_p,C.c_void_p]
rsvg.rsvg_handle_render_cairo.restype=C.c_int
cairo.cairo_image_surface_create.argtypes=[C.c_int,C.c_int,C.c_int]
cairo.cairo_image_surface_create.restype=C.c_void_p
cairo.cairo_create.argtypes=[C.c_void_p]
cairo.cairo_create.restype=C.c_void_p
cairo.cairo_scale.argtypes=[C.c_void_p,C.c_double,C.c_double]
cairo.cairo_surface_write_to_png.argtypes=[C.c_void_p,C.c_char_p]
cairo.cairo_destroy.argtypes=[C.c_void_p]
cairo.cairo_surface_destroy.argtypes=[C.c_void_p]
n=1536
s=cairo.cairo_image_surface_create(0,n,n)
cr=cairo.cairo_create(s)
cairo.cairo_scale(cr,n/48,n/48)
svg=rsvg.rsvg_handle_new_from_file(str(root/"docai.svg").encode(),None)
assert svg and rsvg.rsvg_handle_render_cairo(svg,cr)
with TemporaryDirectory() as tmp:
    p=Path(tmp)/"source.png"
    assert cairo.cairo_surface_write_to_png(s,str(p).encode())==0
    im=Image.open(p).convert("RGBA")
    im.resize((512,512),Image.Resampling.LANCZOS).save(root/"docai.png")
    # Pillow puede utilizar las imágenes suministradas para cada tamaño del ICO.
    sizes=[16,24,32,48,64,128,256]
    frames=[im.resize((i,i),Image.Resampling.LANCZOS) for i in sizes]
    frames[-1].save(root/"docai.ico",sizes=[(i,i) for i in sizes],append_images=frames[:-1])
cairo.cairo_destroy(cr)
cairo.cairo_surface_destroy(s)
