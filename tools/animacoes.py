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
    if len(antes) > 4:                       # e vira aos poucos: sem isso ele dá um tranco quando o braço estica ou cruza o corpo
        velho = norma(reto(antes[4])); giro = acos(dot(velho, fora)); teto = math.radians(18)
        if giro > teto:
            lado = norma(cruz(u, velho)); fora = norma(soma(vezes(velho, math.cos(teto)), vezes(lado, math.sin(teto) * (1 if dot(lado, fora) >= 0 else -1))))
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

CANAIS = dict(q=(0, 0, 0), t=(0, 0, 0), d=(-6, 12, 0), e=(6, 12, 0), pd=(-2, 24, 0), pe=(2, 24, 0), i=(30, 0, 0), b=(0, 0, 0), h=(0, 0, 0))
MOLA = dict(q=(17, .78), t=(18, .72), d=(23, .66), e=(19, .62), pd=(24, .9), pe=(24, .9), i=(20, .7), b=(20, .8), h=(14, .85))

# Quem sai primeiro quando o gesto tem tempo: o quadril puxa, o tronco segue e as mãos chegam por último (em ticks)
ATRASO = dict(q=0, t=.8, h=1.4, d=1.8, e=2.6, pd=.2, pe=.9, i=2, b=0)

def trajetos(fila, fim, ciclo):
    """Liga as poses numa curva só por canal: nós (tick, valor, seco). O gesto passa pela pose sem frear; só o golpe é um salto, com o corpo recuando antes e escorrendo depois."""
    saida = {}; atual = dict(CANAIS); batidas = set()
    for n, (tick, quadro) in enumerate(fila):
        junto = lambda q: math.dist(*(q.get(c, atual[c]) for c in 'de'))
        dt, dq = [[a - b for a, b in zip(quadro.get(c, atual[c]), atual[c])] for c in 'tq']; folga = tick - fila[n - 1][0] if n else 0
        if n and (abs(dt[0]) >= 20 or abs(dt[1]) >= 60 or abs(dq[2]) >= 4 or folga < 9 and junto(quadro) < 4 and junto({}) > 9): batidas.add(tick)
        atual.update(quadro)
    for c in CANAIS:
        nos = [(0, fila[0][1].get(c, CANAIS[c]), False)]
        for n, (tick, quadro) in enumerate(fila):
            if not n or c not in quadro: continue
            v, (t0, v0, _), antes = quadro[c], nos[-1], fila[n - 1][0]
            depois = next((t for t, q in fila[n + 1:] if c in q), fim); salto = sub(v, v0)
            if c == 'b' or tick in batidas or tick - antes < 5:
                if tick in batidas and tick - max(t0, antes) >= 4 and c in ('q', 't', 'd', 'e'):       # recua antes de bater
                    nos += [(max(t0 + .3, tick - 5), v0, False), (tick - .4, sub(v0, vezes(salto, .12)), False)]
                nos += [(max(nos[-1][0] + .01, tick), nos[-1][1], True), (max(nos[-1][0] + .02, tick + .02), v, True)]
                if depois - tick >= 7 and c != 'b': nos.append((tick + 6, soma(v, vezes(salto, .05)), False))
            else:
                a = min(ATRASO[c], (tick - antes) * .3); ini = max(antes + .5 + a, tick - 26)
                if ini > t0 + .5: nos.append((ini, v0, False))
                nos.append((max(nos[-1][0] + 1, min(tick + 3 + a, depois - .1 if depois > tick + 1 else fim)), v, False))
        if ciclo and nos[-1][1] != nos[0][1]: nos.append((fim, nos[0][1], False))
        saida[c] = nos
    return saida

def na_curva(c, nos, tau):
    """Curva cúbica que mantém a velocidade ao passar por cada nó e nunca passa do ponto. As mãos abrem um arco no caminho."""
    k = next((n for n, x in enumerate(nos) if x[0] > tau), len(nos))
    if k == 0 or k == len(nos): return nos[min(k, len(nos) - 1)][1]
    (t0, a, s0), (t1, b, s1) = nos[k - 1], nos[k]; h = t1 - t0; x = (tau - t0) / h
    if s0 and s1: return b
    def rumo(n, eixo):
        if n in (0, len(nos) - 1) or nos[n][2]: return 0
        d0 = (nos[n][1][eixo] - nos[n - 1][1][eixo]) / (nos[n][0] - nos[n - 1][0]); d1 = (nos[n + 1][1][eixo] - nos[n][1][eixo]) / (nos[n + 1][0] - nos[n][0])
        return 0 if d0 * d1 <= 0 else 2 * d0 * d1 / (d0 + d1)
    v = []
    for e in range(3):
        m0, m1 = rumo(k - 1, e) * h, rumo(k, e) * h
        v.append((2*x**3 - 3*x*x + 1) * a[e] + (x**3 - 2*x*x + x) * m0 + (3*x*x - 2*x**3) * b[e] + (x**3 - x*x) * m1)
    longe = math.dist(a, b)
    if c in 'de' and longe > 3 and h > 2:
        f = min(3.4, longe * .22) * math.sin(math.pi * x) ** 2; v[0] += -f if c == 'd' else f; v[1] += f * .4
    return v

POLO = [0, 0]
def vida(tau, fim, ciclo, pos, vel, calma):
    """Corpo parado não congela: respira, troca o peso de perna, os cotovelos abrem e fecham. No movimento rápido isso some. O pé que anda sai do chão."""
    def onda(periodo, fase):
        w = 2 * math.pi * (max(1, round(fim / periodo)) / fim if ciclo else 1 / periodo); return math.sin(w * tau + fase)
    p = {c: list(v) for c, v in pos.items()}; k = calma
    p['q'][0] += 1.0 * k * onda(44, .4); p['q'][1] += .7 * k * (onda(26, 0) + .4); p['q'][2] += .55 * k * onda(36, 1.9)
    p['t'][0] += 3.0 * k * onda(26, -.7); p['t'][1] += 4.4 * k * onda(44, 0); p['t'][2] += 2.2 * k * onda(44, .9)
    p['h'][0] += 3.0 * k * onda(26, -1.5); p['h'][1] += 3.4 * k * onda(52, .6); p['h'][2] += 2.4 * k * onda(44, 1.4)
    juntas = max(0, min(1, (math.dist(pos['d'], pos['e']) - 3) / 5))      # num sinal, as duas mãos flutuam como uma só
    for c, f in (('d', 0), ('e', 1.7 * juntas)):
        p[c][0] += 1.0 * k * onda(44, .1 + f); p[c][1] += 1.1 * k * onda(26, -1.1 + f); p[c][2] += .9 * k * onda(36, .5 + f)
    POLO[:] = [.4 * k * onda(26, -.4), .35 * k * onda(36, .8)]
    for c in ('pd', 'pe'):
        if pos[c][1] > 23: p[c][1] -= min(2.2, .045 * max(0, math.hypot(vel[c][0], vel[c][2]) - 6))
    return p

NOME = ''
def animar(nome, quadros, fim, volta=None, rapidez=1.0, zera=None):
    global NOME; NOME = nome
    """quadros: (tick, {canal: alvo}). q = quadril, t = giro do tronco, d/e = mãos, pd/pe = pés, i = cajado."""
    alvo = {c: v for c, v in CANAIS.items()}
    inicio = {**CANAIS, **(quadros[0][1] if volta is not None else {})}
    pos = {c: list(inicio[c]) for c in CANAIS}; vel = {c: [0, 0, 0] for c in CANAIS}
    fila = sorted(quadros, key=lambda x: x[0]); moves = []; mem = {}; calma = 0 if volta is None else 1
    anda = trajetos(fila, fim, volta is not None)
    voltas = 3 if volta is not None else 1   # nos ciclos, simula antes até estabilizar
    for rodada in range(voltas):
        for tick in range(fim + 1):
            for passo in range(8):
                tau = tick + passo / 8
                for c, nos in anda.items(): alvo[c] = na_curva(c, nos, tau)
                rapido = max(math.hypot(*vel['d']), math.hypot(*vel['e']), math.hypot(*vel['q']) * 2)
                calma += ((1 / (1 + (rapido / 75) ** 2)) - calma) * .05
                if rodada == voltas - 1 and passo % 2 == 0 and (passo == 0 or tick < fim):
                    m = pose(tau, vida(tau, fim, volta is not None, pos, vel, calma), mem)
                    # quadros quebrados só onde o movimento é rápido
                    if passo == 0 or any(abs(m[a][b] - moves[-1][a][b]) > (.12 if b == 'bend' else 7) for a in m if isinstance(m[a], dict) and a in moves[-1] for b in m[a]): moves.append(m)
                for c in CANAIS:
                    f, z = MOLA[c]; f *= rapidez
                    for k in range(3):
                        vel[c][k] += ((alvo[c][k] - pos[c][k]) * f * f - 2 * z * f * vel[c][k]) / 160
                        pos[c][k] += vel[c][k] / 160
    usa = {k for _, q in quadros for k in q}
    for m in moves:
        b, h = m.pop('_b'), m.pop('_h')
        if 'b' in usa: m['body'] = dict(y=b[0], yaw=b[1] - (360 if zera and m['tick'] > zera else 0), pitch=b[2])   # corpo todo: altura em blocos, giro e inclinação
        if 'h' in usa: m['head'].update(pitch=h[0], yaw=h[1], roll=h[2])
    extra = []                               # perto da vertical o ângulo pode virar: troca seca em vez de girar o braço
    for a, b in zip(moves, moves[1:]):
        if any(abs(a[q][k] - b[q][k]) > 75 for q in ('rightArm', 'leftArm', 'rightLeg', 'leftLeg', 'rightItem') for k in ('pitch', 'yaw', 'roll')):
            x = json.loads(json.dumps(a)); x['tick'] = b['tick'] - .01; extra.append(x)
    moves += extra; moves.sort(key=lambda m: m['tick'])
    if zera:                                 # depois de uma volta completa, 360 vira 0 sem desgirar
        k = next(i for i, m in enumerate(moves) if m['tick'] > zera); x = json.loads(json.dumps(moves[k])); x['tick'] -= .01; x['body']['yaw'] += 360; moves.insert(k, x)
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
    if NOME == 'flecha_de_fogo' and tick % 2 == 0:      # onde as mãos chegam de verdade, para o fogo sair delas
        MAOS[int(tick)] = [soma(o, vezes(norma(sub(a, o)), min(9.95, math.sqrt(dot(sub(a, o), sub(a, o)))))) for o, a in ((od, c['d']), (oe, c['e']))]
    ld, le = soma(bacia, ry((-1.9, 0, .1), math.radians(t[1] * .35))), soma(bacia, ry((1.9, 0, .1), math.radians(t[1] * .35)))
    def m(nome, *a): mem[nome] = membro(*a, mem.get(nome, (0, 0, 0))); return mem[nome][:4]
    pd, yd, rd, bd = m('d', od, c['d'], 4, 6, COTOVELO, girar((-.7 - POLO[0], .6 + POLO[1], .6), 0, t[1], 0))
    pe, ye, re, be = m('e', oe, c['e'], 4, 6, COTOVELO, girar((.7 + POLO[0], .6 + POLO[1], .6), 0, t[1], 0))
    hd, jd, sd, kd = m('pd', ld, c['pd'], 6, 6, JOELHO, ((c['pd'][0] - ld[0]) * .12, -.5, -1))
    he, je, se, ke = m('pe', le, c['pe'], 6, 6, JOELHO, ((c['pe'][0] - le[0]) * .12, -.5, -1))
    mem['i'] = it = cajado(colunas(*mem['d'][5]), bd, c['i'][0], c['i'][1], mem.get('i', (0, 0, 0)))
    parte = lambda o, p, y, r, b=None: dict(x=o[0], y=o[1], z=o[2], pitch=p, yaw=y, roll=r, **({} if b is None else dict(bend=math.radians(b))))
    return dict(_b=tuple(c['b']), _h=tuple(c['h']), tick=tick, easing='linear', torso=parte(pesc, *t), head=dict(x=pesc[0], y=pesc[1], z=pesc[2]),
                rightArm=parte(od, pd, yd, rd, bd), leftArm=parte(oe, pe, ye, re, be),
                rightLeg=parte(ld, hd, jd, sd, kd), leftLeg=parte(le, he, je, se, ke), rightItem=dict(pitch=it[0], yaw=it[1], roll=it[2]))

