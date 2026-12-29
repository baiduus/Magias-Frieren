package br.magias.frieren.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/**
 * Os cortes do Santuário. Cada um é um rasgo no espaço: miolo preto, fio branco e uma névoa carmim que fica no ar.
 * O preto vai na última camada, por cima da luz, para o corte ser escuro mesmo no meio do brilho.
 */
final class Cortes {
	private static final int CARMIM = 0xE0102A, FIO = 0xFFE2DC, NANQUIM = 0x070003;
	private static final Vec3 CIMA = new Vec3(0, 1, 0);

	private Cortes() {
	}

	/** Camadas de desenho de um rasgo. */
	enum Camada { NEVOA, LUZ, MIOLO }

	/**
	 * Um rasgo em arco. u é a direção do corte, v o lado para onde ele faz barriga. Abre de uma ponta à outra e fecha pelo mesmo caminho.
	 */
	static void rasgo(Pincel p, Vec3 c, Vec3 u, Vec3 v, double comp, double curva, double larg, float t, float dura, Camada camada) {
		if (t < 0 || t > dura) return;
		double cabeca = Pincel.suave(t / Math.min(2.4f, dura * 0.4f));
		double rabo = Math.pow(Math.clamp((t - dura * 0.4) / (dura * 0.6), 0, 1), 1.5);
		double fino = 1 - 0.55 * rabo;
		int n = 10;
		Vec3 antes = null;
		double lAntes = 0;
		for (int i = 0; i <= n; i++) {
			double s = rabo + (cabeca - rabo) * i / n;
			if (cabeca <= rabo) return;
			double x = s - 0.5;
			Vec3 q = c.add(u.scale(comp * x)).add(v.scale(curva * (1 - 4 * x * x)));
			double l = larg * fino * Math.pow(Math.sin(Math.PI * i / n), 0.7);
			if (antes != null) {
				switch (camada) {
					case NEVOA -> p.barra(antes, q, lAntes * 2.6 + 0.004, l * 2.6 + 0.004, 0x2A0008, 0.45f, 0.45f);
					case LUZ -> {
						p.fita(antes, q, lAntes * 7 + 0.03, l * 7 + 0.03, CARMIM, 0.75f, 0.75f);
						p.barra(antes, q, lAntes * 1.55 + 0.012, l * 1.55 + 0.012, FIO, 1, 1);
					}
					case MIOLO -> p.barra(antes, q, lAntes, l, NANQUIM, 1, 1);
				}
			}
			antes = q;
			lAntes = l;
		}
	}

	private static Vec3 naCamera(Vec3 c) {
		Vec3 cam = Minecraft.getInstance().gameRenderer.mainCamera().position();
		Vec3 d = c.subtract(cam);
		return d.lengthSqr() < 1.0e-4 ? new Vec3(0, 0, 1) : d.normalize();
	}

	/** Base de todo golpe de corte: desenha a mesma forma nas três camadas. */
	abstract static class Corte extends Efeito {
		Corte(int vida) {
			super(vida);
		}

		abstract void forma(Pincel p, float t, Camada k);

		@Override
		void sombra(Pincel p, float t, float pt) {
			forma(p, t, Camada.NEVOA);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			forma(p, t, Camada.LUZ);
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			forma(p, t, Camada.MIOLO);
		}
	}

	/** Altura do chão perto de um ponto, ou NaN quando não há chão por perto. */
	private static double chao(ClientLevel n, double x, double y, double z, int abaixo) {
		for (int k = 1; k >= -abaixo; k--) {
			BlockPos b = BlockPos.containing(x, y + k, z);
			if (!n.getBlockState(b).getCollisionShape(n, b).isEmpty()) {
				double topo = b.getY() + n.getBlockState(b).getCollisionShape(n, b).max(net.minecraft.core.Direction.Axis.Y);
				return topo > y + 1.6 ? Double.NaN : topo;
			}
		}
		return Double.NaN;
	}

	// ------------------------------------------------------------------ Desmantelar

