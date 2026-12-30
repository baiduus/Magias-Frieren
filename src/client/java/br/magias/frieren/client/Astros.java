package br.magias.frieren.client;

import net.minecraft.world.phys.Vec3;

/**
 * Sol, planeta com anéis, lua vermelha, galáxia e estrelas cadentes, tudo por geometria. As receitas dos astros vieram do
 * cosmos (Eluvade, MIT) e as do céu do godot-4-stylized-sky (GDQuest, MIT); a versão em malha é própria.
 */
final class Astros {
	private static final int N = 60, BRACOS = 30, VOLTA = 84;
	private static final int[] GASOSO = {0xF6E2C6, 0xE3B78C, 0xC98A66, 0x9A5F5A, 0xD9A67E, 0x70465A, 0xEFD2AC, 0x573A58};
	private static final int[] FORNALHA = {0xFFF9E0, 0xFFD36A, 0xFF8E30, 0xD8421C};
	private static final int[] SANGUE = {0xFF9A70, 0xE84A30, 0xB01A1C, 0x6A0A12};
	private static final int[][] PLANETA = planeta(), SOL = sol(), RUBRA = rubra(), GALAXIA = bracos();

	private Astros() {
	}

	// ------------------------------------------------------------------ ruído

	private static double sorte(double x, double y, double z) {
		double v = Math.sin(x * 127.1 + y * 311.7 + z * 74.7) * 43758.5453;
		return v - Math.floor(v);
	}

	private static double mistura(double a, double b, double f) {
		return a + (b - a) * f;
	}

	static double ruido(double x, double y, double z) {
		double i = Math.floor(x), j = Math.floor(y), k = Math.floor(z), u = x - i, v = y - j, w = z - k;
		u = u * u * (3 - 2 * u);
		v = v * v * (3 - 2 * v);
		w = w * w * (3 - 2 * w);
		double a = mistura(mistura(sorte(i, j, k), sorte(i + 1, j, k), u), mistura(sorte(i, j + 1, k), sorte(i + 1, j + 1, k), u), v);
		double b = mistura(mistura(sorte(i, j, k + 1), sorte(i + 1, j, k + 1), u), mistura(sorte(i, j + 1, k + 1), sorte(i + 1, j + 1, k + 1), u), v);
		return mistura(a, b, w);
	}

	/** Ruído em camadas, de 0 a quase 1. */
	static double camadas(double x, double y, double z, int quantas) {
		double s = 0, a = 0.5;
		for (int i = 0; i < quantas; i++) {
			s += a * ruido(x, y, z);
			x = x * 2.03 + 11;
			y = y * 2.03 + 17;
			z = z * 2.03 + 23;
			a *= 0.5;
		}
		return s;
	}

	// ------------------------------------------------------------------ superfícies pintadas uma vez só

	private static Vec3 rumo(int i, int j) {
		double el = Math.PI * i / N, g = Math.PI * j / N;
		return new Vec3(Math.cos(g) * Math.sin(el), Math.cos(el), Math.sin(g) * Math.sin(el));
	}

	private static int[][] planeta() {
		int[][] o = new int[N + 1][N * 2 + 1];
		for (int i = 0; i <= N; i++) for (int j = 0; j <= N * 2; j++) {
			Vec3 d = rumo(i, j);
			double torce = camadas(d.x * 3 + 5, d.y * 5, d.z * 3, 4) - 0.45;
			double faixa = camadas(3, d.y * 7 + torce * 1.7, 9, 4) * 1.15 + 0.12 * torce;
			double q = Math.clamp(faixa, 0, 0.999) * GASOSO.length;
			int k = (int) q;
			o[i][j] = Pincel.misturar(GASOSO[k], GASOSO[Math.min(GASOSO.length - 1, k + 1)], (float) Math.pow(q - k, 3));
		}
		return o;
	}

