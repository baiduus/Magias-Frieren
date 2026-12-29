"""
Gera as animações do jogador. Rodar: python3 tools/animacoes.py

Em vez de girar juntas à mão, cada pose diz onde ficam o quadril, as mãos e os pés. A cinemática inversa
calcula ombros, cotovelos, quadris e joelhos, e molas simuladas dão peso, atraso e sobra ao movimento.
"""
import json, math, os
AQUI = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(AQUI, '../src/client/resources/assets/magiasfrieren/player_animations')
os.makedirs(OUT, exist_ok=True)
COTOVELO, JOELHO = -1, 1
g = math.degrees

# ---------------------------------------------------------------- matemática (eixos do Minecraft: -z frente, +y baixo, -x direita)
def rx(v, a): c, s = math.cos(a), math.sin(a); return (v[0], v[1] * c - v[2] * s, v[1] * s + v[2] * c)
def ry(v, a): c, s = math.cos(a), math.sin(a); return (v[0] * c + v[2] * s, v[1], -v[0] * s + v[2] * c)
def rz(v, a): c, s = math.cos(a), math.sin(a); return (v[0] * c - v[1] * s, v[0] * s + v[1] * c, v[2])
def girar(v, p, y, r): return rz(ry(rx(v, math.radians(p)), math.radians(y)), math.radians(r))
def soma(a, b): return tuple(x + y for x, y in zip(a, b))
def sub(a, b): return tuple(x - y for x, y in zip(a, b))
def acos(v): return math.acos(max(-1, min(1, v)))

def vezes(a, k): return tuple(x * k for x in a)
def dot(a, b): return sum(x * y for x, y in zip(a, b))
def cruz(a, b): return (a[1]*b[2]-a[2]*b[1], a[2]*b[0]-a[0]*b[2], a[0]*b[1]-a[1]*b[0])
def norma(a): n = math.sqrt(dot(a, a)) or 1; return vezes(a, 1 / n)

def membro(raiz, alvo, l1, l2, dobra, polo, antes):
    """Dois ossos até o alvo, com o cotovelo ou o joelho apontando para o polo. Devolve pitch, yaw, roll e dobra."""
    d = sub(alvo, raiz); n = max(.5, math.sqrt(dot(d, d))); u = vezes(d, 1 / n); dist = max(abs(l1 - l2) + .3, min(n, (l1 + l2) * .995))
    k = math.pi - acos((l1 * l1 + l2 * l2 - dist * dist) / (2 * l1 * l2))
    a = acos((l1 * l1 + dist * dist - l2 * l2) / (2 * l1 * dist))
    reto = lambda v: sub(v, vezes(u, dot(v, u)))
    # leva junto a direção anterior do cotovelo, para ele nunca saltar de um lado para o outro
    fora = norma(soma(reto(norma(polo)), vezes(reto(antes[4]), .6) if len(antes) > 4 else (0, 0, 0)))
    y = soma(vezes(u, math.cos(a)), vezes(fora, math.sin(a)))
    baixo = norma(sub(vezes(u, dist), vezes(y, l1)))
    z = norma(vezes(sub(baixo, vezes(y, dot(baixo, y))), 1 if dobra > 0 else -1)); x = cruz(y, z)
    # matriz de colunas x, y, z -> ângulos na ordem ZYX do Minecraft
    yaw = math.asin(max(-1, min(1, -x[2]))); pitch = math.atan2(y[2], z[2]); roll = math.atan2(x[1], x[0])
    opcoes = []
    for p, w, r in ((pitch, yaw, roll), (pitch + math.pi, math.pi - yaw, roll + math.pi)):
        v = [g(p), g(w), g(r)]
        v = [e - 360 * round((e - o) / 360) for e, o in zip(v, antes[:3])]
        opcoes.append(v)
    v = min(opcoes, key=lambda o: sum((e - f) ** 2 for e, f in zip(o, antes[:3])))
    return (*v, g(k) * dobra, fora, (x, y, z))

