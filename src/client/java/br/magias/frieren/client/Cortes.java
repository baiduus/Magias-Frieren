package br.magias.frieren.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Os cortes do Santuário. Todos são linhas retas e lisas: um miolo preto fino, dois fios brancos na borda, um contorno
 * carmim e riscos paralelos ainda mais finos em volta. Nada treme e nada faz curva; o que muda é o arranjo das linhas.
 */
final class Cortes {
	private static final int CARMIM = 0xE0102A, FIO = 0xFFE2DC, NANQUIM = 0x070003;
	private static final Vec3 CIMA = new Vec3(0, 1, 0);

	private Cortes() {
	}

	/** Camadas de desenho de um rasgo. */
	enum Camada { NEVOA, LUZ, MIOLO }

	private static double acaso(int i, int k) {
		double v = Math.sin(i * 127.1 + k * 311.7) * 43758.5453;
		return v - Math.floor(v);
	}

	private static final int ACO = 0xFFF4EE;

	/** Linha que afina por igual do meio até as duas pontas. */
	private static void agulha(Pincel p, Vec3 c, Vec3 u, double meio, double larg, int cor, float a) {
		if (meio < 0.005 || larg <= 0 || a <= 0.01f) return;
		p.barra(c.subtract(u.scale(meio)), c, 0, larg, cor, a, a);
		p.barra(c, c.add(u.scale(meio)), larg, 0, cor, a, a);
	}

	private static void halo(Pincel p, Vec3 c, Vec3 u, double meio, double larg, int cor, float a) {
		if (meio < 0.005 || a <= 0.01f) return;
		p.fita(c.subtract(u.scale(meio)), c, 0.002, larg, cor, a, a);
		p.fita(c, c.add(u.scale(meio)), larg, 0.002, cor, a, a);
	}

	/** O perfil de um corte: halo, contorno carmim, fios brancos, miolo preto e os riscos paralelos. */
	private static void perfil(Pincel p, Vec3 c, Vec3 u, double meio, double w, double abre, float a, Camada k) {
		// Perto da câmera a linha afina: um corte que passa rente ao rosto continua sendo um fio, não uma parede
		double onde = Math.clamp(p.cam.subtract(c).dot(u), -meio, meio);
		w *= Math.clamp(p.cam.distanceTo(c.add(u.scale(onde))) / 7, 0.12, 1);
		if (k == Camada.LUZ) {
			unico(p, c, u, meio, w, abre, a, k);
		} else if (k == Camada.MIOLO) {
			Vec3 l = u.cross(p.cam.subtract(c));
			if (l.lengthSqr() > 1.0e-8) {
				l = l.normalize();
				for (int e = -1; e <= 1; e += 2) {
					agulha(p, c.add(l.scale(e * w * 2.6)).add(u.scale(e * meio * 0.12)), u, meio * 0.62, w * 0.2 + 0.002, ACO, a * 0.8f);
					agulha(p, c.add(l.scale(e * w * 4.2)).subtract(u.scale(e * meio * 0.2)), u, meio * 0.36, w * 0.14 + 0.002, 0xFF5060, a * 0.7f);
				}
			}
			unico(p, c, u, meio, w, abre, a, k);
		}
	}

	/** Uma linha só, sem riscos ao lado: brilho, contorno, fio branco e miolo preto. */
	private static void unico(Pincel p, Vec3 c, Vec3 u, double meio, double w, double abre, float a, Camada k) {
		if (k == Camada.LUZ) {
			halo(p, c, u, meio, w * 6 + 0.02, CARMIM, a * 0.38f);
			halo(p, c, u, meio, w * 2.6 + 0.01, 0xFF3A4C, a * 0.7f);
		} else if (k == Camada.MIOLO) {
			agulha(p, c, u, meio, w * 1.5, CARMIM, a);
			agulha(p, c, u, meio * 0.995, w * 1.15, ACO, a);
			agulha(p, c, u, meio * 0.985, w * 0.8 * abre, NANQUIM, a);
		}
	}

