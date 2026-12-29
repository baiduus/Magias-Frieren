package br.magias.frieren.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import br.magias.frieren.Conjurador;
import br.magias.frieren.Magia;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Os efeitos de cada magia. */
final class Efeitos {
	private static final int BRANCO = 0xFFFFFF;
	private static final Vec3 CIMA = new Vec3(0, 1, 0);

	private Efeitos() {
	}

	private static Entity entidade(int id) {
		var nivel = Minecraft.getInstance().level;
		return nivel == null ? null : nivel.getEntity(id);
	}

	private static boolean primeiraPessoa(Entity e) {
		Minecraft mc = Minecraft.getInstance();
		return e == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
	}

	/** Círculo que se desenha à frente do conjurador, ou no chão, enquanto a magia é preparada. */
	static final class Circulo extends Efeito {
		final int dono;
		final Magia magia;

		Circulo(int dono, Magia magia) {
			super(magia.preparo + 12);
			this.dono = dono;
			this.magia = magia;
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			Entity e = entidade(dono);
			if (e == null) return;
			float prog = Pincel.suave(t / Math.max(3, magia.preparo * 0.8f));
			float a = some(t, magia.preparo + 2, vida);
			double pulso = t > magia.preparo ? 1 + (t - magia.preparo) * 0.05 : 1;
			Vec3 olhar = e.getViewVector(pt);
			boolean fp = primeiraPessoa(e);
			if (magia == Magia.FLORES || magia == Magia.CHAMAS) {
				Vec3 pes = e.getPosition(pt).add(0, 0.04, 0);
				p.circulo(pes, CIMA, 1.7 * pulso, magia.cor, a, t * 0.06, prog, 11);
				p.circulo(pes.add(0, 0.5 * prog, 0), CIMA, 1.15 * pulso, magia.cor, a * 0.55f, -t * 0.09, prog, 12);
				if (magia == Magia.FLORES) return;
			}
			Vec3 c = e.getEyePosition(pt).add(olhar.scale(fp ? 2.1 : 1.35)).add(0, -0.12, 0);
			double raio = magia == Magia.RAIO ? 1.05 : 0.85;
			float alfa = fp ? a * 0.6f : a;
			p.circulo(c, olhar, raio * pulso, magia.cor, alfa, t * 0.12, prog, magia.ordinal() * 7L + 1);
			if (magia != Magia.CORTE) p.circulo(c.add(olhar.scale(0.35)), olhar, raio * 0.52 * pulso, magia.cor, alfa * 0.8f, -t * 0.2, prog, 5);
			p.brilho(c, 0.25 + 0.35 * prog, Pincel.misturar(magia.cor, BRANCO, 0.6f), alfa * 0.7f * prog);
		}
	}

	/** Cinco círculos atrás do conjurador. */
	static final class Salva extends Efeito {
		final int dono;

		Salva(int dono) {
			super(Magia.SALVA.preparo + 30);
			this.dono = dono;
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			if (!(entidade(dono) instanceof Player e)) return;
			Vec3 pes = e.getPosition(pt);
			Vec3 olhar = e.getViewVector(pt);
			for (int i = 0; i < 5; i++) {
				float nasce = i * 1.6f;
				float disparo = Magia.SALVA.preparo + 1 + i * 3;
				float prog = Pincel.suave((t - nasce) / 7);
				float a = some(t, disparo + 3, disparo + 11);
				double coice = t > disparo ? Math.max(0, 1 - (t - disparo) / 5) : 0;
				Vec3 c = Conjurador.posicaoSalva(pes, e.getViewYRot(pt), i).subtract(olhar.scale(coice * 0.35));
				p.circulo(c, olhar, 0.62 * (1 + coice * 0.25), Magia.SALVA.cor, a, (i % 2 == 0 ? 1 : -1) * t * 0.14, prog, 40 + i);
				p.brilho(c, 0.3 + coice * 0.5, 0xD9CCFF, a * (0.4f * prog + 0.5f * (float) coice));
			}
		}
	}

	/** Zoltraak: miolo branco, halo violeta, contorno escuro e espirais. */
	static final class Feixe extends Efeito {
		final Vec3 de;
		final Vec3 ate;
		final double escala;

		Feixe(Vec3 de, Vec3 ate, boolean grande) {
			super(grande ? 17 : 12);
			this.de = de;
			this.ate = ate;
			this.escala = grande ? 1 : 0.55;
			Tremor.bater(de, grande ? 0.42 : 0.2, 12);
			Tremor.bater(ate, grande ? 0.4 : 0.2, 14);
		}

