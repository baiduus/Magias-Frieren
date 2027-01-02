"""Gera texturas, ícones e modelos 3D originais. Rodar: python3 tools/arte.py"""
import json, math, os, random
from PIL import Image, ImageDraw, ImageFilter
R = os.path.join(os.path.dirname(__file__), '../src/main/resources/assets/magiasfrieren')
for d in ('textures/item', 'textures/gui/magia', 'textures/entity', 'models/item', 'items', 'lang'): os.makedirs(f'{R}/{d}', exist_ok=True)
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
def d_tor(d, c, l):
    for s in (-1, 1): d.line([(40 + k * 6, 200 - k * 5 + s * 26 * math.sin(k * .42)) for k in range(30)], fill=c + (255,), width=13, joint='curve')
    d.polygon([(36, 190), (50, 214), (226, 64), (206, 36)], fill=l); d.polygon([(46, 196), (54, 206), (216, 54), (208, 46)], fill=(255, 255, 255, 255))
def d_est(d, c, l):
    P = [(58, 176), (88, 92), (148, 62), (204, 104), (176, 180)]; d.line(P, fill=c + (255,), width=6)
    for (x, y), r in zip(P, (22, 30, 24, 40, 26)): d.polygon([pol(x, y, r if k % 2 == 0 else r * .28, -math.pi / 2 + k * math.pi / 4) for k in range(8)], fill=(255, 255, 255, 255) if r == 40 else l)
def d_gea(d, c, l):
    for x, h, w, t in ((70, 92, 24, -22), (186, 104, 24, 20), (102, 142, 28, -9), (156, 150, 28, 9), (128, 190, 32, 0)):
        d.polygon([(x - w, 216), (x - w * .7 + t, 236 - h * .75), (x + t * 1.6, 224 - h), (x, 216)], fill=l); d.polygon([(x, 216), (x + t * 1.6, 224 - h), (x + w * .7 + t, 236 - h * .75), (x + w, 216)], fill=mix(c, (20, 60, 130), .3) + (255,))
for a in [('zoltraak', 'b48cff', d_zol), ('salva', '9c7bff', d_sal), ('reelseiden', '7cc6ff', d_cor), ('judradjim', 'ffd34d', d_rai), ('vollzanbel', 'ff6a24', d_cha), ('jilwer', '5fe0bd', d_pas), ('campo_de_flores', 'ff8fc8', d_flo), ('torrente_esmeralda', '3fe08a', d_tor), ('estrelas_cacadoras', 'ffc46b', d_est), ('geada_crescente', '9fe4ff', d_gea)]: icone(*a)

B_ = (255, 255, 255, 255)
def esfera(d, x, y, r, c):
    for k in range(12, 0, -1): d.ellipse([x - r * k / 12, y - r * k / 12, x + r * k / 12, y + r * k / 12], fill=mix((255, 255, 255), c, (k / 12) ** 1.6) + (255,))
def d_azul(d, c, l):
    for k in range(3):
        a0 = k * math.tau / 3; d.line([pol(128, 128, 100 - i * 2.6, a0 + i * .11) for i in range(28)], fill=l, width=13, joint='curve')
    esfera(d, 128, 128, 36, c)
def d_verm(d, c, l):
    for k in range(8): d.polygon([pol(128, 128, 104 if k % 2 else 82, k * math.tau / 8), pol(128, 128, 42, k * math.tau / 8 + .2), pol(128, 128, 42, k * math.tau / 8 - .2)], fill=l)
    esfera(d, 128, 128, 40, c)
def d_roxo(d, c, l):
    esfera(d, 128, 128, 74, c); circ(d, 128, 128, 94, l, 7)
    d.line([(46, 150), (92, 118), (110, 146), (160, 104), (212, 118)], fill=B_, width=7)
