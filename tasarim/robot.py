"""Ana ekrandaki zırhlı robotu sıfırdan modelleyip çizer (Blender, `pip install bpy pillow numpy`).
Kullanım: python robot.py cikti.png [yukseklik] [ornek]
Her parça, kesitleri verilen bir gövde (Loft) ve onun yüzeyine oturan plaka ile ışık çizgilerinden oluşur."""
import bpy, math, sys
from mathutils import Vector

OUT = sys.argv[1]
H = int(sys.argv[2]) if len(sys.argv) > 2 else 1400
SPP = int(sys.argv[3]) if len(sys.argv) > 3 else 96

bpy.ops.wm.read_factory_settings(use_empty=True)
scene = bpy.context.scene
root = bpy.data.objects.new("robot", None)
scene.collection.objects.link(root)
headroot = bpy.data.objects.new("bas", None)
scene.collection.objects.link(headroot)
headroot.parent = root


def material(name, color, metal=1, rough=.3, glow=0):
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    b = m.node_tree.nodes["Principled BSDF"]
    b.inputs["Base Color"].default_value = (*color, 1)
    b.inputs["Metallic"].default_value = metal
    b.inputs["Roughness"].default_value = rough
    if glow:
        b.inputs["Emission Color"].default_value = (*color, 1)
        b.inputs["Emission Strength"].default_value = glow
    return m


BODY = material("govde", (.018, .022, .032), 1, .42)
PLATE = material("plaka", (.085, .10, .135), 1, .24)
LIGHT = material("acik", (.22, .26, .33), 1, .22)
GLOW = material("isik", (.01, .30, 1), 0, .5, 6)
CORE = material("cekirdek", (.45, .85, 1), 0, .5, 14)


def mesh(name, verts, faces, mat, parent=root, bevel=0, smooth=True):
    me = bpy.data.meshes.new(name)
    me.from_pydata(verts, [], faces)
    me.validate()
    o = bpy.data.objects.new(name, me)
    scene.collection.objects.link(o)
    o.parent = parent
    me.materials.append(mat)
    for f in me.polygons:
        f.use_smooth = smooth
    if bevel:
        b = o.modifiers.new("b", "BEVEL")
        b.width = bevel
        b.segments = 2
        b.limit_method = "ANGLE"
        b.angle_limit = math.radians(40)
        b.harden_normals = False
    return o


def cat(a, b, c, d, t):
    return .5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3)