	/** Uma lua crescente que voa até o alvo, sulca o chão no caminho e deixa um X aberto onde bate. */
	static final class Desmantelar extends Corte {
		final Vec3 de, ate, dir, u, v;
		final double comp;
		final float viagem;
		final double tam;
		final List<Vec3> sulco = new ArrayList<>();
		final long semente;

		Desmantelar(Vec3 de, Vec3 ate, int semente) {
			super(30);
			this.de = de;
			this.ate = ate;
			this.semente = semente;
			Vec3 d = ate.subtract(de);
			comp = Math.max(0.1, d.length());
			dir = d.normalize();
			viagem = (float) Math.max(1.6, comp / 7);
			Vec3[] b = Pincel.base(dir);
			Random r = new Random(semente);
			double g = r.nextDouble() * Math.PI;
			tam = 2.6 + r.nextDouble() * 1.3;
			u = b[0].scale(Math.cos(g)).add(b[1].scale(Math.sin(g)));
			v = dir;
		}

		@Override
		void tick(ClientLevel n) {
			if (idade == 0) {
				// O corte encosta no chão quando passa perto dele
				for (double s = 1.5; s < comp; s += 0.7) {
					Vec3 q = de.add(dir.scale(s));
					double y = chao(n, q.x, q.y, q.z, 2);
					if (!Double.isNaN(y) && q.y - y < 1.9) sulco.add(new Vec3(q.x, y + 0.03, q.z));
				}
			}
			if (idade == Math.round(viagem)) {
				Tremor.bater(ate, 0.2, 14);
				EfeitosJujutsu.detritos(n, ate, 1.2, 14);
				var r = n.getRandom();
				for (int i = 0; i < 6; i++) n.addParticle(new DustParticleOptions(0xB00818, 1), ate.x, ate.y, ate.z, r.nextGaussian() * 0.3, r.nextGaussian() * 0.3, r.nextGaussian() * 0.3);
			}
		}

		@Override
		void forma(Pincel p, float t, Camada k) {
			float f = t / viagem;
			if (f <= 1.05f) {
				for (int e = k == Camada.LUZ ? 2 : 0; e >= 0; e--) {
					double onde = Math.min(1, f) * comp - e * 0.55;
					if (onde < 0) continue;
					double cresce = tam * (0.55 + 0.45 * Math.min(1, f * 1.6));
					rasgo(p, de.add(dir.scale(onde)), u, v, cresce, cresce * 0.24, e == 0 ? 0.085 : 0.03, 2.2f, 6, k);
				}
			}
			float s = t - viagem;
			if (s >= 0) {
				Vec3 outro = u.cross(dir).normalize();
				rasgo(p, ate, u, dir, tam * 1.5, 0, 0.09, s, 11, k);
				rasgo(p, ate, u.scale(0.45).add(outro.scale(0.9)).normalize(), dir, tam * 1.1, 0, 0.06, s - 1.2f, 10, k);
				if (k == Camada.LUZ) {
					Random r = new Random(semente);
					float a = some(s, 1, 8);
					for (int i = 0; i < 7; i++) {
						Vec3 d = u.scale(r.nextGaussian()).add(outro.scale(r.nextGaussian())).add(dir.scale(-0.6)).normalize();
						double q = 0.3 + Pincel.suave(s / 7) * (0.8 + r.nextDouble());
						p.fita(ate.add(d.scale(q)), ate.add(d.scale(q + 0.35)), 0.04, 0.005, 0xFF6A50, a, 0);
					}
				}
			}
			// Sulco no chão: aberto pela passagem, brilha e apaga
			for (int i = 1; i < sulco.size(); i++) {
				Vec3 a = sulco.get(i - 1), b = sulco.get(i);
				if (a.distanceTo(b) > 1.4) continue;
				float quando = (float) (a.distanceTo(de) / comp) * viagem;
				float q = some(t, quando + 9, vida) * (t > quando ? 1 : 0);
				if (q <= 0) continue;
				Vec3 l = b.subtract(a).cross(CIMA).normalize().scale(k == Camada.LUZ ? 0.16 * q : 0.055 * q);
				if (k == Camada.LUZ) {
					int c1 = Pincel.cor(CARMIM, q * 0.8f), c0 = Pincel.cor(CARMIM, 0);
					p.quad(a, c1, b, c1, b.add(l), c0, a.add(l), c0);
					p.quad(a, c1, b, c1, b.subtract(l), c0, a.subtract(l), c0);
				} else if (k == Camada.MIOLO) {
					int c1 = Pincel.cor(NANQUIM, q);
					p.quad(a.subtract(l), c1, b.subtract(l), c1, b.add(l), c1, a.add(l), c1);
				}
			}
		}
	}

