package br.magias.frieren.client;

/**
 * O corpo de quem tem um poder, parado e em movimento. Só contas, sem nada do jogo, para o visualizador rodar a mesma pose.
 * As passadas foram medidas quadro a quadro numa animação de referência: o membro demora nos extremos e passa num estalo pelo
 * meio. Cada lista tem 16 pontos do ciclo de uma perna, que no ponto 0 está passando por baixo do corpo; a outra é a mesma,
 * meio ciclo depois. Anda, trota e corre se misturam, o quadril vira para onde o corpo vai e o peito continua olhando em frente.
 */
final class Corrida {
	/** Onde cada parte começa: corpo (altura, giro), tronco (x y z pitch yaw roll), cabeça (pitch roll), membros (x y z pitch yaw roll dobra). */
	static final int ALTURA = 0, TORCE = 1, TRONCO = 2, CABECA = 8, BD = 10, BE = 17, PD = 24, PE = 31, TAMANHO = 38;
	/** Perna em graus à frente da vertical. */
	private static final float[] ANDA_P = {-18, 12, 18, 18, 17, 14, 8, 1, -5, -13, -23, -33, -43, -51, -58, -52};
	private static final float[] TROTA_P = {-22, 8, 20, 29, 32, 27, 16, 6, -2, -13, -28, -43, -58, -68, -72, -60};
	private static final float[] CORRE_P = {-40, 18, 36, 43, 42, 33, 12, -24, -56, -80, -90, -94, -96, -95, -92, -78};
	private static final float[] ANDA_J = {74, 34, 8, 4, 5, 8, 10, 8, 6, 5, 6, 8, 14, 28, 48, 68};
	private static final float[] TROTA_J = {82, 56, 24, 10, 8, 12, 18, 18, 12, 8, 6, 8, 14, 24, 40, 64};
	private static final float[] CORRE_J = {98, 52, 16, 8, 8, 14, 20, 14, 8, 8, 8, 10, 16, 26, 44, 74};
	/** Braço do mesmo lado: vai atrás quando a perna chega na frente. */
	private static final float[] ANDA_B = {26, 8, -12, -25, -36, -43, -45, -44, -36, -24, -8, 12, 29, 39, 42, 38};
	private static final float[] TROTA_B = {27, 9, -10, -29, -50, -64, -66, -60, -46, -24, 2, 20, 42, 62, 71, 54};
	private static final float[] CORRE_B = {-28, -56, -70, -78, -77, -66, -38, 14, 68, 82, 88, 90, 90, 80, 54, 14};
	final Mola anda = new Mola(), marcha = new Mola(), ar = new Mola(), tesoura = new Mola(), quadril = new Mola(), rola = new Mola(), arranca = new Mola(), olha = new Mola(), embalo = new Mola(), tras = new Mola();
	private float fase, faseAntes, volta = 1, voltaAntes = 1, antes, tempo, correndo, cai, freada = 99, pouso = 99, forca, peFreio, peSalto;
	private boolean re, noAr;
	private int estilo = 1;

	private static float faixa(float v, float de, float ate) {
		float t = Math.clamp((v - de) / (ate - de), 0f, 1f);
		return t * t * (3 - 2 * t);
	}

	private static float entre(float k, float a, float b) {
		return a + (b - a) * k;
	}

	/** Curva fechada pelos 16 pontos (Catmull-Rom); f vai de 0 a 1 no ciclo. */
	private static float ciclo(float[] k, float f) {
		float x = (f - (float) Math.floor(f)) * 16;
		int i = (int) x;
		float t = x - i, a = k[(i + 15) % 16], b = k[i % 16], c = k[(i + 1) % 16], d = k[(i + 2) % 16];
		return b + 0.5f * t * (c - a + t * (2 * a - 5 * b + 4 * c - d + t * (3 * (b - c) + d - a)));
	}

	/** Mistura das três marchas: 1 anda, 2 trota, 3 corre. */
	private static float marchas(float m, float a, float t, float c) {
		return m < 2 ? entre(Math.max(0, m - 1), a, t) : entre(Math.min(1, m - 2), t, c);
	}

	private static float volta360(float a) {
		return a - 360 * (float) Math.floor((a + 180) / 360);
	}

