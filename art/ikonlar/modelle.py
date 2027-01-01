"""Menü ikonlarının 3B modelleri. Blender modülüyle çizdirir:
  pip install bpy pillow && python art/ikonlar/modelle.py [ad ...]
Çıktı: assets/ikon/<ad>.webp (saydam zeminli)."""
import bpy, math, os, sys
from math import sin, cos, pi, radians as rad

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '..', '..', 'assets', 'ikon')
SIZE = 240
COLORS = dict(cy=(.06, .55, 1), vi=(.26, .12, .95), pk=(1, .13, .45), wh=(.86, .87, 1), dk=(.035, .025, .12), ye=(1, .52, .04),
              gr=(.05, .68, .34), rd=(.95, .07, .1), li=(.5, .42, 1), br=(1, .3, .05))


def reset():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    s = bpy.context.scene
    s.render.engine = 'CYCLES'
    s.cycles.samples = 48
    s.cycles.use_denoising = True
    s.render.film_transparent = True
    s.render.resolution_x = s.render.resolution_y = SIZE
    s.view_settings.view_transform = 'Standard'
    w = bpy.data.worlds.new('w')
    s.world = w
    w.use_nodes = True
    bg = w.node_tree.nodes.get('Background') or w.node_tree.nodes.new('ShaderNodeBackground')
    bg.inputs[0].default_value = (.55, .55, .95, 1)
    bg.inputs[1].default_value = .55
    cam = bpy.data.objects.new('cam', bpy.data.cameras.new('cam'))
    s.collection.objects.link(cam)
    cam.data.type = 'ORTHO'
    cam.data.ortho_scale = 2.75
    cam.location = (-2.6, -8, 2.9)
    aim(cam, (0, 0, 0))
    s.camera = cam
    light((-3, -4, 5), 420, 3, (1, 1, 1))
    light((4, -1, 1.5), 260, 1.5, (1, .45, .8))
    light((-3.5, 1.5, -1.5), 220, 2, (.3, .75, 1))


def aim(o, at):
    from mathutils import Vector
    o.rotation_euler = (Vector(at) - o.location).to_track_quat('-Z', 'Y').to_euler()


def light(at, power, size, color):
    l = bpy.data.lights.new('l', 'AREA')
    l.energy, l.size, l.color = power, size, color
    o = bpy.data.objects.new('l', l)
    bpy.context.scene.collection.objects.link(o)
    o.location = at
    aim(o, (0, 0, 0))


def mat(name):
    m = bpy.data.materials.get(name)
    if m: return m
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    b = next(n for n in m.node_tree.nodes if n.type == 'BSDF_PRINCIPLED')
    b.inputs['Base Color'].default_value = (*COLORS[name], 1)
    b.inputs['Roughness'].default_value = .3
    b.inputs['Coat Weight'].default_value = .5
    b.inputs['Coat Roughness'].default_value = .12
    return m


def done(o, m, rot=(0, 0, 0)):
    o.data.materials.clear()
    o.data.materials.append(mat(m))
    o.rotation_euler = [rad(v) for v in rot]
    if o.type == 'MESH':
        for p in o.data.polygons: p.use_smooth = True
    return o


def box(at, size, m, r=.1, rot=(0, 0, 0)):
    bpy.ops.mesh.primitive_cube_add(size=1, location=at)
    o = bpy.context.object
    o.scale = size
    bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)
    b = o.modifiers.new('b', 'BEVEL')
    b.width, b.segments = min(r, min(size) * .49), 6
    return done(o, m, rot)


def ball(at, r, m, scale=(1, 1, 1)):
    bpy.ops.mesh.primitive_uv_sphere_add(radius=r, location=at, segments=48, ring_count=24)
    o = bpy.context.object
    o.scale = scale
    return done(o, m)


def cyl(at, r, h, m, rot=(90, 0, 0), bevel=.05, r2=None):
    """Varsayılan: yüzü kameraya dönük silindir."""
    if r2 is None: bpy.ops.mesh.primitive_cylinder_add(radius=r, depth=h, location=at, vertices=64)
    else: bpy.ops.mesh.primitive_cone_add(radius1=r, radius2=r2, depth=h, location=at, vertices=64)
    o = bpy.context.object
    b = o.modifiers.new('b', 'BEVEL')
    b.width, b.segments, b.limit_method = bevel, 4, 'ANGLE'
    return done(o, m, rot)