class Loft:
    """sections: (x, y, z, yarı genişlik, yarı derinlik); u: 0 sağ, .25 ön, .5 sol, .75 arka; v: 0..1 baştan sona."""

    def __init__(self, sections, power=2.3, parent=root, mirror=False):
        self.s = [((-q[0] if mirror else q[0]),) + tuple(q[1:]) for q in sections]
        self.p, self.parent, self.flip = power, parent, mirror

    def at(self, v):
        n = len(self.s) - 1
        k = max(0, min(n - 1e-6, v * n))
        i = int(k)
        g = lambda j: self.s[max(0, min(n, j))]
        return [cat(g(i - 1)[c], g(i)[c], g(i + 1)[c], g(i + 2)[c], k - i) for c in range(5)]

    def point(self, u, v, off=0):
        if self.flip:
            u = .5 - u
        x, y, z, rx, ry = self.at(v)
        a, b = self.at(max(0, v - .01)), self.at(min(1, v + .01))
        t = Vector((b[0] - a[0], b[1] - a[1], b[2] - a[2])).normalized()
        right = Vector((0, 1, 0)).cross(t)
        if right.length < .05:
            right = Vector((1, 0, 0))
        right.normalize()
        if right.x < 0:
            right = -right
        front = right.cross(t).normalized()
        if front.y > 0:
            front = -front
        c, s = math.cos(u * 2 * math.pi), math.sin(u * 2 * math.pi)
        e = 2 / self.p
        px = math.copysign(abs(c) ** e, c) * (rx + off)
        py = math.copysign(abs(s) ** e, s) * (ry + off)
        return Vector((x, y, z)) + right * px + front * py

    def body(self, mat=BODY, nu=48, nv=40, v0=0, v1=1, off=0):
        vs, fs = [], []
        for j in range(nv + 1):
            for i in range(nu):
                vs.append(self.point(i / nu, v0 + (v1 - v0) * j / nv, off))
        for j in range(nv):
            for i in range(nu):
                a, b = j * nu + i, j * nu + (i + 1) % nu
                fs.append((a, b, b + nu, a + nu))
        fs.append(tuple(range(nu))[::-1])
        fs.append(tuple(range(nv * nu, (nv + 1) * nu)))
        o = mesh("govde", vs, fs, mat, self.parent, .006)
        return o

    def plate(self, edges, mat=PLATE, off=.014, nu=14, nv=14):
        """edges: (v, u sol, u sağ) listesi; plakanın biçimi bu kenarlarla belirlenir."""
        vs, fs = [], []
        v0, v1 = edges[0][0], edges[-1][0]
        rows = nv + 3

        def span(v):
            for a, b in zip(edges, edges[1:]):
                if v <= b[0] + 1e-9:
                    k = (v - a[0]) / (b[0] - a[0])
                    return a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k
            return edges[-1][1], edges[-1][2]

        for j in range(rows):
            jj = max(0, min(nv, j - 1))
            v = v0 + (v1 - v0) * jj / nv
            l, r = span(v)
            for i in range(nu + 3):
                ii = max(0, min(nu, i - 1))
                edge = j in (0, rows - 1) or i in (0, nu + 2)
                vs.append(self.point(l + (r - l) * ii / nu, v, -.012 if edge else off))
        w = nu + 3
        for j in range(rows - 1):
            for i in range(w - 1):
                a = j * w + i
                fs.append((a, a + 1, a + w + 1, a + w))
        return mesh("plaka", vs, fs, mat, self.parent, .005)

    def line(self, uv, width=.006, off=.012, mat=GLOW):
        pts = []
        for (u0, v0), (u1, v1) in zip(uv, uv[1:]):
            n = max(2, int(24 * max(abs(u1 - u0), abs(v1 - v0)) * 2))
            pts += [self.point(u0 + (u1 - u0) * k / n, v0 + (v1 - v0) * k / n, off) for k in range(n + 1)]
        tube(pts, width, mat, self.parent)


def tube(pts, width, mat, parent=root):
    cu = bpy.data.curves.new("cizgi", "CURVE")
    cu.dimensions = "3D"
    cu.bevel_depth = width
    cu.bevel_resolution = 3
    sp = cu.splines.new("POLY")
    sp.points.add(len(pts) - 1)
    for p, q in zip(sp.points, pts):
        p.co = (*q, 1)
    o = bpy.data.objects.new("cizgi", cu)
    cu.materials.append(mat)
    scene.collection.objects.link(o)
    o.parent = parent


def disc(center, normal, r, depth, mat, parent=root, sides=40, inner=0):
    """Yüzeye oturan halka ya da düğme."""
    n = Vector(normal).normalized()
    a = n.orthogonal().normalized()
    b = n.cross(a)
    vs, fs = [], []
    rings = [(r * 1.0, -depth), (r, depth * .6), (r * .9, depth)] + ([(inner, depth), (inner, -depth)] if inner else [])
    for rr, h in rings:
        for i in range(sides):
            t = i * 2 * math.pi / sides
            vs.append(Vector(center) + (a * math.cos(t) + b * math.sin(t)) * rr + n * h)
    for j in range(len(rings) - 1):
        for i in range(sides):
            k = (i + 1) % sides
            fs.append((j * sides + i, j * sides + k, (j + 1) * sides + k, (j + 1) * sides + i))
    if not inner:
        fs.append(tuple(range((len(rings) - 1) * sides, len(rings) * sides)))
    return mesh("halka", vs, fs, mat, parent)


def star(center, r, mat, points=4, waist=.34, depth=.012, parent=root):
    """Göğüsteki yıldız: uygulamanın simgesi."""
    c = Vector(center)
    vs = [c + Vector((0, -depth, 0))]
    n = points * 2
    for i in range(n):
        a = math.pi / 2 + i * math.pi / points
        q = r if i % 2 == 0 else r * waist
        vs.append(c + Vector((math.cos(a) * q, 0, math.sin(a) * q)))
    mesh("yildiz", vs, [(0, 1 + (i + 1) % n, 1 + i) for i in range(n)], mat, parent, 0, False)


