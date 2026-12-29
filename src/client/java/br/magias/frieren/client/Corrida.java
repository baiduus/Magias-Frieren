package br.magias.frieren.client;

/**
 * Como cada feiticeiro corre e salta. Só contas, sem nada do jogo, para o visualizador rodar a mesma pose.
 * 1 = Gojo, corre como o Itadori e salta do jeito dele; 2 = Sukuna, curvado como um predador; 3 = Megumi, baixo e com os braços para trás;
 * 5 = Itadori, um velocista.
 */
final class Corrida {
	static final int ALTURA = 0, TORCE = 1, INCLINA = 2, ROLA = 3, TRONCO = 4, BD = 5, BE = 9, PD = 13, PE = 16;
	final Mola correr = new Mola(), ar = new Mola(), sobe = new Mola(), empurra = new Mola(), rola = new Mola(), braco = new Mola();
	private float fase, faseAntes, volta = 1, voltaAntes = 1;
	private int estilo = 1;

	private static float faixa(float v, float de, float ate) {
		float t = Math.clamp((v - de) / (ate - de), 0f, 1f);
		return t * t * (3 - 2 * t);
	}

	/** Valor do estilo atual, na ordem Gojo, Sukuna, Megumi, Itadori. */
	private float v(float gojo, float sukuna, float megumi, float itadori) {
		return estilo == 2 ? sukuna : estilo == 3 ? megumi : estilo == 5 ? itadori : gojo;
	}

	/** Como v(), mas no chão o Gojo usa a corrida do Itadori. */
	private float corre(float sukuna, float megumi, float itadori) {
		return v(itadori, sukuna, megumi, itadori);
	}

	void pular(boolean noAr) {
		empurra.empurrar(noAr ? -260 : -170);
		braco.empurrar(noAr ? 420 : 240);
		if (noAr && estilo == 5) volta = voltaAntes = 0;
	}

	/** Velocidades em blocos por tick; giro em graus por tick. */
	void passo(int quem, float frente, float cima, boolean chao, float giro) {
		estilo = quem;
		faseAntes = fase;
		fase += Math.min(1.25f, Math.max(0.12f, frente) * 6.2832f / corre(3.7f, 2.9f, 3.9f));
		correr.passo(faixa(frente, 0.1f, 0.3f), 9, 0.9f);
		ar.passo(chao ? 0 : 1, chao ? 15 : 11, 0.8f);
		sobe.passo(Math.clamp(cima * 1.8f, -1f, 1f), 8, 0.8f);
		empurra.passo(0, 9, 0.5f);
		rola.passo(Math.clamp(giro * 2.2f, -22f, 22f), 7, 0.7f);
		braco.passo(0, 7, 0.4f);
		voltaAntes = volta;
		volta = Math.min(1, volta + 0.11f);
	}

	private static float entre(float k, float a, float b) {
		return a + (b - a) * k;
	}

	/** Ângulos em graus: corpo, tronco, braços (pitch, yaw, roll, cotovelo) e pernas (pitch, roll, joelho). */
	float[] pose(float pt) {
		float f = faseAntes + (fase - faseAntes) * pt, s = (float) Math.sin(f), c = (float) Math.cos(f);
		float q = correr.em(pt), k = Math.clamp(ar.em(pt), 0f, 1f), up = sobe.em(pt), tranco = empurra.em(pt), solto = braco.em(pt);
		float[] o = new float[19];
		float lean = entre(k, corre(36, 46, 20) * q, v(8, 24, 38, 8) - up * v(6, 10, 14, 12)) + tranco * 0.35f;
		float gira = voltaAntes + (volta - voltaAntes) * pt;
		o[ALTURA] = (1 - k) * q * corre(1.3f, 0.7f, 1.5f) * (float) Math.cos(f * 2);
		o[TORCE] = 360 * gira * gira * (3 - 2 * gira) + (1 - k) * q * s * corre(6, 3, 11);
		o[INCLINA] = lean;
		o[ROLA] = rola.em(pt) + (1 - k) * q * c * corre(3, 1.5f, 2);
		o[TRONCO] = corre(14, 10, 6) * q * (1 - k) + tranco * 0.5f + k * v(-4, 10, 8, -6) * Math.max(0, up);
		// Pernas: a coxa vai e volta, e o joelho dobra enquanto a perna vem para a frente
		float amp = corre(56, 48, 64) * q, meio = -lean * 0.72f - corre(10, 8, 12) * q, dobra = corre(88, 82, 104) * q, base = corre(20, 24, 12) * q;
		o[PD] = entre(k, meio - amp * s, v(-34, -66, -52, -80) - lean * 0.3f + up * 10);
		o[PD + 1] = v(2, 6, 3, 3);
		o[PD + 2] = entre(k, base + dobra * Math.max(0, c), v(58, 98, 86, 96) - Math.max(0, -up) * 34);
		o[PE] = entre(k, meio + amp * s, v(10, 20, 24, 26) - lean * 0.2f - Math.max(0, -up) * 22);
		o[PE + 1] = -v(2, 6, 3, 3);
		o[PE + 2] = entre(k, base + dobra * Math.max(0, -c), v(16, 50, 32, 42));
		if (estilo == 1 && k > 0) {
			// No ar, o Gojo solta o corpo: um joelho sobe e a outra perna fica pendurada
			o[PD] = entre(k, meio - amp * s, -44 + up * 8);
			o[PD + 2] = entre(k, base + dobra * Math.max(0, c), 66);
			o[PE] = entre(k, meio + amp * s, 14 - Math.max(0, -up) * 16);
			o[PE + 2] = entre(k, base + dobra * Math.max(0, -c), 20);
		}
		// Braços
		for (int d = 0; d < 2; d++) {
			int i = d == 0 ? BD : BE;
			float m = d == 0 ? 1 : -1, g = s * m;
			switch (estilo) {
				case 2 -> {
					o[i] = entre(k, 50 + g * 12, 26 - up * 30) + solto * 0.5f;
					o[i + 2] = m * (entre(k, 20 + 5 * Math.abs(c), 58 + up * 12) + Math.abs(solto) * 0.3f);
					o[i + 3] = entre(k, 26, 34);
				}
				case 3 -> {
					o[i] = entre(k, 42 + g * 5, 50 - up * 18) + solto * 0.3f;
					o[i + 2] = m * entre(k, 9, 16);
					o[i + 3] = 9;
				}
				case 5 -> {
					o[i] = entre(k, 62 * g * q - 6, d == 0 ? -128 + 40 * Math.max(0, -up) : 38 - up * 20) + solto * 0.4f;
					o[i + 2] = m * entre(k, 7, 26 + Math.max(0, -up) * 26);
					o[i + 3] = entre(k, 88 - 14 * g, 38);
				}
				default -> {
					// No chão, os braços do Itadori; no ar, abertos de leve
					o[i] = entre(k, 62 * g * q - 6, -6 - up * 18) + solto * 0.35f;
					o[i + 2] = m * (entre(k, 7, 34 + Math.max(0, -up) * 16) + Math.abs(solto) * 0.2f);
					o[i + 3] = entre(k, 88 - 14 * g, 24);
				}
			}
		}
		return o;
	}
}