	// ------------------------------------------------------------------ Clivar

	/** O corpo do alvo é quadriculado por cortes paralelos; nos golpes fortes, um último corte divide tudo. */
	static final class Clivar extends Corte {
		final Vec3 c, u, w, frente;
		final double tamanho;
		final int cortes;
		final double[] giro, desvio, comp;

		Clivar(Vec3 c, double tamanho, int cortes) {
			super(13 + cortes);
			this.c = c;
			this.tamanho = tamanho;
			this.cortes = cortes;
			frente = naCamera(c);
			Vec3[] b = Pincel.base(frente);
			u = b[0];
			w = b[1];
			Random r = new Random(System.nanoTime());
			double base = r.nextDouble() * Math.PI;
			giro = new double[cortes];
			desvio = new double[cortes];
			comp = new double[cortes];
			for (int i = 0; i < cortes; i++) {
				giro[i] = base + (i % 2) * 1.45 + r.nextGaussian() * 0.12;
				desvio[i] = cortes < 3 ? r.nextGaussian() * 0.15 : ((i / 2 + 0.5) / ((cortes + 1) / 2) - 0.5) * 0.95;
				comp[i] = 1.15 + r.nextDouble() * 0.6;
			}
			if (cortes > 4) Tremor.bater(c, 0.45, 12);
		}

		@Override
		void tick(ClientLevel n) {
			var r = n.getRandom();
			if (idade < cortes) for (int i = 0; i < 3; i++) n.addParticle(new DustParticleOptions(i == 0 ? 0x1A0004 : 0x9A0A14, 1.2f), c.x, c.y, c.z, r.nextGaussian() * 0.35, r.nextGaussian() * 0.35, r.nextGaussian() * 0.35);
			if (cortes > 6 && idade == cortes) {
				Tremor.bater(c, 0.5, 14);
				Tremor.clarear(c, 0x300006, 0.35f, 12);
			}
		}

		@Override
		void forma(Pincel p, float t, Camada k) {
			for (int i = 0; i < cortes; i++) {
				Vec3 d = u.scale(Math.cos(giro[i])).add(w.scale(Math.sin(giro[i])));
				Vec3 l = u.scale(-Math.sin(giro[i])).add(w.scale(Math.cos(giro[i])));
				Vec3 o = c.add(l.scale(desvio[i] * tamanho)).subtract(frente.scale(0.35));
				rasgo(p, o, i % 4 < 2 ? d : d.scale(-1), l, tamanho * comp[i], tamanho * 0.05, 0.02 + tamanho * 0.017, t - i * 0.7f, 8, k);
			}
			if (cortes > 6) {
				float s = t - cortes * 0.9f;
				rasgo(p, c.subtract(frente.scale(0.5)), u.scale(0.72).add(w.scale(0.7)).normalize(), w, tamanho * 3.6, 0, 0.13, s, 10, k);
				if (k == Camada.LUZ && s > 0) {
					double e = Pincel.suave(s / 9) * tamanho * 1.7;
					p.anel(c, u, w, e, e + 0.22, 0xFF4A3A, some(s, 0, 9), 0, 0, Math.TAU);
				}
			}
		}
	}

	// ------------------------------------------------------------------ Grade

	/** Parede de cortes cruzados que avança inteira e se desfaz no fim. */
	static final class Grade extends Corte {
		private static final double LADO = 3.7;
		final Vec3 de, dir, u, w;
		final double comp;
		final int viagem;

