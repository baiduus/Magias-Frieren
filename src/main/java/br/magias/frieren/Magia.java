package br.magias.frieren;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.chat.Component;

/** Magias (estilo 0) e técnicas amaldiçoadas. Custos em mana ou energia, tempos em ticks (20 = 1 segundo). */
public enum Magia {
	ZOLTRAAK(0, "zoltraak", 12, 16, 7, "conjurar_feixe", 0xB48CFF),
	SALVA(0, "salva", 32, 80, 12, "conjurar_salva", 0x9C7BFF),
	CORTE(0, "reelseiden", 20, 34, 8, "conjurar_corte", 0xBFE9FF),
	RAIO(0, "judradjim", 36, 90, 14, "conjurar_raio", 0xFFE27A),
	CHAMAS(0, "vollzanbel", 48, 130, 18, "conjurar_chamas", 0xFF7A33),
	PASSO(0, "jilwer", 10, 22, 0, "passo_veloz", 0x8DF5D8),
	FLORES(0, "campo_de_flores", 15, 60, 14, "conjurar_flores", 0xFF9FD0),

	AZUL(1, "azul", 24, 70, 8, "tecnica_azul", 0x3FA0FF),
	VERMELHO(1, "vermelho", 28, 60, 13, "tecnica_vermelho", 0xFF3A3A),
	ROXO(1, "roxo", 80, 260, 46, "tecnica_roxo", 0xA24BFF),
	VAZIO(1, "vazio_ilimitado", 100, 1200, 148, "dominio_vazio", 0x9FC8FF),

	DESMANTELAR(2, "desmantelar", 14, 22, 3, "desmantelar", 0xFF6A5A),
	CLIVAR(2, "clivar", 26, 50, 4, "clivar", 0xFF4030),
	FUGA(2, "fuga", 80, 800, 200, "flecha_de_fogo", 0xFF8A2A),
	SANTUARIO(2, "santuario_malevolente", 100, 1300, 237, "dominio_santuario", 0xD0202A),

	LOBOS(3, "lobos_de_sombra", 25, 80, 16, "invocar_lobos", 0x8FA0C8),
	AVE(3, "ave_do_trovao", 35, 120, 16, "invocar_ave", 0xE8D26A),
	MERGULHO(3, "mergulho_sombrio", 12, 30, 4, "mergulho", 0x5A6AA8),
	COLOSSO(3, "colosso_de_sombra", 90, 900, 36, "invocar_colosso", 0xC8D0E8),
	JARDIM(3, "jardim_das_sombras", 100, 1100, 61, "dominio_jardim", 0x4A5AA0),

	PUNHO(4, "punho_divergente", 14, 26, 5, "punho_divergente", 0x6FB4FF),
	INVESTIDA(4, "investida", 28, 90, 2, "investida", 0x9AD0FF),

	// Novas técnicas entram sempre no fim: a posição na lista fica salva no jogador
	ENXURRADA(2, "enxurrada", 40, 160, 5, "enxurrada", 0xFF5060),
	GRADE(2, "grade_de_cortes", 45, 180, 12, "grade_de_cortes", 0xE8303C),
	TEIA(2, "teia_de_cortes", 42, 170, 11, "teia_de_cortes", 0xC81E2C),
	MUNDO(2, "corte_do_mundo", 95, 700, 52, "corte_do_mundo", 0xFFE4E0),

	RAJADA(5, "rajada_divergente", 24, 70, 3, "rajada_divergente", 0x4F9BFF),
	CHUTE(5, "chute_manji", 20, 60, 3, "chute_manji", 0x7FD0FF),
	PERFURANTE(5, "sangue_perfurante", 34, 110, 16, "sangue_perfurante", 0xE0182C),
	ALMA(5, "golpe_na_alma", 36, 130, 6, "golpe_na_alma", 0x8FF0E0),
	SEQUENCIA(5, "kokusen_em_sequencia", 75, 500, 9, "kokusen_carga", 0xFF2030),

	TELEPORTE(1, "teletransporte", 14, 26, 2, "teletransporte", 0x7FC4FF),
	ATRACAO(1, "punho_do_azul", 24, 60, 2, "punho_do_azul", 0x2F8CFF),
	ORBITAL(1, "vermelho_orbital", 42, 130, 4, "vermelho_orbital", 0xFF5040),
	PRESSAO(1, "pressao_do_infinito", 38, 140, 6, "pressao_do_infinito", 0xCFE8FF),
	RELANCE(1, "dominio_relampago", 80, 700, 10, "dominio_relampago", 0x8FA8FF),

