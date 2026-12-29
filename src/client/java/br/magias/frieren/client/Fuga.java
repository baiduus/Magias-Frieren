package br.magias.frieren.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Fuga, com a sequência e os tempos do Fuga do Yas (mod Herois_baiduu, do mesmo autor):
 * chama entre as mãos, palmas em 95, arco de 144 a 200, flecha, esfera por 80 ticks e coluna.
 */
final class Fuga {
	private static final Vec3 X = new Vec3(1, 0, 0);
	private static final Vec3 Z = new Vec3(0, 0, 1);
	private static final Vec3 CIMA = new Vec3(0, 1, 0);

	private Fuga() {
	}

	private static float fase(float t, float a, float b) {
		float f = Math.clamp((t - a) / (b - a), 0f, 1f);
		return f * f * (3 - 2 * f);
	}

	private static double acaso(int i, int k) {
		double x = Math.sin(i * 127.1 + k * 311.7) * 43758.5453;
		return x - Math.floor(x);
	}

	static final class Carga extends Efeito {
		static final int PALMAS = 95, ARCO = 144, SOLTA = 200;
		final int dono;
		final Som som;

		Carga(int dono) {
			super(SOLTA + 2);
			this.dono = dono;
			Entity e = entidade();
			som = e == null ? null : Som.tocar("fuga.carga", e.position(), 48);
			Cinematica.comecar(dono, Cinematica.FUGA, 144);
		}

		private Entity entidade() {
			var n = Minecraft.getInstance().level;
			return n == null ? null : n.getEntity(dono);
		}

		private static Vec3 frente(Entity e, float pt) {
			double y = Math.toRadians(e.getViewYRot(pt));
			return new Vec3(-Math.sin(y), 0, Math.cos(y));
		}