# ---------------------------------------------------------------- magias (mãos em torno de y=2 ombro, y=12 cintura; -z à frente)
base = dict(pd=(-3, 24, 3), pe=(3, 24, -2.5))
animar('conjurar_feixe', [
    (0, dict(**base, q=(0, 1.6, 2), t=(-6, 34, 0), d=(-9, 5, 4), e=(3, 5, -8), i=(25, 0, 0))),
    (5, dict(q=(0, 2.4, 2.6), t=(-10, 40, 0), d=(-10, 3, 6), i=(10, 0, 0))),
    (7, dict(pe=(2.5, 24, -7), q=(0, 2.6, -3.6), t=(17, -30, 0), d=(-3, 2.6, -15), e=(9, 9, 5), i=(3, 0, 0))),
    (10, dict(q=(0, 2.2, -1.6), t=(5, -22, 0), d=(-3.5, 1, -11.5), i=(8, 0, 0))),
    (15, dict(q=(0, 1.8, -2.2), t=(9, -24, 0), d=(-3.4, 2.4, -13), i=(2, 0, 0)))], 27, rapidez=1.2)
# Zoltraak carregado: pés plantados, a outra mão firma o pulso, o corpo cede ao peso que cresce na ponta do cajado
animar('zoltraak_segurar', [
    (0, dict(pd=(-3.6, 24, 5), pe=(3, 24, -6), q=(0, 2.8, -.4), t=(8, -14, 0), d=(-2.6, 2.6, -12.4), e=(.6, 4.4, -10.6), i=(4, 0, 0))),
    (18, dict(q=(0, 3.5, .3), t=(4, -18, -2), d=(-2.8, 1.9, -11.8), e=(.4, 3.8, -10), i=(1, 0, 0)))], 36, volta=0, rapidez=.55)
animar('zoltraak_solta', [
    (0, dict(pd=(-3.6, 24, 6), pe=(3, 24, -7.5), q=(0, 2.4, -4), t=(18, -26, 0), d=(-2.8, 2.6, -15.4), e=(7, 7, -2), i=(2, 0, 0))),
    (3, dict(q=(0, 3.6, 2.4), t=(-10, -14, 3), d=(-4, -1.6, -11), e=(10, 5, 3), i=(-16, 0, 0))),
    (11, dict(q=(0, 2, .2), t=(3, -18, 0), d=(-4, 4, -11), e=(8, 9, 0), i=(14, 0, 0)))], 24, rapidez=1.3)
# Torrente: recolhe o cajado junto ao quadril, empurra, e depois segura o jato com as duas mãos como uma mangueira
animar('conjurar_torrente', [
    (0, dict(**base, q=(0, 2, 1), t=(2, 26, 0), d=(-7, 8, -3), e=(1, 7, -8), i=(40, 0, 0))),
    (4, dict(pe=(3.2, 24, -5), q=(0, 3.4, 3.4), t=(-4, 46, 0), d=(-8, 8, 5), e=(-3, 7, -4), i=(14, 20, 0))),
    (10, dict(q=(0, 3.8, 3.8), t=(-6, 50, 0), d=(-8.4, 8.4, 6))),
    (12, dict(pe=(3.2, 24, -9), pd=(-3.8, 24, 6), q=(0, 3.6, -3.4), t=(16, -8, 0), d=(-1.8, 5, -14), e=(2.4, 6.4, -11.4), i=(2, 0, 0)))], 20, rapidez=1.2)
animar('torrente_esmeralda_segurar', [
    (0, dict(pd=(-3.8, 24, 6), pe=(3.2, 24, -8.5), q=(0, 3.9, -2.2), t=(15, -6, 0), d=(-1.8, 5, -13.2), e=(2.6, 6.4, -11), i=(3, 0, 0))),
    (9, dict(q=(.3, 4.4, -1.6), t=(12, -9, 1.5), d=(-1.6, 4.5, -12.6), e=(2.4, 6, -10.6), i=(5, 0, 0))),
    (17, dict(q=(-.2, 4, -2.4), t=(16, -4, -1), d=(-2, 5.2, -13.4), e=(2.8, 6.6, -11.2), i=(2, 0, 0)))], 26, volta=0, rapidez=.75)
animar('torrente_solta', [
    (0, dict(pd=(-3.8, 24, 6), pe=(3.2, 24, -8.5), q=(0, 3.4, -1), t=(6, -4, 0), d=(-4, 2, -12), e=(7, 5, -7), i=(-10, 0, 0))),
    (6, dict(pe=(3, 24, -4), q=(0, 1.8, 1), t=(-8, 14, 0), d=(-9, 1, -5), e=(9, 7, -2), i=(70, 0, 0))),
    (16, dict(pd=(-3, 24, 2), pe=(3, 24, -2), q=(0, 1.2, 0), t=(3, 6, 0), d=(-6, 9, -5), e=(6, 11, -3), i=(62, 0, 0)))], 26, rapidez=.95)
# Estrelas: o cajado desenha um arco acima da cabeça e depois aponta, uma estocada curta por estrela
animar('conjurar_estrelas', [
    (0, dict(pd=(-2.6, 24, 2), pe=(2.6, 24, -2), q=(0, 1.2, 0), t=(4, 20, 0), d=(-9, 7, -3), e=(4, 8, -6), i=(70, 0, 0))),
    (3, dict(q=(-.6, .2, .4), t=(-10, 22, 5), d=(-12, -5, 0), e=(8, 6, -5), i=(95, -40, 0), h=(-22, -12, 0))),
    (12, dict(q=(.8, -.2, .6), t=(-14, -16, -6), d=(3, -10, -1), e=(11, 2, -3), i=(95, 40, 0), h=(-26, 10, 0))),
    (16, dict(pe=(2.8, 24, -6.5), q=(0, 2.4, -2.6), t=(12, -20, 0), d=(-2, 1.4, -14), e=(10, 6, 3), i=(4, 0, 0), h=(0, 0, 0))),
    *[(16 + 2 * n, dict(d=(-2 + (n % 2) * 2.6 - 1.3, 1.4 - (n % 3) * 1.1, -14 + (n % 2) * 1.6), t=(12 - (n % 2) * 3, -20 + (n % 3) * 4, 0))) for n in range(1, 8)]], 42, rapidez=1.15)
# Geada: ergue o cajado com as duas mãos, crava no chão e fica agachado enquanto o gelo corre
animar('conjurar_geada', [
    (0, dict(pd=(-3, 24, 3), pe=(3, 24, -3), q=(0, 1, 0), t=(4, 10, 0), d=(-4, 6, -7), e=(2, 7, -8), i=(80, 0, 0))),
    (4, dict(q=(0, -.6, .6), t=(-16, 0, 0), d=(-3, -9, -4), e=(2.6, -8.4, -4.4), i=(92, 0, 0), h=(-14, 0, 0))),
    (10, dict(q=(0, -.9, 1), t=(-20, 0, 0), d=(-3, -10, -2.4), e=(2.6, -9.4, -2.8))),
    (12, dict(pd=(-3.4, 24, 7), pe=(3.2, 24, -8), q=(0, 7.4, -2.4), t=(32, 0, 0), d=(-1.6, 15, -10), e=(1.8, 13.4, -10.6), i=(86, 0, 0), h=(8, 0, 0))),
    (24, dict(q=(0, 7, -2.2), t=(28, 0, 0), h=(2, 0, 0))),
    (34, dict(pd=(-3, 24, 2), pe=(3, 24, -2.4), q=(0, 1.4, 0), t=(4, 6, 0), d=(-5, 7, -7), e=(5, 11, -4), i=(74, 0, 0), h=(0, 0, 0)))], 44, rapidez=1.2)
animar('conjurar_corte', [      # recolhe o cajado atrás do corpo, avança e varre o horizonte de um lado ao outro
    (0, dict(pd=(-3, 24, 2), pe=(3, 24, -2), q=(0, 1, 0), t=(2, 12, 0), d=(-7, 8, -5), e=(4, 6, -7), i=(20, -60, 0))),
    (1, dict(pd=(-3.8, 24, 5), pe=(3.2, 24, -3.4), q=(-.8, 4, 2.6), t=(12, 64, 5), d=(-10, 9, 8), e=(-3, 5, -7), i=(-14, -150, 0))),
    (7, dict(pe=(2.8, 24, -10), pd=(-3.8, 23.4, 7), q=(.4, 5, -5), t=(18, -44, -8), d=(1, 4, -15), e=(11, 7, 5), i=(4, 70, 0))),
    (10, dict(q=(.6, 4.4, -4.6), t=(12, -72, -11), d=(9, 3, -9), e=(11, 2, 8), i=(16, 138, 0))),
    (18, dict(q=(.4, 3.8, -4), t=(9, -66, -9), d=(8, 4, -9), e=(10, 4, 7), i=(12, 130, 0))),
    (27, dict(pd=(-3, 24, 2), pe=(3, 24, -2), q=(0, 1, 0), t=(2, 4, 0), d=(-6, 9, -5), e=(6, 11, -3), i=(62, 0, 0)))], 38, rapidez=1.35)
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
sopro = lambda k: (18 + k * 4, dict(q=(0, 4.2 + k % 2 * .5, -2.6 + k % 2 * .7), t=(15 + k % 2 * 3, (k % 2) * 6 - 3, 0), d=(-2.6 + k % 2 * .6, 4 + k % 2 * .5, -13.4 + k % 2 * 1.1), e=(2.6, 5.4 - k % 2 * .4, -12.6), i=(2 + k % 2 * 3, 0, 0)))
animar('conjurar_chamas', [     # gira o cajado, crava os pés e segura o jato com as duas mãos
    (0, dict(pd=(-3.4, 24, 3), pe=(3.2, 24, -3), q=(0, 1.6, .6), t=(4, 18, 0), d=(-8, 8, -5), e=(5, 9, -6), i=(60, 0, 0))),
    (4, dict(q=(0, 0, .4), t=(-8, 28, 0), d=(-10, -3, 1), e=(9, 3, -5), i=(130, 60, 0))),
    (9, dict(q=(0, 1.2, 1.6), t=(-12, 40, 0), d=(-10, 1, 6), e=(4, 2, -10), i=(200, 20, 0))),
    (14, dict(q=(0, 3.6, 2.6), t=(-4, 46, 0), d=(-9, 6, 6), e=(-1, 6, -7), i=(16, 40, 0))),
    (17, dict(pe=(3.4, 24, -8.5), pd=(-3.6, 24, 6.5))), *[sopro(k) for k in range(10)],
    (60, dict(q=(0, 1.6, 0), t=(4, 8, 0), d=(-6, 6, -9), e=(6, 11, -3), i=(70, 0, 0)))], 74, rapidez=1.15)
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