	/** Um pulo: a perna que estava indo para a frente puxa o salto e a outra empurra o chão. */
	void pular(boolean doAr) {
		// No ar, as pernas já estão abertas: elas voltam sozinhas para a pose de subida, sem trocar de lado
		if (!noAr) {
			peSalto = (fase - (float) Math.floor(fase)) < 0.5f ? 0 : 1;
			tesoura.x = tesoura.antes = 0;
		}
		pouso = 99;
		if (doAr && (estilo == 5 || estilo == 6)) volta = voltaAntes = 0;
	}

	/** Um tick. lado e frente em blocos por tick, a partir do corpo; olhar é quanto a cabeça está virada em relação a ele; giro em graus por tick. */
	void passo(int quem, float lado, float frente, float cima, boolean chao, boolean corre, float olhar, float giro) {
		estilo = quem;
		tempo++;
		float v = (float) Math.sqrt(lado * lado + frente * frente);
		correndo = corre && v > 0.1f ? correndo + 1 : 0;
		// Quem dispara a correr passa meio segundo no trote antes de abrir a passada
		float alvo = corre ? 2 + faixa(correndo, 5, 15) : 1;
		marcha.passo(alvo, 9, 1);
		anda.passo(faixa(v, 0.015f, 0.09f), 13, 1);
		// Direção em que o corpo vai, vista do peito: para trás, as pernas andam ao contrário em vez de dar meia-volta
		olha.passo(Math.clamp(olhar, -60f, 60f), 12, 1);
		if (v > 0.03f) {
			float d = volta360((float) Math.toDegrees(Math.atan2(lado, frente)) - olhar), limite = re ? 80 : 105;
			re = Math.abs(d) > limite;
			quadril.passo((re ? volta360(d + 180) : d) * 0.8f, 11, 0.9f);
		} else {
			quadril.passo(0, 7, 0.9f);
		}
		tras.passo(re && v > 0.03f ? 1 : 0, 9, 1);
		float m = marcha.x, ticks = marchas(m, 15, 12.5f, 10) * Math.clamp(marchas(m, 0.22f, 0.3f, 0.4f) / Math.max(0.05f, v), 0.85f, 1.8f);
		faseAntes = fase;
		fase += (re ? -1 : 1) * (chao ? 1 : 0.1f) * anda.x / ticks;
		// Freada: a última passada vira um passo largo que segura o peso
		if (antes > 0.24f && v < antes * 0.72f && chao && freada > 12) {
			freada = 0;
			peFreio = ciclo(CORRE_P, fase) > ciclo(CORRE_P, fase + 0.5f) ? 0 : 1;
		}
		if (v > 0.15f && v > antes || !chao) freada = Math.max(freada, 13);
		freada++;
		arranca.passo(Math.clamp((v - antes) * 150, -6f, 12f), 8, 0.8f);
		embalo.passo(faixa(v, 0.08f, 0.3f), 10, 1);
		antes = chao || v > antes ? v : antes;
		// Salto: as pernas e os braços trocam de lado no ar conforme a subida vira queda
		if (!chao && !noAr && cima < 0.1f) tesoura.x = tesoura.antes = 0.55f;
		ar.passo(chao ? 0 : 1, chao ? 22 : 17, 1);
		tesoura.passo(chao ? 1 : faixa(-cima, -0.3f, 0.2f), 9, 0.95f);
		if (chao && noAr && cai > 0.22f) {
			pouso = 0;
			forca = Math.clamp(cai / 0.55f, 0.4f, 1.15f);
			fase = faseAntes = peSalto == 0 ? 0.62f : 0.12f;
		}
		cai = chao ? 0 : Math.max(cai * 0.9f, -cima);
		noAr = !chao;
		pouso++;
		rola.passo(Math.clamp(giro * 1.6f, -18f, 18f), 7, 0.8f);
		voltaAntes = volta;
		volta = Math.min(1, volta + (estilo == 6 ? 0.075f : 0.11f));
	}

	/** Peso de um momento: entra em poucos ticks, segura e solta devagar. */
	private static float momento(float t, float entra, float segura, float fim) {
		return t < 0 || t > fim ? 0 : faixa(t, 0, entra) * (1 - faixa(t, segura, fim));
	}