		@Override
		void tick(ClientLevel n) {
			if (idade == 1) EfeitosJujutsu.detritos(n, ate, escala, (int) (22 * escala));
		}

		private double largura(float t) {
			double abre = Pincel.suave(t / 2.2f);
			double fecha = 1 - Math.pow(Math.clamp((t - 4) / (vida - 4), 0, 1), 1.6);
			return escala * abre * fecha * (1 + 0.08 * Math.sin(t * 5));
		}

		private Vec3 cabeca(float t) {
			return de.lerp(ate, Math.clamp(t / 1.6, 0, 1));
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			double l = largura(t);
			Vec3 fim = cabeca(t);
			p.fita(de, fim, 0.95 * l, 0.95 * l, 0x1A0B33, 0.85f, 0.85f);
			p.barra(de, fim, 0.36 * l, 0.36 * l, 0x140826, 0.9f, 0.9f);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			double l = largura(t);
			if (l <= 0.005) return;
			Vec3 fim = cabeca(t);
			p.fita(de, fim, 0.8 * l, 0.8 * l, 0x7A3DFF, 0.55f, 0.55f);
			p.fita(de, fim, 0.42 * l, 0.42 * l, 0xC9A8FF, 0.9f, 0.9f);
			p.barra(de, fim, 0.15 * l, 0.15 * l, BRANCO, 1, 1);

			Vec3 dir = ate.subtract(de);
			double comp = dir.length();
			if (comp < 0.1) return;
			dir = dir.scale(1 / comp);
			Vec3[] b = Pincel.base(dir);
			// Duas espirais em volta do feixe
			double alcance = Math.min(comp, 26) * Math.clamp(t / 1.6, 0, 1);
			int passos = (int) (alcance * 3);
			for (int k = 0; k < 2; k++) {
				Vec3 antes = null;
				for (int i = 0; i <= passos; i++) {
					double s = i / 3.0;
					double r = (0.34 + t * 0.035) * escala;
					Vec3 q = Pincel.ponto(de.add(dir.scale(s)), b[0], b[1], r, s * 1.5 - t * 0.9 + k * Math.PI);
					float a = (float) (0.75 * (1 - s / 27) * some(t, 5, vida));
					if (antes != null) p.fita(antes, q, 0.05 * escala, 0.05 * escala, 0xB68CFF, a, a);
					antes = q;
				}
			}
			// Anéis de choque que correm pelo feixe
			for (int k = 0; k < 3; k++) {
				double s = 1.2 + k * 2.4 + t * 0.9;
				if (s > comp) continue;
				double r = (0.35 + t * 0.07 + k * 0.08) * escala;
				p.anel(de.add(dir.scale(s)), b[0], b[1], r, r * 1.22, 0xD8C2FF, 0.6f * some(t, 3, vida), 0, 0, Math.TAU);
			}
			p.brilho(de, 1.1 * l + 0.1, 0xCDB4FF, 0.8f);
			if (t > 1.2f) impacto(p, ate, dir, (t - 1.2f) / (vida - 1.2f), escala, 0xB48CFF);
		}
	}