def mm(a, b): return tuple(tuple(sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)) for i in range(3))
def mv(a, v): return tuple(dot(l, v) for l in a)
def tr(a): return tuple(zip(*a))
def colunas(x, y, z): return tr((x, y, z))
def Rx(a): a = math.radians(a); c, s = math.cos(a), math.sin(a); return ((1, 0, 0), (0, c, -s), (0, s, c))
def Ry(a): a = math.radians(a); c, s = math.cos(a), math.sin(a); return ((c, 0, s), (0, 1, 0), (-s, 0, c))
def Rz(a): a = math.radians(a); c, s = math.cos(a), math.sin(a); return ((c, -s, 0), (s, c, 0), (0, 0, 1))
EIXO = (0, math.cos(math.radians(30)), .5)      # direção do cajado no espaço do item

def cajado(braco, dobra, elev, azim, antes):
    """Ângulos do item para o cajado apontar numa direção do mundo. elev: 0 à frente, 90 para cima, 180 para trás."""
    e, a = math.radians(elev), math.radians(azim)
    alvo = (math.cos(e) * math.sin(a), -math.sin(e), -math.cos(e) * math.cos(a))
    w = norma(mv(tr(mm(mm(braco, Rx(dobra)), mm(Rx(-90), Ry(180)))), alvo))
    v = cruz(EIXO, w); c = dot(EIXO, w); k = 1 / (1 + c) if c > -.999 else 0      # giro mais curto entre as duas direções
    V = ((0, -v[2], v[1]), (v[2], 0, -v[0]), (-v[1], v[0], 0)); V2 = mm(V, V)
    M = tuple(tuple((i == j) + V[i][j] + V2[i][j] * k for j in range(3)) for i in range(3))
    y = math.asin(max(-1, min(1, -M[2][0]))); p = math.atan2(M[2][1], M[2][2]); r = math.atan2(M[1][0], M[0][0])
    ops = [[q - 360 * round((q - o) / 360) for q, o in zip(map(g, t), antes)] for t in ((p, y, r), (p + math.pi, math.pi - y, r + math.pi))]
    return min(ops, key=lambda o: sum((q - f) ** 2 for q, f in zip(o, antes)))     # giros em X, Y e Z (o formato troca Y com Z ao carregar)

CANAIS = dict(q=(0, 0, 0), t=(0, 0, 0), d=(-6, 12, 0), e=(6, 12, 0), pd=(-2, 24, 0), pe=(2, 24, 0), i=(30, 0, 0))
MOLA = dict(q=(17, .78), t=(18, .72), d=(23, .66), e=(19, .62), pd=(24, .9), pe=(24, .9), i=(20, .7))

def animar(nome, quadros, fim, volta=None, rapidez=1.0):
    """quadros: (tick, {canal: alvo}). q = quadril, t = giro do tronco, d/e = mãos, pd/pe = pés, i = cajado."""
    alvo = {c: v for c, v in CANAIS.items()}
    inicio = {**CANAIS, **(quadros[0][1] if volta is not None else {})}
    pos = {c: list(inicio[c]) for c in CANAIS}; vel = {c: [0, 0, 0] for c in CANAIS}
    fila = sorted(quadros, key=lambda x: x[0]); moves = []; mem = {}
    voltas = 3 if volta is not None else 1   # nos ciclos, simula antes até estabilizar
    for rodada in range(voltas):
        idx = 0
        for tick in range(fim + 1):
            while idx < len(fila) and fila[idx][0] <= tick: alvo.update(fila[idx][1]); idx += 1
            for passo in range(8):
                if rodada == voltas - 1 and passo % 2 == 0 and (passo == 0 or tick < fim):
                    m = pose(tick + passo / 8, pos, mem)
                    # quadros quebrados só onde o movimento é rápido
                    if passo == 0 or any(abs(m[a][b] - moves[-1][a][b]) > (.12 if b == 'bend' else 7) for a in m if isinstance(m[a], dict) for b in m[a]): moves.append(m)
                for c in CANAIS:
                    f, z = MOLA[c]; f *= rapidez
                    for k in range(3):
                        vel[c][k] += ((alvo[c][k] - pos[c][k]) * f * f - 2 * z * f * vel[c][k]) / 160
                        pos[c][k] += vel[c][k] / 160
    if volta is not None:                    # costura o fim no começo
        a, b = moves[0], moves[-1]
        for m in moves:
            w = max(0, m['tick'] - (fim - 8)) / 8
            for p, v in m.items():
                if isinstance(v, dict):
                    for k in v: v[k] = v[k] + (a[p][k] - b[p][k]) * w * w
    emote = dict(beginTick=0, endTick=fim, stopTick=fim + 6, isLoop=volta is not None, returnTick=0, degrees=True, easeBeforeKeyframe=True, moves=moves)
    for m in moves:
        for v in m.values():
            if isinstance(v, dict):
                for k in v: v[k] = round(v[k], 4 if k == 'bend' else 2)   # a dobra vai em radianos: a biblioteca não converte
    json.dump(dict(version=3, name=nome, author='Magias da Jornada', emote=emote), open(f'{OUT}/{nome}.json', 'w'), separators=(',', ':'))