		@Override
		void tick(ClientLevel n) {
			Entity e = entidade();
			if (e == null || !e.isAlive()) {
				if (som != null) som.parar();
				idade = vida;
				return;
			}
			var r = n.getRandom();
			Vec3 pes = e.position();
			Tremor.vinheta(0x1A0200, 0.35f + 0.35f * fase(idade, 60, 190));
			if (idade > ARCO) Tremor.bater(pes, 0.04 + 0.05 * fase(idade, ARCO, SOLTA), 14);
			if (idade == PALMAS) {
				Tremor.bater(pes, 0.8, 16);
				Tremor.clarear(pes, 0xFFB060, 0.6f, 14);
				EfeitosJujutsu.detritos(n, pes, 2.4, 40);
			}
			for (int i = 0; i < (idade < PALMAS ? 1 : 3); i++) {
				double a = r.nextDouble() * Math.TAU, d = 0.8 + r.nextDouble() * 2.2;
				n.addParticle(ParticleTypes.SMALL_FLAME, pes.x + Math.cos(a) * d, pes.y + 0.1, pes.z + Math.sin(a) * d, 0, 0.05 + r.nextDouble() * 0.07, 0);
			}
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			Entity e = entidade();
			if (e == null) return;
			Vec3 pes = e.getPosition(pt);
			float a = fase(t, 10, 80) * some(t, 194, vida);
			p.disco(pes.add(0, 0.03, 0), X, Z, 3.4 * fase(t, 0, 90), 0x140202, 0.85f * a, 0);
			for (int i = 0; i < 9; i++) {
				double g = i * Math.TAU / 9 + 0.3;
				Fogo.fumaca(p, pes.add(Math.cos(g) * 1.7, 0, Math.sin(g) * 1.7), new Vec3(-Math.cos(g) * 0.2, 1, -Math.sin(g) * 0.2).normalize(), 2.2 + acaso(i, 1) * 1.6, 0.34, t, i, 0.3f * a);
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			Entity e = entidade();
			if (e == null) return;
			Vec3 pes = e.getPosition(pt);
			Vec3 f = frente(e, pt);
			Vec3 l = new Vec3(-f.z, 0, f.x);
			boolean fp = e == Minecraft.getInstance().getCameraEntity() && Minecraft.getInstance().options.getCameraType().isFirstPerson();
			float a = some(t, 198, vida);
			// Chão em brasa
			float chao = fase(t, 20, 120);
			for (int i = 0; i < 26; i++) {
				double g = i * Math.TAU / 26 + acaso(i, 3);
				double d = (1.1 + acaso(i, 4) * 1.5) * chao;
				Fogo.labareda(p, pes.add(Math.cos(g) * d, 0, Math.sin(g) * d), new Vec3(-Math.cos(g) * 0.25, 1, -Math.sin(g) * 0.25).normalize(), (0.35 + acaso(i, 5) * 0.7) * chao * (1 + fase(t, ARCO, SOLTA)), 0.17, t, i, Fogo.FUGA, a * 0.8f);
			}
			p.anel(pes.add(0, 0.05, 0), X, Z, 2.7 * chao, 3.1 * chao, 0xFF4A10, a * 0.5f, 0, 0, Math.TAU);

			Vec3 centro = pes.add(f.scale(fp ? 0.9 : 0.56)).add(0, fp ? 1.32 : 1.2, 0);
			if (t < ARCO) {
				float abre = fase(t, 48, 66) * (1 - fase(t, 88, 95));
				float bola = fase(t, 4, 48) * (1 - 0.35f * abre);
				Vec3 dir = l.scale(0.60 * abre).add(0, -0.36 * abre, 0);
				Vec3 mr = centro.add(dir), me = centro.subtract(dir);
				// Fios de fogo que o corpo puxa do ar
				float puxa = t < PALMAS ? 1 : 1 - fase(t, 128, ARCO);
				for (int i = 0; i < 12; i++) {
					double ciclo = (t * 0.03 + acaso(i, 7)) % 1;
					double r0 = 2.6 * (1 - ciclo) * (1 - ciclo) + 0.08;
					double g = i * Math.TAU / 12 + ciclo * 4.2;
					Vec3 q0 = centro.add(l.scale(Math.cos(g) * r0)).add(0, Math.sin(g) * r0 * 0.7, 0).add(f.scale(0.25 * r0));
					double c2 = Math.min(1, ciclo + 0.1), r1 = 2.6 * (1 - c2) * (1 - c2) + 0.05, g1 = i * Math.TAU / 12 + c2 * 4.2;
					Vec3 q1 = centro.add(l.scale(Math.cos(g1) * r1)).add(0, Math.sin(g1) * r1 * 0.7, 0).add(f.scale(0.25 * r1));
					float ai = (float) Math.sin(ciclo * Math.PI) * a * puxa * fase(t, 2, 14);
					p.fita(q0, q1, 0.01, 0.045, 0xFF5A14, 0, ai);
					p.fita(q0, q1, 0.005, 0.02, 0xFFE0A0, 0, ai);
				}
				if (abre > 0.02f) {
					// A chama esticada entre as duas mãos
					Vec3 eixo = me.subtract(mr);
					double comp = eixo.length();
					Vec3 u = eixo.scale(1 / Math.max(0.01, comp));
					for (int i = 0; i < 9; i++) {
						Fogo.labareda(p, mr, u.add(l.scale((acaso(i, 8) - 0.5) * 0.25)).add(0, (acaso(i, 9) - 0.5) * 0.25, 0).normalize(), comp * (0.75 + acaso(i, 10) * 0.4), 0.13, t, i, Fogo.FUGA, a * abre);
						Fogo.labareda(p, mr.lerp(me, (i + 0.5) / 9), new Vec3((acaso(i, 11) - 0.5) * 0.5, 1, (acaso(i, 12) - 0.5) * 0.5).normalize(), 0.5, 0.12, t, i + 20, Fogo.FUGA, a * abre * 0.9f);
					}
					p.brilho(mr, 0.22, 0xFFC060, a * abre);
					p.brilho(me, 0.22, 0xFFC060, a * abre);
				}
				double rb = (0.05 + 0.15 * bola) * (1 + 0.1 * Math.sin(t * 1.3)) * (1 + 1.1 * fase(t, PALMAS, 108));
				p.brilho(centro, rb * 4, 0xFF4A10, a * 0.5f * bola);
				p.brilho(centro, rb * 1.5, 0xFFB850, a * bola);
				p.brilho(centro, rb * 0.75, 0xFFFFFF, a * bola);
				for (int i = 0; i < 12; i++) {
					double g = i * 2.4, el = Math.asin(acaso(i, 13) * 2 - 1);
					Vec3 d = new Vec3(Math.cos(g) * Math.cos(el), Math.sin(el), Math.sin(g) * Math.cos(el));
					Fogo.labareda(p, centro.add(d.scale(rb * 0.6)), d.add(0, 0.9, 0).normalize(), rb * 3.2, rb * 0.8, t, i + 40, Fogo.FUGA, a * bola);
				}
			}
			if (t >= PALMAS && t < PALMAS + 22) {
				float s = t - PALMAS;
				for (int k = 0; k < 3; k++) {
					double r = Pincel.suave((s - k * 2) / 14) * (3.6 - k * 0.8);
					if (s > k * 2) p.anel(centro, l, CIMA, r, r + 0.28, k == 0 ? 0xFFF0C0 : 0xFF6A1C, some(s, 2, 16), 0, 0, Math.TAU);
				}
				double g = Pincel.suave(s / 20) * 6;
				p.anel(pes.add(0, 0.08, 0), X, Z, g, g + 0.8, 0xFF7A28, some(s, 2, 20), 0, 0, Math.TAU);
			}
			if (t >= 126) {
				// O arco: a mão esquerda na frente, a direita puxa a corda de fogo
				float q = fase(t, 126, 160), tensao = fase(t, 160, 194);
				Vec3 olhar = e.getViewVector(pt);
				Vec3 mao = pes.add(olhar.scale(0.92)).add(0, 1.34, 0);
				Vec3 corda = mao.subtract(olhar.scale(0.25 + 1.05 * tensao)).add(l.scale(0.12 * tensao));
				double alto = 1.25 * q;
				for (int s = -1; s <= 1; s += 2) {
					Vec3 antes = mao;
					Vec3 ponta = mao;
					for (int i = 1; i <= 7; i++) {
						double h = i / 7.0;
						ponta = mao.add(0, s * alto * h, 0).subtract(olhar.scale(h * h * (0.35 + 0.4 * tensao)));
						p.fita(antes, ponta, 0.17 * (1.1 - h), 0.17 * (1 - h) + 0.01, 0xFF5212, a * q, a * q);
						p.fita(antes, ponta, 0.05, 0.03, 0xFFE8B0, a * q, a * q);
						Fogo.labareda(p, ponta, new Vec3(-olhar.x * 0.6, s * 0.6 + 0.4, -olhar.z * 0.6).normalize(), 0.42, 0.09, t, i + (s > 0 ? 60 : 70), Fogo.FUGA, a * q * 0.8f);
						antes = ponta;
					}
					p.fita(ponta, corda, 0.02, 0.03, 0xFFB050, a * tensao, a * tensao);
				}
				Vec3 bico = mao.add(olhar.scale(0.9 + 0.7 * q));
				p.fita(corda, bico, 0.10, 0.30 * q, 0xFF4A0C, a, a);
				p.fita(corda, bico, 0.03, 0.10 * q, 0xFFF0C0, a, a);
				p.brilho(bico, 0.55 * q + 0.3 * tensao, 0xFF8428, a * 0.8f);
				p.brilho(bico, 0.2 * q, 0xFFFFFF, a);
				for (int i = 0; i < 16; i++) {
					double h = acaso(i, 14);
					double g = i * 2.4 + t * 0.3;
					Vec3 d = l.scale(Math.cos(g)).add(0, Math.sin(g), 0);
					Fogo.labareda(p, corda.lerp(bico, h), d.scale(0.45).subtract(olhar).normalize(), 0.75 * q + 0.7 * tensao, 0.13, t, i + 80, Fogo.FUGA, a * q);
				}
				for (int k = 0; k < 3; k++) {
					double h = (t * 0.06 + k / 3.0) % 1;
					Vec3[] b = Pincel.base(olhar);
					p.anel(bico.subtract(olhar.scale(h * 0.5)), b[0], b[1], 1.3 * (1 - h), 1.3 * (1 - h) + 0.09, 0xFF9A40, a * tensao * (float) h, 0, 0, Math.TAU);
				}
			}
		}
	}

