package br.magias.frieren.client;

import java.util.Random;

import br.magias.frieren.Magia;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Efeitos das técnicas amaldiçoadas. */
final class EfeitosJujutsu {
	private static final int BRANCO = 0xFFFFFF;
	private static final int PRETO = 0x05030A;
	private static final Vec3 X = new Vec3(1, 0, 0);
	private static final Vec3 Z = new Vec3(0, 0, 1);

	private EfeitosJujutsu() {
	}

	private static Entity entidade(int id) {
		var n = Minecraft.getInstance().level;
		return n == null ? null : n.getEntity(id);
	}

	static boolean primeiraPessoa(Entity e) {
		Minecraft mc = Minecraft.getInstance();
		return e == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
	}

	private static float some(float t, float a, float b) {
		return Efeito.some(t, a, b);
	}

	private static Vec3 aleatorio(Random r) {
		return new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()).normalize();
	}

	/** Onde fica a ponta do dedo de quem aponta. */
	static Vec3 dedo(Entity e, float pt) {
		Vec3 olhar = e.getViewVector(pt), lado = olhar.cross(new Vec3(0, 1, 0));
		lado = lado.lengthSqr() < 1.0e-4 ? X : lado.normalize();
		return e.getEyePosition(pt).add(olhar.scale(primeiraPessoa(e) ? 1.7 : 1.15)).add(lado.scale(0.22)).add(0, -0.22, 0);
	}

	/** Pedaços do chão que voam com o impacto. */
	static void detritos(ClientLevel n, Vec3 c, double raio, int quantos) {
		var r = n.getRandom();
		for (int i = 0; i < quantos; i++) {
			double a = r.nextDouble() * Math.TAU;
			double d = Math.sqrt(r.nextDouble()) * raio;
			double x = c.x + Math.cos(a) * d;
			double z = c.z + Math.sin(a) * d;
			for (int y = 1; y >= -3; y--) {
				var b = n.getBlockState(BlockPos.containing(x, c.y + y, z));
				if (b.isAir()) continue;
				n.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, b), x, Math.floor(c.y + y) + 1.1, z, Math.cos(a) * 0.25, 0.25 + r.nextDouble() * 0.4, Math.sin(a) * 0.25);
				break;
			}
		}
	}

	/** Orbe com camadas: halo, casca, miolo e fitas girando em volta. */
	static void orbe(Pincel p, Vec3 c, double raio, int cor, int miolo, float a, float t, int fitas, double puxa) {
		p.brilho(c, raio * 3.1, cor, a * 0.35f);
		p.brilho(c, raio * 1.75, cor, a * 0.75f);
		p.brilho(c, raio * 1.05, miolo, a);
		p.brilho(c, raio * 0.6, BRANCO, a);
		for (int k = 0; k < fitas; k++) {
			Vec3 eixo = new Vec3(Math.sin(k * 2.4 + 1), Math.cos(k * 1.7), Math.sin(k * 3.1 + 0.5)).normalize();
			Vec3[] b = Pincel.base(eixo);
			Vec3 antes = null;
			float aAntes = 0;
			for (int i = 0; i <= 14; i++) {
				double f = i / 14.0;
				double r = raio * (1.1 + puxa * (1 - f));
				Vec3 q = Pincel.ponto(c, b[0], b[1], r, k * 1.3 + f * 3.4 + t * 0.42).add(eixo.scale(Math.sin(f * 3 + k) * raio * 0.25));
				float af = (float) (a * f * 0.9);
				if (antes != null) p.fita(antes, q, raio * 0.09 * f + 0.004, raio * 0.09 * f + 0.004, Pincel.misturar(cor, BRANCO, (float) f * 0.6f), aAntes, af);
				antes = q;
				aAntes = af;
			}
		}
	}

	/** Faísca quebrada entre dois pontos. */
	static void faisca(Pincel p, Vec3 a, Vec3 b, Random r, double grossura, int cor, float alfa, boolean escura) {
		int n = Math.clamp((int) (a.distanceTo(b) * 3), 3, 14);
		double solto = a.distanceTo(b) * 0.13;
		Vec3 antes = a;
		for (int i = 1; i <= n; i++) {
			double f = (double) i / n;
			Vec3 q = i == n ? b : a.lerp(b, f).add(aleatorio(r).scale(solto * Math.sin(f * Math.PI) * r.nextDouble() + 0.02));
			double l0 = grossura * (1.1 - (f - 1.0 / n));
			double l1 = grossura * (1.1 - f);
			if (escura) {
				p.barra(antes, q, l0, l1, cor, alfa, alfa);
			} else {
				p.fita(antes, q, l0 * 2.4, l1 * 2.4, cor, alfa, alfa);
			}
			antes = q;
		}
	}

	// ------------------------------------------------------------------ preparo

	static final class Preparo extends Efeito {
		final int dono;
		final Magia m;

		/** O Vermelho nasce na ponta do dedo: a energia vem de longe, some num ponto e acende. */
		private void vermelho(Pincel p, Entity e, float t, float pt, boolean cheio) {
			float a = some(t, m.preparo, vida) * Pincel.suave(t / 3), q = Math.clamp(t / m.preparo, 0f, 1f);
			Vec3 c = dedo(e, pt);
			Rubra.juntar(p, c, q * q, t, a, cheio);
			Rubra.nucleo(p, c, 0.03 + 0.17 * Math.pow(q, 3), t, a, q, cheio);
		}

		Preparo(int dono, Magia m) {
			super(m.preparo + 6);
			this.dono = dono;
			this.m = m;
		}

		@Override
		void tick(ClientLevel n) {
			Entity e = entidade(dono);
			if (e == null) return;
			if (m == Magia.MUNDO) {
				Tremor.vinheta(0x140002, 0.55f * Math.min(1, idade / 20f));
				if (idade > 16) Tremor.bater(e.position(), 0.07, 20);
			}
			if (m == Magia.ROXO && idade > 20) Tremor.bater(e.position(), 0.05, 20);
			var r = n.getRandom();
			if (idade % 2 == 0) {
				double a = r.nextDouble() * Math.TAU;
				n.addParticle(new DustParticleOptions(m.cor, 1.1f), e.getX() + Math.cos(a) * 0.9, e.getY() + r.nextDouble() * 1.6, e.getZ() + Math.sin(a) * 0.9, 0, 0.1, 0);
			}
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			Entity e = entidade(dono);
			if (e != null && m == Magia.MUNDO) Cortes.anuncio(p, e.getPosition(pt), t, m.preparo, Cortes.Camada.MIOLO);
			if (e != null && m == Magia.VERMELHO) vermelho(p, e, t, pt, true);
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			Entity e = entidade(dono);
			if (e == null) return;
			if (m == Magia.MUNDO) p.disco(e.getPosition(pt).add(0, 0.03, 0), X, Z, 4.5 * Pincel.suave(t / m.preparo) * some(t, m.preparo, vida), 0x0A0002, 0.85f, 0);
			if (m.estilo == Magia.SOMBRAS) {
				double r = 1.9 * Pincel.suave(t / m.preparo) * some(t, m.preparo, vida);
				Vec3 pes = e.getPosition(pt);
				p.disco(pes.add(0, 0.03, 0), X, Z, r, PRETO, 0.95f, 0.5f);
				// A sombra do sinal de mãos cresce atrás de quem invoca
				double y = Math.toRadians(e.getViewYRot(pt));
				Vec3 f = new Vec3(-Math.sin(y), 0, Math.cos(y));
				float q = Pincel.suave(t / m.preparo) * some(t, m.preparo, vida);
				silhueta(p, pes.subtract(f.scale(1.5)), new Vec3(-f.z, 0, f.x), m, m == Magia.COLOSSO ? 2.5 : 1.55, q, t, false);
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			Entity e = entidade(dono);
			if (e == null) return;
			Vec3 pes = e.getPosition(pt);
			Vec3 olhar = e.getViewVector(pt);
			Vec3 olho = e.getEyePosition(pt);
			float a = some(t, m.preparo, vida) * Pincel.suave(t / 5);
			float q = Math.clamp(t / m.preparo, 0f, 1f);
			boolean fp = primeiraPessoa(e);
			Vec3 lado = olhar.cross(new Vec3(0, 1, 0));
			lado = lado.lengthSqr() < 1.0e-4 ? X : lado.normalize();
			switch (m) {
				case ROXO -> {
					// Azul e Vermelho se encontram à frente do corpo
					double junta = 1 - Math.pow(Math.max(0, (q - 0.45) / 0.55), 2.2);
					Vec3 meio = olho.add(olhar.scale(2.3)).add(0, -0.15, 0);
					double sep = 1.75 * junta;
					double r = 0.26 + 0.12 * q;
					Vec3 az = meio.add(lado.scale(-sep)).add(0, Math.sin(t * 0.3) * 0.12 * junta, 0);
					Vec3 ve = meio.add(lado.scale(sep)).add(0, -Math.sin(t * 0.3) * 0.12 * junta, 0);
					orbe(p, az, r, 0x2F8CFF, 0xBFE2FF, a, t, 5, 1.8);
					orbe(p, ve, r, 0xFF2A2A, 0xFFC0B0, a, -t, 5, 1.8);
					if (q > 0.45) {
						Random g = new Random((long) t * 31L);
						for (int i = 0; i < 4; i++) faisca(p, az, ve, g, 0.035, 0xC27BFF, a, false);
						orbe(p, meio, 0.55 * (1 - junta), 0x9A3DFF, 0xE6C8FF, a, t * 1.5f, 6, 2.4);
					}
				}
				case MUNDO -> {
					Cortes.anuncio(p, pes, t, m.preparo, Cortes.Camada.LUZ);
					for (int i = 0; i < 14; i++) {
						double g = i * Math.TAU / 14 - t * 0.06, h = 1.2 + 1.3 * Math.abs(Math.sin(i * 1.7 + t * 0.35));
						Vec3 b0 = pes.add(Math.cos(g) * 0.55, 0.05, Math.sin(g) * 0.55);
						p.fita(b0, b0.add(Math.cos(g) * 0.2, h * (0.4 + q), Math.sin(g) * 0.2), 0.2, 0.01, i % 3 == 0 ? 0xFFD8D0 : 0xD0102A, a * 0.6f, 0);
					}
				}
				case VERMELHO -> vermelho(p, e, t, pt, false);
				default -> {
					if (m.estilo == Magia.SOMBRAS) {
						double y = Math.toRadians(e.getViewYRot(pt));
						Vec3 f = new Vec3(-Math.sin(y), 0, Math.cos(y));
						silhueta(p, pes.subtract(f.scale(1.45)), new Vec3(-f.z, 0, f.x), m, m == Magia.COLOSSO ? 2.5 : 1.55, Pincel.suave(t / m.preparo) * some(t, m.preparo, vida), t, true);
					}
					// Aura de energia subindo pelo corpo
					for (int i = 0; i < 9; i++) {
						double g = i * Math.TAU / 9 + t * 0.1;
						double pulso = 0.5 + 0.5 * Math.sin(t * 0.7 + i * 2.1);
						Vec3 base = pes.add(Math.cos(g) * 0.45, 0.1, Math.sin(g) * 0.45);
						Vec3 topo = base.add(Math.cos(g + 0.6) * 0.18, 1.3 + pulso * 0.9, Math.sin(g + 0.6) * 0.18);
						p.fita(base, topo, 0.2, 0.01, m.cor, a * 0.55f, 0);
					}
				}
			}
		}
	}

	private static final double[][] LOBO = {{-1.3, 0, 1.3, 0, .7, 1.0, -.7, 1.0}, {-.62, .8, .62, .8, .52, 1.62, -.52, 1.62}, {-.95, 1.0, -.45, .7, -.4, 1.5, -.62, 1.45}, {.45, .7, .95, 1.0, .62, 1.45, .4, 1.5},
			{-.8, .65, -.3, .55, -.35, 1.1, -.6, 1.05}, {.3, .55, .8, .65, .6, 1.05, .35, 1.1}, {-.54, 1.5, -.12, 1.58, -.46, 2.25, -.5, 2.2}, {.12, 1.58, .54, 1.5, .5, 2.2, .46, 2.25}, {-.24, .55, .24, .55, .3, 1, -.3, 1}};
	private static final double[][] AVE = {{-.22, .7, .22, .7, .2, 1.7, -.2, 1.7}, {-.14, 1.65, .14, 1.65, .05, 2.15, -.12, 2.05}, {.15, 1.6, .15, 1.05, 1.2, 1.6, 1.1, 2.1}, {-.15, 1.6, -.15, 1.05, -1.2, 1.6, -1.1, 2.1},
			{1.1, 2.1, 1.2, 1.6, 2.0, 1.75, 2.05, 1.8}, {-1.1, 2.1, -1.2, 1.6, -2.0, 1.75, -2.05, 1.8}, {-.2, .75, .2, .75, .42, .1, -.42, .1}};
	private static final double[][] GIGANTE = {{-.62, .75, .62, .75, .95, 1.6, -.95, 1.6}, {-.26, 1.55, .26, 1.55, .24, 2.05, -.24, 2.05}, {-.2, 2, -.06, 2, -.3, 2.5, -.36, 2.45}, {.06, 2, .2, 2, .36, 2.45, .3, 2.5},
			{-.95, 1.6, -.7, 1.5, -1.0, .5, -1.35, .55}, {.7, 1.5, .95, 1.6, 1.35, .55, 1.0, .5}, {-.55, .8, -.08, .8, -.14, 0, -.62, 0}, {.08, .8, .55, .8, .62, 0, .14, 0}};

	/** Recorte escuro da criatura invocada, com olhos acesos. */
	private static void silhueta(Pincel p, Vec3 o, Vec3 l, Magia m, double esc, float a, float t, boolean olhos) {
		double[][] forma = m == Magia.LOBOS ? LOBO : m == Magia.AVE ? AVE : m == Magia.COLOSSO ? GIGANTE : null;
		if (forma == null || a <= 0.02f) return;
		if (olhos) {
			double y = m == Magia.LOBOS ? 1.22 : m == Magia.AVE ? 1.95 : 1.82, x = m == Magia.LOBOS ? 0.26 : 0.1;
			for (int s = -1; s <= 1; s += 2) {
				Vec3 q = o.add(l.scale(s * x * esc)).add(0, y * esc * a, 0);
				p.fita(q.subtract(l.scale(s * 0.09 * esc)), q.add(l.scale(s * 0.10 * esc)).add(0, 0.06 * esc, 0), 0.05 * esc, 0.02, m == Magia.LOBOS ? 0xFF4A4A : m.cor, a, a);
				p.brilho(q, 0.2 * esc, m.cor, a * 0.4f);
			}
			return;
		}
		// Sobe do chão em vez de aparecer transparente, para as partes não se sobreporem
		int cor = Pincel.cor(PRETO, 1);
		double bate = m == Magia.AVE ? Math.sin(t * 0.6) * 0.3 : 0;
		for (double[] q : forma) {
			Vec3[] v = new Vec3[4];
			for (int i = 0; i < 4; i++) {
				double x = q[i * 2], y = q[i * 2 + 1] + Math.abs(x) * bate + Math.sin(t * 0.35 + x * 3) * 0.03;
				v[i] = o.add(l.scale(x * esc)).add(0, y * esc * a, 0);
			}
			p.quad(v[0], cor, v[1], cor, v[2], cor, v[3], cor);
		}
	}

	/** Rastro do punho ou do pé, com a forma de cada golpe do combo. */
	static final class Rasgo extends Efeito {
		final int dono;
		final String golpe;

		Rasgo(int dono, String golpe) {
			super(9);
			this.dono = dono;
			this.golpe = golpe;
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			Entity e = entidade(dono);
			if (e == null || primeiraPessoa(e)) return;
			Vec3 f = e.getViewVector(pt).multiply(1, 0, 1).normalize();
			Vec3 l = new Vec3(-f.z, 0, f.x);
			Vec3 o = e.getPosition(pt).add(0, 1.25, 0);
			float a = some(t, 1.5f, vida);
			double q = Pincel.suave(t / 4);
			switch (golpe) {
				case "soco_2" -> arco(p, o, l.scale(-1), f, 1.35, -0.3, 2.3 * q, 0.3, a);
				case "soco_3" -> arco(p, o.add(l.scale(0.15)), new Vec3(0, -1, 0).add(f.scale(0.2)).normalize(), f, 1.3, 0, 2.5 * q, 0.34, a);
				case "soco_4" -> arco(p, o.add(0, -0.1, 0), l, f, 1.7, -2.4, 4.6 * q, 0.42, a);
				default -> {
					double comp = golpe.equals("soco_final") ? 3 : 1.9;
					Vec3 m = o.add(l.scale(0.1));
					p.fita(m, m.add(f.scale(comp * q)), 0.02, 0.3, 0x5FAEFF, 0, a);
					p.fita(m, m.add(f.scale(comp * q)), 0.01, 0.09, BRANCO, 0, a);
					for (int k = 0; k < 2; k++) p.anel(m.add(f.scale(comp * (0.55 + k * 0.35))), l, new Vec3(0, 1, 0), 0.16 + q * (0.42 - k * 0.14), 0.24 + q * (0.5 - k * 0.14), 0xA8D4FF, a, 0, 0, Math.TAU);
				}
			}
		}

		private static void arco(Pincel p, Vec3 o, Vec3 u, Vec3 v, double r, double de, double abre, double larg, float a) {
			int n = 14;
			for (int i = 0; i < n; i++) {
				double f0 = (double) i / n, f1 = (i + 1.0) / n;
				Vec3 a0 = Pincel.ponto(o, u, v, r, de + abre * f0), a1 = Pincel.ponto(o, u, v, r, de + abre * f1);
				Vec3 b0 = Pincel.ponto(o, u, v, r - larg * f0, de + abre * f0), b1 = Pincel.ponto(o, u, v, r - larg * f1, de + abre * f1);
				float c0 = (float) (a * f0), c1 = (float) (a * f1);
				p.quad(a0, Pincel.cor(BRANCO, c0), a1, Pincel.cor(BRANCO, c1), b1, Pincel.cor(0x4F9BFF, 0), b0, Pincel.cor(0x4F9BFF, 0));
			}
		}
	}

	// ------------------------------------------------------------------ Ilimitado

	static final class Azul extends Efeito {
		final int dono;
		Vec3 c;
		Vec3 antes;
		Vec3 alvo;
		double forca = 1;
		double forcaAntes = 1;
		double forcaAlvo = 1;
		int visto;
		boolean guiado;
		int fim = -1;

		Azul(int dono, Vec3 c) {
			super(400);
			this.dono = dono;
			this.c = this.antes = this.alvo = c;
		}

		void mover(Vec3 onde, double f) {
			alvo = onde;
			forcaAlvo = f;
			guiado = true;
			visto = idade;
		}

		void acabar() {
			if (fim < 0) fim = idade;
		}

		@Override
		boolean acabou() {
			// Sem notícias do servidor, some sozinho
			return fim >= 0 && idade > fim + 4 || idade >= vida || (guiado ? idade - visto > 60 : idade > 60);
		}

		@Override
		void tick(ClientLevel n) {
			antes = c;
			forcaAntes = forca;
			c = c.lerp(alvo, 0.55);
			forca += (forcaAlvo - forca) * 0.18;
			Tremor.bater(c, 0.06 + 0.03 * (forca - 1), 18);
			var r = n.getRandom();
			for (int i = 0; i < 5 * forca; i++) {
				Vec3 d = new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()).normalize();
				Vec3 q = c.add(d.scale((3 + r.nextDouble() * 4) * forca));
				n.addParticle(ParticleTypes.END_ROD, q.x, q.y, q.z, -d.x * 0.42, -d.y * 0.42, -d.z * 0.42);
			}
			if (idade % 3 == 0 || forca > 1.5) detritos(n, c, 5 * forca, (int) (5 * forca));
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			Vec3 o = antes.lerp(c, pt);
			float a = fim < 0 ? 1 : some(t, fim, fim + 4);
			p.brilho(o, 2.6 * forca * Pincel.suave(t / 6), 0x020A24, 0.75f * a);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			Vec3 o = antes.lerp(c, pt);
			double f = forcaAntes + (forca - forcaAntes) * pt;
			float a = fim < 0 ? 1 : some(t, fim, fim + 4);
			double r = (0.75 + 0.06 * Math.sin(t * 0.9)) * f * Pincel.suave(t / 7) * (fim >= 0 ? Math.max(0.2, 1 - (t - fim) * 0.3) : 1);
			orbe(p, o, r, 0x1F7BFF, 0x9FD4FF, a, t * 1.4f, f > 1.5 ? 18 : 12, 4.2);
			for (int k = 0; k < 3; k++) {
				double g = 1 - ((t * 0.055 + k / 3.0) % 1);
				Vec3[] b = Pincel.base(new Vec3(Math.sin(k * 2 + t * 0.03), 1, Math.cos(k * 2 + t * 0.03)).normalize());
				p.anel(o, b[0], b[1], 5.5 * f * g, 5.5 * f * g + 0.3, 0x5FB0FF, a * 0.5f * (float) (1 - g), 0, 0, Math.TAU);
			}
			// Azul Máximo: o espaço em volta estala e a esfera deixa um rasto
			if (f > 1.45) {
				float q = a * (float) Math.min(1, (f - 1.45) * 5);
				Random g = new Random((long) t * 37L);
				for (int i = 0; i < 7; i++) {
					Vec3 d = aleatorio(g);
					faisca(p, o.add(d.scale(r)), o.add(aleatorio(g).add(d).normalize().scale(r * (1.9 + g.nextDouble()))), g, 0.045, i % 2 == 0 ? 0xBFE4FF : 0x4F9BFF, q, false);
				}
				Vec3 anda = c.subtract(antes);
				if (anda.lengthSqr() > 0.15) p.fita(o.subtract(anda.normalize().scale(7)), o, 0.2, r * 1.5, 0x1F6BFF, 0, q * 0.7f);
			}
		}

		Vec3 lugar(float pt) {
			return antes.lerp(c, pt);
		}
	}

	/** Técnica do Ilimitado sendo segurada: a esfera cresce na mão e pulsa quando uma variante fica pronta. */
	static final class Segurar extends Efeito {
		final int dono;
		final Magia m;
		int fim = -1;

		Segurar(int dono, Magia m) {
			super(260);
			this.dono = dono;
			this.m = m;
		}

		/** Centro da esfera do Roxo: primeiro à frente do corpo, depois acima da cabeça. */
		private void carregado(Pincel p, Entity e, float g, float t, float pt, float a, float pulso, boolean cheio) {
			Vec3 c = dedo(e, pt);
			float q = Math.clamp(g / m.nivelSegurar(2), 0f, 1f);
			int v = m.variante((int) g);
			double r = (0.2 + 0.24 * q + 0.1 * pulso) * (primeiraPessoa(e) ? 0.7 : 1);
			Rubra.nucleo(p, c, r, t, a, q, cheio);
			// Esferas menores presas na órbita, uma a mais por variante
			for (int k = 0; k < v * 2; k++) {
				double w = k * Math.TAU / (v * 2) - t * 0.4;
				Vec3[] b = Pincel.base(e.getViewVector(pt));
				Rubra.nucleo(p, Pincel.ponto(c, b[0], b[1], r * 3, w), r * 0.28, t + k * 5, a, q, cheio);
			}
			Random h = new Random((long) t * 13L + 1);
			for (int i = 0; i < 2 + 3 * v; i++) faisca(p, c, c.add(aleatorio(h).scale(r * 3)), h, cheio ? 0.012 : 0.028, cheio ? 0x1A0004 : 0xFF3A2A, a, cheio);
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			Entity e = entidade(dono);
			if (e != null && m == Magia.VERMELHO) carregado(p, e, carga(t), t, pt, (fim < 0 ? 1 : some(t, fim, fim + 3)) * Pincel.suave((t + 2) / 4), 0, true);
		}

		private Vec3 esferaRoxa(Entity e, float g, double r, float pt) {
			float sobe = Math.clamp((g - Magia.ROXO_SOBE) / 24, 0f, 1f);
			sobe = sobe * sobe * (3 - 2 * sobe);
			Vec3 frente = e.getEyePosition(pt).add(e.getViewVector(pt).scale(2.1 + r)).add(0, -0.15, 0);
			return frente.lerp(e.getPosition(pt).add(0, 2.9 + r, 0), sobe).add(0, Math.sin(sobe * Math.PI) * 0.8, 0);
		}

		/** Ticks segurando, na mesma conta do servidor. */
		float carga(float t) {
			return m == Magia.AZUL ? t + 6 : t;
		}

		void acabar() {
			if (fim < 0) fim = idade;
		}

		@Override
		boolean acabou() {
			Entity e = entidade(dono);
			return fim >= 0 && idade > fim + 4 || idade >= vida || e == null || !e.isAlive();
		}

		@Override
		void tick(ClientLevel n) {
			Entity e = entidade(dono);
			if (e == null || fim >= 0) return;
			int g = (int) carga(idade);
			for (int k = 1; k <= 2; k++) if (g == m.nivelSegurar(k)) {
				Tremor.bater(e.position(), 0.25 * k, 12);
				Tremor.clarear(e.position(), m.cor, 0.16f * k, 8);
			}
			if (m.variante(g) == 2) Tremor.bater(e.position(), 0.075, 12);
			if (m == Magia.ROXO && g > Magia.ROXO_SOBE) {
				Tremor.vinheta(0x0A0018, 0.5f * Math.min(1, (g - Magia.ROXO_SOBE) / 30f));
				double y = Cortes.chao(n, e.getX(), e.getY(), e.getZ(), 14);
				if (!Double.isNaN(y)) detritos(n, new Vec3(e.getX(), y, e.getZ()), 7, 7);
			} else if (m != Magia.AZUL && idade % 4 == 0) detritos(n, e.position(), 2.2, 3 + 3 * m.variante(g));
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			Entity e = entidade(dono);
			if (e == null) return;
			float a = (fim < 0 ? 1 : some(t, fim, fim + 3)) * Pincel.suave((t + 2) / 4);
			Vec3 pes = e.getPosition(pt), olho = e.getEyePosition(pt), olhar = e.getViewVector(pt);
			Vec3 lado = olhar.cross(new Vec3(0, 1, 0));
			lado = lado.lengthSqr() < 1.0e-4 ? X : lado.normalize();
			boolean fp = primeiraPessoa(e);
			float g = carga(t);
			int v = m.variante((int) g);
			float cheio = Math.clamp(g / m.nivelSegurar(2), 0f, 1f);
			float pulso = 0;
			for (int k = 1; k <= 2; k++) {
				float s = g - m.nivelSegurar(k);
				if (s < 0 || s > 14) continue;
				pulso = Math.max(pulso, some(s, 0, 8));
				double r = Pincel.suave(s / 13) * (1.6 + k);
				p.anel(pes.add(0, 0.1, 0), X, Z, r, r + 0.45, m.cor, a * some(s, 2, 14), 0, 0, Math.TAU);
			}
			switch (m) {
				case AZUL -> {
					// Fios de atração ligam os dedos à esfera
					Azul z = Visual.azul(dono);
					Vec3 mao = olho.add(olhar.scale(fp ? 0.9 : 0.75)).add(lado.scale(0.3)).add(0, -0.3, 0);
					p.brilho(mao, 0.3 + 0.12 * v, 0x3F9BFF, a * 0.8f);
					p.brilho(mao, 0.1, BRANCO, a);
					if (z == null) return;
					Vec3 o = z.lugar(pt);
					Vec3[] b = Pincel.base(o.subtract(mao).normalize());
					for (int k = 0; k < 3; k++) {
						Vec3 ant = mao;
						for (int i = 1; i <= 12; i++) {
							double f = i / 12.0, w = Math.sin(f * Math.PI) * 0.22;
							Vec3 q = Pincel.ponto(mao.lerp(o, f), b[0], b[1], w, k * 2.1 + f * 7 - t * 0.5);
							p.fita(ant, q, 0.03, 0.03, 0x7FC4FF, a * 0.35f, a * 0.35f);
							ant = q;
						}
					}
				}
				case VERMELHO -> {
					carregado(p, e, g, t, pt, a, pulso, false);
					// O ar é empurrado para fora do corpo
					for (int k = 0; k < 2; k++) {
						double f = (t * 0.07 + k * 0.5) % 1;
						p.anel(pes.add(0, 0.08, 0), X, Z, 0.5 + f * (1.5 + v), 0.62 + f * (1.5 + v), 0xFF3A2A, a * 0.7f * (float) (1 - f), 0, 0, Math.TAU);
					}
				}
				default -> {
					double r = Magia.raioRoxo(g) + 0.2 * pulso;
					Vec3 o = esferaRoxa(e, g, Magia.raioRoxo(g), pt);
					float ceu = Math.clamp((g - Magia.ROXO_SOBE) / 30, 0f, 1f);
					if (ceu > 0) carregarNoCeu(p, o, r, t, a * ceu);
					float b = fp ? a * 0.75f : a;
					orbe(p, o, r, 0x8A2BFF, 0xE9CCFF, b, t * 1.8f, 9 + 3 * v, 1.8);
					Random h = new Random((long) t * 53L);
					for (int i = 0; i < 3 + 3 * v; i++) {
						Vec3 d = aleatorio(h);
						faisca(p, o.add(d.scale(r * 0.8)), o.add(aleatorio(h).add(d).normalize().scale(r * (1.7 + h.nextDouble()))), h, 0.035, i % 2 == 0 ? 0x5FA0FF : 0xFF5A6A, b, false);
					}
					// Azul de um lado e Vermelho do outro continuam alimentando a esfera
					for (int s = -1; s <= 1; s += 2) {
						Vec3 de = o.add(lado.scale(s * (1.6 + r))), ant = de;
						for (int i = 1; i <= 10; i++) {
							double f = i / 10.0;
							Vec3 q = de.lerp(o, f).add(0, Math.sin(f * 6 + t * 0.6) * 0.22 * (1 - f), 0);
							p.fita(ant, q, 0.1 * f * (1 + ceu * 2), 0.1 * f * (1 + ceu * 2) + 0.01, s < 0 ? 0x2F8CFF : 0xFF2A2A, b * (float) f * 0.8f, b * (float) f * 0.8f);
							ant = q;
						}
					}
				}
			}
		}

		/** Azul e Vermelho caem em espiral do céu para dentro da esfera, e anéis de pressão se fecham sobre ela. */
		private static void carregarNoCeu(Pincel p, Vec3 o, double r, float t, float a) {
			for (int k = 0; k < 6; k++) {
				Vec3 ant = null;
				int cor = k % 2 == 0 ? 0x2F8CFF : 0xFF2A2A;
				for (int i = 0; i <= 16; i++) {
					double f = i / 16.0, d = r * 0.7 + (1 - f) * (1 - f) * 8, g = k * Math.TAU / 6 + f * 5 + t * 0.16;
					Vec3 q = o.add(Math.cos(g) * d, (1 - f) * (1.2 + k % 3) * 1.4, Math.sin(g) * d);
					if (ant != null) p.fita(ant, q, 0.03 + 0.22 * f, 0.03 + 0.22 * f, Pincel.misturar(cor, 0xE9CCFF, (float) f * 0.7f), a * (float) f * 0.8f, a * (float) f * 0.8f);
					ant = q;
				}
			}
			for (int k = 0; k < 4; k++) {
				double f = 1 - (t * 0.05 + k / 4.0) % 1;
				Vec3[] b = Pincel.base(new Vec3(Math.sin(k * 2.1), 1.3, Math.cos(k * 2.1)).normalize());
				p.anel(o, b[0], b[1], r + f * 5, r + f * 5 + 0.12, 0xC79BFF, a * 0.7f * (float) (1 - f), 0, 0, Math.TAU);
			}
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			Entity e = entidade(dono);
			if (e == null || m != Magia.ROXO) return;
			double r = Magia.raioRoxo(t);
			p.brilho(esferaRoxa(e, t, r, pt), r * 2.6, 0x12002A, 0.7f * (fim < 0 ? 1 : some(t, fim, fim + 3)));
		}
	}

	/** Vermelho Máximo: a repulsão sai do corpo em todas as direções. */
	static final class Onda extends Efeito {
		final Vec3 c;
		final double raio;

		Onda(Vec3 c, double raio) {
			super(18);
			this.c = c;
			this.raio = raio;
			Tremor.bater(c, 0.9, 30);
			Tremor.clarear(c, 0xFF5A40, 0.5f, 22);
		}

		@Override
		void tick(ClientLevel n) {
			if (idade < 7) detritos(n, c, raio * (idade + 1) / 7.0, 26);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			double e = Pincel.suave(t / 11) * raio;
			float a = some(t, 3, vida);
			Vec3[] cam = Pincel.base(c.subtract(p.cam).normalize());
			p.anel(c, cam[0], cam[1], e * 0.9, e, 0xFFB0A0, 0, a, 0, Math.TAU);
			p.anel(c, cam[0], cam[1], e, e * 1.12, 0xFF2A20, a, 0, 0, Math.TAU);
			p.anel(c.add(0, -0.9, 0), X, Z, e, e + 1.2, 0xFF3A2A, a, 0, 0, Math.TAU);
			for (int k = 1; k < 4; k++) {
				double h = k * 0.32;
				p.anel(c.add(0, Math.sin(h) * e, 0), X, Z, Math.cos(h) * e, Math.cos(h) * e + 0.25, 0xFF6A50, a * 0.6f, 0, 0, Math.TAU);
			}
			Random r = new Random(3);
			for (int i = 0; i < 40; i++) {
				Vec3 d = aleatorio(r);
				if (d.y < -0.2) continue;
				p.fita(c.add(d.scale(e * 0.55)), c.add(d.scale(e * (0.95 + r.nextDouble() * 0.2))), 0.02, 0.12, i % 3 == 0 ? 0xFFE0D8 : 0xFF3020, 0, a);
			}
		}
	}

	/** Decolagem do Ilimitado: o espaço ondula sob os pés, sem vento nem círculo mágico. */
	static final class Subida extends Efeito {
		final Vec3 c;

		Subida(Vec3 c) {
			super(22);
			this.c = c;
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			for (int k = 0; k < 4; k++) {
				float s = t - k * 2.2f;
				if (s < 0) continue;
				double r = Pincel.suave(s / 14) * (2.4 - k * 0.4);
				p.anel(c.add(0, 0.06 + k * 0.3, 0), X, Z, r, r + 0.09, 0xDDF1FF, some(s, 1, 14), some(s, 1, 14) * 0.2f, 0, Math.TAU);
			}
			p.brilho(c.add(0, 0.3, 0), 1.1, 0x4F9BFF, some(t, 0, 12) * 0.6f);
		}
	}

	static final class Explosao extends Efeito {
		final Vec3 c;
		final double raio;
		final int cor;
		final long semente;

		Explosao(Vec3 c, double raio, int cor) {
			super(20);
			this.c = c;
			this.raio = raio;
			this.cor = cor;
			this.semente = Double.hashCode(c.x + c.z);
			Tremor.bater(c, 0.35 + raio * 0.08, raio * 6);
			Tremor.clarear(c, Pincel.misturar(cor, BRANCO, 0.6f), 0.45f, raio * 3);
		}

		@Override
		void tick(ClientLevel n) {
			if (idade == 0) {
				detritos(n, c, raio * 0.8, (int) (raio * 16));
				var r = n.getRandom();
				for (int i = 0; i < raio * 5; i++) {
					Vec3 d = new Vec3(r.nextGaussian(), r.nextGaussian() * 0.6 + 0.2, r.nextGaussian()).normalize().scale(0.25 + r.nextDouble() * 0.3);
					n.addParticle(ParticleTypes.POOF, c.x, c.y, c.z, d.x, d.y, d.z);
				}
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			float q = t / vida;
			float a = (1 - q) * (1 - q);
			double e = Pincel.suave(q * 1.4f) * raio;
			p.brilho(c, raio * 0.5 + e * 0.9, cor, a * 0.9f);
			p.brilho(c, raio * 0.55 * (1 - q), BRANCO, a);
			Vec3[] cam = Pincel.base(c.subtract(p.cam).normalize());
			p.anel(c, cam[0], cam[1], e * 0.86, e, Pincel.misturar(cor, BRANCO, 0.5f), 0, a, 0, Math.TAU);
			p.anel(c, cam[0], cam[1], e, e * 1.14, cor, a, 0, 0, Math.TAU);
			Choque.onda(p, c.add(0, 0.05, 0), raio * 1.5, raio * 0.2, t, vida, cor, 0.9f);
			Choque.faiscas(p, c, new Vec3(0, 0.4, 0), 1, (int) Math.min(60, 14 + raio * 6), t, 0, vida, 0.2 + raio * 0.08, cor, 0xFFFFFF, semente);
			Random r = new Random(semente);
			for (int i = 0; i < 22; i++) {
				Vec3 d = aleatorio(r);
				double comp = raio * (0.6 + r.nextDouble() * 0.9);
				p.fita(c.add(d.scale(comp * Pincel.suave(q * 1.2f) * 0.5)), c.add(d.scale(comp * Pincel.suave(q * 1.6f))), 0.16, 0.01, Pincel.misturar(cor, BRANCO, 0.45f), a, a);
			}
		}
	}

	static final class Roxo extends Efeito {
		final Vec3 de;
		final Vec3 dir;
		final double tam;

		Roxo(Vec3 de, Vec3 dir, int vida) {
			super(vida + 6);
			this.de = de;
			this.tam = Math.max(1, dir.length());
			this.dir = dir.normalize();
			Tremor.bater(de, 1, 24);
			Tremor.clarear(de, 0xD9B8FF, 0.7f, 26);
		}

		private Vec3 em(float t) {
			return de.add(dir.scale(Math.min(t, vida - 6) * 1.6));
		}

		@Override
		void tick(ClientLevel n) {
			Vec3 c = em(idade);
			Tremor.bater(c, 0.16, 22);
			detritos(n, c, 2.4 * tam, (int) (14 * tam));
			var r = n.getRandom();
			for (int i = 0; i < 4; i++) n.addParticle(ParticleTypes.REVERSE_PORTAL, c.x + r.nextGaussian() * 1.6, c.y + r.nextGaussian() * 1.6, c.z + r.nextGaussian() * 1.6, 0, 0, 0);
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			Vec3 c = em(t);
			float a = some(t, vida - 6, vida);
			p.brilho(c, 4.4 * tam, 0x12002A, a * 0.8f);
			p.fita(em(Math.max(0, t - 9)), c, 0.4, 2.6 * tam, 0x12002A, 0, a * 0.6f);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			Vec3 c = em(t);
			float a = some(t, vida - 6, vida);
			double cresce = Pincel.suave(t / 4);
			p.fita(em(Math.max(0, t - 10)), c, 0.2, 2.3 * tam, 0x7A1FE0, 0, a * 0.7f);
			p.fita(em(Math.max(0, t - 7)), c, 0.05, 0.9 * tam, 0xE0B8FF, 0, a * 0.8f);
			orbe(p, c, 1.75 * tam * cresce, 0x8A2BFF, 0xE9CCFF, a, t * 2.2f, 14, 1.1);
			Random r = new Random((long) t * 53L);
			for (int i = 0; i < 9 * tam; i++) {
				Vec3 d = aleatorio(r);
				faisca(p, c.add(d.scale(1.3 * tam)), c.add(aleatorio(r).add(d).normalize().scale((2.6 + r.nextDouble() * 1.6) * tam)), r, 0.05, i % 2 == 0 ? 0xD79CFF : 0xFF7AC8, a, false);
			}
			Vec3[] b = Pincel.base(dir);
			for (int k = 0; k < 3; k++) {
				double f = ((t * 0.12 + k / 3.0) % 1);
				p.anel(c.subtract(dir.scale(f * 5)), b[0], b[1], (2 + f * 1.8) * tam, (2.3 + f * 1.8) * tam, 0xB06BFF, a * (float) (1 - f) * 0.6f, 0, 0, Math.TAU);
			}
		}
	}

	/** Ondulação no ponto em que o Infinito segura alguma coisa. */
	static final class Infinito extends Efeito {
		final Vec3 c, corpo;
		final Vec3 n;
		final double raio;
		private final java.util.List<float[]> toque = new java.util.ArrayList<>();

		Infinito(Vec3 c, Vec3 corpo) {
			super(14);
			this.c = c;
			Vec3 d = c.subtract(corpo);
			this.corpo = corpo;
			this.raio = Math.clamp(d.length(), 1, 1.6);
			toque.add(new float[] {(float) c.x, (float) c.y, (float) c.z, 0});
			this.n = d.lengthSqr() < 1.0e-4 ? new Vec3(0, 0, 1) : d.normalize();
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			toque.get(0)[3] = t;
			Agua.bolha(p, corpo, raio, 1.1, 0x6FB8FF, some(t, 4, 13) * 0.85f, toque, 0);
			Vec3[] b = Pincel.base(n);
			for (int k = 0; k < 4; k++) {
				float s = t - k * 1.8f;
				if (s < 0) continue;
				double r = 0.08 + s * 0.09;
				p.anel(c, b[0], b[1], r, r + 0.05, 0xCFEAFF, some(s, 2, 9) * 0.8f, 0, 0, Math.TAU);
			}
			p.brilho(c, 0.35, 0x8FC8FF, some(t, 1, 10) * 0.6f);
		}
	}

	// ------------------------------------------------------------------ Santuário

	// Os cortes ficam em Cortes.java

	// ------------------------------------------------------------------ Sombras

	static final class Sombra extends Efeito {
		final Vec3 c;
		final double tamanho;

		Sombra(Vec3 c, double tamanho) {
			super(34);
			this.c = c;
			this.tamanho = tamanho;
			if (tamanho > 2) Tremor.bater(c, 0.7, 26);
		}

		@Override
		void tick(ClientLevel n) {
			var r = n.getRandom();
			if (idade < 22) for (int i = 0; i < 2 * tamanho; i++) {
				double a = r.nextDouble() * Math.TAU;
				double d = Math.sqrt(r.nextDouble()) * 1.3 * tamanho;
				n.addParticle(ParticleTypes.SQUID_INK, c.x + Math.cos(a) * d, c.y + 0.1, c.z + Math.sin(a) * d, 0, 0.06 + r.nextDouble() * 0.08, 0);
			}
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			double r = 1.5 * tamanho * Pincel.suave(t / 6) * some(t, 22, vida);
			p.disco(c.add(0, 0.035, 0), X, Z, r, PRETO, 0.98f, 0.85f);
			p.anel(c.add(0, 0.03, 0), X, Z, r, r * 1.35, PRETO, 0.85f, 0, 0, Math.TAU);
			// Línguas de sombra que sobem da poça
			for (int k = 0; k < 9; k++) {
				double a = k * Math.TAU / 9 + Math.sin(t * 0.1 + k) * 0.3;
				double h = tamanho * (0.7 + 0.5 * Math.sin(k * 2.3 + t * 0.35)) * Math.sin(Math.min(1, t / 20) * Math.PI);
				if (h <= 0) continue;
				Vec3 b = c.add(Math.cos(a) * r * 0.75, 0, Math.sin(a) * r * 0.75);
				Vec3 m = b.add(Math.cos(a + 1) * 0.15, h * 0.6, Math.sin(a + 1) * 0.15);
				p.barra(b, m, 0.2 * tamanho, 0.11 * tamanho, PRETO, 0.95f, 0.9f);
				p.barra(m, m.add(-Math.sin(a) * 0.2, h * 0.5, Math.cos(a) * 0.2), 0.11 * tamanho, 0.01, PRETO, 0.9f, 0.5f);
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			double r = 1.5 * tamanho * Pincel.suave(t / 6);
			p.anel(c.add(0, 0.05, 0), X, Z, r * 1.02, r * 1.02 + 0.12, 0x5A78D8, some(t, 6, 24) * 0.8f, 0, 0, Math.TAU);
		}
	}

	static final class Espinho extends Efeito {
		final Vec3 c;

		Espinho(Vec3 c) {
			super(14);
			this.c = c;
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			double h = Pincel.suave(t / 3) * some(t, 8, 14);
			for (int k = 0; k < 7; k++) {
				double a = k * Math.TAU / 7;
				Vec3 b = c.add(Math.cos(a) * 0.9, 0, Math.sin(a) * 0.9);
				p.barra(b, c.add(Math.cos(a) * 0.12, (1.5 + (k % 3) * 0.4) * h, Math.sin(a) * 0.12), 0.17, 0.005, PRETO, 1, 0.95f);
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			p.anel(c.add(0, 0.06, 0), X, Z, 0.9, 1.15, 0x4A66C8, some(t, 2, 12) * 0.7f, 0, 0, Math.TAU);
		}
	}

	// ------------------------------------------------------------------ corpo a corpo

	static final class Soco extends Efeito {
		final Vec3 c;
		final Vec3 dir;
		final int forca, semente;
		final Vec3 pe;

		Soco(Vec3 c, Vec3 dir, int forca) {
			super(forca > 1 ? 16 : 11);
			this.semente = Math.abs(Double.hashCode(c.x * 11 + c.z)) % 997;
			this.pe = Naiara.noChao(c);
			this.c = c;
			this.dir = dir.lengthSqr() < 1.0e-4 || dir.length() > 2 ? new Vec3(0, 1, 0) : dir.normalize();
			this.forca = forca;
			Tremor.bater(c, forca > 1 ? 0.5 : 0.22, 9);
		}

		@Override
		void tick(ClientLevel n) {
			if (idade == 0 && forca > 1) detritos(n, c, 1.2, 14);
			if (idade == 0) for (int i = 0; i < 5 * forca; i++) n.addParticle(ParticleTypes.CRIT, c.x, c.y, c.z, n.getRandom().nextGaussian() * 0.5, n.getRandom().nextGaussian() * 0.4, n.getRandom().nextGaussian() * 0.5);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			float q = t / vida;
			float a = (1 - q) * (1 - q);
			double e = Pincel.suave(q * 1.3f) * (forca > 1 ? 1.9 : 1.05);
			Vec3[] b = Pincel.base(dir);
			p.anel(c, b[0], b[1], e, e + 0.22, 0x8FC8FF, a, 0, 0, Math.TAU);
			p.anel(c, b[0], b[1], e * 0.55, e * 0.55 + 0.1, BRANCO, a, 0, 0, Math.TAU);
			p.brilho(c, 0.9 * forca * (1 - q * 0.5), 0x4F9BFF, a * 0.9f);
			p.brilho(c, 0.35 * forca, BRANCO, a);
			// O instante do contato fica preso junto com o corpo; só depois a energia escapa
			Choque.contato(p, c, forca > 1 ? 1.9 : 1.05, t, forca > 1 ? 3 : 1.5f, 0x7FC4FF, semente);
			Choque.faiscas(p, c, dir, 0.85, forca > 1 ? 34 : 13, t, forca > 1 ? 2.5f : 1, vida, forca > 1 ? 0.62 : 0.42, 0x4FA8FF, 0xE0F2FF, semente);
			if (forca > 1) Choque.onda(p, pe, 3.6, 0.55, t - 2.5f, 12, 0x5CB0FF, 0.8f);
			if (forca > 1) Itadori.estrela(p, c, 1.9 * Pincel.suave(t / 3), 11, t, some(t, 2, 8) * 0.8f, 0x4F9BFF, 2);
			Random r = new Random(Double.hashCode(c.x * 7 + c.z));
			for (int i = 0; i < 8; i++) {
				Vec3 d = aleatorio(r).add(dir.scale(0.6)).normalize();
				p.fita(c.add(d.scale(e * 0.5)), c.add(d.scale(e * (1 + r.nextDouble() * 0.6))), 0.06, 0.004, 0xBFE0FF, a, a);
			}
		}

		/** Golpe forte: a energia amaldiçoada sobra em chamas azuis, na direção do soco. */
		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			if (forca < 2) return;
			float a = some(t, 5, vida);
			Itadori.estrela(p, c, 1.1 * Pincel.suave(t / 3), 9, t, some(t, 1, 6), 0xF0F8FF, 6);
			Vec3[] b = Pincel.base(dir);
			for (int i = 0; i < 9; i++) {
				double g = i * Math.TAU / 9;
				Vec3 fora = b[0].scale(Math.cos(g)).add(b[1].scale(Math.sin(g)));
				FogoCel.linguaCor(p, c.add(fora.scale(0.15)), fora.add(dir.scale(0.9)).normalize(), (0.9 + 0.7 * (i % 3) * 0.5) * Pincel.suave(t / 4), 0.13, t, i, a, true, FogoCel.ENERGIA);
			}
		}
	}

	/** Kokusen: faíscas negras com contorno vermelho e um quadro de impacto. */
	static final class Kokusen extends Efeito {
		final Vec3 c;
		final Vec3 dir;

		final Vec3 pe;

		Kokusen(Vec3 c, Vec3 dir) {
			super(28);
			this.c = c;
			this.dir = dir.normalize();
			this.pe = Naiara.noChao(c);
			// O espaço atrás do alvo racha em placas
			Visual.somar(new Choque.Racha(c.add(this.dir.scale(1.1)), this.dir, 2.5, 9, 0xFF2038, 30));
			Tremor.bater(c, 1, 16);
			Tremor.impacto(c);
		}

		private void raios(Pincel p, float t, boolean escura) {
			Random r = new Random(((long) t / 2) * 71L + 5);
			float a = some(t, 8, vida);
			for (int i = 0; i < 15; i++) {
				Vec3 d = aleatorio(r).add(dir.scale(0.5)).normalize();
				Vec3 fim = c.add(d.scale(1.6 + r.nextDouble() * 3.4));
				long s = r.nextLong();
				faisca(p, c, fim, new Random(s), escura ? 0.075 : 0.12, escura ? 0x050003 : 0xFF1020, escura ? a : a * 0.95f, escura);
			}
		}

		@Override
		void tick(ClientLevel n) {
			if (idade == 0) detritos(n, c, 2.4, 40);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			float a = some(t, 3, vida);
			p.brilho(c, 2.8, 0xD00818, a * 0.6f);
			raios(p, t, false);
			double e = Pincel.suave(t / 12) * 4.2;
			Vec3[] b = Pincel.base(dir);
			p.anel(c, b[0], b[1], e, e + 0.4, 0xFF2030, a * 0.9f, 0, 0, Math.TAU);
			p.brilho(c, 0.8 * some(t, 0, 7), BRANCO, 1);
			Choque.contato(p, c, 3.2, t, 5, 0xFF3048, 17);
			Choque.faiscas(p, c, dir, 0.9, 58, t, 4, 24, 0.85, 0xFF1C30, 0xFFD0C8, 71);
			Choque.onda(p, pe, 6.5, 1, t - 4, 16, 0xFF2030, 1);
			Itadori.estrela(p, c, 3.4 * Pincel.suave(t / 4), 13, t, some(t, 5, 13) * 0.8f, 0xFF1028, 3);
			chamas(p, t, false);
			// O ar em volta do golpe racha em arcos
			for (int k = 0; k < 3; k++) {
				double r = Pincel.suave((t - k * 2) / 14) * (5.5 - k);
				if (t > k * 2) p.anel(c.add(dir.scale(k * 0.9)), b[0], b[1], r, r + 0.16, 0xFF5060, a * 0.7f, 0, k * 1.9 + t * 0.05, Math.TAU * 0.62);
			}
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			// O preto vai por cima do vermelho
			p.brilho(c, 1.1, 0x050003, some(t, 4, 16) * 0.9f);
			Itadori.estrela(p, c, 2.3 * Pincel.suave(t / 4), 11, t, some(t, 5, 12), 0x08030A, 8);
			Itadori.estrela(p, c, 0.9 * Pincel.suave(t / 3), 9, t, some(t, 2, 8), 0xFFE8E8, 5);
			chamas(p, t, true);
			raios(p, t, true);
		}

		/** Chamas pretas de borda vermelha, jogadas na direção do soco. */
		private void chamas(Pincel p, float t, boolean cheio) {
			float a = some(t, 6, 17);
			Vec3[] b = Pincel.base(dir);
			for (int i = 0; i < 15 && a > 0; i++) {
				double g = i * 2.39996;
				Vec3 fora = b[0].scale(Math.cos(g)).add(b[1].scale(Math.sin(g)));
				FogoCel.linguaCor(p, c.add(fora.scale(0.25)), fora.add(dir.scale(0.4 + 1.3 * ((i * 7) % 5) / 5.0)).normalize(), (1.3 + 1.6 * ((i * 3) % 4) / 4.0) * Pincel.suave(t / 5), 0.17, t, i, a, cheio, FogoCel.NEGRO);
			}
		}
	}

	// ------------------------------------------------------------------ despertar

	static final class Despertar extends Efeito {
		final int dono;
		final int cor;

		Despertar(int dono, int estilo) {
			super(44);
			this.dono = dono;
			this.cor = Magia.primeira(estilo).cor;
			Entity e = entidade(dono);
			if (e != null) Tremor.bater(e.position(), 0.7, 14);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			Entity e = entidade(dono);
			if (e == null) return;
			Vec3 pes = e.getPosition(pt);
			float a = some(t, 18, vida);
			for (int i = 0; i < 16; i++) {
				double g = i * Math.TAU / 16 + t * 0.05;
				double h = (1.6 + 1.7 * Math.abs(Math.sin(i * 1.9 + t * 0.4))) * Pincel.suave(t / 5);
				Vec3 b = pes.add(Math.cos(g) * 0.6, 0, Math.sin(g) * 0.6);
				p.fita(b, b.add(Math.cos(g) * 0.35, h, Math.sin(g) * 0.35), 0.28, 0.01, i % 3 == 0 ? BRANCO : cor, a * 0.6f, 0);
			}
			double r = Pincel.suave(t / 16) * 5;
			p.anel(pes.add(0, 0.08, 0), X, Z, r, r + 0.7, cor, some(t, 4, 18), 0, 0, Math.TAU);
		}
	}
}
