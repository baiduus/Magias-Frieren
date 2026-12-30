"""Cria do zero as trilhas das cenas longas (nenhuma gravação é usada). Rodar: python3 tools/sons.py"""
import json, os, subprocess, tempfile
import numpy as np
from scipy.io import wavfile
from scipy.signal import butter, sosfilt
SR = 48000
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources/assets/magiasfrieren')
rng = np.random.default_rng(7)
def tempo(s): return np.arange(int(s * SR)) / SR
def filtro(x, tipo, f): return sosfilt(butter(2, f, tipo, fs=SR, output='sos'), x)
def curva(t, *pontos): return np.interp(t, [p[0] for p in pontos], [p[1] for p in pontos])
def ruido(n): return rng.standard_normal(n)

def sino(s=5, f0=330, a=1):
    t = tempo(s); y = sum(np.sin(2 * np.pi * f0 * r * t + i) * w * np.exp(-t * d) for i, (r, w, d) in enumerate(((.5, .5, .5), (1, 1, .7), (1.19, .5, .9), (1.56, .35, 1.3), (2.0, .5, 1.1), (2.74, .3, 1.9), (3.76, .2, 2.8), (5.4, .12, 4))))
    return a * y * .3 * np.minimum(1, t / .002)
def estouro(s=3, f=95, a=1):
    t = tempo(s); fase = 2 * np.pi * np.cumsum(28 + f * np.exp(-t * 9)) / SR
    y = np.sin(fase) * np.exp(-t * 1.6) + filtro(ruido(len(t)), 'low', 900) * np.exp(-t * 4) * .9 + filtro(ruido(len(t)), 'low', 140) * np.exp(-t * 1.1) * 1.8 + ruido(len(t)) * np.exp(-t * 40) * .5
    return a * np.tanh(y * 1.5)
def ronco(s, *env, f=110):
    t = tempo(s); return filtro(ruido(len(t)), 'low', f) * 4 * curva(t, *env) * (1 + .3 * np.sin(2 * np.pi * 5.3 * t))