	private static int[][] sol() {
		int[][] o = new int[N + 1][N * 2 + 1];
		for (int i = 0; i <= N; i++) for (int j = 0; j <= N * 2; j++) {
			Vec3 d = rumo(i, j);
			// Grãos claros separados por sulcos escuros
			double g = Math.abs(camadas(d.x * 7 + 3, d.y * 7, d.z * 7, 4) * 2 - 0.94), m = camadas(d.x * 2.2, d.y * 2.2 + 8, d.z * 2.2, 3);
			o[i][j] = degrau(FORNALHA, 0.62 - g * 1.7 + (0.5 - m) * 0.7);
		}
		return o;
	}

	private static int[][] rubra() {
		int[][] o = new int[N + 1][N * 2 + 1];
		for (int i = 0; i <= N; i++) for (int j = 0; j <= N * 2; j++) {
			Vec3 d = rumo(i, j);
			double mar = camadas(d.x * 2.4 + 2, d.y * 2.4, d.z * 2.4 + 7, 4), fino = camadas(d.x * 11, d.y * 11 + 3, d.z * 11, 3);
			o[i][j] = degrau(SANGUE, (mar - 0.32) * 2.1 + (fino - 0.45) * 0.55);
		}
		return o;
	}

	/** De 0 (primeira cor) a 1 (última), com passagem curta entre um tom e outro. */
	private static int degrau(int[] cores, double v) {
		double q = Math.clamp(v, 0, 0.999) * (cores.length - 1);
		int k = (int) q;
		return Pincel.misturar(cores[k], cores[k + 1], (float) Math.clamp((q - k - 0.3) / 0.4, 0, 1));
	}

	/** Cor e brilho de cada ponto do disco, com os braços parados: quem gira é o disco inteiro. */
	private static int[][] bracos() {
		int[][] o = new int[BRACOS + 1][VOLTA + 1];
		for (int i = 0; i <= BRACOS; i++) for (int j = 0; j <= VOLTA; j++) {
			double r = Math.max(0.02, Math.pow((double) i / BRACOS, 1.25)), g = Math.TAU * j / VOLTA, x = Math.cos(g) * r, y = Math.sin(g) * r;
			double onda = Math.pow(Math.cos(2 * (g + Math.log(r) * 2.6)) * 0.5 + 0.5, 2.2);
			double nuvem = camadas(x * 7 + 4, y * 7 + 9, 2, 4), nos = camadas(x * 17 + 1, y * 17 + 3, 7, 3);
			double vive = Math.clamp((r - 0.06) / 0.28, 0, 1) * (1 - Math.clamp((r - 0.55) / 0.45, 0, 1));
			double braco = onda * vive * (0.35 + nuvem * 1.5), disco = (1 - Math.clamp((r - 0.1) / 0.9, 0, 1)) * (0.1 + nuvem * 0.5), miolo = Math.exp(-r * r * 60);
			int cor = Pincel.misturar(0x4A5CD0, 0xB4CCFF, (float) Math.clamp(braco * 1.2, 0, 1));
			if (nos > 0.56 && onda > 0.45) cor = Pincel.misturar(cor, 0xFF86B8, 0.75f);
			cor = Pincel.misturar(cor, 0xFFE9C0, (float) Math.clamp(miolo * 1.3, 0, 1));
			o[i][j] = Pincel.cor(cor, (float) Math.clamp((braco * 0.95 + disco * 0.8 + miolo) * (1 - Math.pow(r, 6)), 0, 1));
		}
		return o;
	}

	// ------------------------------------------------------------------ astros

	private static void globo(Pincel p, Vec3 c, double r, Vec3 luz, double minimo, float a, double giro, int[][] tinta, int n) {
		if (a <= 0.02f || r <= 0.01) return;
		int passo = Math.max(1, N / n);
		n = N / passo;
		int m = n * 2;
		Vec3[][] v = new Vec3[n + 1][m + 1];
		int[][] cor = new int[n + 1][m + 1];
		for (int i = 0; i <= n; i++) {
			double el = Math.PI * i / n, y = Math.cos(el), h = Math.sin(el);
			for (int j = 0; j <= m; j++) {
				double g = Math.TAU * j / m + giro, x = Math.cos(g) * h, z = Math.sin(g) * h;
				v[i][j] = new Vec3(c.x + x * r, c.y + y * r, c.z + z * r);
				double claro = Math.clamp((x * luz.x + y * luz.y + z * luz.z) * 1.2 + 0.15, minimo, 1);
				cor[i][j] = Pincel.cor(Pincel.misturar(0x04050E, tinta[i * passo][j * passo], (float) claro), a);
			}
		}
		for (int i = 0; i < n; i++) for (int j = 0; j < m; j++) {
			Vec3 q = v[i][j].add(v[i + 1][j + 1]).scale(0.5);
			if (q.subtract(c).dot(p.cam.subtract(q)) < -0.12 * r * r) continue;
			p.quad(v[i][j], cor[i][j], v[i + 1][j], cor[i + 1][j], v[i + 1][j + 1], cor[i + 1][j + 1], v[i][j + 1], cor[i][j + 1]);
		}
	}