def ring(at, R, r, m, rot=(90, 0, 0)):
    bpy.ops.mesh.primitive_torus_add(major_radius=R, minor_radius=r, location=at, major_segments=64, minor_segments=20)
    return done(bpy.context.object, m, rot)


def curve(at, pts, m, depth=0., bevel=.05, closed=True, rot=0., smooth=False):
    """x-z düzleminde çizilen şekil: kapalıysa kalınlaştırılır, açıksa boru olur."""
    c = bpy.data.curves.new('c', 'CURVE')
    c.dimensions = '2D' if closed else '3D'
    if closed: c.fill_mode = 'BOTH'
    c.extrude, c.bevel_depth, c.bevel_resolution = depth / 2 if closed else 0, bevel, 5
    for line in (pts if isinstance(pts[0][0], (tuple, list)) else [pts]):
        s = c.splines.new('NURBS' if smooth else 'POLY')
        s.points.add(len(line) - 1)
        for q, (x, z) in zip(s.points, line): q.co = (x, z, 0, 1)
        s.use_cyclic_u = closed
        if smooth: s.order_u, s.use_endpoint_u = 3, True
    c.use_fill_caps = True
    o = bpy.data.objects.new('c', c)
    bpy.context.scene.collection.objects.link(o)
    o.location = at
    return done(o, m, (90, rot, 0))


def arc(x, z, r, a, b, n=24): return [(x + r * cos(rad(a + (b - a) * i / n)), z + r * sin(rad(a + (b - a) * i / n))) for i in range(n + 1)]


def rrect(w, h, r):
    w, h = w / 2 - r, h / 2 - r
    return arc(w, h, r, 0, 90, 8) + arc(-w, h, r, 90, 180, 8) + arc(-w, -h, r, 180, 270, 8) + arc(w, -h, r, 270, 360, 8)


def star(R, r, n, turn=90): return [((R if i % 2 == 0 else r) * cos(rad(turn + i * 180 / n)), (R if i % 2 == 0 else r) * sin(rad(turn + i * 180 / n))) for i in range(2 * n)]


def heart_pin(k=1): return [(0, -1 * k)] + [(x * k, z * k) for x, z in arc(0, .25, .68, -32, 212, 40)]


def bubble(x, y, z, w, h, m, side=-1):
    curve((x, y, z), rrect(w, h, h * .38), m, .22, .07)
    curve((x + side * w * .22, y, z - h * .52), [(-.18, .2), (.18, .2), (side * .24, -.24)], m, .18, .05)


# --- kategoriler ---
def k_iletisim():
    bubble(.25, .3, .32, 1.35, .95, 'vi', 1)
    bubble(-.2, -.15, -.2, 1.5, 1.0, 'cy')
    for i in (-1, 0, 1): ball((-.2 + i * .36, -.36, -.2), .11, 'wh')

def k_bilgi():
    ball((0, 0, .05), .82, 'cy')
    for x, z, r in ((-.42, .3, .3), (-.2, .46, .24), (-.3, .08, .2), (.3, -.2, .3), (.24, -.42, .2), (.42, .46, .17)):
        ball((x, -(.66 - x * x - z * z) ** .5, .05 + z), r, 'gr', (1, .42, 1))
    ring((0, 0, .05), 1.16, .06, 'pk', (18, -20, 0))