def d_vazio(d, c, l):
    d.ellipse([34, 72, 222, 184], outline=l, width=11); esfera(d, 128, 128, 46, c); d.ellipse([106, 106, 150, 150], fill=(8, 6, 22, 255))
    for k in range(10): x, y = pol(128, 128, 98, k * math.tau / 10 + .3); d.ellipse([x - 5, y - 5, x + 5, y + 5], fill=B_)
def talho(d, x0, y0, x1, y1, w, cor):
    mx, my, a = (x0 + x1) / 2, (y0 + y1) / 2, math.atan2(y1 - y0, x1 - x0) + math.pi / 2; ox, oy = math.cos(a) * w, math.sin(a) * w
    d.polygon([(x0, y0), (mx + ox, my + oy), (x1, y1), (mx - ox, my - oy)], fill=cor)
def d_desm(d, c, l):
    for k in (-1, 0, 1): talho(d, 60 + k * 34, 200 + k * 10, 190 + k * 34, 50 + k * 10, 9, l if k else B_)
def d_cliv(d, c, l): talho(d, 44, 64, 212, 192, 15, l); talho(d, 212, 64, 44, 192, 15, B_)
def d_fuga(d, c, l):
    d.polygon([(214, 42), (150, 62), (196, 106)], fill=B_); d.line([(190, 66), (74, 182)], fill=l, width=15)
    for k in range(3): d.polygon([(70 + k * 26, 186 - k * 26), (30 + k * 30, 178 - k * 24), (52 + k * 26, 214 - k * 30), (88 + k * 24, 216 - k * 26)], fill=(255, 190 - k * 40, 80, 255))
def d_sant(d, c, l):
    d.polygon([(30, 104), (76, 72), (180, 72), (226, 104), (196, 100), (60, 100)], fill=l); d.polygon([(66, 62), (128, 34), (190, 62)], fill=l)
    for x in (78, 114, 150): d.rectangle([x, 100, x + 14, 190], fill=B_)
    d.rectangle([54, 190, 202, 206], fill=l)
def d_lobo(d, c, l):
    d.polygon([(58, 44), (98, 92), (158, 92), (198, 44), (204, 128), (158, 178), (128, 216), (98, 178), (52, 128)], fill=l)
    d.polygon([(82, 122), (112, 138), (88, 144)], fill=(10, 10, 26, 255)); d.polygon([(174, 122), (144, 138), (168, 144)], fill=(10, 10, 26, 255)); d.ellipse([114, 190, 142, 212], fill=(10, 10, 26, 255))
def d_ave(d, c, l):
    d.polygon([(128, 88), (164, 60), (232, 56), (208, 104), (164, 130), (142, 190), (128, 214), (114, 190), (92, 130), (48, 104), (24, 56), (92, 60)], fill=l); d.polygon([(136, 96), (112, 148), (128, 148), (118, 190), (148, 134), (132, 134)], fill=(30, 22, 60, 255))
def d_merg(d, c, l):
    for r, w in ((100, 9), (74, 7)): d.ellipse([128 - r, 164 - r * .36, 128 + r, 164 + r * .36], outline=l, width=w)
    d.polygon([(128, 172), (90, 108), (114, 108), (114, 46), (142, 46), (142, 108), (166, 108)], fill=B_)
def d_colo(d, c, l):
    d.polygon([(92, 92), (164, 92), (222, 120), (204, 196), (52, 196), (34, 120)], fill=l); d.rounded_rectangle([98, 44, 158, 104], 10, fill=B_); d.rectangle([106, 70, 150, 80], fill=(16, 16, 40, 255)); d.polygon([(98, 60), (84, 22), (112, 48)], fill=B_); d.polygon([(158, 60), (172, 22), (144, 48)], fill=B_)
def d_jard(d, c, l):
    for k in range(4): x = 62 + k * 44; d.polygon([(x - 18, 200), (x - 6, 110 - (k % 2) * 38), (x + 14, 62 + (k % 2) * 28), (x + 6, 120), (x + 20, 200)], fill=l)
    d.ellipse([28, 182, 228, 222], fill=(16, 18, 48, 255), outline=l, width=7)
