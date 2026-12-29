package br.magias.frieren.client;

import net.minecraft.world.phys.Vec3;

/**
 * Fogo pintado em camadas chapadas, como em animação desenhada à mão: vermelho por fora, laranja por dentro e
 * fios amarelos que correm pelo corpo da chama. O brilho vai na camada de luz; as cores cheias, por cima de tudo.
 */
final class FogoCel {
	static final int SANGUE = 0xB81A06, LARANJA = 0xFF6410, OURO = 0xFFC832, CLARO = 0xFFF3A6;

	/** Cores de fora para dentro e as duas do brilho. */
	static final int[] FOGO = {SANGUE, LARANJA, OURO, CLARO, 0xFF4A0C, 0xFFA030};
	static final int[] ENERGIA = {0x0C2C9C, 0x2F7BFF, 0x9AD8FF, 0xFFFFFF, 0x1E5CFF, 0x8FD0FF};
	static final int[] VIVO = {0x5C000A, 0xE8122A, 0xFF7A5C, 0xFFFFFF, 0xFF1A1A, 0xFF6A50};
	static final int[] NEGRO = {0xB00418, 0x12000A, 0x05030A, 0xFF2840, 0xE00820, 0xFF3048};
	static final int[] ESPIRITO = {0x0E5A58, 0x35B8AA, 0xA8FFF0, 0xFFFFFF, 0x30D0C0, 0xA0FFF0};
	static final int[] RUBRO = {0x3A0008, 0xB00A1E, 0xF0304A, 0xFFD0D0, 0xC00818, 0xFF4050};

	private FogoCel() {
	}

	private static Vec3 lateral(Pincel p, Vec3 a, Vec3 b) {
		Vec3 l = b.subtract(a).cross(a.lerp(b, 0.5).subtract(p.cam));
		return l.lengthSqr() < 1.0e-9 ? new Vec3(0, 1, 0) : l.normalize();
	}

	/** O desenho troca a cada tick e meio, e não a cada quadro: dá o tempo de desenho animado. */
	static float quadro(float t) {
		return (float) Math.floor(t / 1.5f) * 1.5f;
	}

	/** Uma fita de fogo pelos pontos v, com meia largura w em cada um. */
	static void fita(Pincel p, Vec3[] v, double[] w, float t, int s, float a, boolean cheio) {
		fitaCor(p, v, w, t, s, a, cheio, FOGO);
	}

	static void fitaCor(Pincel p, Vec3[] v, double[] w, float t, int s, float a, boolean cheio, int[] tinta) {
		if (a <= 0.02f) return;
		float q = quadro(t);
		// Lateral por ponto, dividida entre os dois trechos vizinhos: sem ela as emendas abrem frestas
		Vec3[] l = new Vec3[v.length];
		for (int i = 0; i < v.length; i++) {
			l[i] = lateral(p, v[Math.max(0, i - 1)], v[Math.min(v.length - 1, i + 1)]);
			if (i > 0 && l[i].dot(l[i - 1]) < 0) l[i] = l[i].scale(-1);
		}
		if (!cheio) {
			halo(p, v, l, w, 3.4, tinta[4], a * 0.42f);
			halo(p, v, l, w, 1.5, tinta[5], a * 0.5f);
			return;
		}
		for (int k = 0; k < 6; k++) {
			for (int i = 1; i < v.length; i++) {
				double l0 = w[i - 1], l1 = w[i];
				if (l0 + l1 < 0.002) continue;
				double g0 = (i - 1) * 0.9 - q * 0.75 + s * 1.7, g1 = i * 0.9 - q * 0.75 + s * 1.7;
				double o0 = 0, o1 = 0, e0 = 1, e1 = 1;
				int cor = tinta[0];
				switch (k) {
					case 0 -> { }
					case 1 -> {
						o0 = Math.sin(g0) * 0.2;
						o1 = Math.sin(g1) * 0.2;
						e0 = e1 = 0.72;
						cor = tinta[1];
					}
					case 2, 3 -> {
						// Fios que serpenteiam, somem e voltam
						double f = k == 2 ? 0 : 2.6;
						o0 = Math.sin(g0 * 0.8 + f) * 0.52;
						o1 = Math.sin(g1 * 0.8 + f) * 0.52;
						e0 = 0.2 * Math.max(0, Math.sin(g0 * 0.55 + f * 2) + 0.45);
						e1 = 0.2 * Math.max(0, Math.sin(g1 * 0.55 + f * 2) + 0.45);
						cor = k == 2 ? tinta[2] : tinta[3];
					}
					default -> {
						// Contorno claro, só em alguns trechos
						double lado = k == 4 ? 0.93 : -0.93;
						o0 = o1 = lado;
						e0 = 0.09 * Math.max(0, Math.sin(g0 * 0.7 + k * 3) + 0.6);
						e1 = 0.09 * Math.max(0, Math.sin(g1 * 0.7 + k * 3) + 0.6);
						cor = tinta[2];
					}
				}
				int c = Pincel.cor(cor, a);
				p.quad(v[i - 1].add(l[i - 1].scale(l0 * (o0 - e0))), c, v[i].add(l[i].scale(l1 * (o1 - e1))), c, v[i].add(l[i].scale(l1 * (o1 + e1))), c, v[i - 1].add(l[i - 1].scale(l0 * (o0 + e0))), c);
			}
		}
	}

