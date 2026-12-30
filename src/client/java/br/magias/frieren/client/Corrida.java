package br.magias.frieren.client;

/**
 * Como cada feiticeiro corre e salta. Só contas, sem nada do jogo, para o visualizador rodar a mesma pose.
 * A passada vem de oito poses-chave por ciclo (apoio, peso, empurrão, saída, recolhe, passa, joelho alto, alcança), ligadas
 * por uma curva contínua; a outra perna é a mesma, meio ciclo depois. 1 e 5 são velocistas, 2 salta como um predador,
 * 3 corre rente ao chão com os braços para trás e 6 desliza em passadas longas.
 */
final class Corrida {
	static final int ALTURA = 0, TORCE = 1, INCLINA = 2, ROLA = 3, TRONCO = 4, BD = 5, BE = 9, PD = 13, PE = 16;
	/** Coxa em graus à frente da vertical e joelho dobrado, nas oito poses. */
	private static final float[] VELOZ_COXA = {34, 10, -17, -34, -20, 16, 60, 60}, VELOZ_JOELHO = {16, 34, 16, 12, 76, 122, 106, 48};
	private static final float[] FERA_COXA = {48, 20, -18, -44, -36, 6, 66, 78}, FERA_JOELHO = {28, 58, 30, 10, 54, 116, 118, 66};
	private static final float[] RENTE_COXA = {40, 16, -10, -26, -14, 20, 58, 60}, RENTE_JOELHO = {38, 56, 38, 24, 74, 112, 98, 58};
	private static final float[] LEVE_COXA = {38, 18, -8, -30, -38, -16, 26, 50}, LEVE_JOELHO = {8, 24, 12, 5, 26, 60, 62, 28};
	/** Braço em graus à frente, medido pelo apoio da perna do mesmo lado, e o cotovelo. */
	private static final float[] VELOZ_BRACO = {-50, -36, -4, 32, 58, 48, 14, -26}, VELOZ_COTOVELO = {76, 70, 66, 88, 108, 100, 80, 74};
	private static final float[] LEVE_BRACO = {-34, -30, -12, 14, 32, 34, 14, -14}, LEVE_COTOVELO = {14, 18, 24, 32, 38, 34, 24, 16};
	final Mola correr = new Mola(), ar = new Mola(), sobe = new Mola(), empurra = new Mola(), rola = new Mola(), braco = new Mola(), arranca = new Mola();
	private float fase, faseAntes, volta = 1, voltaAntes = 1, antes;
	private int estilo = 1;

	private static float faixa(float v, float de, float ate) {
		float t = Math.clamp((v - de) / (ate - de), 0f, 1f);
		return t * t * (3 - 2 * t);
	}

	/** Curva fechada pelas oito poses (Catmull-Rom); f vai de 0 a 1 no ciclo. */
	private static float ciclo(float[] k, float f) {
		float x = (f - (float) Math.floor(f)) * 8;
		int i = (int) x;
		float t = x - i, a = k[(i + 7) % 8], b = k[i % 8], c = k[(i + 1) % 8], d = k[(i + 2) % 8];
		return b + 0.5f * t * (c - a + t * (2 * a - 5 * b + 4 * c - d + t * (3 * (b - c) + d - a)));
	}

	/** Valor do estilo atual: velocista, fera, rente ao chão, leve. */
	private float v(float veloz, float fera, float rente, float leve) {
		return estilo == 2 ? fera : estilo == 3 ? rente : estilo == 6 ? leve : veloz;
	}

	void pular(boolean noAr) {
		empurra.empurrar(noAr ? -260 : -170);
		braco.empurrar(noAr ? 420 : 240);
		if (noAr && (estilo == 5 || estilo == 6)) volta = voltaAntes = 0;
	}

	/** Velocidades em blocos por tick; giro em graus por tick. */
	void passo(int quem, float frente, float cima, boolean chao, float giro) {
		estilo = quem;
		faseAntes = fase;
		// Blocos por ciclo: quanto maior a velocidade, mais longa a passada, para as pernas não virarem hélice
		float passada = v(3.3f, 3.9f, 2.6f, 4.6f) + Math.max(0, frente - 0.3f) * v(2.2f, 3, 1.4f, 3);
		fase += Math.min(0.2f, Math.max(0.02f, frente) / passada) * (chao ? 1 : 0.35f);
		correr.passo(faixa(frente, 0.1f, 0.3f), 9, 0.9f);
		ar.passo(chao ? 0 : 1, chao ? 15 : 11, 0.8f);
		sobe.passo(Math.clamp(cima * 1.8f, -1f, 1f), 8, 0.8f);
		empurra.passo(0, 9, 0.5f);
		rola.passo(Math.clamp(giro * 2.2f, -22f, 22f), 7, 0.7f);
		braco.passo(0, 7, 0.4f);
		// Na arrancada o corpo cai para a frente; na freada, joga o peso para trás
		arranca.passo(Math.clamp((frente - antes) * 260, -20f, 16f), 7, 0.75f);
		antes = frente;
		voltaAntes = volta;
		volta = Math.min(1, volta + (estilo == 6 ? 0.075f : 0.11f));
	}

	private static float entre(float k, float a, float b) {
		return a + (b - a) * k;
	}

	private float coxa(float f) {
		return ciclo(estilo == 2 ? FERA_COXA : estilo == 3 ? RENTE_COXA : estilo == 6 ? LEVE_COXA : VELOZ_COXA, f);
	}

	private float joelho(float f) {
		return Math.max(2, ciclo(estilo == 2 ? FERA_JOELHO : estilo == 3 ? RENTE_JOELHO : estilo == 6 ? LEVE_JOELHO : VELOZ_JOELHO, f));
	}

