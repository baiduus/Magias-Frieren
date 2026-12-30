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

	/** Onde fica a ponta do cajado quando ele está recolhido para o Reelseiden. */
	private static final double PONTA_LADO = 1.1, PONTA_ATRAS = -1.5, PONTA_ALTO = 0.72;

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
			if (magia == Magia.CORTE) {
				// Círculo no chão e mana correndo para a ponta do cajado, recolhido atrás do corpo
				Vec3 pes = e.getPosition(pt), f = olhar.multiply(1, 0, 1).normalize(), l = new Vec3(-f.z, 0, f.x);
				p.circulo(pes.add(0, 0.04, 0), CIMA, 1.35 * pulso, magia.cor, a * 0.85f, t * 0.16, prog, 21);
				Vec3 ponta = pes.add(l.scale(PONTA_LADO)).add(f.scale(PONTA_ATRAS)).add(0, PONTA_ALTO, 0);
				float q = Pincel.suave((t - 3) / 3) * some(t, magia.preparo - 1.5f, magia.preparo + 0.5f);
				p.brilho(ponta, 0.24, 0x6FC4FF, q * 0.6f);
				for (int i = 0; i < 12; i++) {
					double h = (t * 0.11 + i * 0.29) % 1, g = i * 2.4 + h * 2.6, d = 1.9 * (1 - h);
					Vec3 o = ponta.add(l.scale(Math.cos(g) * d)).add(0, Math.sin(g) * d * 0.7, 0).add(f.scale(Math.sin(g * 1.7) * d * 0.5));
					p.fita(o, o.lerp(ponta, 0.3), 0.004, 0.028, i % 3 == 0 ? BRANCO : 0x8FD0FF, 0, q * (float) h);
				}
				return;
			}
			Vec3 c = e.getEyePosition(pt).add(olhar.scale(fp ? 2.1 : 1.35)).add(0, -0.12, 0);
			double raio = magia == Magia.RAIO ? 1.05 : 0.85;
			float alfa = fp ? a * 0.6f : a;
			p.circulo(c, olhar, raio * pulso, magia.cor, alfa, t * 0.12, prog, magia.ordinal() * 7L + 1);
			p.circulo(c.add(olhar.scale(0.35)), olhar, raio * 0.52 * pulso, magia.cor, alfa * 0.8f, -t * 0.2, prog, 5);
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

	/** Vollzanbel: três círculos em linha sopram um jato dourado que desabrocha onde bate. */
	static final class Chamas extends Efeito {
		static final int DURA = 42;
		final int dono;
		private double alcance = 3;
		private double alcanceAntes = 3;
		private boolean bateu;

		Chamas(int dono) {
			super(DURA + 12);
			this.dono = dono;
			Entity e = entidade(dono);
			if (e != null) {
				Tremor.bater(e.position(), 0.8, 20);
				Tremor.clarear(e.position(), 0xFFE0A0, 0.35f, 12);
			}
		}

		@Override
		void tick(ClientLevel n) {
			Entity e = entidade(dono);
			if (e == null || idade > DURA) return;
			Vec3 o = e.getEyePosition().add(e.getLookAngle().scale(1.6));
			Vec3 longe = o.add(e.getLookAngle().scale(22));
			var toque = n.clip(new net.minecraft.world.level.ClipContext(o, longe, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, e));
			double max = toque.getLocation().distanceTo(o);
			alcanceAntes = alcance;
			alcance = Math.min(max, 4 + idade * 2.6);
			bateu = max < 21.5 && alcance >= max - 0.1;
			Tremor.bater(e.position(), 0.09, 14);
			var r = n.getRandom();
			Vec3 d = e.getLookAngle();
			for (int i = 0; i < 6; i++) {
				double f = r.nextDouble();
				Vec3 q = o.add(d.scale(alcance * f)).add(r.nextGaussian() * (0.2 + f), r.nextGaussian() * (0.2 + f), r.nextGaussian() * (0.2 + f));
				n.addParticle(i % 3 == 0 ? ParticleTypes.CHERRY_LEAVES : ParticleTypes.FLAME, q.x, q.y, q.z, d.x * 0.4, d.y * 0.4 + 0.03, d.z * 0.4);
			}
			if (bateu && idade % 2 == 0) EfeitosJujutsu.detritos(n, toque.getLocation(), 1.6, 8);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			Entity e = entidade(dono);
			if (e == null) return;
			boolean fp = primeiraPessoa(e);
			Vec3 d = e.getViewVector(pt);
			Vec3 o = e.getEyePosition(pt).add(d.scale(1.6)).add(0, -0.12, 0);
			float a = some(t, DURA, vida) * (fp ? 0.55f : 1);
			double comp = alcanceAntes + (alcance - alcanceAntes) * pt;
			Vec3[] b = Pincel.base(d);
			// Os três círculos por onde o fogo passa, cada um maior e girando ao contrário do anterior
			for (int k = 0; k < 3; k++) {
				float nasce = Pincel.suave((t + 6 - k * 2) / 7);
				p.circulo(o.add(d.scale(k * 1.15)), d, (0.95 + k * 0.55) * nasce, k == 1 ? 0xB26BFF : 0xFFA030, a * 0.6f, t * (k % 2 == 0 ? 0.13 : -0.17), nasce, 77 + k);
			}
			Vec3 fim = o.add(d.scale(comp));
			p.fita(o, fim, 0.3, 1.5, 0xFF7A18, a * 0.45f, a * 0.25f);
			p.fita(o, fim, 0.1, 0.4, 0xFFE9A0, a * 0.8f, a * 0.3f);
			chamas(p, o, d, b, comp, t, a * 0.5f, false);
			// Duas fitas de mana trançadas em volta do jato
			for (int k = 0; k < 2; k++) {
				Vec3 antes = null;
				for (int i = 0; i <= 26; i++) {
					double f = i / 26.0;
					Vec3 q = Pincel.ponto(o.add(d.scale(comp * f)), b[0], b[1], 0.55 + f * 2.1, k * Math.PI + f * 9 - t * 0.55);
					if (antes != null) p.fita(antes, q, 0.13, 0.13, k == 0 ? 0xE3B8FF : 0xFFE6A0, a * 0.8f, a * 0.8f);
					antes = q;
				}
			}
			for (int k = 0; k < 3; k++) {
				double f = (t * 0.07 + k / 3.0) % 1;
				p.anel(o.add(d.scale(comp * f)), b[0], b[1], 0.8 + f * 2.2, 1.05 + f * 2.4, 0xFFD890, a * 0.5f * (float) (1 - f), 0, 0, Math.TAU);
			}
			p.brilho(fim, 2.4, 0xFF8A2A, a * 0.4f);
			p.brilho(o, 0.5, 0xFFF0C0, a * 0.8f);
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			Entity e = entidade(dono);
			if (e == null) return;
			Vec3 d = e.getViewVector(pt);
			Vec3 o = e.getEyePosition(pt).add(d.scale(1.6)).add(0, -0.12, 0);
			chamas(p, o, d, Pincel.base(d), alcanceAntes + (alcance - alcanceAntes) * pt, t, some(t, DURA, vida) * (primeiraPessoa(e) ? 0.45f : 0.85f), true);
		}

		/** O corpo do jato e a flor de fogo onde ele bate. */
		private void chamas(Pincel p, Vec3 o, Vec3 d, Vec3[] b, double comp, float t, float a, boolean corpo) {
			for (int i = 0; i < 52; i++) {
				double f = (i * 0.6180339 + t * 0.075) % 1;
				double g = i * 2.39996 + t * 0.22;
				Vec3 lado = b[0].scale(Math.cos(g)).add(b[1].scale(Math.sin(g)));
				Vec3 q = o.add(d.scale(comp * f)).add(lado.scale((0.2 + f * 2.3) * 0.6));
				Vec3 dir = d.add(lado.scale(0.36)).normalize();
				float ai = a * (float) Math.min(1, 1.5 - f);
				if (corpo) Fogo.corpo(p, q, dir, 1.8 + f * 3.4, 0.22 + f * 0.62, t, i, Fogo.MAGO, ai);
				else Fogo.labareda(p, q, dir, 1.8 + f * 3.4, 0.2 + f * 0.5, t, i, Fogo.MAGO, ai);
			}
			Vec3 fim = o.add(d.scale(comp));
			double abre = bateu || t > DURA ? 1 : 0.5;
			for (int i = 0; i < 16; i++) {
				double g = i * Math.TAU / 16 + t * 0.05;
				Vec3 lado = b[0].scale(Math.cos(g)).add(b[1].scale(Math.sin(g)));
				Vec3 dir = lado.subtract(d.scale(0.35 + 0.25 * (i % 2))).normalize();
				double c = (4 + (i % 2) * 1.8) * abre;
				if (corpo) Fogo.corpo(p, fim, dir, c, 0.95, t, i + 60, Fogo.MAGO, a);
				else Fogo.labareda(p, fim, dir, c, 0.8, t, i + 60, Fogo.MAGO, a);
			}
		}
	}

	/**
	 * Reelseiden: o cajado varre o ar e a varrida se solta como uma lâmina fina, larga e limpa.
	 * Ela sulca o chão, corta a grama no caminho e se desfaz em fios de luz.
	 */
	static final class Corte extends Efeito {
		private static final int GELO = 0xEAF8FF, CEU = 0x6FC4FF, FUNDO = 0x123A78;
		private static final double RAIO = 3.7, ABERTURA = 1.2;
		final Vec3 de;
		final Vec3 dir;
		final Vec3 lat;
		/** Perpendicular ao plano da lâmina: é para onde a cortina de luz sobe e desce. */
		final Vec3 cima;
		final double alcance;
		final boolean bate;
		final List<Vec3> sulco = new ArrayList<>();

		Corte(Vec3 de, Vec3 ate, boolean bate) {
			super((int) Math.ceil(de.distanceTo(ate) / 2) + 16);
			this.de = de;
			this.bate = bate;
			this.alcance = de.distanceTo(ate);
			this.dir = alcance < 0.01 ? new Vec3(0, 0, 1) : ate.subtract(de).normalize();
			Vec3[] b = Pincel.base(dir);
			// Um pouco inclinada, como a varrida do cajado
			this.lat = b[0].scale(Math.cos(0.42)).add(b[1].scale(Math.sin(0.42)));
			this.cima = lat.cross(dir).normalize();
			Tremor.bater(de, 0.4, 9);
		}

		@Override
		void tick(ClientLevel n) {
			if (idade == 0) for (double s = 1.2; s < alcance; s += 0.8) {
				Vec3 q = de.add(dir.scale(s));
				double y = Cortes.chao(n, q.x, q.y, q.z, 2);
				if (!Double.isNaN(y) && q.y - y < 2.1) sulco.add(new Vec3(q.x, y + 0.03, q.z));
			}
			double d = idade * 2;
			var r = n.getRandom();
			if (d < alcance) {
				for (int i = -1; i <= 1; i++) EfeitosJujutsu.detritos(n, de.add(dir.scale(d)).add(lat.scale(i * 2.2)), 0.5, 1);
				for (int i = 0; i < 3; i++) {
					Vec3 q = de.add(dir.scale(d - 1)).add(lat.scale((r.nextDouble() - 0.5) * 6));
					n.addParticle(ParticleTypes.END_ROD, q.x, q.y, q.z, dir.x * 0.12, 0.02, dir.z * 0.12);
				}
			} else if (bate && d - 2 < alcance) {
				Vec3 q = de.add(dir.scale(alcance));
				Tremor.bater(q, 0.35, 16);
				EfeitosJujutsu.detritos(n, q, 1.6, 22);
			}
		}

		/** Ponto do fio da lâmina: s vai de -1 a 1, de uma ponta à outra. */
		private Vec3 fio(Vec3 c, double s, double raio) {
			double g = s * ABERTURA;
			return c.add(dir.scale((Math.cos(g) - 1) * raio)).add(lat.scale(Math.sin(g) * raio));
		}

		private void lamina(Pincel p, float t, boolean fundo) {
			int n = 26;
			// Nasce da direita para a esquerda, junto com o cajado
			double abre = Pincel.suave(t / 2.4f), d = Math.min(alcance, t * 2);
			float fim = some(t, (float) (alcance / 2), (float) (alcance / 2) + 5);
			if (fim <= 0) return;
			for (int k = fundo ? 0 : 3; k >= 0; k--) {
				double onde = d - k * 1.15;
				if (onde < 0.2 * k) continue;
				Vec3 c = de.add(dir.scale(onde));
				double raio = RAIO * (1 - k * 0.05) * (0.7 + 0.3 * abre);
				float a = fim * (k == 0 ? 1 : 0.42f / k);
				Vec3 antes = null, dentroAntes = null;
				float aAntes = 0;
				for (int i = 0; i <= n; i++) {
					double s = 2.0 * i / n * abre - 1;
					double afina = Math.pow(Math.max(0, Math.cos(s * Math.PI / 2)), 0.8);
					Vec3 q = fio(c, s, raio), dentro = q.subtract(dir.scale((k == 0 ? 1.25 : 0.35) * afina * fim));
					float aq = (float) (a * Math.min(1, afina * 1.6));
					if (antes != null) {
						if (fundo) {
							p.quad(antes, Pincel.cor(FUNDO, aAntes * 0.75f), q, Pincel.cor(FUNDO, aq * 0.75f), dentro, Pincel.cor(FUNDO, 0), dentroAntes, Pincel.cor(FUNDO, 0));
						} else {
							p.quad(antes, Pincel.cor(GELO, aAntes * 0.9f), q, Pincel.cor(GELO, aq * 0.9f), dentro, Pincel.cor(CEU, 0), dentroAntes, Pincel.cor(CEU, 0));
							if (k == 0) {
								// Cortina de luz dos dois lados do fio: de costas a lâmina também tem corpo
								for (int lado = -1; lado <= 1; lado += 2) {
									Vec3 alto = cima.scale(lado * 0.75 * afina * fim).subtract(dir.scale(0.5 * afina));
									p.quad(antes, Pincel.cor(CEU, aAntes * 0.8f), q, Pincel.cor(CEU, aq * 0.8f), q.add(alto), Pincel.cor(0x2F7FE0, 0), antes.add(cima.scale(lado * 0.75 * afina * fim).subtract(dir.scale(0.5 * afina))), Pincel.cor(0x2F7FE0, 0));
								}
								p.fita(antes, q, 0.34 * afina, 0.34 * afina, CEU, aAntes * 0.7f, aq * 0.7f);
								p.barra(antes, q, 0.06 * afina + 0.004, 0.06 * afina + 0.004, BRANCO, aAntes, aq);
								// Segundo fio, por dentro: dá espessura à lâmina
								p.barra(antes.lerp(dentroAntes, 0.45), q.lerp(dentro, 0.45), 0.014, 0.014, GELO, aAntes * 0.8f, aq * 0.8f);
							}
						}
					}
					antes = q;
					dentroAntes = dentro;
					aAntes = aq;
				}
			}
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			lamina(p, t, true);
			chao(p, t, false);
		}

		/** O sulco no chão: escuro por baixo, com um fio de luz que esfria. */
		private void chao(Pincel p, float t, boolean luz) {
			for (int i = 1; i < sulco.size(); i++) {
				Vec3 a = sulco.get(i - 1), b = sulco.get(i);
				float quando = (float) (a.distanceTo(de) / 2);
				if (t < quando || a.distanceTo(b) > 1.6) continue;
				float q = some(t, quando + (luz ? 1 : 7), quando + (luz ? 8 : 15));
				if (q <= 0) continue;
				Vec3 l = b.subtract(a).cross(CIMA).normalize().scale(luz ? 0.16 : 0.05);
				int m = Pincel.cor(luz ? CEU : 0x0A1420, q * 0.85f), z = luz ? Pincel.cor(CEU, 0) : m;
				p.quad(a, m, b, m, b.add(l), z, a.add(l), z);
				p.quad(a, m, b, m, b.subtract(l), z, a.subtract(l), z);
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			lamina(p, t, false);
			chao(p, t, true);
			// A varrida do cajado em volta do corpo
			if (t < 7) {
				double cabeca = Pincel.suave(t / 2.6f), rabo = Pincel.suave((t - 1.6f) / 5);
				Vec3 antes = null, dentroAntes = null;
				int n = 20;
				for (int i = 0; i <= n; i++) {
					double s = rabo + (cabeca - rabo) * i / n, g = 4.6 * s - 2.5;
					Vec3 rumo = dir.scale(Math.cos(g)).add(lat.scale(Math.sin(g)));
					Vec3 q = de.add(rumo.scale(2.25)), dentro = de.add(rumo.scale(2.25 - 1.1 * i / n));
					float a1 = (float) i / n * some(t, 3, 7), a0 = (float) Math.max(0, i - 1) / n * some(t, 3, 7);
					if (antes != null) {
						p.quad(antes, Pincel.cor(GELO, a0 * 0.75f), q, Pincel.cor(GELO, a1 * 0.75f), dentro, Pincel.cor(CEU, 0), dentroAntes, Pincel.cor(CEU, 0));
						p.barra(antes, q, 0.02, 0.02, BRANCO, a0, a1);
					}
					antes = q;
					dentroAntes = dentro;
				}
			}
			// Riscos de ar puxados pela lâmina
			Random r = new Random(9);
			double d = Math.min(alcance, t * 2);
			float some = some(t, (float) (alcance / 2), (float) (alcance / 2) + 6);
			for (int i = 0; i < 16; i++) {
				double x = (r.nextDouble() - 0.5) * 6.4, comp = 1.5 + r.nextDouble() * 3.5, atras = 1 + r.nextDouble() * 1.4, y = r.nextGaussian() * 0.12;
				if (d < atras + 0.5) continue;
				Vec3 q = de.add(dir.scale(d - atras)).add(lat.scale(x)).add(0, y, 0);
				p.fita(q.subtract(dir.scale(Math.min(comp, d - atras))), q, 0.004, 0.03, i % 3 == 0 ? BRANCO : CEU, 0, 0.7f * some);
			}
			// No fim ela se solta em fios
			float s = t - (float) (alcance / 2);
			if (s > 0) {
				Vec3 c = de.add(dir.scale(alcance));
				for (int i = 0; i < 18; i++) {
					double f = -1 + i / 8.5, anda = Pincel.suave(s / 9) * (0.6 + r.nextDouble() * 1.8);
					Vec3 vai = (bate ? dir.scale(-0.7) : dir).add(CIMA.scale(r.nextGaussian() * 0.5)).add(lat.scale(f * 0.5));
					Vec3 q = fio(c, f, RAIO).add(vai.scale(anda));
					p.fita(q, q.add(vai.normalize().scale(0.5)), 0.035, 0.004, i % 2 == 0 ? GELO : CEU, some(s, 1, 10), 0);
				}
			}
		}
	}

	/** Onde a lâmina passa por alguém: um traço único, reto, e o ar que se abre dos dois lados. */
	static final class CorteAcerto extends Efeito {
		final Vec3 c;
		final Vec3 dir;
		final Vec3 lat;

		CorteAcerto(Vec3 c, Vec3 dir) {
			super(14);
			this.c = c;
			this.dir = dir.normalize();
			Vec3[] b = Pincel.base(this.dir);
			lat = b[0].scale(Math.cos(0.42)).add(b[1].scale(Math.sin(0.42)));
			Tremor.bater(c, 0.25, 12);
		}

		@Override
		void tick(ClientLevel n) {
			var r = n.getRandom();
			if (idade == 0) for (int i = 0; i < 9; i++) n.addParticle(ParticleTypes.END_ROD, c.x, c.y, c.z, lat.x * r.nextGaussian() * 0.25 + dir.x * 0.1, r.nextGaussian() * 0.1, lat.z * r.nextGaussian() * 0.25 + dir.z * 0.1);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			float a = some(t, 3, vida);
			double comp = 2.3 * Pincel.suave(t / 2.5f), fino = 0.09 * a;
			Vec3 m = lat.scale(comp);
			for (int s = -1; s <= 1; s += 2) {
				p.fita(c, c.add(m.scale(s)), fino * 5, 0.01, 0x6FC4FF, a * 0.8f, 0);
				p.barra(c, c.add(m.scale(s)), fino, 0.002, BRANCO, a, a);
			}
			Random r = new Random(4);
			double q = Pincel.suave(t / 10);
			for (int i = 0; i < 12; i++) {
				Vec3 o = c.add(lat.scale((r.nextDouble() - 0.5) * 2.6)), vai = CIMA.scale(i % 2 == 0 ? 1 : -1).add(dir.scale(r.nextDouble()));
				p.fita(o.add(vai.scale(q * (0.3 + r.nextDouble() * 0.5))), o.add(vai.scale(q * 0.9 + 0.12)), 0.03, 0.004, 0xCFEFFF, a, 0);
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
			Visual.somar(new Vidro(c, dir.lengthSqr() < 1.0e-4 ? new Vec3(0, 0, 1) : dir, 1.5, 38, Vidro.QUEBRA, Vidro.ESCUDO, 30));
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
