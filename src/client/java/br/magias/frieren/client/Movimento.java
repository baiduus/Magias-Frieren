package br.magias.frieren.client;

import java.util.Random;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

/** Marcas que cada feiticeiro deixa ao correr e ao pular. 1 Gojo, 2 Sukuna, 3 Megumi, 5 Itadori, 6 Naiara. */
final class Movimento {
	private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1), CIMA = new Vec3(0, 1, 0);
	private static final int PRETO = 0x05030A;

	private Movimento() {
	}

	private static int cor(int estilo) {
		return estilo == 2 ? 0xE01830 : estilo == 3 ? 0x5A78D8 : estilo == 5 ? 0x4F9BFF : estilo == 6 ? 0xB8C8FF : 0x8FD0FF;
	}

	/** Um passo da corrida. */
	static final class Pegada extends Efeito {
		final Vec3 c, dir, lado;
		final int estilo;

		Pegada(Vec3 c, Vec3 dir, int estilo) {
			super(estilo == 3 ? 16 : 10);
			this.c = c.add(0, 0.04, 0);
			this.dir = dir.lengthSqr() < 1.0e-6 ? Z : dir.normalize();
			this.lado = this.dir.cross(CIMA);
			this.estilo = estilo;
		}

		@Override
		void tick(ClientLevel n) {
			if (idade == 0 && (estilo == 2 || estilo == 5)) EfeitosJujutsu.detritos(n, c, 0.35, 3);
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			if (estilo == 3) p.disco(c, X, Z, 0.55 * Pincel.suave(t / 4) * some(t, 5, vida), PRETO, 0.9f, 0.55f);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			float a = some(t, 1, vida) * 0.75f;
			for (int i = -1; i <= 1; i++) {
				double h = estilo == 1 ? 0.5 + 0.45 * (i + 1) : 0.12 + 0.3 * (i + 1);
				Vec3 o = c.add(lado.scale(i * 0.24)).add(0, h, 0).subtract(dir.scale(0.3 + t * 0.03));
				p.fita(o, o.subtract(dir.scale(0.8 + 0.35 * i)), 0.035, 0.004, cor(estilo), a, 0);
			}
			if (estilo != 3) {
				double r = 0.15 + Pincel.suave(t / vida) * 0.55;
				p.anel(c, X, Z, r, r + 0.07, cor(estilo), a * 0.7f, 0, 0, Math.TAU);
			}
		}
	}

	/** Arranque do pulo longo, ou o passo dado no ar. */
	static final class Pulo extends Efeito {
		final Vec3 c, dir;
		final int estilo;
		final boolean noAr;

		Pulo(Vec3 c, Vec3 olhar, int estilo, boolean noAr) {
			super(20);
			this.c = c;
			this.estilo = estilo;
			this.noAr = noAr;
			Vec3 d = new Vec3(olhar.x, 0, olhar.z);
			this.dir = d.lengthSqr() < 1.0e-4 ? Z : d.normalize();
			if (estilo == 2 || estilo == 5) Tremor.bater(c, noAr ? 0.18 : 0.26, 9);
		}

		@Override
		void tick(ClientLevel n) {
			if (idade == 0 && !noAr) EfeitosJujutsu.detritos(n, c, estilo == 2 ? 1.5 : estilo == 1 ? 0.5 : 1, estilo == 2 ? 26 : estilo == 1 ? 5 : 16);
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			if (estilo != 3) return;
			float a = some(t, 8, vida);
			if (!noAr) p.disco(c.add(0, 0.04, 0), X, Z, 1.2 * Pincel.suave(t / 5) * a, PRETO, 0.95f, 0.7f);
			else for (int k = 0; k < 5; k++) {
				// Rastro da investida: o corpo ficou para trás em manchas de sombra
				double u = k / 4.0;
				Vec3 b = c.add(dir.scale(u * 4.5 * Pincel.suave(t / 6)));
				p.barra(b.add(0, 0.1, 0), b.add(0, 1.7, 0), 0.34 * a, 0.12 * a, PRETO, a * (0.35f + 0.5f * (float) u), a * 0.2f);
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			float a = some(t, 2, 15);
			int cor = cor(estilo);
			Vec3 o = c.add(0, 0.06, 0);
			for (int k = 0; k < (estilo == 1 ? 3 : 2); k++) {
				double r = Pincel.suave((t - k * 2) / 11) * (estilo == 2 ? 2.4 : 1.8) * (1 - k * 0.28);
				if (t > k * 2) p.anel(o.add(0, -k * 0.22, 0), X, Z, r, r + 0.13, k == 0 ? 0xE8F4FF : cor, a, 0, 0, Math.TAU);
			}
			p.brilho(o, 0.9, cor, a * 0.6f);
			if (estilo == 5) chama(p, t, false);
			if (estilo == 6) agua(p, t, false);
			if (estilo == 2) talhos(p, t, false);
			if (estilo == 3 && noAr) p.fita(c.add(0, 0.9, 0), c.add(dir.scale(4.5 * Pincel.suave(t / 6))).add(0, 0.9, 0), 0.5, 0.15, cor, a * 0.1f, a * 0.45f);
			if (estilo == 1 && noAr) {
				// O ar vira degrau: um hexágono debaixo do pé
				for (int i = 0; i < 6; i++) {
					double g0 = i * Math.TAU / 6, g1 = (i + 1) * Math.TAU / 6, r = 0.75;
					p.fita(o.add(Math.cos(g0) * r, 0, Math.sin(g0) * r), o.add(Math.cos(g1) * r, 0, Math.sin(g1) * r), 0.07, 0.07, 0xCFE8FF, a, a);
				}
				p.disco(o, X, Z, 0.7, cor, a * 0.3f, a * 0.1f);
			}
		}

		/** O pé toca o ar como quem pisa num lago: respingo e uma foice de lua que gira embaixo. */
		private void agua(Pincel p, float t, boolean cheio) {
			Naiara.coroa(p, c.add(0, 0.05, 0), 0.35 + t * 0.06, 0.9 * some(t, 3, 11), t, some(t, 4, 11), cheio, 9);
			if (!noAr) return;
			double g = t * 0.4;
			Naiara.foice(p, c, X.scale(Math.cos(g)).add(Z.scale(Math.sin(g))), Z.scale(Math.cos(g)).subtract(X.scale(Math.sin(g))), 0.9, 0.42, some(t, 5, 13), cheio);
		}

		private void chama(Pincel p, float t, boolean cheio) {
			float a = some(t, 3, 12);
			for (int i = 0; i < 8; i++) {
				double g = i * Math.TAU / 8 + 0.2;
				Vec3 fora = new Vec3(Math.cos(g), 0, Math.sin(g));
				FogoCel.linguaCor(p, c.add(fora.scale(0.35)).add(0, 0.05, 0), fora.scale(0.9).add(0, noAr ? -0.5 : 0.6, 0).subtract(dir.scale(0.5)).normalize(), 0.75 * Pincel.suave(t / 4), 0.09, t, i, a, cheio, FogoCel.ENERGIA);
			}
		}

		private void talhos(Pincel p, float t, boolean escuro) {
			Random r = new Random(17);
			float a = some(t, 4, 15);
			for (int i = 0; i < 6; i++) {
				double g = i * Math.TAU / 6 + r.nextDouble() * 0.6, comp = 0.8 + r.nextDouble() * 1.1;
				Vec3 d = new Vec3(Math.cos(g), noAr ? (r.nextDouble() - 0.5) * 0.8 : 0.02, Math.sin(g));
				Vec3 m = c.add(d.scale(0.5 + comp * 0.5 * Pincel.suave(t / 5))).add(0, noAr ? 0.5 : 0.08, 0), z = d.scale(comp * 0.5);
				if (escuro) {
					p.barra(m.subtract(z), m, 0, 0.05, PRETO, a, a);
					p.barra(m, m.add(z), 0.05, 0, PRETO, a, a);
				} else {
					p.fita(m.subtract(z), m, 0.01, 0.2, 0xE01830, a, a);
					p.fita(m, m.add(z), 0.2, 0.01, 0xE01830, a, a);
				}
			}
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			if (estilo == 5) chama(p, t, true);
			if (estilo == 6) agua(p, t, true);
			if (estilo == 2) talhos(p, t, true);
		}
	}
}
