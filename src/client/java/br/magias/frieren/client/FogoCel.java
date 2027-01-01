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

	static final int[] CARVAO = {0x060303, 0x140907, 0x2A110A, 0x8A2A0C, 0x3A1206, 0x5A2008};
	static final int[] VINHO = {0x14000A, 0x4A0410, 0xA80C1E, 0xF0485A, 0x8A0414, 0xC81828};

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
		if (tinta != FOGO && a < 0.75f) {
			// A chama que acaba se solta da base e vai afinando até a ponta, em vez de ficar transparente
			double resta = a / 0.75;
			double[] fina = new double[w.length];
			for (int i = 0; i < w.length; i++) fina[i] = w[i] * (0.45 + 0.55 * resta) * Math.clamp(((double) i / (w.length - 1) - (1 - resta) * 1.1) / 0.25 + 1, 0, 1);
			w = fina;
			a = (float) Math.min(1, resta * 2.5);
		}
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
		// Perto do rosto ela se apaga: um golpe colado na câmera não pode tampar a tela
		if (tinta != FOGO) a *= (float) Math.clamp((p.cam.distanceTo(base.add(dir.scale(comp * 0.5))) - 0.5 - comp * 0.5) / 1.8, 0, 1);
		if (a <= 0.02f || comp <= 0.02) return;
		int n = 7;
		float q = quadro(t);
		Vec3[] b = Pincel.base(dir), v = new Vec3[n + 1];
		double[] w = new double[n + 1];
		double vivo = comp * (0.82 + 0.18 * Math.sin(q * 0.9 + s * 2.1));
		// Energia ondula pouco: comprida, fina e enrolada ela parece tentáculo
		double solta = larg * (tinta == FOGO ? 2.2 : 1.1);
		for (int i = 0; i <= n; i++) {
			double f = (double) i / n;
			v[i] = Fogo.espinha(base, dir, b, vivo, solta, q, s, f);
			w[i] = i == n ? 0 : larg * Fogo.perfil(f) * (1 + 0.32 * Math.sin(f * 11 - q * 1.1 + s));
		}
		fitaCor(p, v, w, t, s, a, cheio, tinta);
	}

	private static double ruido(int i, float q, int k) {
		double v = Math.sin(i * 12.9898 + Math.floor(q) * 4.137 + k * 78.233) * 43758.5453;
		return v - Math.floor(v);
	}

	/**
	 * Ponta da flecha: um bico de agulha que se abre em duas asas compridas, curvadas para trás como um arco retesado.
	 * Não tem miolo desenhado: é uma folha de fogo que escorre do bico para as pontas das asas.
	 */
	static void ponta(Pincel p, Vec3 m, Vec3 dir, Vec3 lado, double esc, float t, float a, boolean cheio) {
		if (a <= 0.02f || esc <= 0.02) return;
		Vec3 cima = lado.cross(dir).normalize();
		Vec3 bico = m.add(dir.scale(esc * (1.5 + 0.04 * Math.sin(quadro(t) * 1.3))));
		// Duas folhas cruzadas: a grande, em pé, e uma menor, deitada, para ter corpo de qualquer ângulo
		folha(p, bico, dir, lado, esc * 0.5, esc * 0.42, t, 40, a, cheio);
		folha(p, bico, dir, cima, esc, esc * 1.45, t, 0, a, cheio);
		if (!cheio) {
			p.brilho(m.add(dir.scale(esc * 0.35)), esc * 1.9, 0xFF4A0C, a * 0.5f);
			p.brilho(m.add(dir.scale(esc * 0.6)), esc * 0.8, 0xFFB040, a * 0.6f);
			p.brilho(bico, esc * 0.28, 0xFFF0B0, a * 0.9f);
			// O calor na frente do bico
			p.fita(bico.subtract(dir.scale(esc * 0.2)), bico.add(dir.scale(esc * 0.8)), 0.09 * esc, 0.002, 0xFFE9A0, a, 0);
		}
	}

	private static void folha(Pincel p, Vec3 bico, Vec3 dir, Vec3 abre, double comp, double alto, float t, int sem, float a, boolean cheio) {
		float q = quadro(t);
		int n = 13;
		for (int s = -1; s <= 1; s += 2) {
			Vec3[] borda = new Vec3[n + 1], costas = new Vec3[n + 1];
			for (int i = 0; i <= n; i++) {
				double h = (double) i / n, bate = 0.05 * h * Math.sin(q * 0.8 + h * 5 + s + sem);
				// A borda da frente: recua depressa junto do bico e depois sobe quase reta, com a ponta caindo para trás
				double recua = 1.35 * (1 - Math.pow(1 - h, 1.9)) + 0.42 * h * h * h, sobe = Math.pow(h, 1.55) + bate;
				borda[i] = bico.subtract(dir.scale(comp * recua)).add(abre.scale(s * alto * sobe));
				// A borda de trás é rasgada e muda a cada desenho
				double gordo = comp * (0.02 + 0.95 * Math.pow(Math.sin(Math.PI * Math.min(1, 0.07 + h * 0.93)), 0.75) * (1 - 0.35 * h)) * (0.8 + 0.4 * ruido(i, q, sem + s));
				costas[i] = borda[i].subtract(dir.scale(gordo)).subtract(abre.scale(s * alto * 0.16 * Math.sin(Math.PI * h)));
			}
			// Línguas que escapam da borda de trás, mais longas nas asas
			for (int i = 1; i <= n; i += 2) {
				double h = (double) i / n;
				linguaCor(p, costas[i].lerp(borda[i], 0.3), dir.scale(-1).add(abre.scale(s * (0.25 + h * 0.9))).normalize(), comp * (0.35 + 0.75 * h) * (0.75 + 0.5 * ruido(i, q, 9)), comp * (0.09 + 0.05 * (1 - h)), t, i + s * 3 + sem, a, cheio, FOGO);
			}
			if (cheio) {
				// Faixas de cor que correm do bico para a ponta da asa
				int faixas = 7;
				for (int i = 0; i < n; i++) for (int k = 0; k < faixas; k++) {
					double f0 = (double) k / faixas, f1 = (k + 1.0) / faixas;
					double corre = Math.sin(k * 2.3 + i * 0.75 - q * 1.05 + sem) + 0.7 * Math.sin(k * 1.1 - i * 0.5 + q * 0.6 + s);
					int cor = k == 0 ? CLARO : corre > 1.05 ? CLARO : corre > 0.35 ? OURO : corre > -0.75 ? LARANJA : SANGUE;
					if (k == faixas - 1 && corre < 0.6) cor = SANGUE;
					double w0 = 0.09 * Math.sin(i * 0.9 - q * 0.8 + k), w1 = 0.09 * Math.sin((i + 1) * 0.9 - q * 0.8 + k);
					double x0 = k == 0 ? 0 : w0, y0 = k == 0 ? 0 : w1, x1 = k == faixas - 1 ? 0 : 0.09 * Math.sin(i * 0.9 - q * 0.8 + k + 1), y1 = k == faixas - 1 ? 0 : 0.09 * Math.sin((i + 1) * 0.9 - q * 0.8 + k + 1);
					int z = Pincel.cor(cor, a);
					p.quad(borda[i].lerp(costas[i], f0 + x0), z, borda[i + 1].lerp(costas[i + 1], f0 + y0), z, borda[i + 1].lerp(costas[i + 1], f1 + y1), z, borda[i].lerp(costas[i], f1 + x1), z);
				}
				// O fio aceso da borda da frente
				for (int i = 0; i < n; i++) p.barra(borda[i], borda[i + 1], comp * 0.045 * (1 - 0.6 * i / n) + 0.004, comp * 0.045 * (1 - 0.6 * (i + 1) / n) + 0.002, 0xFFFBD8, a, a);
			} else {
				for (int i = 0; i < n; i++) p.fita(borda[i], borda[i + 1], comp * 0.3, comp * (0.3 - 0.12 * i / n), 0xFF7A20, a * 0.6f, a * 0.6f);
			}
		}
	}
}