# ---------------------------------------------------------------- jujutsu: corpo a corpo
# O dano sai no clique, então cada golpe já nasce armado e estoura no primeiro tick
guarda = dict(pd=(-3, 24, 3), pe=(3, 24, -3))
animar('soco_1', [      # direto de direita, com o quadril
    (0, dict(pd=(-3.2, 24, 5), pe=(3, 24, -4), q=(0, 2.6, 1), t=(4, 42, 0), d=(-8, 5, 6), e=(2, 1.5, -8))),
    (1, dict(pd=(-2.4, 23.4, 3), pe=(2.8, 24, -7), q=(0, 3, -4.6), t=(20, -46, 4), d=(0, 1.6, -18), e=(7, 3, -2))),
    (7, dict(q=(0, 2.4, -3), t=(12, -26, 2), d=(-3, 3, -10), e=(5, 2.4, -7))),
    (12, dict(q=(0, 1, -1), t=(4, 4, 0), d=(-5, 6, -6), e=(5, 5, -7)))], 18, rapidez=1.8)
animar('soco_2', [      # cruzado de esquerda, abrindo o ombro
    (0, dict(pd=(-3, 24, -4), pe=(3.2, 24, 4.5), q=(0, 2.4, 0), t=(6, -40, -4), d=(-2, 2, -8), e=(12, 3, 3))),
    (1, dict(pe=(3.4, 23.2, 1), q=(0, 3.2, -3.4), t=(16, 48, 8), d=(-7, 3, -2), e=(-3, 1.4, -13))),
    (6, dict(q=(0, 2.6, -2.4), t=(10, 58, 6), e=(-7, 3, -9))),
    (12, dict(pe=(3, 24, 3), q=(0, 1, -.6), t=(4, 10, 0), d=(-5, 5, -7), e=(5, 5, -7)))], 18, rapidez=1.75)
animar('soco_3', [      # gancho que sobe do chão
    (0, dict(pd=(-3, 24, 1), pe=(3, 24, -4), q=(0, 6, 0), t=(20, 40, 0), d=(-7, 14, 0), e=(4, 3, -8), b=(0, 0, 0))),
    (1, dict(pd=(-1.4, 22, -4), pe=(2.4, 24, 1), q=(0, -.6, -4), t=(-18, -40, -8), d=(-2.4, -9, -9), e=(9, 9, 4), b=(.22, 0, 0))),
    (6, dict(q=(0, 0, -2.6), t=(-10, -44, -6), d=(-3, -10, -4), b=(.05, 0, 0))),
    (11, dict(pd=(-3, 24, 2), pe=(3, 24, -2), q=(0, 1.6, 0), t=(6, 0, 0), d=(-5, 5, -7), e=(5, 5, -7), b=(0, 0, 0)))], 18, rapidez=1.7)
animar('soco_4', [      # chute giratório: uma volta inteira do corpo
    (0, dict(pd=(-2.6, 24, 2), pe=(2.6, 24, -2), q=(0, 3, 0), t=(8, 30, 0), d=(-6, 5, -4), e=(6, 5, -4), b=(0, 40, 0))),
    (1, dict(pd=(-5, 9, -14), pe=(1.4, 24, 0), q=(0, .4, -1), t=(-20, -20, -16), d=(-12, 5, 5), e=(8, 3, -5), b=(.18, 360, 0))),
    (7, dict(pd=(-4, 14, -10), t=(-10, -16, -8), b=(.06, 360, 0))),
    (11, dict(pd=(-3, 24, -3), pe=(3, 24, 3), q=(0, 3, -1), t=(12, 0, 0), d=(-6, 6, -6), e=(6, 6, -6), b=(0, 360, 0)))], 20, rapidez=1.35, zera=13)
animar('guarda_punhos', [
    (0, dict(pd=(-3.6, 24, 4), pe=(3.2, 24, -4), q=(0, 3, .4), t=(12, 20, 0), d=(-1.6, 0, -8), e=(3.4, -.6, -9.4))),
    (20, dict(q=(0, 3.5, .4), t=(14, 21, 0), d=(-1.6, .4, -8), e=(3.4, -.2, -9.4)))], 40, volta=0, rapidez=.45)
animar('punho_divergente', [
    (0, dict(pd=(-3.4, 24, 5), pe=(3, 24, -4), q=(0, 4.6, 2.6), t=(6, 58, 0), d=(-10, 8, 9), e=(1.5, 2.6, -11))),
    (3, dict(q=(0, 5.2, 3.2), t=(8, 66, 0), d=(-10, 9, 10))),
    (5, dict(pe=(2.6, 24, -9.5), pd=(-3, 23, 7), q=(0, 4, -6.4), t=(24, -50, 4), d=(0, 2, -21), e=(9, 7, 7))),
    (9, dict(q=(0, 3.8, -5.6), t=(20, -44, 3))),
    (11, dict(pe=(2.6, 24, -11), q=(0, 4.6, -8), t=(31, -56, 6), d=(0, 3.4, -23))),
    (18, dict(q=(0, 4.2, -7), t=(24, -50, 4))),
    (24, dict(**guarda, q=(0, 1.4, -1), t=(6, 6, 0), d=(-5, 5, -7), e=(5, 5, -7)))], 32, rapidez=1.7)
golpes = [dict(d=(0, 1, -17), e=(6, 3, -3), t=(18, -42, 4)), dict(d=(-7, 3, -2), e=(0, 4, -17), t=(16, 42, -4)), dict(d=(-3, -7, -10), e=(7, 6, 2), t=(-8, -36, -6)),
          dict(d=(-6, 3, -3), e=(-3, 0, -14), t=(14, 54, 8)), dict(d=(1, 7, -16), e=(7, 3, -2), t=(28, -46, 6)), dict(d=(-7, 2, -2), e=(0, 1, -17), t=(12, 40, -4))]
animar('investida', [
    (0, dict(pd=(-2.4, 22, 11), pe=(2.4, 24, -7), q=(0, 5, -4), t=(46, 16, 0), d=(-9, 6, 12), e=(8, 5, 12), b=(0, 0, 0))),
    *[(4 + n * 4, dict(**g_, pd=(-3, 24, 5 if n % 2 else -5), pe=(3, 24, -6 if n % 2 else 4), q=(0, 3 + n % 2, -4))) for n, g_ in enumerate(golpes)]], 34, rapidez=2.1)
animar('soco_final', [
    (0, dict(pd=(-3.6, 24, 6), pe=(3, 24, -3), q=(0, 6.4, 3), t=(16, 64, 0), d=(-9, 13, 9), e=(2, 3, -10), b=(0, 0, 0))),
    (3, dict(pe=(2.6, 24, -11), pd=(-3, 22, 10), q=(0, 3.4, -9), t=(30, -58, 8), d=(1, 0, -24), e=(9, 4, 9), b=(.1, 0, 0))),
    (9, dict(q=(0, 4.4, -8), t=(26, -52, 6), b=(0, 0, 0))),
    (17, dict(**guarda, q=(0, 1.6, -2), t=(8, -6, 0), d=(-6, 7, -6), e=(6, 7, -6)))], 28, rapidez=1.9)

# ---------------------------------------------------------------- Itadori
socos = [dict(d=(-1, 1, -18), e=(5, 4, -4), t=(16, -40, 3)), dict(d=(-6, 4, -3), e=(1, 1, -18), t=(16, 40, -3)), dict(d=(-3, 5, -17), e=(6, 3, -4), t=(20, -36, 5)), dict(d=(-6, 3, -4), e=(3, 6, -17), t=(20, 38, -5)), dict(d=(1, -3, -16), e=(6, 5, -3), t=(8, -42, 0))]
animar('rajada_divergente', [   # base baixa, socos sem parar; recua o punho e solta a segunda onda
    (0, dict(pd=(-3.8, 24, 4.5), pe=(3.6, 24, -5), q=(0, 4, 1), t=(14, 30, 0), d=(-7, 5, 3), e=(4, 3, -8), h=(4, 0, 0))),
    *[(3 + k * 3, dict(**socos[k % 5], q=(0, 4.4 - k % 2 * .7, -2.4), h=(6, 0, 0))) for k in range(10)],
    (33, dict(q=(0, 5, 1.6), t=(10, 56, 0), d=(-10, 6, 8), e=(2, 2, -11))),
    (37, dict(pe=(3, 24, -10), q=(0, 4, -6), t=(26, -52, 5), d=(0, 1.6, -22), e=(9, 6, 7))),
    (43, dict(q=(0, 4, -5.4), t=(22, -46, 4))),
    (52, dict(**guarda, q=(0, 1.4, -1), t=(6, 6, 0), d=(-5, 5, -7), e=(5, 5, -7), h=(0, 0, 0)))], 60, rapidez=2.2)
animar('chute_manji', [         # agacha, salta girando e desce o calcanhar
    (0, dict(pd=(-3, 24, 2), pe=(3, 24, -2), q=(0, 6.4, 0), t=(30, 30, 0), d=(-9, 14, 5), e=(8, 13, 5), b=(0, 0, 0))),
    (3, dict(pd=(-3, 20, 1), pe=(3, 18, -4), q=(0, -1, 0), t=(-10, 40, 0), d=(-13, -3, 2), e=(12, -1, 2), b=(.2, 60, 0))),
    (7, dict(pd=(-5, 2, -13), pe=(2.4, 17, 2), q=(0, -1, 0), t=(-22, 0, -12), d=(-13, 4, 6), e=(12, 3, 5), b=(.35, 360, 0))),
    (10, dict(pd=(-2, 6, -17), t=(-8, 0, -6), b=(.2, 360, 0))),
    (12, dict(pd=(-1.4, 24, -12), pe=(3, 24, 5), q=(0, 6.6, -4), t=(40, -10, 0), d=(-13, 6, 8), e=(12, 4, 8), b=(0, 360, 0))),
    (18, dict(q=(0, 6, -3.4), t=(34, -8, 0))),
    (26, dict(**guarda, q=(0, 1.4, -1), t=(6, 6, 0), d=(-5, 5, -7), e=(5, 5, -7), b=(0, 360, 0)))], 33, rapidez=1.6, zera=26)