	static void luaRubra(Pincel p, Vec3 c, double r, Vec3 luz, float a, double giro) {
		globo(p, c, r, luz, 0.3, a, giro, RUBRA, 30);
	}

	static void solVivo(Pincel p, Vec3 c, double r, float a, double giro) {
		globo(p, c, r, p.cam.subtract(c).normalize(), 0.72, a, giro, SOL, 30);
	}

	/** Labaredas em arco que nascem na borda do sol, sobem e voltam. */
	static void proeminencias(Pincel p, Vec3 c, double r, float t, float a) {
		Vec3[] b = Pincel.base(p.cam.subtract(c).normalize());
		for (int i = 0; i < 6; i++) {
			double g = i * 1.05 + Naiara.acaso(i, 51) * 0.7 + t * 0.002, vive = 0.5 - 0.5 * Math.cos(t * 0.045 + Naiara.acaso(i, 52) * 6), raio = r * (0.1 + 0.17 * Naiara.acaso(i, 53)) * (0.35 + 0.65 * vive);
			Vec3 o = Pincel.ponto(c, b[0], b[1], r * 0.99, g);
			p.anel(o, b[0], b[1], raio * 0.8, raio, 0xFF5A24, a * 0.25f, a * (float) (0.4 + 0.6 * vive), g - Math.PI * 0.5, Math.PI);
			p.anel(o, b[0], b[1], raio, raio * 1.35, 0xFF7A30, a * (float) (0.4 + 0.6 * vive), 0, g - Math.PI * 0.5, Math.PI);
		}
	}

	private static void aro(Pincel p, Vec3 c, Vec3 u, Vec3 v, double r, float a, float t, boolean frente) {
		int n = 72, faixas = 7;
		for (int j = 0; j < n; j++) {
			double g0 = j * Math.TAU / n, g1 = (j + 1) * Math.TAU / n;
			Vec3 m = Pincel.ponto(c, u, v, r * 1.8, (g0 + g1) / 2);
			if (m.subtract(c).dot(p.cam.subtract(c)) > 0 != frente) continue;
			for (int k = 0; k < faixas; k++) {
				double r0 = r * (1.38 + k * 0.145), r1 = r0 + r * (k == 3 ? 0.07 : 0.135), pedra = camadas(Math.cos(g0 - t * 0.004) * 9 + k * 5, Math.sin(g0 - t * 0.004) * 9, k, 2);
				int cor = Pincel.cor(Pincel.misturar(0x8A6E76, 0xF4E2CC, (float) Math.clamp(pedra * 1.4, 0, 1)), a * (float) (0.45 + pedra * 0.6) * (k == 0 || k == 6 ? 0.55f : 0.9f));
				p.quad(Pincel.ponto(c, u, v, r0, g0), cor, Pincel.ponto(c, u, v, r0, g1), cor, Pincel.ponto(c, u, v, r1, g1), cor, Pincel.ponto(c, u, v, r1, g0), cor);
			}
		}
	}

	static void saturno(Pincel p, Vec3 c, double r, Vec3 eixo, Vec3 luz, float a, float t) {
		Vec3[] b = Pincel.base(eixo.normalize());
		aro(p, c, b[0], b[1], r, a, t, false);
		globo(p, c, r, luz, 0.1, a, t * 0.006, PLANETA, 30);
		aro(p, c, b[0], b[1], r, a, t, true);
	}