# ---- Gövde ----
chest = Loft([(0, 0, 1.17, .150, .112), (0, -.005, 1.25, .168, .125), (0, -.012, 1.34, .208, .148), (0, -.016, 1.43, .236, .158),
              (0, -.004, 1.51, .226, .138), (0, .008, 1.57, .150, .098), (0, .012, 1.61, .078, .07)], 2.6)
chest.body()
for s in (1, -1):
    m = lambda u: u if s > 0 else .5 - u
    q = lambda e: [(v, m(a), m(b)) for v, a, b in e]
    chest.plate(q([(.40, .225, .07), (.46, .232, .035), (.62, .232, .02), (.72, .225, .03), (.80, .205, .08)]), PLATE, .024)   # göğüs
    chest.plate(q([(.05, .19, .06), (.2, .2, .04), (.33, .2, .03), (.37, .17, .05)]), PLATE, .012)      # yan karın
    chest.plate(q([(.82, .235, .08), (.9, .23, .05), (.95, .22, .08)]), LIGHT, .016)                       # köprücük
    chest.plate(q([(.1, .01, -.1), (.35, .01, -.12), (.6, 0, -.1)]), PLATE, .012)                          # kaburga yanı
    chest.line([(m(.212), .375), (m(.06), .385), (m(.022), .44)], .0055, .018)
    chest.line([(m(.075), .46), (m(.11), .56), (m(.11), .73)], .003, .0245, BODY)
    chest.line([(m(.225), .50), (m(.12), .50)], .003, .0245, BODY)
    chest.line([(m(.225), .81), (m(.10), .815)], .004, .02)
for i, v in enumerate((.03, .14, .25)):
    chest.plate([(v, .222, .278), (v + .045, .212, .288), (v + .09, .218, .282)], LIGHT if i == 1 else PLATE, .016)
core = chest.point(.25, .60, 0)
core = Vector((0, core.y - .012, core.z))
disc(core, (0, -1, 0), .062, .02, LIGHT, inner=.047)
disc(core + Vector((0, -.004, 0)), (0, -1, 0), .047, .012, GLOW, inner=.040)
disc(core + Vector((0, .006, 0)), (0, -1, 0), .046, .008, BODY)
star(core + Vector((0, -.014, 0)), .040, CORE)

waist = Loft([(0, .005, .98, .165, .118), (0, .004, 1.04, .158, .112), (0, .002, 1.10, .136, .098), (0, 0, 1.18, .145, .106)], 2.4)
waist.body()
for v in (.45, .62, .79):
    waist.plate([(v, .2, .3), (v + .07, .195, .305), (v + .13, .205, .295)], PLATE, .010)
    for s in (1, -1):
        m = lambda u: u if s > 0 else .5 - u
        waist.plate([(v, m(.17), m(.04)), (v + .12, m(.175), m(.03))], BODY, .010)

hips = Loft([(0, .0, .84, .075, .085), (0, .002, .89, .125, .112), (0, .004, .95, .178, .126), (0, .005, 1.01, .172, .122), (0, .004, 1.045, .15, .11)], 2.5)
hips.body()
hips.plate([(.02, .235, .265), (.3, .2, .3), (.62, .17, .33), (.8, .16, .34), (.92, .18, .32)], PLATE, .018)
hips.line([(.155, .95), (.145, .74), (.2, .2)], .0045, .016)
hips.line([(.345, .95), (.355, .74), (.3, .2)], .0045, .016)
for s in (1, -1):
    m = lambda u: u if s > 0 else .5 - u
    hips.plate([(.5, m(.12), m(-.12)), (.72, m(.135), m(-.14)), (.9, m(.12), m(-.12))], LIGHT, .02)
disc(hips.point(.25, .72, .02), (0, -1, .1), .020, .008, GLOW, sides=6)