animar('sangue_perfurante', [   # bate as palmas, comprime o sangue e estica os braços
    (0, dict(pd=(-3.2, 24, 3.4), pe=(3.2, 24, -3.4), q=(0, 1.4, 0), t=(2, 0, 0), d=(-11, 5, -5), e=(11, 5, -5), h=(0, 0, 0))),
    (4, dict(q=(0, 2.4, .6), t=(8, 0, 0), d=(-.7, 4, -9), e=(.7, 4, -9), h=(8, 0, 0))),
    (13, dict(q=(0, 3.2, 1.8), t=(2, 24, 0), d=(-2.6, 4, -6.4), e=(.6, 4, -7), h=(2, -12, 0))),
    (16, dict(pe=(3.2, 24, -6), q=(0, 3.4, -2.6), t=(14, 0, 0), d=(-.7, 2.2, -19), e=(.7, 2.2, -19), h=(0, 0, 0))),
    (20, dict(q=(0, 3.2, -1.8), t=(9, 0, 0), d=(-.7, 2, -18), e=(.7, 2, -18))),
    (36, dict(q=(0, 3.4, -2), t=(10, 0, 0), d=(-.7, 2.2, -18), e=(.7, 2.2, -18))),
    (46, dict(**guarda, q=(0, 1.2, 0), t=(4, 4, 0), d=(-6, 8, -5), e=(6, 8, -5)))], 54, rapidez=1.5)
animar('golpe_na_alma', [       # um passo longo e o punho atravessa
    (0, dict(pd=(-3.4, 24, 5), pe=(3, 24, -4), q=(0, 4.6, 2.6), t=(4, 60, 0), d=(-11, 6, 8), e=(1, 1, -12), h=(0, -10, 0))),
    (4, dict(q=(0, 5.4, 3.4), t=(8, 70, 0), d=(-10, 9, 10))),
    (6, dict(pe=(2.4, 24, -12), pd=(-3, 23, 8), q=(0, 4.6, -7.6), t=(26, -54, 6), d=(1, 3, -23), e=(10, 6, 8), h=(4, 6, 0))),
    (15, dict(q=(0, 5, -7.8), t=(28, -58, 6), d=(1.4, 3.4, -23))),
    (17, dict(q=(0, 4, -5), t=(6, -20, 0), d=(-8, 0, -13))),
    (27, dict(**guarda, q=(0, 1.4, -1), t=(6, 6, 0), d=(-5, 5, -7), e=(5, 5, -7), h=(0, 0, 0)))], 35, rapidez=1.8)
animar('kokusen_carga', [       # punho recolhido, corpo como mola, até o alvo chegar
    (0, dict(pd=(-3.6, 24, 6), pe=(3.2, 24, -4.6), q=(0, 5, 2), t=(16, 44, 0), d=(-9, 8, 6), e=(3, 4, -9), h=(6, -12, 0))),
    (8, dict(q=(0, 6.4, 3.2), t=(22, 62, 0), d=(-9, 11, 9), e=(3, 3, -10), h=(8, -18, 0))),
    (11, dict(pd=(-2.4, 21, 12), pe=(2.6, 23, -8), q=(0, 5, -5), t=(44, 40, 0), d=(-10, 8, 11), e=(4, 2, -10), h=(-14, -8, 0))),
    (24, dict(q=(0, 4.6, -5), t=(42, 42, 0))),
    (34, dict(**guarda, q=(0, 1.4, -1), t=(6, 6, 0), d=(-5, 5, -7), e=(5, 5, -7), h=(0, 0, 0)))], 42, rapidez=1.6)

# ---------------------------------------------------------------- Ilimitado
calmo = dict(pd=(-2.6, 24, 1.4), pe=(2.6, 24, -1.4))
animar('tecnica_azul', [        # mão erguida, palma puxando o mundo; depois fecha o punho
    (0, dict(**calmo, q=(0, .6, .6), t=(-2, 16, 0), d=(-6, 10, -3), e=(5, 12, -1))),
    (3, dict(q=(0, 1.4, 1.6), t=(4, 34, 0), d=(-8, 6, 3), e=(4, 8, -5))),
    (7, dict(pe=(2.8, 24, -5.5), q=(0, 1.4, -2), t=(6, -26, 0), d=(-2, 1.4, -15), e=(7, 9, 4))),
    (11, dict(q=(0, 1, -.8), t=(0, -22, 0), d=(-2.6, 0, -13.6))),
    (26, dict(q=(0, 1.2, -.6), t=(2, -24, 2), d=(-3.4, .6, -12))),
    (34, dict(q=(0, 2, .6), t=(8, -6, 0), d=(-3, 5, -7))),
    (42, dict(**calmo, q=(0, .4, 0), t=(0, 6, 0), d=(-6, 11, -3), e=(6, 11.6, -2)))], 54, rapidez=1.0)
animar('tecnica_vermelho', [    # vira de lado, o braço sobe num arco lento, o dedo aponta e o mundo é que recua
    (0, dict(**calmo, q=(0, .6, .6), t=(0, 10, 0), d=(-7, 11, -1), e=(6, 11, 1), h=(0, 0, 0))),
    (4, dict(pd=(-3.2, 24, 4.4), pe=(2.8, 24, -3), q=(0, 1.8, 2), t=(6, 46, 4), d=(-13, 9, 5), e=(5, 9, 3), h=(4, -16, 0))),
    (8, dict(q=(0, 1.4, 1.6), t=(-4, 38, 2), d=(-13, -5, -3), e=(5, 8.6, 3), h=(-4, -18, -4))),
    (11, dict(pe=(2.6, 24, -5.6), q=(0, 1.6, -.6), t=(2, -30, 0), d=(-1.6, 1.4, -15.4), e=(7, 9, 4), h=(2, 18, 0))),
    (13, dict(q=(0, 1.8, -1), t=(4, -36, 0), d=(-1.2, 1.6, -16.4))),
    (14, dict(pe=(3.2, 24, -7), pd=(-3.8, 24, 8), q=(0, 3.2, 3.2), t=(-22, -58, -10), d=(-7, -9.6, -3), e=(12, 5, 5), h=(-10, 26, 6))),
    (20, dict(q=(0, 2.6, 2.4), t=(-12, -40, -6), d=(-9, -5, -5), e=(10, 7, 4), h=(-4, 20, 4))),
    (30, dict(q=(0, 1.2, .8), t=(-2, -8, 0), d=(-7, 6, -6), e=(7, 9.6, 1), h=(0, 6, 0))),
    (38, dict(**calmo, q=(0, .4, 0), t=(0, 6, 0), d=(-6, 11, -3), e=(6, 11.6, -2), h=(0, 0, 0)))], 48, rapidez=1.15)
animar('teletransporte', [      # dois dedos erguidos diante do rosto, e some
    (0, dict(**calmo, q=(0, .8, 0), t=(4, 14, 0), d=(-3, -1, -8), e=(6, 11, 1), h=(6, 0, 0))),
    (2, dict(q=(0, 2.4, 0), t=(14, 20, 0), d=(-1.6, -3.4, -7.4), h=(12, 0, 0))),
    (4, dict(pd=(-3.4, 24, 3.4), pe=(3.2, 24, -3), q=(0, 4, .4), t=(22, -10, 0), d=(-11, 7, 3), e=(10, 8, 3), h=(-14, 0, 0))),
    (10, dict(q=(0, 2, .2), t=(8, -4, 0), d=(-9, 8, 0), e=(8, 9, 1), h=(-4, 0, 0))),
    (17, dict(**calmo, q=(0, .4, 0), t=(0, 6, 0), d=(-6, 11, -3), e=(6, 11.6, -2), h=(0, 0, 0)))], 24, rapidez=1.7)
animar('punho_do_azul', [       # mão aberta puxa, o outro punho espera atrás e acerta quem chega
    (0, dict(pd=(-3.6, 24, 5), pe=(3.2, 24, -4.4), q=(0, 2.4, 1), t=(2, 34, 0), d=(-9, 7, 5), e=(2, 3, -14), h=(0, -10, 0))),
    (4, dict(q=(0, 3.6, 2.4), t=(4, 60, 0), d=(-10, 8, 9), e=(1.4, 2, -15), h=(2, -20, 0))),
    (10, dict(q=(0, 4.4, 3), t=(8, 68, 0), d=(-10, 9, 10), e=(3, 4, -9), h=(4, -22, 0))),
    (13, dict(pe=(2.6, 24, -11), pd=(-3, 23, 8), q=(0, 4, -7.4), t=(26, -56, 6), d=(1, 2, -23), e=(10, 6, 8), h=(6, 14, 0))),
    (19, dict(q=(0, 4, -6.6), t=(22, -50, 5))),
    (30, dict(**calmo, q=(0, .6, 0), t=(4, 4, 0), d=(-6, 9, -4), e=(6, 10, -3), h=(0, 0, 0)))], 38, rapidez=1.6)
animar('vermelho_orbital', [    # braços abertos regem as esferas e a mão direita as solta
    (0, dict(**calmo, q=(0, .6, 0), t=(0, 0, 0), d=(-9, 9, -3), e=(9, 9, -3), h=(0, 0, 0))),
    (5, dict(q=(0, .8, .4), t=(-10, 0, 0), d=(-14, 1, -4), e=(14, 1, -4), h=(-10, 0, 4))),
    (15, dict(q=(0, 1, .4), t=(-12, 10, 0), d=(-14, -2, -3), e=(13, 2, -4), h=(-8, 0, -4))),
    (19, dict(pe=(2.8, 24, -5), q=(0, 1.6, -1.6), t=(8, -24, 0), d=(-3, 2, -15), e=(11, 7, 3), h=(4, 8, 0))),
    (24, dict(t=(6, -10, 0), d=(-9, 0, -12))),
    (28, dict(t=(8, -28, 0), d=(-1, 3, -15))),
    (32, dict(t=(6, -12, 0), d=(-8, 1, -12))),
    (42, dict(**calmo, q=(0, .4, 0), t=(0, 6, 0), d=(-6, 11, -3), e=(6, 11.6, -2), h=(0, 0, 0)))], 50, rapidez=1.2)
animar('pressao_do_infinito', [ # uma palma só, sem pressa; o corpo pesa atrás dela
    (0, dict(pd=(-3, 24, 3), pe=(3, 24, -3), q=(0, 1, .6), t=(0, 28, 0), d=(-7, 6, -2), e=(6, 11, 1), h=(0, -8, 0))),
    (6, dict(q=(0, 1.6, 0), t=(4, -8, 0), d=(-4, 1.6, -13), h=(2, 4, 0))),
    (14, dict(pe=(3, 24, -7), pd=(-3.4, 24, 5.6), q=(0, 3, -2.6), t=(14, -26, 0), d=(-2, 1.8, -17), e=(7, 10, 3), h=(4, 12, 0))),
    (30, dict(q=(0, 3.4, -3.2), t=(17, -30, 0), d=(-1.6, 2, -18))),
    (40, dict(**calmo, q=(0, .4, 0), t=(0, 6, 0), d=(-6, 11, -3), e=(6, 11.6, -2), h=(0, 0, 0)))], 48, rapidez=1.05)