	static final class Flecha extends Efeito {
		final Vec3 de;
		final Vec3 ate;
		final int viagem;

		Flecha(Vec3 de, Vec3 ate, int viagem) {
			super(viagem + 8);
			this.de = de;
			this.ate = ate;
			this.viagem = viagem;
			Som.tocar("fuga.solta", de, 64);
			Tremor.bater(de, 1, 16);
			Tremor.clarear(de, 0xFFC080, 0.55f, 18);
		}

		@Override
		void tick(ClientLevel n) {
			Vec3 c = de.lerp(ate, Math.min(1, (double) idade / viagem));
			var r = n.getRandom();
			for (int i = 0; i < 12; i++) n.addParticle(ParticleTypes.FLAME, c.x + r.nextGaussian() * 0.3, c.y + r.nextGaussian() * 0.3, c.z + r.nextGaussian() * 0.3, r.nextGaussian() * 0.06, r.nextGaussian() * 0.06, r.nextGaussian() * 0.06);
			if (idade < viagem) EfeitosJujutsu.detritos(n, c, 1.4, 6);
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			double f = Math.min(1, t / viagem);
			p.fita(de.lerp(ate, Math.max(0, f - 0.5)), de.lerp(ate, f), 0.1, 1.5, 0x140302, 0, 0.55f * some(t, viagem, vida));
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			double f = Math.min(1, t / viagem);
			double comp = Math.max(1, de.distanceTo(ate));
			Vec3 c = de.lerp(ate, f);
			Vec3 dir = ate.subtract(de).normalize();
			Vec3 cauda = de.lerp(ate, Math.max(0, f - 11 / comp));
			float a = some(t, viagem, vida);
			p.fita(cauda, c, 0.1, 1.0, 0xE02A06, 0, a * 0.7f);
			p.fita(cauda, c, 0.03, 0.4, 0xFFA030, 0, a);
			p.fita(cauda, c, 0.01, 0.13, 0xFFF6D0, 0, a);
			Vec3[] b = Pincel.base(dir);
			for (int i = 0; i < 18; i++) {
				double g = i * 2.4 + t * 0.7;
				Vec3 lado = b[0].scale(Math.cos(g)).add(b[1].scale(Math.sin(g)));
				Fogo.labareda(p, c.subtract(dir.scale(acaso(i, 1) * 3)), lado.scale(0.4).subtract(dir).normalize(), 2.6, 0.34, t, i, Fogo.FUGA, a);
			}
			for (int k = 0; k < 4; k++) {
				double r = 0.4 + Pincel.suave((t - k) / 7) * (2.4 - k * 0.45);
				if (t > k) p.anel(de.add(dir.scale(k * 1.6)), b[0], b[1], r, r + 0.35, 0xFF7A28, some(t - k, 0, 9), 0, 0, Math.TAU);
			}
			p.brilho(c, 1.7, 0xFF7A1A, a * 0.8f);
			p.brilho(c, 0.6, 0xFFF0C0, a);
		}
	}