	// Naiara, personagem original do mod: lua e maré
	FASE(6, "passo_de_fase", 12, 26, 1, "passo_de_fase", 0xDDE6FF),
	ONDA(6, "onda_de_prata", 26, 70, 8, "onda_de_prata", 0x6FB8FF),
	REFLUXO(6, "refluxo", 30, 100, 8, "refluxo", 0x4F7CE8),
	ESPELHO(6, "espelho_dagua", 28, 170, 5, "espelho_dagua", 0xA8E8F0),
	CORRENTE(6, "corrente_guiada", 30, 220, 4, "corrente_guiada", 0x7FD8E8),
	PLENA(6, "lua_plena", 20, 500, 8, "lua_plena", 0xFFF0C0),
	ECLIPSE(6, "eclipse", 60, 360, 24, "eclipse", 0xFFB45A),
	QUEDA(6, "queda_da_lua", 95, 700, 38, "queda_da_lua", 0xF4F0DC),
	PLENILUNIO(6, "mar_de_plenilunio", 100, 1200, 80, "dominio_plenilunio", 0xBFD0FF),

	// Magias de mana com carga, duração e perseguição
	TORRENTE(0, "torrente_esmeralda", 18, 90, 12, "conjurar_torrente", 0x3FE08A),
	ESTRELAS(0, "estrelas_cacadoras", 30, 90, 16, "conjurar_estrelas", 0xFFC46B),
	GEADA(0, "geada_crescente", 34, 130, 12, "conjurar_geada", 0x9FE4FF);

	public static final Magia[] TODAS = values();
	public static final int MAGO = 0, ILIMITADO = 1, SANTUARIO_ESTILO = 2, SOMBRAS = 3, CORPO = 4, ITADORI = 5, NAIARA = 6;

	public final int estilo;
	public final String id;
	public final int custo;
	public final int recarga;
	public final int preparo;
	public final String animacao;
	public final int cor;

	Magia(int estilo, String id, int custo, int recarga, int preparo, String animacao, int cor) {
		this.estilo = estilo;
		this.id = id;
		this.custo = custo;
		this.recarga = recarga;
		this.preparo = preparo;
		this.animacao = animacao;
		this.cor = cor;
	}

	public static Magia de(int indice) {
		return TODAS[Math.floorMod(indice, TODAS.length)];
	}

	/** O que aparece na roda de cada estilo. O corpo a corpo serve a todo feiticeiro. */
	public static List<Magia> lista(int estilo) {
		List<Magia> l = new ArrayList<>();
		for (Magia m : TODAS) if (m.estilo == estilo) l.add(m);
		if (estilo > 0) for (Magia m : TODAS) if (m.estilo == CORPO) l.add(m);
		return l;
	}

	public static Magia primeira(int estilo) {
		return lista(estilo).getFirst();
	}

	public boolean dominio() {
		return this == VAZIO || this == SANTUARIO || this == JARDIM || this == PLENILUNIO;
	}

	public Component nome() {
		return Component.translatable("magia.magiasfrieren." + id);
	}

	public Component descricao() {
		return Component.translatable("magia.magiasfrieren." + id + ".desc");
	}

	/** Quanto dura o domínio inteiro, contando a abertura. O tempo do preparo é o da explosão no áudio. */
	public int duracaoDominio() {
		return switch (this) {
			case VAZIO -> 360;
			case SANTUARIO -> 437;
			case PLENILUNIO -> 350;
			default -> 261;
		};
	}

	/** Ticks segurando para chegar à variante 1 ou 2, contados depois do preparo. */
	public int nivelSegurar(int nivel) {
		return switch (this) {
			case AZUL -> nivel == 1 ? 24 : 64;
			case VERMELHO -> nivel == 1 ? 14 : 44;
			case ZOLTRAAK -> nivel == 1 ? 14 : 38;
			default -> nivel == 1 ? 24 : 60;
		};
	}

	/** Depois disso a técnica sai sozinha. */
	public int limiteSegurar() {
		return switch (this) {
			case AZUL -> 180;
			case VERMELHO -> 120;
			case ZOLTRAAK -> 100;
			default -> 160;
		};
	}

	/** Qual variante sai depois de tantos ticks segurando: 0, 1 ou 2. */
	public int variante(int ticks) {
		return ticks >= nivelSegurar(2) ? 2 : ticks >= nivelSegurar(1) ? 1 : 0;
	}

	/** Vazio Roxo: a partir daqui ele sobe e leva a esfera para cima da cabeça. */
	public static final int ROXO_SOBE = 34;

	/** Raio da esfera do Vazio Roxo enquanto cresce, em blocos. */
	public static double raioRoxo(float ticks) {
		return 0.55 + 0.85 * Math.clamp(ticks / 60, 0f, 1f) + 1.7 * Math.clamp((ticks - 60) / 60, 0f, 1f);
	}

	/** Cenas longas: quem conjura fica parado e protegido até o fim do preparo. */
	public boolean cena() {
		return dominio() || this == FUGA;
	}
}