animar('dominio_relampago', [   # dedos cruzados diante do rosto e um estalo
    (0, dict(**calmo, q=(0, .6, 0), t=(0, 10, 0), d=(-5, 5, -7), e=(6, 11, 0), h=(0, 0, 0))),
    (5, dict(q=(0, 1.6, .4), t=(8, 14, 0), d=(-1.2, -2.6, -8.6), e=(7, 10, 2), h=(12, 0, 0))),
    (9, dict(q=(0, 2, .6), t=(10, 16, 0), d=(-1, -3, -8.2), h=(14, 0, 0))),
    (11, dict(pd=(-4, 24, 2), pe=(4, 24, -2), q=(0, 1, 0), t=(-14, 0, 0), d=(-12, -1, -8), e=(12, 4, -2), h=(-12, 0, 0))),
    (20, dict(q=(0, .8, 0), t=(-8, 0, 0), d=(-11, 1, -7), e=(11, 6, -2), h=(-6, 0, 0))),
    (32, dict(**calmo, q=(0, .4, 0), t=(0, 6, 0), d=(-6, 11, -3), e=(6, 11.6, -2), h=(0, 0, 0)))], 40, rapidez=1.35)
animar('tecnica_roxo', [        # flutua, abre os braços, junta as duas esferas e dispara
    (0, dict(**calmo, q=(0, .6, 0), t=(0, 0, 0), d=(-8, 9, -3), e=(8, 9, -3), b=(0, 0, 0))),
    (6, dict(pd=(-1.8, 24.6, 1), pe=(2, 24.2, -.6), q=(0, -.2, 0), t=(-10, 0, 0), d=(-15, 1, -2), e=(15, 1, -2), b=(.3, 0, 0))),
    (18, dict(t=(-14, 0, 0), d=(-15, -1, -1), e=(15, -1, -1), b=(.5, 0, 0))),
    (26, dict(t=(-4, 0, 0), d=(-11, 1, -9), e=(11, 1, -9), b=(.55, 0, 0))),
    (36, dict(t=(6, 6, 0), d=(-2.6, 2, -9.4), e=(2.6, 2, -9.4), b=(.5, 0, 0))),
    (41, dict(q=(0, 2.4, 2.4), t=(2, 34, 0), d=(-5, 3, -3), e=(1, 2.6, -9), b=(.3, 0, 0))),
    (46, dict(pe=(3, 24, -8), pd=(-3.4, 24, 6.5), q=(0, 3, -3.4), t=(12, -32, 0), d=(-1, 1, -18), e=(8, 9, 6), b=(0, 0, 0))),
    (49, dict(q=(0, 2.4, 1), t=(-14, -16, -4), d=(-3, -4, -12))),
    (62, dict(q=(0, 1.8, 0), t=(-2, -14, 0), d=(-3, 1, -11.5))),
    (72, dict(**calmo, q=(0, .4, 0), t=(0, 4, 0), d=(-6, 11, -3), e=(6, 11.6, -2)))], 84, rapidez=1.05)

# ---------------------------------------------------------------- Santuário
animar('desmantelar', [         # quase sem se mexer: a mão desce, volta de costas e termina apontando
    (0, dict(pd=(-3, 24, 3), pe=(3, 24, -2.4), q=(0, .8, .6), t=(-4, 26, 2), d=(-4, -9, -6), e=(6, 11, 1.6), h=(-6, -10, 6))),
    (2, dict(q=(0, 1.8, -.6), t=(8, -10, -4), d=(-6, 6, -13), e=(7, 10.6, 3), h=(4, 4, 4))),
    (5, dict(q=(0, 1.2, 0), t=(0, 40, 4), d=(7, 1, -10), e=(7, 10, 3), h=(0, -14, -4))),
    (8, dict(pe=(2.8, 24, -5), q=(0, 1.8, -1.8), t=(6, -46, -4), d=(-15, 1, -5), e=(8, 9, 4), h=(2, 20, 6))),
    (15, dict(q=(0, 1.4, -1.2), t=(3, -38, -3), d=(-14.6, 2, -5.6), h=(0, 16, 6))),
    (24, dict(**calmo, q=(0, .4, 0), t=(0, 8, 0), d=(-6, 11, -3), e=(6, 11.6, -2), h=(0, 0, 0)))], 32, rapidez=1.75)
animar('clivar', [              # mergulha por baixo, agarra de palma aberta e fecha o punho puxando
    (0, dict(pd=(-3.4, 24, 6), pe=(3.2, 24, -5), q=(0, 6.4, 1), t=(30, 40, 0), d=(-9, 14, 4), e=(4, 4, -9), h=(-18, -10, 0))),
    (3, dict(pe=(2.8, 24, -11), pd=(-3, 23, 8), q=(0, 4.4, -7), t=(14, -36, 0), d=(-1, -2, -20), e=(9, 7, 6), h=(-4, 8, 0))),
    (6, dict(q=(0, 4, -6.8), t=(10, -40, 0), d=(-1, -3, -19.6))),
    (9, dict(q=(0, 4.6, -4), t=(20, 34, 6), d=(-8, 3, -4), e=(5, 2, -12), h=(6, -12, 0))),
    (17, dict(q=(0, 3.8, -3), t=(14, 26, 4), d=(-8, 4, -4), e=(6, 4, -10))),
    (26, dict(**calmo, q=(0, .4, 0), t=(0, 8, 0), d=(-6, 11, -3), e=(6, 11.6, -2), h=(0, 0, 0)))], 34, rapidez=1.7)
# Fuga: os tempos são os do Fuga do Yas, do Herois_baiduu (palmas em 95, arco de 144 a 200, disparo em 200)
MAOS = {}
animar('flecha_de_fogo', [      # punho em chamas, chicote, palmas que se afastam e a flecha
    (0, dict(pd=(-2.8, 24, 1.6), pe=(2.8, 24, -1.6), q=(0, .8, 0), t=(4, 14, 0), d=(-5, 11, -9), e=(7, 11.6, -1), h=(20, 0, 0))),
    (26, dict(q=(0, 1, 0), t=(6, 18, 0), d=(-4, 10.4, -9.6), h=(24, 0, 0))),
    (36, dict(q=(0, 1.2, .2), t=(2, 34, 2), d=(3, 8.4, -10), h=(4, -10, 4))),
    (46, dict(q=(0, 1.4, 0), t=(0, 10, 0), d=(-5, 10.6, -12), h=(2, 0, 6))),
    (56, dict(q=(0, 1.6, .4), t=(-3, -22, -4), d=(-14, 11, -6), e=(7, 11, 1), h=(0, 10, 8))),
    (72, dict(q=(0, 1.8, .4), t=(-5, -26, -4), d=(-15, 6.4, -4), h=(-4, 12, 9))),
    (86, dict(q=(0, 2, .6), t=(-4, -10, 0), d=(-13, 3, -6), e=(12, 5, -5), h=(-4, 2, 4))),
    (92, dict(q=(0, 3, -1), t=(12, 0, 0), d=(-.6, 4.4, -10), e=(.6, 6.4, -10), h=(14, 0, 0))),
    (101, dict(q=(0, 2.4, 0), t=(6, 0, 0), d=(-5.2, 5, -9.6), e=(5.2, 5.6, -9.6), h=(12, 0, 0))),
    (111, dict(q=(0, 2, 0), t=(4, 0, 0), d=(-4.4, 2, -9.8), e=(4.2, 8.6, -9.8), h=(8, 0, 0))),
    (117, dict(q=(0, 2, 0), t=(4, 2, 0), d=(-1.4, 3, -9.8), e=(1.8, 8, -9.8), h=(8, 0, 0))),
    (128, dict(q=(0, 1.8, .4), t=(0, 4, 0), d=(-2, -.6, -9.4), e=(2.4, 10.6, -9.4), h=(4, 0, 0))),
    (138, dict(q=(0, 2, .4), t=(-2, 8, 0), d=(-2.4, -1.6, -9), e=(2.8, 11, -9), h=(2, 0, 3))),
    (144, dict(pd=(-4, 24, 5), pe=(4, 24, -5), q=(0, 3.2, .6), t=(2, 30, 0), e=(2, 2.2, -15), d=(-2.6, 2.4, -9), h=(0, 0, 0))),
    (172, dict(q=(0, 3.8, 1.6), t=(0, 56, 0), e=(2.6, 2, -15), d=(-7.6, 1.8, 2), h=(0, 0, 0))),
    (190, dict(q=(0, 4.2, 2), t=(-3, 66, 0), d=(-9.4, 1.6, 5.6), e=(2.8, 1.8, -15), h=(2, 0, 0))),
    (200, dict(q=(0, 3, -1.6), t=(6, 44, 0), d=(-15, 3, 8), e=(1.6, 2, -16.4), h=(0, 0, 0))),
    (207, dict(q=(0, 3.2, 0), t=(0, 50, 0), d=(-14, 6, 7), e=(2, 2.4, -14))),
    (222, dict(**calmo, q=(0, 1, 0), t=(0, 14, 0), d=(-7, 10, -2), e=(6, 9, -5)))], 236, rapidez=.95)

def tabela(k):                  # direita, altura e frente, em blocos a partir dos pés
    v = [MAOS[t][k] for t in range(0, 212, 2)]; n = [f'{x:.3f}f' for q in v for x in (-q[0] / 16 * .9375, (24 - q[1]) / 16 * .9375, -q[2] / 16 * .9375)]
    return ',\n'.join('\t\t\t' + ', '.join(n[i:i + 12]) for i in range(0, len(n), 12))
open(os.path.join(AQUI, '../src/client/java/br/magias/frieren/client/MaosFuga.java'), 'w').write(f'''package br.magias.frieren.client;

import net.minecraft.world.phys.Vec3;

/** Onde ficam as mãos durante o Fuga, a cada 2 ticks. Gerado por tools/animacoes.py junto com a animação. */
final class MaosFuga {{
	private static final float[] DIREITA = {{
{tabela(0)}}};
	private static final float[] ESQUERDA = {{
{tabela(1)}}};

	private MaosFuga() {{
	}}

	/** f é a frente do corpo e l a direita dele. */
	static Vec3 em(boolean direita, Vec3 pes, Vec3 f, Vec3 l, float t) {{
		float[] v = direita ? DIREITA : ESQUERDA;
		double x = Math.clamp(t / 2, 0, v.length / 3 - 1.001);
		int i = (int) x;
		double q = x - i;
		int k = i * 3;
		return pes.add(l.scale(v[k] + (v[k + 3] - v[k]) * q)).add(0, v[k + 1] + (v[k + 4] - v[k + 1]) * q, 0).add(f.scale(v[k + 2] + (v[k + 5] - v[k + 2]) * q));
	}}
}}
''')