	/** Só na camada de luz. */
	static void galaxia(Pincel p, Vec3 c, Vec3 eixo, double r, float a, double giro) {
		if (a <= 0.02f) return;
		Vec3[] b = Pincel.base(eixo.normalize());
		Vec3[][] v = new Vec3[BRACOS + 1][VOLTA + 1];
		for (int i = 0; i <= BRACOS; i++) for (int j = 0; j <= VOLTA; j++) v[i][j] = Pincel.ponto(c, b[0], b[1], r * Math.pow((double) i / BRACOS, 1.25), Math.TAU * j / VOLTA + giro);
		for (int i = 0; i < BRACOS; i++) for (int j = 0; j < VOLTA; j++) p.quad(v[i][j], apagar(GALAXIA[i][j], a), v[i + 1][j], apagar(GALAXIA[i + 1][j], a), v[i + 1][j + 1], apagar(GALAXIA[i + 1][j + 1], a), v[i][j + 1], apagar(GALAXIA[i][j + 1], a));
		p.brilho(c, r * 0.24, 0xFFE2B0, a * 0.8f);
	}

	private static int apagar(int cor, float a) {
		return Pincel.cor(cor, ((cor >>> 24) & 255) / 255f * a);
	}

	// ------------------------------------------------------------------ céu

	private static Vec3 abobada(Vec3 c, double r, double g, double el) {
		return c.add(Math.cos(g) * Math.cos(el) * r, Math.sin(el) * r, Math.sin(g) * Math.cos(el) * r);
	}

	/** Estrelas de brilho e tamanho variados, cada uma piscando no seu ritmo. */
	static void estrelas(Pincel p, Vec3 c, double r, float t, float a, int quantas, int fria, int quente) {
		for (int i = 0; i < quantas; i++) {
			double g = Naiara.acaso(i, 61) * Math.TAU, el = Math.asin(0.06 + 0.93 * Naiara.acaso(i, 62)), porte = Math.pow(Naiara.acaso(i, 63), 5);
			float pisca = (float) (0.55 + 0.45 * Math.sin(t * (0.05 + 0.1 * Naiara.acaso(i, 64)) + i * 2.7)) * a;
			Vec3 q = abobada(c, r, g, el);
			int cor = i % 6 == 0 ? quente : fria;
			p.brilho(q, r * (0.0035 + 0.009 * porte), cor, pisca);
			if (porte > 0.45) Naiara.centelha(p, q, r * 0.022 * (0.6 + 0.4 * pisca), cor, pisca);
		}
	}

	/** Cada uma tem a sua duração e, quando acaba, renasce em outro canto do céu. */
	static void cadentes(Pincel p, Vec3 c, double r, float t, float a, int quantas, int cor) {
		for (int i = 0; i < quantas; i++) {
			double dura = 16 + 14 * Naiara.acaso(i, 71), passa = (t + 40 * Naiara.acaso(i, 72)) / dura;
			int vez = (int) passa, s = i * 97 + vez * 13;
			double f = passa - vez;
			// Nem todas as vezes: o céu precisa de silêncio entre uma e outra
			if (Naiara.acaso(s, 73) > 0.55) continue;
			double g = Naiara.acaso(s, 74) * Math.TAU, el = 0.45 + 0.75 * Naiara.acaso(s, 75), vai = 0.55 * (Naiara.acaso(s, 76) < 0.5 ? 1 : -1), forca = Math.sin(Math.PI * f);
			Vec3 frente = abobada(c, r, g + vai * f, el - 0.34 * f), cauda = abobada(c, r, g + vai * (f - 0.22 * Math.min(1, f * 4)), el - 0.34 * (f - 0.22 * Math.min(1, f * 4)));
			p.fita(cauda, frente, 0.004 * r, 0.011 * r, cor, 0, a * (float) forca);
			p.fita(cauda.lerp(frente, 0.55), frente, 0.001 * r, 0.004 * r, 0xFFFFFF, 0, a * (float) forca);
			p.brilho(frente, r * 0.022, cor, a * (float) forca);
		}
	}
}
