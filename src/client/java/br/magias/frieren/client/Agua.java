package br.magias.frieren.client;

import java.util.List;

import net.minecraft.world.phys.Vec3;

/**
 * Água que reage. O tanque usa a conta de ondas do DynamicWaterDemo (CaptainProton42, MIT); a coluna, a receita de faixas,
 * borda e base do GodotWaterfallShader (CaptainProton42, MIT); a esfera, as ondas do PlanetaryWater (kulesz, MIT); e a
 * bolha, a ondulação do energy-shield-shader (AbstractBorderStudio, MIT). O desenho em malha é próprio.
 */
final class Agua {
	private static final Vec3 CIMA = new Vec3(0, 1, 0);

	private Agua() {
	}

	/** Superfície quadrada em que cada ponto puxa os vizinhos: batidas viram anéis que se cruzam e voltam da borda. */
	static final class Tanque {
		final int n;
		final double lado;
		private final double[] visto;
		private double[] agora, antes, depois;

		Tanque(int n, double lado) {
			this.n = n;
			this.lado = lado;
			agora = new double[n * n];
			antes = new double[n * n];
			depois = new double[n * n];
			visto = new double[n * n];
		}

		/** Empurra a água para baixo (força negativa) ou para cima, em coordenadas a partir do centro. */
		void bater(double x, double z, double raio, double forca) {
			double i0 = (x / lado + 0.5) * (n - 1), j0 = (z / lado + 0.5) * (n - 1), k = Math.max(1.2, raio / lado * (n - 1));
			for (int j = Math.max(1, (int) (j0 - k)); j < Math.min(n - 1, j0 + k + 1); j++) for (int i = Math.max(1, (int) (i0 - k)); i < Math.min(n - 1, i0 + k + 1); i++) {
				double dx = i - i0, dz = j - j0, d = Math.sqrt(dx * dx + dz * dz) / k;
				if (d < 1) agora[j * n + i] += forca * (1 - d * d) * (1 - d * d);
			}
		}

		void passo() {
			for (int k = 0; k < agora.length; k++) visto[k] = agora[k];
			for (int vez = 0; vez < 2; vez++) {
				for (int j = 1; j < n - 1; j++) for (int i = 1; i < n - 1; i++) {
					int k = j * n + i;
					depois[k] = (0.22 * (agora[k + 1] + agora[k - 1] + agora[k + n] + agora[k - n]) + (2 - 4 * 0.22) * agora[k] - antes[k]) * 0.984;
				}
				double[] livre = antes;
				antes = agora;
				agora = depois;
				depois = livre;
			}
		}

		private double altura(int i, int j, float pt) {
			int k = Math.clamp(j, 0, n - 1) * n + Math.clamp(i, 0, n - 1);
			return visto[k] + (agora[k] - visto[k]) * pt;
		}