		Grade(Vec3 de, Vec3 ate, int viagem) {
			super(viagem + 14);
			this.de = de;
			this.viagem = Math.max(1, viagem);
			comp = de.distanceTo(ate);
			dir = ate.subtract(de).normalize();
			Vec3[] b = Pincel.base(dir);
			// Inclinada, para ler como corte e não como cerca
			u = b[0].scale(0.924).add(b[1].scale(0.383));
			w = b[1].scale(0.924).subtract(b[0].scale(0.383));
			Tremor.bater(de, 0.35, 10);
		}

		@Override
		void tick(ClientLevel n) {
			Vec3 c = de.add(dir.scale(Math.min(1, (double) idade / viagem) * comp));
			if (idade <= viagem) EfeitosJujutsu.detritos(n, c, 2.6, 9);
			if (idade == viagem) {
				Tremor.bater(c, 0.6, 22);
				EfeitosJujutsu.detritos(n, c, 3, 40);
			}
		}

		@Override
		void forma(Pincel p, float t, Camada k) {
			float solta = Math.max(0, t - viagem);
			for (int e = k == Camada.LUZ ? 2 : 0; e >= 0; e--) {
				double f = Math.clamp((t - e * 0.8) / viagem, 0, 1);
				if (t - e * 0.8 < 0) continue;
				Vec3 c = de.add(dir.scale(f * comp));
				float idadeFio = e > 0 ? 7.2f : solta > 0 ? 3.2f + solta * 0.6f : Math.min(3.2f, t);
				for (int i = -2; i <= 2; i++) {
					double abre = 1 + solta * 0.05 * Math.abs(i);
					double larg = e == 0 ? 0.075 : 0.02;
					rasgo(p, c.add(w.scale(i * LADO / 2.4 * abre)), i % 2 == 0 ? u : u.scale(-1), dir, LADO * 2.1, 0.5, larg, idadeFio, 11, k);
					rasgo(p, c.add(u.scale(i * LADO / 2.4 * abre)), i % 2 == 0 ? w : w.scale(-1), dir, LADO * 2.1, 0.5, larg, idadeFio, 11, k);
				}
			}
		}
	}

	// ------------------------------------------------------------------ Teia

	/** Rachaduras de corte que correm pelo chão a partir da mão, com lâminas subindo dos nós. */
	static final class Teia extends Corte {
		private static final int RAIOS = 11, NOS = 6;
		final Vec3 c;
		final double raio;
		final Vec3[][] no = new Vec3[RAIOS][NOS + 1];
		final long semente;
		boolean pronto;

		Teia(Vec3 c, double raio, int semente) {
			super(46);
			this.c = c;
			this.raio = raio;
			this.semente = semente;
			Tremor.bater(c, 0.7, 18);
			Tremor.clarear(c, 0x200004, 0.4f, 14);
		}

		@Override
		void tick(ClientLevel n) {
			if (!pronto) {
				Random r = new Random(semente);
				for (int i = 0; i < RAIOS; i++) for (int j = 0; j <= NOS; j++) {
					double d = raio * j / NOS, a = i * Math.TAU / RAIOS + (j == 0 ? 0 : (r.nextDouble() - 0.5) * 0.34);
					double x = c.x + Math.cos(a) * d, z = c.z + Math.sin(a) * d, y = chao(n, x, c.y + 0.6, z, 4);
					no[i][j] = new Vec3(x, (Double.isNaN(y) ? c.y : y) + 0.04, z);
				}
				pronto = true;
			}
			if (idade < 12) EfeitosJujutsu.detritos(n, c, Math.min(raio, 1.5 + idade * 1.1), 18);
			if (idade == 16) Tremor.bater(c, 0.6, 18);
		}

