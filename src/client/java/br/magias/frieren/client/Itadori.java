package br.magias.frieren.client;

import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Efeitos do Itadori: energia azul nos punhos, sangue, alma e o preto e vermelho do Kokusen. */
final class Itadori {
	private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1), CIMA = new Vec3(0, 1, 0);
	private static final int AZUL = 0x4F9BFF, BRANCO = 0xFFFFFF, SANGUE = 0xD01028, ALMA = 0x8FF0E0;

	private Itadori() {
	}

	private static Entity entidade(int id) {
		var n = Minecraft.getInstance().level;
		return n == null ? null : n.getEntity(id);
	}

	private static Vec3 frente(Entity e, float pt) {
		double y = Math.toRadians(e.getViewYRot(pt));
		return new Vec3(-Math.sin(y), 0, Math.cos(y));
	}

	private static Vec3 lado(Vec3 olhar) {
		Vec3 l = olhar.cross(CIMA);
		return l.lengthSqr() < 1.0e-4 ? X : l.normalize();
	}

	private static double acaso(int i, int k) {
		double v = Math.sin(i * 127.1 + k * 311.7) * 43758.5453;
		return v - Math.floor(v);
	}

	/** Estrela de impacto virada para a câmera, com pontas tortas que trocam a cada quadro de desenho. */
	static void estrela(Pincel p, Vec3 c, double r, int pontas, float t, float a, int cor, int semente) {
		if (a <= 0.02f || r <= 0.02) return;
		Vec3 n = c.subtract(p.cam);
		if (n.lengthSqr() < 0.01) return;
		Vec3[] b = Pincel.base(n.normalize());
		int k = (int) (t / 1.5f) * 17 + semente * 31, z = Pincel.cor(cor, a);
		for (int i = 0; i < pontas; i++) {
			double g = (i + (acaso(i, k) - 0.5) * 0.5) * Math.TAU / pontas, larg = Math.TAU / pontas * 0.42, comp = r * (0.55 + 0.75 * acaso(i, k + 3));
			p.quad(c, z, Pincel.ponto(c, b[0], b[1], r * 0.26, g - larg), z, Pincel.ponto(c, b[0], b[1], comp, g), z, Pincel.ponto(c, b[0], b[1], r * 0.26, g + larg), z);
		}
	}

	/** Caixa com luz de desenho: cada face com uma cor cheia, só as que olham para a câmera. */
	private static void caixa(Pincel p, Vec3 c, Vec3[] e, double x, double y, double z, int[] tinta, float a) {
		double[] m = {x, y, z};
		for (int i = 0; i < 3; i++) for (int s = -1; s <= 1; s += 2) {
			Vec3 n = e[i].scale(s), o = c.add(n.scale(m[i]));
			if (n.dot(p.cam.subtract(o)) <= 0) continue;
			Vec3 u = e[(i + 1) % 3].scale(m[(i + 1) % 3]), v = e[(i + 2) % 3].scale(m[(i + 2) % 3]);
			int cor = Pincel.cor(n.y > 0.5 ? tinta[2] : n.y < -0.5 ? tinta[0] : i == 2 ? tinta[1] : Pincel.misturar(tinta[0], tinta[1], 0.55f), a);
			p.quad(o.add(u).add(v), cor, o.subtract(u).add(v), cor, o.subtract(u).subtract(v), cor, o.add(u).subtract(v), cor);
		}
	}

	/** Um punho de energia, fechado, na direção do golpe. */
	static void punho(Pincel p, Vec3 c, Vec3 dir, double esc, int[] tinta, float t, float a, boolean cheio) {
		if (a <= 0.02f) return;
		Vec3 l = lado(dir), u = l.cross(dir).normalize();
		Vec3[] e = {l, u, dir};
		if (!cheio) {
			p.brilho(c, esc * 1.7, tinta[4], a * 0.6f);
			p.fita(c.subtract(dir.scale(esc * 3.4)), c, esc * 0.2, esc * 0.8, tinta[5], 0, a * 0.7f);
			return;
		}
		boolean atras = p.cam.subtract(c).dot(dir) < 0;
		for (int passo = 0; passo < 2; passo++) {
			if (passo == 0 == atras) for (int k = 0; k < 4; k++) {
				// Os dedos, com o do meio um pouco à frente
				int q = p.cam.subtract(c).dot(l) > 0 ? k : 3 - k;
				caixa(p, c.add(l.scale((q - 1.5) * 0.25 * esc)).add(dir.scale((0.5 + (q == 1 || q == 2 ? 0.05 : 0)) * esc)).add(u.scale(0.1 * esc)), e, 0.115 * esc, 0.3 * esc, 0.15 * esc, tinta, a);
			} else {
				caixa(p, c.add(u.scale(-0.05 * esc)), e, 0.5 * esc, 0.42 * esc, 0.42 * esc, tinta, a);
				caixa(p, c.add(u.scale(-0.4 * esc)).add(dir.scale(0.32 * esc)), e, 0.36 * esc, 0.11 * esc, 0.2 * esc, tinta, a);
			}
		}
		for (int i = 0; i < 7; i++) {
			double g = i * Math.TAU / 7;
			FogoCel.linguaCor(p, c.subtract(dir.scale(esc * 0.4)).add(l.scale(Math.cos(g) * esc * 0.38)).add(u.scale(Math.sin(g) * esc * 0.34)), dir.scale(-1).add(l.scale(Math.cos(g) * 0.35)).add(u.scale(Math.sin(g) * 0.35)).normalize(), esc * (1.2 + 0.9 * acaso(i, 9)), esc * 0.17, t, i, a, true, tinta);
		}
	}

	/** Rajada Divergente: rastros de punho e, no fim, toda a energia de uma vez. */
	static final class Rajada extends Efeito {
		private static final int ESTOURO = 34;
		final int dono;

		Rajada(int dono) {
			super(54);
			this.dono = dono;
		}

		@Override
		void tick(ClientLevel n) {
			Entity e = entidade(dono);
			if (e == null) return;
			if (idade < 30 && idade % 3 == 1) Tremor.bater(e.position(), 0.16, 9);
			if (idade == ESTOURO) {
				Vec3 c = e.getEyePosition().add(0, -0.4, 0).add(e.getLookAngle().scale(2.6));
				Tremor.bater(c, 0.75, 14);
				Tremor.clarear(c, 0x9FCBFF, 0.35f, 10);
				EfeitosJujutsu.detritos(n, c, 3, 34);
			}
		}

		private void energia(Pincel p, float t, float pt, boolean cheio) {
			Entity e = entidade(dono);
			if (e == null) return;
			Vec3 f = e.getViewVector(pt), l = lado(f), c = l.cross(f).normalize(), o = e.getEyePosition(pt).add(0, -0.42, 0);
			for (int i = 0; i < 10; i++) {
				float s = t - i * 3;
				if (s < 0 || s > 7) continue;
				double lad = i % 2 == 0 ? 0.32 : -0.32;
				Vec3 de = o.add(l.scale(lad)).add(f.scale(0.5));
				Vec3 ate = o.add(f.scale(2.3)).add(l.scale((acaso(i, 1) - 0.5) * 1.1)).add(c.scale((acaso(i, 2) - 0.5) * 1));
				float a = some(s, 3, 7);
				int m = 7;
				Vec3[] v = new Vec3[m];
				double[] w = new double[m];
				for (int k = 0; k < m; k++) {
					double u = k / (m - 1.0);
					v[k] = de.lerp(ate, u * Pincel.suave(s / 2.5f)).add(c.scale(Math.sin(u * Math.PI) * (acaso(i, 3) - 0.5) * 0.5));
					w[k] = 0.02 + 0.13 * u * (1 - Math.max(0, u - 0.85) * 5);
				}
				FogoCel.fitaCor(p, v, w, t, i * 3, a * 0.8f, cheio, FogoCel.ENERGIA);
				punho(p, v[m - 1], ate.subtract(de).normalize(), 0.34 + 0.1 * acaso(i, 12), FogoCel.ENERGIA, t, a * 0.92f, cheio);
				if (s > 1.5f) estrela(p, ate, 0.95 * Pincel.suave((s - 1.5f) / 2), 9, t, some(s, 3, 6), cheio ? 0xF4FAFF : AZUL, i);
				if (!cheio) {
					double r = 0.2 + Pincel.suave(s / 5) * 0.75;
					Vec3[] b = Pincel.base(f);
					p.anel(ate, b[0], b[1], r, r + 0.09, 0xBFE0FF, a, 0, 0, Math.TAU);
					p.brilho(ate, 0.5, AZUL, a * 0.8f);
				}
			}
			// Toda a energia acumulada vira um punho gigante que atravessa o alvo
			float s = t - ESTOURO;
			if (s > -5 && s < 9) {
				double anda = Pincel.suave((s + 5) / 8);
				punho(p, o.subtract(f.scale(1.2)).add(f.scale(5.6 * anda)).add(0, 0.1, 0), f, 1.25, FogoCel.ENERGIA, t, Pincel.suave((s + 5) / 3) * some(s, 4, 9) * 0.9f, cheio);
			}
			if (s < 0) return;
			// A segunda onda, atrasada e muito maior
			Vec3 q = o.add(f.scale(2.6));
			float a = some(s, 7, 19);
			double r = Pincel.suave(s / 8);
			for (int i = 0; i < 18; i++) {
				double g = i * 2.39996;
				Vec3 fora = l.scale(Math.cos(g)).add(c.scale(Math.sin(g)));
				FogoCel.linguaCor(p, q.add(fora.scale(0.3 * r)), fora.add(f.scale(0.5 + acaso(i, 4))).normalize(), (1.3 + 1.7 * acaso(i, 5)) * r, 0.2 + 0.12 * acaso(i, 6), t, i, a, cheio, FogoCel.ENERGIA);
			}
			if (cheio) return;
			Vec3[] b = Pincel.base(f);
			for (int k = 0; k < 3; k++) {
				double e1 = Pincel.suave((s - k * 2) / 11) * (3.8 - k * 0.8);
				if (s > k * 2) p.anel(q.add(f.scale(k * 0.8)), b[0], b[1], e1, e1 + 0.3, k == 0 ? BRANCO : AZUL, some(s, 3, 15), 0, 0, Math.TAU);
			}
			p.brilho(q, 2.6, AZUL, a * 0.7f);
			estrela(p, q, 3.6 * Pincel.suave(s / 4), 13, t, some(s, 3, 9) * 0.8f, AZUL, 4);
			// Riscos de velocidade fechando no alvo
			for (int i = 0; i < 22; i++) {
				double g = acaso(i, 14) * Math.TAU, longe = 2.2 + 3 * acaso(i, 15);
				Vec3 d = l.scale(Math.cos(g)).add(c.scale(Math.sin(g)));
				p.fita(q.add(d.scale(longe)).add(f.scale(s * 0.5)), q.add(d.scale(longe * 1.5)).add(f.scale(s * 0.5)), 0.004, 0.06, 0xDDEEFF, some(s, 1, 9), 0);
			}
			p.brilho(q, 1, BRANCO, some(s, 0, 8));
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			energia(p, t, pt, false);
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			energia(p, t, pt, true);
		}
	}

	/** O giro do Chute Manji: dois crescentes de energia seguem o calcanhar. */
	static final class Giro extends Efeito {
		final int dono;

		Giro(int dono) {
			super(17);
			this.dono = dono;
		}

		private void arcos(Pincel p, float t, float pt, boolean cheio) {
			Entity e = entidade(dono);
			if (e == null) return;
			Vec3 f = frente(e, pt), l = new Vec3(-f.z, 0, f.x), c = e.getPosition(pt).add(0, 0.95, 0);
			float a = Pincel.suave((t - 2) / 3) * some(t, 12, vida);
			if (a <= 0) return;
			// O plano do giro tomba para a frente conforme ele desce
			double tomba = 0.35 + 0.75 * Pincel.suave((t - 4) / 7);
			Vec3 u = f.scale(Math.cos(tomba)).add(0, -Math.sin(tomba), 0);
			for (int j = 0; j < 2; j++) {
				int n = 18;
				Vec3[] v = new Vec3[n];
				double[] w = new double[n];
				for (int k = 0; k < n; k++) {
					double q = k / (n - 1.0), g = t * 0.95 - q * 2.9 + j * Math.PI;
					v[k] = c.add(l.scale(Math.cos(g) * 1.55)).add(u.scale(Math.sin(g) * 1.55));
					w[k] = 0.3 * Math.sin(Math.PI * Math.pow(1 - q, 1.6)) + 0.004;
				}
				FogoCel.fitaCor(p, v, w, t, j * 4, a, cheio, FogoCel.ENERGIA);
				if (!cheio) p.brilho(v[1], 0.6, AZUL, a * 0.7f);
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			arcos(p, t, pt, false);
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			arcos(p, t, pt, true);
		}
	}

	/** Chute Manji: o chão racha em volta do calcanhar. */
	static final class Chute extends Efeito {
		final Vec3 c;
		final double raio;
		final int semente;

		Chute(Vec3 c, double raio, int semente) {
			super(46);
			this.c = c.add(0, 0.05, 0);
			this.raio = raio;
			this.semente = semente;
			Tremor.bater(c, 0.9, 16);
		}

		@Override
		void tick(ClientLevel n) {
			if (idade == 0) EfeitosJujutsu.detritos(n, c, raio, 60);
			if (idade == 2) EfeitosJujutsu.detritos(n, c, raio * 0.6, 24);
		}

		private void fendas(Pincel p, float t, boolean escura) {
			Random r = new Random(semente * 31L + 7);
			float a = some(t, 22, vida);
			for (int i = 0; i < 11; i++) {
				double g = i * Math.TAU / 11 + r.nextDouble() * 0.4, vai = g;
				Vec3 q = c;
				double comp = raio * (0.7 + r.nextDouble() * 0.6) * Pincel.suave(t / 4) / 6;
				for (int k = 0; k < 6; k++) {
					vai += (r.nextDouble() - 0.5) * 1.1;
					Vec3 z = q.add(Math.cos(vai) * comp, 0, Math.sin(vai) * comp), l = z.subtract(q).cross(CIMA);
					if (l.lengthSqr() < 1.0e-8) continue;
					l = l.normalize();
					double w0 = (0.17 - k * 0.026) * (escura ? 1 : 2.6), w1 = (0.17 - (k + 1) * 0.026) * (escura ? 1 : 2.6);
					int d = Pincel.cor(escura ? 0x05060C : AZUL, a * (escura ? 0.95f : 0.75f)), f = escura ? d : Pincel.cor(AZUL, 0);
					p.quad(q, d, z, d, z.add(l.scale(w1)), f, q.add(l.scale(w0)), f);
					p.quad(q, d, z, d, z.subtract(l.scale(w1)), f, q.subtract(l.scale(w0)), f);
					q = z;
				}
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			fendas(p, t, false);
			for (int k = 0; k < 2; k++) {
				double e = Pincel.suave((t - k * 3) / 12) * raio * (1.5 - k * 0.4);
				if (t > k * 3) p.anel(c, X, Z, e, e + 0.55, k == 0 ? 0xDDEEFF : AZUL, some(t, 2, 14), 0, 0, Math.TAU);
			}
			p.brilho(c.add(0, 0.4, 0), raio * 0.8, AZUL, some(t, 1, 12) * 0.8f);
			p.brilho(c.add(0, 0.3, 0), raio * 0.3, BRANCO, some(t, 0, 7));
			rochas(p, t, false);
			// Cortina de poeira luminosa em volta da cratera
			for (int i = 0; i < 26; i++) {
				double g = i * Math.TAU / 26, r = raio * (0.9 + 0.5 * Pincel.suave(t / 14));
				Vec3 b = c.add(Math.cos(g) * r, 0, Math.sin(g) * r);
				p.fita(b, b.add(0, (1 + acaso(i, 27)) * Pincel.suave(t / 6), 0), 0.5, 0.2, 0x8FC4FF, some(t, 2, 17) * 0.4f, 0);
			}
			chamas(p, t, false);
		}

		private void chamas(Pincel p, float t, boolean cheio) {
			float a = some(t, 6, 18);
			if (a <= 0) return;
			for (int i = 0; i < 16; i++) {
				double g = i * Math.TAU / 16 + acaso(i, 7) * 0.3;
				Vec3 d = new Vec3(Math.cos(g), 0, Math.sin(g));
				FogoCel.linguaCor(p, c.add(d.scale(raio * (0.25 + 0.5 * Pincel.suave(t / 9)))), d.scale(0.75).add(0, 1, 0).normalize(), (0.9 + 1.4 * acaso(i, 8)) * Pincel.suave(t / 5), 0.16, t, i, a, cheio, FogoCel.ENERGIA);
			}
		}

		/** Lascas de rocha que saltam do chão, com a borda acesa, e afundam de novo. */
		private void rochas(Pincel p, float t, boolean cheio) {
			float sobe = Pincel.suave(t / 4) * some(t, 26, vida);
			if (sobe <= 0.02f) return;
			for (int i = 0; i < 14; i++) {
				double g = i * Math.TAU / 14 + acaso(i + semente, 21) * 0.35, longe = raio * (0.55 + 0.45 * acaso(i + semente, 22)), alto = (0.7 + 1.5 * acaso(i + semente, 23)) * sobe * (0.5 + longe / raio * 0.6);
				Vec3 d = new Vec3(Math.cos(g), 0, Math.sin(g)), l = new Vec3(-d.z, 0, d.x), o = c.add(d.scale(longe)), topo = o.add(d.scale(alto * 0.55)).add(0, alto, 0);
				double w = 0.26 + 0.2 * acaso(i, 24);
				Vec3 a0 = o.add(l.scale(w)), a1 = o.subtract(l.scale(w)), a2 = o.add(d.scale(w * 1.3)), a3 = o.subtract(d.scale(w * 0.8));
				if (!cheio) {
					p.fita(a3, topo, 0.12, 0.05, AZUL, some(t, 6, 24), some(t, 6, 24) * 0.7f);
					continue;
				}
				Vec3[][] faces = {{a3, a0}, {a1, a3}, {a0, a2}, {a2, a1}};
				int[] tons = {0x5A6070, 0x3E4450, 0x2C303A, 0x22252E};
				for (int k = 0; k < 4; k++) {
					Vec3 nf = faces[k][1].subtract(faces[k][0]).cross(topo.subtract(faces[k][0]));
					if (nf.dot(faces[k][0].subtract(o)) < 0) nf = nf.scale(-1);
					if (nf.dot(p.cam.subtract(faces[k][0])) <= 0) continue;
					int z = Pincel.cor(tons[k], 1);
					p.quad(faces[k][0], z, faces[k][1], z, topo, z, faces[k][0], z);
				}
			}
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			fendas(p, t, true);
			rochas(p, t, true);
			chamas(p, t, true);
			estrela(p, c.add(0, 0.5, 0), raio * 0.55 * Pincel.suave(t / 3), 11, t, some(t, 1, 6), 0xF4FAFF, 3);
		}
	}

	/** Sangue juntando entre as palmas. */
	static final class SangueCarga extends Efeito {
		private static final int PREPARO = 16;
		final int dono;

		SangueCarga(int dono) {
			super(PREPARO + 3);
			this.dono = dono;
		}

		private void sangue(Pincel p, float t, float pt, boolean cheio) {
			Entity e = entidade(dono);
			if (e == null) return;
			Vec3 pes = e.getPosition(pt), f = frente(e, pt), l = new Vec3(-f.z, 0, f.x);
			Vec3 c = pes.add(0, 1.22, 0).add(f.scale(0.52)).add(l.scale(0.05));
			float a = some(t, PREPARO - 1, vida);
			for (int j = 0; j < 9; j++) {
				double g = j * 2.39996, vem = Pincel.suave((t - j * 0.5f) / 10);
				Vec3 fora = l.scale(Math.cos(g)).add(0, Math.sin(g) * 0.9, 0).add(f.scale(0.4 * Math.sin(g * 1.7)));
				Vec3 lat = fora.cross(f).normalize();
				int n = 9;
				Vec3[] v = new Vec3[n];
				double[] w = new double[n];
				for (int k = 0; k < n; k++) {
					double u = k / (n - 1.0), longe = 0.08 + u * 0.9 * (1 - vem * 0.75);
					v[k] = c.add(fora.scale(longe)).add(lat.scale(Math.sin(u * 5 + t * 0.6 + j) * 0.1 * u));
					w[k] = 0.05 * (1 - u) * Pincel.suave(t / 5);
				}
				FogoCel.fitaCor(p, v, w, t, j, a, cheio, FogoCel.RUBRO);
			}
			double r = (0.05 + 0.13 * Math.min(1, t / PREPARO)) * (1 + 0.08 * Math.sin(t * 2.2));
			if (cheio) {
				p.brilho(c, r * 1.05, 0x4A000A, a);
				p.brilho(c.add(0, r * 0.25, 0), r * 0.5, 0xE02840, a);
			} else p.brilho(c, r * 4, SANGUE, a * 0.8f);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			sangue(p, t, pt, false);
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			sangue(p, t, pt, true);
		}
	}

	/** Sangue Perfurante: acompanha a mira de quem dispara. */
	static final class Sangue extends Efeito {
		private static final int DURA = 21;
		final int dono;
		private double alcance = 4, antes = 4;
		private boolean bateu;

		Sangue(int dono) {
			super(DURA + 7);
			this.dono = dono;
			Entity e = entidade(dono);
			if (e != null) Tremor.bater(e.position(), 0.55, 16);
		}

		@Override
		void tick(ClientLevel n) {
			Entity e = entidade(dono);
			if (e == null || idade > DURA) return;
			Vec3 d = e.getLookAngle(), o = e.getEyePosition().add(0, -0.35, 0).add(d.scale(0.8));
			var toque = n.clip(new net.minecraft.world.level.ClipContext(o, o.add(d.scale(60)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, e));
			double max = toque.getLocation().distanceTo(o);
			antes = alcance;
			alcance = Math.min(max, 12 + idade * 12);
			bateu = max < 59.5 && alcance >= max - 0.1;
			Tremor.bater(e.position(), 0.07, 14);
			var r = n.getRandom();
			for (int i = 0; i < 4; i++) {
				Vec3 q = o.add(d.scale(alcance * r.nextDouble()));
				n.addParticle(new DustParticleOptions(0xB00818, 1.1f), q.x, q.y, q.z, r.nextGaussian() * 0.05, -0.05, r.nextGaussian() * 0.05);
			}
			if (bateu && idade % 2 == 0) EfeitosJujutsu.detritos(n, toque.getLocation(), 1, 7);
		}

		private void jato(Pincel p, float t, float pt, boolean cheio) {
			Entity e = entidade(dono);
			if (e == null) return;
			Vec3 d = e.getViewVector(pt), o = e.getEyePosition(pt).add(0, -0.35, 0).add(d.scale(1.05));
			Vec3[] b = Pincel.base(d);
			double comp = antes + (alcance - antes) * pt;
			float a = some(t, DURA, vida), fino = 0.35f + 0.65f * a;
			int n = 26;
			Vec3[] v = new Vec3[n];
			double[] w = new double[n];
			for (int k = 0; k < n; k++) {
				double u = Math.pow(k / (n - 1.0), 1.7), s = u * comp;
				v[k] = o.add(d.scale(s)).add(b[0].scale(Math.sin(s * 1.4 - t * 1.9) * 0.025)).add(b[1].scale(Math.cos(s * 1.1 - t * 1.6) * 0.025));
				w[k] = (0.1 + u * 0.14) * fino * (1 + 0.25 * Math.sin(s * 2.2 - FogoCel.quadro(t) * 1.4));
			}
			FogoCel.fitaCor(p, v, w, t, 1, a, cheio, FogoCel.RUBRO);
			// Dois fios trançados em volta do jato
			for (int j = 0; j < 2; j++) {
				Vec3[] x = new Vec3[n];
				double[] y = new double[n];
				for (int k = 0; k < n; k++) {
					double u = Math.pow(k / (n - 1.0), 1.7), s = u * comp;
					x[k] = Pincel.ponto(o.add(d.scale(s)), b[0], b[1], 0.16 + u * 0.3, j * Math.PI + s * 1.1 - t * 1.1);
					y[k] = 0.02 + 0.012 * Math.sin(s + j);
				}
				FogoCel.fitaCor(p, x, y, t, j + 4, a, cheio, FogoCel.RUBRO);
			}
			// Lâminas de sangue giram em volta do cano, como uma broca
			for (int j = 0; j < 4; j++) {
				int q = 9;
				Vec3[] x = new Vec3[q];
				double[] y = new double[q];
				for (int k = 0; k < q; k++) {
					double u = k / (q - 1.0);
					x[k] = Pincel.ponto(o.add(d.scale(0.2 + u * 2.6)), b[0], b[1], 0.75 * Math.sin(Math.PI * (0.15 + u * 0.8)), j * Math.TAU / 4 + u * 2.4 - t * 0.75);
					y[k] = 0.1 * Math.sin(Math.PI * u) + 0.004;
				}
				FogoCel.fitaCor(p, x, y, t, j + 11, a * 0.95f, cheio, FogoCel.RUBRO);
			}
			// Gotas soltas pelo caminho
			for (int i = 0; i < 26; i++) {
				double u = (acaso(i, 31) + t * 0.05) % 1, g = acaso(i, 32) * Math.TAU, r = 0.15 + 0.6 * acaso(i, 33);
				Vec3 q = Pincel.ponto(o.add(d.scale(u * Math.min(26, comp))), b[0], b[1], r, g + t * 0.2);
				if (cheio) p.barra(q, q.add(d.scale(0.22)), 0.05, 0.004, i % 3 == 0 ? 0xF0304A : 0x8A0014, a, a);
			}
			if (bateu) estrela(p, o.add(d.scale(comp)), 1.5, 11, t, a, cheio ? 0x8A0014 : SANGUE, 2);
			estrela(p, o, 0.9 * some(t, 0, 7), 9, t, some(t, 1, 6), cheio ? 0xFFE0E0 : SANGUE, 7);
			// O tranco na saída e o respingo onde bate
			for (int i = 0; i < 8; i++) {
				double g = i * Math.TAU / 8 + t * 0.2;
				Vec3 fora = b[0].scale(Math.cos(g)).add(b[1].scale(Math.sin(g)));
				FogoCel.linguaCor(p, o, fora.add(d.scale(0.5)).normalize(), 0.5, 0.05, t, i, a * some(t, 3, 12), cheio, FogoCel.RUBRO);
				if (bateu) FogoCel.linguaCor(p, o.add(d.scale(comp)), fora.subtract(d.scale(0.8)).normalize(), 0.8 + 0.7 * acaso(i, (int) (t / 3)), 0.09, t, i + 9, a, cheio, FogoCel.RUBRO);
			}
			if (cheio) return;
			for (int k = 0; k < 4; k++) {
				double u = (t * 0.09 + k / 4.0) % 1, r = 0.25 + u * 0.9;
				p.anel(o.add(d.scale(1 + u * Math.min(14, comp))), b[0], b[1], r, r + 0.06, 0xFF4058, a * (float) (1 - u), 0, 0, Math.TAU);
			}
			p.brilho(o, 0.8, SANGUE, a * 0.8f);
			if (bateu) p.brilho(o.add(d.scale(comp)), 1.3, SANGUE, a * 0.8f);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			jato(p, t, pt, false);
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			jato(p, t, pt, true);
		}
	}

	/** Golpe na Alma: a alma sai pelas costas, racha e volta com um tranco. */
	static final class Alma extends Efeito {
		private static final int VOLTA = 9;
		final Vec3 pes, dir;
		final double altura;
		/** A imagem de quem levou o golpe, na pose em que estava. */
		private final Fantasma imagem;

		Alma(Vec3 pes, Vec3 dir, double altura, int alvo) {
			super(30);
			this.imagem = Fantasma.de(alvo);
			this.pes = pes;
			this.dir = new Vec3(dir.x, 0, dir.z).lengthSqr() < 1.0e-4 ? Z : new Vec3(dir.x, 0, dir.z).normalize();
			this.altura = altura;
			Tremor.bater(pes, 0.5, 10);
		}

		@Override
		void tick(ClientLevel n) {
			if (idade == VOLTA) {
				Tremor.bater(pes, 0.7, 12);
				Tremor.clarear(pes, 0xBFFFF4, 0.3f, 9);
			}
		}

		private double fora(float t) {
			return t < VOLTA ? Pincel.suave(t / 5) * (1 - 0.12 * Math.max(0, t - 5) / 4) : Math.max(0, 0.88 - (t - VOLTA) * 0.45);
		}

		/** Um membro da alma: fita que afina na ponta e ondula, como fumaça presa a um corpo. */
		private void membro(Pincel p, Vec3 de, Vec3 ate, Vec3 l, double w0, double w1, float t, int s, float a, boolean cheio) {
			int n = 8;
			Vec3[] v = new Vec3[n];
			double[] w = new double[n];
			for (int k = 0; k < n; k++) {
				double u = k / (n - 1.0);
				v[k] = de.lerp(ate, u).add(l.scale(Math.sin(u * 4 - t * 0.55 + s) * 0.05 * u * altura));
				w[k] = (w0 + (w1 - w0) * u) * altura;
			}
			FogoCel.fitaCor(p, v, w, t, s, a, cheio, FogoCel.ESPIRITO);
		}

		/** A alma é o próprio mob ou jogador, arrancado para trás, com ecos ligando-a ao corpo. */
		@Override
		void modelo(net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext ctx, float t, float pt) {
			if (imagem == null) return;
			float a = some(t, VOLTA, VOLTA + 4);
			double longe = fora(t) * (1.3 + altura * 0.25);
			float pulsa = 1 + 0.03f * (float) Math.sin(t * 1.9);
			for (int k = 1; k < 4; k++) imagem.desenhar(ctx, pes.add(dir.scale(longe * k / 4)), dir, 14 * k / 4.0 * fora(t), 1, 0x2FA898, a * 0.16f);
			imagem.desenhar(ctx, pes.add(dir.scale(longe)).add(0, 0.12 * fora(t), 0), dir, 16 * fora(t), pulsa, ALMA, a * 0.82f);
			// Na volta ela bate no corpo e acende
			if (t >= VOLTA) imagem.desenhar(ctx, pes, dir, 0, 1 + 0.05f * (t - VOLTA), 0xD8FFF8, some(t, VOLTA + 1, VOLTA + 9) * 0.6f);
		}

		/** Fogo-fátuo em volta da imagem e a rachadura no peito dela. */
		private void aura(Pincel p, float t, float a, boolean cheio) {
			double longe = fora(t) * (1.3 + altura * 0.25), h = altura;
			Vec3 o = pes.add(dir.scale(longe)), l = dir.cross(CIMA).normalize();
			for (int i = 0; i < 9; i++) {
				double g = i * Math.TAU / 9, r = 0.24 + 0.1 * h;
				Vec3 fora = l.scale(Math.cos(g)).add(dir.scale(Math.sin(g)));
				FogoCel.linguaCor(p, o.add(fora.scale(r)).add(dir.scale(0.2 * h * acaso(i, 41))).add(0, h * (0.1 + 0.8 * acaso(i, 41)), 0), CIMA.add(fora.scale(0.3)).add(dir.scale(0.25)).normalize(), h * (0.14 + 0.14 * acaso(i, 42)), 0.028 * h, t, i, a * 0.55f, cheio, FogoCel.ESPIRITO);
			}
			if (!cheio || t < 3) return;
			Random r = new Random(9);
			Vec3 lado = o.subtract(p.cam).multiply(1, 0, 1).cross(CIMA);
			lado = lado.lengthSqr() < 1.0e-6 ? X : lado.normalize();
			Vec3 peito = o.add(dir.scale(0.2 * h)).add(0, 0.72 * h, 0), antes = peito.add(lado.scale(-0.14 * h)).lerp(p.cam, 0.12);
			for (int i = 1; i <= 7; i++) {
				Vec3 z = peito.add(lado.scale((-0.14 + i * 0.045 + (r.nextDouble() - 0.5) * 0.12) * h)).add(0, -i * 0.055 * h, 0).lerp(p.cam, 0.12);
				p.barra(antes, z, 0.03, 0.022, 0x02201E, a, a);
				antes = z;
			}
		}

		private void espirito(Pincel p, float t, float a, boolean cheio) {
			if (a <= 0.02f) return;
			if (imagem != null) {
				aura(p, t, a, cheio);
				return;
			}
			double longe = fora(t) * 1.7, h = altura;
			Vec3 o = pes.add(dir.scale(longe)), l = o.subtract(p.cam).multiply(1, 0, 1).cross(CIMA);
			l = l.lengthSqr() < 1.0e-6 ? X : l.normalize();
			// O corpo da alma pende para trás, puxado pelo soco
			Vec3 tras = dir.scale(0.16 * h), ombro = o.add(0, 0.76 * h, 0).add(tras), bacia = o.add(0, 0.42 * h, 0);
			for (int s = -1; s <= 1; s += 2) {
				membro(p, bacia.add(l.scale(s * 0.07 * h)), o.add(l.scale(s * 0.13 * h)).add(0, 0.02 * h, 0).subtract(tras), l, 0.075, 0.012, t, s + 3, a, cheio);
				membro(p, ombro.add(l.scale(s * 0.15 * h)), ombro.add(l.scale(s * 0.34 * h)).add(0, -0.2 * h, 0).subtract(dir.scale(0.3 * h)), l, 0.055, 0.012, t, s + 7, a, cheio);
			}
			membro(p, ombro.add(0, 0.05 * h, 0), bacia, l, 0.16, 0.11, t, 11, a, cheio);
			Vec3 cabeca = ombro.add(0, 0.16 * h, 0).add(tras.scale(0.4));
			Vec3[] b = Pincel.base(cabeca.subtract(p.cam).normalize());
			if (cheio) {
				p.disco(cabeca, b[0], b[1], 0.115 * h, 0x35B8AA, a, a);
				p.disco(cabeca.lerp(p.cam, 0.004), b[0], b[1], 0.08 * h, 0xA8FFF0, a, a);
			} else p.brilho(cabeca, 0.3 * h, ALMA, a * 0.5f);
			for (int i = 0; i < 6; i++) FogoCel.linguaCor(p, cabeca.add(l.scale((i - 2.5) * 0.03 * h)), CIMA.add(dir.scale(0.7)).add(l.scale((i - 2.5) * 0.12)).normalize(), (0.18 + 0.1 * acaso(i, 11)) * h, 0.03 * h, t, i + 20, a, cheio, FogoCel.ESPIRITO);
			if (!cheio || t < 3) return;
			// A rachadura no peito
			Random r = new Random(9);
			Vec3 antes = ombro.add(l.scale(-0.12 * h));
			for (int i = 1; i <= 6; i++) {
				Vec3 z = ombro.add(l.scale((-0.12 + i * 0.04 + (r.nextDouble() - 0.5) * 0.09) * h)).add(0, -i * 0.055 * h, 0).lerp(p.cam, 0.01);
				p.barra(antes, z, 0.028, 0.02, 0x02201E, a, a);
				antes = z;
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			float a = some(t, VOLTA + 2, VOLTA + 9);
			double longe = fora(t) * 1.7;
			// De perto, em primeira pessoa, o clarão não pode tapar a tela
			float perto = p.cam.distanceTo(pes.add(0, altura * 0.6, 0)) < 3.6 ? 0.3f : 1;
			espirito(p, t, a, false);
			Vec3 c = pes.add(0, altura * 0.6, 0), alma = c.add(dir.scale(longe));
			// Fios que ainda prendem a alma ao corpo
			for (int i = 0; i < 9; i++) {
				Vec3 d = new Vec3(0, (acaso(i, 1) - 0.5) * altura * 0.8, 0).add(dir.cross(CIMA).scale((acaso(i, 2) - 0.5) * 0.6));
				Vec3 meio = c.lerp(alma, 0.5).add(d.scale(0.8)).add(0, Math.sin(t * 0.8 + i) * 0.08, 0);
				p.fita(c.add(d), meio, 0.05, 0.02, ALMA, a * 0.8f, a * 0.6f);
				p.fita(meio, alma.add(d), 0.02, 0.05, ALMA, a * 0.6f, a * 0.8f);
			}
			Vec3[] b = Pincel.base(dir);
			double r0 = Pincel.suave(t / 8) * 1.8;
			p.anel(c, b[0], b[1], r0, r0 + 0.16, 0xD8FFF8, some(t, 1, 9), 0, 0, Math.TAU);
			float s = t - VOLTA;
			if (s < 0) return;
			double r = Pincel.suave(s / 10) * 3.4;
			p.anel(c, b[0], b[1], r, r + 0.35, ALMA, some(s, 2, 12), 0, 0, Math.TAU);
			p.brilho(c, 1.8, 0x50E0D0, some(s, 1, 12) * 0.8f * perto);
			p.brilho(c, 0.7, BRANCO, some(s, 0, 6) * perto);
			estrela(p, c, 2.4 * Pincel.suave(s / 4), 13, t, some(s, 2, 8) * 0.7f * perto, ALMA, 6);
			Random g = new Random(((long) t / 2) * 13L + 3);
			for (int i = 0; i < 6; i++) {
				Vec3 d = new Vec3(g.nextGaussian(), g.nextGaussian(), g.nextGaussian()).normalize();
				EfeitosJujutsu.faisca(p, c, c.add(d.scale(1.2 + g.nextDouble() * 1.6)), g, 0.04 * (0.4 + 0.6 * perto), ALMA, some(s, 3, 13), false);
			}
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			espirito(p, t, some(t, VOLTA, VOLTA + 3) * 0.85f, true);
		}
	}

	/** Imagem escura dele no lugar de onde saiu, entre um Kokusen e outro. */
	static final class Eco extends Efeito {
		final Vec3 c;
		private final Fantasma imagem;

		Eco(int dono, Vec3 c) {
			super(11);
			this.c = c;
			this.imagem = Fantasma.de(dono);
		}

		@Override
		void modelo(net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext ctx, float t, float pt) {
			if (imagem != null) imagem.desenhar(ctx, c, Z, 0, 1, 0xFF2038, 0.6f * (1 - t / vida));
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			p.brilho(c.add(0, 1, 0), 0.8, 0xD00818, 0.4f * (1 - t / vida));
		}
	}

	/** Antes do Kokusen: o ar em volta do punho estala em preto e vermelho. */
	static final class Faiscas extends Efeito {
		final int dono;
		private Vec3 lugar;

		Faiscas(int dono) {
			super(58);
			this.dono = dono;
		}

		@Override
		void tick(ClientLevel n) {
			Entity e = entidade(dono);
			if (e == null) return;
			Tremor.bater(e.position(), 0.06, 12);
			if (lugar != null && e.position().distanceTo(lugar) > 0.25 || idade % 6 == 0) Visual.somar(new Eco(dono, e.position()));
			lugar = e.position();
			if (idade < 10) Tremor.vinheta(0x180004, 0.5f * idade / 10);
		}

		private void raios(Pincel p, float t, float pt, boolean escura) {
			Entity e = entidade(dono);
			if (e == null) return;
			Vec3 pes = e.getPosition(pt), f = frente(e, pt), l = new Vec3(-f.z, 0, f.x);
			Vec3 punho = pes.add(0, 0.95, 0).add(l.scale(0.55)).subtract(f.scale(0.4));
			float a = some(t, 44, vida) * Pincel.suave(t / 4);
			Random r = new Random(((long) t / 2) * 57L + 11);
			for (int i = 0; i < 9; i++) {
				Vec3 d = new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()).normalize();
				Vec3 fim = punho.add(d.scale(0.5 + r.nextDouble() * (0.5 + t * 0.06)));
				long s = r.nextLong();
				EfeitosJujutsu.faisca(p, punho, fim, new Random(s), escura ? 0.03 : 0.055, escura ? 0x050003 : 0xFF1020, a, escura);
			}
			if (!escura) p.brilho(punho, 0.9, 0xD00818, a * 0.7f);
			else p.brilho(punho, 0.28, 0x050003, a);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			raios(p, t, pt, false);
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			raios(p, t, pt, true);
		}
	}
}
