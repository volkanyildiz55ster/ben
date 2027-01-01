"""robot.py çıktısına ışık hâlesi ekler, kırpar ve uygulama kaynağına yazar.
Kullanım: python parilti.py robot.png ../res/drawable-nodpi/robot.webp"""
import sys
import numpy as np
from PIL import Image, ImageFilter

im = Image.open(sys.argv[1]).convert("RGBA")
a = np.asarray(im).astype(float) / 255
rgb, al = a[..., :3], a[..., 3:]
bright = np.clip((rgb[..., 2:] - .72) / .28, 0, 1) * np.clip((rgb[..., 1:2] - .45) / .3, 0, 1) * al
halo = np.zeros(bright.shape[:2])
src = Image.fromarray((bright[..., 0] * 255).astype("uint8"))
for radius, k in ((4, .45), (14, .55), (36, .5)):
    halo += np.asarray(src.filter(ImageFilter.GaussianBlur(radius * im.height / 1600))).astype(float) / 255 * k
halo = np.clip(halo, 0, .85)[..., None]
color = np.array([.10, .50, 1.0])
# Hâle toplamalı eklenir; saydamlık hâlenin gücüyle artar
pre = rgb * al + color * halo
out = np.clip(al + halo * (1 - al), 1e-4, 1)
res = np.concatenate([np.clip(pre / out, 0, 1), np.where(out < .004, 0, out)], -1)
img = Image.fromarray((res * 255).round().astype("uint8"), "RGBA")
img = img.crop(Image.fromarray(((out[..., 0] > .012) * 255).astype("uint8")).getbbox())
img.thumbnail((1000, 1400), Image.LANCZOS)
img.save(sys.argv[2], quality=86, method=6)
print(img.size)
