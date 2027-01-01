from PIL import Image, ImageFilter, ImageChops
W,H=1040,2000
col=Image.frombytes('RGBA',(W,H),open('col.raw','rb').read())
glow=Image.frombytes('RGB',(W,H),open('glow.raw','rb').read())
def layer(r,k):
    g=glow.filter(ImageFilter.GaussianBlur(r)).point(lambda v:min(255,int(v*k)))
    return g
g=ImageChops.add(layer(5,1.5),layer(22,2.2))
ga=g.getchannel('B')
out=Image.new('RGBA',(W,H),(0,0,0,0))
halo=g.convert('RGBA'); halo.putalpha(ga)
out.alpha_composite(col)
# ışıma: gövdenin üstüne ekleyerek, dışında saydam hale olarak
rgb=ImageChops.add(out.convert('RGB'),g)
alpha=ImageChops.lighter(out.getchannel('A'),ga)
base=Image.composite(col.convert('RGB'),halo.convert('RGB'),col.getchannel('A'))
res=ImageChops.add(base,Image.composite(g,Image.new('RGB',(W,H)),col.getchannel('A'))).convert('RGBA')
res.putalpha(alpha)
res=res.resize((520,1000),Image.LANCZOS)
res.save('../assets/robot.png',optimize=True)
bg=Image.new('RGBA',res.size,(3,10,30,255)); bg.alpha_composite(res); bg.save('onizleme.png')