def pose(tick, c, mem):
    q, t = c['q'], c['t']
    bacia = soma((0, 12, 0), q); pesc = soma(bacia, girar((0, -12, 0), *t))
    od, oe = soma(pesc, girar((-5, 2, 0), *t)), soma(pesc, girar((5, 2, 0), *t))
    ld, le = soma(bacia, ry((-1.9, 0, .1), math.radians(t[1] * .35))), soma(bacia, ry((1.9, 0, .1), math.radians(t[1] * .35)))
    def m(nome, *a): mem[nome] = membro(*a, mem.get(nome, (0, 0, 0))); return mem[nome][:4]
    pd, yd, rd, bd = m('d', od, c['d'], 4, 6, COTOVELO, girar((-.7, .6, .6), 0, t[1], 0))
    pe, ye, re, be = m('e', oe, c['e'], 4, 6, COTOVELO, girar((.7, .6, .6), 0, t[1], 0))
    hd, jd, sd, kd = m('pd', ld, c['pd'], 6, 6, JOELHO, ((c['pd'][0] - ld[0]) * .12, -.5, -1))
    he, je, se, ke = m('pe', le, c['pe'], 6, 6, JOELHO, ((c['pe'][0] - le[0]) * .12, -.5, -1))
    mem['i'] = it = cajado(colunas(*mem['d'][5]), bd, c['i'][0], c['i'][1], mem.get('i', (0, 0, 0)))
    parte = lambda o, p, y, r, b=None: dict(x=o[0], y=o[1], z=o[2], pitch=p, yaw=y, roll=r, **({} if b is None else dict(bend=math.radians(b))))
    return dict(tick=tick, easing='linear', torso=parte(pesc, *t), head=dict(x=pesc[0], y=pesc[1], z=pesc[2]),
                rightArm=parte(od, pd, yd, rd, bd), leftArm=parte(oe, pe, ye, re, be),
                rightLeg=parte(ld, hd, jd, sd, kd), leftLeg=parte(le, he, je, se, ke), rightItem=dict(pitch=it[0], yaw=it[1], roll=it[2]))

# ---------------------------------------------------------------- animações MIT do Animation Overhaul (Kelvin285)
def importar(origem, nome, fator, cauda, dobras, item=None):
    """Alonga o tempo, suaviza as passagens, segura a última pose e acrescenta a dobra de braços e pernas."""
    j = json.load(open(f'{AQUI}/terceiros/{origem}.json'))
    a = next(iter(j['animations'].values())); ossos = {}
    fim = 0
    for osso, canais in a['bones'].items():
        novo = {}
        for canal, v in canais.items():
            if 'vector' in v: v = {'0.0': v}
            q = {}
            for t, k in v.items():
                tt = round(float(t) * fator, 3); fim = max(fim, tt)
                q[str(tt)] = dict(vector=k['vector'] if isinstance(k, dict) else k, easing='easeInOutSine' if float(t) < .1 else 'easeOutCubic')
            novo[canal] = q
        if osso in dobras: novo['bend'] = {str(round(t * fator, 3)): dict(vector=[b, 0, 0], easing='easeInOutSine') for t, b in dobras[osso]}
        ossos[osso] = novo
    if item is not None:
        def em(qs, t):
            qs = sorted((float(a), b) for a, b in qs)
            for (t0, a), (t1, b) in zip(qs, qs[1:]):
                if t0 <= t <= t1: f = (t - t0) / (t1 - t0); return [p + (q - p) * f for p, q in zip(a, b)]
            return qs[-1][1] if t > qs[0][0] else qs[0][1]
        rot = [(t, k['vector']) for t, k in a['bones']['right_arm']['rotation'].items()]; antes = (0, 0, 0); q = {}
        n = 24; T = item[-1][0]
        for i in range(n + 1):
            t = T * i / n; r = em(rot, t); b = em([(x, [y]) for x, y in dobras['right_arm']], t)[0]; e = em(item, t)
            antes = cajado(mm(mm(Rz(r[2]), Ry(r[1])), Rx(r[0])), b, *e, antes)
            q[str(round(t * fator, 4))] = dict(vector=[round(-antes[0], 2), round(-antes[2], 2), round(-antes[1], 2)])
        ossos['right_item'] = dict(rotation=q)
    json.dump(dict(format_version='1.8.0', animations={nome: dict(animation_length=round(fim + cauda, 3), loop='hold_on_last_frame', bones=ossos)}), open(f'{OUT}/{nome}.json', 'w'), separators=(',', ':'))

