## Instalação

Minecraft 26.4.1, Fabric Loader 0.20.1 ou mais novo. Na pasta `mods`: este `.jar`, a [Fabric API](https://modrinth.com/mod/fabric-api) para 26.4.1 e a [Player Animation Library](https://modrinth.com/mod/player-animation-library) 1.3.1. Para jogar com amigos, todos e o servidor precisam dos três.

## Magia (aba "Magias da Jornada")

| Ação | Tecla |
|---|---|
| Conjurar | Botão direito com o cajado |
| Roda de magias | Segurar **R**, apontar e soltar |
| Escudo | Segurar **V** |
| Voar / pousar | **G** (Ctrl acelera, Espaço sobe, Shift desce) |

Zoltraak, Salva de Zoltraak, Reelseiden, Judradjim, Vollzanbel, Jilwer e Campo de Flores.

## Jujutsu (aba "Energia Amaldiçoada")

Use um pergaminho com o botão direito para despertar a técnica. Depois, **sem cajado na mão**:

| Ação | Tecla |
|---|---|
| Usar técnica | **X**, ou botão direito de mão vazia |
| Roda de técnicas | Segurar **Z**, apontar e soltar |
| Guarda | Segurar **C** |
| Infinito (só Ilimitado) | **C** liga e desliga |
| Voar (só Ilimitado) | **G** |
| Combo de socos | Botão esquerdo de mão vazia, com chance de Kokusen |

- **Ilimitado:** Azul, Vermelho, Vazio Roxo e o domínio Vazio Ilimitado
- **Santuário:** Desmantelar, Clivar, Fuga e o domínio Santuário Malevolente
- **Dez Sombras:** Lobos, Ave do Trovão, Mergulho, Colosso e o domínio Jardim das Sombras
- **Todos:** Punho Divergente e Investida

**Segurar os ataques do Ilimitado:** mantenha a tecla da técnica (X ou botão direito) apertada. A barra sob a mira mostra a variante, e o ataque sai quando você solta.

| Técnica | Toque | Variante 1 | Variante 2 |
|---|---|---|---|
| Azul | atrai num ponto fixo | Azul Guiado (1,2 s): segue a mira | Azul Máximo (3,2 s): ao soltar, atravessa o campo |
| Vermelho | um disparo | Perfurante (0,7 s): explosões em sequência | Máximo (2,2 s): onda em volta e disparo gigante |
| Vazio Roxo | esfera normal | 150% (1,2 s) | 200% (3 s): ele sobe, ergue a esfera acima da cabeça e, ao soltar, ela explode em volta (20 blocos) |

**Santuário:** Desmantelar, Clivar, Enxurrada de Cortes, Grade de Cortes, Teia de Cortes, Corte do Mundo, Fuga e a expansão.

**Corte do Mundo:** 112 blocos de alcance. O leque fatia tudo na altura da mira, um abismo se abre por baixo e, um segundo depois, o caminho explode de perto para longe.

**Cenas longas:** nas expansões e no Fuga você fica parado e protegido até o golpe sair. **Shift** pula a câmera de cinema, sem cancelar a técnica.

| Cena | Abre em | Dura |
|---|---|---|
| Vazio Ilimitado | 7,4 s | 18 s |
| Santuário Malevolente | 11,8 s | 22 s |
| Jardim das Sombras | 3 s | 13 s |
| Fuga | dispara em 10 s | coluna por mais 15 s |

## Trocar os sons

As trilhas `dominio.santuario`, `dominio.vazio`, `dominio.jardim`, `fuga.carga`, `fuga.solta`, `fuga.fim` e `corte.fio` podem ser trocadas por um pacote seu com o espaço de nomes `magiasfrieren_pessoal`. Se ele existir, toca no lugar.

## Comandos

- `/magias tirarpoder` remove a técnica de jujutsu atual, sem mexer no nível
- `/magias nivel 25` sobe o nível, para testar rápido
- `/gamerule magiasfrieren:corte_do_mundo_destroi false` impede o Corte do Mundo de abrir o terreno (vem ligado; nunca toca em baús, outros blocos com itens ou bedrock)
- `/gamerule magiasfrieren:destruir_blocos true` faz técnicas fortes quebrarem blocos (vem desligado para proteger construções)

Mod de fã, sem ligação com os autores de Frieren ou Jujutsu Kaisen.