# ---- Bacaklar, kollar ----
for s in (1, -1):
    F = s < 0
    # üst bacak
    th = Loft([(.100, .0, .93, .086, .098), (.112, -.006, .84, .101, .112), (.126, -.010, .74, .100, .110), (.138, -.008, .64, .082, .092), (.146, -.006, .565, .062, .074)], 2.3, mirror=F)
    th.body()
    th.plate([(.10, .36, .10), (.2, .40, .06), (.55, .40, .06), (.78, .36, .10), (.88, .31, .17)], PLATE, .016)
    th.plate([(.16, .03, -.16), (.5, .03, -.17), (.75, .02, -.12)], LIGHT, .014)
    th.plate([(.2, .44, .6), (.7, .44, .6)], PLATE, .010)
    th.line([(.045, .14), (.045, .55), (.08, .80)], .0055, .014)
    th.line([(.42, .22), (.42, .55), (.375, .80)], .004, .012)
    th.line([(.33, .24), (.17, .24)], .003, .0165, BODY)
    th.line([(.35, .62), (.25, .70), (.15, .62)], .0035, .0165, BODY)
    # diz
    kn = Loft([(.146, -.004, .60, .056, .066), (.149, -.016, .55, .064, .078), (.152, -.016, .50, .062, .075), (.155, -.004, .45, .052, .062)], 2.4, mirror=F)
    kn.body()
    kn.plate([(.08, .29, .21), (.3, .37, .13), (.6, .38, .12), (.92, .28, .22)], LIGHT, .020)
    c = kn.point(0, .5, .004)
    disc(c, (1 if not F else -1, -.25, 0), .034, .012, LIGHT, inner=.024)
    disc(c, (1 if not F else -1, -.25, 0), .024, .008, GLOW)
    # alt bacak
    sh = Loft([(.155, .002, .475, .056, .066), (.160, .010, .41, .074, .086), (.166, .014, .33, .077, .090), (.173, .012, .23, .060, .072), (.178, .010, .14, .046, .056), (.180, .01, .085, .048, .060)], 2.3, mirror=F)
    sh.body()
    sh.plate([(.06, .30, .20), (.16, .38, .12), (.45, .37, .13), (.72, .34, .16), (.86, .29, .21)], PLATE, .020)
    sh.plate([(.14, .07, -.12), (.4, .08, -.14), (.7, .05, -.08)], PLATE, .014)
    sh.plate([(.14, .43, .62), (.4, .42, .64), (.7, .45, .58)], BODY, .012)
    sh.line([(.1, .13), (.105, .45), (.14, .74)], .0055, .015)
    sh.line([(.40, .15), (.395, .45), (.36, .74)], .0045, .015)
    sh.line([(.34, .24), (.25, .34), (.16, .24)], .0035, .0205, BODY)
    sh.line([(.25, .36), (.25, .80)], .003, .0205, BODY)
    sh.plate([(.84, .48, .02), (.93, .5, 0)], LIGHT, .014)
    # ayak (öne doğru uzanan gövde)
    X = -1 if F else 1
    def foot(x0, rows, mat):
        vs, fs = [], []
        n = 20
        for y, hw, h0, h1, dx in rows:
            for i in range(n):
                a = i * 2 * math.pi / n
                c_, s_ = math.cos(a), math.sin(a)
                vs.append(Vector((X * (x0 + dx) + math.copysign(abs(c_) ** .7, c_) * hw, y, (h0 + h1) / 2 + math.copysign(abs(s_) ** .7, s_) * (h1 - h0) / 2)))
        for j in range(len(rows) - 1):
            for i in range(n):
                k = (i + 1) % n
                fs.append((j * n + i, j * n + k, (j + 1) * n + k, (j + 1) * n + i))
        fs += [tuple(range(n)), tuple(range((len(rows) - 1) * n, len(rows) * n))]
        mesh("ayak", vs, fs, mat, root, .008)
    foot(.181, [(.085, .038, .0, .085, 0), (.06, .050, .0, .11, 0), (.0, .054, .0, .125, 0), (-.05, .056, .0, .105, .004), (-.11, .060, .0, .075, .010), (-.165, .056, .0, .055, .014), (-.195, .040, .0, .038, .016)], BODY)
    foot(.181, [(-.03, .046, .06, .130, .002), (-.08, .050, .05, .100, .008), (-.13, .050, .03, .074, .012), (-.165, .042, .02, .060, .014)], PLATE)
    foot(.181, [(-.145, .060, .0, .050, .013), (-.19, .047, .0, .042, .016), (-.21, .034, .0, .030, .017)], LIGHT)
    tube([Vector((X * (.181 + .056), .05, .03)), Vector((X * (.185 + .060), -.05, .028)), Vector((X * (.192 + .060), -.12, .024))], .005, GLOW)

    # omuz
    so = Loft([(.222, .004, 1.550, .046, .056), (.250, .002, 1.532, .076, .084), (.276, .0, 1.485, .086, .092), (.294, 0, 1.43, .078, .084), (.304, 0, 1.385, .060, .068)], 2.7, mirror=F)
    so.body(PLATE)
    so.plate([(.12, .42, -.02), (.3, .46, -.1), (.55, .46, -.1), (.78, .40, -.05)], LIGHT, .016)
    so.line([(.43, .84), (.25, .88), (.05, .84), (-.1, .8)], .0055, .008)
    so.line([(.18, .30), (.13, .55), (.17, .74)], .006, .019)
    # üst kol
    ua = Loft([(.302, .0, 1.43, .056, .062), (.318, .002, 1.36, .064, .070), (.336, .004, 1.27, .062, .068), (.352, .004, 1.19, .048, .054)], 2.3, mirror=F)
    ua.body()
    ua.plate([(.3, .38, .1), (.5, .42, .05), (.8, .38, .1)], PLATE, .012)
    ua.plate([(.32, .04, -.14), (.82, .03, -.12)], LIGHT, .010)
    ua.line([(.075, .36), (.06, .78)], .0045, .012)
    # dirsek
    el = ua.point(.0, .97, .0)
    disc(el, (1 if not F else -1, -.3, .1), .032, .014, LIGHT, inner=.021)
    disc(el, (1 if not F else -1, -.3, .1), .021, .009, GLOW)
    # ön kol
    fa = Loft([(.350, .004, 1.215, .046, .050), (.364, -.006, 1.15, .066, .068), (.380, -.020, 1.07, .068, .068), (.394, -.036, .98, .052, .054), (.402, -.046, .915, .038, .043)], 2.4, mirror=F)
    fa.body()
    fa.plate([(.1, .36, .1), (.28, .42, .05), (.62, .41, .06), (.88, .36, .12)], PLATE, .016)
    fa.plate([(.18, .02, -.2), (.5, .02, -.2), (.84, .0, -.14)], LIGHT, .014)
    fa.line([(.38, .36), (.24, .44), (.10, .36)], .003, .0165, BODY)
    fa.line([(.035, .2), (.035, .6), (.08, .88)], .006, .015)
    fa.line([(.36, .94), (.14, .94), (-.06, .92)], .006, .008)
    # el: yarı kapalı yumruk
    hand = Loft([(.403, -.048, .925, .033, .038), (.408, -.054, .885, .036, .046), (.410, -.060, .84, .034, .048), (.408, -.060, .81, .028, .042)], 2.6, mirror=F)
    hand.body()
    hand.plate([(.15, .14, -.14), (.7, .13, -.13)], PLATE, .010)
    for i in range(4):
        y = -.096 + i * .024
        x = X * .408
        L = .060 - abs(i - 1.3) * .006
        tube([Vector((x + X * .018, y, .825)), Vector((x + X * .021, y - .002, .825 - L * .55)), Vector((x + X * .006, y - .004, .825 - L)), Vector((x - X * .016, y - .003, .825 - L * .9))], .0118, BODY)
        tube([Vector((x + X * .022, y, .818)), Vector((x + X * .025, y - .002, .825 - L * .5))], .0122, LIGHT)
    tube([Vector((x - X * .012, -.098, .872)), Vector((x - X * .020, -.116, .835)), Vector((x - X * .018, -.112, .800))], .0135, PLATE)

