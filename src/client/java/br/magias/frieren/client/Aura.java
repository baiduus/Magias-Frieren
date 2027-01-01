package br.magias.frieren.client;

import net.minecraft.world.phys.Vec3;

/**
 * Energia como aura: uma superfície só, contínua e macia, vazia perto do corpo e acesa na borda, com labaredas que sobem. Nunca braços
 * soltos saindo de um ponto: isso lê como tentáculo. As cores são as mesmas listas do FogoCel; a camada de luz recebe só o brilho.
 */
final class Aura {
	/** Altura de cada faixa, da base à ponta, e o quanto ela aparece. */
	private static final double[] FAIXA = {0, 0.3, 0.55, 0.74, 0.87, 0.95, 1};
	private static final float[] FORCA = {0.08f, 0.14f, 0.28f, 0.5f, 0.78f, 0.6f, 0};
	static final int[] MALDITA = {0x140004, 0xE0101E, 0xFF5A60, 0xFFD8D8, 0xC00818, 0xFF3040};

	private Aura() {
	}

	/** Uma paleta a partir de uma cor só. */
	static int[] tons(int cor) {
		return new int[] {Pincel.misturar(cor, 0x000010, 0.65f), cor, Pincel.misturar(cor, 0xFFFFFF, 0.45f), 0xFFFFFF, cor, Pincel.misturar(cor, 0xFFFFFF, 0.25f)};
	}

	/** Recorte das labaredas: bicos macios de três tamanhos que andam em ritmos diferentes. */
	private static double bico(double x, int k, float t, int s) {
		double a = 1 - Math.abs(Math.sin(x * k * 0.5 - t * 0.09 + s)), b = 1 - Math.abs(Math.sin(x * (k + 3) * 0.5 + t * 0.14 + s * 2.3)), c = 1 - Math.abs(Math.sin(x * (k * 2 + 1) * 0.5 - t * 0.21 + s * 0.7));
		return 0.45 * a + 0.35 * b + 0.2 * c;
	}

	/** A cor de cada faixa: vazia e viva por dentro, clara junto da borda e escura no contorno. */
	private static int tinta(int[] cores, int j, float a, boolean cheio) {
		if (!cheio) return Pincel.cor(cores[4], a * FORCA[j] * 0.4f);
		return Pincel.cor(j < 3 ? cores[1] : j == 3 ? Pincel.misturar(cores[1], cores[2], 0.4f) : j == 4 ? cores[2] : j == 5 ? cores[1] : cores[0], a * FORCA[j]);
	}

	/** A aura em volta de um corpo em pé: nasce nos pés, abre na cintura e termina em labaredas acima da cabeça. */
	static void corpo(Pincel p, Vec3 pes, double alto, double larg, float t, int s, int[] cores, float a, boolean cheio) {
		if (a <= 0.02f || alto <= 0.05) return;
		Vec3 l = pes.subtract(p.cam).multiply(1, 0, 1).cross(new Vec3(0, 1, 0));
		if (l.lengthSqr() < 1.0e-6) return;
		l = l.normalize();
		// Por trás, uma camada maior e mais fraca; na frente, a principal
		for (int camada = 0; camada < 2; camada++) {
			double esc = camada == 0 ? 1.22 : 1;
			float f = a * (camada == 0 ? 0.45f : 1);
			int n = 44;
			Vec3[] antes = null;
			for (int i = 0; i <= n; i++) {
				double x = i * 2.0 / n - 1, domo = Math.pow(Math.max(0, 1 - Math.pow(Math.abs(x), 2.4)), 0.55);
				double h = alto * esc * domo * (0.66 + 0.5 * bico(x * 2.6, 3, t, s + camada * 5));
				Vec3[] v = new Vec3[FAIXA.length];
				for (int j = 0; j < v.length; j++) {
					double q = FAIXA[j], sobe = h * q;
					// Os pés ficam estreitos, o meio abre e a ponta fecha de novo
					double abre = larg * esc * (0.62 + 0.55 * Math.sin(Math.PI * Math.min(1, 0.12 + sobe / (alto * 1.25)))) + 0.05 * Math.sin(sobe * 4 - t * 0.5 + s);
					v[j] = pes.add(l.scale(x * abre)).add(0, sobe + 0.02, 0);
				}
				if (antes != null) for (int j = 1; j < v.length; j++) {
					float onda = f * (float) (0.8 + 0.2 * Math.sin(j * 1.3 - t * 0.6 + x * 4));
					p.quad(antes[j - 1], tinta(cores, j - 1, onda, cheio), v[j - 1], tinta(cores, j - 1, onda, cheio), v[j], tinta(cores, j, onda, cheio), antes[j], tinta(cores, j, onda, cheio));
				}
				antes = v;
			}
		}
	}