	float[] pose(float pt) {
		float f = faseAntes + (fase - faseAntes) * pt, m = Math.clamp(marcha.em(pt), 1f, 3f), q = Math.clamp(anda.em(pt), 0f, 1f), k = Math.clamp(ar.em(pt), 0f, 1f);
		float s = Math.clamp(tesoura.em(pt), 0f, 1f), e = Math.clamp(embalo.em(pt), 0f, 1f), sopro = (float) Math.sin((tempo + pt) * 0.1f);
		float fr = momento(freada - 1 + pt, 3, 6, 15), po = momento(pouso - 1 + pt, 2, 3.5f, 10) * forca, peso = Math.min(1, po);
		float[] perna = new float[2], dobra = new float[2], braco = new float[2], cot = new float[2], abre = new float[2];
		for (int d = 0; d < 2; d++) {
			float g = f + d * 0.5f, sinal = d == 0 ? 1 : -1;
			// Parado: pés um pouco desencontrados, braços soltos e a respiração
			perna[d] = entre(q, 3 * sinal, marchas(m, ciclo(ANDA_P, g), ciclo(TROTA_P, g), ciclo(CORRE_P, g)));
			dobra[d] = entre(q, 5, Math.max(2, marchas(m, ciclo(ANDA_J, g), ciclo(TROTA_J, g), ciclo(CORRE_J, g))));
			braco[d] = entre(q, -2 * sinal + sopro * 1.5f, marchas(m, ciclo(ANDA_B, g), ciclo(TROTA_B, g), ciclo(CORRE_B, g)));
			cot[d] = entre(q, 7, marchas(m, 12, 24, 20));
			abre[d] = entre(q, 6 + sopro * 1.2f, marchas(m, 9, 18, 12));
			// Freada
			boolean frente = d == (int) peFreio;
			perna[d] = entre(fr, perna[d], frente ? 36 : -52);
			dobra[d] = entre(fr, dobra[d], frente ? 12 : 46);
			braco[d] = entre(fr, braco[d], frente ? -28 : 44);
			abre[d] = entre(fr, abre[d], 24);
			// Salto: tesoura das pernas, braços jogados para cima
			frente = d == (int) peSalto;
			float saiP = frente ? entre(e, 44, 60) : entre(e, -16, -60), caiP = frente ? entre(e, -4, -9) : entre(e, 18, 37);
			float saiB = frente ? entre(e, 24, -42) : entre(e, 58, 122), caiB = frente ? entre(e, 62, 104) : entre(e, 48, -24);
			perna[d] = entre(k, perna[d], entre(s, saiP, caiP));
			dobra[d] = entre(k, dobra[d], entre(s, frente ? entre(e, 62, 16) : 10, 10) + 44 * 4 * s * (1 - s) * (frente ? 0 : 1));
			braco[d] = entre(k, braco[d], entre(s, saiB, caiB));
			cot[d] = entre(k, cot[d], 16);
			abre[d] = entre(k, abre[d], 20 + 12 * s);
			// Pouso: agacha fundo com uma perna esticada atrás, já pronto para disparar
			perna[d] = entre(peso, perna[d], frente ? entre(e, -4, -66) : entre(e, 10, 34));
			dobra[d] = entre(peso, dobra[d], frente ? entre(e, 92, 26) : entre(e, 92, 96));
			braco[d] = entre(peso, braco[d], frente ? entre(e, 24, 34) : entre(e, 24, -48));
			abre[d] = entre(peso, abre[d], 24);
		}
		float[] o = new float[TAMANHO];
		float gira = voltaAntes + (volta - voltaAntes) * pt, chest = olha.em(pt), vira = quadril.em(pt);
		o[TORCE] = 360 * gira * gira * (3 - 2 * gira);
		// Tronco: inclina com a marcha, mais curvado no Sukuna e nas sombras, mais ereto na Naiara
		float jeito = estilo == 2 ? 5 : estilo == 3 ? 4 : estilo == 6 ? -4 : 0;
		float lean = entre(q, sopro * 0.8f, (marchas(m, 5, 22, 43) + jeito * Math.max(0, m - 1) * 0.5f) * entre(tras.em(pt), 1, -0.5f) + arranca.em(pt));
		lean = entre(fr, lean, -19);
		lean = entre(k, lean, entre(s, entre(e, 8, 36), entre(e, 4, -3)));
		lean = entre(peso, lean, entre(e, 30, 56));
		// O ombro vai com o braço e o quadril vai com a perna, um contra o outro
		float torce = -(braco[0] - braco[1]) * 0.5f * marchas(m, 0.38f, 0.4f, 0.36f), bacia = -(perna[0] - perna[1]) * 0.5f * 0.16f;
		float peitoYaw = chest + vira * 0.25f + torce, pernaYaw = chest + vira, rl = rola.em(pt) * q + (float) Math.sin(f * 6.2832f) * 2 * q * (1 - k);
		// Altura: o pé mais baixo encosta no chão, menos no voo entre duas passadas
		float a = fundo(perna[0], dobra[0]), b = fundo(perna[1], dobra[1]), baixo = Math.max(a, b) + 0.5f * (float) Math.exp(-Math.abs(a - b) * 1.2f) - 0.25f * q;
		baixo = Math.max(baixo, entre(Math.max(fr, peso), 10.3f, 0));
		float voo = marchas(m, 0.1f, 2.4f, 3.3f) * q * (1 - fr) * (1 - peso) * (0.5f - 0.5f * (float) Math.cos((f - 0.02f) * 12.5664f));
		float y = entre(k, 24 - Math.min(12, baixo) - voo, 12), z = -lean * 0.02f, g = 0.0174533f;
		// Tronco preso no quadril: inclina no rumo do peito e torce em volta da própria coluna (base de eixos do tronco)
		float rumo = (chest + vira * 0.25f) * g, sl = (float) Math.sin(lean * g), cl = (float) Math.cos(lean * g), st = (float) Math.sin(torce * g), ct = (float) Math.cos(torce * g);
		float sr = (float) Math.sin(rumo), cr = (float) Math.cos(rumo);
		float xx = ct * cr - st * cl * sr, xy = st * sl, xz = -ct * sr - st * cl * cr, yx = sl * sr, yy = cl, yz = sl * cr, zz = -st * sr + ct * cl * cr;
		float nx = -12 * yx + 12 * (float) Math.sin(rl * g), ny = y - 12 * yy, nz = z - 12 * yz;
		o[TRONCO] = nx;
		o[TRONCO + 1] = ny;
		o[TRONCO + 2] = nz;
		o[TRONCO + 3] = (float) Math.toDegrees(Math.atan2(yz, zz));
		o[TRONCO + 4] = (float) Math.toDegrees(Math.asin(Math.clamp(-xz, -1f, 1f)));
		o[TRONCO + 5] = (float) Math.toDegrees(Math.atan2(xy, xx)) + rl;
		o[CABECA] = lean * 0.3f;
		o[CABECA + 1] = rl * 0.5f;
		for (int d = 0; d < 2; d++) {
			float sinal = d == 0 ? 1 : -1, px = -4.9f * sinal, frenteB = (float) Math.sin(braco[d] * g);
			int i = d == 0 ? BD : BE;
			// Ombro preso ao tronco, dois pixels abaixo do pescoço
			o[i] = nx + px * xx + 2 * yx;
			o[i + 1] = ny + px * xy + 2 * yy + px * (float) Math.sin(rl * g);
			o[i + 2] = nz + px * xz + 2 * yz;
			o[i + 3] = -(braco[d] - cot[d] * 0.25f);
			o[i + 4] = peitoYaw * 0.7f + sinal * abre[d] * frenteB;
			o[i + 5] = sinal * abre[d] * (1 - 0.5f * Math.abs(frenteB)) + rl;
			o[i + 6] = cot[d];
			i = d == 0 ? PD : PE;
			float ly = (pernaYaw + bacia) * g, lx = -1.9f * sinal;
			o[i] = lx * (float) Math.cos(ly);
			o[i + 1] = y;
			o[i + 2] = z - lx * (float) Math.sin(ly) + 0.1f;
			o[i + 3] = -(perna[d] + dobra[d] * 0.5f);
			o[i + 4] = pernaYaw;
			o[i + 5] = sinal * entre(q, 3, 1);
			o[i + 6] = dobra[d];
		}
		return o;
	}

	/** Quanto o pé fica abaixo do quadril, em pixels. */
	private static float fundo(float perna, float dobra) {
		return 12 * (float) Math.cos(perna * 0.0174533f) * (float) Math.cos(dobra * 0.00872665f);
	}
}
