"""Gera as animações do jogador (formato PlayerAnimator). Rodar: python3 tools/animacoes.py"""
import json, os
OUT = os.path.join(os.path.dirname(__file__), '../src/client/resources/assets/magiasfrieren/player_animations')
os.makedirs(OUT, exist_ok=True)
P = dict(b='body', t='torso', h='head', d='rightArm', e='leftArm', pd='rightLeg', pe='leftLeg', i='rightItem')

def rot(p=0, w=0, r=0, **k):
    return dict(pitch=p, yaw=w, roll=r, **k)

def salvar(nome, quadros, fim, para=None, volta=None):
    moves = []
    for tick, ease, partes in quadros:
        m = dict(tick=tick, easing=ease)
        m.update({P[k]: v for k, v in partes.items()})
        moves.append(m)
    emote = dict(beginTick=0, endTick=fim, stopTick=para or fim + 8, isLoop=volta is not None, returnTick=volta or 0,
                 degrees=True, easeBeforeKeyframe=True, moves=moves)
    json.dump(dict(version=3, name=nome, author='Magias da Jornada', emote=emote), open(f'{OUT}/{nome}.json', 'w'), indent=1)

S, OC, OB, IC, IOC = 'easeInOutSine', 'easeOutCubic', 'easeOutBack', 'easeInCubic', 'easeInOutCubic'

# ---------- voo
def ciclo(nome, dur, poses):
    n = len(poses)
    salvar(nome, [(round(dur * i / n), S, p) for i, p in enumerate(poses)] + [(dur, S, poses[0])], dur, volta=0)

ciclo('voo_pairar', 96, [
    dict(b=rot(-3, 0, 0, x=0, y=0.02, z=0), t=rot(1), d=rot(-14, -4, 13), e=rot(-6, 5, -17), pd=rot(14, -2, 3), pe=rot(-4, 3, -3)),
    dict(b=rot(-4, 0, .6, x=0, y=0.05, z=0), t=rot(2, 1), d=rot(-18, -5, 16), e=rot(-10, 6, -21), pd=rot(19, -2, 3), pe=rot(-1, 3, -4)),
    dict(b=rot(-3, 0, 0, x=0, y=0.01, z=0), t=rot(1), d=rot(-15, -4, 14), e=rot(-7, 5, -18), pd=rot(12, -2, 4), pe=rot(3, 3, -3)),
    dict(b=rot(-2, 0, -.6, x=0, y=-0.02, z=0), t=rot(0, -1), d=rot(-11, -3, 11), e=rot(-3, 5, -14), pd=rot(9, -2, 3), pe=rot(-3, 3, -3)),
])
ciclo('voo_frente', 60, [
    dict(i=rot(16), b=rot(-26, 0, 0, x=0, y=0.06, z=0), d=rot(6, -4, 12), e=rot(14, 4, -14), pd=rot(16, 0, 2), pe=rot(5, 0, -2)),
    dict(i=rot(16), b=rot(-28, 0, .8, x=0, y=0.09, z=0), d=rot(10, -4, 15), e=rot(20, 4, -18), pd=rot(20, 0, 2), pe=rot(8, 0, -2)),
    dict(i=rot(16), b=rot(-26, 0, 0, x=0, y=0.05, z=0), d=rot(7, -4, 13), e=rot(15, 4, -15), pd=rot(9, 0, 2), pe=rot(14, 0, -2)),
    dict(i=rot(16), b=rot(-25, 0, -.8, x=0, y=0.03, z=0), d=rot(4, -4, 10), e=rot(11, 4, -12), pd=rot(6, 0, 2), pe=rot(18, 0, -2)),
])
ciclo('voo_rapido', 44, [
    dict(i=rot(50), b=rot(-74, 0, 0, x=0, y=0.14, z=0), h=rot(-68), d=rot(16, -3, 12), e=rot(20, 3, -14), pd=rot(5, 0, 2), pe=rot(-3, 0, -2)),
    dict(i=rot(50), b=rot(-75, 0, 1, x=0, y=0.16, z=0), h=rot(-69), d=rot(19, -3, 15), e=rot(24, 3, -17), pd=rot(1, 0, 2), pe=rot(2, 0, -2)),
    dict(i=rot(50), b=rot(-74, 0, 0, x=0, y=0.14, z=0), h=rot(-68), d=rot(17, -3, 13), e=rot(21, 3, -15), pd=rot(-3, 0, 2), pe=rot(6, 0, -2)),
    dict(i=rot(50), b=rot(-73, 0, -1, x=0, y=0.12, z=0), h=rot(-67), d=rot(14, -3, 11), e=rot(18, 3, -12), pd=rot(1, 0, 2), pe=rot(1, 0, -2)),
])
ciclo('voo_recuar', 60, [
    dict(b=rot(12, 0, 0, x=0, y=0.03, z=0), d=rot(-34, -6, 16), e=rot(-30, 6, -20), pd=rot(-22, 0, 3), pe=rot(-10, 0, -3)),
    dict(b=rot(13, 0, 0, x=0, y=0.06, z=0), d=rot(-39, -6, 19), e=rot(-35, 6, -24), pd=rot(-17, 0, 3), pe=rot(-15, 0, -3)),
])

# ---------- escudo: palma esquerda à frente, cajado recuado
salvar('escudo', [
    (0, OB, dict(t=rot(0, 10, 0), e=rot(-84, 12, 0), d=rot(-38, 22, 14), i=rot(-10))),
    (24, S, dict(t=rot(1, 11, 0), e=rot(-87, 11, 1), d=rot(-41, 23, 16), i=rot(-10))),
    (48, S, dict(t=rot(0, 10, 0), e=rot(-84, 12, 0), d=rot(-38, 22, 14), i=rot(-10))),
], 48, volta=0)

