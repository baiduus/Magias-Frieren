package br.magias.frieren.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * O que cada poder faz com o mundo. Todos seguem o mesmo raciocínio, que nasceu na Geada Crescente, mas nenhum usa a matéria do outro:
 * 1. é feito de alguma coisa reconhecível (raiz de raio, rocha derretida, grama, líquido, terra, selo queimado, flocos);
 * 2. essa coisa se move do jeito dela; 3. cresce em etapas, com uma parada no meio; 4. encosta no chão de verdade;
 * 5. e acaba do jeito dela, nunca só ficando transparente. Cristal é só do gelo.
 */
final class Marcas {
	private static final Vec3 CIMA = new Vec3(0, 1, 0), X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);

	/** Miolo aceso, corpo quente, queimado. */
	static final int[] RAIO = {0xFFFBE0, 0xFFC93D, 0x2E1C06}, NEGRO = {0xFFD8D0, 0xFF1C30, 0x140004};
	/** Casca, brasa, miolo. */
	static final int[] LAVA = {0x24120E, 0xFF5A14, 0xFFE08A}, INFERNO = {0x1A0A08, 0xF23A08, 0xFFC860}, COROA = {0x1C1020, 0xFF8A2A, 0xFFF0C0};
	/** Escuro, corpo, reflexo. */
	static final int[] ESMERALDA = {0x0B5A36, 0x2FD486, 0xE8FFF2}, AGUA = {0x1746B0, 0x58A8F4, 0xFFFFFF}, SANGUE = {0x4A0008, 0xA80A20, 0xFF9AA0}, BREU = {0x05030A, 0x141026, 0x5A78D8};
	/** Terra funda, terra clara, luz do golpe. */
	static final int[] TERRA = {0x2A1C12, 0x9A7650, 0x5CA8FF}, TERRA_RUBRA = {0x2A1410, 0x96694A, 0xFF3A20}, TERRA_LUA = {0x22222E, 0xA8A4A8, 0xC8D6FF};

	private static int escuro(int cor, float claro) {
		return Pincel.misturar(0, cor, claro);
	}

	private Marcas() {
	}

	private static double acaso(int i, int s) {
		return Naiara.acaso(i, s);
	}

	/** Nasce até 45%, para por um instante e só então vai até o fim. */
	static double etapas(double t, double dura) {
		double a = dura * 0.3, b = dura * 0.5;
		return 0.45 * Pincel.suave((float) (t / a)) + 0.55 * Pincel.suave((float) ((t - b) / (dura - b)));
	}

	/** Com muita coisa na tela, as marcas pequenas deixam de nascer. */
	static void por(Efeito e, boolean grande) {
		int q = Visual.quantos();
		if (q < 36 || grande && q < 64) Visual.somar(e);
	}

	private static double chao(ClientLevel n, double x, double y, double z, int fundo) {
		return Cortes.chao(n, x, y + 0.6, z, fundo);
	}

	/** Um caco de terra ou pedra: dois bicos desiguais e cintura torta, com um tom por face. */
	private static void rocha(Pincel p, Vec3 o, double tam, double giro, int e, int escura, int clara) {
		if (tam < 0.01) return;
		double b = acaso(e, 401) * 3 + giro * 0.6, y = acaso(e, 402) * 6 + giro;
		Vec3 m = new Vec3(Math.cos(y) * Math.cos(b), Math.sin(b), Math.sin(y) * Math.cos(b)).normalize();
		Vec3[] l = Pincel.base(m);
		Vec3 topo = o.add(m.scale(tam * (0.7 + 0.4 * acaso(e, 403)))), pe = o.subtract(m.scale(tam * (0.6 + 0.4 * acaso(e, 404))));
		for (int j = 0; j < 6; j++) {
			Vec3 q0 = Pincel.ponto(o, l[0], l[1], tam * (0.75 + 0.5 * acaso(e * 6 + j, 405)), j * Math.TAU / 6), q1 = Pincel.ponto(o, l[0], l[1], tam * (0.75 + 0.5 * acaso(e * 6 + (j + 1) % 6, 405)), (j + 1) * Math.TAU / 6);
			for (int v = 0; v < 2; v++) {
				Vec3 bico = v == 0 ? topo : pe, n = q1.subtract(q0).cross(bico.subtract(q0)), meio = q0.add(q1).add(bico).scale(1 / 3.0);
				if (n.lengthSqr() < 1.0e-12) continue;
				n = n.normalize();
				if (n.dot(meio.subtract(o)) < 0) n = n.scale(-1);
				if (n.dot(p.cam.subtract(meio)) <= 0) continue;
				int c = Pincel.cor(Pincel.misturar(escura, clara, (float) Math.clamp(0.35 + 0.6 * n.y + 0.2 * n.x, 0, 1)), 1);
				p.quad(q0, c, q1, c, bico, c, bico, c);
			}
		}
	}

	// ------------------------------------------------------------------ raiz de raio

	/** A marca de um raio no chão: ramos finos que se dividem até cobrir a área. Acendem, esfriam, soltam faíscas entre as pontas e se apagam de fora para dentro. */
	static final class Raiz extends Efeito {
		private static final int N = 130;
		final Vec3 c;
		final double raio;
		/** Miolo aceso, corpo quente, queimado. */
		final int[] cor;
		final int fica;
		private final Vec3[] no = new Vec3[N];
		private final int[] pai = new int[N], filhos = new int[N];
		private final double[] longe = new double[N];
		private double fim = 1;

		Raiz(Vec3 c, double raio, int[] cor, int fica) {
			super(fica + 26);
			this.c = c;
			this.raio = raio;
			this.cor = cor;
			this.fica = fica;
		}

		@Override
		void tick(ClientLevel n) {
			if (idade != 1) return;
			double solo = chao(n, c.x, c.y, c.z, 3);
			if (Double.isNaN(solo)) return;
			int s = (int) (Math.abs(c.x * 5 + c.z * 9) * 10) % 400;
			for (int i = 0; i < N; i++) {
				double r = raio * Math.pow((i + 0.5) / N, 0.6) * (0.85 + 0.3 * acaso(i + s, 411)), g = i * 2.39996 + 0.9 * acaso(i + s, 412), x = c.x + Math.cos(g) * r, z = c.z + Math.sin(g) * r;
				double y = chao(n, x, solo, z, 2);
				if (Double.isNaN(y)) continue;
				no[i] = new Vec3(x, y + 0.05, z);
				pai[i] = -1;
				// Liga no vizinho mais perto que já existe: daí nasce a ramificação, sem braços saindo todos do meio
				double melhor = 1.0e9;
				for (int k = 0; k < i; k++) {
					if (no[k] == null) continue;
					double d = no[k].distanceTo(no[i]) + longe[k] * 0.12;
					if (d < melhor) {
						melhor = d;
						pai[i] = k;
					}
				}
				if (pai[i] >= 0) longe[i] = longe[pai[i]] + no[pai[i]].distanceTo(no[i]);
				fim = Math.max(fim, longe[i]);
			}
			for (int i = N - 1; i > 0; i--) if (no[i] != null && pai[i] >= 0) filhos[pai[i]] += filhos[i] + 1;
		}

		private void ramos(Pincel p, float t, boolean luz) {
			double ate = etapas(t - 1, 11) * fim * 1.02, recolhe = fim * (1 - 1.05 * Pincel.suave((t - fica) / 22));
			for (int i = 1; i < N; i++) {
				if (no[i] == null || pai[i] < 0) continue;
				double de = longe[pai[i]];
				if (ate <= de || de >= recolhe) continue;
				Vec3 a = no[pai[i]], b = no[i], l;
				double f = Math.min(1, (ate - de) / Math.max(0.01, longe[i] - de));
				b = a.lerp(b, f);
				l = b.subtract(a).cross(CIMA);
				if (l.lengthSqr() < 1.0e-9) continue;
				l = l.normalize();
				double w = (0.01 + 0.0055 * Math.sqrt(filhos[i] + 1)) * Math.min(1.6, 0.6 + raio * 0.14);
				// O calor anda com a frente e esfria atrás dela
				float calor = (float) Math.clamp(1.25 - (t - 1 - 11 * de / fim) / 20, 0, 1);
				if (luz) {
					if (calor > 0.02f) fita(p, a, b, l, w * 7, cor[1], 0.5f * calor);
					continue;
				}
				faixa(p, a, b, l, w * 2.6, 0, cor[2], 1);
				faixa(p, a, b, l, w, 0.004, calor > 0.55f ? Pincel.misturar(cor[1], cor[0], (calor - 0.55f) / 0.45f) : Pincel.misturar(cor[2], cor[1], calor / 0.55f), 1);
			}
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			ramos(p, t, false);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			ramos(p, t, true);
			// Cargas que sobraram pulam de uma ponta a outra
			int passo = (int) (t / 3);
			for (int k = 0; k < 3; k++) {
				int i = (int) (acaso(passo * 3 + k, 413) * N), j = (int) (acaso(passo * 3 + k, 414) * N);
				if (t < 8 || t > fica || no[i] == null || no[j] == null || no[i].distanceTo(no[j]) > raio * 0.9) continue;
				Vec3 antes = no[i];
				for (int m = 1; m <= 5; m++) {
					double f = m / 5.0;
					Vec3 q = no[i].lerp(no[j], f).add((acaso(passo * 9 + m, 415) - 0.5) * 0.3, Math.sin(f * Math.PI) * (0.35 + 0.4 * acaso(passo + k, 416)) + (m < 5 ? acaso(passo * 9 + m, 417) * 0.12 : 0), (acaso(passo * 9 + m, 418) - 0.5) * 0.3);
					p.fita(antes, q, 0.05, 0.05, cor[1], 0.7f, 0.7f);
					p.barra(antes, q, 0.011, 0.011, cor[0], 1, 1);
					antes = q;
				}
			}
		}
	}

	private static void faixa(Pincel p, Vec3 a, Vec3 b, Vec3 l, double w, double sobe, int cor, float alfa) {
		int c = Pincel.cor(cor, alfa);
		Vec3 m = l.scale(w), h = new Vec3(0, sobe, 0);
		p.quad(a.subtract(m).add(h), c, b.subtract(m).add(h), c, b.add(m).add(h), c, a.add(m).add(h), c);
	}

	private static void fita(Pincel p, Vec3 a, Vec3 b, Vec3 l, double w, int cor, float alfa) {
		int c = Pincel.cor(cor, alfa), z = Pincel.cor(cor, 0);
		for (int s = -1; s <= 1; s += 2) p.quad(a, c, b, c, b.add(l.scale(w * s)), z, a.add(l.scale(w * s)), z);
	}

	// ------------------------------------------------------------------ rocha derretida

	/** O chão derrete: a poça avança em duas golfadas, borbulha, cria casca da borda para o meio e racha, com o fogo aparecendo nas frestas. */
	static final class Poca extends Efeito {
		private static final int G = 36, A = 5, PLACAS = 34;
		final Vec3 c;
		final double raio;
		/** Casca, brasa, miolo. */
		final int[] cor;
		final float cresce;
		final int fica;
		private final double[][] alto = new double[A + 1][G];
		private final Vec3[] placa = new Vec3[PLACAS];
		private double solo = Double.NaN;

		Poca(Vec3 c, double raio, int[] cor, float cresce, int fica) {
			super((int) cresce + fica + 30);
			this.c = c;
			this.raio = raio;
			this.cor = cor;
			this.cresce = cresce;
			this.fica = fica;
		}

		private double borda(int g) {
			double a = g * Math.TAU / G, s = (c.x + c.z) % 5;
			return raio * (0.78 + 0.13 * Math.sin(a * 2 + s) + 0.09 * Math.sin(a * 5 - s * 2) + 0.05 * Math.sin(a * 9 + s * 3));
		}

		@Override
		void tick(ClientLevel n) {
			if (idade != 2) return;
			solo = chao(n, c.x, c.y, c.z, 6);
			if (Double.isNaN(solo)) return;
			for (int r = 0; r <= A; r++) for (int g = 0; g < G; g++) {
				double d = borda(g) * r / A, a = g * Math.TAU / G, y = chao(n, c.x + Math.cos(a) * d, solo, c.z + Math.sin(a) * d, 4);
				alto[r][g] = (Double.isNaN(y) ? solo : y) + 0.045;
			}
			for (int i = 0; i < PLACAS; i++) {
				double a = i * 2.39996, d = raio * 0.8 * Math.sqrt((i + 0.5) / PLACAS), x = c.x + Math.cos(a) * d, z = c.z + Math.sin(a) * d, y = chao(n, x, solo, z, 4);
				if (!Double.isNaN(y)) placa[i] = new Vec3(x, y + 0.06, z);
			}
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			if (Double.isNaN(solo)) return;
			double q = etapas(t - 2, cresce), seca = Pincel.suave((t - cresce - fica) / 26);
			float frio = (float) Math.clamp((t - cresce * 0.6) / (fica + cresce * 0.4), 0, 1);
			for (int r = 0; r < A; r++) for (int g = 0; g < G; g++) {
				int h = (g + 1) % G;
				Vec3 a0 = em(r, g, q), a1 = em(r, h, q), b0 = em(r + 1, g, q), b1 = em(r + 1, h, q);
				p.quad(a0, tom(r, frio, seca), a1, tom(r, frio, seca), b1, tom(r + 1, frio, seca), b0, tom(r + 1, frio, seca));
			}
			// A casca fecha de fora para dentro e nunca encosta uma placa na outra: o que brilha é a fresta
			double passo = raio * 0.8 / Math.sqrt(PLACAS) * 1.02;
			for (int i = 0; i < PLACAS; i++) {
				if (placa[i] == null) continue;
				double longe = Math.sqrt((i + 0.5) / PLACAS), nasce = Math.clamp((frio * 1.5 - (1 - longe) * 0.75 - 0.1) * 3, 0, 1);
				if (nasce <= 0 || q < longe * 0.9) continue;
				double r = passo * (0.72 + 0.28 * nasce) * nasce * (1 - seca * (0.4 + 0.6 * longe));
				if (r < 0.02) continue;
				Vec3 o = placa[i].add(0, 0.02 * Math.sin(t * 0.12 + i * 1.7) * (1 - frio) - seca * 0.05, 0);
				int meio = Pincel.cor(Pincel.misturar(cor[0], cor[1], 0.16f * (1 - frio)), 1), canto = Pincel.cor(Pincel.misturar(cor[0], cor[1], 0.55f * (1 - frio)), 1);
				Vec3 antes = null;
				for (int k = 0; k <= 7; k++) {
					double g = k % 7 * Math.TAU / 7 + i;
					Vec3 z = Pincel.ponto(o, X, Z, r * (0.78 + 0.5 * acaso(i * 7 + k % 7, 421)), g);
					if (antes != null) p.quad(o, meio, antes, canto, z, canto, z, canto);
					antes = z;
				}
			}
		}

		private Vec3 em(int r, int g, double q) {
			double a = g * Math.TAU / G, d = borda(g) * r / A * q;
			return new Vec3(c.x + Math.cos(a) * d, alto[r][g], c.z + Math.sin(a) * d);
		}

		private int tom(int r, float frio, double seca) {
			float f = (float) r / A, quente = Math.clamp(1.15f - f * 0.75f - frio * 0.55f, 0, 1);
			int k = quente > 0.5f ? Pincel.misturar(cor[1], cor[2], quente * 2 - 1) : Pincel.misturar(cor[0], cor[1], quente * 2);
			return Pincel.cor(Pincel.misturar(k, cor[0], (float) seca), r == A ? 0 : (float) (1 - 0.9 * seca));
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			if (Double.isNaN(solo)) return;
			float frio = (float) Math.clamp((t - cresce * 0.6) / (fica + cresce * 0.4), 0, 1);
			double q = etapas(t - 2, cresce);
			p.disco(new Vec3(c.x, solo + 0.12, c.z), X, Z, raio * 1.25 * q, cor[1], 0.35f * (1 - frio), 0);
			// Bolhas: incham, estouram e jogam dois pingos
			for (int i = 0; i < 9; i++) {
				double k = t / 15 + acaso(i, 422), f = k % 1;
				int vez = (int) k * 9 + i;
				double d = raio * 0.6 * Math.sqrt(acaso(vez, 423)) * q, a = acaso(vez, 424) * Math.TAU;
				if (frio > 0.75f || t < 4) continue;
				Vec3 o = new Vec3(c.x + Math.cos(a) * d, solo + 0.06, c.z + Math.sin(a) * d);
				double tam = raio * 0.05 + 0.08;
				if (f < 0.6) p.brilho(o.add(0, tam * f, 0), tam * (0.5 + 1.2 * f), cor[2], 0.8f);
				else {
					double s = (f - 0.6) / 0.4;
					p.onda(o, X, Z, tam * (1 + 2 * s), tam * (1.5 + 2.2 * s), cor[1], (float) (1 - s), 0);
					for (int m = -1; m <= 1; m += 2) {
						Vec3 z = o.add(m * s * 0.45, s * (1 - s) * (1.8 + raio * 0.25), s * 0.2);
						p.fita(z, z.add(0, 0.1 + raio * 0.02, 0), 0.05 + raio * 0.008, 0.01, cor[2], 1, 0.6f);
					}
				}
			}
		}
	}

	// ------------------------------------------------------------------ folhas

	/** Grama cortada: cada lasca sobe quando o golpe passa, perde a força, balança como folha e pousa. Com vento, vai girando em volta do caminho. */
	static final class Folhas extends Efeito {
		private static final int ESCURA = 0x2F6B24;
		final Vec3 de, dir, l;
		final double comp, passo, larg, vento;
		final int n;
		private final double[] solo;
		/** Grama voa verde; em areia, neve ou pedra, as lascas são da cor do chão. */
		private final int[] tom;
		private int luar = 0xF4FFC0;

		Folhas(Vec3 de, Vec3 dir, double comp, double passo, double larg, double vento, int n) {
			super((int) (comp / passo) + 52);
			this.de = de;
			Vec3 d = new Vec3(dir.x, 0, dir.z);
			this.dir = d.lengthSqr() < 1.0e-6 ? Z : d.normalize();
			this.l = new Vec3(-this.dir.z, 0, this.dir.x);
			this.comp = comp;
			this.passo = passo;
			this.larg = larg;
			this.vento = vento;
			this.n = n;
			this.solo = new double[n];
			this.tom = new int[n];
		}

		@Override
		void tick(ClientLevel nivel) {
			if (idade != 0) return;
			for (int i = 0; i < n; i++) {
				Vec3 q = de.add(dir.scale(comp * (i + 0.5) / n));
				solo[i] = chao(nivel, q.x, q.y, q.z, 3);
				float claro = Double.isNaN(solo[i]) ? 1 : Visual.claridade(nivel, q.x, solo[i], q.z);
				tom[i] = Double.isNaN(solo[i]) ? ESCURA : escuro(Visual.corDoChao(nivel, q.x, solo[i], q.z), claro);
				luar = escuro(0xF4FFC0, claro);
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			for (int i = 0; i < n; i++) {
				float s = t - (float) (comp * (i + 0.5) / n / passo);
				if (s < 0 || Double.isNaN(solo[i])) continue;
				double lado = acaso(i, 431) * 2 - 1, forca = 0.7 + 0.9 * acaso(i, 432), sobe = forca * 1.5 * (1 - Math.exp(-s * 0.3)), cai = Math.max(0, s - 7) * (0.05 + 0.03 * acaso(i, 433)), y = Math.max(0.03, sobe - cai);
				boolean pousou = y <= 0.031;
				double ar = pousou ? 0 : 1, parou = Math.min(s, 7 + sobe / 0.065), balanca = Math.sin(parou * 0.33 + i * 1.9);
				Vec3 o = de.add(dir.scale(comp * (i + 0.5) / n + vento * (1 - Math.exp(-parou * 0.12)) * (0.6 + 0.8 * acaso(i, 434)))).add(l.scale(lado * (larg + 0.05 * parou) + 0.28 * balanca));
				o = new Vec3(o.x, solo[i] + y, o.z);
				double tam = (0.19 + 0.17 * acaso(i, 435)) * Math.min(1, s / 1.5) * (1 - Pincel.suave((t - vida + 14) / 12));
				if (tam < 0.01) continue;
				double g = i * 2.1 + parou * (0.5 * acaso(i, 436) + 0.12), tomba = ar * (0.5 * balanca + 0.3);
				Vec3 eixo = new Vec3(Math.cos(g), tomba, Math.sin(g)).normalize(), asa = eixo.cross(CIMA).normalize().scale(tam * 0.26), dobra = new Vec3(0, tam * 0.16, 0);
				Vec3 a = o.subtract(eixo.scale(tam)), b = o.add(eixo.scale(tam));
				int escura = Pincel.cor(Pincel.misturar(tom[i], 0x0E1808, 0.45f - 0.2f * (float) acaso(i, 437)), 1), clara = Pincel.cor(Pincel.misturar(tom[i], luar, 0.2f + 0.3f * (float) acaso(i, 437)), 1);
				p.quad(a, escura, o.add(asa).add(dobra), escura, b, escura, o, escura);
				p.quad(a, clara, o.subtract(asa).add(dobra), clara, b, clara, o, clara);
			}
		}
	}

	// ------------------------------------------------------------------ flores

	/** Flores de mana: o talo sobe, o botão se fecha e espera, as pétalas abrem uma a uma. No fim elas se soltam e o vento leva. */
	static final class Jardim extends Efeito {
		private static final int N = 30;
		private static final int[] PETALA = {0xFF9FD0, 0xFFF2F8, 0xC9A8FF, 0x9FC4FF, 0xFFC2A0};
		final Vec3 c;
		private final Vec3[] pe = new Vec3[N];
		private float claro = 1;

		Jardim(Vec3 c) {
			super(122);
			this.c = c;
		}

		@Override
		void tick(ClientLevel n) {
			if (idade != 0) return;
			claro = Visual.claridade(n, c.x, c.y, c.z);
			for (int i = 0; i < N; i++) {
				double r = 1.5 + 5.6 * Math.sqrt((i + 0.5) / N), g = i * 2.39996 + 0.5 * acaso(i, 441), x = c.x + Math.cos(g) * r, z = c.z + Math.sin(g) * r, y = chao(n, x, c.y, z, 3);
				if (!Double.isNaN(y)) pe[i] = new Vec3(x, y, z);
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			for (int i = 0; i < N; i++) {
				if (pe[i] == null) continue;
				float s = t - (float) (pe[i].distanceTo(c) / 0.32);
				if (s > 9 && s < 18) p.brilho(pe[i].add(0, altura(i), 0), 0.45, PETALA[i % 5], 0.6f * some(s, 10, 18));
			}
		}

		private double altura(int i) {
			return 0.5 + 0.45 * acaso(i, 442);
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			for (int i = 0; i < N; i++) {
				if (pe[i] == null) continue;
				float s = t - (float) (pe[i].distanceTo(c) / 0.32), sai = t - 84 - (float) acaso(i, 443) * 14;
				if (s < 0) continue;
				double h = altura(i) * etapas(s, 9) * (1 - Pincel.suave((sai - 6) / 14)), verga = 0.09 * Math.sin(t * 0.09 + i);
				Vec3 topo = pe[i].add(verga + 0.1 * (acaso(i, 444) - 0.5), h, verga * 0.7), meio = pe[i].lerp(topo, 0.5).add(verga * 0.5, 0, 0);
				if (h > 0.03) {
					p.barra(pe[i], meio, 0.022, 0.018, escuro(0x2E7A34, claro), 1, 1);
					p.barra(meio, topo, 0.018, 0.014, escuro(0x4FA04A, claro), 1, 1);
					// Uma folha só, para um lado
					double g = i * 1.3;
					Vec3 f = new Vec3(Math.cos(g), 0.5, Math.sin(g)).scale(0.2 * Math.min(1, h * 2));
					p.barra(meio, meio.add(f.scale(0.5)), 0.01, 0.045, escuro(0x3E8F3E, claro), 1, 1);
					p.barra(meio.add(f.scale(0.5)), meio.add(f), 0.045, 0.002, escuro(0x3E8F3E, claro), 1, 1);
				}
				double botao = Pincel.suave((s - 3) / 4);
				if (botao <= 0) continue;
				int cor = escuro(PETALA[i % 5], 0.3f + 0.7f * claro);
				double tam = (0.17 + 0.08 * acaso(i, 445)) * botao;
				for (int k = 0; k < 6; k++) {
					// Fechada em pé no botão; depois cada pétala deita na sua vez
					double abre = Pincel.suave((s - 9 - k * 0.7f) / 5), g = k * Math.TAU / 6 + i, e = 1.35 - 1.05 * abre;
					Vec3 fora = new Vec3(Math.cos(g), 0, Math.sin(g)), lado = new Vec3(-fora.z, 0, fora.x), rumo = fora.scale(Math.cos(e)).add(0, Math.sin(e), 0), o = topo;
					float solta = sai - k * 1.5f;
					double some = 1;
					if (solta > 0) {
						o = topo.add(solta * 0.055 + fora.x * solta * 0.02, 0.5 * Math.sin(Math.min(1.5, solta * 0.1)) + 0.12 * Math.sin(solta * 0.4 + k), fora.z * solta * 0.02 + 0.1 * Math.sin(solta * 0.3 + k));
						double w = solta * 0.35 + k;
						rumo = new Vec3(Math.cos(w), 0.6 * Math.sin(w * 1.7), Math.sin(w)).normalize();
						lado = rumo.cross(CIMA).normalize();
						some = 1 - Pincel.suave((solta - 10) / 14);
					}
					double comp = tam * (1 + 0.15 * (k % 2)) * some, w = tam * 0.46 * some;
					if (comp < 0.01) continue;
					Vec3 m = o.add(rumo.scale(comp * 0.62)).add(0, comp * 0.1, 0), b = o.add(rumo.scale(comp * 1.25));
					int base = Pincel.cor(Pincel.misturar(cor, escuro(0x8A3A78, claro), 0.35f), 1), alta = Pincel.cor(Pincel.misturar(cor, escuro(0xFFFFFF, 0.3f + 0.7f * claro), k % 2 == 0 ? 0.25f : 0.05f), 1);
					p.quad(o, base, m.add(lado.scale(w)), alta, b, alta, m.subtract(lado.scale(w)), alta);
				}
				if (s > 10 && sai < 4) p.disco(topo.add(0, 0.035, 0), X, Z, tam * 0.34, 0xFFD45E, 1, 1);
			}
		}
	}

	// ------------------------------------------------------------------ líquido

	/** Líquido grosso: os pingos saem esticados, caem, esparramam no chão e secam das bordas para dentro. Ao contrário, sobem da poça, esticam e voltam. */
	static final class Gotas extends Efeito {
		final Vec3 c, sentido;
		/** Escuro, corpo e reflexo. */
		final int[] cor;
		final int n, fica;
		final double forca;
		final boolean sobe;
		private final Vec3[] v;
		private final Vec3[] fim;
		private final double[] cai;

		Gotas(Vec3 c, Vec3 sentido, int[] cor, int n, double forca, int fica, boolean sobe) {
			super(fica + 46);
			this.c = c;
			this.sentido = sentido.lengthSqr() < 1.0e-6 ? CIMA.scale(-1) : sentido.normalize();
			this.cor = cor;
			this.n = n;
			this.forca = forca;
			this.fica = fica;
			this.sobe = sobe;
			v = new Vec3[n];
			fim = new Vec3[n];
			cai = new double[n];
		}

		private Vec3 onde(int i, double s) {
			return c.add(v[i].scale(s)).add(0, -0.03 * s * s, 0);
		}

		@Override
		void tick(ClientLevel nivel) {
			if (idade != 0 || sobe) return;
			int z = (int) (Math.abs(c.x * 3 + c.z * 7) * 10) % 200;
			for (int i = 0; i < n; i++) {
				double g = i * 2.39996 + z, f = forca * (0.05 + 0.12 * acaso(i + z, 451));
				v[i] = new Vec3(Math.cos(g) * f, forca * (0.1 + 0.16 * acaso(i + z, 452)), Math.sin(g) * f).add(sentido.scale(-0.11 * forca * acaso(i + z, 453)));
				cai[i] = 999;
				for (int s = 1; s < 34; s++) {
					Vec3 q = onde(i, s);
					double y = chao(nivel, q.x, q.y - 0.4, q.z, 1);
					if (Double.isNaN(y) || y < q.y) continue;
					cai[i] = s;
					fim[i] = new Vec3(q.x, y + 0.045 + i * 0.0006, q.z);
					break;
				}
			}
		}

		/** Um pingo: gota com bico para trás, virada para a câmera, com um reflexo. */
		private void pingo(Pincel p, Vec3 o, Vec3 vel, double r, double estica) {
			if (r < 0.01) return;
			Vec3 n = o.subtract(p.cam);
			if (n.lengthSqr() < 1.0e-6) return;
			Vec3[] b = Pincel.base(n.normalize());
			Vec3 d = vel.lengthSqr() < 1.0e-8 ? CIMA : vel.normalize(), u = b[0].scale(d.dot(b[0])).add(b[1].scale(d.dot(b[1])));
			u = u.lengthSqr() < 1.0e-6 ? b[1] : u.normalize();
			Vec3 w = u.cross(n).normalize();
			int corpo = Pincel.cor(cor[1], 1);
			Vec3 antes = null;
			for (int k = 0; k <= 10; k++) {
				double g = k * Math.TAU / 10, x = Math.cos(g), y = Math.sin(g), atras = x < 0 ? 1 + estica * -x : 1;
				Vec3 q = o.add(u.scale(x * r * atras)).add(w.scale(y * r * (x < 0 ? 1 + 0.55 * x * Math.min(1, estica) : 1)));
				int z = Pincel.misturar(cor[1], cor[0], (float) Math.clamp(0.25 - 0.6 * x, 0, 0.8)) | 0xFF000000;
				if (antes != null) p.quad(o, corpo, antes, z, q, z, q, z);
				antes = q;
			}
			p.disco(o.add(u.scale(r * 0.25)).add(w.scale(r * 0.3)), b[0], b[1], r * 0.28, cor[2], 1, 0.2f);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
		}

		/** A mancha: cresce num estalo, passa do ponto, assenta e depois seca encolhendo. */
		@Override
		void sombra(Pincel p, float t, float pt) {
			if (sobe) return;
			for (int i = 0; i < n; i++) {
				if (fim[i] == null || t < cai[i]) continue;
				double s = t - cai[i], r = forca * (0.12 + 0.24 * acaso(i, 454)) * Pincel.suave((float) s / 4) * (1 + 0.25 * Math.exp(-s * 0.35) * Math.sin(s)) * (1 - Pincel.suave((t - fica - 10 * (float) acaso(i, 455)) / 26));
				if (r < 0.015) continue;
				int meio = Pincel.cor(cor[1], 0.95f), borda = Pincel.cor(Pincel.misturar(cor[1], cor[0], 0.55f), 0.95f);
				Vec3 antes = null;
				for (int k = 0; k <= 18; k++) {
					double g = k * Math.TAU / 18 + i, e = 0.78 + 0.16 * Math.sin(g * 2 + i) + 0.12 * Math.sin(g * 3 + i * 2) + 0.1 * Math.sin(g * 5 - i);
					Vec3 q = Pincel.ponto(fim[i], X, Z, r * e, g);
					if (antes != null) p.quad(fim[i], meio, antes, borda, q, borda, q, borda);
					antes = q;
				}
				p.disco(fim[i].add(-r * 0.2, 0.004, -r * 0.2), X, Z, r * 0.3, cor[2], 0.75f, 0);
			}
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			if (sobe) {
				// O líquido que obedece ao contrário: incha na poça, estica num fio, solta a gota e ela volta
				for (int i = 0; i < n; i++) {
					double g = i * 2.39996, d = forca * Math.sqrt((i + 0.5) / n), s = t - 2 - 9 * acaso(i, 458), dura = 15 + 7 * acaso(i, 459);
					if (s < 0 || s > dura) continue;
					double f = s / dura, h = forca * (0.35 + 0.6 * acaso(i, 460)) * 4 * f * (1 - f), r = (0.1 + 0.11 * acaso(i, 461)) * Math.min(2, forca);
					Vec3 pe = c.add(Math.cos(g) * d, 0.03, Math.sin(g) * d), o = pe.add(0, h, 0);
					double fio = 1 - f * 2.6;
					if (fio > 0.05) {
						// Embaixo fica só a saia da gota, que volta para a poça
						p.barra(pe, pe.lerp(o, 0.4), r * 2.8 * fio, r * 0.25 * fio, cor[0], 1, 1);
					}
					pingo(p, o, new Vec3(0, 1 - 2 * f, 0), r, 1.6 * Math.abs(1 - 2 * f));
				}
				return;
			}
			for (int i = 0; i < n; i++) {
				if (v[i] == null || t >= cai[i] || t > 34) continue;
				double r = forca * (0.05 + 0.07 * acaso(i, 462)) * Math.min(1, (t + 0.6) / 1.5);
				pingo(p, onde(i, t), v[i].add(0, -0.06 * t, 0), r, 1.9 - Math.min(1.2, t * 0.06));
			}
		}
	}

	// ------------------------------------------------------------------ selo queimado

	/** O Zoltraak grava um selo onde bate: dois anéis partidos e runas, riscados em etapas. Depois cada traço descola da superfície e sobe em flocos. */
	static final class Selo extends Efeito {
		private static final int N = 46;
		final Vec3 c, sentido;
		final double raio;
		final int cor, fica;
		private Vec3 o, n, u, v;

		Selo(Vec3 c, Vec3 sentido, double raio, int cor, int fica) {
			super(fica + 34);
			this.c = c;
			this.sentido = sentido.lengthSqr() < 1.0e-6 ? CIMA.scale(-1) : sentido.normalize();
			this.raio = raio;
			this.cor = cor;
			this.fica = fica;
		}

		@Override
		void tick(ClientLevel nivel) {
			if (idade != 2) return;
			Vec3 atras = c.add(sentido.scale(0.8));
			double solo = chao(nivel, c.x, c.y - 0.3, c.z, 2);
			boolean parede = Math.abs(sentido.y) < 0.75 && !nivel.getBlockState(BlockPos.containing(atras.x, atras.y, atras.z)).isAir();
			if (parede) {
				// A face do bloco, e não a inclinação do feixe
				n = Math.abs(sentido.x) > Math.abs(sentido.z) ? new Vec3(-Math.signum(sentido.x), 0, 0) : new Vec3(0, 0, -Math.signum(sentido.z));
				o = c.add(n.scale(0.05));
			} else if (!Double.isNaN(solo)) {
				n = CIMA;
				o = new Vec3(c.x, solo + 0.06, c.z);
			} else return;
			Vec3[] b = Pincel.base(n);
			u = b[0];
			v = b[1];
		}

		private void tracos(Pincel p, float t, boolean luz) {
			if (o == null) return;
			for (int i = 0; i < N; i++) {
				// 0 a 17: anel de fora; 18 a 29: anel de dentro; o resto são runas
				float nasce = i < 18 ? 2 + i * 0.16f : i < 30 ? 8 + (i - 18) * 0.2f : 12 + (i - 30) * 0.25f, s = t - nasce, sai = t - fica - 16 * (float) acaso(i, 471);
				if (s < 0) continue;
				double x0, y0, x1, y1;
				if (i < 30) {
					boolean fora = i < 18;
					double k = fora ? 18 : 12, r = raio * (fora ? 1 : 0.62), g = (fora ? i : i - 18) * Math.TAU / k, g1 = g + Math.TAU / k * (0.72 + 0.2 * acaso(i, 472));
					x0 = Math.cos(g) * r;
					y0 = Math.sin(g) * r;
					x1 = Math.cos(g1) * r;
					y1 = Math.sin(g1) * r;
				} else {
					int k = (i - 30) / 2;
					double g = k * Math.TAU / 8 + 0.2, r = raio * (k % 2 == 0 ? 0.81 : 0.3), w = raio * 0.13;
					x0 = Math.cos(g) * r + (acaso(i, 473) - 0.5) * 2 * w;
					y0 = Math.sin(g) * r + (acaso(i, 474) - 0.5) * 2 * w;
					x1 = Math.cos(g) * r + (acaso(i, 475) - 0.5) * 2 * w;
					y1 = Math.sin(g) * r + (acaso(i, 476) - 0.5) * 2 * w;
				}
				Vec3 a = o.add(u.scale(x0)).add(v.scale(y0)), b = o.add(u.scale(x1)).add(v.scale(y1));
				double cabe = 1, larg = raio * 0.035 + 0.008;
				Vec3 lado = b.subtract(a).cross(n);
				if (lado.lengthSqr() < 1.0e-9) continue;
				lado = lado.normalize();
				if (sai > 0) {
					cabe = 1 - Pincel.suave(sai / 16);
					double w = sai * (0.12 + 0.12 * acaso(i, 477));
					Vec3 m = a.lerp(b, 0.5), sobe = n.scale(sai * 0.035).add(0, sai * 0.03, 0).add(u.scale(0.12 * Math.sin(sai * 0.3 + i) * Math.min(1, sai / 6)));
					Vec3 meio = b.subtract(a).scale(0.5 * cabe);
					// O floco gira enquanto sobe
					meio = meio.scale(Math.cos(w)).add(n.scale(meio.length() * Math.sin(w)));
					a = m.subtract(meio).add(sobe);
					b = m.add(meio).add(sobe);
				} else b = a.lerp(b, Pincel.suave(s / 2));
				if (cabe < 0.04) continue;
				float calor = sai > 0 ? 0.85f : Math.clamp(1.2f - s / 16, 0.3f, 1);
				if (luz) fita(p, a, b, lado, larg * 5, cor, 0.45f * calor * (float) cabe);
				else {
					if (sai <= 0) faixaEm(p, a, b, lado, larg * 2.1, 0, 0x120A1E, 0.9f);
					faixaEm(p, a, b, lado, larg * cabe, 0.006, Pincel.misturar(cor, 0xFFFFFF, Math.max(0, calor - 0.45f) * 1.5f), 1);
				}
			}
		}

		private void faixaEm(Pincel p, Vec3 a, Vec3 b, Vec3 l, double w, double sobe, int tinta, float alfa) {
			int k = Pincel.cor(tinta, alfa);
			Vec3 m = l.scale(w), h = n.scale(sobe);
			p.quad(a.subtract(m).add(h), k, b.subtract(m).add(h), k, b.add(m).add(h), k, a.add(m).add(h), k);
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			tracos(p, t, false);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			tracos(p, t, true);
		}
	}

	// ------------------------------------------------------------------ terra puxada pelo Azul

	/** A gravidade do Azul arranca pedaços do chão: tremem, soltam, sobem em espiral e são esmagados no centro. Quando ele acaba, os que sobraram caem. */
	static final class Arranca extends Efeito {
		private static final int N = 26;
		final EfeitosJujutsu.Azul z;
		private double solo = Double.NaN;
		private float claro = 1;

		Arranca(EfeitosJujutsu.Azul z) {
			super(430);
			this.z = z;
		}

		@Override
		boolean acabou() {
			return z.fim >= 0 && idade > z.fim + 26 || idade >= vida;
		}

		@Override
		void tick(ClientLevel n) {
			if (z.fim >= 0 && !Double.isNaN(solo)) return;
			double y = chao(n, z.c.x, z.c.y, z.c.z, 7);
			solo = Double.isNaN(y) ? z.c.y - 2 : y;
			claro = Visual.claridade(n, z.c.x, solo, z.c.z);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			if (Double.isNaN(solo) || z.fim >= 0) return;
			// O chão é penteado para dentro: riscos curtos de terra que correm para debaixo da esfera
			Vec3 o = z.lugar(pt);
			for (int i = 0; i < 44; i++) {
				double f = (t * 0.045 + acaso(i, 481)) % 1, g = i * 2.39996, d = (3.4 + 1.6 * z.forca) * (1 - f) + 0.3, w = 0.05 * Math.sin(f * Math.PI);
				Vec3 r = new Vec3(Math.cos(g), 0, Math.sin(g)), a = new Vec3(o.x + r.x * d, solo + 0.05, o.z + r.z * d), b = a.add(r.scale(0.35 + 0.5 * (1 - f)));
				faixa(p, a, b, new Vec3(-r.z, 0, r.x), w, 0, escuro(0x2E2216, claro), 0.85f);
			}
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			if (Double.isNaN(solo)) return;
			Vec3 o = z.lugar(pt);
			for (int i = 0; i < N; i++) {
				double ate = z.fim >= 0 ? z.fim : t, k = ate / (34 + 16 * acaso(i, 482)) + acaso(i, 483) * 0.7, h = k % 1, g = i * 2.39996 + (int) k * 1.3, longe = 2.2 + 1.6 * z.forca * (0.5 + 0.7 * acaso(i, 484)), tam = 0.16 + 0.26 * Math.pow(acaso(i, 485), 2);
				if (k < 0.35 * acaso(i, 486)) continue;
				// Até um quarto do tempo ela só treme no lugar; depois é puxada cada vez mais depressa
				double puxa = Math.pow(Math.max(0, h - 0.25) / 0.75, 1.8), d = longe * (1 - puxa), gira = g + puxa * 3.2;
				Vec3 q = new Vec3(o.x + Math.cos(gira) * d, solo + 0.08 + Math.min(1, h * 4) * 0.12, o.z + Math.sin(gira) * d);
				q = new Vec3(q.x, q.y + (o.y - q.y) * Math.pow(puxa, 0.75), q.z);
				double esmaga = 1 - Pincel.suave((float) ((puxa - 0.8) / 0.2));
				if (z.fim >= 0) {
					double s = t - z.fim;
					q = new Vec3(q.x + Math.cos(g) * s * 0.06, Math.max(solo + 0.05, q.y + 0.12 * s - 0.035 * s * s), q.z + Math.sin(g) * s * 0.06);
					esmaga *= 1 - Pincel.suave((float) ((s - 16) / 10));
				}
				rocha(p, q, tam * esmaga * Math.min(1, h * 9), ate * 0.12 * (puxa > 0 ? 1 : 0) + i, i, Pincel.misturar(escuro(0x21180F, claro), 0x1E4FC0, (float) puxa * 0.55f), Pincel.misturar(escuro(i % 3 == 0 ? 0x8F8878 : 0x8A6A46, claro), 0x9FD0FF, (float) puxa * 0.6f));
			}
		}
	}

	// ------------------------------------------------------------------ onda no próprio chão

	/**
	 * O golpe corre por baixo do chão: tudo treme, e então placas tortas do próprio terreno são levantadas uma volta depois da outra, tombam para
	 * fora e caem de novo no lugar. A tampa tem a cor do bloco que está ali. Com "para", a borda fica erguida como cratera.
	 */
	static final class Dobra extends Efeito {
		private static final int VOLTAS = 6, N = 126, L = 6;
		final Vec3 c;
		final double raio, forca;
		/** Terra funda, terra clara e a luz que escapa por baixo. */
		final int[] cor;
		final int atraso;
		final boolean para;
		/** Raio livre no meio, para não enterrar quem soltou o golpe. */
		double livre;
		private final Vec3[] meio = new Vec3[N];
		private final int[] tampa = new int[N], ordem = new int[N];
		private final double[] perto = new double[N];
		private double solo = Double.NaN;
		private int funda, clara;

		Dobra(Vec3 c, double raio, double forca, int[] cor, int atraso, boolean para) {
			super(atraso + (para ? 78 : 36));
			this.c = c;
			this.raio = raio;
			this.forca = forca;
			this.cor = cor;
			this.atraso = atraso;
			this.para = para;
		}

		@Override
		void tick(ClientLevel n) {
			if (idade != atraso + 1) return;
			solo = chao(n, c.x, c.y, c.z, 8);
			if (Double.isNaN(solo)) return;
			float claro = Visual.claridade(n, c.x, solo, c.z);
			funda = escuro(cor[0], claro);
			clara = escuro(cor[1], claro);
			int i = 0;
			for (int v = 1; v <= VOLTAS; v++) for (int k = 0; k < v * 6; k++) {
				double a = (k + 0.5 * (v % 2) + 0.5 * (acaso(i, 491) - 0.5)) * Math.TAU / (v * 6), d = raio * (v - 0.25 + 0.3 * (acaso(i, 492) - 0.5)) / VOLTAS, x = c.x + Math.cos(a) * d, z = c.z + Math.sin(a) * d, y = chao(n, x, solo + 0.5, z, 5);
				if (!Double.isNaN(y) && d > livre && acaso(i, 493) > 0.24) {
					meio[i] = new Vec3(x, y, z);
					tampa[i] = escuro(Visual.corDoChao(n, x, y, z), claro);
				}
				i++;
			}
		}

		/** De 0 a 1: quanto a placa está erguida. Sobe de estalo, pesa no alto, despenca e ainda quica uma vez. */
		private double ergue(int i, float t) {
			double d = Math.hypot(meio[i].x - c.x, meio[i].z - c.z) / raio, s = t - atraso - 3 - d * 12, dura = 11 + 5 * acaso(i, 494);
			double treme = 0.07 * Math.max(0, Math.sin((t - atraso) * 2.4 + i)) * some(t - atraso, 1, 6);
			if (s <= 0) return treme;
			if (para && d > 0.62) return Pincel.suave((float) s / 5) * (1 - Pincel.suave((t - vida + 24) / 22)) * (0.55 + 0.6 * acaso(i, 495));
			double h = s < 4 ? Pincel.suave((float) s / 4) : s < dura ? 1 - Math.pow((s - 4) / (dura - 4), 2.4) : 0.16 * Math.max(0, Math.sin((s - dura) * 0.8)) * some((float) (s - dura), 0, 4);
			return h * (0.5 + 0.7 * acaso(i, 495)) * (0.45 + 0.75 * d);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			if (Double.isNaN(solo)) return;
			float a = some(t - atraso, 4, 24) * 0.55f;
			for (int i = 0; i < N && a > 0; i++) {
				if (meio[i] == null) continue;
				double h = ergue(i, t);
				if (h > 0.05) p.disco(meio[i].add(0, 0.05, 0), X, Z, raio / VOLTAS * 1.1, cor[2], a * (float) Math.min(1, h * 2), 0);
			}
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			if (Double.isNaN(solo)) return;
			int q = 0;
			for (int i = 0; i < N; i++) {
				if (meio[i] == null) continue;
				double d = meio[i].distanceToSqr(p.cam);
				int k = q++;
				for (; k > 0 && perto[k - 1] < d; k--) {
					perto[k] = perto[k - 1];
					ordem[k] = ordem[k - 1];
				}
				perto[k] = d;
				ordem[k] = i;
			}
			for (int k = 0; k < q; k++) placa(p, ordem[k], ergue(ordem[k], t));
			// Torrões que se soltam das bordas
			for (int i = 0; i < 22; i++) {
				double solta = 4 + 11 * acaso(i, 496), y = t - atraso - solta, a = i * 2.39996, d = raio * Math.min(1, (solta - 3) / 12) + y * 0.07 * forca, cima = forca * 0.8 + y * 0.17 * forca - 0.016 * y * y;
				if (y < 0 || cima < 0) continue;
				rocha(p, new Vec3(c.x + Math.cos(a) * d, solo + cima, c.z + Math.sin(a) * d), (0.05 + 0.07 * forca) * (0.5 + acaso(i, 497)) * (1 - Pincel.suave((float) (y - 14) / 8)), y * 0.2, i, funda, clara);
			}
		}

		private void placa(Pincel p, int i, double h) {
			// Nada de placa na cara de quem olha
			h *= Math.clamp((p.cam.distanceTo(meio[i]) - 3) / 7, 0, 1);
			if (h < 0.025) return;
			double tam = Math.min(0.95, raio / VOLTAS * 0.56) * (0.6 + 0.8 * acaso(i, 505)), grossa = Math.min(0.55, tam * 0.5), g = Math.atan2(meio[i].z - c.z, meio[i].x - c.x), tomba = Math.min(0.95, h * 0.85) * (0.7 + 0.5 * acaso(i, 498));
			Vec3 fora = new Vec3(Math.cos(g), 0, Math.sin(g)), l = new Vec3(-fora.z, 0, fora.x);
			// O lado de dentro sobe mais: a onda passou por baixo e empurrou para fora
			Vec3 u = fora.scale(Math.cos(tomba)).add(0, -Math.sin(tomba), 0), n = fora.scale(Math.sin(tomba)).add(0, Math.cos(tomba), 0);
			double vira = (acaso(i, 499) - 0.5) * 0.5 * h;
			l = l.scale(Math.cos(vira)).add(n.scale(Math.sin(vira)));
			Vec3 o = meio[i].add(0, 0.04 + h * forca + Math.sin(tomba) * tam * 0.6, 0);
			Vec3[] a = new Vec3[L], b = new Vec3[L];
			for (int k = 0; k < L; k++) {
				double w = (k + 0.7 * (acaso(i * L + k, 504) - 0.5)) * Math.TAU / L + i, r = tam * (0.55 + 0.85 * acaso(i * L + k, 500));
				a[k] = Pincel.ponto(o, u, l, r, w);
				b[k] = Pincel.ponto(o.subtract(n.scale(grossa * (0.75 + 0.6 * acaso(i * L + k, 501)))), u, l, r * 0.72, w);
			}
			Vec3 dentro = o.subtract(n.scale(grossa * 0.5));
			for (int k = 0; k < L; k++) {
				int m = (k + 1) % L;
				Vec3 f = a[m].subtract(a[k]).cross(b[k].subtract(a[k]));
				if (f.dot(a[k].subtract(dentro)) < 0) f = f.scale(-1);
				if (f.lengthSqr() < 1.0e-12 || f.dot(p.cam.subtract(a[k])) <= 0) continue;
				f = f.normalize();
				float claro = (float) Math.clamp(0.45 + 0.35 * f.x + 0.3 * f.y, 0, 1);
				int alto = Pincel.cor(Pincel.misturar(funda, clara, claro), 1), baixo = Pincel.cor(Pincel.misturar(funda, clara, claro * 0.4f), 1);
				p.quad(a[k], alto, a[m], alto, b[m], baixo, b[k], baixo);
			}
			if (n.dot(p.cam.subtract(o)) > 0) {
				float claro = (float) Math.clamp(0.35 * n.x + 0.4 * (acaso(i, 503) - 0.65), -0.4, 0.3);
				int z = Pincel.cor(claro > 0 ? Pincel.misturar(tampa[i], clara, claro * 0.4f) : Pincel.misturar(tampa[i], 0x000000, -claro), 1);
				for (int k = 0; k < L; k++) p.quad(o, z, a[k], z, a[(k + 1) % L], z, a[(k + 1) % L], z);
			} else for (int k = 1; k + 1 < L; k++) {
				int z = Pincel.cor(funda, 1);
				p.quad(b[0], z, b[k], z, b[k + 1], z, b[k + 1], z);
			}
		}
	}

	// ------------------------------------------------------------------ flocos do que foi apagado

	/** Onde o Roxo passou, a borda do que sobrou se desfaz: acende numa linha, solta floco por floco e eles sobem até não existir mais. */
	static final class Desfaz extends Efeito {
		final Vec3 de, dir, l;
		/** Reta: comprimento e meia largura. Em roda: raio no lugar da largura, e comprimento zero. */
		final double comp, larg, esc;
		final double passo;
		final int n, atraso, fundo;
		private final Vec3[] pe;

		Desfaz(Vec3 de, Vec3 dir, double comp, double larg, double passo, double esc, int n, int atraso, int fundo) {
			super((int) (comp / Math.max(0.1, passo)) + atraso + 66);
			this.de = de;
			Vec3 d = new Vec3(dir.x, 0, dir.z);
			this.dir = d.lengthSqr() < 1.0e-6 ? Z : d.normalize();
			this.l = new Vec3(-this.dir.z, 0, this.dir.x);
			this.comp = comp;
			this.larg = larg;
			this.passo = passo;
			this.esc = esc;
			this.n = n;
			this.atraso = atraso;
			this.fundo = fundo;
			pe = new Vec3[n];
		}

		private int vez(int i) {
			return atraso + (int) (comp * (i + 0.5) / n / Math.max(0.1, passo));
		}

		@Override
		void tick(ClientLevel nivel) {
			for (int i = 0; i < n; i++) {
				if (idade != vez(i)) continue;
				double f = (i + 0.5) / n, lado = i % 2 == 0 ? 1 : -1, foge = acaso(i, 501) * acaso(i, 502) * 1.5 * esc, g = i * 2.39996;
				Vec3 q = comp > 0 ? de.add(dir.scale(comp * f)).add(l.scale(lado * (larg + foge))) : de.add(Math.cos(g) * (larg + foge), 0, Math.sin(g) * (larg + foge));
				double y = chao(nivel, q.x, q.y, q.z, fundo);
				if (!Double.isNaN(y)) pe[i] = new Vec3(q.x, y + 0.05, q.z);
			}
		}

		private void flocos(Pincel p, float t, boolean luz) {
			for (int i = 0; i < n; i++) {
				if (pe[i] == null) continue;
				float s = t - vez(i), sai = s - 5 - 24 * (float) acaso(i, 503);
				if (s < 0 || sai > 30) continue;
				double tam = esc * (0.15 + 0.25 * acaso(i, 504)) * Pincel.suave(s / 4) * (sai > 0 ? 1 - Math.pow(sai / 30, 1.4) : 1), w = Math.max(0, sai) * (0.1 + 0.1 * acaso(i, 505)), g = i * 1.7;
				if (tam < 0.012) continue;
				double y = sai > 0 ? esc * (0.0035 * sai * sai + 0.03 * sai) * (0.6 + 0.6 * acaso(i, 506)) : 0;
				Vec3 o = pe[i].add(0.1 * Math.sin(w * 1.3 + i) * Math.min(1, w), y, 0.1 * Math.cos(w * 1.1 + i) * Math.min(1, w));
				if (luz) {
					p.brilho(o.add(0, 0.03, 0), tam * 2, 0x8A2BFF, sai > 0 ? 0.3f : 0.5f * some(s, 0, 9));
					continue;
				}
				Vec3 u = new Vec3(Math.cos(g), 0, Math.sin(g)), v = new Vec3(-u.z * Math.cos(w), Math.sin(w), u.x * Math.cos(w));
				u = u.scale(Math.cos(w * 0.7)).add(0, Math.sin(w * 0.7) * 0.6, 0);
				// Floco escuro, com a beira roendo em violeta
				float roi = (float) Math.clamp(sai / 22, 0, 1);
				int meio = Pincel.cor(Pincel.misturar(0x1A0B26, 0xB070FF, roi), 1), beira = Pincel.cor(Pincel.misturar(0x9A4BFF, 0xF2DCFF, roi), 1);
				Vec3 antes = null;
				for (int k = 0; k <= 5; k++) {
					Vec3 q = Pincel.ponto(o, u, v, tam * (0.55 + 0.75 * acaso(i * 5 + k % 5, 507)), k * Math.TAU / 5);
					if (antes != null) p.quad(o, meio, antes, beira, q, beira, q, beira);
					antes = q;
				}
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			flocos(p, t, true);
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			flocos(p, t, false);
		}
	}

	// ------------------------------------------------------------------ constelação

	/** O acerto de uma estrela desenha uma constelação pequena: cada ponto acende, a linha corre até o próximo e tudo cai em pó. */
	static final class Ceu extends Efeito {
		private static final int N = 6;
		final Vec3 c;
		final int s, cor;

		Ceu(Vec3 c, int cor) {
			super(44);
			this.c = c;
			this.cor = cor;
			this.s = (int) (Math.abs(c.x * 7 + c.z * 3) * 10) % 300;
		}

		private Vec3 onde(int i, float t, Vec3[] b) {
			double g = i * 2.39996 + s, r = 0.5 + 0.9 * acaso(i + s, 511);
			float cai = Math.max(0, t - 22 - 5 * (float) acaso(i, 512));
			return Pincel.ponto(c.add(0, 0.5, 0), b[0], b[1], r, g).add(0, -0.006 * cai * cai, 0);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			Vec3[] b = Pincel.base(c.subtract(p.cam).normalize());
			for (int i = 0; i < N; i++) {
				float nasce = i * 1.6f;
				if (t < nasce) continue;
				Vec3 q = onde(i, t, b);
				double tam = 0.2 * Math.min(1, (t - nasce) / 1.5) * some(t, 24, 38) * (1 + 0.6 * some(t, nasce, nasce + 5));
				p.brilho(q, tam * 1.6, Arcana.tomAstro(cor + i)[1], 0.5f);
				if (i + 1 < N && t > nasce + 1 && t < 30) {
					Vec3 z = onde(i + 1, t, b);
					double corre = Pincel.suave((t - nasce - 1) / 2), solta = Pincel.suave((t - 20) / 9);
					p.fita(q.lerp(z, solta * corre), q.lerp(z, corre), 0.022, 0.022, 0xBFD4FF, 0.85f, 0.85f);
				}
			}
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			Vec3[] b = Pincel.base(c.subtract(p.cam).normalize());
			for (int i = 0; i < N; i++) {
				float nasce = i * 1.6f;
				if (t >= nasce) Arcana.astro(p, onde(i, t, b), (0.2 + 0.12 * acaso(i + s, 515)) * Math.min(1, (t - nasce) / 1.5) * some(t, 26, 42), 0, t + i * 3, Arcana.tomAstro(cor + i), 1);
			}
			// O pó que sobra
			for (int i = 0; i < 22; i++) {
				float d = t - 20 - 8 * (float) acaso(i, 513);
				if (d < 0) continue;
				Vec3 q = onde(i % N, 0, b).lerp(onde((i + 1) % N, 0, b), acaso(i, 514)).add(0.12 * Math.sin(d * 0.3 + i), -0.045 * d, 0.1 * Math.cos(d * 0.25 + i));
				Arcana.centelha(p, q, 0.1 * some(d, 2, 14) * (0.7 + 0.3 * Math.sin(t + i)), Arcana.tomAstro(cor + i), 1);
			}
		}
	}
}
