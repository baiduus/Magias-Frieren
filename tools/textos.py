"""Gera traduções e receitas. Rodar: python3 tools/textos.py"""
import json, os
B = os.path.join(os.path.dirname(__file__), '../src/main/resources/')
A, D = B + 'assets/magiasfrieren/lang/', B + 'data/magiasfrieren/recipe/'
os.makedirs(A, exist_ok=True); os.makedirs(D, exist_ok=True)
T = '''creativeTab.magiasfrieren.magias|Magias da Jornada|Journey Magic
creativeTab.magiasfrieren.jujutsu|Energia Amaldiçoada|Cursed Energy
item.magiasfrieren.cajado_aprendiz|Cajado de Aprendiz|Apprentice Staff
item.magiasfrieren.cajado_viajante|Cajado da Viajante|Traveler's Staff
item.magiasfrieren.cajado_estelar|Cajado Estelar|Stellar Staff
item.magiasfrieren.cajado.poder|Poder mágico: %s%%|Magic power: %s%%
item.magiasfrieren.cajado.custo|Custo de mana: %s%%|Mana cost: %s%%
item.magiasfrieren.cajado.uso|Botão direito para conjurar|Right-click to cast
key.category.magiasfrieren.magias|Magias da Jornada|Journey Magic
key.category.magiasfrieren.jujutsu|Energia Amaldiçoada|Cursed Energy
key.magiasfrieren.roda|Roda de magias (segurar)|Spell wheel (hold)
key.magiasfrieren.escudo|Magia de defesa (segurar)|Defensive magic (hold)
key.magiasfrieren.tecnica|Usar técnica|Use technique
key.magiasfrieren.roda_jujutsu|Roda de técnicas (segurar)|Technique wheel (hold)
key.magiasfrieren.guarda|Guarda (segurar) / ligar o Infinito|Guard (hold) / toggle Infinity
tela.magiasfrieren.roda_jujutsu|Roda de técnicas|Technique wheel
key.magiasfrieren.voo|Voar / pousar|Fly / land
tela.magiasfrieren.roda|Roda de magias|Spell wheel
tela.magiasfrieren.custo|%s de mana|%s mana
tela.magiasfrieren.recarga|Recarga: %s s|Cooldown: %s s
mensagem.magiasfrieren.sem_mana|Mana insuficiente|Not enough mana
mensagem.magiasfrieren.precisa_cajado|Segure um cajado para começar a voar|Hold a staff to take off
mensagem.magiasfrieren.voo_acabou|Sua mana acabou, você está caindo devagar|You ran out of mana and are falling slowly
mensagem.magiasfrieren.nivel|Nível %s|Level %s
magia.magiasfrieren.zoltraak|Zoltraak|Zoltraak
magia.magiasfrieren.zoltraak.desc|Feixe que atravessa todos; segure para carregar|Beam that pierces everyone; hold to charge
magia.magiasfrieren.salva|Salva de Zoltraak|Zoltraak Volley
magia.magiasfrieren.salva.desc|Cinco círculos disparam em sequência|Five circles fire in sequence
magia.magiasfrieren.reelseiden|Reelseiden|Reelseiden
magia.magiasfrieren.reelseiden.desc|Lâmina de mana que corta em arco|Mana blade that cuts in an arc
magia.magiasfrieren.judradjim|Judradjim|Judradjim
magia.magiasfrieren.judradjim.desc|Relâmpago que salta entre inimigos|Lightning that jumps between enemies
magia.magiasfrieren.vollzanbel|Vollzanbel|Vollzanbel
magia.magiasfrieren.vollzanbel.desc|Jato de fogo dourado que segue a sua mira|Golden fire stream that follows your aim
magia.magiasfrieren.jilwer|Jilwer|Jilwer
magia.magiasfrieren.jilwer.desc|Avanço em alta velocidade|High-speed dash
magia.magiasfrieren.campo_de_flores|Campo de Flores|Field of Flowers
magia.magiasfrieren.campo_de_flores.desc|Faz flores nascerem e cura quem está perto|Grows flowers and heals those nearby
magia.magiasfrieren.zoltraak.1|Zoltraak Denso|Dense Zoltraak
magia.magiasfrieren.zoltraak.2|Zoltraak Pleno|Full Zoltraak
magia.magiasfrieren.torrente_esmeralda|Torrente Esmeralda|Emerald Torrent
magia.magiasfrieren.torrente_esmeralda.desc|Segure: feixe contínuo que esquenta com o tempo|Hold: continuous beam that heats up over time
magia.magiasfrieren.estrelas_cacadoras|Estrelas Caçadoras|Hunting Stars
magia.magiasfrieren.estrelas_cacadoras.desc|Estrelas que perseguem quem está na sua frente|Stars that chase whoever is in front of you
magia.magiasfrieren.geada_crescente|Geada Crescente|Creeping Frost
magia.magiasfrieren.geada_crescente.desc|Cristaliza aos poucos; bata no gelo para estilhaçar|Crystallizes step by step; strike the ice to shatter it
tela.magiasfrieren.custo_energia|%s de energia|%s energy
item.magiasfrieren.pergaminho_ilimitado|Pergaminho: Ilimitado|Scroll: Limitless
item.magiasfrieren.pergaminho_santuario|Pergaminho: Santuário|Scroll: Shrine
item.magiasfrieren.pergaminho_sombras|Pergaminho: Dez Sombras|Scroll: Ten Shadows
item.magiasfrieren.pergaminho.corpo.1|Corpo: leve, dois passos no ar, energia rápida|Body: light, two air steps, fast energy
item.magiasfrieren.pergaminho.corpo.2|Corpo: bote longo, muita vida e regeneração|Body: long leap, high health and regeneration
item.magiasfrieren.pergaminho.corpo.3|Corpo: ágil, investida pela sombra no ar|Body: agile, shadow dash in the air
item.magiasfrieren.pergaminho.corpo.5|Corpo: o mais rápido e mais forte, pulo mais alto|Body: fastest and strongest, highest jump
item.magiasfrieren.pergaminho.uso|Botão direito para despertar esta técnica|Right-click to awaken this technique
entity.magiasfrieren.lobo_de_sombra|Lobo de Sombra|Shadow Wolf
entity.magiasfrieren.ave_do_trovao|Ave do Trovão|Thunder Bird
entity.magiasfrieren.colosso_de_sombra|Colosso de Sombra|Shadow Colossus
gamerule.magiasfrieren.corte_do_mundo_destroi|Corte do Mundo destrói o terreno|World-Cutting Slash destroys terrain
gamerule.magiasfrieren.destruir_blocos|Técnicas destroem blocos|Techniques destroy blocks
mensagem.magiasfrieren.sem_energia|Energia amaldiçoada insuficiente|Not enough cursed energy
mensagem.magiasfrieren.estilo.1|Técnica despertada: Ilimitado|Technique awakened: Limitless
mensagem.magiasfrieren.estilo.2|Técnica despertada: Santuário|Technique awakened: Shrine
mensagem.magiasfrieren.estilo.3|Técnica despertada: Dez Sombras|Technique awakened: Ten Shadows
mensagem.magiasfrieren.estilo.5|Você agora luta como o Itadori|You now fight like Itadori
item.magiasfrieren.pergaminho_itadori|Pergaminho: Itadori|Scroll: Itadori
magia.magiasfrieren.rajada_divergente|Rajada Divergente|Divergent Barrage
magia.magiasfrieren.rajada_divergente.desc|Dez socos, e a energia de todos estoura junta no fim|Ten punches, then all their energy bursts at once
magia.magiasfrieren.chute_manji|Chute Manji|Manji Kick
magia.magiasfrieren.chute_manji.desc|Salta girando e desce o calcanhar, rachando o chão|Leaps spinning and drops the heel, cracking the ground
magia.magiasfrieren.sangue_perfurante|Sangue Perfurante|Piercing Blood
magia.magiasfrieren.sangue_perfurante.desc|Jato de sangue comprimido que atravessa tudo|Compressed blood jet that pierces everything
magia.magiasfrieren.golpe_na_alma|Golpe na Alma|Soul Strike
magia.magiasfrieren.golpe_na_alma.desc|Acerta a alma: pesa conforme a vida do alvo e o enfraquece|Hits the soul: scales with target health and weakens it
magia.magiasfrieren.kokusen_em_sequencia|Kokusen em Sequência|Consecutive Black Flash
magia.magiasfrieren.kokusen_em_sequencia.desc|Quatro Black Flashes seguidos; se o alvo cai, passa ao próximo|Four Black Flashes in a row; moves on if the target falls
item.magiasfrieren.pergaminho_naiara|Pergaminho: Naiara|Scroll: Naiara
item.magiasfrieren.pergaminho.corpo.6|Corpo: flutua, sente o perigo e espalha os golpes|Body: floats, senses danger and spreads out blows
mensagem.magiasfrieren.estilo.6|Técnica despertada: Maré da Lua|Technique awakened: Moon Tide
magia.magiasfrieren.passo_de_fase|Passo de Fase|Phase Step
magia.magiasfrieren.passo_de_fase.desc|Some e reaparece perto; mirando em alguém, sai pelo flanco dele|Vanishes and reappears nearby; aimed at someone, comes out at their flank
magia.magiasfrieren.corrente_guiada|Corrente Guiada|Guided Current
magia.magiasfrieren.corrente_guiada.desc|Por 7 segundos, desvia quem se aproxima e traz o alvo da mira|For 7 seconds, sweeps away attackers and draws in your target
magia.magiasfrieren.lua_plena|Lua Plena|Zenith Moon
magia.magiasfrieren.lua_plena.desc|12 segundos com +50% de força e recarga menor. Se a energia acabar, você enfraquece|12 seconds of +50% power and faster cooldowns. Run out of energy and you weaken
mensagem.magiasfrieren.ciclo|Ciclo da Lua: +%s%%|Moon Cycle: +%s%%
magia.magiasfrieren.onda_de_prata|Onda de Prata|Silver Wave
magia.magiasfrieren.onda_de_prata.desc|Parede de água que cresce e carrega todos à frente|Growing wall of water that carries everyone ahead
magia.magiasfrieren.refluxo|Refluxo|Undertow
magia.magiasfrieren.refluxo.desc|A maré recua, arrasta todos e volta de uma vez para cima|The tide drags everyone in, then bursts upward
magia.magiasfrieren.espelho_dagua|Espelho d'Água|Water Mirror
magia.magiasfrieren.espelho_dagua.desc|Devolve golpes por 5 segundos. Use de novo para estilhaçar: quanto mais segurou, mais forte|Returns hits for 5 seconds. Use again to shatter it: the more it held, the harder it hits
magia.magiasfrieren.eclipse|Eclipse|Eclipse
magia.magiasfrieren.eclipse.desc|Um sol negro se fecha e derrama a coroa num feixe|A black sun closes and pours its corona as a beam
magia.magiasfrieren.queda_da_lua|Queda da Lua|Moonfall
magia.magiasfrieren.queda_da_lua.desc|Uma lua inteira desce sobre a sua mira|A whole moon comes down on your aim
magia.magiasfrieren.mar_de_plenilunio|Mar de Plenilúnio|Full Moon Sea
magia.magiasfrieren.mar_de_plenilunio.desc|Domínio: mar espelhado, a maré sobe e a lua desce|Domain: a mirror sea, the tide rises and the moon descends
mensagem.magiasfrieren.sem_poder|Técnica removida. Use um pergaminho para despertar outra.|Technique removed. Use a scroll to awaken another.
mensagem.magiasfrieren.ja_sem_poder|Você não tem nenhuma técnica despertada|You have no awakened technique
magia.magiasfrieren.azul.1|Azul Guiado|Guided Blue
magia.magiasfrieren.azul.2|Azul Máximo|Maximum Blue
magia.magiasfrieren.vermelho.1|Vermelho Perfurante|Piercing Red
magia.magiasfrieren.vermelho.2|Vermelho Máximo|Maximum Red
magia.magiasfrieren.roxo.1|Vazio Roxo: 150%|Hollow Purple: 150%
magia.magiasfrieren.roxo.2|Vazio Roxo: 200%|Hollow Purple: 200%
magia.magiasfrieren.teletransporte|Teletransporte|Teleport
magia.magiasfrieren.teletransporte.desc|Dobra o espaço; mirando em alguém, aparece nas costas dele|Folds space; aimed at someone, appears behind them
magia.magiasfrieren.punho_do_azul|Punho do Azul|Blue Fist
magia.magiasfrieren.punho_do_azul.desc|O Azul arrasta o alvo até o seu soco|Blue drags the target into your punch
magia.magiasfrieren.vermelho_orbital|Vermelho Orbital|Orbital Red
magia.magiasfrieren.vermelho_orbital.desc|Quatro esferas giram em volta e fazem a curva até os alvos|Four orbs circle you and curve toward targets
magia.magiasfrieren.pressao_do_infinito|Pressão do Infinito|Infinity Pressure
magia.magiasfrieren.pressao_do_infinito.desc|Empurra tudo; contra a parede, esmaga|Pushes everything; against a wall, crushes
magia.magiasfrieren.dominio_relampago|Domínio de 0,2 Segundo|0.2-Second Domain
magia.magiasfrieren.dominio_relampago.desc|Um piscar do Vazio: todos em volta param por 6 segundos|A blink of the Void: everyone around freezes for 6 seconds
magia.magiasfrieren.enxurrada|Enxurrada de Cortes|Slash Barrage
magia.magiasfrieren.enxurrada.desc|Dois segundos de cortes que seguem a sua mira|Two seconds of slashes that follow your aim
magia.magiasfrieren.grade_de_cortes|Grade de Cortes|Slash Lattice
magia.magiasfrieren.grade_de_cortes.desc|Parede de cortes cruzados que avança fatiando tudo|Wall of crossed slashes that advances and slices everything
magia.magiasfrieren.teia_de_cortes|Teia de Cortes|Slash Web
magia.magiasfrieren.teia_de_cortes.desc|Toque no chão: os cortes se espalham à sua volta|Touch the ground: slashes spread around you
magia.magiasfrieren.corte_do_mundo|Corte do Mundo|World-Cutting Slash
magia.magiasfrieren.corte_do_mundo.desc|Divide tudo até o horizonte e abre o chão com um único corte|Splits everything to the horizon in a single slash
mensagem.magiasfrieren.infinito_on|Infinito ligado|Infinity on
mensagem.magiasfrieren.infinito_off|Infinito desligado|Infinity off
mensagem.magiasfrieren.kokusen|KOKUSEN|BLACK FLASH
tela.magiasfrieren.expansao|Expansão de Domínio|Domain Expansion
mensagem.magiasfrieren.dominio|Expansão de Domínio: %s|Domain Expansion: %s
magia.magiasfrieren.azul|Azul|Blue
magia.magiasfrieren.azul.desc|Atrai e esmaga. Segure para guiar e crescer|Pulls and crushes. Hold to guide and grow it
magia.magiasfrieren.vermelho|Vermelho|Red
magia.magiasfrieren.vermelho.desc|Arremessa tudo para longe. Segure para carregar|Hurls everything away. Hold to charge
magia.magiasfrieren.roxo|Vazio Roxo|Hollow Purple
magia.magiasfrieren.roxo.desc|Apaga o que houver no caminho. Segure até 200% para subir e detonar em volta|Erases everything in its path. Hold to 200% to rise and detonate
magia.magiasfrieren.vazio_ilimitado|Vazio Ilimitado|Unlimited Void
magia.magiasfrieren.vazio_ilimitado.desc|Domínio: informação infinita paralisa todos|Domain: infinite information freezes everyone
magia.magiasfrieren.desmantelar|Desmantelar|Dismantle
magia.magiasfrieren.desmantelar.desc|Cortes invisíveis à distância|Invisible slashes from afar
magia.magiasfrieren.clivar|Clivar|Cleave
magia.magiasfrieren.clivar.desc|Corte de toque que se ajusta à vida do alvo|Touch slash that adapts to the target's health
magia.magiasfrieren.fuga|Fuga|Fuga
magia.magiasfrieren.fuga.desc|Arco de fogo: a flecha vira esfera e a esfera vira coluna|Fire bow: the arrow becomes a sphere, the sphere a pillar
magia.magiasfrieren.santuario_malevolente|Santuário Malevolente|Malevolent Shrine
magia.magiasfrieren.santuario_malevolente.desc|Domínio aberto: cortes sem parar na área toda|Open domain: endless slashes over the whole area
magia.magiasfrieren.lobos_de_sombra|Lobos de Sombra|Shadow Wolves
magia.magiasfrieren.lobos_de_sombra.desc|Invoca um lobo claro e um escuro|Summons a white wolf and a black wolf
magia.magiasfrieren.ave_do_trovao|Ave do Trovão|Thunder Bird
magia.magiasfrieren.ave_do_trovao.desc|Invoca uma ave que mergulha com raios|Summons a bird that dives with lightning
magia.magiasfrieren.mergulho_sombrio|Mergulho Sombrio|Shadow Dive
magia.magiasfrieren.mergulho_sombrio.desc|Entra na sombra e sai mais à frente|Enter the shadow and emerge ahead
magia.magiasfrieren.colosso_de_sombra|Colosso de Sombra|Shadow Colossus
magia.magiasfrieren.colosso_de_sombra.desc|Gigante que se adapta aos golpes que recebe|Giant that adapts to the blows it takes
magia.magiasfrieren.jardim_das_sombras|Jardim das Sombras|Shadow Garden
magia.magiasfrieren.jardim_das_sombras.desc|Domínio: o chão vira sombra e os lobos se multiplicam|Domain: the ground becomes shadow and wolves multiply
magia.magiasfrieren.punho_divergente|Punho Divergente|Divergent Fist
magia.magiasfrieren.punho_divergente.desc|O golpe acerta e a energia acerta de novo|The blow lands, then the energy lands again
magia.magiasfrieren.investida|Investida|Rush
magia.magiasfrieren.investida.desc|Avanço com uma sequência de socos|Dash with a flurry of punches'''
l = [x.split('|') for x in T.splitlines()]
for i, n in ((1, 'pt_br'), (2, 'en_us')): json.dump({x[0]: x[i] for x in l}, open(A + n + '.json', 'w'), ensure_ascii=False, indent=1)
def rec(n, pat, key): json.dump(dict(type='minecraft:crafting_shaped', category='equipment', pattern=pat, key={k: v if ':' in v else 'minecraft:' + v for k, v in key.items()}, result=dict(id='magiasfrieren:' + n)), open(D + n + '.json', 'w'), indent=1)
rec('cajado_aprendiz', [' AL', ' SA', 'S  '], dict(A='amethyst_shard', L='lapis_lazuli', S='stick'))
rec('cajado_viajante', [' ID', ' CI', 'E  '], dict(I='iron_ingot', D='diamond', C='magiasfrieren:cajado_aprendiz', E='ender_pearl'))
rec('cajado_estelar', [' GN', ' CG', 'B  '], dict(G='gold_block', N='nether_star', C='magiasfrieren:cajado_viajante', B='blaze_rod'))
rec('pergaminho_ilimitado', ['PLP', 'EDE', 'PLP'], dict(P='paper', L='lapis_block', E='ender_eye', D='diamond'))
rec('pergaminho_santuario', ['PMP', 'RDR', 'PMP'], dict(P='paper', M='magma_block', R='blaze_rod', D='diamond'))
rec('pergaminho_itadori', ['PRP', 'IDI', 'PRP'], dict(P='paper', R='redstone_block', I='iron_block', D='diamond'))
rec('pergaminho_naiara', ['PQP', 'HDH', 'PQP'], dict(P='paper', Q='quartz_block', H='heart_of_the_sea', D='diamond'))
rec('pergaminho_sombras', ['PIP', 'ODO', 'PIP'], dict(P='paper', I='ink_sac', O='obsidian', D='diamond'))
