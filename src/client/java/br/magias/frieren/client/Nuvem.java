package br.magias.frieren.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Explosão de cinema: a bola de fogo sobe, enrola sobre si mesma e esfria aos poucos até virar fumaça, sem sumir de
 * repente. A ideia do fogo que vive dentro da mesma nuvem é do BBSVFX (xavineditor, MIT); aqui a nuvem é feita de gomos.
 */
final class Nuvem extends Efeito {
	private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);
	/** Do mais quente ao mais frio. */
	static final int[] FOGO = {0xFFFBE8, 0xFFD868, 0xFF8A24, 0xD8360C, 0x5C1A10}, RUBRO = {0xFFF4F0, 0xFF9A88, 0xFF3020, 0xB00818, 0x40040E};
	private static final int COPA = 58, PE = 26;
	final Vec3 c;
	final double raio;
	final int[] tinta;
	final int fumaca;
	private final int[] ordem = new int[COPA + PE];

	Nuvem(Vec3 c, double raio, int vida, int[] tinta, int fumaca) {
		super(vida);
		this.c = c;
		this.raio = raio;
		this.tinta = tinta;
		this.fumaca = fumaca;
		for (int i = 0; i < ordem.length; i++) ordem[i] = i;
		Tremor.bater(c, Math.min(1, 0.35 + raio * 0.06), raio * 8);
	}

	@Override
	void tick(ClientLevel n) {
		if (idade == 0) EfeitosJujutsu.detritos(n, c, raio * 0.7, (int) Math.min(120, raio * 14));
	}

	/** Posição, raio, calor e claridade de um gomo. */
	private double[] gomo(int i, double f) {
		double abre = 1 - Math.exp(-6.5 * f), a1 = Naiara.acaso(i, 101), a2 = Naiara.acaso(i, 102), a3 = Naiara.acaso(i, 103);
		if (i < COPA) {
			// A copa é uma rosca que gira: sobe por dentro e desce por fora
			double g = i * 2.39996, rola = i * 1.7 + f * 9 * (0.8 + 0.4 * a1), copa = raio * (0.3 + 0.7 * abre), alto = raio * (0.35 + 1.75 * (1 - Math.exp(-3.4 * f)));
			double anel = copa * 0.58 + Math.cos(rola) * copa * 0.42 * (0.5 + 0.5 * a2);
			double calor = Math.exp(-f * (3.6 + 2.4 * a3)) * (1.05 - 0.25 * Math.max(0, Math.cos(rola)));
			return new double[] {Math.cos(g) * anel, alto + Math.sin(rola) * copa * 0.36, Math.sin(g) * anel, copa * (0.3 + 0.16 * a3), calor, 0.42 + 0.42 * Math.sin(rola) + 0.16 * a1};
		}
		double h = (i - COPA + a1) / PE, g = i * 2.39996 + f * 2.5, topo = raio * (0.2 + 1.45 * (1 - Math.exp(-3.4 * f))), larg = raio * (0.17 + 0.42 * Math.pow(1 - h, 5)) * (0.5 + 0.5 * abre);
		return new double[] {Math.cos(g) * larg, topo * h, Math.sin(g) * larg, raio * (0.17 + 0.09 * a2) * (0.5 + 0.5 * abre), Math.exp(-f * (5 + 3 * a3)) * (0.5 + 0.5 * h), 0.3 + 0.25 * a2};
	}

	private int cor(double calor, double claro) {
		int fria = Pincel.misturar(0x171214, fumaca, (float) Math.clamp(claro, 0, 1));
		if (calor < 0.1) return fria;
		double q = Math.clamp((1 - calor) * 1.15, 0, 0.999) * (tinta.length - 1);
		int k = (int) q, quente = Pincel.misturar(tinta[k], tinta[k + 1], (float) (q - k));
		return Pincel.misturar(fria, quente, (float) Math.clamp((calor - 0.1) * 4, 0, 1));
	}

	/** Um gomo: cheio no meio, macio na beirada, com a luz vindo de cima. */
	private static void bolota(Pincel p, Vec3 o, double r, int claro, int escuro, float a) {
		Vec3[] b = Pincel.base(p.cam.subtract(o).normalize());
		int n = 12;
		Vec3 topo = o.add(b[1].scale(r * 0.26));
		int m = Pincel.cor(claro, a);
		for (int i = 0; i < n; i++) {
			double g0 = i * Math.TAU / n, g1 = (i + 1) * Math.TAU / n;
			int c0 = Pincel.misturar(escuro, claro, (float) (0.5 + 0.5 * Math.sin(g0))), c1 = Pincel.misturar(escuro, claro, (float) (0.5 + 0.5 * Math.sin(g1)));
			Vec3 d0 = Pincel.ponto(o, b[0], b[1], r * 0.72, g0), d1 = Pincel.ponto(o, b[0], b[1], r * 0.72, g1);
			p.quad(topo, m, d0, Pincel.cor(c0, a * 0.92f), d1, Pincel.cor(c1, a * 0.92f), topo, m);
			p.quad(d0, Pincel.cor(c0, a * 0.92f), Pincel.ponto(o, b[0], b[1], r, g0), Pincel.cor(c0, 0), Pincel.ponto(o, b[0], b[1], r, g1), Pincel.cor(c1, 0), d1, Pincel.cor(c1, a * 0.92f));
		}
	}

	@Override
	void sombraDepois(Pincel p, float t, float pt) {
		double f = t / vida;
		int n = ordem.length;
		double[][] q = new double[n][];
		double[] longe = new double[n];
		for (int i = 0; i < n; i++) {
			q[i] = gomo(i, f);
			longe[i] = c.add(q[i][0], q[i][1], q[i][2]).distanceTo(p.cam);
		}
		// De longe para perto. A ordem quase não muda de um quadro para o outro, então a troca é barata
		for (int i = 1; i < n; i++) for (int j = i; j > 0 && longe[ordem[j]] > longe[ordem[j - 1]]; j--) {
			int k = ordem[j];
			ordem[j] = ordem[j - 1];
			ordem[j - 1] = k;
		}
		float a = some(t, vida * 0.55f, vida) * Math.min(1, t / 2);
		for (int i = 0; i < n; i++) {
			double[] g = q[ordem[i]];
			Vec3 o = c.add(g[0], g[1], g[2]);
			bolota(p, o, g[3] * (1 + 0.5 * f), cor(g[4], g[5] + 0.25), cor(g[4] * 0.72, g[5] - 0.22), a * 0.95f);
		}
	}

	@Override
	void sombra(Pincel p, float t, float pt) {
		p.disco(c.add(0, 0.05, 0), X, Z, raio * 1.3 * Pincel.suave(t / 8), 0x080303, 0.8f * some(t, vida * 0.6f, vida), 0);
	}

	@Override
	void luz(Pincel p, float t, float pt) {
		double f = t / vida;
		float quente = (float) Math.exp(-f * 5);
		p.brilho(c.add(0, raio * (0.35 + 1.75 * (1 - Math.exp(-3.4 * f))), 0), raio * 2.1, tinta[2], quente * 0.55f);
		p.brilho(c.add(0, raio * 0.4, 0), raio * 2.4, tinta[0], some(t, 0, 6));
		Choque.onda(p, c, raio * 2.6, raio * 0.35, t, 24, tinta[2], 0.9f);
		Choque.faiscas(p, c.add(0, raio * 0.4, 0), new Vec3(0, 0.7, 0), 1, 46, t, 0, 34, raio * 0.24, tinta[2], tinta[1], 7);
	}
}