def d_punho(d, c, l):
    d.rounded_rectangle([82, 92, 186, 180], 18, fill=B_)
    for k in range(3): d.line([(108 + k * 26, 94), (108 + k * 26, 136)], fill=mix(c, (20, 20, 60), .5) + (255,), width=6)
    d.rounded_rectangle([64, 120, 110, 164], 14, fill=l)
    for a in (-2.5, -2, -1.5, -1): d.line([pol(134, 136, 84, a), pol(134, 136, 112, a + .14)], fill=l, width=11)
def d_inv(d, c, l):
    d_punho(d, c, l)
    for y in (84, 128, 172): d.line([(22, y), (58, y)], fill=B_, width=9)
def d_enx(d, c, l):
    for k in range(7): x = 52 + (k * 61) % 150; y = 48 + k * 24; talho(d, x - 34, y + 22, x + 44, y - 22, 7, B_ if k % 3 == 0 else l)
def d_grade(d, c, l):
    for k in range(4):
        o = 58 + k * 47; talho(d, o, 34, o, 222, 7, l); talho(d, 34, o, 222, o, 7, B_)
def d_teia(d, c, l):
    for k in range(8): d.line([(128, 128), pol(128, 128, 104, k * math.tau / 8 + .2)], fill=B_ if k % 2 else l, width=9)
    for r in (42, 72, 98): d.line([pol(128, 128, r * (1 if k % 2 else .86), k * math.tau / 16 + .2) for k in range(17)], fill=l, width=7, joint='curve')
def d_mundo(d, c, l):
    d.ellipse([44, 44, 212, 212], fill=mix(c, (20, 10, 40), .55) + (255,), outline=l, width=6); talho(d, 14, 168, 242, 88, 22, (8, 2, 6, 255)); talho(d, 14, 168, 242, 88, 9, B_)
def d_raj(d, c, l):
    for k, (x, y) in enumerate(((44, 60), (128, 34), (60, 150), (150, 128))):
        d.line([(x - 26, y + 40), (x + 14, y + 26)], fill=l, width=9); d.rounded_rectangle([x, y, x + 66, y + 60], 14, fill=B_ if k == 3 else l)
        for q in range(2): d.line([(x + 22 + q * 20, y + 4), (x + 22 + q * 20, y + 28)], fill=mix(c, (10, 10, 50), .6) + (255,), width=5)
def d_chute(d, c, l):
    d.line([(70, 46), (120, 112), (196, 164)], fill=B_, width=30, joint='curve'); d.polygon([(178, 140), (226, 150), (214, 188), (168, 182)], fill=B_)
    d.arc([26, 26, 206, 206], 150, 300, fill=l, width=14)
    for k in range(5): x = 60 + k * 36; d.line([(x, 206), (x + (k - 2) * 12, 232)], fill=l, width=9)
def d_sangue(d, c, l):
    talho(d, 20, 226, 238, 22, 13, l); talho(d, 40, 206, 238, 22, 5, B_)
    for x, y, r in ((70, 90, 15), (106, 54, 9), (168, 176, 18), (206, 128, 10)): d.ellipse([x - r, y - r, x + r, y + r], fill=l); d.polygon([(x - r * .8, y - r * .5), (x, y - r * 2.1), (x + r * .8, y - r * .5)], fill=l)
def d_alma(d, c, l):
    d.ellipse([96, 34, 160, 98], fill=B_); d.polygon([(80, 112), (176, 112), (166, 182), (150, 222), (128, 188), (106, 222), (90, 182)], fill=B_)
    d.arc([34, 24, 222, 232], 120, 240, fill=l, width=11); d.arc([34, 24, 222, 232], 300, 60, fill=l, width=11); d.line([(140, 92), (118, 128), (140, 146), (120, 186)], fill=mix(c, (0, 30, 40), .7) + (255,), width=9)