c, k = COTOVELO, JOELHO
importar('punch_right', 'soco_1', 1.35, .35, dict(right_arm=[(0, 70 * c), (.08, 95 * c), (.16, 20 * c), (.2, 0)], left_arm=[(0, 60 * c), (.16, 80 * c)], right_leg=[(0, 20 * k), (.16, 10 * k)], left_leg=[(0, 45 * k), (.08, 50 * k), (.16, 25 * k)]))
importar('punch_left', 'soco_2', 1.35, .35, dict(left_arm=[(0, 70 * c), (.08, 95 * c), (.16, 20 * c), (.2, 0)], right_arm=[(0, 60 * c), (.16, 80 * c)], left_leg=[(0, 20 * k), (.16, 10 * k)], right_leg=[(0, 45 * k), (.08, 50 * k), (.16, 25 * k)]))
importar('sword_swing_second', 'conjurar_corte', 1.5, .45, dict(right_arm=[(0, 45 * c), (.08, 60 * c), (.24, 8 * c)], left_arm=[(0, 40 * c), (.24, 55 * c)], left_leg=[(0, 40 * k), (.2, 15 * k)], right_leg=[(0, 15 * k), (.24, 30 * k)]), [(0, (95, 40)), (.08, (125, 50)), (.16, (30, 0)), (.24, (-8, -55))])
importar('sword_swing_first', 'desmantelar', 1.25, .4, dict(right_arm=[(0, 55 * c), (.08, 70 * c), (.16, 12 * c), (.24, 5 * c)], left_arm=[(0, 60 * c), (.24, 50 * c)], right_leg=[(0, 45 * k), (.08, 55 * k), (.24, 12 * k)], left_leg=[(0, 12 * k), (.24, 30 * k)]))

# ---------------------------------------------------------------- magias (mãos em torno de y=2 ombro, y=12 cintura; -z à frente)
base = dict(pd=(-3, 24, 3), pe=(3, 24, -2.5))
animar('conjurar_feixe', [
    (0, dict(**base, q=(0, 1.6, 2), t=(-6, 34, 0), d=(-9, 5, 4), e=(3, 5, -8), i=(25, 0, 0))),
    (5, dict(q=(0, 2.4, 2.6), t=(-10, 40, 0), d=(-10, 3, 6), i=(10, 0, 0))),
    (7, dict(pe=(2.5, 24, -7), q=(0, 2.6, -3.6), t=(17, -30, 0), d=(-3, 2.6, -15), e=(9, 9, 5), i=(3, 0, 0))),
    (10, dict(q=(0, 2.2, -1.6), t=(5, -22, 0), d=(-3.5, 1, -11.5), i=(8, 0, 0))),
    (15, dict(q=(0, 1.8, -2.2), t=(9, -24, 0), d=(-3.4, 2.4, -13), i=(2, 0, 0)))], 27, rapidez=1.2)
animar('conjurar_salva', [
    (0, dict(**base, q=(0, 2, 1), t=(6, 10, 0), d=(-6, 9, -6), e=(5, 9, -6), i=(60, 0, 0))),
    (4, dict(q=(0, -.2, .6), t=(-13, 6, 0), d=(-7, -9, -1), e=(12, 1, -2), i=(95, 0, 0))),
    (11, dict(q=(0, .6, 1.2), t=(-17, 12, 0), d=(-8, -9.5, 2), e=(13, -1, 0))),
    (13, dict(pe=(2.5, 24, -7), q=(0, 2.6, -3), t=(14, -24, 0), d=(-3, 2, -14), e=(11, 6, 3), i=(2, 0, 0))),
    *[(13 + 3 * n + s, dict(d=(-3 + (n % 2) * 1.4, 2 - s * .9, -14 + s * 2.6), t=(14 - s * 4, -24 + n * 2, (n % 2) * 4 - 2), q=(0, 2.6 - s * .3, -3 + s))) for n in range(1, 5) for s in (0, 1)]], 38, rapidez=1.15)
