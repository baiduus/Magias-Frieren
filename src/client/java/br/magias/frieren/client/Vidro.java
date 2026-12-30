package br.magias.frieren.client;

import java.util.Random;

import net.minecraft.world.phys.Vec3;

/**
 * Uma superfície que racha, voa em cacos e pode se remontar sozinha. O corte em células e o arremesso vieram do
 * shatter-gui (lilaktt, Apache-2.0), reescritos para a geometria do mod.
 */
final class Vidro extends Efeito {
	/** Quebra, remonta de trás para a frente. */
	static final int QUEBRA = 0, REMONTA = 1;
	static final int[] LUNAR = {0x0C1A58, 0x2A48B8, 0xF4F1E6, 0x8CA4FF}, ESCUDO = {0x14408C, 0x3F8CFF, 0xD6EEFF, 0x7FC0FF};
	private static final float RACHA = 5;
	final Vec3 c, dir, u, v;
	final double raio;
	final int modo;
	final int[] tinta;
	private final double[][][] cacos;
	/** Centro, velocidade, eixo e giro de cada caco. */
	private final double[][] voo;

	Vidro(Vec3 c, Vec3 dir, double raio, int quantos, int modo, int[] tinta, int vida) {
		super(vida);
		this.c = c;
		this.dir = dir.normalize();
		this.raio = raio;
		this.modo = modo;
		this.tinta = tinta;
		Vec3[] b = Pincel.base(this.dir);
		u = b[0];
		v = b[1];
		Random r = new Random(Double.hashCode(c.x * 3 + c.z * 7));
		cacos = cortar(quantos, r);
		voo = new double[quantos][];
		for (int i = 0; i < quantos; i++) {
			double x = 0, y = 0;
			for (double[] q : cacos[i]) {
				x += q[0] / cacos[i].length;
				y += q[1] / cacos[i].length;
			}
			double longe = Math.sqrt(x * x + y * y), forca = 0.17 * raio * (0.5 + longe);
			voo[i] = new double[] {x, y, x / Math.max(0.05, longe) * forca * 0.7 + r.nextGaussian() * 0.025, y / Math.max(0.05, longe) * forca * 0.7 + 0.05 + r.nextGaussian() * 0.025, 0.07 + r.nextGaussian() * 0.05, r.nextGaussian(), r.nextGaussian(), r.nextGaussian(), 0.1 + 0.3 * r.nextDouble(), longe};
		}
	}

	/** Células irregulares dentro de um disco de raio 1: cada uma fica com o que está mais perto da sua semente. */
	private static double[][][] cortar(int n, Random r) {
		double[][] s = new double[n][];
		for (int i = 0; i < n; i++) {
			double g = i * 2.39996 + r.nextDouble() * 0.7, d = Math.sqrt((i + 0.3 + 0.5 * r.nextDouble()) / n);
			s[i] = new double[] {Math.cos(g) * d, Math.sin(g) * d};
		}
		double[][][] o = new double[n][][];
		for (int i = 0; i < n; i++) {
			double[][] poli = new double[20][];
			for (int k = 0; k < 20; k++) poli[k] = new double[] {Math.cos(k * Math.TAU / 20), Math.sin(k * Math.TAU / 20)};
			for (int k = 0; k < n; k++) {
				if (k == i) continue;
				double a = s[k][0] - s[i][0], b = s[k][1] - s[i][1];
				poli = aparar(poli, a, b, -(a * (s[k][0] + s[i][0]) + b * (s[k][1] + s[i][1])) / 2);
			}
			o[i] = poli;
		}
		return o;
	}

	private static double[][] aparar(double[][] poli, double a, double b, double c) {
		double[][] cheio = new double[poli.length + 2][];
		int n = 0;
		for (int i = 0; i < poli.length; i++) {
			double[] p = poli[i], q = poli[(i + 1) % poli.length];
			double dp = a * p[0] + b * p[1] + c, dq = a * q[0] + b * q[1] + c;
			if (dp <= 0) cheio[n++] = p;
			if (dp <= 0 != dq <= 0) {
				double t = dp / (dp - dq);
				cheio[n++] = new double[] {p[0] + (q[0] - p[0]) * t, p[1] + (q[1] - p[1]) * t};
			}
		}
		double[][] o = new double[n][];
		for (int i = 0; i < n; i++) o[i] = cheio[i];
		return o;
	}

