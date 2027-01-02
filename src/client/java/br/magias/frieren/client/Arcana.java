package br.magias.frieren.client;

import br.magias.frieren.Arcano;
import br.magias.frieren.Magia;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Desenho das magias com tempo próprio. Cada uma tem uma silhueta só dela: o Zoltraak carregado é uma fila de círculos, a Torrente é uma
 * corda de luz trançada, as Estrelas são uma constelação e a Geada é uma crista de cristais opacos.
 */
final class Arcana {
	private static final Vec3 CIMA = new Vec3(0, 1, 0), X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);
	private static final int BRANCO = 0xFFFFFF;

	private Arcana() {
	}

	private static Entity entidade(int id) {
		var nivel = Minecraft.getInstance().level;
		return nivel == null ? null : nivel.getEntity(id);
	}

	private static boolean primeiraPessoa(Entity e) {
		Minecraft mc = Minecraft.getInstance();
		return e == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
	}

	private static double acaso(int i, int s) {
		return Naiara.acaso(i, s);
	}

	/** Passa um pouco do tamanho e assenta. */
	private static double estalo(double t) {
		return t <= 0 ? 0 : t >= 1 ? 1 + 0.16 * Math.exp(-(t - 1) * 2.2) : t * (2 - t) * 1.16;
	}

	/** Fios de mana que caem em espiral para um ponto: o mesmo gesto em toda conjuração. */
	static void fios(Pincel p, Vec3 c, Vec3 eixo, double longe, int quantos, float t, int cor, float a) {
		Vec3[] b = Pincel.base(eixo.normalize());
		for (int i = 0; i < quantos; i++) {
			double h = (t * (0.07 + 0.03 * acaso(i, 201)) + acaso(i, 202)) % 1, g = i * 2.39996 + h * 2.2, d = longe * (0.6 + 0.4 * acaso(i, 203)) * (1 - h) * (1 - h * 0.4);
			double h1 = Math.min(1, h + 0.11), d1 = longe * (0.6 + 0.4 * acaso(i, 203)) * (1 - h1) * (1 - h1 * 0.4), g1 = i * 2.39996 + h1 * 2.2, fundo = (acaso(i, 204) - 0.5) * 1.6;
			Vec3 q0 = Pincel.ponto(c, b[0], b[1], d, g).add(eixo.scale(fundo * (1 - h))), q1 = Pincel.ponto(c, b[0], b[1], d1, g1).add(eixo.scale(fundo * (1 - h1)));
			p.fita(q0, q1, 0.004, 0.022, i % 3 == 0 ? BRANCO : cor, 0, a * (float) Math.sin(h * Math.PI));
		}
	}

	// ------------------------------------------------------------------ Zoltraak carregado

	private static final int VIOLETA = 0xB48CFF, NOITE = 0x160A30;

	private static Vec3 foco(Entity e, float pt) {
		return e.getEyePosition(pt).add(e.getViewVector(pt).scale(primeiraPessoa(e) ? 2.3 : 1.35)).add(0, -0.12, 0);
	}

	/** Cada fase soma um círculo maior na frente do anterior, e a mana corre para uma esfera escura no centro. */
	static void carga(Pincel p, Entity e, float t, float pt, float a) {
		Magia m = Magia.ZOLTRAAK;
		boolean fp = primeiraPessoa(e);
		float q = Math.clamp(t / m.nivelSegurar(2), 0f, 1f), alfa = fp ? a * 0.5f : a;
		Vec3 olhar = e.getViewVector(pt), o = foco(e, pt);
		p.circulo(o, olhar, 0.85 + 0.12 * q, VIOLETA, alfa, t * 0.12 + 0.84, 1, 1);
		for (int k = 1; k <= 2; k++) {
			float s = t - m.nivelSegurar(k);
			if (s <= 0) continue;
			p.circulo(o.add(olhar.scale(0.65 * k)), olhar, (0.85 + 0.5 * k) * estalo(s / 5), VIOLETA, alfa * (0.85f - 0.15f * k), t * (k == 1 ? -0.09 : 0.06), Math.min(1, s / 7), 30 + k);
			if (k == 2) p.circulo(e.getPosition(pt).add(0, 0.05, 0), CIMA, 1.7 * estalo(s / 6), VIOLETA, a * 0.7f, -t * 0.05, Math.min(1, s / 9), 44);
		}
		fios(p, o, olhar, 1.7 + 1.1 * q, 10 + (int) (16 * q), t, 0xC9A8FF, alfa);
		double r = raioCarga(q, t);
		p.brilho(o, r * 3.2, 0x7A3DFF, alfa * 0.55f);
		Vec3[] b = Pincel.base(o.subtract(p.cam).normalize());
		p.onda(o, b[0], b[1], r, r * 1.35, 0xE6D8FF, alfa, 0);
	}

	private static double raioCarga(float q, float t) {
		return (0.1 + 0.2 * q) * (1 + 0.05 * Math.sin(t * 0.55) + 0.03 * Math.sin(t * 0.83));
	}

	static void nucleoCarga(Pincel p, Entity e, float t, float pt, float a) {
		float q = Math.clamp(t / Magia.ZOLTRAAK.nivelSegurar(2), 0f, 1f);
		Vec3 o = foco(e, pt);
		Vec3[] b = Pincel.base(o.subtract(p.cam).normalize());
		double r = raioCarga(q, t);
		p.disco(o, b[0], b[1], r, NOITE, a, a * 0.95f);
		p.disco(o, b[0], b[1], r * (0.2 + 0.25 * q), BRANCO, a, 0);
	}

	// ------------------------------------------------------------------ Torrente Esmeralda

	/** Feixe contínuo. Abre de um fio, engrossa em nós que correm para a ponta, atrasa nas curvas e, ao acabar, solta-se da mão e se rasga. */
	static final class Torrente extends Efeito {
		private static final int MATA = 0x04150D, VERDE = 0x0E7A46, VIVA = 0x35E892, PALIDA = 0xEAFFF3;
		final int dono;
		int fim = -1;
		private Vec3 rumo, rumoAntes, arrasto, arrastoAntes;
		private double comp = 3, compAntes = 3;
		private boolean bate;

		Torrente(int dono) {
			super(240);
			this.dono = dono;
			Entity e = entidade(dono);
			rumo = rumoAntes = arrasto = arrastoAntes = e == null ? Z : e.getLookAngle();
			if (e != null) Tremor.bater(e.position(), 0.35, 14);
		}

		void acabar() {
			if (fim < 0) fim = idade;
		}

		@Override
		boolean acabou() {
			Entity e = entidade(dono);
			return fim >= 0 && idade > fim + 10 || idade >= vida || e == null || !e.isAlive();
		}

		@Override
		void tick(ClientLevel n) {
			Entity e = entidade(dono);
			if (e == null || fim >= 0) return;
			rumoAntes = rumo;
			arrastoAntes = arrasto;
			compAntes = comp;
			rumo = Arcano.virar(rumo, e.getLookAngle());
			arrasto = Arcano.virar(arrasto, rumo);
			Vec3 o = e.getEyePosition().add(e.getLookAngle().scale(1.3)).add(0, -0.15, 0);
			double max = Arcano.alcance(idade);
			var toque = n.clip(new net.minecraft.world.level.ClipContext(o, o.add(rumo.scale(max)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, e));
			comp = Math.max(0.5, toque.getLocation().distanceTo(o));
			bate = comp < max - 0.1;
			if (bate && idade % 5 == 0) Marcas.por(new Marcas.Gotas(toque.getLocation(), rumo, Marcas.ESMERALDA, 6, 0.95, 16, false), false);
			if (idade % 4 == 0) Tremor.bater(e.position(), 0.07, 10);
		}

		private Vec3 ponto(Vec3 o, Vec3 d, Vec3 d2, double s) {
			// A ponta chega um pouco depois do meio: o feixe entorta quando a mira vira
			return o.add(d.lerp(d2, 0.3 * Math.min(1, s / Arcano.ALCANCE_TORRENTE)).scale(s));
		}

		/** Meia largura a uma distância: boca estreita, corpo cheio e nós que correm para a frente. */
		private double grossura(double s, float t, double abre) {
			double boca = Math.min(1, 0.3 + s / 2.6), no = 0;
			for (int k = 0; k < 3; k++) {
				double x = (t * 1.9 + k * 13.3) % 40 - s;
				no += Math.exp(-x * x * 0.22);
			}
			return (0.19 + 0.08 * Math.min(1, t / 70)) * abre * boca * (1 + 0.42 * no);
		}

		private void corpo(Pincel p, float t, float pt, boolean luz) {
			Entity e = entidade(dono);
			if (e == null) return;
			boolean fp = primeiraPessoa(e);
			Vec3 d = rumoAntes.lerp(rumo, pt), d2 = arrastoAntes.lerp(arrasto, pt);
			Vec3 o = e.getEyePosition(pt).add(e.getViewVector(pt).scale(fp ? 2 : 1.3)).add(0, fp ? -0.4 : -0.15, 0);
			float solta = fim < 0 ? 0 : t - fim, a = fim < 0 ? 1 : some(solta, 4, 10);
			double ate = compAntes + (comp - compAntes) * pt, de = Math.min(ate, solta * solta * 0.55), abre = (t < 2 ? 0.12 : 0.12 + 0.88 * estalo((t - 2) / 2.2)) * (1 - 0.75 * Math.min(1, solta / 9));
			if (ate - de < 0.2) return;
			int n = Math.clamp((int) ((ate - de) * 1.9), 10, 64);
			Vec3[] b = Pincel.base(d);
			Vec3 q0 = null;
			Vec3[] t0 = new Vec3[3];
			double g0 = 0;
			for (int i = 0; i <= n; i++) {
				double s = de + (ate - de) * Math.pow((double) i / n, 1.35), g = grossura(s, t, abre) * (solta > 0 ? Math.min(1, (s - de) / 5 + 0.05) : 1);
				Vec3 q = ponto(o, d, d2, s);
				if (q0 != null) {
					if (luz) {
						p.fita(q0, q, g0 * 1.9, g * 1.9, VIVA, 0.42f * a, 0.42f * a);
						p.fita(q0, q, g0 * 0.9, g * 0.9, VIVA, 0.75f * a, 0.75f * a);
						p.barra(q0, q, g0 * 0.26, g * 0.26, PALIDA, a, a);
					} else {
						p.fita(q0, q, g0 * 2.7, g * 2.7, MATA, 0.8f * a, 0.8f * a);
						p.barra(q0, q, g0 * 1.02, g * 1.02, VERDE, 0.95f * a, 0.95f * a);
					}
				}
				// Três cordas trançadas por fora: duas acesas e uma escura
				for (int k = 0; k < 3; k++) {
					Vec3 z = Pincel.ponto(q, b[0], b[1], g * (1.25 + 0.15 * k), k * Math.TAU / 3 + s * 0.8 - t * 0.55);
					if (q0 != null && (k == 2) != luz && t > 3) {
						double w = 0.035 + 0.05 * g;
						if (luz) p.fita(t0[k], z, w * 1.5, w * 1.5, k == 0 ? 0xA8FFD2 : VIVA, 0.8f * a, 0.8f * a);
						else p.barra(t0[k], z, w * 0.8, w * 0.8, MATA, a, a);
					}
					t0[k] = z;
				}
				q0 = q;
				g0 = g;
			}
			if (luz && fim < 0) boca(p, o, e.getViewVector(pt), t, fp ? 0.45f : 1);
			if (t > 2 && fim < 0) respingo(p, q0, d, t, luz);
		}

		private void boca(Pincel p, Vec3 o, Vec3 olhar, float t, float a) {
			p.circulo(o, olhar, 0.95 * estalo((t + 3) / 5), VIVA, a * 0.9f, t * 0.16, 1, 91);
			p.circulo(o.add(olhar.scale(0.55)), olhar, 0.6 * estalo(t / 5), 0xA8FFD2, a * 0.7f, -t * 0.24, Math.min(1, t / 5), 92);
			fios(p, o, olhar, 1.9, 14, t, 0x8CFFC4, a);
		}

		/** Onde o feixe bate, a mana espirra para trás em pontas curtas e abre ondas desiguais. */
		private void respingo(Pincel p, Vec3 c, Vec3 d, float t, boolean luz) {
			Vec3[] b = Pincel.base(d);
			double forca = bate ? 1 : 0.45;
			for (int i = 0; i < 16; i++) {
				double f = (t * 0.16 + acaso(i, 211)) % 1, g = i * 2.39996 + Math.floor(t * 0.16 + acaso(i, 211)) * 1.7, comp = (0.9 + 1.5 * acaso(i, 212)) * forca;
				Vec3 vai = b[0].scale(Math.cos(g)).add(b[1].scale(Math.sin(g))).subtract(d.scale(0.35 + 0.5 * acaso(i, 213))).normalize();
				Vec3 q0 = c.add(vai.scale(comp * f * 0.75)), q1 = c.add(vai.scale(comp * Math.min(1, f + 0.3)));
				double w = 0.07 * forca * (1 - f);
				if (luz) p.fita(q0, q1, w, 0.004, i % 3 == 0 ? PALIDA : VIVA, (float) (1 - f), (float) (1 - f) * 0.5f);
				else if (i % 2 == 0) p.barra(q0, q1, w * 0.8, 0, MATA, 0.9f, 0.9f);
			}
			if (!luz) return;
			if (bate) for (int k = 0; k < 2; k++) {
				double f = (t * 0.09 + k * 0.5) % 1;
				p.onda(c.subtract(d.scale(0.1)), b[0], b[1], f * 2.1, f * 2.1 + 0.3 * (1 - f) + 0.04, VIVA, (float) (1 - f) * 0.8f, 0);
			}
			p.brilho(c, 1.5 * forca, VIVA, 0.4f);
			p.brilho(c, 0.4 * forca, PALIDA, 0.9f);
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			corpo(p, t, pt, false);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			corpo(p, t, pt, true);
		}
	}

	// ------------------------------------------------------------------ Estrelas Caçadoras

	private static final int OURO = 0xFFC46B, MARFIM = 0xFFF3D6, ANIL = 0x0E1540, CEU = 0x8FA4FF;

	/** Estrela de quatro pontas, cada ponta com um lado claro e um escuro, com contorno anil. */
	private static void astro(Pincel p, Vec3 c, double raio, double giro, float a) {
		Vec3 n = c.subtract(p.cam);
		if (raio < 0.01 || a <= 0.01f || n.lengthSqr() < 1.0e-6) return;
		Vec3[] b = Pincel.base(n.normalize());
		for (int camada = 0; camada < 2; camada++) {
			double r = camada == 0 ? raio * 1.28 : raio;
			int clara = Pincel.cor(camada == 0 ? ANIL : MARFIM, a), escura = Pincel.cor(camada == 0 ? ANIL : 0xF09A30, a);
			for (int k = 0; k < 4; k++) {
				double g = giro + k * Math.TAU / 4, longo = r * (k % 2 == 0 ? 1 : 0.72), cintura = r * (camada == 0 ? 0.3 : 0.22);
				Vec3 bico = Pincel.ponto(c, b[0], b[1], longo, g), e = Pincel.ponto(c, b[0], b[1], cintura, g - Math.TAU / 8), f = Pincel.ponto(c, b[0], b[1], cintura, g + Math.TAU / 8);
				p.quad(c, clara, e, clara, bico, clara, bico, clara);
				p.quad(c, escura, bico, escura, f, escura, f, escura);
			}
		}
	}

	/** As estrelas acendem uma a uma em volta da cabeça, ligadas por linhas finas, e saem na mesma ordem. */
	static final class Constelacao extends Efeito {
		final int dono, n;

		Constelacao(int dono, int n) {
			super(Magia.ESTRELAS.preparo + 2 * n + 4);
			this.dono = dono;
			this.n = n;
		}

		private float nasce(int i) {
			return 1 + i * 11f / n;
		}

		private float parte(int i) {
			return Magia.ESTRELAS.preparo + 2 * i;
		}

		private Vec3 lugar(Entity e, int i, float t, float pt) {
			return Arcano.estrela(e.getPosition(pt), e.getViewYRot(pt), i, n).add(0, 0.05 * Math.sin(t * 0.22 + i * 1.9), 0);
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			Entity e = entidade(dono);
			if (e == null || primeiraPessoa(e)) return;
			// Um pedaço de noite atrás dele: é no escuro que as estrelas aparecem
			float a = Pincel.suave(t / 9) * some(t, parte(0), parte(n));
			Vec3 f = e.getViewVector(pt).multiply(1, 0, 1).normalize();
			p.brilho(e.getPosition(pt).add(f.scale(-0.9)).add(0, 2.1, 0), 2.7, ANIL, 0.28f * a);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			Entity e = entidade(dono);
			if (e == null) return;
			for (int i = 0; i < n; i++) {
				if (t < nasce(i) || t > parte(i)) continue;
				Vec3 o = lugar(e, i, t, pt);
				float s = t - nasce(i);
				p.brilho(o, 0.55, OURO, 0.35f + 0.5f * some(s, 0, 5));
				if (i == 0 || t > parte(i - 1)) continue;
				Vec3 antes = lugar(e, i - 1, t, pt);
				p.fita(antes, antes.lerp(o, Pincel.suave(s / 4)), 0.022, 0.022, CEU, 0.85f, 0.85f);
			}
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			Entity e = entidade(dono);
			if (e == null) return;
			for (int i = 0; i < n; i++) {
				if (t < nasce(i) || t > parte(i)) continue;
				astro(p, lugar(e, i, t, pt), (0.26 + 0.05 * (i % 3)) * estalo((t - nasce(i)) / 3), 0.25 + 0.06 * Math.sin(t * 0.2 + i), 1);
			}
		}
	}

	/** Uma estrela em voo: abre para o lado e só então caça. O rastro afina atrás dela, ouro por cima e anil por baixo. */
	static final class Estrela extends Efeito {
		final int alvo, dura, i, serie;
		final Vec3 a;
		private Vec3 b, bAntes;
		boolean bateu;

		Estrela(int alvo, Vec3 a, Vec3 b, int extra) {
			super((extra & 255) + 6);
			this.alvo = alvo;
			this.a = a;
			this.b = this.bAntes = b;
			this.dura = extra & 255;
			this.i = extra >> 8 & 15;
			this.serie = extra >> 12 & 0xFFFF;
		}

		@Override
		boolean acabou() {
			return bateu || idade >= vida;
		}

		@Override
		void tick(ClientLevel n) {
			bAntes = b;
			Entity e = alvo < 0 ? null : entidade(alvo);
			if (e != null) b = e.getBoundingBox().getCenter();
		}

		private Vec3 onde(float t, float pt) {
			return Arcano.voo(a, bAntes.lerp(b, pt), i, t / dura);
		}

		private void rastro(Pincel p, float t, float pt, boolean luz) {
			float fica = some(t, dura, dura + 6);
			Vec3 antes = onde(t, pt);
			int n = 11;
			for (int k = 1; k <= n; k++) {
				float s = t - k * 0.75f;
				if (s < 0) break;
				Vec3 q = onde(s, pt);
				double w0 = 1 - (k - 1.0) / n, w1 = 1 - (double) k / n;
				if (luz) {
					p.fita(antes, q, 0.15 * w0, 0.15 * w1, OURO, (float) w0 * 0.8f * fica, (float) w1 * 0.8f * fica);
					if (k < 5) p.barra(antes, q, 0.03 * w0, 0.03 * w1, MARFIM, fica, fica);
				} else p.fita(antes, q, 0.3 * w0, 0.3 * w1, ANIL, 0.8f * (float) w0 * fica, 0.8f * (float) w1 * fica);
				antes = q;
			}
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			rastro(p, t, pt, false);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			rastro(p, t, pt, true);
			if (t < dura + 1) p.brilho(onde(t, pt), 0.6, OURO, 0.6f);
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			if (t < dura + 1) astro(p, onde(t, pt), 0.3, t * 0.32 + i, 1);
		}
	}

	/** O acerto: a estrela cresce de uma vez, e as quatro pontas viram riscos que somem. */
	static final class Acerto extends Efeito {
		final Vec3 c;

		Acerto(Vec3 c) {
			super(13);
			this.c = c;
			Tremor.bater(c, 0.16, 12);
			Marcas.por(new Marcas.Ceu(c), false);
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			p.brilho(c, 1.3, ANIL, 0.7f * some(t, 1, 9));
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			Vec3[] b = Pincel.base(c.subtract(p.cam).normalize());
			double r = Pincel.suave(t / 9) * 1.5;
			p.onda(c, b[0], b[1], r, r + 0.16, OURO, some(t, 1, 11), 0);
			p.brilho(c, 0.9, OURO, 0.7f * some(t, 0, 5));
			for (int i = 0; i < 9; i++) {
				double g = i * 2.39996 + c.x, sai = Pincel.suave(t / 10) * (0.7 + 0.9 * acaso(i, 221));
				Vec3 vai = new Vec3(Math.cos(g), 0.9 * acaso(i, 222), Math.sin(g)).normalize(), q = c.add(vai.scale(sai)).add(0, -0.006 * t * t, 0);
				p.fita(q.subtract(vai.scale(0.3)), q, 0.004, 0.035, i % 2 == 0 ? MARFIM : CEU, 0, some(t, 3, 13));
			}
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			if (t < 6) astro(p, c, 0.95 * Pincel.suave((t + 1) / 2) * some(t, 2, 6), 0.3, 1);
		}
	}

	// ------------------------------------------------------------------ gelo

	private static final int FUNDO = 0x123F78, GELO = 0x58B4EA, NEVE = 0xF0FBFF;
	private static final Vec3 SOL = new Vec3(0.42, 0.78, 0.46);

	/** Um cristal opaco de cinco faces, com cintura perto do topo e ponta torta. Cada face tem um tom só; as quinas são claras. */
	private static void cristal(Pincel p, Vec3 pe, Vec3 eixo, double alto, double larg, int s, double quente) {
		if (alto < 0.02 || larg < 0.004) return;
		Vec3[] b = Pincel.base(eixo);
		Vec3 topo = pe.add(eixo.scale(alto)).add(b[0].scale((acaso(s, 231) - 0.5) * larg * 0.9)), meio = pe.add(eixo.scale(alto * (0.58 + 0.14 * acaso(s, 232))));
		Vec3[] q = new Vec3[5], r = new Vec3[5];
		for (int k = 0; k < 5; k++) {
			double g = k * Math.TAU / 5 + acaso(s, 233) * 6, l = larg * (0.78 + 0.44 * acaso(s * 5 + k, 234));
			q[k] = Pincel.ponto(pe, b[0], b[1], l * 0.72, g);
			r[k] = Pincel.ponto(meio, b[0], b[1], l, g);
		}
		for (int k = 0; k < 5; k++) {
			int m = (k + 1) % 5;
			for (int v = 0; v < 2; v++) {
				Vec3 a0 = v == 0 ? q[k] : r[k], a1 = v == 0 ? q[m] : r[m], a2 = v == 0 ? r[m] : topo, a3 = v == 0 ? r[k] : topo, c = a0.add(a1).add(a2).scale(1 / 3.0);
				Vec3 n = a1.subtract(a0).cross(a3.subtract(a0));
				if (n.lengthSqr() < 1.0e-12) continue;
				n = n.normalize();
				if (n.dot(c.subtract(pe.lerp(topo, 0.5))) < 0) n = n.scale(-1);
				if (n.dot(p.cam.subtract(c)) <= 0) continue;
				float luz = (float) Math.clamp(0.42 + 0.58 * n.dot(SOL), 0, 1);
				int cor = luz < 0.5f ? Pincel.misturar(FUNDO, GELO, luz * 2) : Pincel.misturar(GELO, NEVE, luz * 2 - 1);
				cor = Pincel.misturar(cor, BRANCO, (float) quente);
				int baixo = Pincel.cor(v == 0 ? Pincel.misturar(cor, FUNDO, 0.45f) : cor, 1), cima = Pincel.cor(cor, 1);
				p.quad(a0, baixo, a1, baixo, a2, cima, a3, cima);
				p.barra(a0, a3, 0.006 + larg * 0.03, v == 0 ? 0.006 + larg * 0.03 : 0.001, NEVE, 1, 1);
			}
		}
	}

	/** Lascas de gelo que saltam, giram e encolhem. */
	private static void cacos(Pincel p, Vec3 c, double raio, int quantos, float s, float dura, int semente, double esc) {
		if (s < 0 || s > dura) return;
		for (int i = 0; i < quantos; i++) {
			int e = i + semente % 83;
			double f = s / dura, g = i * 2.39996 + semente, sai = raio * (0.3 + 0.7 * acaso(e, 241)) * Pincel.suave(s / (dura * 0.6f)), alto = raio * (0.5 + 0.9 * acaso(e, 242)), tam = esc * (0.1 + 0.16 * acaso(e, 243)) * (1 - Pincel.suave((s - dura * 0.55f) / (dura * 0.45f)));
			Vec3 o = c.add(Math.cos(g) * sai, alto * 4 * f * (1 - f) - raio * 0.5 * f, Math.sin(g) * sai);
			tam *= Math.clamp((p.cam.distanceTo(o) - 1) / 3, 0, 1);
			double y = g + s * 0.2, x = acaso(e, 244) * 2 - 1 + s * 0.12;
			Vec3 eixo = new Vec3(Math.cos(y) * Math.cos(x), Math.sin(x), Math.sin(y) * Math.cos(x)).normalize();
			cristal(p, o.subtract(eixo.scale(tam)), eixo, tam * 2.1, tam * 0.5, e, 0);
		}
	}

	/** Tamanho de um cristal no tempo: brota, para, e só depois cresce até o fim. */
	private static double brota(float s) {
		return s <= 0 ? 0 : 0.42 * estalo(s / 1.8) + 0.58 * estalo((s - 5) / 2.4);
	}

	/** A frente de gelo. Os cristais são baixos perto de quem conjura e viram uma crista alta na ponta. */
	static final class Geada extends Efeito {
		private static final int N = 104, CACO = 52;
		final Vec3 o, d;
		private final Vec3[] pe = new Vec3[N], eixo = new Vec3[N], placa = new Vec3[CACO];
		private final double[] alto = new double[N], larg = new double[N];
		private final float[] quando = new float[N];

		Geada(Vec3 o, Vec3 d) {
			super(104);
			this.o = o;
			this.d = d;
			Tremor.bater(o, 0.4, 14);
		}

		private Vec3 girado(double g) {
			return new Vec3(d.x * Math.cos(g) - d.z * Math.sin(g), 0, d.x * Math.sin(g) + d.z * Math.cos(g));
		}

		@Override
		void tick(ClientLevel n) {
			if (idade == 0) {
				for (int i = 0; i < N; i++) {
					double f = (i + 0.5) / N, r = 1.7 + (Arcano.GEADA_ALCANCE - 1.7) * Math.pow(f, 0.72), lado = (acaso(i, 251) + acaso(i, 252) - 1) * Arcano.GEADA_ABERTURA;
					Vec3 v = girado(lado), q = o.add(v.scale(r));
					double y = Cortes.chao(n, q.x, q.y + 0.5, q.z, 4), centro = 1 - Math.abs(lado) / Arcano.GEADA_ABERTURA;
					if (Double.isNaN(y)) continue;
					pe[i] = new Vec3(q.x, y - 0.06, q.z);
					alto[i] = (0.3 + 0.5 * acaso(i, 253)) * (0.7 + 0.5 * f) + 2.7 * centro * centro * f * f * acaso(i, 254);
					larg[i] = 0.09 + alto[i] * (0.13 + 0.05 * acaso(i, 255));
					eixo[i] = CIMA.add(v.scale(0.25 + 0.5 * acaso(i, 256))).add(-d.z * lado * 1.3, 0, d.x * lado * 1.3).normalize();
					quando[i] = (float) ((r - 1) / Arcano.GEADA_PASSO);
				}
				for (int i = 0; i < CACO; i++) {
					double r = 1.2 + (Arcano.GEADA_ALCANCE - 1.5) * Math.sqrt((i + 0.5) / CACO);
					Vec3 q = o.add(girado((acaso(i, 257) * 2 - 1) * Arcano.GEADA_ABERTURA).scale(r));
					double y = Cortes.chao(n, q.x, q.y + 0.5, q.z, 4);
					if (!Double.isNaN(y)) placa[i] = new Vec3(q.x, y + 0.025 + i * 0.0006, q.z);
				}
			}
			if (idade == (int) ((Arcano.GEADA_ALCANCE - 1) / Arcano.GEADA_PASSO)) Tremor.bater(o.add(d.scale(Arcano.GEADA_ALCANCE)), 0.35, 24);
		}

		/** O chão embranquece em manchas de borda quebrada, um pouco antes de os cristais brotarem. */
		@Override
		void sombra(Pincel p, float t, float pt) {
			for (int i = 0; i < CACO; i++) {
				if (placa[i] == null) continue;
				double longe = placa[i].distanceTo(o);
				float q = Pincel.suave((t - (float) ((longe - 1.8) / Arcano.GEADA_PASSO)) / 7) * some(t, 76 + (float) longe, 86 + (float) longe);
				if (q <= 0) continue;
				double r = (0.5 + 0.04 * longe) * (0.6 + 0.8 * acaso(i, 258)) * q;
				int meio = Pincel.cor(0xE2F5FF, 0.66f), borda = Pincel.cor(0x8CC8EE, 0.3f);
				Vec3 antes = Pincel.ponto(placa[i], X, Z, r * (0.45 + 0.9 * acaso(i * 9, 259)), 0);
				for (int k = 1; k <= 9; k++) {
					Vec3 z = Pincel.ponto(placa[i], X, Z, r * (0.45 + 0.9 * acaso(i * 9 + k % 9, 259)), k * Math.TAU / 9);
					p.quad(placa[i], meio, antes, borda, z, borda, z, borda);
					antes = z;
				}
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			// A borda que avança: riscos finos e frios correndo rente ao chão
			double frente = 1 + t * Arcano.GEADA_PASSO;
			float a = some((float) frente, (float) Arcano.GEADA_ALCANCE - 1, (float) Arcano.GEADA_ALCANCE + 5);
			if (a <= 0) return;
			for (int i = 0; i < 26; i++) {
				Vec3 v = girado((acaso(i, 261) * 2 - 1) * Arcano.GEADA_ABERTURA);
				double r = frente + 1.4 * (acaso(i, 262) - 0.4), y = 0.08 + 0.7 * acaso(i, 263) * acaso(i, 264);
				Vec3 q = o.add(v.scale(r)).add(0, y, 0);
				p.fita(q.subtract(v.scale(1 + 1.6 * acaso(i, 265))), q, 0.004, 0.045, i % 3 == 0 ? BRANCO : 0x8CD8FF, 0, a * 0.9f);
			}
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			for (int i = N - 1; i >= 0; i--) {
				if (pe[i] == null) continue;
				float s = t - quando[i], sai = t - 78 - (float) acaso(i, 266) * 10;
				double g = brota(s) * (1 - Pincel.suave(sai / 9));
				// Um clarão curto em cada crescida
				double quente = 0.75 * (some(s, 0, 3) + (s > 5 ? some(s, 5, 9) : 0));
				if (g > 0.01) cristal(p, pe[i], eixo[i], alto[i] * g, larg[i] * (0.5 + 0.5 * g), i, Math.min(0.8, quente));
				if (sai > 0 && i % 4 == 0) cacos(p, pe[i].add(0, 0.3, 0), 0.7, 3, sai, 13, i * 7, 0.7);
			}
			// Na ponta, o gelo que não tinha mais para onde ir salta
			float s = t - (float) ((Arcano.GEADA_ALCANCE - 1) / Arcano.GEADA_PASSO) - 4;
			cacos(p, o.add(d.scale(Arcano.GEADA_ALCANCE - 1.5)).add(0, 0.6, 0), 2.6, 16, s, 24, 5, 1.1);
		}
	}

	/** Alguém cristalizando: o gelo sobe dos pés à cabeça em três crescidas e prende o corpo numa moita de cristais. */
	static final class Preso extends Efeito {
		final int alvo, fim;
		final double larg, alto;
		private final int n;
		private Vec3 ultimo;

		Preso(int alvo, Vec3 onde, double larg, double alto, int fim) {
			super(fim + 10);
			this.alvo = alvo;
			this.fim = fim;
			this.larg = larg;
			this.alto = alto;
			this.ultimo = onde;
			this.n = Math.clamp((int) (10 + alto * 11 * Math.max(0.7, larg)), 14, 46);
		}

		private Vec3 pes(float pt) {
			Entity e = entidade(alvo);
			if (e != null) ultimo = e.getPosition(pt);
			return ultimo;
		}

		/** Altura que o gelo já tomou, de 0 a 1, aos saltos. */
		private double sobe(float t) {
			return 0.34 * estalo(t / 4) + 0.33 * estalo((t - Arcano.GELO_MEIO) / 4) + 0.36 * estalo((t - Arcano.GELO_CHEIO) / 3);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			Vec3 o = pes(pt);
			for (int k = 0; k < 3; k++) {
				float s = t - (k == 0 ? 0 : k == 1 ? Arcano.GELO_MEIO : Arcano.GELO_CHEIO);
				if (s < 0 || s > 9) continue;
				double r = larg * 0.7 + Pincel.suave(s / 8) * (0.5 + 0.4 * k);
				p.onda(o.add(0, alto * (0.05 + 0.3 * k), 0), X, Z, r, r + 0.14, 0xBFEBFF, some(s, 1, 9), 0);
			}
			// Antes de quebrar, as quinas acendem
			float q = Pincel.suave((t - fim + 12) / 10) * some(t, fim, fim + 2);
			if (q > 0) p.brilho(o.add(0, alto * 0.5, 0), alto * 0.9, 0x8CD8FF, 0.5f * q);
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			Vec3 o = pes(pt);
			double nivel = sobe(t), acaba = 1 - Pincel.suave((t - fim) / 8), tenso = 0.5 * Pincel.suave((t - fim + 12) / 12);
			for (int i = 0; i < n; i++) {
				double h = (i + 0.5) / n, g = i * 2.39996 + 0.4, cresce = Math.clamp((nivel - h * 0.92) * 5, 0, 1);
				if (cresce <= 0) continue;
				Vec3 fora = new Vec3(Math.cos(g), 0, Math.sin(g));
				double cheio = t > Arcano.GELO_CHEIO ? 0.35 * estalo((t - Arcano.GELO_CHEIO) / 3) : 0, tam = (0.3 + 0.3 * acaso(i, 271) + (i % 5 == 0 ? 0.35 : 0)) * (0.55 + 0.25 * alto) * (0.75 + cheio) * cresce * acaba;
				Vec3 eixo = fora.scale(0.75 - 0.4 * h).add(0, 0.55 + 0.7 * h, 0).normalize();
				cristal(p, o.add(fora.scale(larg * (0.42 - 0.12 * h))).add(0, h * alto * 0.96 - 0.12, 0), eixo, tam, tam * 0.27, i + alvo * 3, Math.min(0.85, tenso + 0.5 * some(t - Arcano.GELO_CHEIO, 0, 4) * (t > Arcano.GELO_CHEIO ? 1 : 0)));
			}
		}
	}

	/** O gelo estoura: cacos para todo lado, um risco claro atravessando e uma onda no chão. */
	static final class Estilha extends Efeito {
		final Vec3 c;
		final double larg, alto;

		Estilha(Vec3 c, double larg, double alto) {
			super(30);
			this.c = c;
			this.larg = larg;
			this.alto = alto;
			Tremor.bater(c, 0.45, 16);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			double r = Pincel.suave(t / 10) * (1.4 + larg);
			p.onda(c.add(0, 0.08 - alto / 2, 0), X, Z, r, r + 0.35, 0x8CD8FF, some(t, 2, 12), 0);
			p.brilho(c, alto * 0.9, 0x9FE4FF, 0.8f * some(t, 0, 5));
			for (int i = 0; i < 12; i++) {
				double g = i * 2.39996, sai = Pincel.suave((t + 1) / 6) * (1 + 1.2 * acaso(i, 281));
				Vec3 vai = new Vec3(Math.cos(g), acaso(i, 282) * 1.4 - 0.4, Math.sin(g)).normalize();
				p.fita(c.add(vai.scale(sai * 0.5)), c.add(vai.scale(sai)), 0.05, 0.004, i % 2 == 0 ? BRANCO : 0x8CD8FF, some(t, 1, 7), 0);
			}
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			cacos(p, c, 1.1 + larg, Math.clamp((int) (14 + 8 * alto), 16, 40), t, 29, 11, 1.3);
		}
	}
}