	/** Corte aberto no ar: nasce como um fio branco, abre o miolo preto, fecha e some. Reto e parado. */
	static void fio(Pincel p, Vec3 c, Vec3 u, double comp, double larg, float t, float dura, Camada k) {
		if (t < 0 || t > dura) return;
		double nasce = Pincel.suave(t / 1.5f), abre = Pincel.suave((t - 0.8f) / 2), fecha = Pincel.suave((t - dura * 0.55f) / (dura * 0.45f));
		float a = 1 - Pincel.suave((t - dura * 0.72f) / (dura * 0.28f));
		perfil(p, c, u, comp * 0.5 * nasce, larg * (0.45 + 0.55 * abre) * (1 - 0.85 * fecha), abre * (1 - fecha), a, k);
	}

	/** Lâmina em voo: a mesma linha reta, puxando uma folha lisa de luz. u é o comprimento, v é para onde ela anda. */
	static void lamina(Pincel p, Vec3 c, Vec3 u, Vec3 v, double raio, double larg, double cauda, float a, Camada k) {
		if (a <= 0.02f || raio <= 0.02) return;
		Vec3 x = c.subtract(u.scale(raio)), z = c.add(u.scale(raio)), f = c.subtract(v.scale(cauda));
		if (k != Camada.MIOLO) {
			int cor = k == Camada.LUZ ? CARMIM : 0x2A0006, m = Pincel.cor(cor, a * (k == Camada.LUZ ? 0.5f : 0.38f)), o = Pincel.cor(cor, 0);
			p.quad(x, m, c, m, f, o, x, o);
			p.quad(c, m, z, m, z, o, f, o);
		}
		// Riscos de velocidade, a espaços iguais, mais compridos no meio
		if (k == Camada.MIOLO) for (int i = -4; i <= 4; i++) {
			double h = i / 5.0;
			Vec3 q = c.add(u.scale(raio * h));
			p.barra(q, q.subtract(v.scale(cauda * (1 - Math.abs(h)) * (i % 2 == 0 ? 0.95 : 0.6))), larg * 0.32 + 0.002, 0, i % 2 == 0 ? ACO : 0xFF4456, a * 0.75f, 0);
		}
		perfil(p, c, u, raio, larg, 1, a, k);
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
	static double chao(ClientLevel n, double x, double y, double z, int abaixo) {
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

	/** Uma linha reta que voa até o alvo, risca o chão no caminho e deixa o corte aberto onde bate. */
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
			viagem = (float) Math.max(2.4, comp / 4.2);
			Vec3[] b = Pincel.base(dir);
			Random r = new Random(semente);
			double g = r.nextDouble() * Math.PI;
			tam = 2.6 + r.nextDouble() * 1.3;
			u = b[0].scale(Math.cos(g)).add(b[1].scale(Math.sin(g)));
			v = dir;
			Som.corte(de, 0.8f, 1.05f);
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
		}

		@Override
		void forma(Pincel p, float t, Camada k) {
			float f = t / viagem;
			int tipo = (int) (semente & 3);
			Vec3 x = u.cross(dir).normalize();
			if (f <= 1.05f) {
				double anda = Math.min(1, f) * comp, cresce = tam * (0.45 + 0.4 * Math.min(1, f * 1.7)), cauda = Math.min(anda + 0.2, 2.2 + comp * 0.08);
				Vec3 o = de.add(dir.scale(anda));
				float a = Math.min(1, t * 1.5f + 0.35f);
				if (tipo == 3) {
					lamina(p, o, u.add(x).normalize(), v, cresce, 0.032, cauda, a, k);
					lamina(p, o, u.subtract(x).normalize(), v, cresce, 0.032, cauda, a, k);
				} else {
					lamina(p, o, u, v, cresce, 0.04, cauda, a, k);
					// Duas linhas paralelas acompanham a principal
					for (int e = -1; e <= 1 && tipo != 0; e += 2) lamina(p, o.subtract(dir.scale(0.7)).add(x.scale(e * 0.4)), u, v, cresce * 0.6, 0.018, cauda * 0.6, a * 0.9f, k);
				}
			}
			float s = t - viagem;
			if (s >= 0) {
				Vec3 o = ate.subtract(dir.scale(0.15));
				if (tipo == 3) {
					fio(p, o, u.add(x).normalize(), tam * 2.6, 0.04, s, 13, k);
					fio(p, o, u.subtract(x).normalize(), tam * 2.6, 0.04, s, 13, k);
				} else {
					fio(p, o, u, tam * 2.8, 0.045, s, 13, k);
					for (int e = -1; e <= 1 && tipo != 0; e += 2) fio(p, o.add(x.scale(e * 0.4)), u, tam * 1.7, 0.02, s - 0.6f, 11, k);
				}
			}
			// Sulco no chão: aberto pela passagem, brilha e apaga
			for (int i = 1; i < sulco.size(); i++) {
				Vec3 a = sulco.get(i - 1), b = sulco.get(i);
				if (a.distanceTo(b) > 1.4) continue;
				float quando = (float) (a.distanceTo(de) / comp) * viagem;
				float q = some(t, quando + 9, vida) * (t > quando ? 1 : 0);
				if (q <= 0) continue;
				Vec3 l = b.subtract(a).cross(CIMA).normalize().scale(k == Camada.LUZ ? 0.09 * q : 0.022 * q);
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
				giro[i] = base + (i % 2) * Math.PI / 2;
				desvio[i] = cortes < 3 ? 0 : ((i / 2 + 0.5) / ((cortes + 1) / 2) - 0.5) * 0.95;
				comp[i] = 1.5 + (i / 2 % 2) * 0.35;
			}
			Som.corte(c, cortes > 6 ? 1 : cortes > 2 ? 0.75f : 0.5f, cortes > 6 ? 0.85f : 1.1f);
		}

		@Override
		void tick(ClientLevel n) {
			var r = n.getRandom();
			if (cortes > 6 && idade == cortes) {
				Som.corte(c, 1, 0.7f);
				Tremor.clarear(c, 0x300006, 0.35f, 12);
			}
		}

		private Vec3 direcao(int i) {
			return u.scale(Math.cos(giro[i])).add(w.scale(Math.sin(giro[i])));
		}

		@Override
		void forma(Pincel p, float t, Camada k) {
			Vec3 perto = c.subtract(frente.scale(0.35));
			for (int i = 0; i < cortes; i++) {
				Vec3 d = direcao(i), l = u.scale(-Math.sin(giro[i])).add(w.scale(Math.cos(giro[i])));
				fio(p, perto.add(l.scale(desvio[i] * tamanho)), i % 4 < 2 ? d : d.scale(-1), tamanho * comp[i] * 1.35, 0.01 + tamanho * 0.006, t - i * 0.55f, 11, k);
			}
			if (cortes > 6) {
				Vec3 d = u.scale(0.72).add(w.scale(0.7)).normalize();
				fio(p, c.subtract(frente.scale(0.5)), d, tamanho * 5, 0.075, t - cortes * 0.9f, 14, k);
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
			Som.corte(de, 1, 0.82f);
			Som.corte(de, 1, 1.2f);
		}

		@Override
		void tick(ClientLevel n) {
			Vec3 c = de.add(dir.scale(Math.min(1, (double) idade / viagem) * comp));
		}

		private static final int FIOS = 6;

		@Override
		void forma(Pincel p, float t, Camada k) {
			float solta = Math.max(0, t - viagem), a = some(solta, 3, 14);
			double f = Math.clamp(t / viagem, 0, 1), passo = LADO * 2 / FIOS;
			Vec3 c = de.add(dir.scale(f * comp));
			double tras = Math.min(f * comp, 4.5) * (1 - 0.7 * Pincel.suave(solta / 8)), nasce = Pincel.suave(t / 3);
			for (int e = 0; e < 2; e++) {
				Vec3 x = e == 0 ? u : w, y = e == 0 ? w : u;
				for (int i = 0; i <= FIOS; i++) {
					Vec3 o = c.add(y.scale((i - FIOS / 2.0) * passo * nasce));
					Vec3 q0 = o.subtract(x.scale(LADO * 1.12 * nasce)), q1 = o.add(x.scale(LADO * 1.12 * nasce));
					switch (k) {
						case NEVOA -> {
							int m = Pincel.cor(0x2A0008, a * 0.32f), z = Pincel.cor(0x2A0008, 0);
							p.quad(q0, m, q1, m, q1.subtract(dir.scale(tras)), z, q0.subtract(dir.scale(tras)), z);
						}
						case LUZ -> {
							// Cada fio puxa uma folha de luz: vista de lado, a rede corta o ar em cubos
							int m = Pincel.cor(CARMIM, a * 0.3f), z = Pincel.cor(CARMIM, 0);
							p.quad(q0, m, q1, m, q1.subtract(dir.scale(tras)), z, q0.subtract(dir.scale(tras)), z);
							perfil(p, o, x, LADO * 1.12 * nasce, 0.022, 1, a, k);
						}
						case MIOLO -> {
							perfil(p, o, x, LADO * 1.12 * nasce, 0.022, 1, a, k);
						}
					}
				}
			}
			if (k == Camada.LUZ) for (int i = 0; i <= FIOS; i++) for (int j = 0; j <= FIOS; j++) {
				// De cada nó sai um risco reto para trás
				Vec3 o = c.add(w.scale((i - FIOS / 2.0) * passo * nasce)).add(u.scale((j - FIOS / 2.0) * passo * nasce));
				p.brilho(o, 0.13, 0xFFB0A8, a * 0.8f);
				p.fita(o, o.subtract(dir.scale(tras * 1.3)), 0.03, 0.002, 0xFF4050, a * 0.8f, 0);
			}
			if (solta > 0) {
				// Ao bater, os cubos de espaço recortados saem do lugar
				for (int i = 0; i < FIOS; i++) for (int j = 0; j < FIOS; j++) {
					double sai = Pincel.suave(solta / 10) * ((i + j) % 2 == 0 ? 0.5 : 1.3), meio = (FIOS - 1) / 2.0;
					Vec3 o = c.add(w.scale((i - meio) * passo * (1 + sai * 0.12))).add(u.scale((j - meio) * passo * (1 + sai * 0.12))).add(dir.scale(sai));
					Vec3 dx = u.scale(passo * 0.42), dy = w.scale(passo * 0.42);
					if (k == Camada.MIOLO) {
						int m = Pincel.cor(0x1A0208, a * 0.45f), z = Pincel.cor(0x6A0818, a * 0.45f);
						p.quad(o.subtract(dx).subtract(dy), m, o.add(dx).subtract(dy), z, o.add(dx).add(dy), m, o.subtract(dx).add(dy), z);
					} else if (k == Camada.LUZ) {
						p.barra(o.subtract(dx).subtract(dy), o.add(dx).subtract(dy), 0.009, 0.009, 0xFF6070, a, a);
						p.barra(o.subtract(dx).subtract(dy), o.subtract(dx).add(dy), 0.009, 0.009, FIO, a, a);
					}
				}
			}
		}
	}

	// ------------------------------------------------------------------ Teia

	/** Teia de linhas retas que se abre pelo chão a partir da mão, com lâminas correndo pelos raios. */
	static final class Teia extends Corte {
		private static final int RAIOS = 12, NOS = 6;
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
			Tremor.clarear(c, 0x200004, 0.4f, 14);
			Som.corte(c, 1, 0.75f);
		}

		@Override
		void tick(ClientLevel n) {
			if (!pronto) {
				double gira = (semente & 63) / 64.0;
				for (int i = 0; i < RAIOS; i++) for (int j = 0; j <= NOS; j++) {
					double d = raio * j / NOS, a = (i + gira) * Math.TAU / RAIOS;
					double x = c.x + Math.cos(a) * d, z = c.z + Math.sin(a) * d, y = chao(n, x, c.y + 0.6, z, 4);
					no[i][j] = new Vec3(x, (Double.isNaN(y) ? c.y : y) + 0.04, z);
				}
				pronto = true;
			}
			if (idade == 16) {
				Som.corte(c, 1, 1);
			}
		}

		/** Lâmina em pé que corre pelo raio: um triângulo reto e fino, com a borda da frente acesa. */
		private void barbatana(Pincel p, Vec3 o, Vec3 vai, double alto, float a, Camada k) {
			Vec3 topo = o.add(0, alto, 0).subtract(vai.scale(alto * 0.35)), tras = o.subtract(vai.scale(alto * 1.5));
			if (k != Camada.MIOLO) {
				int cor = k == Camada.LUZ ? CARMIM : 0x2A0006, m = Pincel.cor(cor, a * 0.5f), z = Pincel.cor(cor, 0);
				p.quad(o, m, topo, m, topo, z, tras, z);
			} else for (int i = 1; i <= 3; i++) {
				Vec3 q = o.lerp(topo, i / 4.0);
				p.barra(q, q.subtract(vai.scale(alto * 1.2 * (1 - i / 5.0))), 0.01, 0, i % 2 == 0 ? 0xFF4456 : ACO, a * 0.8f, 0);
			}
			perfil(p, o.lerp(topo, 0.5), topo.subtract(o).normalize(), topo.distanceTo(o) * 0.5, 0.03, 1, a, k);
		}

		private void trinca(Pincel p, Vec3 a, Vec3 b, double f0, double f1, double larg, float t, Camada k) {
			double frente = Math.min(1, (1.5 + t * 1.1) / raio);
			if (frente <= f0) return;
			if (frente < f1) b = a.lerp(b, (frente - f0) / (f1 - f0));
			float q = some(t, 26, vida);
			Vec3 l = b.subtract(a).cross(CIMA);
			if (l.lengthSqr() < 1.0e-8) return;
			double g = k == Camada.LUZ ? larg * 5 : larg * q;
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
					trinca(p, no[i][j], no[i][j + 1], f0, f1, 0.045 * (1.2 - f0), t, k);
					// Fios retos que ligam um raio ao outro
					Vec3 meio = no[i][j + 1].lerp(no[s][j + 1], 0.5);
					trinca(p, no[i][j + 1], meio, f1 * 0.92, f1, 0.022, t, k);
					trinca(p, no[s][j + 1], meio, f1 * 0.92, f1, 0.022, t, k);
				}
			}
			// Barbatanas de lâmina correm pelos raios, da mão para fora, em duas ondas
			for (int onda = 0; onda < 2; onda++) for (int i = 0; i < RAIOS; i++) {
				float s = t - onda * 13 - (i % 2) * 1.5f, dura = 13;
				if (s < 0 || s > dura) continue;
				double f = Pincel.suave(s / dura) * NOS * 0.98;
				int j = (int) f;
				Vec3 o = no[i][j].lerp(no[i][Math.min(NOS, j + 1)], f - j), vai = no[i][Math.min(NOS, j + 1)].subtract(no[i][j]);
				if (vai.lengthSqr() < 1.0e-6) continue;
				vai = vai.normalize();
				double alto = (i % 2 == 0 ? 2.4 : 1.6) * Math.sin(Math.PI * Math.min(1, s / dura * 1.1 + 0.08));
				if (alto > 0.05) barbatana(p, o, vai, alto, some(s, dura - 4, dura), k);
			}
			// Depois da segunda onda, o chão inteiro solta fios para o alto
			for (int i = 0; i < 20; i++) {
				int a = (int) (acaso(i, 11) * RAIOS), j = 1 + (int) (acaso(i, 12) * (NOS - 1));
				Vec3 d = CIMA;
				double alto = 2.5 + 3 * acaso(i, 15);
				fio(p, no[a][j].add(d.scale(alto * 0.45)), d, alto, 0.022, t - 16 - (float) acaso(i, 16) * 5, 9, k);
			}
		}
	}

	// ------------------------------------------------------------------ Corte do Mundo

	/**
	 * Um único corte, em pé, que corre até o horizonte: no ar é uma linha do chão ao céu e, no mesmo plano, o chão se abre numa fenda
	 * que começa e termina em ponta.
	 */
	static final class Mundo extends Corte {
		/** Blocos por tick: o mesmo do servidor. O alcance e o porte vêm dele, conforme o nível. */
		static final int PASSO = 7;
		final int alcance, nos;
		final double porte;
		final Vec3 de, eixo, fora;
		final Vec3[] solo;
		final boolean[] oco;

		Mundo(int dono, Vec3 de, Vec3 dir, int alcance, double porte) {
			super(104);
			this.alcance = alcance;
			this.porte = porte;
			this.nos = alcance / 2 + 1;
			this.solo = new Vec3[nos];
			this.oco = new boolean[nos];
			this.de = de;
			Vec3 d = dir.normalize();
			fora = Math.abs(d.y) > 0.98 ? new Vec3(1, 0, 0) : d.cross(CIMA).normalize();
			eixo = CIMA.cross(fora).normalize();
			Tremor.bater(de, 0.3, 160);
			Tremor.clarear(de, 0x000000, 0.95f, 90);
			Som.corte(de, 1, 0.5f);
			Cinematica.comecar(dono, Cinematica.MUNDO, 0);
		}

		/** Meia largura da fenda a uma distância: a mesma conta do servidor. */
		private double boca(int i) {
			return porte * (0.12 + 1.15 * Math.max(0, Math.sin(Math.PI * Math.min(1, i * 2.0 / alcance))));
		}

		@Override
		void tick(ClientLevel n) {
			if (idade == 0) for (int i = 0; i < nos; i++) {
				Vec3 q = de.add(eixo.scale(i * 2));
				double y = Cortes.chao(n, q.x, q.y + 1, q.z, 16);
				solo[i] = Double.isNaN(y) ? null : new Vec3(q.x, y + 0.04, q.z);
			}
			if (idade == 3) Tremor.impacto(de);
			// Quando o servidor abre o chão, a faixa preta dá lugar ao buraco de verdade
			if (idade % 3 == 0) for (int i = 0; i < nos; i++) if (solo[i] != null && i * 2 < idade * PASSO - 10) oco[i] = n.getBlockState(BlockPos.containing(solo[i].x, solo[i].y - 0.6, solo[i].z)).isAir();
		}

		private void fenda(Pincel p, float t, Camada k) {
			float q = some(t, 58, 98);
			if (q <= 0 || k == Camada.NEVOA) return;
			for (int i = 1; i < nos; i++) {
				Vec3 a = solo[i - 1], b = solo[i];
				float quando = i * 2f / PASSO;
				if (a == null || b == null || t < quando || Math.abs(a.y - b.y) > 3) continue;
				double abre = Pincel.suave((t - quando) / 9), l0 = boca(i - 1) * abre, l1 = boca(i) * abre;
				for (int s = -1; s <= 1; s += 2) {
					Vec3 a1 = a.add(fora.scale(s * l0)), b1 = b.add(fora.scale(s * l1));
					if (k == Camada.MIOLO) {
						int c = Pincel.cor(NANQUIM, q);
						if (!oco[i] && !oco[i - 1]) p.quad(a, c, b, c, b1, c, a1, c);
					} else {
						// Só a borda acesa, fina
						Vec3 a2 = a1.add(fora.scale(s * 0.4)), b2 = b1.add(fora.scale(s * 0.4)), h = fora.scale(s * 0.05);
						int c = Pincel.cor(CARMIM, q * 0.8f), z = Pincel.cor(CARMIM, 0), f = Pincel.cor(FIO, q);
						p.quad(a1, c, b1, c, b2, z, a2, z);
						p.quad(a1.subtract(h), f, b1.subtract(h), f, b1.add(h), f, a1.add(h), f);
					}
				}
			}
		}

		@Override
		void forma(Pincel p, float t, Camada k) {
			fenda(p, t, k);
			// A linha corre, cresce e para longe, onde fica aberta até apagar
			double longe = Math.min(alcance * 0.8, 2 + t * PASSO), alto = 5 + longe * 0.8;
			Vec3 c = de.add(eixo.scale(longe)).add(0, alto - 3, 0);
			float a = some(t, 34, 52), rastro = some(t, 3, 17) * 0.4f;
			double fecha = Pincel.suave((t - 30) / 20);
			unico(p, c, CIMA, alto, (0.07 + longe * 0.011) * (1 - 0.8 * fecha), Pincel.suave(t / 6) * (1 - fecha), a, k);
			if (k == Camada.LUZ && rastro > 0) {
				// O plano por onde a linha passou, liso e quase transparente
				int m = Pincel.cor(CARMIM, rastro), z = Pincel.cor(CARMIM, 0);
				p.quad(c.add(0, -alto, 0), z, c, m, de, z, de.add(0, -1.3, 0), z);
				p.quad(c, m, c.add(0, alto, 0), z, de.add(0, 1, 0), z, de, z);
			}
		}
	}

	/** Enquanto o Corte do Mundo é preparado, uma única linha fina nasce em pé à frente dele. */
	static void anuncio(Pincel p, Vec3 pes, Vec3 olhar, float t, float preparo, Camada k) {
		float q = Pincel.suave(t / preparo);
		unico(p, pes.add(olhar.x * 1.6, 1.4, olhar.z * 1.6), CIMA, 2.6 * q, 0.012 + 0.012 * q, q, Pincel.suave(t / 8) * Efeito.some(t, preparo, preparo + 4), k);
	}
}