def k_plan():
    box((0, 0, -.05), (1.7, .32, 1.6), 'wh', .16)
    box((0, -.02, .58), (1.74, .38, .5), 'pk', .15)
    for x in (-.45, .45): cyl((x, -.05, .86), .09, .42, 'li', (0, 0, 0), .05)
    for i in range(6): box((-.48 + i % 3 * .48, -.18, .08 - i // 3 * .46), (.27, .1, .27), 'vi' if i != 4 else 'pk', .06)

def k_goruntu():
    box((.18, .3, .12), (1.5, .14, 1.35), 'vi', .12, (0, 12, 0))
    box((-.08, 0, -.05), (1.6, .18, 1.4), 'wh', .14, (0, -6, 0))
    box((-.08, -.07, -.02), (1.32, .12, 1.1), 'cy', .08, (0, -6, 0))
    curve((-.1, -.15, -.08), [(-.6, -.42), (-.2, .15), (.05, -.1), (.3, .2), (.58, -.42)], 'vi', .06, .03, rot=-6)
    ball((.3, -.16, .28), .15, 'ye', (1, .6, 1))

def k_ev():
    box((0, 0, -.3), (1.3, .9, 1.0), 'wh', .1)
    curve((0, 0, .2), [(-1.0, 0), (0, .85), (1.0, 0)], 'pk', 1.05, .07)
    box((0, -.46, -.47), (.38, .1, .66), 'vi', .06)
    cyl((0, -.56, .45), .15, .1, 'cy')

def k_asistan():
    curve((0, 0, 0), star(1.1, .36, 4), 'vi', .3, .1)
    curve((0, -.24, 0), star(.6, .2, 4), 'wh', .06, .05)
    ball((.78, -.1, .72), .2, 'pk')
    ball((-.72, -.1, -.74), .15, 'cy')

# --- iletişim ---
def sohbet():
    bubble(0, 0, .08, 1.9, 1.35, 'cy')
    for i in (-1, 0, 1): ball((i * .45, -.2, .08), .15, 'wh')

def telefon():
    curve((0, 0, 0), arc(.75, .75, 1.32, 180, 270, 24), 'gr', 0, .2, False)
    for p in ((-.52, .68), (.68, -.52)): box((p[0], -.02, p[1]), (.5, .5, .62), 'gr', .17, (0, 45 if p[0] < 0 else 45, 0))
    for r in (.42, .74): curve((.25, 0, .25), arc(0, 0, r, 5, 85), 'wh', 0, .07, False)

def ceviri():
    box((.3, .22, -.25), (1.25, .24, 1.2), 'vi', .2)
    box((-.3, -.1, .25), (1.25, .24, 1.2), 'cy', .2)
    for l in ([(-.28, -.34), (0, .36), (.28, -.34)], [(-.17, -.1), (.17, -.1)]): curve((-.3, -.27, .25), l, 'wh', 0, .065, False)
    for l in ([(-.25, .1), (.25, .1)], [(0, .24), (0, .1)], [(.17, .1), (-.2, -.3)], [(-.14, .0), (.22, -.3)]): curve((.56, .05, -.53), [(x * .8, z * .8) for x, z in l], 'wh', 0, .045, False)

def konum_paylas():
    curve((-.3, 0, .1), heart_pin(.95), 'pk', .3, .09)
    cyl((-.3, -.27, .33), .25, .1, 'wh')
    curve((.55, -.15, -.5), [(-.35, -.14), (.05, -.14), (.05, -.34), (.5, 0), (.05, .34), (.05, .14), (-.35, .14)], 'cy', .16, .05)

# --- bilgi ---
def ozet():
    box((0, 0, 0), (1.45, .26, 1.8), 'wh', .16)
    box((0, -.06, .84), (.7, .3, .28), 'vi', .1)
    for i, m in enumerate(('ye', 'cy', 'pk')):
        ball((-.45, -.15, .38 - i * .46), .12, m)
        box((.14, -.14, .38 - i * .46), (.72, .08, .13), 'li', .05)

def hava():
    ball((.38, .25, .36), .5, 'ye')
    for i in range(10):
        a = rad(i * 36)
        cyl((.38 + .74 * cos(a), .25, .36 + .74 * sin(a)), .06, .2, 'ye', (0, 90 - i * 36, 0), .05)
    for x, z, r in ((-.55, -.35, .36), (-.12, -.12, .5), (.4, -.3, .4)): ball((x, -.25, z), r, 'wh')
    box((-.08, -.25, -.48), (1.4, .6, .44), 'wh', .21)

def haber():
    box((.12, .1, 0), (1.6, .2, 1.75), 'li', .1)
    box((-.08, -.06, 0), (1.6, .2, 1.75), 'wh', .1)
    box((-.08, -.17, .55), (1.3, .08, .3), 'pk', .04)
    box((-.42, -.17, -.02), (.6, .08, .56), 'cy', .05)
    for z in (.18, -.02, -.22): box((.3, -.17, z), (.52, .06, .09), 'vi', .03)
    for z in (-.48, -.66): box((-.08, -.17, z), (1.3, .06, .09), 'vi', .03)

def doviz():
    for i in range(3): cyl((.42, .2, -.72 + i * .24), .58, .2, 'ye', (0, 0, 0), .05)
    cyl((-.2, -.2, .15), .82, .24, 'ye', bevel=.07)
    ring((-.2, -.33, .15), .64, .05, 'br')
    curve((-.22, -.36, .12), [(-.1, .42), (-.1, -.38), (.05, -.38), (.3, -.18), (.34, .0)], 'br', 0, .06, False)
    for z in (.0, .2): curve((-.22, -.36, .12), [(-.3, z - .1), (.2, z + .12)], 'br', 0, .05, False)

def namaz():
    box((0, 0, -.62), (1.5, .8, .5), 'wh', .07)
    dome = [(0, .78), (.08, .6), (.3, .42), (.5, .2), (.54, 0), (.46, -.14), (-.46, -.14), (-.54, 0), (-.5, .2), (-.3, .42), (-.08, .6)]
    ball((0, 0, -.2), .56, 'gr', (1, .8, 1))
    cyl((0, 0, .44), .1, .26, 'gr', (0, 0, 0), .02, .02)
    curve((0, 0, .72), arc(0, 0, .15, 50, 310) + arc(.07, 0, .11, 290, 70), 'ye', .05, .02)
    for x in (-.92, .92):
        cyl((x, 0, -.2), .14, 1.35, 'wh', (0, 0, 0), .03)
        cyl((x, 0, .24), .2, .1, 'gr', (0, 0, 0), .03)
        cyl((x, 0, .66), .17, .4, 'gr', (0, 0, 0), .02, .01)
    curve((0, -.42, -.7), [(-.17, -.16), (-.17, .12), (0, .3), (.17, .12), (.17, -.16)], 'vi', .06, .03)

# --- plan ---
def hatirlatici():
    for z, r, h, r2 in ((.42, .5, .5, .34), (-.05, .66, .5, .5), (-.42, .9, .3, .66)): cyl((0, 0, z), r, h, 'ye', (0, 0, 0), .03, r2)
    ball((0, 0, .62), .36, 'ye')
    cyl((0, 0, -.6), .92, .14, 'br', (0, 0, 0), .06)
    ball((0, -.05, -.76), .22, 'pk')
    ring((0, 0, 1.0), .13, .05, 'br')

def notlar():
    box((-.08, 0, 0), (1.45, .3, 1.75), 'ye', .14)
    box((-.02, -.1, 0), (1.3, .2, 1.6), 'wh', .08)
    for z in (.4, .12, -.16): box((-.08, -.22, z), (.85, .06, .1), 'li', .03)
    cyl((.5, -.38, -.2), .12, 1.15, 'pk', (0, 32, 0), .02)
    cyl((.19, -.38, -.7), .02, .26, 'dk', (0, 32, 0), .005, .12)

def liste():
    curve((0, 0, 0), [(-1.05, .7), (-.75, .7), (-.5, -.3), (.65, -.3)], 'li', 0, .07, False)
    curve((.08, 0, .18), [(-.72, .34), (.86, .34), (.66, -.38), (-.52, -.38)], 'pk', .7, .07)
    for x, m in ((-.3, 'gr'), (.1, 'ye'), (.5, 'cy')): ball((x, 0, .66), .24, m)
    for x in (-.35, .55): cyl((x, -.28, -.66), .18, .14, 'wh')

def kayit():
    box((0, 0, .32), (.72, .72, 1.25), 'pk', .35)
    for z in (.15, .35, .55): box((0, -.33, z), (.42, .1, .07), 'wh', .03)
    curve((0, 0, .22), arc(0, 0, .66, 180, 360), 'li', 0, .08, False)
    cyl((0, 0, -.62), .08, .36, 'li', (0, 0, 0), .02)
    cyl((0, 0, -.85), .46, .14, 'li', (0, 0, 0), .06)
    ball((.72, -.3, .78), .2, 'rd')

def gecmis():
    cyl((0, 0, 0), .98, .32, 'vi', bevel=.1)
    cyl((0, -.14, 0), .78, .12, 'wh', bevel=.04)
    for a in range(0, 360, 90): ball((.62 * cos(rad(a)), -.22, .62 * sin(rad(a))), .06, 'li')
    curve((0, -.28, 0), [(0, .48), (0, 0), (.34, -.2)], 'pk', 0, .065, False)
    ball((0, -.3, 0), .1, 'pk')

# --- görüntü ---
def kamera():
    box((0, 0, -.08), (1.95, .6, 1.25), 'vi', .22)
    box((0, 0, .58), (.75, .5, .35), 'vi', .12)
    cyl((0, -.36, -.1), .52, .3, 'wh', bevel=.07)
    cyl((0, -.48, -.1), .4, .2, 'dk', bevel=.05)
    ball((0, -.52, -.1), .27, 'cy', (1, .5, 1))
    ball((.7, -.3, .32), .1, 'pk')
    cyl((-.66, 0, .58), .17, .16, 'pk', (0, 0, 0), .04)

def belge():
    box((0, 0, 0), (1.25, .18, 1.6), 'wh', .1)
    for z in (.48, .24, -.24, -.48): box((0, -.12, z), (.85, .06, .1), 'li', .03)
    box((0, -.2, 0), (1.95, .12, .1), 'pk', .05)
    for x in (-1, 1):
        for z in (-1, 1): curve((x * .92, -.05, z * .95), [(0, -z * .38), (0, 0), (-x * .38, 0)], 'cy', 0, .085, False)

def gorsel():
    box((0, 0, 0), (1.95, .26, 1.6), 'pk', .18)
    box((0, -.1, 0), (1.62, .14, 1.27), 'cy', .08)
    curve((0, -.2, -.1), [(-.74, -.5), (-.28, .2), (.02, -.14), (.3, .16), (.74, -.5)], 'gr', .06, .03)
    ball((.42, -.2, .32), .17, 'ye', (1, .6, 1))

def duvar():
    box((0, 0, 0), (1.1, .24, 1.95), 'dk', .2)
    box((0, -.09, 0), (.94, .12, 1.76), 'vi', .12)
    curve((0, -.17, -.45), [(-.42, -.36), (-.42, .0), (-.1, .32), (.12, .08), (.42, .38), (.42, -.36)], 'pk', .04, .03)
    ball((.14, -.17, .42), .19, 'ye', (1, .6, 1))
    curve((.68, -.3, .7), star(.34, .12, 4), 'wh', .06, .04)

# --- ev ---
def akilli_ev():
    ball((0, 0, .28), .72, 'ye')
    cyl((0, 0, -.38), .4, .36, 'ye', (0, 0, 0), .03, .52).rotation_euler = (0, 0, 0)
    for i in range(3): ring((0, 0, -.6 - i * .14), .34, .075, 'li', (0, 0, 0))
    ball((0, 0, -.98), .2, 'vi', (1, 1, .6))
    curve((0, -.78, .26), [(.1, .36), (-.24, -.04), (-.02, -.04), (-.1, -.36), (.24, .06), (.02, .06)], 'wh', .04, .03)

def konum():
    cyl((0, 0, -.9), .8, .1, 'li', (0, 0, 0), .05)
    curve((0, 0, .12), heart_pin(1), 'rd', .36, .1)
    cyl((0, -.31, .37), .3, .1, 'wh')

def simulasyon():
    ball((0, 0, 0), .32, 'pk')
    for i, m in enumerate(('cy', 'vi', 'li')):
        o = ring((0, 0, 0), .98, .05, m, (90, 0, 0))
        o.scale = (1, .42, 1)
        o.rotation_euler = (rad(90), rad(i * 60), 0)
        a, t = rad(40), rad(i * 60)
        x, z = .98 * cos(a), .42 * sin(a)
        ball((x * cos(t) + z * sin(t), -.08, -x * sin(t) + z * cos(t)), .14, m)

# --- asistan ---
def modeller():
    box((0, 0, -.05), (1.6, .95, 1.2), 'li', .34)
    box((0, -.42, -.05), (1.22, .2, .74), 'dk', .18)
    for x in (-.3, .3): ball((x, -.53, 0), .13, 'cy')
    cyl((0, 0, .72), .05, .4, 'wh', (0, 0, 0), .01)
    ball((0, 0, .96), .16, 'pk')
    for x in (-.88, .88): cyl((x, 0, -.05), .24, .2, 'vi', (0, 90, 0), .06)

def ses():
    box((-.72, 0, 0), (.5, .5, .66), 'vi', .12)
    cyl((-.22, 0, 0), .3, .62, 'cy', (0, 90, 0), .05, .72)
    for r in (.42, .74): curve((.18, 0, 0), arc(0, 0, r, -48, 48), 'pk', 0, .09, False)

def tema():
    pts = [(x * 1.1, z * .95) for x, z in arc(0, 0, 1, -40, 290, 44)] + [(.3, -.55), (.55, -.35)]
    curve((0, 0, 0), pts, 'wh', .2, .07)
    for a, m in ((20, 'cy'), (70, 'vi'), (120, 'pk'), (170, 'ye'), (222, 'gr')): ball((.68 * cos(rad(a)), -.2, .58 * sin(rad(a))), .17, m, (1, .6, 1))

def ayarlar():
    teeth = []
    for i in range(8):
        a = i * 45
        for da, r in ((-15, .74), (-10, 1.02), (10, 1.02), (15, .74)): teeth.append((r * cos(rad(a + da)), r * sin(rad(a + da))))
    curve((0, 0, 0), teeth, 'li', .34, .07)
    cyl((0, -.22, 0), .5, .16, 'vi', bevel=.05)
    cyl((0, -.32, 0), .24, .12, 'wh', bevel=.04)

# --- yeni özellikler ---
def deprem():
    curve((0, .1, -.1), [(-1, .1), (-.18, .1), (.02, -.3), (-.16, -.55), (.02, -.95), (-1, -.95)], 'vi', .6, .08)
    curve((0, .1, -.22), [(1, .1), (.1, .1), (.26, -.3), (.1, -.55), (.26, -.95), (1, -.95)], 'li', .6, .08)
    for r, m in ((.36, 'ye'), (.68, 'pk')): curve((.02, 0, .22), arc(0, 0, r, 25, 155), m, 0, .085, False)
    ball((.02, 0, .22), .14, 'rd')

def eczane():
    box((0, 0, 0), (1.9, .4, 1.9), 'wh', .2)
    a, b = .18, .58
    curve((0, -.26, 0), [(-a, b), (a, b), (a, a), (b, a), (b, -a), (a, -a), (a, -b), (-a, -b), (-a, -a), (-b, -a), (-b, a), (-a, a)], 'rd', .1, .06)
    ball((.82, -.3, .82), .26, 'vi')
    curve((.82, -.56, .82), [(0, .13), (0, 0), (.09, -.05)], 'wh', 0, .035, False)

def harcama():
    box((0, .05, -.1), (1.9, .5, 1.3), 'vi', .22)
    box((0, .12, .42), (1.6, .3, .5), 'gr', .06)
    box((0, -.06, -.2), (1.94, .5, 1.1), 'vi', .2)
    box((.68, -.3, -.2), (.7, .3, .44), 'li', .14)
    ball((.55, -.46, -.2), .1, 'ye')
    cyl((-.62, -.4, -.62), .4, .16, 'ye', bevel=.05)
    cyl((-.62, -.5, -.62), .27, .05, 'br', bevel=.02)

def takip():
    o = box((-.15, 0, 0), (.86, .86, 1.95), 'wh', .42, (0, 35, 0))
    t = rad(35)
    box((-.15 + .5 * sin(t), 0, .5 * cos(t)), (.92, .92, 1), 'pk', .44, (0, 35, 0))
    cyl((.55, -.55, -.55), .46, .2, 'gr', bevel=.07)
    curve((.55, -.7, -.55), [(-.2, .02), (-.05, -.14), (.22, .16)], 'wh', 0, .065, False)

def odak():
    cyl((0, .05, 0), .98, .3, 'vi', bevel=.1)
    cyl((0, -.1, 0), .78, .16, 'wh', bevel=.05)
    curve((0, -.22, 0), [(0, 0)] + arc(0, 0, .6, 90, -180, 40), 'pk', .04, .03)
    ball((0, -.3, 0), .13, 'vi')
    cyl((0, .05, 1.1), .16, .3, 'li', (0, 0, 0), .05)
    for x in (-1, 1): box((x * .74, .05, .8), (.3, .22, .2), 'li', .08, (0, x * 45, 0))

def rutin():
    for a, m in ((100, 'cy'), (280, 'vi')):
        curve((0, 0, 0), arc(0, 0, .84, a, a + 128), m, 0, .15, False)
        e = rad(a + 130)
        x, z = .84 * cos(e), .84 * sin(e)
        tx, tz, nx, nz = -sin(e), cos(e), cos(e), sin(e)
        curve((x, 0, z), [(nx * .26, nz * .26), (tx * .36, tz * .36), (-nx * .26, -nz * .26)], m, .12, .07)
    curve((0, -.1, 0), [(.12, .5), (-.3, -.06), (-.02, -.06), (-.12, -.5), (.3, .1), (.02, .1)], 'ye', .14, .05)

# --- alt düğmeler ---
def klavye():
    box((0, 0, 0), (2.1, .34, 1.35), 'vi', .2)
    for r in range(2):
        for i in range(4): box((-.69 + i * .46, -.2, .36 - r * .4), (.33, .16, .28), 'wh', .07)
    box((0, -.2, -.42), (1.1, .16, .25), 'cy', .07)

def menu():
    for i, m in enumerate(('cy', 'vi', 'li', 'pk')): box((-.48 + i % 2 * .96, 0, .48 - i // 2 * .96), (.8, .5, .8), m, .2)

def mikrofon():
    box((0, 0, .32), (.8, .8, 1.35), 'wh', .39)
    curve((0, 0, .22), arc(0, 0, .74, 180, 360), 'wh', 0, .1, False)
    cyl((0, 0, -.72), .1, .44, 'wh', (0, 0, 0), .02)
    cyl((0, 0, -.96), .42, .15, 'wh', (0, 0, 0), .06)


def frame():
    """Kamerayı modele göre ortalar; her ikon kareyi aynı oranda doldurur."""
    from mathutils import Vector
    s = bpy.context.scene
    bpy.context.view_layer.update()
    dg, inv = bpy.context.evaluated_depsgraph_get(), s.camera.matrix_world.inverted()
    xs, ys = [], []
    for o in s.objects:
        if o.type not in ('MESH', 'CURVE'): continue
        e = o.evaluated_get(dg)
        m = e.to_mesh()
        for v in m.vertices:
            q = inv @ (e.matrix_world @ v.co)
            xs.append(q.x)
            ys.append(q.y)
        e.to_mesh_clear()
    s.camera.data.ortho_scale = max(max(xs) - min(xs), max(ys) - min(ys)) * 1.06
    s.camera.location += s.camera.matrix_world.to_3x3() @ Vector(((max(xs) + min(xs)) / 2, (max(ys) + min(ys)) / 2, 0))


ALL = [v for k, v in list(globals().items()) if callable(v) and getattr(v, '__code__', None) and v.__code__.co_argcount == 0 and k not in ('reset', 'frame')]

if __name__ == '__main__':
    from PIL import Image
    os.makedirs(OUT, exist_ok=True)
    for f in ALL:
        if sys.argv[1:] and f.__name__ not in sys.argv[1:]: continue
        reset()
        f()
        frame()
        png = '/tmp/ikon_%s.png' % f.__name__
        bpy.context.scene.render.filepath = png
        bpy.ops.render.render(write_still=True)
        Image.open(png).save(os.path.join(OUT, f.__name__ + '.webp'), quality=88, method=6)