	/** Esfera que incha engolindo tudo, estoura em coluna e depois recolhe. */
	static final class Impacto extends Efeito {
		static final int ESFERA = 80, RECUO = 225, FIM = 305;
		final Vec3 c;
		final double raio;

		Impacto(Vec3 c, double raio) {
			super(FIM + 30);
			this.c = c;
			this.raio = raio;
			Som.tocar("fuga.fim", c, 110);
			Tremor.bater(c, 0.9, 50);
			Tremor.clarear(c, 0xFFB060, 0.5f, 40);
		}

		@Override
		void tick(ClientLevel n) {
			var r = n.getRandom();
			if (idade < ESFERA) {
				Tremor.bater(c, 0.05 + 0.09 * idade / ESFERA, 45);
				for (int i = 0; i < 5; i++) {
					double a = r.nextDouble() * Math.TAU, d = 5 + r.nextDouble() * 7;
					n.addParticle(ParticleTypes.FLAME, c.x + Math.cos(a) * d, c.y + r.nextDouble() * 5, c.z + Math.sin(a) * d, -Math.cos(a) * 0.32, 0.02, -Math.sin(a) * 0.32);
				}
				if (idade % 3 == 0) EfeitosJujutsu.detritos(n, c, raio * 0.7, 6);
				return;
			}
			if (idade == ESFERA) {
				Tremor.bater(c, 1, 90);
				Tremor.clarear(c, 0xFFE0B0, 0.95f, 90);
				EfeitosJujutsu.detritos(n, c, raio, 160);
			}
			if (idade < RECUO) {
				Tremor.bater(c, 0.12, 55);
				for (int i = 0; i < 8; i++) {
					double a = r.nextDouble() * Math.TAU, d = raio * (0.7 + r.nextDouble() * 0.5);
					n.addParticle(i % 4 == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME, c.x + Math.cos(a) * d, c.y + 0.3, c.z + Math.sin(a) * d, 0, 0.2 + r.nextDouble() * 0.5, 0);
				}
				if (idade % 2 == 0) n.addParticle(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, c.x + r.nextGaussian() * raio, c.y + 1, c.z + r.nextGaussian() * raio, 0, 0.12, 0);
			}
		}