# Golpes novos do Santuário
risca = lambda k: (4 + k * 4, dict(d=(-14, 3, -7) if k % 4 == 0 else (-2, -3, -13), e=(2, 5, -9)) if k % 2 == 0 else dict(e=(14, 2, -7) if k % 4 == 1 else (1, -3, -13), d=(-3, 5, -9)))
animar('enxurrada', [           # avança de lado, com os braços cruzando em oito e o tronco girando junto
    (0, dict(pd=(-4, 24, 5), pe=(4, 24, -5), q=(0, 3.4, 1), t=(10, 40, 0), d=(5, -3, -10), e=(-3, 8, -8), h=(4, -10, 0))),
    *[(5 + k * 5, dict(d=[(-15, 6, -5), (4, 9, -11), (-12, -9, -6), (6, -4, -10)][k % 4], e=[(4, -6, -11), (14, 8, -4), (-5, 3, -11), (13, -9, -5)][k % 4],
        t=(14, -44 if k % 2 == 0 else 44, -8 if k % 2 == 0 else 8), q=(0, 3 + k % 2 * 1.2, -2.4), pd=(-4, 24, 5 if k % 2 == 0 else -5), pe=(4, 24, -6 if k % 2 == 0 else 4), h=(2, 14 if k % 2 == 0 else -14, 0))) for k in range(8)],
    (46, dict(**calmo, q=(0, .4, 0), t=(0, 6, 0), d=(-6, 11, -3), e=(6, 11.6, -2), h=(0, 0, 0)))], 56, rapidez=1.35)
animar('grade_de_cortes', [     # um risco deitado, um risco em pé, e as duas palmas empurram a rede
    (0, dict(**calmo, q=(0, 1, 0), t=(0, 34, 0), d=(7, 1, -9), e=(6, 10, 0), h=(0, -10, 0))),
    (4, dict(q=(0, 1.6, -.4), t=(4, -34, -4), d=(-15, 1, -7), e=(6, -10, -5), h=(2, 10, 0))),
    (8, dict(q=(0, 2.6, .8), t=(16, 6, 0), d=(-12, 4, -4), e=(4, 11, -10), h=(8, 0, 0))),
    (10, dict(q=(0, 3, 2), t=(4, 0, 0), d=(-5, 4, -4), e=(5, 4, -4), h=(4, 0, 0))),
    (12, dict(pe=(3.2, 24, -8), pd=(-3.4, 24, 6), q=(0, 3, -4), t=(20, 0, 0), d=(-3.4, 1, -18), e=(3.4, 1, -18), h=(0, 0, 0))),
    (21, dict(q=(0, 2.8, -3.6), t=(17, 0, 0), d=(-4.4, .6, -17), e=(4.4, .6, -17))),
    (32, dict(**calmo, q=(0, .4, 0), t=(0, 6, 0), d=(-6, 11, -3), e=(6, 11.6, -2)))], 42, rapidez=1.6)
animar('teia_de_cortes', [      # ergue os dois braços e desce com as palmas cruzadas no chão
    (0, dict(**calmo, q=(0, 1.4, 0), t=(8, 0, 0), d=(-6, 6, -6), e=(6, 6, -6), h=(6, 0, 0))),
    (5, dict(pd=(-3, 24, 3), pe=(3, 24, -3), q=(0, -.6, .6), t=(-20, 0, 0), d=(-5, -13, -2), e=(5, -13, -2), h=(-20, 0, 0))),
    (10, dict(pd=(-4.6, 24, 5), pe=(4.6, 24, -4), q=(0, 9.8, -1), t=(56, 0, 0), d=(1.4, 23.4, -11), e=(-1.4, 23.4, -10.4), h=(-22, 0, 0))),
    (12, dict(q=(0, 10.2, -1), t=(60, 0, 0))),
    (26, dict(q=(0, 9.8, -1), t=(56, 0, 0), h=(-30, 0, 0))),
    (38, dict(**calmo, q=(0, .6, 0), t=(2, 6, 0), d=(-6, 11, -3), e=(6, 11.6, -2), h=(0, 0, 0)))], 48, rapidez=1.45)
animar('corte_do_mundo', [      # o sinal, a mão que sobe devagar até o alto e um único golpe de cima a baixo, de costas para o estrago
    (0, dict(pd=(-3, 24, 2), pe=(3, 24, -2), q=(0, .8, 0), t=(2, 0, 0), d=(-4, 7, -7), e=(4, 7, -7), h=(0, 0, 0))),
    (8, dict(q=(0, 1.4, 0), t=(8, 0, 0), d=(-.9, 2.6, -8.6), e=(.9, 2.6, -8.6), h=(16, 0, 0))),
    (22, dict(q=(0, 1.8, .4), t=(10, 0, 0), h=(22, 0, 0))),
    (32, dict(pe=(3.2, 24, -4), pd=(-3.4, 24, 4), q=(0, 1, .8), t=(-6, 22, 0), d=(-6, -8, -6), e=(6, 8, -4), h=(2, -10, 0))),
    (47, dict(q=(0, .4, 1.6), t=(-18, 30, 4), d=(-5, -15, 1), e=(8, 9, 2), h=(-12, -14, 0))),
    (52, dict(pe=(3.4, 24, -9), pd=(-3.8, 24, 8), q=(0, 5, -4.4), t=(34, -52, -10), d=(4, 15, -11), e=(11, 5, 7), h=(-6, 26, 0))),
    (64, dict(q=(0, 4.6, -4), t=(30, -56, -10), d=(5, 15, -9), h=(-4, 30, 0))),
    (82, dict(**calmo, q=(0, .4, 0), t=(0, 6, 0), d=(-6, 11, -3), e=(6, 11.6, -2), h=(0, 0, 0)))], 94, rapidez=1.35)

# Ilimitado: segurar a técnica (em ciclo) e soltar
animar('azul_segurar', [        # a palma conduz a esfera
    (0, dict(pd=(-2.8, 24, 2.4), pe=(2.8, 24, -4), q=(0, 1.4, -.6), t=(2, -24, 0), d=(-2.4, .6, -14), e=(6, 12, 1))),
    (20, dict(q=(0, 1.8, -.4), t=(4, -26, 1), d=(-3, 0, -13.4)))], 40, volta=0, rapidez=.5)
animar('azul_fecha', [          # fecha o punho e o espaço colapsa
    (0, dict(pd=(-2.8, 24, 2.4), pe=(2.8, 24, -4), q=(0, 1.4, -.6), t=(2, -24, 0), d=(-2.4, .6, -14), e=(6, 12, 1))),
    (1, dict(q=(0, 2.4, .8), t=(8, 4, 0), d=(-3, 4, -7))),
    (12, dict(**calmo, q=(0, .4, 0), t=(0, 6, 0), d=(-6, 11, -3), e=(6, 11.6, -2)))], 22, rapidez=1.4)
animar('vermelho_segurar', [    # de lado, braço esticado e firme; o corpo todo segura o peso da esfera
    (0, dict(pd=(-4, 24, 6), pe=(3.2, 24, -5.4), q=(0, 3, .8), t=(2, -34, -2), d=(-1.4, 1.4, -16), e=(9, 8, 5), h=(2, 20, 0))),
    (12, dict(q=(0, 3.7, 1.2), t=(5, -37, -1), d=(-1.6, 1, -15.4), e=(9.6, 7, 5.6), h=(3, 22, 0))),
    (22, dict(q=(0, 3.3, .7), t=(3, -33, -3), d=(-1.2, 1.7, -15.8), e=(8.6, 8.4, 4.8), h=(1, 19, 1)))], 34, volta=0, rapidez=.6)
animar('vermelho_disparo', [    # o coice gira o corpo inteiro e ele escorrega para trás
    (0, dict(pd=(-4, 24, 6), pe=(3.2, 24, -5.4), q=(0, 3, .8), t=(2, -34, -2), d=(-1.4, 1.4, -16), e=(9, 8, 5), h=(2, 20, 0))),
    (1, dict(pe=(3.4, 24, -8), pd=(-4.4, 24, 9.4), q=(0, 4.2, 4), t=(-26, -66, -12), d=(-8, -10, -1), e=(13, 4, 5), h=(-14, 28, 8))),
    (9, dict(q=(0, 3.4, 3), t=(-14, -44, -7), d=(-10, -5, -4), e=(11, 7, 4), h=(-6, 22, 4))),
    (18, dict(pd=(-3.4, 24, 5), pe=(3, 24, -4), q=(0, 1.8, 1), t=(-3, -14, 0), d=(-8, 5, -5), e=(7, 9.6, 1), h=(0, 8, 0))),
    (28, dict(**calmo, q=(0, .4, 0), t=(0, 6, 0), d=(-6, 11, -3), e=(6, 11.6, -2), h=(0, 0, 0)))], 38, rapidez=1.25)
animar('roxo_segurar', [        # flutua com a esfera crescendo entre as mãos
    (0, dict(pd=(-1.8, 24.6, 1), pe=(2, 24.2, -.6), q=(0, .4, 1), t=(-6, 0, 0), d=(-6, 1.4, -11.4), e=(6, 1.4, -11.4), b=(.32, 0, 0))),
    (18, dict(t=(-9, 2, 1), d=(-6.8, .8, -11), e=(6.8, .8, -11), b=(.46, 0, 0)))], 36, volta=0, rapidez=.5)
animar('roxo_disparo', [        # as duas palmas empurram
    (0, dict(pd=(-1.8, 24.6, 1), pe=(2, 24.2, -.6), q=(0, .4, 1), t=(-6, 0, 0), d=(-6, 1.4, -11.4), e=(6, 1.4, -11.4), b=(.32, 0, 0))),
    (1, dict(pe=(3, 24, -8), pd=(-3.4, 24, 6.5), q=(0, 3, -3), t=(18, 0, 0), d=(-1.6, 2, -16), e=(1.6, 2, -16), b=(0, 0, 0))),
    (4, dict(q=(0, 2.2, 1.6), t=(-12, 0, 0), d=(-3, -3, -12), e=(3, -3, -12))),
    (18, dict(q=(0, 1.8, 0), t=(-2, 0, 0), d=(-4, 2, -10), e=(4, 2, -10))),
    (30, dict(**calmo, q=(0, .4, 0), t=(0, 4, 0), d=(-6, 11, -3), e=(6, 11.6, -2)))], 42, rapidez=1.25)

ergue = dict(pd=(-1.8, 24.4, 1), pe=(2, 24, -.8), q=(0, .4, .4), t=(-12, 0, 0), d=(-4.4, -7.6, -1.6), e=(4.4, -7.6, -1.6), h=(-36, 0, 0))
animar('roxo_ceu_segurar', [    # no ar, as duas palmas sustentam a esfera acima da cabeça
    (0, ergue), (16, dict(q=(0, .8, .5), t=(-15, 2, 1.5), d=(-5, -7, -1.2), e=(4.6, -7.3, -1.4), h=(-40, 0, 3)))], 32, volta=0, rapidez=.55)
