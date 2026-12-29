"""Gera traduções e receitas. Rodar: python3 tools/textos.py"""
import json, os
B = os.path.join(os.path.dirname(__file__), '../src/main/resources/')
A, D = B + 'assets/magiasfrieren/lang/', B + 'data/magiasfrieren/recipe/'
os.makedirs(A, exist_ok=True); os.makedirs(D, exist_ok=True)
T = '''creativeTab.magiasfrieren|Magias da Jornada|Journey Magic
item.magiasfrieren.cajado_aprendiz|Cajado de Aprendiz|Apprentice Staff
item.magiasfrieren.cajado_viajante|Cajado da Viajante|Traveler's Staff
item.magiasfrieren.cajado_estelar|Cajado Estelar|Stellar Staff
item.magiasfrieren.cajado.poder|Poder mágico: %s%%|Magic power: %s%%
item.magiasfrieren.cajado.custo|Custo de mana: %s%%|Mana cost: %s%%
item.magiasfrieren.cajado.uso|Botão direito para conjurar|Right-click to cast
key.category.magiasfrieren.magias|Magias da Jornada|Journey Magic
key.magiasfrieren.roda|Roda de magias (segurar)|Spell wheel (hold)
key.magiasfrieren.escudo|Magia de defesa (segurar)|Defensive magic (hold)
key.magiasfrieren.voo|Voar / pousar|Fly / land
tela.magiasfrieren.roda|Roda de magias|Spell wheel
tela.magiasfrieren.custo|%s de mana|%s mana
tela.magiasfrieren.recarga|Recarga: %s s|Cooldown: %s s
mensagem.magiasfrieren.sem_mana|Mana insuficiente|Not enough mana
mensagem.magiasfrieren.precisa_cajado|Segure um cajado para começar a voar|Hold a staff to take off
mensagem.magiasfrieren.voo_acabou|Sua mana acabou, você está caindo devagar|You ran out of mana and are falling slowly
mensagem.magiasfrieren.nivel|Nível de mago: %s|Mage level: %s
magia.magiasfrieren.zoltraak|Zoltraak|Zoltraak
magia.magiasfrieren.zoltraak.desc|Feixe que atravessa todos os inimigos|Beam that pierces every enemy
magia.magiasfrieren.salva|Salva de Zoltraak|Zoltraak Volley
magia.magiasfrieren.salva.desc|Cinco círculos disparam em sequência|Five circles fire in sequence
magia.magiasfrieren.reelseiden|Reelseiden|Reelseiden
magia.magiasfrieren.reelseiden.desc|Lâmina de mana que corta em arco|Mana blade that cuts in an arc
magia.magiasfrieren.judradjim|Judradjim|Judradjim
magia.magiasfrieren.judradjim.desc|Relâmpago que salta entre inimigos|Lightning that jumps between enemies
magia.magiasfrieren.vollzanbel|Vollzanbel|Vollzanbel
magia.magiasfrieren.vollzanbel.desc|Redemoinho de fogo no lugar que você mira|Fire vortex where you aim
magia.magiasfrieren.jilwer|Jilwer|Jilwer
magia.magiasfrieren.jilwer.desc|Avanço em alta velocidade|High-speed dash
magia.magiasfrieren.campo_de_flores|Campo de Flores|Field of Flowers
magia.magiasfrieren.campo_de_flores.desc|Faz flores nascerem e cura quem está perto|Grows flowers and heals those nearby'''
l = [x.split('|') for x in T.splitlines()]
for i, n in ((1, 'pt_br'), (2, 'en_us')): json.dump({x[0]: x[i] for x in l}, open(A + n + '.json', 'w'), ensure_ascii=False, indent=1)
def rec(n, pat, key): json.dump(dict(type='minecraft:crafting_shaped', category='equipment', pattern=pat, key={k: v if ':' in v else 'minecraft:' + v for k, v in key.items()}, result=dict(id='magiasfrieren:' + n)), open(D + n + '.json', 'w'), indent=1)
rec('cajado_aprendiz', [' AL', ' SA', 'S  '], dict(A='amethyst_shard', L='lapis_lazuli', S='stick'))
rec('cajado_viajante', [' ID', ' CI', 'E  '], dict(I='iron_ingot', D='diamond', C='magiasfrieren:cajado_aprendiz', E='ender_pearl'))
rec('cajado_estelar', [' GN', ' CG', 'B  '], dict(G='gold_block', N='nether_star', C='magiasfrieren:cajado_viajante', B='blaze_rod'))