	/** Explosão de luz no ponto atingido. */
	static void impacto(Pincel p, Vec3 c, Vec3 dir, float q, double escala, int cor) {
		float a = (1 - q) * (1 - q);
		double e = Pincel.suave(q);
		p.brilho(c, (0.7 + 1.3 * e) * escala, cor, a);
		p.brilho(c, 0.6 * escala * (1 - q * 0.6), BRANCO, a);
		Vec3[] b = Pincel.base(dir);
		p.anel(c.subtract(dir.scale(0.06)), b[0], b[1], 1.7 * e * escala, (1.7 * e + 0.28) * escala, Pincel.misturar(cor, BRANCO, 0.5f), a, 0, 0, Math.TAU);
		p.anel(c.subtract(dir.scale(0.1)), b[0], b[1], 1.0 * e * escala, (1.0 * e + 0.12) * escala, cor, a, 0, 0, Math.TAU);
		Random r = new Random(Double.hashCode(c.x + c.z));
		for (int i = 0; i < 11; i++) {
			Vec3 raio = new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()).normalize().subtract(dir.scale(0.55)).normalize();
			double comp = (0.9 + r.nextDouble() * 1.5) * escala;
			p.fita(c.add(raio.scale(comp * e * 0.55)), c.add(raio.scale(comp * e)), 0.07 * escala, 0.005, Pincel.misturar(cor, BRANCO, 0.4f), a, a);
		}
	}

	/** Judradjim: relâmpago ramificado que muda de forma a cada dois ticks. */
	static final class Raio extends Efeito {
		final Vec3 de;
		final Vec3 ate;
		final boolean principal;
		final long semente;

		Raio(Vec3 de, Vec3 ate, boolean principal) {
			super(principal ? 15 : 10);
			this.de = de;
			this.ate = ate;
			this.principal = principal;
			this.semente = Double.hashCode(ate.x * 31 + ate.z);
			Tremor.bater(ate, principal ? 0.85 : 0.2, principal ? 34 : 10);
			if (principal) Tremor.clarear(ate, 0xFFF3C8, 0.5f, 30);
		}

		@Override
		void tick(ClientLevel n) {
			if (principal && idade == 0) EfeitosJujutsu.detritos(n, ate, 2.6, 46);
			if (principal && idade < 6) {
				for (int i = 0; i < 6; i++) {
					n.addParticle(ParticleTypes.ELECTRIC_SPARK, ate.x + n.getRandom().nextGaussian(), ate.y + n.getRandom().nextDouble(), ate.z + n.getRandom().nextGaussian(),
							n.getRandom().nextGaussian() * 0.3, 0.2, n.getRandom().nextGaussian() * 0.3);
				}
			}
		}

		private void descarga(Pincel p, Vec3 a, Vec3 b, Random r, double grossura, float alfa, int nivel) {
			double comp = a.distanceTo(b);
			int n = Math.clamp((int) (comp * 1.3), 4, 30);
			Vec3 antes = a;
			for (int i = 1; i <= n; i++) {
				double f = (double) i / n;
				double solto = Math.sin(f * Math.PI) * Math.min(1.1, comp * 0.09) + 0.05;
				Vec3 q = i == n ? b : a.lerp(b, f).add(r.nextGaussian() * solto * 0.6, r.nextGaussian() * solto * 0.6, r.nextGaussian() * solto * 0.6);
				p.fita(antes, q, 0.42 * grossura, 0.42 * grossura, 0xFFC93D, alfa * 0.5f, alfa * 0.5f);
				p.fita(antes, q, 0.16 * grossura, 0.16 * grossura, 0xFFF1B0, alfa, alfa);
				p.barra(antes, q, 0.035 * grossura, 0.035 * grossura, BRANCO, alfa, alfa);
				p.brilho(q, 0.13 * grossura, 0xFFF1B0, alfa * 0.8f);
				if (nivel < 2 && r.nextFloat() < 0.24f) {
					Vec3 ramo = q.add(b.subtract(a).normalize().scale(1 + r.nextDouble() * 1.5)).add(r.nextGaussian() * 1.1, r.nextGaussian() * 1.1, r.nextGaussian() * 1.1);
					descarga(p, q, ramo, r, grossura * 0.5, alfa * 0.7f, nivel + 1);
				}
				antes = q;
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			float a = some(t, 4, vida) * (((int) t) % 4 == 3 ? 0.45f : 1);
			Random r = new Random(semente + ((int) t / 2) * 977L);
			descarga(p, de, ate, r, principal ? 1 : 0.7, a, 0);
			if (principal) {
				descarga(p, ate.add(r.nextGaussian() * 2, 20, r.nextGaussian() * 2), ate, r, 1.25, a, 0);
				double raio = Pincel.suave(t / 10) * 3.4;
				p.anel(ate.add(0, 0.1, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), raio, raio + 0.5, 0xFFE27A, a * 0.8f, 0, 0, Math.TAU);
				p.brilho(ate, 3.2, 0xFFD45E, a * 0.6f);
			}
			p.brilho(ate, 0.9, BRANCO, a);
		}
	}

	/** Vollzanbel: um redemoinho de fogo. */
	static final class Chamas extends Efeito {
		final Vec3 c;

		Chamas(Vec3 c) {
			super(66);
			this.c = c;
			Tremor.bater(c, 0.75, 26);
			Tremor.clarear(c, 0xFFB070, 0.35f, 16);
		}

		@Override
		void tick(ClientLevel n) {
			if (idade > 54) return;
			Tremor.bater(c, 0.075, 16);
			if (idade % 4 == 0) EfeitosJujutsu.detritos(n, c, 3.6, 8);
			var r = n.getRandom();
			for (int i = 0; i < 7; i++) {
				double a = r.nextDouble() * Math.TAU;
				double d = 1.2 + r.nextDouble() * 2.6;
				double x = Math.cos(a);
				double z = Math.sin(a);
				n.addParticle(ParticleTypes.FLAME, c.x + x * d, c.y + r.nextDouble() * 2.5, c.z + z * d, -z * 0.18, 0.16 + r.nextDouble() * 0.12, x * 0.18);
			}
			if (idade % 2 == 0) n.addParticle(ParticleTypes.LAVA, c.x, c.y + 0.4, c.z, 0, 0, 0);
			n.addParticle(ParticleTypes.LARGE_SMOKE, c.x + r.nextGaussian(), c.y + 5.5, c.z + r.nextGaussian(), 0, 0.1, 0);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			float a = some(t, 50, vida);
			float nasce = Pincel.suave(t / 9);
			p.circulo(c.add(0, 0.06, 0), CIMA, 4.3 * nasce, 0xFF6A24, a, t * 0.05, nasce, 77);
			double altura = 7 * nasce;
			for (int k = 0; k < 7; k++) {
				Vec3 antes = null;
				double la = 0;
				float aa = 0;
				for (int i = 0; i <= 16; i++) {
					double f = i / 16.0;
					double r = (1.0 + 1.9 * Math.pow(f, 0.7) + 0.3 * Math.sin(t * 0.35 + k * 2 + f * 5)) * nasce * (k % 2 == 0 ? 1 : 0.62);
					double ang = k * Math.TAU / 7 + f * 3.6 + t * (0.3 + 0.03 * (k % 3));
					Vec3 q = c.add(Math.cos(ang) * r, f * altura * (0.75 + 0.25 * Math.sin(k * 1.7)), Math.sin(ang) * r);
					double lb = 0.62 * (0.35 + 0.75 * Math.sin(f * Math.PI)) * (1 - f * 0.45);
					float ab = (float) (a * 0.75 * (1 - f * f));
					if (antes != null) {
						int cor = Pincel.misturar(0xFFC247, 0xE0260A, (float) f);
						p.fita(antes, q, la * 1.7, lb * 1.7, cor, aa * 0.5f, ab * 0.5f);
						p.fita(antes, q, la * 0.7, lb * 0.7, Pincel.misturar(0xFFF3C4, 0xFF7A1A, (float) f), aa, ab);
					}
					antes = q;
					la = lb;
					aa = ab;
				}
			}
			p.fita(c, c.add(0, altura * 0.9, 0), 2.6 * nasce, 1.2 * nasce, 0xFF5A14, a * 0.35f, 0);
			p.brilho(c.add(0, 1.2, 0), 3.8 * nasce, 0xFF7A2A, a * 0.4f);
			if (t < 12) {
				double onda = Pincel.suave(t / 12) * 6;
				p.anel(c.add(0, 0.12, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), onda, onda + 0.9, 0xFFB25A, 1 - t / 12, 0, 0, Math.TAU);
			}
		}
	}

	/** Reelseiden: lâmina em arco que avança. */
	static final class Corte extends Efeito {
		final Vec3 de;
		final Vec3 dir;
		final double alcance;

		Corte(Vec3 de, Vec3 ate) {
			super((int) Math.ceil(de.distanceTo(ate) / 2) + 6);
			this.de = de;
			this.alcance = de.distanceTo(ate);
			Tremor.bater(de, 0.3, 8);
			this.dir = alcance < 0.01 ? new Vec3(0, 0, 1) : ate.subtract(de).normalize();
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			Vec3[] b = Pincel.base(dir);
			Vec3 lat = b[0].scale(Math.cos(0.34)).add(b[1].scale(Math.sin(0.34)));
			for (int k = 0; k < 4; k++) {
				double d = Math.min(alcance, (t - k * 0.5) * 2);
				if (d < 0) continue;
				float a = (float) (Math.pow(0.55, k) * some(t, (float) (alcance / 2), vida));
				double abre = 0.55 + 0.45 * Pincel.suave(t / 4);
				Vec3 antes = null;
				Vec3 dentroAntes = null;
				float aAntes = 0;
				for (int i = 0; i <= 22; i++) {
					double f = -1 + i / 11.0;
					double ang = f * 1.2;
					double fio = Math.cos(f * Math.PI / 2);
					Vec3 fora = de.add(dir.scale(d + Math.cos(ang) * 1.9 - 1.2)).add(lat.scale(Math.sin(ang) * 3.4 * abre));
					Vec3 dentro = fora.subtract(dir.scale(1.15 * fio)).subtract(lat.scale(Math.sin(ang) * 0.25));
					float aqui = (float) (a * (0.15 + 0.85 * fio));
					if (antes != null) {
						p.quad(antes, Pincel.cor(0xDDF4FF, aAntes), fora, Pincel.cor(0xDDF4FF, aqui), dentro, Pincel.cor(0x4FA8FF, 0.12f * aqui), dentroAntes, Pincel.cor(0x4FA8FF, 0.12f * aAntes));
						p.fita(antes, fora, 0.3 * fio + 0.03, 0.3 * fio + 0.03, 0x7CC6FF, aAntes, aqui);
						if (k == 0) p.barra(antes, fora, 0.06 * fio, 0.06 * fio, BRANCO, aqui, aqui);
					}
					antes = fora;
					dentroAntes = dentro;
					aAntes = aqui;
				}
			}
		}
	}

	/** Jilwer: rastro de velocidade. */
	static final class Passo extends Efeito {
		final int dono;
		final Vec3 dir;
		final List<Vec3> caminho = new ArrayList<>();

		Passo(int dono, Vec3 de, Vec3 ate) {
			super(18);
			this.dono = dono;
			Vec3 d = ate.subtract(de);
			this.dir = d.lengthSqr() < 1.0e-6 ? CIMA : d.normalize();
			caminho.add(de.add(0, 0.9, 0));
			Tremor.bater(de, 0.25, 6);
		}

		@Override
		void tick(ClientLevel n) {
			Entity e = entidade(dono);
			if (e != null && idade < 9) caminho.add(e.position().add(0, 0.9, 0));
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			float a = some(t, 3, vida);
			Vec3[] b = Pincel.base(dir);
			Vec3 inicio = caminho.getFirst();
			for (int k = 0; k < 3; k++) {
				double r = (0.5 + k * 0.3) + Pincel.suave(t / 12) * (1.3 - k * 0.3);
				p.anel(inicio.add(dir.scale(k * 0.9)), b[0], b[1], r, r + 0.22, 0x8DF5D8, a * (0.9f - k * 0.25f), 0, 0, Math.TAU);
			}
			for (int s = 0; s < 7; s++) {
				double ang = s * Math.TAU / 7;
				double r = 0.18 + 0.32 * ((s * 37) % 10) / 10.0;
				for (int i = 1; i < caminho.size(); i++) {
					float f0 = (float) (i - 1) / caminho.size();
					float f1 = (float) i / caminho.size();
					p.fita(Pincel.ponto(caminho.get(i - 1), b[0], b[1], r, ang), Pincel.ponto(caminho.get(i), b[0], b[1], r, ang), 0.07 * f0 + 0.01, 0.07 * f1 + 0.01, 0xA8FFE6, a * f0, a * f1);
				}
			}
		}
	}

	/** Magia do campo de flores. */
	static final class Flores extends Efeito {
		final Vec3 c;

		Flores(Vec3 c) {
			super(60);
			this.c = c;
		}

		@Override
		void tick(ClientLevel n) {
			var r = n.getRandom();
			double raio = Math.min(7.5, idade * 0.32);
			for (int i = 0; i < 4; i++) {
				double a = r.nextDouble() * Math.TAU;
				double d = Math.sqrt(r.nextDouble()) * raio;
				n.addParticle(ParticleTypes.CHERRY_LEAVES, c.x + Math.cos(a) * d, c.y + 1 + r.nextDouble() * 3, c.z + Math.sin(a) * d, 0, 0.05, 0);
			}
			if (idade % 3 == 0) n.addParticle(ParticleTypes.END_ROD, c.x + r.nextGaussian() * 2.5, c.y + 0.2, c.z + r.nextGaussian() * 2.5, 0, 0.05, 0);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			float a = some(t, 24, vida);
			Vec3 chao = c.add(0, 0.07, 0);
			float prog = Pincel.suave(t / 14);
			p.circulo(chao, CIMA, 3.2 * prog, 0xFF9FD0, a, t * 0.035, prog, 21);
			p.circulo(chao, CIMA, 6.6 * prog, 0xB9C8FF, a * 0.55f, -t * 0.02, prog, 22);
			if (t < 26) {
				double r = t * 0.32;
				p.anel(chao, new Vec3(1, 0, 0), new Vec3(0, 0, 1), r, r + 0.7, 0xFFE3F2, 0.9f * some(t, 14, 26), 0, 0, Math.TAU);
			}
			// Fitas de luz que sobem em espiral
			for (int k = 0; k < 5; k++) {
				Vec3 antes = null;
				for (int i = 0; i <= 12; i++) {
					double f = i / 12.0;
					double ang = k * Math.TAU / 5 + f * 2.6 + t * 0.07;
					double r = 1.1 + 2.0 * f * prog;
					Vec3 q = chao.add(Math.cos(ang) * r, f * 3 * prog, Math.sin(ang) * r);
					float aa = (float) (a * 0.7 * Math.sin(f * Math.PI));
					if (antes != null) p.fita(antes, q, 0.09, 0.09, k % 2 == 0 ? 0xFFB3DA : 0xBFD0FF, aa, aa);
					antes = q;
				}
			}
		}
	}

	/** Pedaços do escudo voando quando ele quebra. */
	static final class Quebra extends Efeito {
		final Vec3 c;
		final Vec3 dir;

		Quebra(Vec3 c, Vec3 dir) {
			super(18);
			this.c = c;
			this.dir = dir;
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			float a = some(t, 2, vida);
			Random r = new Random(99);
			Vec3[] b = Pincel.base(dir.normalize());
			for (int i = 0; i < 26; i++) {
				Vec3 q = c.add(b[0].scale(r.nextGaussian() * 0.8)).add(b[1].scale(r.nextGaussian() * 0.8));
				Vec3 v = new Vec3(r.nextGaussian(), r.nextGaussian() + 0.4, r.nextGaussian()).scale(0.09).subtract(dir.scale(0.05));
				q = q.add(v.scale(t)).add(0, -0.004 * t * t, 0);
				Vec3 n = new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()).normalize();
				Vec3[] e = Pincel.base(n);
				double tam = 0.09 + r.nextDouble() * 0.13;
				for (int k = 0; k < 6; k++) {
					double g = t * 0.25;
					p.fita(Pincel.ponto(q, e[0], e[1], tam, g + k * Math.TAU / 6), Pincel.ponto(q, e[0], e[1], tam, g + (k + 1) * Math.TAU / 6), 0.03, 0.03, 0xA9D8FF, a, a);
				}
			}
			p.brilho(c, 1.8, 0x9FD0FF, a * 0.5f);
		}
	}

	/** Subida de nível. */
	static final class Nivel extends Efeito {
		final int dono;

		Nivel(int dono) {
			super(46);
			this.dono = dono;
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			Entity e = entidade(dono);
			if (e == null) return;
			Vec3 pes = e.getPosition(pt);
			for (int k = 0; k < 3; k++) {
				float s = t - k * 5;
				if (s < 0) continue;
				float a = Pincel.suave(s / 6) * some(s, 14, 34) * 0.8f;
				p.circulo(pes.add(0, 0.05 + s * 0.065, 0), CIMA, 1.25 - k * 0.2, 0xE7C8FF, a, (k % 2 == 0 ? 1 : -1) * t * 0.08, Pincel.suave(s / 9), 60 + k);
			}
			p.fita(pes, pes.add(0, 3.4, 0), 1.1, 0.5, 0xC9A0FF, 0.35f * some(t, 12, vida), 0);
		}
	}

	/** Anel de vento na decolagem. */
	static final class Decolagem extends Efeito {
		final Vec3 c;

		Decolagem(Vec3 c) {
			super(18);
			this.c = c;
		}

		@Override
		void tick(ClientLevel n) {
			if (idade > 3) return;
			for (int i = 0; i < 10; i++) {
				double a = n.getRandom().nextDouble() * Math.TAU;
				n.addParticle(ParticleTypes.CLOUD, c.x + Math.cos(a) * 0.5, c.y + 0.1, c.z + Math.sin(a) * 0.5, Math.cos(a) * 0.2, 0.02, Math.sin(a) * 0.2);
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			float a = some(t, 3, vida);
			float q = Pincel.suave(t / 13);
			p.circulo(c.add(0, 0.05, 0), CIMA, 0.6 + 1.3 * q, 0xCFE6FF, a, t * 0.1, Pincel.suave(t / 5), 31);
			for (int k = 0; k < 2; k++) {
				double r = q * (2.6 - k);
				p.anel(c.add(0, 0.1 + k * 0.4 * q, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), r, r + 0.35, 0xE8F4FF, a * 0.7f, 0, 0, Math.TAU);
			}
		}
	}
}