	private static void halo(Pincel p, Vec3[] v, Vec3[] l, double[] w, double k, int cor, float a) {
		int c = Pincel.cor(cor, a), z = Pincel.cor(cor, 0);
		for (int i = 1; i < v.length; i++) {
			if (w[i - 1] + w[i] < 0.002) continue;
			for (int s = -1; s <= 1; s += 2) p.quad(v[i - 1], c, v[i], c, v[i].add(l[i].scale(s * k * w[i])), z, v[i - 1].add(l[i - 1].scale(s * k * w[i - 1])), z);
		}
	}

	/** Bola de fogo: placas laranja girando sobre um miolo claro, como na cena das palmas. */
	static void bola(Pincel p, Vec3 c, double r, float t, float a, boolean cheio) {
		if (a <= 0.02f || r <= 0.01) return;
		if (!cheio) {
			p.brilho(c, r * 3.6, 0xFF5A14, a * 0.6f);
			p.brilho(c, r * 1.7, 0xFFC860, a * 0.8f);
			return;
		}
		Vec3 para = p.cam.subtract(c).normalize();
		Vec3[] b = Pincel.base(para);
		float q = quadro(t);
		int[] cores = {SANGUE, LARANJA, OURO, CLARO};
		double[] raio = {1.08, 1, 0.82, 0.5};
		int n = 18;
		for (int k = 0; k < 4; k++) {
			int cor = Pincel.cor(cores[k], a);
			Vec3 o = c.add(para.scale(k * 0.004));
			for (int i = 0; i < n; i++) {
				Vec3[] m = new Vec3[2];
				for (int j = 0; j < 2; j++) {
					double g = (i + j) % n * Math.TAU / n, e = r * raio[k] * (1 + (0.05 + k * 0.05) * Math.sin(g * 3 + q * 0.7 + k * 2) + 0.05 * Math.sin(g * 5 - q * 0.9));
					m[j] = o.add(b[0].scale(Math.cos(g) * e)).add(b[1].scale(Math.sin(g) * e));
				}
				p.quad(o, cor, m[0], cor, m[1], cor, o, cor);
			}
		}
		for (int i = 0; i < 9; i++) {
			double g = i * 2.4 + q * 0.22, e = r * (0.45 + 0.4 * Math.abs(Math.sin(i * 1.7)));
			Vec3 m = c.add(para.scale(0.02)).add(b[0].scale(Math.cos(g) * e)).add(b[1].scale(Math.sin(g) * e)), d = b[0].scale(-Math.sin(g)).add(b[1].scale(Math.cos(g)));
			p.barra(m.subtract(d.scale(r * 0.2)), m.add(d.scale(r * 0.2)), r * 0.09, r * 0.02, i % 3 == 0 ? CLARO : LARANJA, a, a);
		}
	}