# ---- Boyun ve baş ----
neck = Loft([(0, .014, 1.57, .066, .066), (0, .012, 1.63, .054, .058), (0, .006, 1.69, .056, .062)], 2.1)
neck.body()
for v in (.35, .52, .69):
    neck.plate([(v, .5, 0), (v + .08, .5, 0)], PLATE, .006)
hd = Loft([(0, -.030, 1.655, .030, .040), (0, -.026, 1.675, .050, .066), (0, -.014, 1.715, .068, .086), (0, -.006, 1.765, .078, .097), (0, -.002, 1.82, .082, .103),
           (0, .002, 1.865, .074, .094), (0, .004, 1.90, .050, .066), (0, .005, 1.915, .016, .022)], 2.25, headroot)
hd.body(PLATE)
hd.plate([(.02, .29, .21), (.14, .36, .14), (.30, .35, .15), (.37, .31, .19), (.41, .27, .23)], LIGHT, .014)      # çene
hd.plate([(.60, .40, .10), (.70, .385, .115), (.84, .33, .17), (.95, .29, .21)], LIGHT, .012)                  # alın
hd.plate([(.64, .262, .238), (.80, .27, .23), (.97, .27, .23)], PLATE, .024)                                     # tepe çizgisi
# vizör: koyu cam bant içinde ışıklı iki göz
hd.plate([(.41, .385, .115), (.46, .43, .07), (.54, .435, .065), (.60, .40, .10)], BODY, .006)
for s in (1, -1):
    m = lambda u: u if s > 0 else .5 - u
    hd.plate([(.465, m(.222), m(.165)), (.505, m(.232), m(.095)), (.545, m(.215), m(.085))], CORE, .012, 10, 6)
    hd.plate([(.16, m(.11), m(.01)), (.36, m(.08), m(-.03)), (.42, m(.05), m(-.03))], PLATE, .012)
    hd.line([(m(.13), .12), (m(.115), .33)], .003, .016)
    e = hd.point(m(0), .52, .004)
    disc(e, (s, 0, 0), .030, .014, LIGHT, headroot, inner=.021)
    disc(e, (s, 0, 0), .020, .010, GLOW, headroot)

