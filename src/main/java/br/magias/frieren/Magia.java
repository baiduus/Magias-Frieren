package br.magias.frieren;

import net.minecraft.network.chat.Component;

/** As magias da etapa 1. Custos em mana, tempos em ticks (20 = 1 segundo). */
public enum Magia {
	ZOLTRAAK("zoltraak", 12, 16, 7, "conjurar_feixe", 0xB48CFF),
	SALVA("salva", 32, 80, 12, "conjurar_salva", 0x9C7BFF),
	CORTE("reelseiden", 20, 34, 5, "conjurar_corte", 0xBFE9FF),
	RAIO("judradjim", 36, 90, 14, "conjurar_raio", 0xFFE27A),
	CHAMAS("vollzanbel", 48, 130, 18, "conjurar_chamas", 0xFF7A33),
	PASSO("jilwer", 10, 22, 0, "passo_veloz", 0x8DF5D8),
	FLORES("campo_de_flores", 15, 60, 14, "conjurar_flores", 0xFF9FD0);

	public static final Magia[] TODAS = values();

	public final String id;
	public final int custo;
	public final int recarga;
	public final int preparo;
	public final String animacao;
	public final int cor;

	Magia(String id, int custo, int recarga, int preparo, String animacao, int cor) {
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

	public Component nome() {
		return Component.translatable("magia.magiasfrieren." + id);
	}

	public Component descricao() {
		return Component.translatable("magia.magiasfrieren." + id + ".desc");
	}
}