animar('conjurar_raio', [
    (0, dict(**base, q=(0, 3.2, 0), t=(16, 14, 0), d=(-7, 12, -4), e=(5, 11, -5), i=(50, 0, 0))),
    (4, dict(q=(0, -.4, .4), t=(-14, 0, 0), d=(-5, -10, 0), e=(12, -1, -1), i=(95, 0, 0))),
    (11, dict(q=(0, .4, 1.6), t=(-22, 6, 0), d=(-6, -9, 5), e=(12, -3, 1))),
    (14, dict(pe=(3, 24, -7.5), q=(0, 5, -4), t=(34, -16, 0), d=(-3, 10, -14), e=(10, 6, 7), i=(-14, 0, 0))),
    (21, dict(q=(0, 4, -3.4), t=(27, -14, 0)))], 36, rapidez=1.25)
animar('conjurar_chamas', [
    (0, dict(**base, q=(0, 2.4, .6), t=(10, 0, 0), d=(-4, 10, -7), e=(4, 10, -7), i=(60, 0, 0))),
    (4, dict(q=(0, 1, .5), t=(-2, 16, 0), d=(-13, 5, -3), e=(13, 5, -3), i=(80, 0, 0))),
    (9, dict(q=(0, -.3, .8), t=(-15, 0, 0), d=(-8, -8, -2), e=(8, -8, -2), i=(95, 0, 0))),
    (15, dict(q=(0, .6, 2.2), t=(-24, 0, 0), d=(-7, -7, 5), e=(7, -7, 5))),
    (18, dict(pe=(3, 24, -7), q=(0, 4, -4), t=(26, 0, 0), d=(-4, 4, -15), e=(4, 4, -15), i=(2, 0, 0))),
    (25, dict(q=(0, 3, -2.8), t=(16, 0, 0), d=(-5, 2, -13), e=(5, 2, -13))),
    (33, dict(t=(18, 3, 0), d=(-6, 1, -12.5), e=(6, 1, -12.5)))], 46, rapidez=1.05)
animar('conjurar_flores', [
    (0, dict(pd=(-2.4, 24, 1), pe=(2.4, 24, -1), q=(0, 1, 0), t=(8, 0, 0), d=(-3, 6, -8), e=(2, 7, -8), i=(82, 0, 0))),
    (7, dict(q=(0, 2.4, .4), t=(18, 0, 0), d=(-2.4, 7, -9), e=(1.6, 8.5, -9))),
    (14, dict(q=(0, -.2, 0), t=(-10, 0, 0), d=(-12, 0, -6), e=(12, 0, -6), i=(60, 0, 0))),
    (22, dict(t=(-15, 6, 2), d=(-13, -3, -3), e=(13, -3, -3))),
    (32, dict(t=(-11, -6, -2), d=(-13, -1, -4), e=(13, -2, -4)))], 52, rapidez=.62)
animar('passo_veloz', [
    (0, dict(pd=(-2.4, 22, 9), pe=(2.4, 23, -5), q=(0, 3.4, -2), t=(38, 0, 0), d=(-8, 7, 13), e=(8, 6, 14), i=(-160, 0, 0))),
    (7, dict(pd=(-2.4, 23, -3), pe=(2.4, 23, 7), q=(0, 2.4, -1), t=(26, 0, 0)))], 13, rapidez=1.3)
animar('escudo', [
    (0, dict(pd=(-3.6, 24, 4), pe=(3.2, 24, -4), q=(0, 2.4, .6), t=(8, 22, 0), e=(1.4, 1.4, -13), d=(-9, 7, 2), i=(70, 0, 0))),
    (30, dict(q=(0, 2.9, .5), t=(10, 23, 0), e=(1.4, 1.9, -13), d=(-9.2, 7.6, 2)))], 60, volta=0, rapidez=.35)