	/** Uma língua de fogo que nasce na base e lambe o ar na direção dada. */
	static void lingua(Pincel p, Vec3 base, Vec3 dir, double comp, double larg, float t, int s, float a, boolean cheio) {
		linguaCor(p, base, dir, comp, larg, t, s, a, cheio, FOGO);
	}

	static void linguaCor(Pincel p, Vec3 base, Vec3 dir, double comp, double larg, float t, int s, float a, boolean cheio, int[] tinta) {
		if (a <= 0.02f || comp <= 0.02) return;
		int n = 7;
		float q = quadro(t);
		Vec3[] b = Pincel.base(dir), v = new Vec3[n + 1];
		double[] w = new double[n + 1];
		double vivo = comp * (0.82 + 0.18 * Math.sin(q * 0.9 + s * 2.1));
		for (int i = 0; i <= n; i++) {
			double f = (double) i / n;
			v[i] = Fogo.espinha(base, dir, b, vivo, larg * 2.2, q, s, f);
			w[i] = i == n ? 0 : larg * Fogo.perfil(f) * (1 + 0.32 * Math.sin(f * 11 - q * 1.1 + s));
		}
		fitaCor(p, v, w, t, s, a, cheio, tinta);
	}

	/** Ponta da flecha: um bico agudo com duas asas de fogo jogadas para trás. */
	static void ponta(Pincel p, Vec3 m, Vec3 dir, Vec3 lado, double esc, float t, float a, boolean cheio) {
		if (a <= 0.02f || esc <= 0.02) return;
		Vec3 cima = lado.cross(dir).normalize();
		float q = quadro(t);
		Vec3 bico = m.add(dir.scale(esc * (1.15 + 0.05 * Math.sin(q * 1.3))));
		for (int k = 1; k >= 0; k--) {
			Vec3 abre = k == 0 ? cima : lado;
			double alt = esc * (k == 0 ? 0.66 : 0.34);
			for (int s = -1; s <= 1; s += 2) {
				Vec3 asa = m.add(abre.scale(s * alt)).subtract(dir.scale(esc * 0.2));
				for (int i = 0; i < 8; i++) {
					double h = (i + 0.6) / 8;
					lingua(p, bico.lerp(asa, h), abre.scale(s * (0.35 + h * 0.75)).subtract(dir.scale(1.05 - h * 0.35)).normalize(), esc * (0.4 + 0.62 * h), esc * (0.07 + 0.05 * h), t, i * 5 + s + k * 40, a, cheio);
				}
				if (!cheio) continue;
				int[] cores = {SANGUE, LARANJA, OURO, CLARO};
				for (int c = 0; c < 4; c++) {
					double e = 1 - c * 0.24, vibra = 1 + 0.06 * Math.sin(q * 1.7 + c * 2);
					Vec3 fundo = m.add(dir.scale(esc * (0.1 + c * 0.13)));
					int z = Pincel.cor(cores[c], a);
					p.quad(bico.subtract(dir.scale(esc * c * 0.03)), z, fundo.add(abre.scale(s * alt * e * vibra)).subtract(dir.scale(esc * 0.24 * e)), z, fundo, z, bico.subtract(dir.scale(esc * c * 0.03)), z);
				}
			}
		}
		if (!cheio) {
			p.brilho(m.add(dir.scale(esc * 0.5)), esc * 1.5, 0xFF5A14, a * 0.55f);
			p.brilho(bico, esc * 0.34, 0xFFE9A0, a * 0.8f);
		}
	}
}
