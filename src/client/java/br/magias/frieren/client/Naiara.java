package br.magias.frieren.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Efeitos da Naiara, personagem original do mod: luas com crateras de verdade, lâminas de prata e água que se enrola. */
final class Naiara {
	private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1), CIMA = new Vec3(0, 1, 0);
	static final int[] AGUA = {0x0A1E66, 0x1F62D8, 0x86D8FF, 0xFFFFFF, 0x2A6CFF, 0x9FDCFF};
	static final int[] PRATA = {0x343C7C, 0x98A8F0, 0xE8EEFF, 0xFFFFFF, 0x6078FF, 0xD0DAFF};
	static final int[] COROA = {0x5A1E00, 0xF08018, 0xFFD678, 0xFFFFFF, 0xFF8420, 0xFFE0A0};
	private static final int GRADE = 96, CRATERAS = 150;
	/** Para cada ponto da grade da esfera: a normal já com o relevo e o quanto aquele chão reflete. */
	private static final double[][] RELEVO = relevo();

	private Naiara() {
	}

	/** Terreno próprio: planícies escuras de lava, morros de ruído e crateras de vários tamanhos com fundo, borda e raios. */
	private static double[][] relevo() {
		int n = GRADE, m = GRADE * 2;
		double[][] cr = new double[CRATERAS][];
		for (int i = 0; i < CRATERAS; i++) {
			double y = 1 - 2 * acaso(i, 21), r = Math.sqrt(1 - y * y), g = acaso(i, 22) * Math.TAU;
			cr[i] = new double[] {Math.cos(g) * r, y, Math.sin(g) * r, 0.035 + 0.26 * Math.pow(acaso(i, 23), 5), acaso(i, 24)};
		}
		double[][] h = new double[n + 1][m + 1], alb = new double[n + 1][m + 1], o = new double[n + 1][(m + 1) * 4];
		for (int i = 0; i <= n; i++) for (int j = 0; j <= m; j++) {
			double el = Math.PI * i / n, g = Math.TAU * j / m, x = Math.cos(g) * Math.sin(el), y = Math.cos(el), z = Math.sin(g) * Math.sin(el);
			double mar = Math.sin(x * 2.6 + 1.3 * Math.sin(y * 3.1 + 0.7)) + Math.sin(z * 2.9 - 1.1 * Math.sin(x * 2.3)) + 0.7 * Math.sin(y * 4.3 + z * 2.2);
			double plano = Math.clamp((mar - 0.35) * 1.5, 0, 1), alto = 0;
			for (int k = 0; k < 4; k++) {
				double f = 6 * Math.pow(2, k);
				alto += Math.sin(x * f + 1.7 * k + Math.sin(z * f * 0.7)) * Math.sin(y * f * 1.1 - k + Math.sin(x * f * 0.6)) * Math.sin(z * f * 0.9 + 2.1 * k) * 0.02 / (k + 1);
			}
			double claro = 0.95 - 0.36 * plano + alto * 2.2;
			alto *= 1 - 0.6 * plano;
			for (double[] c : cr) {
				double dx = x - c[0], dy = y - c[1], dz = z - c[2], q = Math.sqrt(dx * dx + dy * dy + dz * dz) / c[3];
				if (q > 3.2) continue;
				if (q < 1) alto += c[3] * 0.3 * (q * q - 0.82);
				else alto += c[3] * 0.054 * Math.exp(-(q - 1) * 4.5);
				if (q < 0.82) claro -= 0.07;
				else if (q < 1.15) claro += 0.1;
				// As mais novas espirram poeira clara em volta
				else if (c[4] > 0.8) claro += 0.16 * (3.2 - q) / 2.2 * Math.max(0, Math.sin(Math.atan2(dz + dx, dy) * 9 + c[4] * 40));
			}
			h[i][j] = 1 + alto;
			alb[i][j] = Math.clamp(claro, 0.34, 1.12);
		}
		for (int i = 0; i <= n; i++) for (int j = 0; j <= m; j++) {
			int i0 = Math.max(0, i - 1), i1 = Math.min(n, i + 1), j0 = (j + m - 1) % m, j1 = (j + 1) % m;
			Vec3 p = casca(i, j, 1), u = casca(i1, j, h[i1][j]).subtract(casca(i0, j, h[i0][j])), v = casca(i, j1, h[i][j1]).subtract(casca(i, j0, h[i][j0])), w = v.cross(u);
			w = i == 0 || i == n || w.lengthSqr() < 1.0e-12 ? p : w.normalize();
			if (w.dot(p) < 0) w = w.scale(-1);
			o[i][j * 4] = w.x;
			o[i][j * 4 + 1] = w.y;
			o[i][j * 4 + 2] = w.z;
			o[i][j * 4 + 3] = alb[i][j];
		}
		return o;
	}

	private static Vec3 casca(int i, int j, double r) {
		double el = Math.PI * i / GRADE, g = Math.PI * j / GRADE;
		return new Vec3(Math.cos(g) * Math.sin(el) * r, Math.cos(el) * r, Math.sin(g) * Math.sin(el) * r);
	}

	static double acaso(int i, int k) {
		double v = Math.sin(i * 127.1 + k * 311.7) * 43758.5453;
		return v - Math.floor(v);
	}

	private static float some(float t, float a, float b) {
		return 1 - Math.clamp((t - a) / (b - a), 0f, 1f);
	}

	static Entity entidade(int id) {
		var n = Minecraft.getInstance().level;
		return n == null ? null : n.getEntity(id);
	}

	static double chao(Vec3 q) {
		var n = Minecraft.getInstance().level;
		double y = n == null ? Double.NaN : Cortes.chao(n, q.x, q.y, q.z, 6);
		return Double.isNaN(y) ? q.y : y;
	}

	/** O mesmo ponto, rente ao chão logo abaixo dele. */
	static Vec3 noChao(Vec3 q) {
		return new Vec3(q.x, chao(q) + 0.04, q.z);
	}

	private static int tom(int i, int j, double lx, double ly, double lz, double minimo) {
		double[] o = RELEVO[i];
		double d = o[j * 4] * lx + o[j * 4 + 1] * ly + o[j * 4 + 2] * lz;
		double claro = Math.clamp(d * 1.25 + 0.08, minimo, 1) * o[j * 4 + 3];
		return Pincel.misturar(0x070A1C, 0xF6F2E8, (float) Math.clamp(claro, 0, 1));
	}

	/** Uma lua inteira: esfera com relevo pintado, iluminada de um lado. Só as faces viradas para a câmera são desenhadas. */
	static void lua(Pincel p, Vec3 c, double r, Vec3 luz, double minimo, float a, double giro, int n) {
		if (a <= 0.02f || r <= 0.01) return;
		// Divisões da malha que cabem certinho na grade do relevo
		int passo = Math.max(1, GRADE / n);
		n = GRADE / passo;
		int m = n * 2;
		double cg = Math.cos(giro), sg = Math.sin(giro), lx = luz.x * cg + luz.z * sg, lz = luz.z * cg - luz.x * sg;
		Vec3[][] v = new Vec3[n + 1][m + 1];
		int[][] cor = new int[n + 1][m + 1];
		for (int i = 0; i <= n; i++) {
			double el = Math.PI * i / n, y = Math.cos(el), h = Math.sin(el);
			for (int j = 0; j <= m; j++) {
				double g = Math.TAU * j / m + giro, x = Math.cos(g) * h, z = Math.sin(g) * h;
				v[i][j] = new Vec3(c.x + x * r, c.y + y * r, c.z + z * r);
				cor[i][j] = Pincel.cor(tom(i * passo, j * passo, lx, luz.y, lz, minimo), a);
			}
		}
		for (int i = 0; i < n; i++) for (int j = 0; j < m; j++) {
			Vec3 q = v[i][j].add(v[i + 1][j + 1]).scale(0.5);
			if (q.subtract(c).dot(p.cam.subtract(q)) < -0.12 * r * r) continue;
			p.quad(v[i][j], cor[i][j], v[i + 1][j], cor[i + 1][j], v[i + 1][j + 1], cor[i + 1][j + 1], v[i][j + 1], cor[i][j + 1]);
		}
	}

	/** Foice de lua com volume. v aponta para o lado cheio do arco. */
	static void foice(Pincel p, Vec3 c, Vec3 u, Vec3 v, double r, double grossa, float a, boolean cheio) {
		if (a <= 0.02f) return;
		int n = 22;
		double abre = 2.25;
		Vec3 w = u.cross(v).normalize();
		if (w.dot(p.cam.subtract(c)) < 0) w = w.scale(-1);
		Vec3[] fora = new Vec3[n + 1], meio = new Vec3[n + 1], dentro = new Vec3[n + 1];
		for (int i = 0; i <= n; i++) {
			double f = 2.0 * i / n - 1, g = f * abre, larg = grossa * Math.pow(Math.cos(f * Math.PI / 2), 0.75);
			Vec3 radial = u.scale(Math.sin(g)).add(v.scale(Math.cos(g)));
			fora[i] = c.add(radial.scale(r));
			dentro[i] = c.add(radial.scale(r - larg));
			meio[i] = c.add(radial.scale(r - larg * 0.4)).add(w.scale(larg * 0.24));
		}
		for (int i = 0; i < n; i++) {
			if (cheio) {
				int branco = Pincel.cor(0xFFFFFF, a), prata = Pincel.cor(0xC6D2FF, a), fundo = Pincel.cor(0x4656B8, a);
				p.quad(fora[i], branco, fora[i + 1], branco, meio[i + 1], prata, meio[i], prata);
				p.quad(meio[i], prata, meio[i + 1], prata, dentro[i + 1], fundo, dentro[i], fundo);
			} else {
				p.fita(fora[i], fora[i + 1], grossa * 0.55, grossa * 0.55, 0x7890FF, a * 0.75f, a * 0.75f);
				p.fita(dentro[i], dentro[i + 1], grossa * 0.3, grossa * 0.3, 0x3A58FF, a * 0.5f, a * 0.5f);
			}
		}
	}

	/** Brilho de quatro pontas. */
	static void centelha(Pincel p, Vec3 c, double r, int cor, float a) {
		if (a <= 0.02f) return;
		Vec3 n = p.cam.subtract(c);
		if (n.lengthSqr() < 1.0e-6) return;
		Vec3[] b = Pincel.base(n.normalize());
		for (int i = 0; i < 4; i++) {
			Vec3 d = i % 2 == 0 ? b[0] : b[1];
			p.barra(c, c.add(d.scale((i < 2 ? 1 : -1) * r)), r * 0.09, 0, cor, a, a);
		}
		p.brilho(c, r * 0.45, cor, a * 0.7f);
	}

	/** Fitas de água que sobem em hélice e se abrem no topo. */
	static void pilar(Pincel p, Vec3 c, double raio, double alto, float t, float a, boolean cheio, int[] tinta) {
		if (a <= 0.02f || alto <= 0.05) return;
		// O corpo da coluna corre em faixas; as fitas se enrolam por fora dele
		if (cheio) Agua.coluna(p, c, raio * 0.8, alto * 0.98, t, 0.55, a, tinta);
		int fitas = 5, n = 11;
		for (int k = 0; k < fitas; k++) {
			Vec3[] v = new Vec3[n + 1];
			double[] w = new double[n + 1];
			for (int i = 0; i <= n; i++) {
				double h = (double) i / n, g = k * Math.TAU / fitas + h * 3.1 + t * 0.32, r = raio * (1.05 - 0.75 * h + 1.05 * h * h * h);
				v[i] = c.add(Math.cos(g) * r, alto * h, Math.sin(g) * r);
				w[i] = raio * 0.36 * Math.pow(Math.sin(Math.PI * Math.min(1, 0.12 + h * 0.88)), 0.7);
			}
			FogoCel.fitaCor(p, v, w, t, k, a, cheio, tinta);
		}
		if (!cheio) {
			p.fita(c, c.add(0, alto, 0), raio * 1.5, raio * 0.8, tinta[4], a * 0.5f, a * 0.3f);
			p.brilho(c.add(0, alto, 0), raio * 1.4, tinta[5], a * 0.4f);
		}
		for (int k = 0; k < 9; k++) {
			double g = k * Math.TAU / 9 + 0.3;
			FogoCel.linguaCor(p, c.add(Math.cos(g) * raio * 0.9, alto * 0.94, Math.sin(g) * raio * 0.9), new Vec3(Math.cos(g), 0.35, Math.sin(g)).normalize(), raio * 1.1, raio * 0.13, t, k, a, cheio, tinta);
		}
	}

	/** Coroa de respingos em volta de uma pancada na água. */
	static void coroa(Pincel p, Vec3 c, double raio, double alto, float t, float a, boolean cheio, int quantos) {
		for (int k = 0; k < quantos; k++) {
			double g = k * Math.TAU / quantos + acaso(k, 1) * 0.3, s = 0.75 + 0.5 * acaso(k, 2);
			Vec3 fora = new Vec3(Math.cos(g), 0, Math.sin(g));
			FogoCel.linguaCor(p, c.add(fora.scale(raio)), fora.scale(0.75).add(0, 1, 0).normalize(), alto * s, alto * 0.11, t, k, a, cheio, AGUA);
		}
	}

	private static void anelChao(Pincel p, Vec3 c, double r, double larg, int cor, float a) {
		if (r > 0.02 && a > 0.01f) p.anel(c.add(0, 0.06, 0), X, Z, Math.max(0, r - larg), r, cor, 0, a, 0, Math.TAU);
	}

	// ------------------------------------------------------------------ Onda de Prata

	static final class Onda extends Efeito {
		/** Corte da onda, de trás para a frente: rampa, crista, lábio que cai e a parede côncava. */
		private static final double[][] CORTE = {{-3.2, 0}, {-2.2, 0.55}, {-1.3, 1.4}, {-0.5, 2.3}, {0.3, 2.85}, {1.1, 2.9}, {1.65, 2.45}, {1.8, 1.95}, {1.15, 2.15}, {0.55, 1.7}, {0.4, 0.95}, {0.95, 0}};
		private static final int[] CORES = {0x0E2A86, 0x1A4CB8, 0x2A74E0, 0x58A8F4, 0xB8E6FF, 0xFFFFFF, 0xFFFFFF, 0xE4F6FF, 0x6FC0FF, 0x2C78E2, 0x1746B0, 0x0A2478};
		private static final int LADOS = 30;
		final Vec3 de, f, l;
		final double alcance;
		final int dura;
		final double[] alturas;

		Onda(Vec3 de, Vec3 f, double alcance) {
			super((int) (alcance / 0.85) + 14);
			this.de = de;
			this.f = f;
			this.l = new Vec3(-f.z, 0, f.x);
			this.alcance = alcance;
			this.dura = (int) (alcance / 0.85);
			alturas = new double[(int) alcance + 4];
			double y = de.y;
			for (int i = 0; i < alturas.length; i++) {
				y = chao(new Vec3(de.x + f.x * i, y, de.z + f.z * i));
				alturas[i] = y;
			}
			Tremor.bater(de, 0.3, 16);
		}

		private double piso(double x) {
			double q = Math.clamp(x, 0, alturas.length - 1.001);
			int i = (int) q;
			return alturas[i] + (alturas[i + 1] - alturas[i]) * (q - i);
		}

		@Override
		void tick(ClientLevel n) {
			if (idade >= dura) return;
			var r = n.getRandom();
			double x = 1 + idade * 0.85, larg = 2.6 + 4 * Math.min(1, idade / 14.0);
			for (int i = 0; i < 9; i++) {
				Vec3 q = de.add(f.scale(x + 1.4)).add(l.scale((r.nextDouble() * 2 - 1) * larg));
				n.addParticle(i % 3 == 0 ? ParticleTypes.CLOUD : ParticleTypes.SPLASH, q.x, piso(x) + r.nextDouble() * 2.6, q.z, f.x * 0.35, 0.15, f.z * 0.35);
			}
		}

		private Vec3 ponto(double x, double larg, double alto, double m, int k, float t) {
			double borda = 1 - Math.pow(Math.abs(m), 3), h = alto * (0.25 + 0.75 * borda) * (1 + 0.07 * Math.sin(m * 7 + t * 0.35));
			double frente = x + CORTE[k][0] * (0.5 + 0.5 * borda) * alto - m * m * 1.5 + 0.18 * Math.sin(m * 5 - t * 0.3);
			return new Vec3(de.x + f.x * frente + l.x * m * larg, piso(frente) + CORTE[k][1] * h + 0.03, de.z + f.z * frente + l.z * m * larg);
		}

		private static int tinta(double m, int k, float t, float a) {
			double fio = Math.pow(Math.max(0, Math.sin(m * 19 + Math.sin(k * 0.8 - t * 0.35) * 0.9)), 7) * 0.65;
			return Pincel.cor(Pincel.misturar(CORES[k], 0xE8F6FF, (float) fio), a * 0.94f);
		}

		private void forma(Pincel p, float t, boolean cheio) {
			double x = 1 + Math.min(t, dura) * 0.85, larg = 2.6 + 4 * Math.min(1, t / 14);
			double alto = Pincel.suave(t / 7) * 1.05 * (1 - 0.9 * Math.pow(Math.clamp((t - dura) / 12, 0, 1), 0.7));
			float a = some(t, dura + 2, vida);
			int n = CORTE.length;
			// Do lado mais longe da câmera para o mais perto, já que as camadas se cobrem na ordem do desenho
			boolean detras = p.cam.subtract(de.add(f.scale(x))).dot(f) < 0;
			for (int e = 0; e < n - 1; e++) {
				int k = detras ? n - 2 - e : e;
				for (int j = 0; j < LADOS; j++) {
					double m0 = 2.0 * j / LADOS - 1, m1 = 2.0 * (j + 1) / LADOS - 1;
					Vec3 q0 = ponto(x, larg, alto, m0, k, t), q1 = ponto(x, larg, alto, m1, k, t), q2 = ponto(x, larg, alto, m1, k + 1, t), q3 = ponto(x, larg, alto, m0, k + 1, t);
					if (cheio) {
						// Fios claros que sobem pela água
						p.quad(q0, tinta(m0, k, t, a), q1, tinta(m1, k, t, a), q2, tinta(m1, k + 1, t, a), q3, tinta(m0, k + 1, t, a));
					} else if (k == 4 || k == 5) p.fita(q0, q1, 0.7, 0.7, 0x5C9CFF, a * 0.4f, a * 0.4f);
				}
			}
			for (int j = 0; j < 26; j++) {
				// Espuma: tufos presos ao lábio, que caem para a frente
				double m = 2 * acaso(j, 1) - 1, cai = (acaso(j, 2) + t * 0.07) % 1;
				Vec3 o = ponto(x, larg, alto, m, 5, t).add(f.scale(cai * 1.3)).add(0, -cai * cai * 1.5 * alto, 0);
				double r = (0.13 + 0.2 * acaso(j, 3)) * (1 - cai * 0.6) * Math.min(1, alto);
				if (cheio) {
					Vec3[] b = Pincel.base(p.cam.subtract(o).normalize());
					p.disco(o, b[0], b[1], r, j % 3 == 0 ? 0xD4ECFF : 0xFFFFFF, a, a);
				} else p.brilho(o, r * 2.4, 0x9FCBFF, a * 0.35f);
			}
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			// O chão fica molhado por onde ela passa
			double x = Math.min(t, dura) * 0.85;
			for (int i = 0; i < (int) x; i++) {
				float a = some(t, i / 0.85f + 6, i / 0.85f + 26) * 0.4f * some(t, dura + 2, vida);
				double w0 = 2.4 + 3.6 * Math.min(1, i / 12.0), w1 = 2.4 + 3.6 * Math.min(1, (i + 1) / 12.0);
				Vec3 q0 = de.add(f.scale(i)), q1 = de.add(f.scale(i + 1));
				q0 = new Vec3(q0.x, piso(i) + 0.03, q0.z);
				q1 = new Vec3(q1.x, piso(i + 1) + 0.03, q1.z);
				int c = Pincel.cor(0x123A90, a), z = Pincel.cor(0x123A90, 0);
				p.quad(q0, c, q1, c, q1.add(l.scale(w1)), z, q0.add(l.scale(w0)), z);
				p.quad(q0, c, q1, c, q1.add(l.scale(-w1)), z, q0.add(l.scale(-w0)), z);
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			forma(p, t, false);
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			forma(p, t, true);
		}
	}

	// ------------------------------------------------------------------ Refluxo

	static final class Refluxo extends Efeito {
		private static final int SOBE = 18, CAI = 42;
		final Vec3 c;
		final double raio;

		Refluxo(Vec3 c, double raio) {
			super(60);
			this.c = c;
			this.raio = raio;
		}

		@Override
		void tick(ClientLevel n) {
			var r = n.getRandom();
			if (idade < SOBE) for (int i = 0; i < 6; i++) {
				double g = r.nextDouble() * Math.TAU, d = raio * (0.4 + 0.6 * r.nextDouble());
				n.addParticle(ParticleTypes.BUBBLE_POP, c.x + Math.cos(g) * d, c.y + 0.2, c.z + Math.sin(g) * d, -Math.cos(g) * 0.3, 0.02, -Math.sin(g) * 0.3);
			}
			if (idade == SOBE || idade == CAI) {
				Tremor.bater(c, idade == SOBE ? 0.55 : 0.4, 24);
				EfeitosJujutsu.detritos(n, c, 2.5, 30);
				for (int i = 0; i < 50; i++) n.addParticle(ParticleTypes.SPLASH, c.x + r.nextGaussian() * 2, c.y + 0.3, c.z + r.nextGaussian() * 2, r.nextGaussian() * 0.3, 0.6, r.nextGaussian() * 0.3);
			}
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			float a = Pincel.suave(t / 5) * some(t, CAI, vida);
			double r = t < SOBE ? raio * (1 - 0.55 * Math.pow(t / SOBE, 2)) : 3.6 + (t - SOBE) * 0.04;
			p.disco(c.add(0, 0.04, 0), X, Z, r, 0x07144E, a * 0.88f, 0);
		}

		private void redemoinho(Pincel p, float t, boolean cheio) {
			float a = Pincel.suave(t / 4) * some(t, SOBE - 1, SOBE + 4);
			for (int k = 0; k < 6; k++) {
				int n = 15;
				Vec3[] v = new Vec3[n + 1];
				double[] w = new double[n + 1];
				for (int i = 0; i <= n; i++) {
					double h = (double) i / n, r = raio * (1 - 0.92 * h) * (1 - 0.5 * Math.pow(Math.min(1, t / SOBE), 2)), g = k * Math.TAU / 6 + h * 3.4 + t * 0.2;
					v[i] = c.add(Math.cos(g) * r, 0.12 + 0.55 * h * h * Math.min(1, t / 12), Math.sin(g) * r);
					w[i] = 0.34 * Math.sin(Math.PI * Math.min(1, 0.1 + h * 0.85));
				}
				FogoCel.fitaCor(p, v, w, t, k, a, cheio, AGUA);
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			if (t < SOBE + 4) {
				redemoinho(p, t, false);
				for (int k = 0; k < 3; k++) {
					double f = (t / SOBE + k / 3.0) % 1;
					anelChao(p, c, raio * (1 - f), 0.5, 0x86B8FF, (float) f * 0.7f * some(t, SOBE - 2, SOBE + 1));
				}
			}
			if (t >= SOBE) coluna(p, t - SOBE, false);
		}

		/** A água puxada se junta numa esfera, que treme e some para dentro da coluna. */
		private void bola(Pincel p, float t) {
			double f = Math.clamp((t - 4) / (SOBE - 5), 0, 1), r = 1.7 * Math.pow(f, 0.6) * (1 - 0.75 * Math.pow(Math.clamp((t - SOBE + 2) / 3, 0, 1), 2));
			if (t > 4 && t < SOBE + 1) Agua.esfera(p, c.add(0, 0.5 + 1.5 * f, 0), r, t * 2, 0.8 + 1.6 * f, 1, false);
		}

		private void coluna(Pincel p, float s, boolean cheio) {
			double alto = 10 * Pincel.suave(s / 7) * (1 - Math.pow(Math.clamp((s - 17) / 8, 0, 1), 2) * 0.93);
			pilar(p, c, 1.5 + 0.35 * Math.sin(s * 0.3), alto, s, some(s, 21, 27), cheio, AGUA);
			coroa(p, c, 1.6 + s * 0.12, 2.6 * Pincel.suave(s / 4) * some(s, 7, 14), s, some(s, 6, 14), cheio, 12);
			float q = s - (CAI - SOBE);
			if (q > 0) coroa(p, c, 1 + q * 0.28, 2.4 * Math.sin(Math.PI * Math.min(1, q / 13)), q, some(q, 7, 14), cheio, 16);
			if (!cheio) {
				anelChao(p, c, 1 + 8 * Pincel.suave(s / 12), 1.1, 0xBFE4FF, some(s, 0, 12));
				if (q > 0) anelChao(p, c, 1 + 8 * Pincel.suave(q / 14), 0.9, 0x86B8FF, some(q, 0, 14));
			}
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			if (t < SOBE + 4) redemoinho(p, t, true);
			bola(p, t);
			if (t >= SOBE) coluna(p, t - SOBE, true);
		}
	}

	/** Coluna curta que levanta quem está no domínio. */
	static final class Pilar extends Efeito {
		final Vec3 c;

		Pilar(Vec3 c) {
			super(24);
			this.c = c;
		}

		private void forma(Pincel p, float t, boolean cheio) {
			pilar(p, c, 0.75, 5 * Pincel.suave(t / 6) * (1 - 0.8 * Math.pow(Math.clamp((t - 13) / 9, 0, 1), 2)), t, some(t, 16, 23), cheio, AGUA);
			coroa(p, c, 0.8 + t * 0.09, 1.5 * some(t, 5, 13), t, some(t, 6, 13), cheio, 9);
			if (!cheio) anelChao(p, c, 3.6 * Pincel.suave(t / 12), 0.6, 0xBFE4FF, some(t, 0, 13));
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			forma(p, t, false);
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			forma(p, t, true);
		}
	}

	// ------------------------------------------------------------------ Espelho d'Água

	static final class Espelho extends Efeito {
		final int dono;

		Espelho(int dono, int dura) {
			super(dura);
			this.dono = dono;
		}

		private void forma(Pincel p, float t, float pt, boolean cheio) {
			Entity e = entidade(dono);
			if (e == null) return;
			boolean fp = EfeitosJujutsu.primeiraPessoa(e);
			Vec3 n = e.getViewVector(pt), c = e.getEyePosition(pt).add(0, fp ? 0 : -0.25, 0).add(n.scale(fp ? 2.1 : 1.55));
			Vec3[] b = Pincel.base(n);
			float abre = Pincel.suave(t / 7) * some(t, vida - 6, vida), a = abre * (fp ? 0.45f : 1);
			double r = (fp ? 1.75 : 1.4) * abre;
			if (cheio) {
				// Um pedaço de noite: céu profundo, a lua refletida e a água parada que ondula por cima
				p.disco(c, b[0], b[1], r, 0x0C1C62, a * 0.5f, a * 0.8f);
				if (!fp) lua(p, c.add(b[1].scale(r * 0.3)).add(b[0].scale(Math.sin(t * 0.05) * 0.1)), r * 0.27, p.cam.subtract(c).normalize().add(b[0].scale(0.7)).normalize(), 0.12, a, t * 0.02, 24);
				for (int i = 0; i < 6; i++) {
					double y = -r * (0.18 + i * 0.12), meia = Math.sqrt(Math.max(0, r * r - y * y)) * (0.25 + 0.4 * acaso(i, 2)), x = Math.sin(t * 0.09 + i * 1.7) * 0.1;
					Vec3 q = c.add(b[1].scale(y)).add(b[0].scale(x));
					p.barra(q.subtract(b[0].scale(meia)), q, 0, 0.022, 0xDCE8FF, a * 0.8f, a * 0.8f);
					p.barra(q, q.add(b[0].scale(meia)), 0.022, 0, 0xDCE8FF, a * 0.8f, a * 0.8f);
				}
				p.anel(c, b[0], b[1], r * 0.965, r, 0xF4F7FF, a, a, 0, Math.TAU);
				p.anel(c, b[0], b[1], r, r * 1.07, 0x5A6EDC, a, a * 0.7f, 0, Math.TAU);
			} else {
				for (int i = 0; i < 3; i++) {
					double q = (t * 0.03 + i / 3.0) % 1;
					p.anel(c, b[0], b[1], r * q * 0.95, r * q * 0.95 + 0.05, 0x9FC8FF, a * (float) (1 - q) * 0.7f, 0, 0, Math.TAU);
				}
				p.anel(c, b[0], b[1], r * 1.02, r * 1.4, 0x5C80FF, a * 0.55f, 0, 0, Math.TAU);
				for (int i = 0; i < 8; i++) centelha(p, Pincel.ponto(c, b[0], b[1], r * 1.03, i * Math.TAU / 8 + t * 0.03), 0.13 + 0.07 * Math.sin(t * 0.2 + i * 2), 0xE8EEFF, a * 0.9f);
			}
			// Borda de água que gira em volta
			int m = 20;
			for (int k = 0; k < 2; k++) {
				Vec3[] v = new Vec3[m + 1];
				double[] w = new double[m + 1];
				for (int i = 0; i <= m; i++) {
					double h = (double) i / m, g = k * Math.PI + h * 2.7 + t * 0.12;
					v[i] = Pincel.ponto(c, b[0], b[1], r * (1.1 + 0.03 * Math.sin(h * 9 + t * 0.3)), g);
					w[i] = 0.075 * Math.sin(Math.PI * h);
				}
				FogoCel.fitaCor(p, v, w, t, k, a, cheio, AGUA);
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			forma(p, t, pt, false);
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			forma(p, t, pt, true);
		}
	}

	/** O golpe bate no espelho e volta. */
	static final class Devolve extends Efeito {
		final Vec3 c, dir;

		Devolve(Vec3 c, Vec3 dir) {
			super(14);
			this.c = c;
			this.dir = dir.normalize();
			Tremor.bater(c, 0.25, 10);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			Vec3[] b = Pincel.base(dir);
			for (int k = 0; k < 3; k++) {
				float s = t - k * 2;
				if (s > 0) p.anel(c, b[0], b[1], 1.5 * Pincel.suave(s / 9) - 0.12, 1.5 * Pincel.suave(s / 9), 0xCFE4FF, 0, some(s, 2, 10), 0, Math.TAU);
			}
			centelha(p, c, 1.5 * some(t, 1, 9), 0xFFFFFF, some(t, 2, 9));
			for (int i = 0; i < 12; i++) {
				Vec3 d = b[0].scale(acaso(i, 1) * 2 - 1).add(b[1].scale(acaso(i, 2) * 2 - 1)).add(dir.scale(0.7 + acaso(i, 3))).normalize();
				double q = 0.3 + 2.8 * Pincel.suave(t / 11) * (0.5 + acaso(i, 4));
				p.barra(c.add(d.scale(q)), c.add(d.scale(q + 0.5 * some(t, 2, 13))), 0.03, 0, i % 3 == 0 ? 0xFFFFFF : 0x86C4FF, some(t, 4, 13), some(t, 4, 13));
			}
		}
	}

	/**
	 * O espelho racha em volta da lua refletida, segura um instante e voa em cacos. Cada caco guarda o pedaço da imagem
	 * que estava nele: céu, borda ou lua.
	 */
	static final class Estilhaco extends Efeito {
		private static final int GOMOS = 11, ANEIS = 4, RACHA = 5;
		private static final double[] RAIOS = {0, 0.27, 0.55, 0.8, 1};
		final Vec3 c, dir, u, v;
		final float forca;

		Estilhaco(Vec3 c, Vec3 dir, int carga) {
			super(34);
			this.c = c;
			this.dir = dir.normalize();
			Vec3[] b = Pincel.base(this.dir);
			u = b[0];
			v = b[1];
			forca = Math.min(1, carga / 40f);
			Tremor.bater(c, 0.3 + 0.35 * forca, 16);
		}

		/** Vértice da rede de rachaduras, em raios do espelho; vizinhos usam o mesmo, então não há fresta antes de quebrar. */
		private double[] no(int anel, int gomo) {
			int g = gomo % GOMOS;
			double solto = anel == 0 || anel == ANEIS ? 0 : 0.09, r = RAIOS[anel] + (acaso(anel * 31 + g, 1) - 0.5) * solto * 1.6;
			double a = (g + (anel == 0 ? 0 : (acaso(anel * 17 + g, 2) - 0.5) * 0.62)) * Math.TAU / GOMOS;
			return new double[] {Math.cos(a) * r, Math.sin(a) * r};
		}

		private static int imagem(double x, double y, float a) {
			// A mesma cena do espelho inteiro: noite funda, com a lua acima do centro
			double lua = Math.sqrt(x * x + (y - 0.3) * (y - 0.3));
			int cor = lua < 0.3 ? 0xF4F1E6 : lua < 0.5 ? 0x7C94E8 : Pincel.misturar(0x1C3496, 0x0A1448, (float) Math.clamp(0.5 - y * 0.6, 0, 1));
			return Pincel.cor(cor, a);
		}

		private void caco(Pincel p, double[][] q, int id, float t, boolean cheio) {
			double mx = 0, my = 0;
			for (double[] k : q) {
				mx += k[0] / q.length;
				my += k[1] / q.length;
			}
			float s = Math.max(0, t - RACHA);
			double vel = 0.85 + 0.75 * acaso(id, 5), abre = 0.17 + 0.05 * acaso(id, 6), raio = 1.4 + 0.25 * forca;
			// Enquanto racha, os cacos só desencaixam; depois saem em leque
			double folga = 0.05 * Pincel.suave(t / RACHA), voa = 13.5 * vel * (1 - Math.exp(-s * 0.1));
			Vec3 m = c.add(u.scale(mx * raio * (1 + folga) + mx * voa * abre * 2)).add(v.scale(my * raio * (1 + folga) + my * voa * abre * 2)).add(dir.scale(voa + (acaso(id, 7) - 0.5) * 0.14 * Pincel.suave(t / RACHA))).add(0, -0.006 * s * s, 0);
			double gira = s * (0.16 + 0.22 * acaso(id, 8)) * (id % 2 == 0 ? 1 : -1);
			Vec3 eixo = u.scale(acaso(id, 9) - 0.5).add(v.scale(acaso(id, 10) - 0.5)).add(dir.scale(0.2)).normalize();
			float a = some(t, 20 + 8 * (float) acaso(id, 11), 33);
			if (a <= 0.02f) return;
			Vec3[] w = new Vec3[4];
			int[] cor = new int[4];
			for (int i = 0; i < 4; i++) {
				double[] k = q[Math.min(i, q.length - 1)];
				Vec3 r = u.scale((k[0] - mx) * raio).add(v.scale((k[1] - my) * raio));
				w[i] = m.add(rodar(r, eixo, gira));
				cor[i] = imagem(k[0], k[1], a * 0.94f);
			}
			if (cheio) {
				p.quad(w[0], cor[0], w[1], cor[1], w[2], cor[2], w[3], cor[3]);
				// Reflexo que varre o vidro enquanto ele gira
				double brilho = Math.pow(Math.abs(Math.sin(gira * 1.3 + id)), 8);
				if (brilho > 0.05) {
					int z = Pincel.cor(0xFFFFFF, a * (float) brilho * 0.85f), n = Pincel.cor(0xFFFFFF, 0);
					p.quad(w[0], z, w[1], n, w[2], z, w[3], n);
				}
				for (int i = 0; i < q.length; i++) p.barra(w[i], w[(i + 1) % q.length], 0.013, 0.013, 0xF6F9FF, a, a);
				return;
			}
			for (int i = 0; i < q.length; i++) p.fita(w[i], w[(i + 1) % q.length], 0.07, 0.07, 0x6C8CFF, a * 0.6f, a * 0.6f);
			if (s > 0) p.fita(m, m.subtract(dir.scale(Math.min(voa, 2.2) * some(s, 6, 20))), 0.1, 0.004, 0xA8BEFF, a * 0.7f, 0);
		}

		private static Vec3 rodar(Vec3 r, Vec3 e, double g) {
			return r.scale(Math.cos(g)).add(e.cross(r).scale(Math.sin(g))).add(e.scale(e.dot(r) * (1 - Math.cos(g))));
		}

		private void forma(Pincel p, float t, boolean cheio) {
			int id = 0;
			for (int k = 0; k < ANEIS; k++) for (int g = 0; g < GOMOS; g++) {
				double[] a0 = no(k, g), a1 = no(k, g + 1), b0 = no(k + 1, g), b1 = no(k + 1, g + 1);
				if (k == 0) caco(p, new double[][] {a0, b0, b1}, id++, t, cheio);
				else if (acaso(k * 13 + g, 12) < 0.55) {
					caco(p, new double[][] {a0, b0, b1}, id++, t, cheio);
					caco(p, new double[][] {a0, b1, a1}, id++, t, cheio);
				} else caco(p, new double[][] {a0, b0, b1, a1}, id++, t, cheio);
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			forma(p, t, false);
			float s = t - RACHA;
			p.brilho(c, 2.4 + forca, 0x8CA4FF, (s < 0 ? t / RACHA : some(s, 0, 9)) * 0.8f);
			if (s > 0) {
				for (int k = 0; k < 2; k++) p.anel(c, u, v, (2.8 + forca) * Pincel.suave((s - k * 2) / 10) - 0.2, (2.8 + forca) * Pincel.suave((s - k * 2) / 10), k == 0 ? 0xFFFFFF : 0x86A0FF, 0, some(s, 1 + k * 2, 11), 0, Math.TAU);
				centelha(p, c, 2.2 * some(s, 0, 7), 0xFFFFFF, some(s, 0, 7));
				for (int i = 0; i < 16; i++) {
					Vec3 d = u.scale(acaso(i, 31) - 0.5).add(v.scale(acaso(i, 32) - 0.5)).scale(0.7).add(dir).normalize();
					centelha(p, c.add(d.scale(13 * acaso(i, 33) * Pincel.suave(s / 16))), 0.22 + 0.14 * Math.sin(t * 0.8 + i), 0xE6EDFF, some(s, 9, 26));
				}
			}
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			forma(p, t, true);
		}
	}

	// ------------------------------------------------------------------ Passo de Fase

	/** No ponto de partida uma lua míngua até sumir; na chegada outra cresce. Um fio de foices liga as duas. */
	static final class Passo extends Efeito {
		final int dono;
		final Vec3 de, ate;

		Passo(int dono, Vec3 de, Vec3 ate) {
			super(24);
			this.dono = dono;
			this.de = de.add(0, 1, 0);
			this.ate = ate.add(0, 1, 0);
			Vec3 vai = ate.subtract(de);
			if (vai.lengthSqr() < 0.1) return;
			// O espaço quebra onde ela estava e se remonta onde ela aparece
			Visual.somar(new Vidro(this.de, vai, 1.15, 30, Vidro.QUEBRA, Vidro.LUNAR, 26));
			Visual.somar(new Vidro(this.ate, vai, 1.25, 30, Vidro.REMONTA, Vidro.LUNAR, 18));
		}

		private void forma(Pincel p, float t, boolean cheio) {
			Vec3 vai = ate.subtract(de);
			for (int k = 0; k < 2; k++) {
				Vec3 c = k == 0 ? de : ate, olha = p.cam.subtract(c).normalize(), l = olha.cross(CIMA).normalize();
				float q = Math.min(1, t / 9), a = k == 0 ? some(t, 7, 13) : some(t, 9, 17);
				double fase = (k == 0 ? 1 - q : q) * Math.PI, r = k == 0 ? 1.05 - 0.35 * q : 0.7 + 0.5 * q;
				if (cheio) lua(p, c.subtract(olha.scale(k == 0 ? 0 : 0.9)), r, olha.scale(-Math.cos(fase)).add(l.scale((k == 0 ? -1 : 1) * Math.sin(fase))), 0.04, a, k * 2.1, 32);
				else {
					p.brilho(c, 2.4, 0x7088FF, a * 0.55f);
					Vec3[] b = Pincel.base(olha);
					double e = 1.9 * Pincel.suave(t / 10);
					p.anel(c, b[0], b[1], Math.max(0, e - 0.16), e, 0xDCE6FF, 0, some(t, 2, 12), 0, Math.TAU);
				}
			}
			if (vai.lengthSqr() < 0.1) return;
			Vec3 d = vai.normalize();
			Vec3[] b = Pincel.base(d);
			int n = Math.max(3, (int) (vai.length() / 1.3));
			for (int i = 0; i < n; i++) {
				float s = t - i * 5f / n;
				if (s < 0) continue;
				double g = i * 1.1;
				foice(p, de.lerp(ate, (i + 0.5) / n), b[0].scale(Math.cos(g)).add(b[1].scale(Math.sin(g))), b[1].scale(Math.cos(g)).subtract(b[0].scale(Math.sin(g))), 0.75 * (1 - s * 0.04), 0.26, some(s, 2, 9), cheio);
			}
			if (!cheio) p.fita(de, ate, 0.3, 0.12, 0x9FB4FF, some(t, 1, 8) * 0.5f, some(t, 1, 9));
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			forma(p, t, false);
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			forma(p, t, true);
		}
	}

	// ------------------------------------------------------------------ Corrente Guiada

	/** Um rio que gira em volta dela, em três alturas, com o chão riscado pelas linhas da correnteza. */
	static final class Corrente extends Efeito {
		final int dono;

		private final Agua.Tanque lago = new Agua.Tanque(38, 13);

		@Override
		void tick(ClientLevel n) {
			Entity e = entidade(dono);
			if (e == null) return;
			lago.passo();
			double anda = new Vec3(e.getX() - e.xo, 0, e.getZ() - e.zo).length();
			if (idade % 5 == 0) lago.bater(0, 0, 0.9, -0.1 - Math.min(0.25, anda));
			if (idade % 9 == 4) lago.bater(Math.cos(idade * 1.3) * 3.6, Math.sin(idade * 1.3) * 3.6, 0.8, -0.16);
		}

		Corrente(int dono, int dura) {
			super(dura + 8);
			this.dono = dono;
		}

		private void forma(Pincel p, float t, float pt, boolean cheio) {
			Entity e = entidade(dono);
			if (e == null) return;
			Vec3 pes = e.getPosition(pt);
			float a = Pincel.suave(t / 10) * some(t, vida - 10, vida);
			// Em primeira pessoa os rios de cima ficam mais fracos, para não tapar a mira
			boolean fp = EfeitosJujutsu.primeiraPessoa(e);
			for (int k = 0; k < 5; k++) {
				int n = 15;
				boolean alto = k > 2;
				double r = alto ? 2.3 : 5.4 - k * 0.5, y = alto ? 0.9 + (k - 3) * 0.55 : 0.16 + k * 0.1, gira = t * (alto ? 0.16 : 0.09) * (k % 2 == 0 ? 1 : 1.25) + k * 2.2;
				Vec3[] v = new Vec3[n + 1];
				double[] w = new double[n + 1];
				for (int i = 0; i <= n; i++) {
					double h = (double) i / n, g = gira + h * (alto ? 2.1 : 2.6), q = r * Pincel.suave(t / 10) * (1 + 0.05 * Math.sin(h * 8 + t * 0.2));
					v[i] = pes.add(Math.cos(g) * q, y + 0.12 * Math.sin(h * 6 + t * 0.15 + k), Math.sin(g) * q);
					w[i] = (alto ? 0.1 : 0.2) * Math.sin(Math.PI * h);
				}
				FogoCel.fitaCor(p, v, w, t, k, a * (alto && fp ? 0.35f : 1), cheio, AGUA);
			}
			if (cheio) {
				// Três orbes de água acompanham a correnteza
				for (int k = 0; k < 3; k++) {
					double g = -t * 0.075 + k * Math.TAU / 3;
					Agua.esfera(p, pes.add(Math.cos(g) * 1.75 * a, 1.35 + 0.22 * Math.sin(t * 0.12 + k * 2), Math.sin(g) * 1.75 * a), (fp ? 0.2 : 0.3) * a, t + k * 40, 2, a, false);
				}
				return;
			}
			anelChao(p, pes, 6 * Pincel.suave(t / 10), 0.5, 0x7FC8FF, a * 0.6f);
			for (int k = 0; k < 14; k++) {
				double g = k * Math.TAU / 14 + t * 0.05 * (1 + k % 3 * 0.3), q = 2.8 + 2.8 * acaso(k, 4);
				Vec3 o = pes.add(Math.cos(g) * q, 0.08, Math.sin(g) * q), z = pes.add(Math.cos(g - 0.35) * q, 0.08, Math.sin(g - 0.35) * q);
				p.fita(o, z, 0.06, 0.004, 0xDCF0FF, a * 0.8f, 0);
			}
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			Entity e = entidade(dono);
			if (e != null) lago.desenhar(p, e.getPosition(pt).add(0, 0.07, 0), 6 * Pincel.suave(t / 10), e.getPosition(pt).add(4, 9, 5), 0x0C2A7C, 0x6CC0FF, 0xF4FAFF, 0.62f * some(t, vida - 10, vida), pt);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			forma(p, t, pt, false);
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			forma(p, t, pt, true);
		}
	}

	// ------------------------------------------------------------------ Lua Plena

	/** A lua cheia nasce atrás dos ombros e vai minguando: a fase mostra quanto tempo falta. */
	static final class Plena extends Efeito {
		final int dono;

		Plena(int dono, int dura) {
			super(dura);
			this.dono = dono;
		}

		@Override
		void tick(ClientLevel n) {
			Entity e = entidade(dono);
			if (e == null) return;
			if (idade == 0) {
				Tremor.bater(e.position(), 0.35, 14);
				Tremor.clarear(e.position(), 0xFFF0C0, 0.35f, 14);
			}
			var r = n.getRandom();
			if (idade % 2 == 0) n.addParticle(ParticleTypes.END_ROD, e.getX() + r.nextGaussian() * 0.6, e.getY() + r.nextDouble() * 1.8, e.getZ() + r.nextGaussian() * 0.6, 0, 0.05, 0);
		}

		private void forma(Pincel p, float t, float pt, boolean cheio) {
			Entity e = entidade(dono);
			if (e == null) return;
			Vec3 pes = e.getPosition(pt);
			double y = Math.toRadians(e.getViewYRot(pt)), falta = Math.clamp(1 - t / vida, 0, 1);
			Vec3 f = new Vec3(-Math.sin(y), 0, Math.cos(y)), o = pes.subtract(f.scale(1.15)).add(0, 1.75, 0), olha = p.cam.subtract(o).normalize(), l = olha.cross(CIMA).normalize();
			float a = Pincel.suave(t / 9) * some(t, vida - 6, vida);
			boolean fp = EfeitosJujutsu.primeiraPessoa(e);
			// O tempo é a própria fase: cheia no começo, nova no fim
			double fase = falta * Math.PI;
			if (!fp) {
				if (cheio) lua(p, o, 0.95 * a, olha.scale(-Math.cos(fase)).add(l.scale(Math.sin(fase))), 0.07, a, t * 0.01, 32);
				else {
					p.brilho(o, 3.1, 0xFFE9A8, a * (0.3f + 0.35f * (float) falta));
					Vec3[] b = Pincel.base(olha);
					p.anel(o, b[0], b[1], 1.22, 1.27, 0xFFF4D0, a * 0.8f, a * 0.8f, 0, Math.TAU * falta);
				}
			}
			for (int k = 0; k < 7; k++) {
				double g = k * Math.TAU / 7 + t * 0.09;
				FogoCel.linguaCor(p, pes.add(Math.cos(g) * 0.5, 0.05, Math.sin(g) * 0.5), new Vec3(Math.cos(g + 0.8) * 0.25, 1, Math.sin(g + 0.8) * 0.25).normalize(), 1.1 + 0.5 * acaso(k, 2), 0.09, t, k, a * (fp ? 0.4f : 0.9f), cheio, PRATA);
			}
			if (!cheio && t < 14) {
				anelChao(p, pes, 5 * Pincel.suave(t / 12), 0.9, 0xFFF0C0, some(t, 1, 13));
				centelha(p, o, 3 * some(t, 2, 12), 0xFFFFFF, some(t, 2, 12));
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			forma(p, t, pt, false);
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			forma(p, t, pt, true);
		}
	}

	/** O golpe escorre do corpo para o chão em ondas de lago. */
	static final class Dissipa extends Efeito {
		final Vec3 c;
		final double raio;

		Dissipa(Vec3 c, int dano) {
			super(18);
			this.c = c;
			raio = 2 + Math.min(30, dano) * 0.09;
		}

		private final java.util.List<float[]> golpe = new java.util.ArrayList<>();

		private void forma(Pincel p, float t, boolean cheio) {
			if (!cheio) {
				if (golpe.isEmpty()) golpe.add(new float[] {(float) (c.x + Math.cos(c.x * 9)), (float) c.y + 1.5f, (float) (c.z + Math.sin(c.x * 9)), 0});
				golpe.get(0)[3] = t;
				Agua.bolha(p, c.add(0, 0.95, 0), 1.05, 1.15, 0x8FB4FF, some(t, 7, 17), golpe, 0);
			}
			coroa(p, c, 0.45 + raio * 0.4 * Pincel.suave(t / 9), 0.8 * Math.sin(Math.PI * Math.min(1, 0.2 + t / 13)), t, some(t, 6, 13), cheio, 10);
			if (!cheio) for (int k = 0; k < 3; k++) if (t > k * 2.5f) anelChao(p, c, raio * Pincel.suave((t - k * 2.5f) / 11), 0.28, k == 0 ? 0xF0F6FF : 0x7FB4FF, some(t - k * 2.5f, 2, 12));
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			forma(p, t, false);
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			forma(p, t, true);
		}
	}

	// ------------------------------------------------------------------ Eclipse

	static final class Eclipse extends Efeito {
		private static final int FEIXE = 20, FIM = 54;
		final Vec3 c, sol;
		final double raio;

		Eclipse(Vec3 c, double raio) {
			super(84);
			this.c = c;
			this.raio = raio;
			sol = c.add(0, 17, 0);
		}

		@Override
		void tick(ClientLevel n) {
			Tremor.vinheta(0x050208, 0.5f * Math.min(1, idade / 14f) * some(idade, FIM, vida));
			if (idade == FEIXE) {
				Tremor.bater(c, 0.8, 50);
				Tremor.clarear(c, 0xFFE2B0, 0.7f, 50);
				EfeitosJujutsu.detritos(n, c, raio, 60);
			}
			if (idade > FEIXE && idade < FIM) {
				Tremor.bater(c, 0.09, 30);
				if (idade % 3 == 0) EfeitosJujutsu.detritos(n, c, raio * 0.8, 10);
				var r = n.getRandom();
				for (int i = 0; i < 5; i++) {
					double g = r.nextDouble() * Math.TAU;
					n.addParticle(ParticleTypes.END_ROD, c.x + Math.cos(g) * raio, c.y + r.nextDouble() * 2, c.z + Math.sin(g) * raio, 0, 0.25, 0);
				}
			}
			if (idade == FIM) {
				Tremor.bater(c, 0.9, 50);
				Tremor.clarear(c, 0xFFB45A, 0.6f, 40);
				EfeitosJujutsu.detritos(n, c, raio * 1.6, 90);
			}
		}

		private void astro(Pincel p, float t, boolean cheio) {
			float a = Pincel.suave(t / 8) * some(t, FIM + 4, vida - 6);
			Vec3 k = p.cam.subtract(sol).normalize();
			Vec3[] b = Pincel.base(k);
			double r = 3.4, cobre = Math.clamp(t / (FEIXE - 3), 0, 1);
			cobre = cobre * cobre * (3 - 2 * cobre);
			if (cheio) {
				Astros.solVivo(p, sol, r, a, t * 0.004);
				p.disco(sol.add(k.scale(r * 1.03)).add(b[0].scale(r * 2.05 * (1 - cobre))).add(b[1].scale(r * 0.5 * (1 - cobre))), b[0], b[1], r * 0.985, 0x050308, a, a);
				// O anel de diamante: o último ponto de luz que escapa
				float d = Pincel.suave((t - FEIXE + 6) / 5) * some(t, FEIXE + 1, FEIXE + 14);
				centelha(p, Pincel.ponto(sol, b[0], b[1], r, 2.4).add(k.scale(r * 1.05)), 4.5 * d, 0xFFFFFF, d);
				return;
			}
			p.brilho(sol, r * (2.4 + 0.8 * cobre), 0xFF9030, a * 0.75f);
			p.anel(sol, b[0], b[1], r * 0.96, r * 1.25, 0xFFF0C0, a, 0, 0, Math.TAU);
			Astros.proeminencias(p, sol, r, t * 3, a);
			// Coroa: pétalas de luz de comprimentos fixos, que respiram devagar
			for (int i = 0; i < 40; i++) {
				double g = i * Math.TAU / 40 + t * 0.004, l = r * (0.5 + 1.6 * acaso(i, 4) * (0.8 + 0.2 * Math.sin(t * 0.12 + i))) * (0.35 + 0.65 * cobre);
				p.fita(Pincel.ponto(sol, b[0], b[1], r * 0.97, g), Pincel.ponto(sol, b[0], b[1], r + l, g + 0.05 * Math.sin(i)), 0.34, 0.01, i % 3 == 0 ? 0xFFF0C8 : 0xFF9A3A, a * 0.75f, 0);
			}
		}

		private void feixe(Pincel p, float t, boolean cheio) {
			float s = t - FEIXE;
			if (s < 0) return;
			float a = some(t, FIM, FIM + 9);
			double larg = raio * Pincel.suave(s / 4) * (t > FIM ? some(t, FIM, FIM + 10) : 1), alto = sol.y - c.y;
			Vec3 topo = c.add(0, alto - 2.6, 0), base = c.add(0, alto * (1 - Math.min(1, s / 3)), 0);
			if (cheio) {
				p.barra(topo, base, 0.7, larg * 0.62, 0x080308, a * 0.93f, a * 0.93f);
				Vec3 l = p.cam.subtract(c).cross(CIMA).normalize();
				for (int e = -1; e <= 1; e += 2) {
					p.barra(topo.add(l.scale(e * 0.7)), base.add(l.scale(e * larg * 0.62)), 0.07, 0.16, 0xFFF6DC, a, a);
					p.barra(topo.add(l.scale(e * 0.85)), base.add(l.scale(e * larg * 0.74)), 0.05, 0.1, 0xFFA040, a, a);
				}
			} else {
				p.fita(topo, base, 2.6, larg * 1.7, 0xFF8020, a * 0.7f, a * 0.8f);
				p.fita(topo, base, 1.3, larg, 0xFFD080, a * 0.6f, a * 0.6f);
				p.brilho(base, larg * 1.5, 0xFFB050, a * 0.8f);
				for (int k = 0; k < 4; k++) {
					double f = (s * 0.08 + k / 4.0) % 1;
					anelChao(p, c, larg * (0.6 + 1.9 * f), 0.8, k % 2 == 0 ? 0xFFE0A0 : 0xFF8A30, a * (float) (1 - f));
				}
			}
			for (int k = 0; k < 4; k++) {
				int n = 14;
				Vec3[] v = new Vec3[n + 1];
				double[] w = new double[n + 1];
				for (int i = 0; i <= n; i++) {
					double h = (double) i / n, g = k * Math.TAU / 4 + h * 5 - t * 0.3, r = 0.9 + (larg * 0.95 - 0.9) * h;
					Vec3 o = topo.lerp(base, h);
					v[i] = o.add(Math.cos(g) * r, 0, Math.sin(g) * r);
					w[i] = 0.12 + 0.2 * h;
				}
				FogoCel.fitaCor(p, v, w, t, k, a, cheio, COROA);
			}
			for (int k = 0; k < 12; k++) {
				double g = k * Math.TAU / 12 + 0.2;
				Vec3 fora = new Vec3(Math.cos(g), 0, Math.sin(g));
				FogoCel.linguaCor(p, c.add(fora.scale(larg * 0.75)), fora.add(0, 0.75, 0).normalize(), larg * 0.8, larg * 0.09, t, k, a, cheio, COROA);
			}
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			p.disco(c.add(0, 0.05, 0), X, Z, raio * 2.4 * Pincel.suave(t / 16), 0x060208, 0.8f * some(t, FIM + 6, vida), 0);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			astro(p, t, false);
			feixe(p, t, false);
			float s = t - FIM;
			if (s > 0) {
				double r = raio * 3.2 * Pincel.suave(s / 14);
				anelChao(p, c, r, raio * 0.6, 0xFFD890, some(s, 1, 16));
				p.brilho(c.add(0, 1, 0), raio * 3 * some(s, 0, 12), 0xFFA040, some(s, 0, 12));
			}
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			feixe(p, t, true);
			astro(p, t, true);
		}
	}

	// ------------------------------------------------------------------ Queda da Lua

	static final class LuaCai extends Efeito {
		final Vec3 c, vem;
		final double lua, raio;
		final int desce;

		LuaCai(Vec3 c, double lua, double raio, int desce) {
			super(desce + 66);
			this.c = c;
			this.lua = lua;
			this.raio = raio;
			this.desce = desce;
			vem = new Vec3(-26, 74, 14);
		}

		private Vec3 centro(float t) {
			double f = Math.pow(Math.min(1, t / desce), 1.9);
			return c.add(vem.scale(1 - f)).add(0, lua * 0.35, 0);
		}

		@Override
		void tick(ClientLevel n) {
			Tremor.vinheta(0x02040E, 0.45f * Math.min(1, idade / 12f) * some(idade, desce, desce + 20));
			if (idade < desce) {
				Tremor.bater(c, 0.05 + 0.1 * idade / desce, 60);
				return;
			}
			if (idade == desce) {
				Tremor.bater(c, 1, 110);
				Tremor.clarear(c, 0xEAF0FF, 1, 90);
				EfeitosJujutsu.detritos(n, c, raio * 0.6, 160);
			}
			if (idade < desce + 26) {
				var r = n.getRandom();
				double d = raio * 1.5 * Pincel.suave((idade - desce) / 22f);
				for (int i = 0; i < 16; i++) {
					double g = r.nextDouble() * Math.TAU;
					n.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, c.x + Math.cos(g) * d, c.y + 0.6 + r.nextDouble() * 1.5, c.z + Math.sin(g) * d, Math.cos(g) * 0.12, 0.06, Math.sin(g) * 0.12);
				}
			}
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			float f = Math.min(1, t / desce);
			p.disco(c.add(0, 0.06, 0), X, Z, lua * (2.6 - 1.4 * f), 0x02040E, 0.9f * f * some(t, desce + 30, vida), 0);
		}

		private void corpo(Pincel p, float t, boolean cheio) {
			Vec3 o = centro(t), foge = vem.normalize();
			float a = Pincel.suave(t / 5);
			if (t < desce + 5) {
				double r = lua * (0.7 + 0.3 * Math.min(1, t / desce));
				Vec3[] b = Pincel.base(foge);
				for (int k = 0; k < 16; k++) {
					double g = k * Math.TAU / 16 + t * 0.03;
					Vec3 fora = b[0].scale(Math.cos(g)).add(b[1].scale(Math.sin(g)));
					FogoCel.linguaCor(p, o.add(fora.scale(r * 0.98)), foge.add(fora.scale(0.12)).normalize(), r * (1.7 + acaso(k, 3)) * some(t, desce - 1, desce + 4), r * 0.15, t, k, a, cheio, PRATA);
				}
				if (cheio) lua(p, o, r, foge.scale(-0.4).add(p.cam.subtract(o).normalize()).normalize(), 0.18, a, t * 0.035, 48);
				else {
					p.brilho(o, r * 2.5, 0x8098FF, a * 0.6f);
					// Arco aceso onde ela rasga o ar
					Vec3 frente = o.subtract(foge.scale(r * 0.25));
					for (int k = 0; k < 3; k++) p.anel(frente, b[0], b[1], r * (1.02 + k * 0.05), r * (1.16 + k * 0.12), 0xDCE6FF, a * 0.5f, 0, 0, Math.TAU);
				}
				return;
			}
			// Os pedaços sobem, giram e caem
			float s = t - desce - 5, q = some(t, vida - 16, vida);
			for (int i = 0; i < 46; i++) {
				double g = i * 2.39996, el = Math.acos(1 - 1.15 * (i + 0.5) / 46);
				Vec3 d = new Vec3(Math.cos(g) * Math.sin(el), Math.cos(el) + 0.25, Math.sin(g) * Math.sin(el)).normalize();
				double v = 0.45 + 0.55 * acaso(i, 2), tam = lua * (0.12 + 0.2 * acaso(i, 3));
				Vec3 m = o.add(d.scale(lua * 0.8 + s * v)).add(0, s * 0.18 - s * s * 0.021, 0);
				if (m.y < c.y - 1) continue;
				double gira = s * 0.16 * (acaso(i, 4) - 0.5) * 2 + i;
				Vec3[] b = Pincel.base(d);
				Vec3 u = b[0].scale(Math.cos(gira)).add(d.scale(Math.sin(gira))), w = b[1];
				if (!cheio) {
					if (i % 3 == 0) p.brilho(m, tam * 2, 0x8098FF, q * 0.35f);
					continue;
				}
				int claro = Pincel.cor(i % 4 == 0 ? 0xC4CCEA : 0xF6F4E8, q), escuro = Pincel.cor(0x5A648E, q);
				Vec3 z = u.cross(w).scale(tam * 0.4);
				Vec3 v0 = m.add(u.scale(tam)), v1 = m.add(w.scale(tam * 0.7)), v2 = m.subtract(u.scale(tam * 0.8)), v3 = m.subtract(w.scale(tam * 0.6));
				p.quad(v0, claro, v1, claro, v2, claro, v3, claro);
				p.quad(v0, escuro, v0.add(z), escuro, v1.add(z), escuro, v1, escuro);
				p.quad(v1, escuro, v1.add(z), escuro, v2.add(z), escuro, v2, escuro);
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			corpo(p, t, false);
			float f = Math.min(1, t / desce);
			if (t < desce) for (int k = 0; k < 3; k++) anelChao(p, c, raio * (1 - 0.3 * k) * (1.2 - 0.2 * f), 0.35, 0xBFCCFF, f * 0.8f);
			float s = t - desce;
			if (s < 0) return;
			for (int k = 0; k < 3; k++) if (s > k * 4) {
				double r = raio * (1.7 - k * 0.25) * Pincel.suave((s - k * 4) / 22);
				anelChao(p, c, r, raio * 0.3, k == 0 ? 0xFFFFFF : 0x90A8FF, some(s - k * 4, 3, 24));
				// A onda também tem altura
				float a = some(s - k * 4, 2, 18);
				for (int i = 0; i < 40 && k == 0; i++) {
					double g0 = i * Math.TAU / 40, g1 = (i + 1) * Math.TAU / 40, h = 4.5 * a;
					Vec3 q0 = c.add(Math.cos(g0) * r, 0, Math.sin(g0) * r), q1 = c.add(Math.cos(g1) * r, 0, Math.sin(g1) * r);
					int cor = Pincel.cor(0xB8C8FF, a * 0.6f), z = Pincel.cor(0xB8C8FF, 0);
					p.quad(q0, cor, q1, cor, q1.add(0, h, 0), z, q0.add(0, h, 0), z);
				}
			}
			p.fita(c, c.add(0, 60, 0), lua * 1.3 * some(s, 0, 15), lua * 0.5 * some(s, 0, 15), 0xC8D6FF, some(s, 0, 15), 0);
			p.brilho(c.add(0, 2, 0), raio * 1.6 * some(s, 0, 16), 0xDCE6FF, some(s, 0, 16));
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			corpo(p, t, true);
			float s = t - desce;
			if (s >= 0) coroa(p, c, lua + raio * 0.5 * Pincel.suave(s / 16), 7 * Math.sin(Math.PI * Math.min(1, 0.12 + s / 24)), s, some(s, 14, 24), true, 26);
		}
	}
}