		/** Desenha só o que cabe no raio, com a crista clara e o reflexo de uma luz. */
		void desenhar(Pincel p, Vec3 c, double raio, Vec3 luz, int fundo, int claro, int reflexo, float a, float pt) {
			double cel = lado / (n - 1);
			Vec3[] v = new Vec3[n * n];
			int[] cor = new int[n * n];
			for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) {
				int k = j * n + i;
				double x = (i - (n - 1) / 2.0) * cel, z = (j - (n - 1) / 2.0) * cel, h = altura(i, j, pt), r = Math.sqrt(x * x + z * z);
				v[k] = new Vec3(c.x + x, c.y + h, c.z + z);
				if (r > raio + cel * 2) continue;
				Vec3 o = new Vec3(altura(i - 1, j, pt) - altura(i + 1, j, pt), cel * 2, altura(i, j - 1, pt) - altura(i, j + 1, pt)).normalize();
				Vec3 meio = luz.subtract(v[k]).normalize().add(p.cam.subtract(v[k]).normalize()).normalize();
				double brilho = Math.pow(Math.max(0, o.dot(meio)), 60), crista = Math.clamp(h * 2.6, 0, 1), rasa = 1 - Math.abs(o.dot(p.cam.subtract(v[k]).normalize()));
				int q = Pincel.misturar(fundo, claro, (float) Math.clamp(0.1 + crista * 0.75 + rasa * 0.22 + h * 0.5, 0, 1));
				cor[k] = Pincel.cor(Pincel.misturar(q, reflexo, (float) Math.clamp(brilho * 0.95 + Math.max(0, crista - 0.7), 0, 1)), a * (float) Math.clamp((raio - r) / (cel * 1.5), 0, 1));
			}
			for (int j = 0; j < n - 1; j++) for (int i = 0; i < n - 1; i++) {
				int k = j * n + i;
				if ((cor[k] >>> 24) + (cor[k + 1] >>> 24) + (cor[k + n] >>> 24) + (cor[k + n + 1] >>> 24) == 0) continue;
				p.quad(v[k], cor[k], v[k + 1], cor[k + 1], v[k + n + 1], cor[k + n + 1], v[k + n], cor[k + n]);
			}
		}
	}

	// ------------------------------------------------------------------ esfera com ondas

	/** Esfera de água. Vidro: transparente no meio e forte na borda, para envolver um corpo. */
	static void esfera(Pincel p, Vec3 c, double r, float t, double forca, float a, boolean vidro) {
		if (a <= 0.02f || r <= 0.02) return;
		int n = 20, m = 40;
		Vec3[][] v = new Vec3[n + 1][m + 1];
		int[][] cor = new int[n + 1][m + 1];
		Vec3 luz = new Vec3(0.45, 0.8, 0.4);
		for (int i = 0; i <= n; i++) for (int j = 0; j <= m; j++) {
			double el = Math.PI * i / n, g = Math.TAU * (j % m) / m;
			Vec3 d = new Vec3(Math.cos(g) * Math.sin(el), Math.cos(el), Math.sin(g) * Math.sin(el)), anda = Vec3.ZERO, torce = Vec3.ZERO;
			double alto = 0, cai = 0;
			for (int k = 0; k < 6; k++) {
				Vec3 vem = new Vec3(Math.sin(k * 2.1 + 0.4), Math.cos(k * 3.7), Math.sin(k * 5.3 + 1.2)).normalize();
				double amp = forca * 0.05 / (1 + k * 0.45), w = 2.2 + k * 1.25, fase = w * (1 - d.dot(vem)) * 1.6 + t * (0.065 + k * 0.021);
				Vec3 lado = d.cross(d.subtract(vem).cross(d));
				alto += amp * Math.sin(fase);
				cai += 0.6 * amp * w * Math.sin(fase);
				anda = anda.add(lado.scale(0.6 * amp * Math.cos(fase)));
				torce = torce.add(lado.scale(amp * w * Math.cos(fase)));
			}
			Vec3 q = c.add(d.scale(r * (1 + alto))).add(anda.scale(r)), o = d.subtract(d.scale(cai)).subtract(torce).normalize(), olha = p.cam.subtract(q).normalize();
			double borda = Math.pow(1 - Math.min(1, Math.abs(o.dot(olha))), 2.2), brilho = Math.pow(Math.max(0, o.dot(luz.add(olha).normalize())), 50);
			int agua = Pincel.misturar(0x0A2C8C, 0x6CC8FF, (float) Math.clamp(0.35 + alto * 7 + o.dot(luz) * 0.25 + borda * 0.6, 0, 1));
			v[i][j] = q;
			cor[i][j] = Pincel.cor(Pincel.misturar(agua, 0xFFFFFF, (float) Math.clamp(brilho + borda * 0.35 + Math.max(0, alto - 0.05) * 12, 0, 1)), a * (vidro ? (float) Math.clamp(0.1 + borda * 0.8 + brilho * 0.8 + Math.max(0, alto - 0.04) * 6, 0, 1) : 0.97f));
		}
		for (int i = 0; i < n; i++) for (int j = 0; j < m; j++) {
			Vec3 q = v[i][j].add(v[i + 1][j + 1]).scale(0.5);
			if (q.subtract(c).dot(p.cam.subtract(q)) < -0.1 * r * r) continue;
			p.quad(v[i][j], cor[i][j], v[i + 1][j], cor[i + 1][j], v[i + 1][j + 1], cor[i + 1][j + 1], v[i][j + 1], cor[i][j + 1]);
		}
	}

	// ------------------------------------------------------------------ coluna em faixas

	private static double gomo(double x, double y, int volta) {
		double i = Math.floor(x), j = Math.floor(y), perto = 1;
		for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
			int gx = Math.floorMod((int) (i + a), volta), gy = (int) (j + b);
			double dx = i + a + Naiara.acaso(gx * 3 + gy * 57, 81) - x, dy = j + b + Naiara.acaso(gx * 5 + gy * 91, 82) - y;
			perto = Math.min(perto, Math.sqrt(dx * dx + dy * dy));
		}
		return perto;
	}

	/**
	 * Coluna de poucas cores: faixas que correm, base branca e topo que se desfaz. Sobe quando a velocidade é positiva.
	 * Usa as quatro primeiras tintas, da mais funda à mais clara.
	 */
	static void coluna(Pincel p, Vec3 c, double raio, double alto, float t, double veloz, float a, int[] tinta) {
		if (a <= 0.02f || alto <= 0.1 || raio <= 0.02) return;
		int m = 36, n = (int) Math.clamp(alto * 3.2, 8, 34);
		for (int j = 0; j < m; j++) {
			double g0 = j * Math.TAU / m, g1 = (j + 1) * Math.TAU / m, gm = (g0 + g1) / 2;
			// Só o lado virado para a câmera
			if (Math.cos(gm) * (p.cam.x - c.x) + Math.sin(gm) * (p.cam.z - c.z) < raio * 0.8) continue;
			for (int i = 0; i < n; i++) {
				double h0 = (double) i / n, h1 = (double) (i + 1) / n, y = h0 * alto;
				double v = 0.72 * gomo(j * 12.0 / m, (y - t * veloz) * 0.42, 12) + 0.36 * gomo(j * 24.0 / m, (y - t * veloz * 1.6) * 0.8, 24) - 0.06;
				v += Math.max(0, 1 - (y + v * 0.5) / Math.min(0.9, alto * 0.22));
				int cor = tinta[v < 0.36 ? 0 : v < 0.52 ? 1 : v < 0.72 ? 2 : 3];
				float f0 = a * (float) Math.clamp((1 - h0) * 6, 0, 1), f1 = a * (float) Math.clamp((1 - h1) * 6, 0, 1);
				double r0 = raio * boca(h0) * (1 + 0.03 * Math.sin(y * 3 - t * 0.5)), r1 = raio * boca(h1) * (1 + 0.03 * Math.sin(h1 * alto * 3 - t * 0.5));
				p.quad(c.add(Math.cos(g0) * r0, y, Math.sin(g0) * r0), Pincel.cor(cor, f0), c.add(Math.cos(g1) * r0, y, Math.sin(g1) * r0), Pincel.cor(cor, f0), c.add(Math.cos(g1) * r1, h1 * alto, Math.sin(g1) * r1), Pincel.cor(cor, f1), c.add(Math.cos(g0) * r1, h1 * alto, Math.sin(g0) * r1), Pincel.cor(cor, f1));
			}
		}
	}

	/** Perfil da coluna: abre um pouco no pé e no alto. */
	private static double boca(double h) {
		return 1 + 0.35 * Math.pow(1 - h, 6) - 0.22 * Math.sin(Math.PI * h) + 0.3 * h * h * h;
	}

	// ------------------------------------------------------------------ bolha que afunda onde leva o golpe

	/** Golpes: posição no mundo e idade em ticks. Desenhe na camada de luz. */
	static void bolha(Pincel p, Vec3 c, double r, double alto, int cor, float a, List<float[]> golpes, float pt) {
		if (a <= 0.01f || r <= 0.02) return;
		int n = 18, m = 36;
		Vec3[][] v = new Vec3[n + 1][m + 1];
		int[][] tinta = new int[n + 1][m + 1];
		int claro = Pincel.misturar(cor, 0xFFFFFF, 0.65f);
		for (int i = 0; i <= n; i++) for (int j = 0; j <= m; j++) {
			double el = Math.PI * i / n, g = Math.TAU * (j % m) / m, onda = 0, acende = 0;
			Vec3 d = new Vec3(Math.cos(g) * Math.sin(el), Math.cos(el), Math.sin(g) * Math.sin(el)), puxa = Vec3.ZERO;
			for (float[] q : golpes) {
				double idade = q[3] + pt, vivo = Math.max(0, 1 - idade / 15);
				if (vivo <= 0) continue;
				Vec3 de = new Vec3(q[0] - c.x, (q[1] - c.y) / alto, q[2] - c.z).normalize();
				double longe = de.distanceTo(d), some = Math.clamp((1.25 * vivo + 0.15 - longe) / 0.9, 0, 1), s = Math.sin(idade * 0.75 - longe * 8 - 1.4) * some * vivo;
				onda += s * 0.13;
				acende += Math.abs(s) * 0.7 + Math.max(0, 1 - longe * 2.2) * vivo * vivo * 0.8;
				puxa = puxa.add(d.subtract(de).scale(s * 0.9));
			}
			Vec3 q = c.add(d.x * r * (1 + onda), d.y * r * alto * (1 + onda), d.z * r * (1 + onda)), olha = p.cam.subtract(q).normalize();
			double borda = Math.pow(1 - Math.min(1, Math.abs(new Vec3(d.x, d.y / alto, d.z).add(puxa).normalize().dot(olha))), 2.4);
			v[i][j] = q;
			tinta[i][j] = Pincel.cor(Pincel.misturar(cor, claro, (float) Math.clamp(borda * borda + acende * 0.7, 0, 1)), a * (float) Math.clamp(0.035 + borda * 0.95 + acende, 0, 1));
		}
		for (int i = 0; i < n; i++) for (int j = 0; j < m; j++) {
			Vec3 q = v[i][j].add(v[i + 1][j + 1]).scale(0.5);
			if (q.subtract(c).dot(p.cam.subtract(q)) < -0.1 * r * r) continue;
			p.quad(v[i][j], tinta[i][j], v[i + 1][j], tinta[i + 1][j], v[i + 1][j + 1], tinta[i + 1][j + 1], v[i][j + 1], tinta[i][j + 1]);
		}
	}
}