		private double esfera(float t) {
			// Nasce, incha em pulsos e encolhe um instante antes de estourar
			double cresce = 0.8 + 5.0 * fase(t, 2, 68) + 0.25 * Math.sin(t * 0.5);
			return cresce * Pincel.suave(t / 5) * (1 - 0.8 * fase(t, 71, ESFERA));
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			float a = some(t, FIM, vida);
			p.disco(c.add(0, 0.04, 0), X, Z, raio * 1.35 * fase(t, 0, 90), 0x0C0201, 0.9f * a, 0);
			if (t < ESFERA) {
				double r = esfera(t);
				Vec3 o = c.add(0, r * 0.75, 0);
				p.brilho(o, r * 1.9, 0x140201, 0.8f);
				for (int i = 0; i < 30; i++) {
					double el = Math.asin(1 - 2 * (i + 0.5) / 30), g = i * 2.39996 - t * 0.04;
					Vec3 d = new Vec3(Math.cos(g) * Math.cos(el), Math.sin(el), Math.sin(g) * Math.cos(el));
					Fogo.corpo(p, o.add(d.scale(r * 0.7)), d.add(d.cross(CIMA).scale(0.9)).add(0, 0.6, 0).normalize(), r * 1.2, r * 0.26, t, i + 30, Fogo.FUGA, 0.85f);
				}
				return;
			}
			float col = fase(t, ESFERA, ESFERA + 8) * some(t, RECUO, FIM);
			for (int i = 0; i < 14; i++) {
				double g = i * Math.TAU / 14 + t * 0.012;
				double r = raio * (0.5 + 0.45 * col);
				Fogo.fumaca(p, c.add(Math.cos(g) * r, 0, Math.sin(g) * r), new Vec3(Math.cos(g) * 0.12, 1, Math.sin(g) * 0.12).normalize(), 46 * fase(t, ESFERA, ESFERA + 26), 3.4, t, i, 0.5f * a * Math.max(col, 0.35f));
			}
			double r = raio * (0.12 + 0.88 * some(t, RECUO, FIM)), alto = 64 * Pincel.suave((t - ESFERA) / 16);
			for (int i = 0; i < 40; i++) {
				double sobe = (t * (0.02 + 0.01 * acaso(i, 13)) + acaso(i, 14)) % 1;
				double g = i * 2.39996 + t * 0.09 + sobe * 3;
				Vec3 radial = new Vec3(Math.cos(g), 0, Math.sin(g)), giro = new Vec3(-Math.sin(g), 0, Math.cos(g));
				Fogo.corpo(p, c.add(radial.scale(r * 0.95)).add(0, sobe * alto * 0.8, 0), giro.scale(0.5).add(radial.scale(0.25)).add(0, 1.1, 0).normalize(), 9 + 6 * acaso(i, 15), r * 0.26, t, i + 90, Fogo.FUGA, 0.85f * col * (float) Math.min(1, (1 - sobe) * 1.6));
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			if (t < ESFERA) {
				double r = esfera(t);
				Vec3 o = c.add(0, r * 0.75, 0);
				p.brilho(o, r * 2.6, 0xFF3A08, 0.45f);
				p.brilho(o, r * 1.25, 0xFF7A1C, 0.85f);
				p.brilho(o, r * 0.8, 0xFFE9B0, 1);
				for (int i = 0; i < 44; i++) {
					double el = Math.asin(1 - 2 * (i + 0.5) / 44), g = i * 2.39996 + t * 0.05;
					Vec3 d = new Vec3(Math.cos(g) * Math.cos(el), Math.sin(el), Math.sin(g) * Math.cos(el));
					Vec3 tang = d.cross(CIMA);
					Fogo.labareda(p, o.add(d.scale(r * 0.8)), d.add(tang.scale(0.9)).add(0, 0.6, 0).normalize(), r * (0.7 + acaso(i, 2) * 0.7), r * 0.2, t, i, Fogo.FUGA, 0.9f);
				}
				for (int k = 0; k < 4; k++) {
					double f = 1 - (t * 0.035 + k / 4.0) % 1;
					p.anel(c.add(0, 0.1, 0), X, Z, raio * 1.2 * f, raio * 1.2 * f + 0.7, 0xFF5A18, 0.7f * (float) (1 - f), 0, 0, Math.TAU);
				}
				return;
			}
			float s = t - ESFERA;
			float vivo = fase(t, ESFERA, ESFERA + 6);
			float recolhe = some(t, RECUO, FIM);
			float a = some(t, FIM - 20, FIM + 4);
			double r = raio * (0.35 + 0.65 * vivo) * (0.12 + 0.88 * recolhe) * (1 + 0.04 * Math.sin(t * 0.8));
			double alto = 64 * Pincel.suave(s / 16);
			// Miolo e corpo da coluna
			p.fita(c, c.add(0, alto, 0), r * 1.25, r * 0.9, 0xE82A06, 0.55f * a, 0.1f * a);
			p.fita(c, c.add(0, alto, 0), r * 0.8, r * 0.5, 0xFF7A1E, 0.6f * a, 0.15f * a);
			p.fita(c, c.add(0, alto * 0.95, 0), r * 0.4, r * 0.2, 0xFFE6A8, 0.75f * a, 0.1f * a);
			for (int i = 0; i < 46; i++) {
				double sobe = (t * (0.022 + 0.01 * acaso(i, 3)) + acaso(i, 4)) % 1;
				double g = i * 2.39996 + t * 0.10 + sobe * 3;
				Vec3 radial = new Vec3(Math.cos(g), 0, Math.sin(g));
				Vec3 giro = new Vec3(-Math.sin(g), 0, Math.cos(g));
				Vec3 b = c.add(radial.scale(r * (0.86 + 0.2 * Math.sin(i))).add(0, sobe * alto * 0.85, 0));
				Fogo.labareda(p, b, giro.scale(0.55).add(radial.scale(0.25)).add(0, 1.1, 0).normalize(), 7 + 6 * acaso(i, 5), r * 0.2, t, i, Fogo.FUGA, a * (float) Math.min(1, (1 - sobe) * 1.6) * 0.9f);
			}
			// Saia de fogo rente ao chão
			for (int i = 0; i < 40; i++) {
				double g = i * Math.TAU / 40 + acaso(i, 6);
				Vec3 d = new Vec3(Math.cos(g), 0, Math.sin(g));
				Fogo.labareda(p, c.add(d.scale(r * 1.08)), d.scale(0.55).add(0, 1, 0).normalize(), 2.4 + 3 * acaso(i, 7), 0.8, t, i + 60, Fogo.FUGA, a);
			}
			for (int k = 0; k < 3; k++) {
				double onda = Pincel.suave((s - k * 4) / 34) * raio * (3.4 - k * 0.7);
				if (s > k * 4) p.anel(c.add(0, 0.14 + k * 0.05, 0), X, Z, onda, onda + 2.2, k == 0 ? 0xFFF0C8 : 0xFF6A1C, some(s, 4, 36), 0, 0, Math.TAU);
			}
			for (int k = 0; k < 5; k++) {
				double h = (t * 0.018 + k / 5.0) % 1;
				p.anel(c.add(0, h * alto, 0), X, Z, r * (1.15 + h * 0.9), r * (1.3 + h), 0xFF8A34, 0.5f * a * recolhe * (float) (1 - h), 0, 0, Math.TAU);
			}
			if (s < 14) p.fita(c, c.add(0, 150, 0), 2.6 * (1 - s / 14), 1.2 * (1 - s / 14), 0xFFFFFF, 1, 0.6f);
			p.brilho(c.add(0, 4, 0), r * 2.6, 0xFF5A14, 0.4f * a);
		}
	}
}
