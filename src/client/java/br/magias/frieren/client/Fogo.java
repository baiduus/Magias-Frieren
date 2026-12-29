package br.magias.frieren.client;

import net.minecraft.world.phys.Vec3;

/** Fogo desenhado com fitas: cada labareda ondula, afina e esfria da base até a ponta. */
final class Fogo {
	/** Cores do miolo, do corpo e da ponta. */
	record Paleta(int miolo, int corpo, int ponta) {
	}

	/** Fogo de cajado: dourado, com ponta violeta de mana. */
	static final Paleta MAGO = new Paleta(0xFFE9A0, 0xFF9A22, 0xA63CFF);
	/** Fogo do Fuga: brasa, sangue e preto. */
	static final Paleta FUGA = new Paleta(0xFFE7A0, 0xFF5A12, 0xA80A06);

	private Fogo() {
	}

	private static double onda(double x, int s) {
		return Math.sin(x + s * 1.7) * 0.6 + Math.sin(x * 2.3 + s * 2.9) * 0.4;
	}

	static Vec3 espinha(Vec3 base, Vec3 dir, Vec3[] b, double comp, double solta, float t, int s, double f) {
		double g = f * f * solta;
		return base.add(dir.scale(comp * f)).add(b[0].scale(onda(f * 4 - t * 0.55, s) * g)).add(b[1].scale(onda(f * 4 - t * 0.47 + 9, s + 5) * g));
	}

	static void labareda(Pincel p, Vec3 base, Vec3 dir, double comp, double larg, float t, int s, Paleta c, float a) {
		if (a <= 0.02f || comp <= 0.02) return;
		int n = 6;
		Vec3[] b = Pincel.base(dir);
		double vivo = comp * (0.82 + 0.18 * Math.sin(t * 0.9 + s * 2.1));
		Vec3 antes = base;
		for (int i = 1; i <= n; i++) {
			double f0 = (i - 1.0) / n, f1 = (double) i / n;
			Vec3 q = espinha(base, dir, b, vivo, larg * 1.5, t, s, f1);
			double l0 = larg * perfil(f0), l1 = larg * perfil(f1);
			int cor = Pincel.misturar(c.corpo, c.ponta, (float) f0);
			float a0 = (float) (a * (1 - f0 * 0.75)), a1 = (float) (a * (1 - f1));
			p.fita(antes, q, l0, l1, cor, a0 * 0.6f, a1 * 0.6f);
			if (i < n) p.fita(antes, q, l0 * 0.42, l1 * 0.34, Pincel.misturar(c.miolo, c.corpo, (float) f0), a0, a1);
			antes = q;
		}
	}

	private static double perfil(double f) {
		return 1.05 * Math.sin(Math.PI * Math.pow(f, 0.55)) + 0.02;
	}

	/** A mesma labareda em cor cheia, por baixo da luz: é o que dá cor ao fogo de dia. */
	static void corpo(Pincel p, Vec3 base, Vec3 dir, double comp, double larg, float t, int s, Paleta c, float a) {
		if (a <= 0.02f || comp <= 0.02) return;
		int n = 6;
		Vec3[] b = Pincel.base(dir);
		double vivo = comp * (0.82 + 0.18 * Math.sin(t * 0.9 + s * 2.1));
		Vec3 antes = base;
		for (int i = 1; i <= n; i++) {
			double f0 = (i - 1.0) / n, f1 = (double) i / n;
			Vec3 q = espinha(base, dir, b, vivo, larg * 1.5, t, s, f1);
			p.fita(antes, q, larg * perfil(f0) * 1.25, larg * perfil(f1) * 1.25, Pincel.misturar(c.corpo, c.ponta, (float) f0), a, i == n ? 0 : a);
			antes = q;
		}
	}

	/** Fumaça escura, para o fogo não virar só um clarão. */
	static void fumaca(Pincel p, Vec3 base, Vec3 dir, double comp, double larg, float t, int s, float a) {
		Vec3[] b = Pincel.base(dir);
		Vec3 antes = base;
		for (int i = 1; i <= 4; i++) {
			double f = i / 4.0;
			Vec3 q = espinha(base, dir, b, comp, larg * 1.4, t * 0.6f, s, f);
			p.fita(antes, q, larg * (0.6 + f * 0.6), larg * (0.75 + f * 0.6), 0x120505, a * (float) (1 - f * 0.6), i == 4 ? 0 : a * (float) (1 - f * 0.6));
			antes = q;
		}
	}
}
