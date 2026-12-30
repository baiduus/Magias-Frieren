package br.magias.frieren.client;

import java.util.Random;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

/** O Vermelho: um ponto que repele tudo. Primeiro engole a luz em volta, depois empurra o mundo para fora. */
final class Rubra {
	private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1), CIMA = new Vec3(0, 1, 0);
	static final int COR = 0xFF3030;

	private Rubra() {
	}

	private static double acaso(int i, int k) {
		double v = Math.sin(i * 127.1 + k * 311.7) * 43758.5453;
		return v - Math.floor(v);
	}

	/** Núcleo do Vermelho, de raio r. A força q vai de 0 a 1 e aumenta a violência. */
	static void nucleo(Pincel p, Vec3 c, double r, float t, float a, float q, boolean cheio) {
		if (a <= 0.02f || r <= 0.005) return;
		Vec3 para = p.cam.subtract(c).normalize();
		Vec3[] b = Pincel.base(para);
		// Labaredas que saem girando, como lâminas de um redemoinho ao contrário
		int n = 11;
		for (int i = 0; i < n; i++) {
			double g = i * Math.TAU / n - t * (0.32 + 0.2 * q);
			Vec3 fora = b[0].scale(Math.cos(g)).add(b[1].scale(Math.sin(g))), gira = b[0].scale(-Math.sin(g)).add(b[1].scale(Math.cos(g)));
			FogoCel.linguaCor(p, c.add(fora.scale(r * 0.55)), fora.scale(0.75).add(gira.scale(-0.9)).normalize(), r * (1.2 + 1.1 * acaso(i, (int) (t / 3))) * (0.8 + 0.5 * q), r * 0.2, t, i, a, cheio, FogoCel.VIVO);
		}
		if (cheio) {
			int m = 20;
			double[] raio = {1.06, 0.92, 0.62, 0.3};
			int[] cores = {0x4A0008, 0xF01828, 0xFF9078, 0xFFFFFF};
			for (int k = 0; k < 4; k++) {
				int cor = Pincel.cor(cores[k], a);
				Vec3 o = c.add(para.scale(0.004 * k));
				for (int i = 0; i < m; i++) {
					double g0 = i * Math.TAU / m, g1 = (i + 1) * Math.TAU / m;
					double e0 = r * raio[k] * (1 + 0.035 * Math.sin(g0 * 5 + t * 1.3 + k)), e1 = r * raio[k] * (1 + 0.035 * Math.sin(g1 * 5 + t * 1.3 + k));
					p.quad(o, cor, Pincel.ponto(o, b[0], b[1], e0, g0), cor, Pincel.ponto(o, b[0], b[1], e1, g1), cor, o, cor);
				}
			}
			return;
		}
		p.brilho(c, r * 4.2, 0xFF1414, a * 0.55f);
		p.brilho(c, r * 2, 0xFF6048, a * 0.7f);
		// Riscos de luz jogados para fora e uma cruz fina de clarão
		for (int i = 0; i < 9; i++) {
			double u = (t * 0.11 + acaso(i, 1)) % 1, g = acaso(i, 2) * Math.TAU + Math.floor(t * 0.11 + acaso(i, 1)) * 2.4;
			Vec3 d = b[0].scale(Math.cos(g)).add(b[1].scale(Math.sin(g)));
			p.fita(c.add(d.scale(r * (1 + u * 3.4))), c.add(d.scale(r * (1.5 + u * 4.6))), 0.02, 0.05 * (1 - u) + 0.004, 0xFF8A70, a * (float) (1 - u), 0);
		}
		double pisca = r * (3 + 1.4 * q + 0.5 * Math.sin(t * 2.4));
		for (int k = 0; k < 2; k++) {
			Vec3 d = k == 0 ? b[0].scale(pisca) : b[1].scale(pisca * 0.6);
			p.fita(c, c.add(d), 0.06 * (1 + q), 0.003, 0xFFD0C4, a * 0.9f, 0);
			p.fita(c, c.subtract(d), 0.06 * (1 + q), 0.003, 0xFFD0C4, a * 0.9f, 0);
		}
		for (int k = 0; k < 2; k++) {
			double u = (t * 0.08 + k * 0.5) % 1;
			p.anel(c, b[0], b[1], r * (1.1 + u * 3), r * (1.1 + u * 3) + 0.04 + 0.05 * q, 0xFF5A48, a * 0.8f * (float) (1 - u), 0, 0, Math.TAU);
		}
	}

	/** Antes de virar esfera, a energia vem de longe e se espreme num ponto. */
	static void juntar(Pincel p, Vec3 c, float q, float t, float a, boolean cheio) {
		float solta = 1 - q;
		if (solta <= 0.03f) return;
		for (int j = 0; j < 7; j++) {
			int n = 11;
			Vec3[] v = new Vec3[n], b = Pincel.base(new Vec3(Math.sin(j * 1.9), Math.cos(j * 2.7), Math.sin(j * 3.3 + 1)).normalize());
			double[] w = new double[n];
			for (int k = 0; k < n; k++) {
				double u = k / (n - 1.0);
				v[k] = Pincel.ponto(c, b[0], b[1], 0.08 + (0.25 + u * 1.15) * solta, j * 0.9 + u * 3.6 + t * 0.55);
				w[k] = 0.045 * Math.sin(Math.PI * (0.12 + u * 0.88)) * Math.min(1, solta * 2.4);
			}
			FogoCel.fitaCor(p, v, w, t, j, a, cheio, FogoCel.VIVO);
		}
	}

	/** O disparo: um cometa que rasga o ar e deixa cones de choque pelo caminho. */
	static final class Disparo extends Efeito {
		final Vec3 de, ate, dir;
		final Vec3[] base;
		final int viagem;
		final double tam, longe;

		Disparo(Vec3 de, Vec3 ate, int extra) {
			super((extra & 255) + 12);
			this.de = de;
			this.ate = ate;
			this.viagem = Math.max(1, extra & 255);
			this.tam = extra >> 8 == 0 ? 1 : (extra >> 8) / 10.0;
			Vec3 d = ate.subtract(de);
			this.longe = d.length();
			this.dir = longe < 1.0e-3 ? Z : d.scale(1 / longe);
			this.base = Pincel.base(dir);
			Tremor.bater(de, 0.5 * tam, 13);
			Tremor.clarear(de, 0xFF5040, 0.28f, 9);
		}

		@Override
		void tick(ClientLevel n) {
			// O chão embaixo do disparo levanta
			if (idade <= viagem) {
				Vec3 c = de.lerp(ate, (double) idade / viagem);
				EfeitosJujutsu.detritos(n, c.add(0, -0.6, 0), 1.3 * tam, 7);
			}
		}

		private void cometa(Pincel p, float t, boolean cheio) {
			double f = Math.min(1, t / viagem);
			float a = some(t, viagem, viagem + 4);
			Vec3 c = de.add(dir.scale(longe * f));
			double cauda = Math.min(longe * f, 5 + 5 * tam);
			for (int j = 0; j < 5; j++) {
				int n = 15;
				Vec3[] v = new Vec3[n];
				double[] w = new double[n];
				for (int k = 0; k < n; k++) {
					double u = k / (n - 1.0);
					v[k] = Pincel.ponto(c.subtract(dir.scale(u * cauda)), base[0], base[1], (0.12 + 0.5 * u) * tam, j * Math.TAU / 5 + u * 6 - t * 0.9);
					w[k] = 0.2 * tam * Math.pow(1 - u, 0.8) + 0.004;
				}
				FogoCel.fitaCor(p, v, w, t, j * 5, a, cheio, FogoCel.VIVO);
			}
			if (f < 1) nucleo(p, c, 0.34 * tam, t, a, 1, cheio);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			cometa(p, t, false);
			// Cones de choque que ficam parados no ar por onde ele passou
			int n = (int) Math.min(9, 2 + longe / 4);
			for (int k = 0; k < n; k++) {
				double onde = longe * k / n;
				float s = t - (float) (onde / Math.max(1, longe) * viagem);
				if (s < 0 || s > 10) continue;
				double r = 0.25 + Pincel.suave(s / 9) * (1.7 - k * 0.06) * tam;
				p.anel(de.add(dir.scale(onde)), base[0], base[1], r, r + 0.3 * tam, k == 0 ? 0xFFD8D0 : 0xFF4030, some(s, 1, 10), 0, 0, Math.TAU);
			}
			// O estalo na ponta do dedo
			float e = some(t, 0, 6);
			p.brilho(de, 1.5 * tam, 0xFF3020, e);
			p.brilho(de, 0.5 * tam, 0xFFFFFF, e);
			for (int i = 0; i < 10; i++) {
				double g = i * Math.TAU / 10 + 0.3;
				Vec3 fora = base[0].scale(Math.cos(g)).add(base[1].scale(Math.sin(g))).subtract(dir.scale(0.35));
				p.fita(de.add(fora.scale(0.4 * tam)), de.add(fora.scale((0.8 + 1.4 * Pincel.suave(t / 5) * (0.6 + acaso(i, 3))) * tam)), 0.07, 0.004, 0xFF9A80, e, 0);
			}
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			cometa(p, t, true);
		}
	}

	/** Onde o Vermelho acerta: o espaço racha, incha e é jogado longe. */
	static final class Estouro extends Efeito {
		final Vec3 c;
		final double raio;
		final int semente;

		Estouro(Vec3 c, double raio) {
			super(30);
			this.c = c;
			this.raio = raio;
			this.semente = Double.hashCode(c.x * 3 + c.z);
			Tremor.bater(c, 0.45 + raio * 0.09, raio * 6);
			Tremor.clarear(c, 0xFF8070, 0.5f, raio * 3);
		}

		@Override
		void tick(ClientLevel n) {
			if (idade == 0) EfeitosJujutsu.detritos(n, c, raio * 0.8, (int) (raio * 16));
			if (idade == 2 && raio > 3.5) Visual.somar(new Nuvem(c.add(0, -raio * 0.2, 0), raio * 0.62, 58, Nuvem.RUBRO, 0x6A4A50));
			if (idade == 3) EfeitosJujutsu.detritos(n, c, raio * 1.3, (int) (raio * 9));
		}

		private void bola(Pincel p, float t, boolean cheio) {
			float a = some(t, 5, 19);
			double r = raio * 0.52 * Pincel.suave(t / 5);
			if (a <= 0) return;
			for (int i = 0; i < 24; i++) {
				double el = Math.asin(1 - 2 * (i + 0.5) / 24), g = i * 2.39996 - t * 0.05;
				Vec3 d = new Vec3(Math.cos(g) * Math.cos(el), Math.sin(el), Math.sin(g) * Math.cos(el));
				Vec3 gira = d.cross(CIMA);
				FogoCel.linguaCor(p, c.add(d.scale(r * 0.55)), d.add(gira.scale(0.35)).normalize(), raio * (0.4 + 0.5 * acaso(i, 4)) * Pincel.suave(t / 6), raio * 0.075, t, i, a, cheio, FogoCel.VIVO);
			}
		}

		private void raios(Pincel p, float t, boolean escuro) {
			Random r = new Random(((long) t / 2) * 37L + semente);
			float a = some(t, 8, vida);
			for (int i = 0; i < 7; i++) {
				Vec3 d = new Vec3(r.nextGaussian(), r.nextGaussian() * 0.7, r.nextGaussian()).normalize();
				Vec3 q = c.add(d.scale(raio * 0.35)), z = c.add(d.scale(raio * (0.8 + r.nextDouble() * 0.6)));
				long s = r.nextLong();
				EfeitosJujutsu.faisca(p, q, z, new Random(s), raio * (escuro ? 0.008 : 0.017), escuro ? 0x1A0004 : 0xFF3A2A, a, escuro);
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			bola(p, t, false);
			raios(p, t, false);
			Vec3[] cam = Pincel.base(c.subtract(p.cam).normalize());
			float a = some(t, 2, 18);
			for (int k = 0; k < 3; k++) {
				double e = Pincel.suave((t - k * 2) / 13) * raio * (1.25 - k * 0.3);
				if (t > k * 2) p.anel(c, cam[0], cam[1], e, e + raio * 0.09, k == 0 ? 0xFFE0D8 : 0xFF2A20, a, 0, 0, Math.TAU);
			}
			Choque.faiscas(p, c, new Vec3(0, 0.3, 0), 1, 40, t, 1, vida, 0.25 + raio * 0.09, 0xFF2A20, 0xFFD8D0, semente);
			double chao = Pincel.suave(t / 14) * raio * 1.5;
			p.anel(c.add(0, 0.1, 0), X, Z, chao, chao + 0.9, 0xFF4030, some(t, 2, 16) * 0.9f, 0, 0, Math.TAU);
			p.brilho(c, raio * 1.3, 0xFF2018, a * 0.7f);
			p.brilho(c, raio * 0.5, 0xFFFFFF, some(t, 0, 7));
			// Agulhas de luz atravessando o clarão
			for (int i = 0; i < 16; i++) {
				double g = acaso(i, 5) * Math.TAU, comp = raio * (0.8 + acaso(i, 6)) * Pincel.suave(t / 7);
				Vec3 d = cam[0].scale(Math.cos(g)).add(cam[1].scale(Math.sin(g)));
				p.fita(c.add(d.scale(comp * 0.45)), c.add(d.scale(comp)), 0.05 * raio * 0.3, 0.003, 0xFFB0A0, a, 0);
			}
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			bola(p, t, true);
			raios(p, t, true);
		}
	}
}