def d_seq(d, c, l):
    for k in range(4):
        x, y = 62 + (k % 2) * 118 + (k // 2) * 10, 66 + (k // 2) * 116
        for q in range(7): a = q * math.tau / 7 + k; d.line([(x, y), pol(x, y, 34 + q % 2 * 22, a)], fill=l, width=9); d.line([(x, y), pol(x, y, 28 + q % 2 * 18, a)], fill=(8, 0, 4, 255), width=4)
        d.ellipse([x - 12, y - 12, x + 12, y + 12], fill=B_)
def d_tele(d, c, l):
    for k, f in ((0, l), (1, B_)):
        x = 84 + k * 88; d.ellipse([x - 20, 44, x + 20, 84], fill=f); d.polygon([(x - 26, 92), (x + 26, 92), (x + 18, 214), (x - 18, 214)], fill=f)
    d.line([(20, 150), (236, 112)], fill=l, width=10)
def d_pazul(d, c, l):
    d_punho(d, c, l)
    for k in range(3): d.arc([20 + k * 14, 20 + k * 14, 236 - k * 14, 236 - k * 14], 20 + k * 120, 100 + k * 120, fill=l, width=11)
def d_orb(d, c, l):
    d.ellipse([34, 84, 222, 172], outline=l, width=8)
    for x, y, r in ((44, 116, 24), (128, 84, 18), (212, 140, 24), (120, 174, 28)): esfera(d, x, y, r, c)
def d_pres(d, c, l):
    for k in range(4): x = 60 + k * 40; r = 34 + k * 20; d.arc([x - r * .5, 128 - r, x + r * .5, 128 + r], 270, 90, fill=B_ if k == 3 else l, width=11)
    d.rounded_rectangle([20, 100, 58, 158], 12, fill=B_)
def d_rel(d, c, l):
    d.ellipse([34, 34, 222, 222], fill=(6, 7, 24, 255), outline=l, width=8); d.polygon([(146, 40), (88, 138), (122, 138), (104, 216), (174, 112), (136, 112)], fill=B_)
    for x, y in ((72, 86), (190, 88), (184, 176), (66, 166)): d.ellipse([x - 5, y - 5, x + 5, y + 5], fill=l)
def lua_c(d, x, y, r, f, corte, fundo):
    """Lua crescente: disco claro menos um disco deslocado."""
    im = Image.new('L', (256, 256)); q = ImageDraw.Draw(im); q.ellipse([x - r, y - r, x + r, y + r], fill=255); q.ellipse([x - r + corte, y - r * 1.02, x + r + corte, y + r * 1.02], fill=0)
    d.bitmap((0, 0), im, fill=f)
def ondas(d, y, l, n=3, w=10):
    for k in range(n): d.line([(24 + i * 4, y + k * 24 + math.sin(i * .36 + k * 1.3) * 9) for i in range(53)], fill=l, width=w, joint='curve')
def d_cres(d, c, l): lua_c(d, 118, 128, 92, B_, 44, None); d.arc([44, 34, 232, 222], 300, 60, fill=l, width=9)
def d_onda(d, c, l):
    d.polygon([(22, 208), (52, 120), (104, 62), (168, 46), (216, 78), (222, 116), (198, 98), (164, 100), (148, 132), (164, 170), (232, 208)], fill=l)
    d.line([(52, 128), (106, 70), (168, 54), (214, 84)], fill=B_, width=13, joint='curve'); ondas(d, 196, B_, 1, 9)
def d_refl(d, c, l):
    for k in range(3): r = 96 - k * 28; d.arc([128 - r, 150 - r * .42, 128 + r, 150 + r * .42], 20 + k * 70, 300 + k * 70, fill=l, width=11)
    d.polygon([(128, 24), (166, 78), (142, 74), (146, 152), (110, 152), (114, 74), (90, 78)], fill=B_)
def d_esp(d, c, l):
    d.ellipse([54, 30, 202, 226], fill=mix(c, (16, 30, 90), .55) + (255,), outline=l, width=12); lua_c(d, 122, 108, 40, B_, 20, None)
    for k in range(3): d.line([(84 + k * 8, 164 + k * 16), (172 - k * 8, 164 + k * 16)], fill=l, width=7)
def d_fases(d, c, l):
    for k in range(8):
        x, y = pol(128, 128, 84, k * math.tau / 8 - math.pi / 2); d.ellipse([x - 24, y - 24, x + 24, y + 24], fill=(16, 20, 54, 255), outline=l, width=4)
        if k == 4: d.ellipse([x - 22, y - 22, x + 22, y + 22], fill=B_)
        elif k: lua_c(d, x, y, 21, B_, (9 * k if k < 4 else -9 * (8 - k)), None)
def d_salto(d, c, l):
    d.arc([26, 62, 230, 292], 188, 352, fill=l, width=13); lua_c(d, 128, 84, 46, B_, 22, None); ondas(d, 214, l, 1, 11)
def d_passo(d, c, l):
    lua_c(d, 78, 150, 44, l, 20, None); d.ellipse([140, 46, 220, 126], fill=B_); d.line([(112, 126), (146, 104)], fill=l, width=9)
    for x, y in ((52, 78), (196, 176), (128, 208)): d.ellipse([x - 7, y - 7, x + 7, y + 7], fill=l)
def d_corr(d, c, l):
    for k in range(3): r = 98 - k * 30; d.arc([128 - r, 128 - r, 128 + r, 128 + r], k * 110, k * 110 + 215, fill=B_ if k == 1 else l, width=15)
    d.ellipse([112, 112, 144, 144], fill=B_)
def d_plena(d, c, l):
    for k in range(12): d.line([pol(128, 128, 82, k * math.tau / 12), pol(128, 128, 108, k * math.tau / 12)], fill=l, width=10)
    d.ellipse([60, 60, 196, 196], fill=B_)
    for x, y, r in ((104, 106, 15), (150, 128, 20), (112, 156, 11)): d.ellipse([x - r, y - r, x + r, y + r], fill=mix(c, (60, 60, 90), .45) + (255,))
def d_ecl(d, c, l):
    for k in range(16): a = k * math.tau / 16; d.line([pol(128, 104, 66, a), pol(128, 104, 96 if k % 2 else 82, a)], fill=l, width=9)
    d.ellipse([62, 38, 194, 170], fill=B_); d.ellipse([72, 48, 184, 160], fill=(6, 5, 14, 255)); d.polygon([(110, 168), (146, 168), (160, 238), (96, 238)], fill=l)
def d_queda(d, c, l):
    for x in (70, 128, 186): d.line([(x, 14), (x, 62)], fill=l, width=11)
    d.ellipse([54, 52, 202, 200], fill=B_)
    for x, y, r in ((104, 100, 17), (150, 122, 23), (110, 154, 13), (158, 84, 9)): d.ellipse([x - r, y - r, x + r, y + r], fill=mix(c, (60, 70, 120), .45) + (255,))
    ondas(d, 218, l, 1, 12)
def d_plen(d, c, l):
    d.ellipse([66, 26, 190, 150], fill=B_); d.ellipse([92, 56, 122, 86], fill=mix(c, (60, 70, 120), .4) + (255,)); d.ellipse([132, 88, 172, 128], fill=mix(c, (60, 70, 120), .4) + (255,))
    ondas(d, 172, l, 3, 9); d.line([(108, 196), (148, 196)], fill=B_, width=9); d.line([(116, 220), (140, 220)], fill=B_, width=9)
for a in [('passo_de_fase', 'aebeff', d_passo), ('onda_de_prata', '6fb8ff', d_onda), ('refluxo', '4f7ce8', d_refl), ('espelho_dagua', '7fd0e0', d_esp), ('corrente_guiada', '5fc8dc', d_corr), ('lua_plena', 'ffe08a', d_plena), ('eclipse', 'ffb45a', d_ecl), ('queda_da_lua', 'b8bcd8', d_queda), ('mar_de_plenilunio', '7f98f0', d_plen), ('teletransporte', '7fc4ff', d_tele), ('punho_do_azul', '2f8cff', d_pazul), ('vermelho_orbital', 'ff5040', d_orb), ('pressao_do_infinito', 'cfe8ff', d_pres), ('dominio_relampago', '8fa8ff', d_rel), ('rajada_divergente', '4f9bff', d_raj), ('chute_manji', '7fd0ff', d_chute), ('sangue_perfurante', 'e0182c', d_sangue), ('golpe_na_alma', '8ff0e0', d_alma), ('kokusen_em_sequencia', 'ff2030', d_seq), ('enxurrada', 'ff5060', d_enx), ('grade_de_cortes', 'e8303c', d_grade), ('teia_de_cortes', 'c81e2c', d_teia), ('corte_do_mundo', 'd8a0a8', d_mundo), ('azul', '3fa0ff', d_azul), ('vermelho', 'ff3a3a', d_verm), ('roxo', 'a24bff', d_roxo), ('vazio_ilimitado', '9fc8ff', d_vazio), ('desmantelar', 'ff6a5a', d_desm), ('clivar', 'ff4030', d_cliv),
          ('fuga', 'ff8a2a', d_fuga), ('santuario_malevolente', 'd0202a', d_sant), ('lobos_de_sombra', '8fa0c8', d_lobo), ('ave_do_trovao', 'e8d26a', d_ave), ('mergulho_sombrio', '5a6aa8', d_merg),
          ('colosso_de_sombra', 'c8d0e8', d_colo), ('jardim_das_sombras', '4a5aa0', d_jard), ('punho_divergente', '6fb4ff', d_punho), ('investida', '9ad0ff', d_inv)]: icone(*a)

# ------------------------------------------------ pergaminhos, quadro de impacto e criaturas
def pergaminho(nome, cor):
    c = hexa(cor); im = nova(); d = ImageDraw.Draw(im); papel, dobra = hexa('e6d6ae'), hexa('8a5a34')
    d.polygon([(72, 60), (196, 40), (190, 196), (66, 216)], fill=papel + (255,), outline=hexa('5b3a20') + (255,))
    for a, b in (((58, 50), (212, 26)), ((50, 222), (204, 198))): d.line([a, b], fill=hexa('4a2c18') + (255,), width=34); d.line([a, b], fill=dobra + (255,), width=20); [d.ellipse([x - 12, y - 12, x + 12, y + 12], fill=hexa('d8b06a') + (255,)) for x, y in (a, b)]
    circ(d, 130, 126, 40, c + (255,), 13); d.line([(130, 84), (130, 168)], fill=c + (255,), width=13); d.line([(92, 112), (168, 140)], fill=c + (255,), width=11)
    im.resize((16, 16), Image.LANCZOS).save(f'{R}/textures/item/{nome}.png')
    json.dump(dict(parent='minecraft:item/generated', textures=dict(layer0=f'magiasfrieren:item/{nome}')), open(f'{R}/models/item/{nome}.json', 'w'))
    json.dump(dict(model=dict(type='minecraft:model', model=f'magiasfrieren:item/{nome}')), open(f'{R}/items/{nome}.json', 'w'))
for a in (('pergaminho_ilimitado', '2f7fe8'), ('pergaminho_santuario', 'c02028'), ('pergaminho_sombras', '26305e'), ('pergaminho_itadori', 'e8508a'), ('pergaminho_naiara', '8fa4ff')): pergaminho(*a)

rnd = random.Random(5); im = Image.new('RGBA', (1024, 1024)); d = ImageDraw.Draw(im)
for i in range(150):
    a = rnd.uniform(0, math.tau); r = rnd.uniform(250, 440); w = rnd.uniform(.004, .028)
    d.polygon([pol(512, 512, r, a), pol(512, 512, 800, a - w), pol(512, 512, 800, a + w)], fill=B_)
im.resize((256, 256), Image.LANCZOS).save(f'{R}/textures/gui/impacto.png')

def caixas(classe):
    """Lê do próprio modelo onde cada caixa cai na textura."""
    import re
    j = open(os.path.join(os.path.dirname(__file__), '../src/client/java/br/magias/frieren/client/Criatura.java')).read()
    j = j[j.index(f'class {classe} extends'):]; j = j[:j.index('public void setupAnim')]
    uv = (0, 0); saida = []
    for m in re.finditer(r'(?:cubo|texOffs)\((\d+), (\d+)\)|addBox\(([^)]*)\)', j):
        if m.group(1): uv = (int(m.group(1)), int(m.group(2)))
        else: saida.append((*uv, *[max(1, math.ceil(float(x.strip().rstrip('f')))) for x in m.group(3).split(',')[-3:]]))
    return saida

def pele(nome, classe, escuro, claro, olho, veio, tipo):
    rnd = random.Random(nome); im = Image.new('RGBA', (128, 128), escuro + (255,)); px = im.load()
    def face(x0, y0, w, h, luz0, luz1, borda):
        franja = [rnd.random() for _ in range(w)]
        for y in range(h):
            for x in range(w):
                if not (0 <= x0 + x < 128 and 0 <= y0 + y < 128): continue
                f = (y + .5) / h; t = luz0 + (luz1 - luz0) * f + rnd.uniform(-.05, .05)
                if tipo == 'pelo':      # mechas: colunas de brilho e comprimento diferentes
                    t += (franja[x] - .5) * .34 + (.2 if (y + int(franja[x] * 5)) % 5 == 0 else 0)
                elif tipo == 'pena':    # penas em fileiras, com ponta clara
                    k = (y + (x // 3 % 2) * 2) % 4; t += (.32 if k == 3 else -.12 if k == 0 else 0) + (-.14 if x % 3 == 2 else 0)
                else:                   # placas de pedra com frestas
                    if (y % 7 == 0) or ((x + (y // 7) * 4) % 8 == 0): t -= .38
                    elif (y % 7 == 1) or ((x + (y // 7) * 4) % 8 == 1): t += .2
                if borda and w > 3 and h > 3 and (x in (0, w - 1) or y == h - 1): t -= .16
                c = mix(escuro, claro, max(0, min(1, t)))
                if veio and rnd.random() < (.05 if tipo == 'pena' else .015) and h > 4: c = mix(c, veio, .85)
                px[x0 + x, y0 + y] = c + (255,)
    for u, v, w, h, d in caixas(classe):
        if u >= 118: continue
        face(u + d, v, w, d, .85, .7, False); face(u + d + w, v, w, d, .12, .2, False)
        for x, l in ((u, d), (u + d, w), (u + d + w, d), (u + d * 2 + w, w)): face(x, v + d, l, h, .82, .28, True)
    for y in range(118, 128):
        for x in range(118, 128): px[x, y] = olho + (255,)
    im.save(f'{R}/textures/entity/{nome}.png')
pele('lobo_claro', 'Lobo', hexa('5d6a8c'), hexa('ffffff'), hexa('38b8ff'), None, 'pelo')
pele('lobo_escuro', 'Lobo', hexa('05060c'), hexa('4a5478'), hexa('ff4040'), None, 'pelo')
pele('ave_do_trovao', 'Ave', hexa('2c160a'), hexa('d98a3a'), hexa('fff6a0'), hexa('ffe066'), 'pena')
pele('colosso_de_sombra', 'Colosso', hexa('3a4056'), hexa('eef2fb'), hexa('ffd040'), hexa('6f8cff'), 'placa')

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