# ---------- magias
zero = dict(t=rot(), d=rot(), e=rot(), i=rot())
salvar('conjurar_feixe', [
    (0, S, zero),
    (4, OC, dict(t=rot(-2, 18, 0), d=rot(-58, 34, 16), e=rot(-22, 10, -10), i=rot(-45))),
    (7, OB, dict(t=rot(5, -16, 0), d=rot(-94, -12, 0), e=rot(24, 4, -26), i=rot(-108))),
    (9, OC, dict(t=rot(0, -12, 0), d=rot(-104, -10, 2), e=rot(18, 4, -22), i=rot(-98))),
    (15, S, dict(t=rot(2, -12, 0), d=rot(-92, -10, 0), e=rot(16, 4, -18), i=rot(-104))),
    (24, IOC, zero)], 24, 28)
salvar('conjurar_salva', [
    (0, S, zero),
    (5, OC, dict(t=rot(-6, 6, 0), d=rot(-168, 0, 10), e=rot(-20, 0, -30), i=rot(-120))),
    (10, S, dict(t=rot(-7, 6, 0), d=rot(-174, 0, 8), e=rot(-24, 0, -38), i=rot(-124))),
    (13, OB, dict(t=rot(6, -14, 0), d=rot(-92, -10, 0), e=rot(20, 0, -34), i=rot(-106))),
    *[(13 + k * 3 + d, 'linear' if d else OC, dict(t=rot(4 if d else 6, -14, 0), d=rot(-97 if d else -91, -10, 0), e=rot(20, 0, -34), i=rot(-100 if d else -108)))
      for k in range(5) for d in (1, 3)][:9],
    (36, IOC, zero)], 36, 40)
salvar('conjurar_corte', [
    (0, S, zero),
    (4, OC, dict(t=rot(0, 34, 0), d=rot(-86, 62, 10), e=rot(-34, 10, -8), i=rot(-70))),
    (8, OB, dict(t=rot(4, -36, 0), d=rot(-82, -58, -6), e=rot(26, 0, -30), i=rot(-100))),
    (13, S, dict(t=rot(3, -32, 0), d=rot(-72, -62, -8), e=rot(20, 0, -24), i=rot(-92))),
    (22, IOC, zero)], 22, 26)
salvar('conjurar_raio', [
    (0, S, zero),
    (6, OC, dict(t=rot(-10, 0, 0), d=rot(-178, -4, 8), e=rot(-28, 0, -42), i=rot(-126))),
    (9, 'linear', dict(d=rot(-174, -2, 11), i=rot(-122))),
    (11, 'linear', dict(d=rot(-180, -5, 6), i=rot(-130))),
    (12, S, dict(t=rot(-12, 0, 0), d=rot(-182, -4, 8), e=rot(-34, 0, -48), i=rot(-126))),
    (15, IC, dict(t=rot(16, -8, 0), d=rot(-72, -10, 0), e=rot(34, 0, -40), i=rot(-92))),
    (21, S, dict(t=rot(12, -7, 0), d=rot(-76, -10, 0), e=rot(28, 0, -34), i=rot(-94))),
    (31, IOC, zero)], 31, 35)
salvar('conjurar_chamas', [
    (0, S, zero),
    (6, OC, dict(t=rot(-4, 14, 0), d=rot(-60, 40, 30), e=rot(-60, -40, -30), i=rot(-40))),
    (13, S, dict(t=rot(-10, 0, 0), d=rot(-150, 10, 24), e=rot(-150, -10, -24), i=rot(-110))),
    (17, S, dict(t=rot(-12, 0, 0), d=rot(-160, 6, 18), e=rot(-160, -6, -18), i=rot(-118))),
    (20, OB, dict(t=rot(12, 0, 0), d=rot(-88, -6, 6), e=rot(-88, 6, -6), i=rot(-104))),
    (30, S, dict(t=rot(9, 0, 0), d=rot(-92, -4, 9), e=rot(-92, 4, -9), i=rot(-102))),
    (42, IOC, zero)], 42, 46)
salvar('conjurar_flores', [
    (0, S, zero),
    (7, S, dict(t=rot(10, 0, 0), d=rot(-52, -26, 0), e=rot(-52, 30, 0), i=rot(0))),
    (13, S, dict(t=rot(12, 0, 0), d=rot(-46, -28, 0), e=rot(-46, 32, 0), i=rot(0))),
    (24, IOC, dict(t=rot(-8, 0, 0), d=rot(-76, 34, 42), e=rot(-76, -34, -46), i=rot(-30))),
    (36, S, dict(t=rot(-6, 0, 0), d=rot(-70, 36, 46), e=rot(-70, -36, -50), i=rot(-26))),
    (50, IOC, zero)], 50, 54)
salvar('passo_veloz', [
    (0, S, dict(b=rot(0, 0, 0, x=0, y=0, z=0), pd=rot(), pe=rot(), **zero)),
    (2, OC, dict(b=rot(-38, 0, 0, x=0, y=0.02, z=0), t=rot(4), d=rot(48, 0, 14), e=rot(56, 0, -16), i=rot(), pd=rot(-24), pe=rot(34))),
    (7, S, dict(b=rot(-30, 0, 0, x=0, y=0.02, z=0), t=rot(3), d=rot(42, 0, 12), e=rot(48, 0, -14), i=rot(), pd=rot(-16), pe=rot(28))),
    (13, IOC, dict(b=rot(0, 0, 0, x=0, y=0, z=0), pd=rot(), pe=rot(), **zero))], 13, 16)