def vento(s, f0, f1, *env):
    t = tempo(s); x = ruido(len(t)); n = 24; y = np.zeros(len(t)); b = np.linspace(0, len(t), n + 1).astype(int); larg = len(t) // n
    for i in range(n):
        fc = f0 * (f1 / f0) ** (i / (n - 1)); a, z = max(0, b[i] - larg // 2), min(len(t), b[i + 1] + larg // 2)
        jan = np.hanning(z - a); y[a:z] += filtro(x[a:z], 'band', [fc * .7, min(fc * 1.4, 22000)]) * jan
    return y * curva(t, *env)
def zumbido(s, notas, *env, trem=0):
    t = tempo(s); y = sum(np.sin(2 * np.pi * f * (1 + d) * t + i) + .4 * np.sin(4 * np.pi * f * (1 - d) * t) for i, f in enumerate(notas) for d in (-.002, .0015))
    return y / len(notas) * .3 * curva(t, *env) * (1 + trem * np.sin(2 * np.pi * 4 * t))
def brasas(s, taxa, *env):
    t = tempo(s); y = np.zeros(len(t)); g = curva(t, *env)
    for i in rng.integers(0, len(t) - 2400, int(taxa * s)): y[i:i + 2400] += ruido(2400) * np.exp(-np.arange(2400) / rng.uniform(40, 500)) * rng.uniform(.1, .8) * g[i]
    return filtro(y, 'high', 700)
def lamina(a=1):
    t = tempo(.5); return a * (filtro(ruido(len(t)), 'band', [3500, 12000]) * np.exp(-t * 16) + .3 * np.sin(2 * np.pi * (5200 - 3000 * t) * t) * np.exp(-t * 11))

def montar(nome, s, *partes):
    y = np.zeros(int(s * SR))
    for quando, x in partes:
        i = int(quando * SR); n = min(len(x), len(y) - i)
        if n > 0: y[i:i + n] += x[:n]
    # eco curto, para dar espaço
    for atraso, g in ((.083, .22), (.171, .15), (.29, .1), (.47, .06)):
        k = int(atraso * SR); y[k:] += y[:-k] * g
    y = np.tanh(y / max(1e-6, np.percentile(np.abs(y), 99.7)) * .9); n = int(.25 * SR); y[-n:] *= np.linspace(1, 0, n)
    arq = f'{R}/sounds/{nome}.ogg'; os.makedirs(os.path.dirname(arq), exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix='.wav') as w:
        wavfile.write(w.name, SR, (y * 30000).astype(np.int16)); subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', w.name, '-c:a', 'libvorbis', '-q:a', '4', arq], check=True)

montar('dominio/santuario', 21.8, (0, zumbido(3, (55, 58), (0, 0), (.6, .7), (2.6, .5), (3, 0))), (2.95, sino(8, 210, 1.1)), (2.95, estouro(2, 50, .4)),
    (5.6, ronco(6.4, (0, 0), (1.5, .8), (2.6, 1.2), (5, .9), (6.4, .2))), (5.6, zumbido(6.3, (41, 43.6, 61.7), (0, 0), (4, 1.4), (6.3, 1.8), trem=.3)), (10.5, vento(1.35, 300, 4000, (0, 0), (1.2, 1.4), (1.35, 0))),
    (11.85, estouro(5, 120, 1.8)), (11.85, sino(7, 140, .7)), (12.4, zumbido(9.4, (41, 58.3, 61.7), (0, .8), (8, .7), (9.4, 0), trem=.4)), *[(12.2 + i * .19 + rng.uniform(0, .1), lamina(rng.uniform(.3, .9))) for i in range(46)])
montar('dominio/vazio', 18, (.4, zumbido(1.2, (220, 330), (0, 0), (.2, .5), (1.2, 0))), (2, zumbido(5.4, (110, 164.8, 220, 277.2), (0, 0), (2, .7), (5.2, 1.1), (5.4, 0))), (5.6, vento(1.8, 200, 7000, (0, 0), (1.6, 1), (1.8, 0))),
    (7.4, estouro(5, 80, 1.6)), (7.4, zumbido(9, (55, 82.4, 164.8, 246.9), (0, 1), (4, .7), (7.6, .9), (9, .1))), (7.5, sino(6, 660, .35)), (11.5, estouro(4, 60, 1.3)), (11.5, sino(6, 440, .6)),
    (14.0, vento(1.15, 300, 9000, (0, 0), (1.05, 1.7), (1.15, 0))), (15.1, estouro(1.4, 40, .8)), (16.6, vento(1.4, 6000, 400, (0, 1.2), (1.2, .4), (1.4, 0))), (16.6, sino(1.4, 880, .5)))
montar('dominio/jardim', 13, (0, zumbido(3, (49, 52), (0, .3), (3, 1))), (.4, estouro(1.5, 70, .7)), (1, ronco(2.1, (0, 0), (2, 1), (2.1, 0))), (3.07, estouro(5, 105, 1.7)), (3.1, ronco(9.9, (0, 1.4), (2, .8), (9, .7), (9.9, 0), f=80)),
    (3.4, zumbido(9.4, (49, 58.3, 73.4, 77.8), (0, .4), (2, 1), (8, .9), (9.4, 0), trem=.25)), (3.3, vento(2.5, 1200, 150, (0, 1), (2.5, 0))), (8.3, estouro(3, 80, 1.1)), (8.3, vento(1.6, 200, 2500, (0, 0), (.4, 1), (1.6, 0))))
montar('dominio/plenilunio', 17.6, (0, zumbido(4, (98, 147, 196), (0, 0), (1.5, .6), (3.6, .9), (4, 0))), (.3, sino(4, 523, .35)), (1.6, sino(4, 659, .3)), (2.6, vento(1.5, 200, 3000, (0, 0), (1.35, 1.2), (1.5, 0))), (4, estouro(4, 70, 1.4)),
    (4, zumbido(12.5, (49, 98, 146.8, 220, 293.7), (0, .9), (6, .7), (11, 1.2), (12.5, 0))), *[(4.6 + i * 2.25, vento(1.7, 180, 1500, (0, 0), (.5, 1.1), (1.7, 0))) for i in range(5)], *[(4.7 + i * 2.25, sino(3, (440, 587, 523, 659, 784)[i], .3)) for i in range(5)],
    (13.4, vento(2.6, 150, 5000, (0, 0), (2.5, 1.6), (2.6, 0))), (16, estouro(1.6, 60, 2)), (16, sino(1.6, 262, .8)))
montar('fuga/carga', 11.8, (0, zumbido(11.6, (46.2, 69.3), (0, 0), (2, .5), (7, .9), (10, 1.6), (11.6, 0), trem=.2)), (.2, brasas(9.9, 26, (0, .1), (4, .5), (9.9, 1.2))), (.5, vento(4, 150, 900, (0, 0), (3, .5), (4, .2))), (4.75, estouro(2.5, 90, 1.3)),
    (7, vento(3, 250, 3500, (0, 0), (2.7, 1.2), (3, 0))), (6.5, ronco(3.5, (0, 0), (3.2, 1.2), (3.5, 0))))
montar('fuga/solta', 2.4, (0, estouro(2, 140, 1.3)), (0, vento(1.6, 5000, 300, (0, 1.6), (1.6, 0))), (0, brasas(2.2, 60, (0, 1), (2.2, 0))))
montar('fuga/fim', 17.4, (0, estouro(2, 80, .9)), (.1, ronco(3.9, (0, .2), (3.4, 1.5), (3.9, .2))), (.4, vento(3.5, 120, 3000, (0, 0), (3.2, 1.3), (3.5, 0))), (4, estouro(6, 150, 2.4)), (4.05, ronco(12, (0, 1.8), (6, 1.3), (9, .8), (12, 0), f=170)),
    (4.1, vento(11, 700, 180, (0, 1.1), (7, .7), (11, 0))), (4.1, brasas(12.5, 55, (0, 1.4), (7, 1), (12.5, 0))), (11.2, zumbido(5, (41, 46), (0, .8), (5, 0))))
for i, f in enumerate((1, .9, 1.1)):      # corte seco: o fio passa, o ar fecha atrás
    montar(f'corte/fio{i + 1}', 1.1, (0, lamina(1.6)), (.01, vento(.5, 7000 * f, 900 * f, (0, 1.2), (.5, 0))), (.05, estouro(.6, 60 * f, .35)))
json.dump({'corte.fio': dict(sounds=[f'magiasfrieren:corte/fio{i}' for i in (1, 2, 3)])} | {k: dict(sounds=[dict(name='magiasfrieren:' + k.replace('.', '/'), stream=True)]) for k in ('dominio.santuario', 'dominio.vazio', 'dominio.jardim', 'dominio.plenilunio', 'fuga.carga', 'fuga.solta', 'fuga.fim')}, open(R + '/sounds.json', 'w'), indent=1)