	/**
	 * A energia que estoura de um ponto: uma casca que incha, com labaredas que sobem. Embaixo ela se achata no chão, a um bloco do centro,
	 * e se desfaz em vez de ser cortada por ele.
	 */
	static void estouro(Pincel p, Vec3 c, double raio, float t, int s, int[] cores, float a, boolean cheio) {
		if (a <= 0.02f || raio <= 0.03) return;
		Vec3 para = p.cam.subtract(c);
		if (para.lengthSqr() < 0.01) return;
		Vec3[] b = Pincel.base(para.normalize());
		for (int camada = 0; camada < 2; camada++) {
			double esc = camada == 0 ? 1.16 : 0.94, r0 = 0;
			float f = a * (camada == 0 ? 0.45f : 1), a0 = 0;
			int n = 96;
			for (int i = 0; i <= n; i++) {
				double g = i % n * Math.TAU / n, alto = b[0].y * Math.cos(g) + b[1].y * Math.sin(g), sobe = Math.max(0, alto), desce = Math.max(0, -alto);
				double r = raio * esc * (0.78 + (0.1 + 0.42 * sobe) * bico(g, 6, t * 1.3f, s + camada * 3));
				float q = f;
				if (desce * r > 1) {
					// Passou do chão: encolhe até ele e apaga
					q *= (float) Math.max(0.12, 1 - (desce * r - 1) * 0.9);
					r = 1 / desce;
				}
				if (i > 0) {
					double g0 = (i - 1) * Math.TAU / n, g1 = i * Math.TAU / n;
					for (int j = 1; j < FAIXA.length; j++) p.quad(Pincel.ponto(c, b[0], b[1], r0 * FAIXA[j - 1], g0), tinta(cores, j - 1, a0, cheio), Pincel.ponto(c, b[0], b[1], r * FAIXA[j - 1], g1), tinta(cores, j - 1, q, cheio),
							Pincel.ponto(c, b[0], b[1], r * FAIXA[j], g1), tinta(cores, j, q, cheio), Pincel.ponto(c, b[0], b[1], r0 * FAIXA[j], g0), tinta(cores, j, a0, cheio));
				}
				r0 = r;
				a0 = q;
			}
		}
	}

	/** Parede de energia em volta de um lugar: um anel contínuo, de meias larguras u e v, com a beirada em ondas. */
	static void cortina(Pincel p, Vec3 c, Vec3 u, Vec3 v, double alto, double abre, int bicos, float t, int s, int[] cores, float a, boolean cheio) {
		if (a <= 0.02f || alto <= 0.03) return;
		int n = Math.max(40, bicos * 5);
		Vec3[] antes = null;
		for (int i = 0; i <= n; i++) {
			double g = i % n * Math.TAU / n, h = alto * (0.55 + 0.6 * bico(g, bicos, t, s));
			Vec3 fora = u.scale(Math.cos(g)).add(v.scale(Math.sin(g)));
			Vec3[] q = new Vec3[FAIXA.length];
			for (int j = 0; j < q.length; j++) q[j] = c.add(fora.scale(1 + abre * FAIXA[j] * FAIXA[j])).add(0, h * FAIXA[j], 0);
			if (antes != null) for (int j = 1; j < q.length; j++) p.quad(antes[j - 1], tinta(cores, j - 1, a, cheio), q[j - 1], tinta(cores, j - 1, a, cheio), q[j], tinta(cores, j, a, cheio), antes[j], tinta(cores, j, a, cheio));
			antes = q;
		}
	}

	/** Um sopro de energia: larga na base, quase reta, e some antes de virar ponta. */
	static void sopro(Pincel p, Vec3 base, Vec3 dir, double comp, double larg, float t, int s, int[] cores, float a, boolean cheio) {
		int n = 7;
		Vec3[] b = Pincel.base(dir), v = new Vec3[n + 1];
		double[] w = new double[n + 1];
		for (int i = 0; i <= n; i++) {
			double f = (double) i / n;
			v[i] = base.add(dir.scale(comp * 0.9 * f)).add(b[0].scale(Math.sin(f * 3 - t * 0.35 + s * 1.7) * larg * 0.5 * f));
			w[i] = larg * 1.9 * Math.sin(Math.PI * Math.min(1, 0.22 + f * 0.78));
		}
		rastro(p, v, w, cores, a * 0.8f, cheio, true);
	}

	/** Rastro macio: as bordas se desfazem e, se "some", a cor também se apaga no caminho. */
	static void rastro(Pincel p, Vec3[] v, double[] w, int[] cores, float a, boolean cheio, boolean some) {
		int n = v.length - 1;
		for (int i = 1; i <= n; i++) {
			if (w[i - 1] + w[i] < 0.002) continue;
			float a0 = a * (some ? 1 - (i - 1f) / n : 1), a1 = a * (some ? 1 - (float) i / n : 1);
			if (!cheio) {
				p.fita(v[i - 1], v[i], w[i - 1] * 2.6, w[i] * 2.6, cores[4], a0 * 0.3f, a1 * 0.3f);
				continue;
			}
			p.fita(v[i - 1], v[i], w[i - 1] * 1.7, w[i] * 1.7, cores[0], a0 * 0.45f, a1 * 0.45f);
			p.fita(v[i - 1], v[i], w[i - 1] * 1.25, w[i] * 1.25, cores[1], a0, a1);
			p.fita(v[i - 1], v[i], w[i - 1] * 0.6, w[i] * 0.6, cores[2], a0 * 0.9f, a1 * 0.9f);
		}
	}
}