animar('roxo_ceu_solta', [      # recolhe tudo no peito e abre o corpo de uma vez
    (0, ergue), (1, dict(q=(0, 2.4, .8), t=(22, 0, 0), d=(-.8, 1.4, -7), e=(.8, 1.4, -7), h=(20, 0, 0))),
    (9, dict(q=(0, -.4, 0), t=(-26, 0, 0), d=(-15, -3, 2), e=(15, -3, 2), h=(-34, 0, 0))),
    (40, dict(t=(-18, 0, 2), d=(-14.6, 0, 1), e=(14.6, 0, 1), h=(-20, 0, 4))),
    (58, dict(**calmo, q=(0, .4, 0), t=(0, 4, 0), d=(-6, 11, -3), e=(6, 11.6, -2), h=(0, 0, 0)))], 70, rapidez=1.15)

# ---------------------------------------------------------------- Dez Sombras: cada invocação tem o seu sinal de mãos
baixo = dict(pd=(-3.6, 24, 3), pe=(3.6, 24, -3))
animar('invocar_lobos', [       # mãos encaixadas como a cabeça de um cão
    (0, dict(**baixo, q=(0, 1.6, 0), t=(4, 10, 0), d=(-7, 7, -5), e=(7, 7, -5))),
    (4, dict(q=(0, 3.4, .6), t=(10, 16, 0), d=(-.6, 3.4, -10), e=(1.4, 5.2, -9))),
    (12, dict(q=(0, 4, .6), t=(14, 18, 0), d=(-.6, 3, -10.4), e=(1.4, 5.6, -8.8))),
    (16, dict(q=(0, 2, -1.6), t=(2, -14, 0), d=(-9, 7, -10), e=(9, 7, -10))),
    (28, dict(q=(0, 2.2, -1), t=(4, -10, 0), d=(-9, 9, -8), e=(8, 9, -8))),
    (36, dict(**calmo, q=(0, .4, 0), t=(0, 4, 0), d=(-6, 11, -3), e=(6, 11.6, -2)))], 46, rapidez=1.2)
animar('invocar_ave', [         # polegares cruzados: as mãos viram asas e sobem
    (0, dict(**baixo, q=(0, 3, 0), t=(14, 0, 0), d=(-6, 9, -7), e=(6, 9, -7))),
    (4, dict(q=(0, 3.4, 0), t=(16, 0, 0), d=(.6, 7, -9.4), e=(-.6, 7, -9.4))),
    (9, dict(q=(0, 1, 0), t=(0, 0, 0), d=(.6, -1, -10), e=(-.6, -1, -10))),
    (15, dict(q=(0, -.4, 0), t=(-18, 0, 0), d=(-14, -7, -1), e=(14, -7, -1))),
    (21, dict(q=(0, .6, 0), t=(-8, 0, 0), d=(-15, 2, -2), e=(15, 2, -2))),
    (28, dict(q=(0, 0, 0), t=(-12, 0, 0), d=(-14, -3, -2), e=(14, -3, -2))),
    (38, dict(**calmo, q=(0, .4, 0), t=(0, 4, 0), d=(-6, 11, -3), e=(6, 11.6, -2)))], 48, rapidez=1.05)
animar('invocar_colosso', [     # punho sobre o antebraço, joelho no chão, e tudo sobe junto
    (0, dict(**baixo, q=(0, 2, 0), t=(6, 20, 0), d=(-7, 6, -6), e=(4, 6, -9))),
    (6, dict(q=(0, 3, .6), t=(8, 26, 0), d=(1, 2, -10), e=(2, 4, -9.6))),
    (18, dict(pd=(-3, 24, 8), pe=(3.6, 24, -5), q=(0, 8, 1), t=(28, 10, 0), d=(-5, 17, -8), e=(4, 8, -9))),
    (28, dict(q=(0, 8.6, 1), t=(32, 8, 0), d=(-5, 18, -8))),
    (36, dict(pd=(-4.4, 24, 3), pe=(4.4, 24, -3), q=(0, 1, 0), t=(-20, 0, 0), d=(-13, -4, -4), e=(13, -4, -4))),
    (52, dict(q=(0, 1.4, 0), t=(-16, 0, 0), d=(-14, -1, -4), e=(14, -1, -4))),
    (62, dict(**calmo, q=(0, .4, 0), t=(0, 4, 0), d=(-6, 11, -3), e=(6, 11.6, -2)))], 74, rapidez=1.0)
animar('mergulho', [            # afunda na sombra e salta do outro lado
    (0, dict(**baixo, q=(0, 5, 0), t=(24, 0, 0), d=(-6, 15, -6), e=(6, 15, -6), b=(0, 0, 0))),
    (1, dict(q=(0, 7, 0), t=(34, 0, 0), b=(-1.9, 0, 0))),
    (5, dict(pd=(-3, 21, 3), pe=(3, 19, -4), q=(0, 0, 0), t=(-10, -20, 0), d=(-12, -3, -4), e=(9, 8, 5), b=(.5, 0, 0))),
    (11, dict(**baixo, q=(0, 5, 0), t=(22, 8, 0), d=(-5, 16, -7), e=(9, 8, 6), b=(0, 0, 0))),
    (20, dict(**calmo, q=(0, .6, 0), t=(2, 4, 0), d=(-6, 11, -3), e=(6, 11.6, -2)))], 30, rapidez=1.5)

