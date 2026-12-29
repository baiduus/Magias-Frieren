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
 * Os cortes do Santuário, cada um com o seu modelo: lâmina em meia-lua (Desmantelar), fios que fatiam o espaço em
 * painéis (Clivar), rede de fios com folhas de luz (Grade), barbatanas que correm pelo chão (Teia) e o espaço
 * quebrado como vidro (Corte do Mundo).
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

	private static final int ACO = 0xFFF4EE, CORPO = 0xE8283C, FUNDO = 0x7A0414;

	/**
	 * Lâmina em meia-lua, com volume: aresta no meio, fio claro na frente e uma cauda de pinceladas. u vai de ponta a
	 * ponta, v é para onde ela corta.
	 */
	static void lamina(Pincel p, Vec3 c, Vec3 u, Vec3 v, double raio, double grossa, double cauda, float a, int sem, Camada k) {
		if (a <= 0.02f || raio <= 0.02) return;
		int n = 14;
		double arco = 1.25;
		Vec3 w = u.cross(v).normalize();
		Vec3[] fio = new Vec3[n + 1], dorso = new Vec3[n + 1], cima = new Vec3[n + 1], baixo = new Vec3[n + 1];
		double[] g = new double[n + 1];
		for (int i = 0; i <= n; i++) {
			double f = (2.0 * i / n - 1) * arco, larg = Math.pow(Math.cos(f / arco * Math.PI / 2), 0.7);
			g[i] = larg;
			fio[i] = c.add(u.scale(Math.sin(f) * raio)).add(v.scale((Math.cos(f) - 1) * raio * 0.85));
			dorso[i] = fio[i].subtract(v.scale(grossa * larg));
			Vec3 meio = fio[i].lerp(dorso[i], 0.42);
			cima[i] = meio.add(w.scale(grossa * 0.2 * larg));
			baixo[i] = meio.subtract(w.scale(grossa * 0.2 * larg));
		}
		for (int i = 0; i < n; i++) {
			switch (k) {
				case NEVOA -> {
					int x = Pincel.cor(0x3A0008, a * 0.5f), z = Pincel.cor(0x3A0008, 0);
					p.quad(dorso[i], x, dorso[i + 1], x, dorso[i + 1].subtract(v.scale(cauda * g[i + 1])), z, dorso[i].subtract(v.scale(cauda * g[i])), z);
				}
				case LUZ -> {
					p.fita(fio[i], fio[i + 1], grossa * 0.7 * g[i] + 0.02, grossa * 0.7 * g[i + 1] + 0.02, 0xFF2038, a * 0.9f, a * 0.9f);
					int x = Pincel.cor(CARMIM, a * 0.6f), z = Pincel.cor(CARMIM, 0);
					p.quad(dorso[i], x, dorso[i + 1], x, dorso[i + 1].subtract(v.scale(cauda * 0.8 * g[i + 1])), z, dorso[i].subtract(v.scale(cauda * 0.8 * g[i])), z);
				}
				case MIOLO -> {
					// Só as faces voltadas para a câmera: a aresta separa o lado claro do escuro
					boolean deCima = w.dot(p.cam.subtract(c)) > 0;
					Vec3[] m = deCima ? cima : baixo;
					int claro = Pincel.cor(deCima ? ACO : 0xFFC0B8, a), corpo = Pincel.cor(deCima ? CORPO : 0xB81428, a), fundo = Pincel.cor(FUNDO, a);
					p.quad(fio[i], claro, fio[i + 1], claro, m[i + 1], corpo, m[i], corpo);
					p.quad(m[i], corpo, m[i + 1], corpo, dorso[i + 1], fundo, dorso[i], fundo);
				}
			}
		}
		if (k != Camada.MIOLO) return;
		// Pinceladas secas de nanquim que a lâmina arrasta
		for (int j = 0; j < 9; j++) {
			int i = 1 + (int) (acaso(j, sem) * (n - 1));
			double comp = cauda * (0.35 + 0.8 * acaso(j, sem + 1)) * g[i];
			Vec3 q = dorso[i].add(u.scale((acaso(j, sem + 2) - 0.5) * raio * 0.1));
			p.barra(q, q.subtract(v.scale(comp)), 0.018 + 0.03 * acaso(j, sem + 3) * raio * 0.4, 0.002, j % 3 == 0 ? 0x8A0816 : NANQUIM, a * 0.95f, 0);
		}
	}

	/** Fio de navalha: reto, finíssimo, aparece inteiro num instante, brilha branco e esfria até o preto. */
	static void fio(Pincel p, Vec3 c, Vec3 u, double comp, double larg, float t, float dura, Camada k) {
		if (t < 0 || t > dura) return;
		double abre = Pincel.suave(t / 1.4f);
		float q = t / dura, a = q < 0.55f ? 1 : 1 - (q - 0.55f) / 0.45f;
		Vec3 x = c.subtract(u.scale(comp * 0.5)), z = x.add(u.scale(comp * abre)), m = x.lerp(z, 0.5);
		double l = larg * (1 - 0.55 * q);
		switch (k) {
			case NEVOA -> { }
			case LUZ -> {
				double aura = l * (q < 0.25f ? 9 : 5) + 0.02;
				p.fita(x, m, 0.004, aura, CARMIM, a * 0.8f, a * 0.8f);
				p.fita(m, z, aura, 0.004, CARMIM, a * 0.8f, a * 0.8f);
				int cor = Pincel.misturar(0xFFFFFF, 0xFF3044, Math.min(1, q * 2.2f));
				p.barra(x, m, 0, l * 1.7, cor, a, a);
				p.barra(m, z, l * 1.7, 0, cor, a, a);
			}
			case MIOLO -> {
				if (q < 0.2f) return;
				p.barra(x, m, 0, l * 0.7, NANQUIM, a, a);
				p.barra(m, z, l * 0.7, 0, NANQUIM, a, a);
			}
		}
	}

	/** O espaço quebrado: uma fenda torta, preta por dentro, com lascas de vidro que se soltam da borda. */
	static void fenda(Pincel p, Vec3 c, Vec3 u, Vec3 v, double comp, double larg, float t, float dura, int sem, Camada k) {
		if (t < 0 || t > dura) return;
		double abre = Pincel.suave(t / Math.min(3, dura * 0.3f)), fecha = Math.pow(Math.clamp((t - dura * 0.6) / (dura * 0.4), 0, 1), 1.4), vivo = abre * (1 - fecha);
		if (vivo <= 0.01) return;
		int n = 15;
		Vec3[] x = new Vec3[n + 1], z = new Vec3[n + 1];
		for (int i = 0; i <= n; i++) {
			double f = (double) i / n, torto = (acaso(i, sem) - 0.5) * larg * 1.5 * Math.min(1, Math.min(f, 1 - f) * 8), cheio = Math.pow(Math.sin(Math.PI * f), 0.6);
			Vec3 q = c.add(u.scale(comp * abre * (f - 0.5))).add(v.scale(torto));
			x[i] = q.add(v.scale(larg * cheio * vivo * (0.35 + 0.9 * acaso(i, sem + 1))));
			z[i] = q.subtract(v.scale(larg * cheio * vivo * (0.35 + 0.9 * acaso(i, sem + 2))));
		}
		float a = (float) Math.min(1, vivo * 1.6);
		for (int i = 0; i < n; i++) {
			switch (k) {
				case NEVOA -> { }
				case LUZ -> {
					double l = 0.02 + larg * 0.14;
					p.fita(x[i], x[i + 1], l * 4, l * 4, CARMIM, a * 0.75f, a * 0.75f);
					p.fita(z[i], z[i + 1], l * 4, l * 4, CARMIM, a * 0.75f, a * 0.75f);
					p.barra(x[i], x[i + 1], l, l, FIO, a, a);
					p.barra(z[i], z[i + 1], l, l, FIO, a, a);
				}
				case MIOLO -> {
					int cor = Pincel.cor(NANQUIM, a);
					p.quad(x[i], cor, x[i + 1], cor, z[i + 1], cor, z[i], cor);
				}
			}
		}
		// Lascas: triângulos finos que giram para longe da fenda
		Vec3 w = u.cross(v).normalize();
		int lascas = (int) Math.min(16, 5 + comp * 0.3);
		float sai = Pincel.suave(t / (dura * 0.8f)), b = a * (1 - sai * 0.6f);
		for (int i = 0; i < lascas; i++) {
			double f = acaso(i, sem + 5) - 0.5, lad = i % 2 == 0 ? 1 : -1, tam = larg * (0.5 + 1.3 * acaso(i, sem + 6));
			Vec3 o = c.add(u.scale(comp * 0.8 * f)).add(v.scale(lad * larg * (1 + 3.5 * sai * (0.4 + acaso(i, sem + 7))))).add(w.scale((acaso(i, sem + 8) - 0.5) * larg * 4 * sai));
			double gira = acaso(i, sem + 9) * 6 + t * 0.12 * lad;
			Vec3 e0 = u.scale(Math.cos(gira)).add(w.scale(Math.sin(gira))), e1 = v.add(w.scale(Math.cos(gira) * 0.6)).normalize();
			Vec3 q0 = o.add(e0.scale(tam)), q1 = o.add(e1.scale(tam * 0.55)), q2 = o.subtract(e0.scale(tam * 0.4)).subtract(e1.scale(tam * 0.3));
			if (k == Camada.MIOLO) {
				int cor = Pincel.cor(i % 3 == 0 ? 0x4A0612 : 0x14020A, b * 0.85f);
				p.quad(q0, cor, q1, cor, q2, cor, q0, cor);
			} else if (k == Camada.LUZ) {
				p.barra(q0, q1, 0.012 + larg * 0.03, 0.006, FIO, b, b);
				p.barra(q1, q2, 0.006, 0.012 + larg * 0.03, 0xFF6070, b, b);
			}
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
			int sem = (int) (semente & 1023), tipo = (int) (semente & 3);
			if (f <= 1.05f) {
				double anda = Math.min(1, f) * comp, cresce = tam * (0.45 + 0.4 * Math.min(1, f * 1.7));
				Vec3 o = de.add(dir.scale(anda));
				float a = Math.min(1, t * 1.5f + 0.35f);
				double cauda = Math.min(anda + 0.3, 2.6 + comp * 0.06);
				if (tipo == 3) {
					// Duas lâminas cruzadas
					Vec3 x = u.cross(dir).normalize();
					lamina(p, o, u.add(x.scale(0.55)).normalize(), v, cresce * 0.85, 0.36, cauda, a, sem, k);
					lamina(p, o.subtract(dir.scale(0.4)), u.subtract(x.scale(0.55)).normalize(), v, cresce * 0.85, 0.36, cauda, a, sem + 7, k);
				} else {
					lamina(p, o, u, v, cresce, 0.62, cauda, a, sem, k);
					// Lâminas menores que acompanham a principal, uma de cada lado
					Vec3 x = u.cross(dir).normalize();
					for (int e = -1; e <= 1 && tipo != 0; e += 2) lamina(p, o.subtract(dir.scale(0.9)).add(x.scale(e * 0.35)).add(u.scale(e * cresce * 0.35)), u, v, cresce * 0.42, 0.2, cauda * 0.6, a * 0.85f, sem + e * 5, k);
				}
			}
			float s = t - viagem;
			if (s >= 0) {
				// Onde acerta, um fio atravessa tudo; logo depois o espaço cede e lasca
				Vec3 outro = u.cross(dir).normalize(), o = ate.subtract(dir.scale(0.15));
				fio(p, o, u, tam * 2.8, 0.035, s, 9, k);
				fenda(p, o, u, outro, tam * 1.25, 0.1, s - 1.2f, 13, sem, k);
				if (k == Camada.LUZ) {
					Random r = new Random(semente);
					float a = some(s, 1, 8);
					for (int i = 0; i < 9; i++) {
						Vec3 d = outro.scale(i % 2 == 0 ? 1 : -1).add(u.scale(r.nextGaussian() * 0.9)).add(dir.scale(-0.4)).normalize();
						double q = 0.2 + Pincel.suave(s / 7) * (0.8 + r.nextDouble());
						p.fita(ate.add(d.scale(q)), ate.add(d.scale(q + 0.4)), 0.035, 0.004, i % 3 == 0 ? FIO : 0xFF5A60, a, 0);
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
			Som.corte(c, cortes > 6 ? 1 : cortes > 2 ? 0.75f : 0.5f, cortes > 6 ? 0.85f : 1.1f);
		}

		@Override
		void tick(ClientLevel n) {
			var r = n.getRandom();
			if (idade < cortes) for (int i = 0; i < 3; i++) n.addParticle(new DustParticleOptions(i == 0 ? 0x1A0004 : 0x9A0A14, 1.2f), c.x, c.y, c.z, r.nextGaussian() * 0.35, r.nextGaussian() * 0.35, r.nextGaussian() * 0.35);
			if (cortes > 6 && idade == cortes) {
				Som.corte(c, 1, 0.7f);
				Tremor.bater(c, 0.5, 14);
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
				fio(p, perto.add(l.scale(desvio[i] * tamanho)), i % 4 < 2 ? d : d.scale(-1), tamanho * comp[i] * 1.35, 0.012 + tamanho * 0.006, t - i * 0.55f, 9, k);
			}
			if (cortes > 3) paineis(p, t - cortes * 0.55f, perto, k);
			if (cortes > 6) {
				float s = t - cortes * 0.9f;
				Vec3 d = u.scale(0.72).add(w.scale(0.7)).normalize(), n = u.scale(-0.7).add(w.scale(0.72)).normalize();
				fio(p, c.subtract(frente.scale(0.5)), d, tamanho * 4.6, 0.07, s, 11, k);
				fenda(p, c.subtract(frente.scale(0.5)), d, n, tamanho * 2.6, 0.17, s - 1, 13, 5, k);
				if (k == Camada.LUZ && s > 0) {
					double e = Pincel.suave(s / 9) * tamanho * 1.7;
					p.anel(c, u, w, e, e + 0.14, 0xFF4A4A, some(s, 0, 9), 0, 0, Math.TAU);
				}
			}
		}

		/** O pedaço de espaço em volta do alvo foi fatiado: as placas escorregam ao longo dos cortes e caem. */
		private void paineis(Pincel p, float s, Vec3 o, Camada k) {
			if (s < 0 || s > 13 || k == Camada.NEVOA) return;
			Vec3 d = direcao(0), l = u.scale(-Math.sin(giro[0])).add(w.scale(Math.cos(giro[0])));
			int lado = cortes > 6 ? 4 : 3;
			double cel = tamanho * 0.95 / lado, anda = Pincel.suave(s / 7);
			float a = some(s, 5, 13);
			for (int i = 0; i < lado; i++) for (int j = 0; j < lado; j++) {
				double x = (i - (lado - 1) / 2.0) * cel, y = (j - (lado - 1) / 2.0) * cel, foge = (j % 2 == 0 ? 1 : -1) * cel * 0.5 * anda;
				double cai = Math.max(0, s - 4) * Math.max(0, s - 4) * 0.012 * (0.5 + acaso(i * 7 + j, 3));
				Vec3 q = o.add(d.scale(x + foge)).add(l.scale(y)).add(frente.scale((acaso(i * 7 + j, 4) - 0.5) * 0.5 * anda)).add(0, -cai, 0);
				Vec3 dx = d.scale(cel * 0.47), dy = l.scale(cel * 0.47);
				Vec3 v0 = q.subtract(dx).subtract(dy), v1 = q.add(dx).subtract(dy), v2 = q.add(dx).add(dy), v3 = q.subtract(dx).add(dy);
				if (k == Camada.MIOLO) {
					int e = Pincel.cor(0x2A040C, a * 0.4f), f = Pincel.cor(0x8A0A1C, a * 0.4f);
					p.quad(v0, e, v1, f, v2, e, v3, f);
				} else {
					p.barra(v0, v1, 0.014, 0.014, FIO, a, a);
					p.barra(v3, v2, 0.014, 0.014, 0xFF5060, a, a);
					p.barra(v0, v3, 0.01, 0.01, 0xFF5060, a * 0.8f, a * 0.8f);
					p.barra(v1, v2, 0.01, 0.01, FIO, a * 0.8f, a * 0.8f);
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
			Som.corte(de, 1, 0.82f);
			Som.corte(de, 1, 1.2f);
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

		private static final int FIOS = 4;

		@Override
		void forma(Pincel p, float t, Camada k) {
			float solta = Math.max(0, t - viagem), a = some(solta, 3, 14);
			double f = Math.clamp(t / viagem, 0, 1), passo = LADO * 2 / FIOS;
			Vec3 c = de.add(dir.scale(f * comp));
			double tras = Math.min(f * comp, 4.5) * (1 - 0.7 * Pincel.suave(solta / 8)), nasce = Pincel.suave(t / 3);
			for (int e = 0; e < 2; e++) {
				Vec3 x = e == 0 ? u : w, y = e == 0 ? w : u;
				for (int i = 0; i <= FIOS; i++) {
					double barriga = 0.35 * Math.sin(Math.PI * i / FIOS);
					Vec3 o = c.add(y.scale((i - FIOS / 2.0) * passo * nasce)).add(dir.scale(barriga));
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
							p.fita(q0, o, 0.01, 0.22, CARMIM, a * 0.85f, a * 0.85f);
							p.fita(o, q1, 0.22, 0.01, CARMIM, a * 0.85f, a * 0.85f);
							p.barra(q0, o, 0.002, 0.05, ACO, a, a);
							p.barra(o, q1, 0.05, 0.002, ACO, a, a);
						}
						case MIOLO -> {
							p.barra(q0, o, 0, 0.018, NANQUIM, a, a);
							p.barra(o, q1, 0.018, 0, NANQUIM, a, a);
						}
					}
				}
			}
			if (k == Camada.LUZ) for (int i = 0; i <= FIOS; i++) for (int j = 0; j <= FIOS; j++) {
				// Os nós faíscam e soltam riscos compridos para trás
				Vec3 o = c.add(w.scale((i - FIOS / 2.0) * passo * nasce)).add(u.scale((j - FIOS / 2.0) * passo * nasce));
				p.brilho(o, 0.16 + 0.1 * acaso(i * 9 + j, (int) t), 0xFFB0A8, a);
				p.fita(o, o.subtract(dir.scale(tras * 1.3)), 0.05, 0.003, 0xFF4050, a * 0.8f, 0);
			}
			if (solta > 0) {
				// Ao bater, os cubos de espaço recortados saem do lugar
				for (int i = 0; i < FIOS; i++) for (int j = 0; j < FIOS; j++) {
					double sai = Pincel.suave(solta / 10) * (0.4 + 1.6 * acaso(i * 5 + j, 2));
					Vec3 o = c.add(w.scale((i - 1.5) * passo * (1 + sai * 0.12))).add(u.scale((j - 1.5) * passo * (1 + sai * 0.12))).add(dir.scale(sai));
					Vec3 dx = u.scale(passo * 0.42), dy = w.scale(passo * 0.42);
					if (k == Camada.MIOLO) {
						int m = Pincel.cor(0x1A0208, a * 0.45f), z = Pincel.cor(0x6A0818, a * 0.45f);
						p.quad(o.subtract(dx).subtract(dy), m, o.add(dx).subtract(dy), z, o.add(dx).add(dy), m, o.subtract(dx).add(dy), z);
					} else if (k == Camada.LUZ) {
						p.barra(o.subtract(dx).subtract(dy), o.add(dx).subtract(dy), 0.02, 0.02, 0xFF6070, a, a);
						p.barra(o.subtract(dx).subtract(dy), o.subtract(dx).add(dy), 0.02, 0.02, FIO, a, a);
					}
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
			Som.corte(c, 1, 0.75f);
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
			if (idade == 16) {
				Tremor.bater(c, 0.6, 18);
				Som.corte(c, 1, 1);
			}
		}

		/** Lâmina curva cravada no chão, como a barbatana de um tubarão, com aresta e fio aceso. */
		private void barbatana(Pincel p, Vec3 o, Vec3 vai, double alto, float t, float a, int sem, Camada k) {
			Vec3 l = vai.cross(CIMA).normalize();
			int n = 7;
			Vec3[] fr = new Vec3[n + 1], tr = new Vec3[n + 1], md = new Vec3[n + 1];
			for (int i = 0; i <= n; i++) {
				double h = (double) i / n, larg = alto * 0.55 * Math.pow(1 - h, 0.8);
				Vec3 q = o.add(0, alto * h, 0).subtract(vai.scale(alto * 0.62 * h * h));
				fr[i] = q.add(vai.scale(larg * 0.5));
				tr[i] = q.subtract(vai.scale(larg * 0.6));
				md[i] = q.add(l.scale((l.dot(p.cam.subtract(o)) > 0 ? 1 : -1) * larg * 0.22));
			}
			for (int i = 0; i < n; i++) {
				if (k == Camada.MIOLO) {
					int claro = Pincel.cor(ACO, a), corpo = Pincel.cor(CORPO, a), fundo = Pincel.cor(FUNDO, a);
					p.quad(fr[i], claro, fr[i + 1], claro, md[i + 1], corpo, md[i], corpo);
					p.quad(md[i], corpo, md[i + 1], corpo, tr[i + 1], fundo, tr[i], fundo);
				} else if (k == Camada.LUZ) {
					p.fita(fr[i], fr[i + 1], alto * 0.2, alto * 0.16, 0xFF2038, a * 0.9f, a * 0.9f);
					p.fita(tr[i], tr[i].subtract(vai.scale(alto * 0.9)), alto * 0.12, 0.01, CARMIM, a * 0.5f, 0);
				} else {
					int x = Pincel.cor(0x3A0008, a * 0.4f), z = Pincel.cor(0x3A0008, 0);
					p.quad(tr[i], x, tr[i + 1], x, tr[i + 1].subtract(vai.scale(alto)), z, tr[i].subtract(vai.scale(alto)), z);
				}
			}
			if (k == Camada.LUZ) for (int i = 0; i < 4; i++) {
				Vec3 d = l.scale(i % 2 == 0 ? 1 : -1).add(0, 0.7 + acaso(i, sem + (int) t), 0).subtract(vai.scale(0.6)).normalize();
				p.fita(o, o.add(d.scale(0.5 + acaso(i, sem))), 0.05, 0.004, 0xFF8A70, a, 0);
			}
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
			// Barbatanas de lâmina correm pelos raios, da mão para fora, em duas ondas
			for (int onda = 0; onda < 2; onda++) for (int i = 0; i < RAIOS; i++) {
				float s = t - onda * 13 - (i % 3) * 0.8f, dura = 13;
				if (s < 0 || s > dura) continue;
				double f = Pincel.suave(s / dura) * NOS * 0.98;
				int j = (int) f;
				Vec3 o = no[i][j].lerp(no[i][Math.min(NOS, j + 1)], f - j), vai = no[i][Math.min(NOS, j + 1)].subtract(no[i][j]);
				if (vai.lengthSqr() < 1.0e-6) continue;
				vai = vai.normalize();
				double alto = (1.5 + 1.1 * acaso(i, onda + 3)) * Math.sin(Math.PI * Math.min(1, s / dura * 1.1 + 0.08));
				if (alto > 0.05) barbatana(p, o, vai, alto, t, some(s, dura - 4, dura), i + onda * 20, k);
			}
			// Depois da segunda onda, o chão inteiro solta fios para o alto
			for (int i = 0; i < 20; i++) {
				int a = (int) (acaso(i, 11) * RAIOS), j = 1 + (int) (acaso(i, 12) * (NOS - 1));
				Vec3 d = new Vec3((acaso(i, 13) - 0.5) * 0.7, 1, (acaso(i, 14) - 0.5) * 0.7).normalize();
				double alto = 2.5 + 3 * acaso(i, 15);
				fio(p, no[a][j].add(d.scale(alto * 0.45)), d, alto, 0.03, t - 16 - (float) acaso(i, 16) * 5, 9, k);
			}
			if (k == Camada.LUZ) {
				double e = Pincel.suave(t / 14) * raio;
				p.anel(c.add(0, 0.1, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), e, e + 0.9, 0xFF3A2A, some(t, 3, 16) * 0.8f, 0, 0, Math.TAU);
			}
		}
	}

	// ------------------------------------------------------------------ Corte do Mundo

	/**
	 * Um único corte que divide tudo até o horizonte: o ar, o chão e o céu. O leque passa, a fenda fica suspensa,
	 * e um abismo se abre por baixo dela, de ponta a ponta.
	 */
	static final class Mundo extends Corte {
		/** Blocos por tick: o mesmo do servidor. O alcance e o porte vêm dele, conforme o nível. */
		static final int PASSO = 7;
		final int alcance, nos;
		final double porte;
		final Vec3 de, dir, lado, eixo, fora;
		final Vec3[] solo;
		final boolean[] oco;
		final double[] torto;

		Mundo(int dono, Vec3 de, Vec3 dir, int alcance, double porte) {
			super(104);
			this.alcance = alcance;
			this.porte = porte;
			this.nos = alcance / 2 + 1;
			this.solo = new Vec3[nos];
			this.oco = new boolean[nos];
			this.torto = new double[nos];
			this.de = de;
			this.dir = dir.normalize();
			double g = Math.toRadians(-6);
			Vec3 plano = Math.abs(this.dir.y) > 0.98 ? new Vec3(1, 0, 0) : this.dir.cross(CIMA).normalize();
			lado = plano.scale(Math.cos(g)).add(plano.cross(this.dir).normalize().scale(Math.sin(g)));
			eixo = CIMA.cross(plano).normalize();
			fora = plano;
			Random r = new Random(31);
			for (int i = 0; i < nos; i++) torto[i] = 0.75 + r.nextDouble() * 0.5;
			Tremor.bater(de, 1, 160);
			Tremor.clarear(de, 0x000000, 0.95f, 90);
			Som.corte(de, 1, 0.5f);
			Som.corte(de, 1, 0.62f);
			Som.corte(de, 1, 0.95f);
			Cinematica.comecar(dono, Cinematica.MUNDO, 0);
		}

		/** Meia largura do abismo a uma distância. */
		private double boca(int i) {
			return porte * (2.2 + Math.min(6.5, i * 2 * 0.12)) * torto[i];
		}

		@Override
		void tick(ClientLevel n) {
			if (idade == 0) for (int i = 0; i < nos; i++) {
				Vec3 q = de.add(eixo.scale(i * 2));
				double y = Cortes.chao(n, q.x, q.y + 1, q.z, 16);
				solo[i] = Double.isNaN(y) ? null : new Vec3(q.x, y + 0.04, q.z);
			}
			if (idade == 3) Tremor.impacto(de);
			if (idade < 18) {
				double d = idade * PASSO + 4;
				for (int i = -3; i <= 3; i++) EfeitosJujutsu.detritos(n, de.add(dir.scale(d)).add(lado.scale(i * (1 + d * 0.14))), 3, 16);
				Tremor.bater(de, 0.16, 160);
				if (idade % 4 == 2) Som.corte(de.add(dir.scale(Math.min(40, d))), 1, 0.7f + idade * 0.02f);
			}
			var r = n.getRandom();
			for (int k = 0; k < 7 && idade < 62; k++) {
				int i = r.nextInt(nos);
				if (solo[i] == null || i * 2 > idade * PASSO) continue;
				// Quando o servidor abriu o chão, a faixa preta dá lugar ao buraco de verdade
				if (idade % 3 == 0) oco[i] = n.getBlockState(BlockPos.containing(solo[i].x, solo[i].y - 0.6, solo[i].z)).isAir();
				Vec3 q = solo[i].add(fora.scale((r.nextDouble() - 0.5) * boca(i) * 2));
				n.addParticle(k % 3 == 0 ? ParticleTypes.CAMPFIRE_SIGNAL_SMOKE : new DustParticleOptions(0x9A0A18, 1.8f), q.x, q.y, q.z, 0, 0.12 + r.nextDouble() * 0.2, 0);
				if (k < 3) EfeitosJujutsu.detritos(n, q, 2.5, 8);
			}
			if (idade % 3 == 0) for (int i = 0; i < nos; i++) if (solo[i] != null && i * 2 < idade * PASSO - 10) oco[i] = n.getBlockState(BlockPos.containing(solo[i].x, solo[i].y - 0.6, solo[i].z)).isAir();
		}

		private void abismo(Pincel p, float t, Camada k) {
			float q = some(t, 58, 98);
			if (q <= 0) return;
			for (int i = 1; i < nos; i++) {
				Vec3 a = solo[i - 1], b = solo[i];
				float quando = i * 2f / PASSO;
				if (a == null || b == null || t < quando || Math.abs(a.y - b.y) > 3) continue;
				double abre = Pincel.suave((t - quando) / 6), l0 = boca(i - 1) * abre, l1 = boca(i) * abre;
				for (int s = -1; s <= 1; s += 2) {
					Vec3 a1 = a.add(fora.scale(s * l0)), b1 = b.add(fora.scale(s * l1));
					if (k == Camada.MIOLO) {
						int c = Pincel.cor(NANQUIM, q);
						if (!oco[i] && !oco[i - 1]) p.quad(a, c, b, c, b1, c, a1, c);
					} else if (k == Camada.LUZ) {
						// Borda em brasa e uma cortina de luz subindo de dentro
						Vec3 a2 = a1.add(fora.scale(s * 0.9)), b2 = b1.add(fora.scale(s * 0.9));
						int c = Pincel.cor(CARMIM, q * 0.95f), z = Pincel.cor(CARMIM, 0), f = Pincel.cor(FIO, q);
						p.quad(a1, c, b1, c, b2, z, a2, z);
						p.quad(a1.subtract(fora.scale(s * 0.1)), f, b1.subtract(fora.scale(s * 0.1)), f, b1.add(fora.scale(s * 0.1)), f, a1.add(fora.scale(s * 0.1)), f);
						double alto = (2.5 + 5 * Math.abs(Math.sin(i * 1.7 + t * 0.21))) * some(t, 22, 66) * abre;
						int v = Pincel.cor(CARMIM, q * 0.5f);
						p.quad(a1.add(0, -2, 0), v, b1.add(0, -2, 0), v, b1.add(0, alto, 0), z, a1.add(0, alto, 0), z);
					}
				}
			}
		}

		@Override
		void forma(Pincel p, float t, Camada k) {
			double frente = Math.min(alcance, t * PASSO);
			abismo(p, t, k);
			float a = some(t, 4, 18);
			if (a > 0 && k != Camada.NEVOA) {
				Vec3 m = de.add(dir.scale(frente));
				double w = 3 + frente * 0.42;
				int perto = Pincel.cor(k == Camada.LUZ ? CARMIM : NANQUIM, a * (k == Camada.LUZ ? 0.35f : 0.6f)), longe = Pincel.cor(k == Camada.LUZ ? FIO : NANQUIM, a * (k == Camada.LUZ ? 0.55f : 0.85f));
				p.quad(de.subtract(lado.scale(0.6)), perto, de.add(lado.scale(0.6)), perto, m.add(lado.scale(w)), longe, m.subtract(lado.scale(w)), longe);
			}
			// A lâmina que abre caminho, cada vez maior
			if (t < 19) lamina(p, de.add(dir.scale(frente + 2)), lado, dir, 4 + frente * 0.42, 0.9 + frente * 0.05, 5 + frente * 0.25, some(t, 13, 19), 3, k);
			for (int i = 0; i * 16 + 9 < alcance; i++) {
				double d = 9 + i * 16;
				float s = t - (float) d / PASSO;
				double treme = Math.sin(t * 2.3 + i) * 0.04 * (1 + i);
				fenda(p, de.add(dir.scale(d)).add(0, 0.5 + d * 0.06 + treme, 0), i % 2 == 0 ? lado : lado.scale(-1), CIMA, 11 + d * 1.1, 0.34 + i * 0.2, s, 52, i * 13, k);
			}
			// O céu também racha
			Vec3 alto = de.add(eixo.scale(alcance)).add(0, 34, 0);
			fenda(p, alto, fora.scale(0.97).add(CIMA.scale(0.24)).normalize(), CIMA, 175, 3.4, t - 16, 74, 91, k);
			for (int i = 0; i < 6; i++) {
				double x = (i - 2.5) * 24;
				fenda(p, alto.add(fora.scale(x)).add(0, x * 0.24 + (i % 2 == 0 ? 11 : -11), 0), fora.scale(0.35).add(CIMA.scale(i % 2 == 0 ? 0.9 : -0.9)).normalize(), fora, 28, 1, t - 20 - i * 1.5f, 60, i * 7 + 200, k);
			}
			if (k == Camada.LUZ) {
				Random r = new Random(77);
				float b = some(t, 24, 62);
				for (int i = 0; i < 60; i++) {
					double d = 7 + r.nextDouble() * (alcance - 12), x = (r.nextDouble() - 0.5) * d * 0.72;
					Vec3 o = de.add(dir.scale(d)).add(lado.scale(x));
					float s = t - (float) d / PASSO;
					double sobe = r.nextBoolean() ? 1 : -1, torce = r.nextGaussian() * 0.4, comp = 0.6 + r.nextDouble() * 2.6;
					if (s < 0) continue;
					Vec3 vai = CIMA.scale(sobe).add(lado.scale(torce));
					double q = Pincel.suave(s / 16) * comp;
					p.fita(o.add(vai.scale(q)), o.add(vai.scale(q + 0.7)), 0.07 + d * 0.001, 0.005, i % 3 == 0 ? FIO : 0xFF3040, b, 0);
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
			// Alternam fios de navalha e pequenas lascas no espaço
			if (i % 3 == 0) fenda(p, o, u, u.cross(CIMA).normalize(), comp, 0.05, t - quando, 9, i, k);
			else fio(p, o, u, comp * 1.5, 0.016, t - quando, 7, k);
		}
	}
}