# Hafif dönük duruş
root.rotation_euler[2] = math.radians(-20)
headroot.rotation_euler[2] = math.radians(6)

# ---- Işık, kamera ----
w = bpy.data.worlds.new("w")
scene.world = w
w.use_nodes = True
w.node_tree.nodes["Background"].inputs[0].default_value = (.012, .035, .10, 1)
w.node_tree.nodes["Background"].inputs[1].default_value = .8


def area(loc, target, size, power, color, sy=None):
    l = bpy.data.lights.new("l", "AREA")
    l.energy, l.size, l.color = power, size, color
    if sy:
        l.shape = "RECTANGLE"
        l.size_y = sy
    o = bpy.data.objects.new("l", l)
    o.location = loc
    o.rotation_euler = (Vector(target) - Vector(loc)).to_track_quat("-Z", "Y").to_euler()
    o.visible_camera = False
    scene.collection.objects.link(o)


area((-1.5, -2.6, 2.9), (0, 0, 1.2), .9, 62, (.72, .86, 1))
area((-2.0, .9, 1.3), (0, 0, 1.0), .35, 150, (.05, .36, 1), 2.4)
area((2.0, .8, 1.3), (0, 0, 1.0), .35, 190, (.04, .42, 1), 2.4)
area((1.9, -1.6, 1.2), (0, 0, 1.0), .22, 22, (.35, .7, 1), 2.2)
area((0, -.9, -.25), (0, 0, .6), 1.4, 26, (.02, .45, 1))
area((0, .6, 3.2), (0, 0, 1.6), .8, 60, (.4, .7, 1))

cam = bpy.data.cameras.new("k")
cam.lens = 85
co = bpy.data.objects.new("k", cam)
scene.collection.objects.link(co)
co.location = (0, -6.6, .78)
co.rotation_euler = (Vector((0, 0, .965)) - co.location).to_track_quat("-Z", "Y").to_euler()
scene.camera = co
r = scene.render
r.engine = "CYCLES"
r.resolution_y, r.resolution_x = H, round(H * .5)
cam.sensor_fit = "VERTICAL"
cam.sensor_height = 27.0
r.film_transparent = True
scene.cycles.samples = SPP
scene.cycles.use_denoising = True
scene.cycles.max_bounces = 5
scene.view_settings.view_transform = "Standard"
r.image_settings.file_format = "PNG"
r.image_settings.color_mode = "RGBA"
r.filepath = OUT
bpy.ops.render.render(write_still=True)