# ---------------------------------------------------------------- expansões de domínio, presas aos tempos do áudio
respira = lambda de, ate, passo, a_, b_: [(t_, a_ if (t_ - de) // passo % 2 else b_) for t_ in range(de, ate, passo)]
mudra = dict(d=(-.9, 2.6, -8.6), e=(.9, 2.6, -8.6))
animar('dominio_santuario', [   # fala 12, sino 59, templo sobe 112 a 214, nome 214, explosão 237
    (0, dict(pd=(-2.8, 24, 1), pe=(2.8, 24, -1), q=(0, .4, 0), t=(0, 0, 0), d=(-7, 10, -3), e=(7, 10, -3), h=(0, 0, 0))),
    (6, dict(q=(0, 1, 0), t=(6, 0, 0), d=(-5, 7, -8), e=(5, 7, -8), h=(16, 0, 0))),
    (14, dict(q=(0, 1.4, 0), t=(9, 0, 0), **mudra, h=(20, 0, 0))),
    (44, dict(q=(0, 1.6, 0), t=(10, 0, 0), h=(24, 0, 0))),
    (57, dict(q=(0, 2.2, 0), t=(14, 0, 0), d=(-.9, 3.4, -8.2), e=(.9, 3.4, -8.2), h=(26, 0, 0))),
    (60, dict(q=(0, .6, 0), t=(-2, 0, 0), d=(-.9, 1.6, -9), e=(.9, 1.6, -9), h=(-2, 0, 0))),
    *respira(76, 196, 14, dict(q=(0, .8, 0), t=(-1, 0, 0), h=(0, 0, 5)), dict(q=(0, 1.4, 0), t=(3, 0, 0), h=(5, 0, 7))),
    (200, dict(q=(0, 1.8, 0), t=(8, 0, 0), d=(-.9, 3, -8.4), e=(.9, 3, -8.4), h=(12, 0, 0))),
    (226, dict(q=(0, 3, .4), t=(18, 0, 0), d=(-1, 5, -7.6), e=(1, 5, -7.6), h=(22, 0, 0))),
    (236, dict(pd=(-4.4, 24, 2), pe=(4.4, 24, -2), q=(0, -.4, 0), t=(-22, 0, 0), d=(-15, -1, -1), e=(15, -1, -1), h=(-24, 0, 0))),
    (252, dict(q=(0, .4, 0), t=(-16, 0, 0), d=(-15, 2, 0), e=(15, 2, 0), h=(-16, 0, 6))),
    (268, dict(**calmo, q=(0, .4, 0), t=(0, 0, 0), d=(-6, 11, -3), e=(6, 11.6, -2), h=(0, 0, 0)))], 282, rapidez=.95)
animar('dominio_vazio', [       # fala 10, silêncio, nome 106, abre em 148
    (0, dict(**calmo, q=(0, .2, 0), t=(0, 0, 0), d=(-6, 10, -4), e=(6, 11, -2), h=(0, 0, 0))),
    (8, dict(q=(0, .4, 0), t=(2, -6, 0), e=(3, -3, -7), d=(-7, 11, -2), h=(8, 0, 0))),
    (26, dict(t=(0, -4, 0), e=(3.4, -5.4, -6.4), h=(4, 0, 0))),
    (40, dict(t=(-3, 4, 0), e=(6, -7, -5), h=(-6, 0, 0))),
    (54, dict(q=(0, .3, 0), t=(0, 0, 0), e=(6.4, 11, -1), d=(-6, 6, -7), h=(0, 0, 0))),
    (72, dict(t=(-2, -10, 0), d=(-2, .6, -9), h=(0, 0, -3))),
    (100, dict(t=(-3, -12, 0), d=(-1.6, -.2, -8.8), h=(3, 0, -4))),
    (140, dict(q=(0, .8, 0), t=(2, -14, 0), d=(-1.6, .4, -8.4), h=(8, 0, -4))),
    (147, dict(q=(0, 0, 0), t=(-6, -8, 0), d=(-1.8, -1.6, -9.6), h=(-5, 0, 0))),
    (166, dict(t=(-4, -6, 0), h=(0, 0, 0))),
    (182, dict(**calmo, q=(0, .4, 0), t=(0, 0, 0), d=(-6, 11, -3), e=(6, 11.6, -2)))], 196, rapidez=.75)
animar('dominio_jardim', [      # impacto em 8, fala, sombra explode em 61
    (0, dict(pd=(-3.4, 24, 2), pe=(3.4, 24, -2), q=(0, 1, 0), t=(4, 0, 0), d=(-8, 8, -5), e=(8, 8, -5), h=(0, 0, 0))),
    (7, dict(q=(0, 4, 0), t=(20, 0, 0), d=(-.7, 5, -8.6), e=(.7, 5, -8.6), h=(24, 0, 0))),
    (12, dict(q=(0, 3, 0), t=(14, 0, 0), h=(18, 0, 0))),
    (30, dict(q=(0, 4, 0), t=(20, 0, 0), d=(-.7, 5.6, -8.2), e=(.7, 5.6, -8.2), h=(26, 0, 0))),
    (50, dict(q=(0, 7, .6), t=(32, 0, 0), d=(-1, 7.6, -7.4), e=(1, 7.6, -7.4), h=(34, 0, 0))),
    (60, dict(pd=(-5, 24, 3), pe=(5, 24, -3), q=(0, 1.4, 0), t=(-16, 0, 0), d=(-14, 8, -6), e=(14, 8, -6), h=(-20, 0, 0))),
    (80, dict(q=(0, 2, 0), t=(-8, 0, 0), d=(-13, 9, -5), e=(13, 9, -5), h=(-8, 0, 8))),
    (98, dict(**calmo, q=(0, .4, 0), t=(0, 4, 0), d=(-6, 11, -3), e=(6, 11.6, -2), h=(0, 0, 0)))], 112, rapidez=1.05)


# ---------------------------------------------------------------- Naiara (original): gestos redondos, o peso vai e volta como a maré
SOLTA = dict(**calmo, q=(0, .4, 0), t=(0, 6, 0), d=(-6, 11, -3), e=(6, 11.6, -2), h=(0, 0, 0))
animar('onda_de_prata', [       # as duas mãos puxam a água de baixo e empurram com o corpo inteiro
    (0, dict(pd=(-4, 24, 4), pe=(3.8, 24, -3), q=(0, 5, 1.6), t=(30, 0, 0), d=(-7, 15, 1), e=(7, 15, 1), h=(-10, 0, 0))),
    (4, dict(q=(0, 6, 2), t=(36, 0, 0), d=(-6, 17, -2), e=(6, 17, -2), h=(-14, 0, 0))),
    (8, dict(pe=(3.4, 24, -9), pd=(-3.6, 24, 7), q=(0, 2.4, -3.4), t=(4, 0, 0), d=(-5, -5, -16), e=(5, -5, -16), h=(-6, 0, 0))),
    (16, dict(q=(0, 2.6, -3.8), t=(12, 0, 0), d=(-7, 0, -16), e=(7, 0, -16), h=(-2, 0, 0))),
    (28, SOLTA)], 38, rapidez=1.25)
animar('refluxo', [             # a mão recolhe a maré em espiral, fecha e sobe de uma vez
    (0, dict(**calmo, q=(0, 1.4, 0), t=(6, -16, 0), d=(-6, 5, -14), e=(7, 11, 1), h=(6, 6, 0))),
    (8, dict(pd=(-3.8, 24, 4), pe=(3.6, 24, -3), q=(0, 3, .8), t=(16, 22, 0), d=(-9, 9, -7), e=(8, 9, -4), h=(4, -8, 0))),
    (17, dict(q=(0, 5, 1), t=(28, 34, 0), d=(-7, 15, -4), e=(8, 10, -2), h=(-4, -14, 0))),
    (24, dict(q=(0, 5.4, 1), t=(30, 36, 0), d=(-6.6, 16, -4))),
    (27, dict(q=(0, -1, -.4), t=(-16, -12, 0), d=(-5, -15, -5), e=(9, 8, 2), h=(-20, 4, 0))),
    (38, dict(q=(0, 0, 0), t=(-10, -8, 0), d=(-6, -13, -6), h=(-12, 2, 0))),
    (50, SOLTA)], 60, rapidez=1.25)
animar('espelho_dagua', [       # as palmas abrem um círculo diante do peito
    (0, dict(**calmo, q=(0, 1, 0), t=(4, 0, 0), d=(-1, 3, -10), e=(1, 3, -10), h=(6, 0, 0))),
    (5, dict(pd=(-3.6, 24, 3.4), pe=(3.4, 24, -3.4), q=(0, 1.8, .4), t=(2, 16, 0), d=(-6, -7, -10), e=(5, 9, -10), h=(0, -6, 0))),
    (11, dict(t=(2, -8, 0), d=(-9, 6, -10), e=(8, -4, -10), h=(0, 4, 0))),
    (18, dict(q=(0, 1.4, 0), t=(0, 10, 0), d=(-3, 1, -14), e=(6, 9, -6), h=(0, -4, 0))),
    (28, SOLTA)], 38, rapidez=1.1)
animar('eclipse', [             # uma mão sobe com o sol, a outra o cobre; as duas descem juntas
    (0, dict(**calmo, q=(0, .8, 0), t=(4, 10, 0), d=(-6, 6, -10), e=(7, 11, 0), h=(6, -4, 0))),
    (10, dict(q=(0, 0, .4), t=(-12, 6, 0), d=(-6, -14, -5), e=(9, 4, -8), h=(-20, 0, 0))),
    (20, dict(q=(0, -.4, .8), t=(-18, 0, 0), d=(-2, -16, -4), e=(2, -15.6, -5), h=(-28, 0, 0))),
    (24, dict(pd=(-3.8, 24, 5), pe=(3.6, 24, -6), q=(0, 3.4, -1.8), t=(22, 0, 0), d=(-6, 4, -15), e=(6, 4, -15), h=(-4, 0, 0))),
    (50, dict(q=(0, 4, -2.2), t=(26, 0, 0), d=(-7, 6, -14), e=(7, 6, -14), h=(-6, 0, 0))),
    (76, dict(q=(0, 5, -1), t=(30, 0, 0), d=(-9, 12, -8), e=(9, 12, -8), h=(-8, 0, 0))),
    (90, SOLTA)], 100, rapidez=1.05)
animar('queda_da_lua', [        # agarra a lua no céu com as duas mãos e puxa até o chão
    (0, dict(**calmo, q=(0, 1, 0), t=(6, 0, 0), d=(-5, 8, -7), e=(5, 8, -7), h=(10, 0, 0))),
    (12, dict(q=(0, -.4, .6), t=(-20, 0, 0), d=(-8, -14, -3), e=(8, -14, -3), h=(-34, 0, 0))),
    (30, dict(q=(0, -.8, 1), t=(-24, 0, 0), d=(-5, -16, -2), e=(5, -16, -2), h=(-40, 0, 0))),
    (37, dict(q=(0, 1.6, 1), t=(-14, 0, 0), d=(-5, -13, -4), e=(5, -13, -4), h=(-30, 0, 0))),
    (52, dict(pd=(-4, 24, 5), pe=(4, 24, -5), q=(0, 4, 0), t=(8, 0, 0), d=(-7, -3, -12), e=(7, -3, -12), h=(-20, 0, 0))),
    (74, dict(q=(0, 9, -.6), t=(48, 0, 0), d=(-8, 20, -9), e=(8, 20, -9), h=(-22, 0, 0))),
    (92, dict(q=(0, 8.4, -.6), t=(42, 0, 0), h=(-30, 0, 0))),
    (108, SOLTA)], 120, rapidez=1.05)
animar('dominio_plenilunio', [  # as mãos fazem a lua diante do peito, sobem com ela e abrem o mar em 80
    (0, dict(pd=(-3, 24, 2), pe=(3, 24, -2), q=(0, .8, 0), t=(2, 0, 0), d=(-6, 8, -6), e=(6, 8, -6), h=(0, 0, 0))),
    (12, dict(q=(0, 1.2, 0), t=(8, 0, 0), d=(-3.4, 2, -9), e=(3.4, 2, -9), h=(16, 0, 0))),
    (34, dict(q=(0, 1.4, 0), t=(10, 0, 0), d=(-3, 1, -9.4), e=(3, 3.4, -9.4), h=(20, 0, 0))),
    (58, dict(q=(0, 0, .4), t=(-12, 0, 0), d=(-4, -14.6, -4), e=(4, -14.6, -4), h=(-30, 0, 0))),
    (76, dict(q=(0, -.6, .6), t=(-16, 0, 0), d=(-3.6, -15.6, -3), e=(3.6, -15.6, -3), h=(-34, 0, 0))),
    (81, dict(pd=(-4, 24, 2), pe=(4, 24, -2), q=(0, 1, 0), t=(-6, 0, 0), d=(-15, 3, -4), e=(15, 3, -4), h=(-6, 0, 0))),
    (104, dict(q=(0, 1.2, 0), t=(-4, 0, 0), d=(-13, 7, -4), e=(13, 7, -4), h=(-2, 0, 0))),
    (120, SOLTA)], 134, rapidez=1.05)
animar('espelho_quebra', [      # a palma encosta no espelho por dentro e empurra os cacos
    (0, dict(pd=(-3.6, 24, 4), pe=(3.4, 24, -3.4), q=(0, 1.8, .8), t=(0, 40, 0), d=(-9, 4, 2), e=(4, 3, -11), h=(0, -16, 0))),
    (3, dict(q=(0, 2, .4), t=(2, 44, 0), d=(-9, 4, 3), e=(4, 2, -12))),
    (6, dict(pe=(3, 24, -8.6), pd=(-3.4, 24, 6.4), q=(0, 3, -3.4), t=(16, -40, 0), d=(-1, 0, -19), e=(10, 6, 5), h=(2, 14, 0))),
    (15, dict(q=(0, 2.8, -3), t=(13, -36, 0), d=(-2, 0, -18))),
    (26, SOLTA)], 36, rapidez=1.6)
animar('passo_de_fase', [       # recolhe, gira e sai baixo do outro lado
    (0, dict(pd=(-3, 24, 2), pe=(3, 24, -2), q=(0, 3, .6), t=(14, 46, 0), d=(3, 5, -8), e=(-3, 6, -8), h=(6, -20, 0))),
    (3, dict(pd=(-4, 24, 6), pe=(4, 24, -6), q=(0, 5, -.6), t=(20, -40, -6), d=(-13, 4, 2), e=(10, 2, -8), h=(-6, 18, 0))),
    (9, dict(q=(0, 4, -.6), t=(14, -26, -4), d=(-12, 6, 1), e=(9, 5, -7))),
    (18, SOLTA)], 26, rapidez=1.9)
animar('corrente_guiada', [     # um giro largo de braços que põe a água para rodar
    (0, dict(pd=(-4, 24, 3), pe=(4, 24, -3), q=(0, 3, 0), t=(10, 50, 0), d=(6, 6, -11), e=(12, 6, 4), h=(0, -18, 0))),
    (6, dict(q=(0, 3.6, 0), t=(8, -50, 0), d=(-14, 4, -4), e=(-4, 4, -12), h=(0, 20, 0))),
    (13, dict(q=(0, 2.4, 0), t=(4, 30, 0), d=(-10, -2, -8), e=(14, 0, -3), h=(0, -10, 0))),
    (22, dict(q=(0, 1.6, 0), t=(2, 0, 0), d=(-9, 8, -8), e=(9, 8, -8), h=(0, 0, 0))),
    (32, SOLTA)], 42, rapidez=1.2)
animar('lua_plena', [           # fecha o corpo, abre de uma vez e levanta o rosto
    (0, dict(pd=(-3, 24, 2), pe=(3, 24, -2), q=(0, 4, .4), t=(30, 0, 0), d=(3, 6, -7), e=(-3, 6, -7), h=(24, 0, 0))),
    (7, dict(q=(0, 4.6, .6), t=(34, 0, 0), h=(28, 0, 0))),
    (10, dict(pd=(-4, 24, 3), pe=(4, 24, -2), q=(0, 0, 0), t=(-18, 0, 0), d=(-13, 8, 5), e=(13, 8, 5), h=(-26, 0, 0))),
    (22, dict(q=(0, .4, 0), t=(-13, 0, 0), d=(-12, 9, 4), e=(12, 9, 4), h=(-20, 0, 0))),
    (34, SOLTA)], 44, rapidez=1.3)