	private int pintura(double x, double y, float a) {
		// Uma luz redonda acima do centro, como a lua refletida
		double lua = Math.sqrt(x * x + (y - 0.25) * (y - 0.25));
		int cor = Pincel.misturar(tinta[1], tinta[0], (float) Math.clamp(0.5 - y * 0.6, 0, 1));
		return Pincel.cor(Pincel.misturar(tinta[2], cor, (float) Math.clamp((lua - 0.3) * 6, 0, 1)), a);
	}

	private static Vec3 rodar(Vec3 r, Vec3 e, double g) {
		return r.scale(Math.cos(g)).add(e.cross(r).scale(Math.sin(g))).add(e.scale(e.dot(r) * (1 - Math.cos(g))));
	}

	private void forma(Pincel p, float t, boolean cheio) {
		// Para remontar, o filme passa ao contrário e mais depressa no fim
		float q = modo == REMONTA ? (float) (Math.pow(1 - Math.clamp(t / (vida - 7), 0f, 1f), 1.4) * 17) : t;
		float s = Math.max(0, q - RACHA), a = modo == REMONTA ? Math.min(1, t / 4) * some(t, vida - 5, vida) : some(t, vida * 0.55f, vida);
		if (a <= 0.02f) return;
		double e = (1 - Math.exp(-0.09 * s)) / 0.09;
		for (int i = 0; i < cacos.length; i++) {
			double[] w = voo[i];
			double[][] k = cacos[i];
			if (k.length < 3) continue;
			double solta = 1 - 0.055 * Pincel.suave(q / RACHA * 1.8f - (float) w[9]);
			Vec3 m = c.add(u.scale(w[0] * raio + w[2] * e)).add(v.scale(w[1] * raio + w[3] * e)).add(dir.scale(w[4] * e)).add(0, -0.0085 * s * s, 0), eixo = new Vec3(w[5], w[6], w[7]).normalize();
			Vec3[] z = new Vec3[k.length];
			for (int j = 0; j < k.length; j++) z[j] = m.add(rodar(u.scale((k[j][0] - w[0]) * raio * solta).add(v.scale((k[j][1] - w[1]) * raio * solta)), eixo, w[8] * s));
			if (cheio) {
				for (int j = 1; j + 1 < k.length; j += 2) {
					int f = Math.min(j + 2, k.length - 1);
					p.quad(z[0], pintura(k[0][0], k[0][1], a * 0.8f), z[j], pintura(k[j][0], k[j][1], a * 0.8f), z[j + 1], pintura(k[j + 1][0], k[j + 1][1], a * 0.8f), z[f], pintura(k[f][0], k[f][1], a * 0.8f));
				}
				// O reflexo passa pelo caco enquanto ele vira
				float r = (float) Math.pow(Math.abs(Math.sin(w[8] * s * 1.4 + i)), 9) * a * 0.8f;
				if (r > 0.05f) p.quad(z[0], Pincel.cor(0xFFFFFF, r), z[1], Pincel.cor(0xFFFFFF, 0), z[2], Pincel.cor(0xFFFFFF, r), z[k.length - 1], Pincel.cor(0xFFFFFF, 0));
			}
			for (int j = 0; j < k.length; j++) {
				Vec3 y = z[(j + 1) % k.length];
				if (cheio) p.barra(z[j], y, 0.007, 0.007, 0xF6F9FF, a, a);
				else p.fita(z[j], y, 0.045, 0.045, tinta[3], a * 0.5f, a * 0.5f);
			}
		}
		if (cheio) return;
		float estalo = modo == REMONTA ? Math.max(0, 1 - Math.abs(t - vida + 7) / 4) : some(q, RACHA, RACHA + 7) * Math.min(1, q / RACHA);
		p.brilho(c, raio * 2, tinta[3], estalo * 0.8f);
	}

	@Override
	void luz(Pincel p, float t, float pt) {
		forma(p, t, false);
	}

	@Override
	void sombraDepois(Pincel p, float t, float pt) {
		forma(p, t, true);
	}
}