		private void trinca(Pincel p, Vec3 a, Vec3 b, double f0, double f1, double larg, float t, Camada k) {
			double frente = Math.min(1, (1.5 + t * 1.1) / raio);
			if (frente <= f0) return;
			if (frente < f1) b = a.lerp(b, (frente - f0) / (f1 - f0));
			float q = some(t, 26, vida);
			Vec3 l = b.subtract(a).cross(CIMA);
			if (l.lengthSqr() < 1.0e-8) return;
			double g = k == Camada.LUZ ? larg * 5 * (0.8 + 0.2 * Math.sin(t * 0.9 + f0 * 9)) : larg * q;
			l = l.normalize().scale(g);
			if (k == Camada.MIOLO) {
				int m = Pincel.cor(NANQUIM, q);
				p.quad(a.subtract(l), m, b.subtract(l), m, b.add(l), m, a.add(l), m);
			} else if (k == Camada.LUZ) {
				int m = Pincel.cor(CARMIM, q), z = Pincel.cor(CARMIM, 0);
				p.quad(a, m, b, m, b.add(l), z, a.add(l), z);
				p.quad(a, m, b, m, b.subtract(l), z, a.subtract(l), z);
				Vec3 h = l.scale(0.3);
				int f = Pincel.cor(FIO, q * 0.9f);
				p.quad(a.subtract(h), f, b.subtract(h), f, b.add(h), f, a.add(h), f);
			}
		}

		@Override
		void forma(Pincel p, float t, Camada k) {
			if (!pronto) return;
			for (int i = 0; i < RAIOS; i++) {
				int s = (i + 1) % RAIOS;
				for (int j = 0; j < NOS; j++) {
					double f0 = (double) j / NOS, f1 = (j + 1.0) / NOS;
					trinca(p, no[i][j], no[i][j + 1], f0, f1, 0.1 * (1.15 - f0), t, k);
					// Fios que ligam um raio ao outro, barrigudos como numa teia
					if (j > 0) {
						Vec3 meio = no[i][j].add(no[s][j]).scale(0.5).lerp(c.add(0, 0.04, 0), 0.12);
						trinca(p, no[i][j], meio, f0, f0 + 0.08, 0.05, t, k);
						trinca(p, no[s][j], meio, f0, f0 + 0.08, 0.05, t, k);
					}
				}
			}
			// Cortes verticais saltam dos nós, em duas ondas
			Random r = new Random(semente + 9);
			for (int i = 0; i < 34; i++) {
				int a = r.nextInt(RAIOS), j = 1 + r.nextInt(NOS);
				float quando = i < 17 ? j * 1.35f + r.nextFloat() * 2 : 15 + r.nextFloat() * 3;
				double alto = 1.6 + r.nextDouble() * 2.6;
				Vec3 d = new Vec3(r.nextGaussian() * 0.35, 1, r.nextGaussian() * 0.35).normalize();
				rasgo(p, no[a][j].add(d.scale(alto * 0.5)), d, new Vec3(r.nextGaussian(), 0, r.nextGaussian()).normalize(), alto, 0.25, 0.06, t - quando, 9, k);
			}
			if (k == Camada.LUZ) {
				double e = Pincel.suave(t / 14) * raio;
				p.anel(c.add(0, 0.1, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), e, e + 0.9, 0xFF3A2A, some(t, 3, 16) * 0.8f, 0, 0, Math.TAU);
			}
		}
	}

	// ------------------------------------------------------------------ Corte do Mundo

	/** Um único corte que abre como um leque até o horizonte. A fenda fica suspensa no ar e depois se fecha. */
	static final class Mundo extends Corte {
		final Vec3 de, dir, lado;

		Mundo(Vec3 de, Vec3 dir) {
			super(54);
			this.de = de;
			this.dir = dir.normalize();
			double g = Math.toRadians(-6);
			Vec3 plano = Math.abs(this.dir.y) > 0.98 ? new Vec3(1, 0, 0) : this.dir.cross(CIMA).normalize();
			lado = plano.scale(Math.cos(g)).add(plano.cross(this.dir).normalize().scale(Math.sin(g)));
			Tremor.bater(de, 1, 60);
			Tremor.clarear(de, 0x000000, 0.95f, 60);
		}