# ---------------------------------------------------------------- técnicas amaldiçoadas
animar('soco_3', [
    (0, dict(pd=(-3, 24, 2), pe=(3, 24, -3), q=(0, 2.4, 1), t=(6, 30, 0), d=(-7, 12, 4), e=(4, 3, -7))),
    (3, dict(pd=(-1, 24, -5), q=(0, -.4, -3.4), t=(-12, -34, -6), d=(-2, -6, -10), e=(8, 8, 4)))], 15, rapidez=1.7)
animar('soco_4', [
    (0, dict(pd=(-3, 24, 5), pe=(3, 24, -2), q=(0, 1.6, 0), t=(0, 40, 0), d=(-8, 4, 3), e=(5, 4, -7))),
    (3, dict(pd=(-1.4, 8.5, -13), pe=(2, 24, 0), q=(0, .4, -2), t=(-24, -30, -10), d=(-10, 7, 4), e=(7, 3, -6))),
    (8, dict(pd=(-2.6, 23, -5), q=(0, 2, -2), t=(4, -18, 0)))], 17, rapidez=1.6)
animar('punho_divergente', [
    (0, dict(pd=(-3.4, 24, 5), pe=(3, 24, -4), q=(0, 4, 2.4), t=(4, 52, 0), d=(-10, 7, 8), e=(2, 3, -10))),
    (5, dict(pe=(2.6, 24, -8), pd=(-3, 24, 6), q=(0, 3.6, -5), t=(20, -42, 0), d=(-1, 2.4, -17), e=(9, 7, 6))),
    (9, dict(q=(0, 3.4, -4.6), t=(17, -40, 0))),
    (11, dict(q=(0, 4, -5.8), t=(25, -46, 0), d=(-1, 3, -18)))], 24, rapidez=1.6)
animar('investida', [
    (0, dict(pd=(-2.4, 23, 10), pe=(2.4, 24, -6), q=(0, 4, -3), t=(34, 20, 0), d=(-8, 5, 8), e=(4, 4, -9))),
    *[(4 + n * 4, dict(t=(16, -34 if n % 2 == 0 else 34, 0), d=(-1, 2 + n % 3 * 2, -16) if n % 2 == 0 else (-6, 4, -2), e=(6, 4, -2) if n % 2 == 0 else (1, 2 + n % 3 * 2, -16),
        pd=(-3, 24, 5 if n % 2 == 0 else -5), pe=(3, 24, -5 if n % 2 == 0 else 5), q=(0, 3, -3))) for n in range(6)]], 32, rapidez=1.9)
animar('soco_final', [
    (0, dict(pd=(-3.6, 24, 5), pe=(3, 24, -3), q=(0, 5, 2), t=(10, 56, 0), d=(-9, 12, 8), e=(3, 4, -9))),
    (3, dict(pe=(2.6, 24, -9), pd=(-3, 24, 8), q=(0, 3.6, -7), t=(28, -50, 0), d=(0, 1, -20), e=(9, 5, 8)))], 22, rapidez=1.9)
animar('tecnica_azul', [
    (0, dict(**base, q=(0, 1.4, 1), t=(-2, 24, 0), d=(-6, 7, -3), e=(4, 10, -4))),
    (6, dict(q=(0, 1.2, -1), t=(4, -18, 0), d=(-3, 0, -13), e=(6, 11, 2))),
    (14, dict(d=(-2.4, -1, -13.5), t=(2, -22, 0)))], 34, rapidez=.95)
animar('tecnica_vermelho', [
    (0, dict(**base, q=(0, 1.2, 1.4), t=(-4, 30, 0), d=(-5, 2, -7), e=(5, 11, -2))),
    (8, dict(q=(0, 1.8, 2), t=(-8, 36, 0), d=(-5, 1, -5))),
    (13, dict(q=(0, 1.6, -1), t=(2, -16, 0), d=(-3, .4, -15), e=(8, 10, 4))),
    (15, dict(q=(0, 1.4, 1.6), t=(-12, -4, 0), d=(-4.5, -5, -9)))], 30, rapidez=1.25)