	/** Ângulos em graus: corpo, tronco, braços (pitch, yaw, roll, cotovelo) e pernas (pitch, roll, joelho). */
	float[] pose(float pt) {
		float f = faseAntes + (fase - faseAntes) * pt, s = (float) Math.sin(f * 6.2832f), c = (float) Math.cos(f * 6.2832f);
		// O corpo afunda logo depois do apoio e fica mais alto quando os dois pés saem do chão
		float onda = -(float) Math.cos((f - 0.1f) * 12.5664f);
		float q = Math.clamp(correr.em(pt), 0f, 1.1f), k = Math.clamp(ar.em(pt), 0f, 1f), up = sobe.em(pt), tranco = empurra.em(pt), solto = braco.em(pt);
		float[] o = new float[19];
		float lean = entre(k, v(22, 38, 46, 11) * q + arranca.em(pt), (estilo == 1 ? 8 : v(8, 24, 38, 2)) - up * v(12, 10, 14, 16)) + tranco * 0.35f;
		float gira = voltaAntes + (volta - voltaAntes) * pt;
		o[ALTURA] = (1 - k) * q * (v(1.4f, 2.1f, 0.6f, 1.9f) * onda - v(0.5f, 2.2f, 2.6f, 0));
		o[TORCE] = 360 * gira * gira * (3 - 2 * gira) - (1 - k) * q * c * v(12, 9, 4, 8);
		o[INCLINA] = lean;
		o[ROLA] = rola.em(pt) + (1 - k) * q * s * v(2.2f, 3.4f, 1.2f, 3);
		o[TRONCO] = (v(7, 15, 9, -4) - onda * v(2, 7, 1.5f, 3)) * q * (1 - k) + tranco * 0.5f + k * (estilo == 1 ? -4 : v(-6, 10, 8, -12)) * Math.max(0, up);
		// Pernas: as poses são medidas na vertical, então a inclinação do corpo é descontada
		for (int d = 0; d < 2; d++) {
			int i = d == 0 ? PD : PE;
			float g = f + d * 0.5f, m = d == 0 ? 1 : -1;
			float chaoCoxa = -((coxa(g) + v(9, 12, 12, 5)) * q + (1 - q) * 4) - lean * 0.92f, chaoJoelho = joelho(g) * q + 6 * (1 - q), arCoxa, arJoelho;
			if (d == 0) {
				arCoxa = estilo == 1 ? -44 + up * 8 : v(-80, -66, -52, -58) - lean * 0.3f + up * 10;
				arJoelho = estilo == 1 ? 66 : v(96, 98, 86, 92) - Math.max(0, -up) * 34;
			} else {
				arCoxa = estilo == 1 ? 14 - Math.max(0, -up) * 16 : v(26, 20, 24, 30) - lean * 0.2f - Math.max(0, -up) * 22;
				arJoelho = estilo == 1 ? 20 : v(42, 50, 32, 14);
			}
			o[i] = entre(k, chaoCoxa, arCoxa);
			o[i + 1] = m * v(1.5f, 6, 3, 1);
			o[i + 2] = entre(k, chaoJoelho, arJoelho);
		}
		// Braços: sempre contra a perna do mesmo lado, com um atraso pequeno que solta o ombro
		for (int d = 0; d < 2; d++) {
			int i = d == 0 ? BD : BE;
			float m = d == 0 ? 1 : -1, g = f + d * 0.5f - 0.03f;
			switch (estilo) {
				case 2 -> {
					float b = ciclo(VELOZ_BRACO, g);
					o[i] = entre(k, 46 * q - b * 0.42f * q, 26 - up * 30) + solto * 0.5f;
					o[i + 2] = m * (entre(k, 24 * q + 4 - onda * 6 * q, 58 + up * 12) + Math.abs(solto) * 0.3f);
					o[i + 3] = entre(k, 30 + b * 0.2f * q, 34);
				}
				case 3 -> {
					// Braços entregues ao vento: só um balanço curto, que vem do ombro
					o[i] = entre(k, (54 + lean * 0.12f) * q - ciclo(VELOZ_BRACO, g) * 0.1f * q, 50 - up * 18) + solto * 0.3f;
					o[i + 2] = m * entre(k, 11 * q + 3 + onda * 2 * q, 16);
					o[i + 3] = 10 + 4 * q * s * m;
				}
				case 6 -> {
					// Abertos e compridos, como quem rema no ar
					o[i] = entre(k, 10 * q - ciclo(LEVE_BRACO, g) * q, 12 - up * 34) + solto * 0.45f;
					o[i + 2] = m * (entre(k, 30 * q + 5 + onda * 4 * q, 70 + up * 24) + Math.abs(solto) * 0.2f);
					o[i + 3] = entre(k, ciclo(LEVE_COTOVELO, g) * q + 6, 16);
				}
				default -> {
					float b = ciclo(VELOZ_BRACO, g), frente = Math.max(0, b) / 58;
					float arB = estilo == 1 ? -6 - up * 18 : d == 0 ? -128 + 40 * Math.max(0, -up) : 38 - up * 20;
					o[i] = entre(k, -b * q - lean * 0.25f, arB) + solto * 0.38f;
					// A mão da frente fecha para o meio do peito
					o[i + 1] = -m * 16 * frente * q * (1 - k);
					o[i + 2] = m * (entre(k, 8 - 3 * frente, (estilo == 1 ? 34 : 26) + Math.max(0, -up) * 20) + Math.abs(solto) * 0.15f);
					o[i + 3] = entre(k, ciclo(VELOZ_COTOVELO, g) * q + 8 * (1 - q), estilo == 1 ? 24 : 38);
				}
			}
		}
		return o;
	}
}