		@Override
		void tick(ClientLevel n) {
			if (idade == 3) Tremor.impacto(de);
			if (idade < 8) for (int i = -2; i <= 2; i++) {
				double d = idade * 8 + 4;
				EfeitosJujutsu.detritos(n, de.add(dir.scale(d)).add(lado.scale(i * (1 + d * 0.18))), 2, 10);
			}
			if (idade > 4 && idade < 34) {
				var r = n.getRandom();
				for (int i = 0; i < 5; i++) {
					double d = 8 + r.nextDouble() * 40;
					Vec3 q = de.add(dir.scale(d)).add(lado.scale((r.nextDouble() - 0.5) * d * 0.7));
					n.addParticle(i % 2 == 0 ? ParticleTypes.REVERSE_PORTAL : new DustParticleOptions(0x8A0818, 1.4f), q.x, q.y, q.z, 0, 0.02, 0);
				}
			}
		}

		@Override
		void forma(Pincel p, float t, Camada k) {
			double frente = Math.min(64, t * 8);
			// O plano do corte: um leque quase invisível de frente e enorme de lado
			float a = some(t, 3, 15);
			if (a > 0 && k != Camada.NEVOA) {
				Vec3 m = de.add(dir.scale(frente));
				double w = 3 + frente * 0.4;
				int perto = Pincel.cor(k == Camada.LUZ ? CARMIM : NANQUIM, a * (k == Camada.LUZ ? 0.35f : 0.6f)), longe = Pincel.cor(k == Camada.LUZ ? FIO : NANQUIM, a * (k == Camada.LUZ ? 0.55f : 0.85f));
				p.quad(de.subtract(lado.scale(0.6)), perto, de.add(lado.scale(0.6)), perto, m.add(lado.scale(w)), longe, m.subtract(lado.scale(w)), longe);
			}
			// A lâmina na frente
			if (t < 9) rasgo(p, de.add(dir.scale(frente)), lado, dir, 9 + frente * 0.9, 1.5 + frente * 0.1, 0.16 + frente * 0.008, 2.4f, 7, k);
			// As fendas que ficam: três profundidades do mesmo corte
			for (int i = 0; i < 3; i++) {
				double d = 9 + i * 15;
				float s = t - (float) d / 8;
				double treme = Math.sin(t * 2.3 + i) * 0.03;
				// Um pouco acima da mira, para a ponta baixa não sumir no chão
				rasgo(p, de.add(dir.scale(d)).add(0, 0.5 + d * 0.06 + treme, 0), i % 2 == 0 ? lado : lado.scale(-1), dir, 11 + d * 1.15, 0, 0.24 + i * 0.16, s, 40, k);
			}
			if (k == Camada.LUZ) {
				Random r = new Random(77);
				float b = some(t, 18, 44);
				for (int i = 0; i < 26; i++) {
					double d = 7 + r.nextDouble() * 34, x = (r.nextDouble() - 0.5) * d * 0.72;
					Vec3 o = de.add(dir.scale(d)).add(lado.scale(x));
					float s = t - (float) d / 8;
					if (s < 0) continue;
					Vec3 vai = CIMA.scale(r.nextBoolean() ? 1 : -1).add(lado.scale(r.nextGaussian() * 0.4));
					double q = Pincel.suave(s / 16) * (0.6 + r.nextDouble() * 1.8);
					p.fita(o.add(vai.scale(q)), o.add(vai.scale(q + 0.5)), 0.05, 0.005, i % 3 == 0 ? FIO : 0xFF3040, b, 0);
				}
			}
		}
	}

	/** Enquanto o Corte do Mundo é preparado, o ar em volta já se abre em riscos. */
	static void anuncio(Pincel p, Vec3 pes, float t, float preparo, Camada k) {
		Random r = new Random(5);
		for (int i = 0; i < 40; i++) {
			float quando = 6 + (preparo - 10) * (float) Math.sqrt(r.nextFloat());
			double a = r.nextDouble() * Math.TAU, d = 1 + r.nextDouble() * 1.9, comp = 0.6 + r.nextDouble() * 1.5;
			Vec3 o = pes.add(Math.cos(a) * d, 0.3 + r.nextDouble() * 2.3, Math.sin(a) * d);
			Vec3 u = new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()).normalize();
			rasgo(p, o, u, u.cross(CIMA), comp, 0.05, 0.028, t - quando, 7, k);
		}
	}
}
