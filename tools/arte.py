"""Gera texturas, ícones e modelos 3D originais. Rodar: python3 tools/arte.py"""
import json, math, os, random
from PIL import Image, ImageDraw, ImageFilter
R = os.path.join(os.path.dirname(__file__), '../src/main/resources/assets/magiasfrieren')
for d in ('textures/item', 'textures/gui/magia', 'models/item', 'items', 'lang'): os.makedirs(f'{R}/{d}', exist_ok=True)
hexa = lambda c: tuple(int(c[i:i+2], 16) for i in (0, 2, 4))
mix = lambda a, b, t: tuple(round(x + (y - x) * t) for x, y in zip(a, b))

# ------------------------------------------------ cajados: atlas 32x32 com 4 materiais de 16x16
def atlas(nome, madeira, metal, gema, tecido):
    rnd = random.Random(nome); im = Image.new('RGBA', (32, 32)); px = im.load()
    for y in range(32):
        for x in range(32):
            u, v = x % 16, y % 16
            if x < 16 and y < 16:      # madeira com veios
                t = .5 + .32 * math.sin(u * 1.9 + math.sin(v * .55) * 1.3) + rnd.uniform(-.1, .1)
                c = mix(madeira[0], madeira[1], max(0, min(1, t)))
                if (v + u // 5) % 8 == 7: c = mix(c, (0, 0, 0), .18)
            elif y < 16:               # metal polido
                t = .5 + .5 * math.sin((u + v) * .55) + rnd.uniform(-.06, .06)
                c = mix(metal[0], metal[1], max(0, min(1, t)))
                if (u - v) % 16 == 3: c = mix(c, (255, 255, 255), .5)
            elif x < 16:               # gema facetada
                d = (abs(u - 7.5) + abs(v - 7.5)) / 15
                c = mix(gema[1], gema[0], d)
                if (u > 7) ^ (v > 7): c = mix(c, (255, 255, 255), .14)
                if 3 <= u <= 5 and 3 <= v <= 5: c = mix(c, (255, 255, 255), .7)
            else:                      # tecido
                c = mix(tecido, (0, 0, 0), .16 * ((u + v) % 2) + rnd.uniform(0, .07))
                if u in (0, 15): c = mix(c, metal[1], .5)
            px[x, y] = c + (255,)
    im.save(f'{R}/textures/item/{nome}.png')

OFF = dict(m=(0, 0), o=(8, 0), g=(0, 8), t=(8, 8))
def cubo(x0, y0, z0, x1, y1, z1, mat, rotacao=None, brilho=0):
    ox, oy = OFF[mat]
    def uv(w, h):
        w = min(8, max(.5, w / 2)); h = min(8, max(.5, h / 2))
        if mat == 'g': w = h = 8
        return [ox, oy, ox + w, oy + h]
    dx, dy, dz = x1 - x0, y1 - y0, z1 - z0
    f = {k: dict(uv=uv(*s), texture='#0') for k, s in dict(north=(dx, dy), south=(dx, dy), east=(dz, dy), west=(dz, dy), up=(dx, dz), down=(dx, dz)).items()}
    e = {'from': [round(v, 3) for v in (x0, y0, z0)], 'to': [round(v, 3) for v in (x1, y1, z1)], 'faces': f}
    if rotacao: e['rotation'] = dict(angle=rotacao[1], axis=rotacao[0], origin=list(rotacao[2]))
    if brilho: e['light_emission'] = brilho; e['shade'] = False
    return e

def aro(cx, cy, raio, esp, prof, mat, pular=()):
    """Aro de 8 lados no plano XY."""
    saida = []; lado = 2 * raio * math.tan(math.pi / 8) + esp * .5
    for k in range(4):
        for s in (1, -1):
            idx = k + (0 if s == 1 else 4)
            if idx in pular: continue
            ang = {0: 0, 1: 45, 2: 0, 3: -45}[k]
            if k == 2: c = cubo(cx - s * raio - esp / 2, cy - lado / 2, 8 - prof / 2, cx - s * raio + esp / 2, cy + lado / 2, 8 + prof / 2, mat)
            else: c = cubo(cx - lado / 2, cy + s * raio - esp / 2, 8 - prof / 2, cx + lado / 2, cy + s * raio + esp / 2, 8 + prof / 2, mat, ('z', ang, (cx, cy, 8)) if ang else None)
            saida.append(c)
    return saida

def gema(cx, cy, r, luz=13):
    return [cubo(cx - r, cy - r, 8 - r, cx + r, cy + r, 8 + r, 'g', ('z', 45, (cx, cy, 8)), luz),
            cubo(cx - r * .8, cy - r * .8, 8 - r * 1.15, cx + r * .8, cy + r * .8, 8 + r * 1.15, 'g', None, luz)]

def haste(base, topo, r, mat='m'):
    return [cubo(8 - r, base, 8 - r, 8 + r, topo, 8 + r, mat)]

DISPLAY = {
    'thirdperson_righthand': dict(rotation=[0, -90, -30], translation=[0, 3, .5], scale=[.82] * 3),
    'thirdperson_lefthand': dict(rotation=[0, 90, 30], translation=[0, 3, .5], scale=[.82] * 3),
    'firstperson_righthand': dict(rotation=[0, -90, 12], translation=[1, 1.2, -1.5], scale=[.42] * 3),
    'firstperson_lefthand': dict(rotation=[0, 90, -12], translation=[1, 1.2, -1.5], scale=[.42] * 3),
    'ground': dict(rotation=[0, 0, 45], translation=[0, 3, 0], scale=[.45] * 3),
    'gui': dict(rotation=[0, 0, -45], translation=[-1.4, -1.4, 0], scale=[.47] * 3),
    'fixed': dict(rotation=[0, 180, -45], translation=[0, 0, 0], scale=[.6] * 3),
    'head': dict(rotation=[0, 0, 0], translation=[0, 14, 0], scale=[1] * 3)}
def modelo(nome, elementos):
    json.dump(dict(credit='Modelo original - Magias da Jornada', texture_size=[32, 32], gui_light='front',
                   textures={'0': f'magiasfrieren:item/{nome}', 'particle': f'magiasfrieren:item/{nome}'}, elements=elementos, display=DISPLAY),
              open(f'{R}/models/item/{nome}.json', 'w'))
    json.dump(dict(model=dict(type='minecraft:model', model=f'magiasfrieren:item/{nome}')), open(f'{R}/items/{nome}.json', 'w'))

atlas('cajado_aprendiz', (hexa('5b3a20'), hexa('9a6a3c')), (hexa('8a6a3a'), hexa('d8b06a')), (hexa('2f6fd6'), hexa('9fe0ff')), hexa('4a78b8'))
modelo('cajado_aprendiz', haste(-14, 22, .8) + [
    cubo(6.8, -15, 6.8, 9.2, -13, 9.2, 'o'), cubo(6.7, 20.5, 6.7, 9.3, 22, 9.3, 'o'), cubo(6.9, 4, 6.9, 9.1, 9, 9.1, 't'),
    cubo(5.2, 21.5, 7.4, 6.4, 27.5, 8.6, 'm', ('z', 22.5, (5.8, 21.5, 8))), cubo(9.6, 21.5, 7.4, 10.8, 27.5, 8.6, 'm', ('z', -22.5, (10.2, 21.5, 8))),
    cubo(4.2, 26, 7.5, 5.2, 30, 8.5, 'm', ('z', -22.5, (4.7, 27, 8))), cubo(10.8, 26, 7.5, 11.8, 30, 8.5, 'm', ('z', 22.5, (11.3, 27, 8)))] + gema(8, 26.2, 1.7))

atlas('cajado_viajante', (hexa('2a1c2e'), hexa('54395a')), (hexa('8f9bb3'), hexa('f0f5ff')), (hexa('0f8f86'), hexa('a8fff0')), hexa('1f6f78'))
modelo('cajado_viajante', haste(-15, 21, .75) + [
    cubo(6.9, -16, 6.9, 9.1, -14, 9.1, 'o'), cubo(6.6, 19, 6.6, 9.4, 20, 9.4, 'o'), cubo(6.9, 20, 6.9, 9.1, 21.4, 9.1, 'o'), cubo(6.9, 3, 6.9, 9.1, 3.8, 9.1, 'o'),
    cubo(6.9, 9, 6.9, 9.1, 9.8, 9.1, 'o'), cubo(7, 3.8, 7, 9, 9, 9, 't'),
    cubo(9.2, 12.5, 7.7, 10.2, 19.4, 8.3, 't', ('z', 22.5, (9.7, 19.4, 8))), cubo(5.8, 13.8, 7.7, 6.8, 19.4, 8.3, 't', ('z', -22.5, (6.3, 19.4, 8))),
    cubo(7.5, 20.8, 7.5, 8.5, 23.6, 8.5, 'o')] + aro(8, 26, 4.3, 1.1, 1.3, 'o', pular=(0,)) + aro(8, 26, 3.1, .4, .6, 'g') + gema(8, 26, 1.5))

atlas('cajado_estelar', (hexa('cfc6e0'), hexa('fbf8ff')), (hexa('b9862c'), hexa('ffe9a0')), (hexa('7a2fe0'), hexa('f0c8ff')), hexa('5a3aa8'))
raios = []
for k, a in enumerate((0, 45, 90, -45)):
    c = 6.0 if k % 2 == 0 else 4.4
    raios += [cubo(8 - .55, 26 - c, 7.6, 8 + .55, 26 + c, 8.4, 'o', ('z', a, (8, 26, 8)) if a not in (0, 90) else None) if a != 90
              else cubo(8 - c, 26 - .55, 7.6, 8 + c, 26 + .55, 8.4, 'o')]
modelo('cajado_estelar', haste(-16, 20, .75) + [
    cubo(6.8, -16, 6.8, 9.2, -13.5, 9.2, 'o'), cubo(6.5, 17.6, 6.5, 9.5, 18.6, 9.5, 'o'), cubo(6.9, 18.6, 6.9, 9.1, 20.4, 9.1, 'o'),
    cubo(6.9, 2, 6.9, 9.1, 2.8, 9.1, 'o'), cubo(6.9, 9.4, 6.9, 9.1, 10.2, 9.1, 'o'), cubo(7, 2.8, 7, 9, 9.4, 9, 't'),
    cubo(9, 14, 7.2, 9.8, 16, 8.8, 'g', None, 10), cubo(6.2, 14, 7.2, 7, 16, 8.8, 'g', None, 10)] + raios + aro(8, 26, 3.4, .7, 1.1, 'o') + gema(8, 26, 1.7, 15))

# ------------------------------------------------ ícones 32x32
N = 256
def nova(): return Image.new('RGBA', (N, N), (0, 0, 0, 0))
def brilhar(im, forca=10):
    b = im.filter(ImageFilter.GaussianBlur(forca)); b = Image.alpha_composite(b, b); return Image.alpha_composite(b, im)
def pol(cx, cy, r, a): return (cx + math.cos(a) * r, cy + math.sin(a) * r)
def icone(nome, cor, desenho):
    c = hexa(cor); fundo = nova(); d = ImageDraw.Draw(fundo)
    for r in range(124, 0, -2): d.ellipse([128 - r, 128 - r, 128 + r, 128 + r], fill=mix(mix(c, (16, 10, 32), .55), (16, 10, 32), r / 124) + (255,))
    d.ellipse([6, 6, 250, 250], outline=mix(c, (255, 255, 255), .25) + (255,), width=9)
    camada = nova(); desenho(ImageDraw.Draw(camada), c, mix(c, (255, 255, 255), .7) + (255,))
    im = Image.alpha_composite(fundo, brilhar(camada)); im.resize((32, 32), Image.LANCZOS).save(f'{R}/textures/gui/magia/{nome}.png')
def circ(d, x, y, r, cor, w): d.ellipse([x - r, y - r, x + r, y + r], outline=cor, width=w)
def d_zol(d, c, l):
    d.polygon([(52, 176), (80, 204), (222, 58), (198, 34)], fill=c + (255,)); d.polygon([(64, 184), (72, 192), (216, 46), (210, 40)], fill=(255, 255, 255, 255)); circ(d, 78, 178, 44, l, 9)
def d_sal(d, c, l):
    for i, (x, y) in enumerate([(56, 150), (82, 92), (128, 66), (174, 92), (200, 150)]):
        circ(d, x, y, 20, l, 8); d.line([(x, y), (128 + (x - 128) * .15, 206)], fill=(255, 255, 255, 255), width=8)
def d_cor(d, c, l):
    d.polygon([pol(104, 128, 100, a / 20) for a in range(-22, 23)] + [pol(70, 128, 104, a / 24) for a in range(22, -23, -1)], fill=l)
    d.line([pol(104, 128, 100, a / 20) for a in range(-22, 23)], fill=(255, 255, 255, 255), width=9)
def d_rai(d, c, l):
    d.polygon([(150, 26), (76, 142), (122, 142), (98, 232), (184, 106), (134, 106)], fill=l); d.line([(144, 40), (94, 134), (134, 134), (112, 204)], fill=(255, 255, 255, 255), width=8)
def d_cha(d, c, l):
    d.polygon([(128, 24), (176, 96), (200, 156), (172, 214), (128, 228), (84, 214), (56, 156), (92, 118), (100, 72)], fill=c + (255,))
    d.polygon([(132, 104), (164, 160), (152, 208), (128, 218), (102, 206), (94, 168), (118, 146)], fill=(255, 226, 130, 255))
def d_pas(d, c, l):
    for k in range(3): x = 56 + k * 48; d.line([(x, 72), (x + 52, 128), (x, 184)], fill=(255, 255, 255, 255) if k == 2 else l, width=20, joint='curve')
def d_flo(d, c, l):
    for k in range(5): x, y = pol(128, 128, 48, -math.pi / 2 + k * math.tau / 5); d.ellipse([x - 36, y - 36, x + 36, y + 36], fill=l, outline=c + (255,), width=7)
    d.ellipse([102, 102, 154, 154], fill=(255, 224, 120, 255))
for a in [('zoltraak', 'b48cff', d_zol), ('salva', '9c7bff', d_sal), ('reelseiden', '7cc6ff', d_cor), ('judradjim', 'ffd34d', d_rai), ('vollzanbel', 'ff6a24', d_cha), ('jilwer', '5fe0bd', d_pas), ('campo_de_flores', 'ff8fc8', d_flo)]: icone(*a)

# ------------------------------------------------ painel, casas e roda
S = 6; p = Image.new('RGBA', (160 * S, 40 * S)); d = ImageDraw.Draw(p)
d.rounded_rectangle([18 * S, 2 * S, 158 * S, 38 * S - 1], 5 * S, fill=(20, 14, 40, 205), outline=hexa('b9924a') + (255,), width=S)
d.rounded_rectangle([20 * S, 4 * S, 156 * S, 36 * S], 4 * S, outline=(120, 96, 190, 110), width=S // 2)
d.regular_polygon((20 * S, 20 * S, 20 * S), 6, fill=(20, 14, 40, 255), outline=hexa('e2c078') + (255,)); d.regular_polygon((20 * S, 20 * S, 19 * S), 6, outline=hexa('b9924a') + (255,), fill=(28, 20, 56, 255))
p.resize((160, 40), Image.LANCZOS).save(f'{R}/textures/gui/painel.png')
for nome, borda, dentro in (('casa', hexa('8f76c8'), (20, 14, 40, 215)), ('casa_ativa', hexa('ffe3a0'), (52, 36, 96, 235))):
    im = Image.new('RGBA', (320, 320)); d = ImageDraw.Draw(im)
    d.regular_polygon((160, 160, 150), 6, fill=dentro, outline=borda + (255,), width=12); im = brilhar(im, 7) if nome == 'casa_ativa' else im
    im.resize((40, 40), Image.LANCZOS).save(f'{R}/textures/gui/{nome}.png')
def roda(n):
    q = n * 3; k = q / 768; im = Image.new('RGBA', (q, q)); d = ImageDraw.Draw(im); m = q / 2; cor = hexa('c9b2ff') + (235,); fraca = hexa('8d74d8') + (170,)
    for r, w, c in ((372, 6, cor), (358, 2, fraca), (296, 4, cor), (150, 4, cor), (138, 2, fraca)): circ(d, m, m, r * k, c, max(1, round(w * k)))
    rnd = random.Random(8)
    for i in range(36):
        a = i * math.tau / 36; cx, cy = pol(m, m, 327 * k, a); ux, uy = math.cos(a), math.sin(a)
        for _ in range(3):
            pts = [(cx + ux * rr * k - uy * tt * k, cy + uy * rr * k + ux * tt * k) for rr, tt in ((rnd.choice((-17, 0, 17)), rnd.choice((-11, 0, 11))) for _ in range(2))]
            d.line(pts, fill=cor, width=max(1, round(4 * k)))
    for i in range(7):
        a = -math.pi / 2 + i * math.tau / 7
        d.line([pol(m, m, 296 * k, a), pol(m, m, 296 * k, a + 3 * math.tau / 7)], fill=fraca, width=max(1, round(3 * k)))
    return brilhar(im, 5 * k).resize((n, n), Image.LANCZOS)
roda(256).save(f'{R}/textures/gui/roda.png')
ic = Image.new('RGBA', (256, 256), (22, 14, 46, 255)); ic = Image.alpha_composite(ic, roda(256)); f = Image.open(f'{R}/textures/gui/magia/campo_de_flores.png').resize((96, 96), Image.NEAREST); ic.alpha_composite(f, (80, 80)); ic.save(f'{R}/icone.png')