animar('tecnica_roxo', [
    (0, dict(pd=(-3.4, 24, 2), pe=(3.4, 24, -2), q=(0, 1, 0), t=(-2, 0, 0), d=(-13, 4, -3), e=(13, 4, -3))),
    (8, dict(q=(0, -.3, 0), t=(-10, 0, 0), d=(-14, 1, -2), e=(14, 1, -2))),
    (20, dict(q=(0, 1.6, .6), t=(-2, 0, 0), d=(-11, 1, -8), e=(11, 1, -8))),
    (36, dict(q=(0, 2.6, 1.4), t=(4, 8, 0), d=(-3, 2, -9), e=(3, 2, -9))),
    (42, dict(q=(0, 3.2, 2.2), t=(0, 20, 0), d=(-4, 3, -6), e=(3, 3, -8))),
    (46, dict(pe=(3, 24, -7), pd=(-3.4, 24, 6), q=(0, 2.4, -3), t=(8, -20, 0), d=(-2, 1, -16), e=(8, 9, 3))),
    (49, dict(q=(0, 2, .4), t=(-10, -10, 0), d=(-3.5, -2, -12)))], 72, rapidez=.95)
animar('dominio_mudra', [
    (0, dict(pd=(-2.2, 24, .6), pe=(2.2, 24, -.6), q=(0, .6, 0), t=(3, 0, 0), d=(-5, 8, -6), e=(5, 12, 0))),
    (8, dict(q=(0, 0, 0), t=(-3, -6, 0), d=(-1.6, .4, -7.6), e=(6, 12, 1))),
    (24, dict(t=(-5, -6, 0), d=(-1.6, -.2, -7.4)))], 48, rapidez=.7)
animar('dominio_palmas', [
    (0, dict(pd=(-3, 24, 1), pe=(3, 24, -1), q=(0, 1.2, 0), t=(4, 0, 0), d=(-10, 6, -5), e=(10, 6, -5))),
    (8, dict(q=(0, 2, 0), t=(8, 0, 0), d=(-.7, 4.6, -8), e=(.7, 4.6, -8))),
    (24, dict(q=(0, 2.6, 0), t=(11, 0, 0), d=(-.7, 5, -7.8), e=(.7, 5, -7.8)))], 48, rapidez=.85)
animar('invocar', [
    (0, dict(pd=(-3, 24, 2), pe=(3, 24, -2), q=(0, 1.6, 0), t=(6, 0, 0), d=(-6, 7, -7), e=(6, 7, -7))),
    (5, dict(q=(0, 3.2, 0), t=(16, 0, 0), d=(-1.1, 5, -10.5), e=(1.1, 5, -10.5))),
    (12, dict(q=(0, 1.2, -.6), t=(-4, 0, 0), d=(-6, 1.4, -12), e=(6, 1.4, -12)))], 34, rapidez=1.05)
animar('mergulho', [
    (0, dict(pd=(-3, 24, 4), pe=(3, 24, -4), q=(0, 7, 0), t=(34, 12, 0), d=(-5, 18, -8), e=(6, 14, 4))),
    (6, dict(q=(0, 1, 0), t=(4, 0, 0), d=(-7, 10, -2), e=(7, 10, 2)))], 18, rapidez=1.6)
animar('clivar', [
    (0, dict(**base, q=(0, 2.4, 2), t=(-4, 40, 0), d=(-10, 2, 4), e=(3, 6, -8))),
    (4, dict(pe=(2.6, 24, -8), q=(0, 3.2, -4.6), t=(18, -34, 0), d=(0, 2.4, -16), e=(9, 7, 5))),
    (8, dict(q=(0, 3, -4), t=(14, -42, -6), d=(6, 6, -13)))], 24, rapidez=1.6)
animar('flecha_de_fogo', [
    (0, dict(pd=(-4, 24, 5), pe=(4, 24, -4), q=(0, 1.8, 0), t=(2, -30, 0), d=(-2, 4, -9), e=(1, 4, -9))),
    (8, dict(q=(0, 2.4, .6), t=(0, 58, 0), e=(3, 2, -14), d=(-3, 2.6, -9))),
    (26, dict(q=(0, 3, 1.4), t=(-3, 66, 0), d=(-9, 2.2, 5), e=(3, 1.8, -14))),
    (32, dict(q=(0, 2.2, -1), t=(4, 40, 0), d=(-14, 4, 8), e=(2, 2.4, -15)))], 52, rapidez=.9)
