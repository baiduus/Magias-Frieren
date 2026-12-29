package br.magias.frieren.client;

import net.minecraft.world.phys.Vec3;

/**
 * A mão com dedos: palma, quatro dedos de três falanges e o polegar. Medidas em pixels do modelo, a partir do pulso;
 * +y segue o braço, -z é a frente dele. A pose tem nove números: quanto cada dedo dobra (polegar, indicador, médio,
 * anelar, mínimo), quanto eles se abrem, o giro da mão, a dobra do pulso e se o médio cruza por trás do indicador.
 */
final class Dedos {
	static final int NUMEROS = 9;
	private static final double[] COMP = {2.05, 2.3, 2.1, 1.65}, ONDE = {1.17, 0.4, -0.38, -1.14}, FALANGE = {0.42, 0.32, 0.26}, DOBRA = {82, 98, 62};

	private Dedos() {
	}

	private static Vec3 virar(Vec3 a, Vec3 b, double graus) {
		double g = Math.toRadians(graus);
		return a.scale(Math.cos(g)).add(b.scale(Math.sin(g)));
	}

	/** Peça que afina: l é o comprimento, t a largura e n a espessura, do lado da palma. */
	private static void peca(Maos.Face f, Vec3 o, Vec3 l, Vec3 t, Vec3 n, double comp, double w0, double w1, double h0, double h1, int dedo, int parte) {
		Vec3 z = o.add(l.scale(comp));
		Vec3 a0 = o.add(t.scale(w0)).add(n.scale(h0)), a1 = o.subtract(t.scale(w0)).add(n.scale(h0)), a2 = o.subtract(t.scale(w0)).subtract(n.scale(h0)), a3 = o.add(t.scale(w0)).subtract(n.scale(h0));
		Vec3 b0 = z.add(t.scale(w1)).add(n.scale(h1)), b1 = z.subtract(t.scale(w1)).add(n.scale(h1)), b2 = z.subtract(t.scale(w1)).subtract(n.scale(h1)), b3 = z.add(t.scale(w1)).subtract(n.scale(h1));
		f.quad(a0, a1, b1, b0, n, dedo, parte);
		f.quad(a2, a3, b3, b2, n.scale(-1), dedo, parte);
		f.quad(a3, a0, b0, b3, t, dedo, parte);
		f.quad(a1, a2, b2, b1, t.scale(-1), dedo, parte);
		f.quad(b0, b1, b2, b3, l, dedo, parte);
		f.quad(a0, a3, a2, a1, l.scale(-1), dedo, parte);
	}

	/** lado: 1 para a mão direita, -1 para a esquerda. */
	static void montar(float[] o, int lado, Maos.Face f) {
		Vec3 y = new Vec3(0, 1, 0), dentro = new Vec3(lado, 0, 0), tras = new Vec3(0, 0, 1);
		// Com giro 0 a palma olha para o corpo; com 90 ela olha para baixo quando o braço aponta para a frente
		Vec3 n0 = virar(dentro, tras, o[6]), t = virar(tras.scale(-1), dentro, o[6]);
		Vec3 l = virar(y, n0.scale(-1), o[7]), n = virar(n0, y, o[7]);
		Vec3 pulso = new Vec3(0, -0.25, 0);
		peca(f, pulso, l, t, n, 1.05, 1.42, 1.62, 0.95, 0.86, 0, 0);
		peca(f, pulso.add(l.scale(1.05)), l, t, n, 1.05, 1.62, 1.56, 0.86, 0.66, 0, 1);
		// A almofada da base do polegar
		peca(f, pulso.add(l.scale(0.25)).add(t.scale(0.95)).add(n.scale(0.45)), l, t, n, 1.2, 0.55, 0.42, 0.55, 0.4, 0, 1);
		Vec3 no = pulso.add(l.scale(2.0));
		for (int d = 0; d < 4; d++) {
			double leque = (1.5 - d) * 8.5 * o[5], fecha = o[d + 1], grosso = d == 3 ? 0.31 : 0.355;
			Vec3 x = no.add(t.scale(ONDE[d])).subtract(l.scale(d == 3 ? 0.18 : d == 0 ? 0.05 : 0));
			if (d == 0) leque -= 13 * o[8];
			if (d == 1) {
				leque += 17 * o[8];
				x = x.subtract(n.scale(0.42 * o[8]));
			}
			Vec3 dir = virar(l, t, leque), lat = virar(t, l, -leque), palma = n;
			for (int j = 0; j < 3; j++) {
				double g = DOBRA[j] * fecha;
				Vec3 novo = virar(dir, palma, g);
				palma = virar(palma, dir, -g);
				dir = novo;
				double c = COMP[d] * FALANGE[j], w = grosso * (1 - 0.07 * j);
				peca(f, x.subtract(dir.scale(0.08)), dir, lat, palma, c + 0.1, w, w * (j == 2 ? 0.78 : 0.96), w * 0.98, w * (j == 2 ? 0.66 : 0.92), d + 1, j);
				x = x.add(dir.scale(c));
				if (j == 2) {
					// Unha
					peca(f, x.subtract(dir.scale(c * 0.55)).subtract(palma.scale(w * 0.74)), dir, lat, palma, c * 0.5, w * 0.6, w * 0.5, 0.07, 0.05, 5, 0);
				}
			}
		}
		// Polegar: aberto aponta para fora e para a frente; fechado deita por cima dos dedos
		double p = o[0];
		Vec3 x = pulso.add(l.scale(0.55)).add(t.scale(1.35)).add(n.scale(0.35));
		Vec3 dir = l.scale(0.72 + 0.35 * p).add(t.scale(0.75 - 0.75 * p)).add(n.scale(0.15 + 0.75 * p)).normalize();
		Vec3 fim = l.scale(0.95 - 0.55 * p).add(t.scale(0.35 - 1.25 * p)).add(n.scale(0.1 + 0.35 * p)).normalize();
		Vec3 costas = n.subtract(dir.scale(n.dot(dir)));
		costas = costas.lengthSqr() < 0.01 ? t : costas.normalize();
		peca(f, x, dir, dir.cross(costas).normalize(), costas, 1.25, 0.46, 0.4, 0.44, 0.38, 4, 0);
		x = x.add(dir.scale(1.15));
		costas = n.subtract(fim.scale(n.dot(fim))).normalize();
		peca(f, x, fim, fim.cross(costas).normalize(), costas, 1.15, 0.4, 0.28, 0.38, 0.26, 4, 1);
		peca(f, x.add(fim.scale(0.6)).subtract(costas.scale(0.29)), fim, fim.cross(costas).normalize(), costas, 0.5, 0.25, 0.2, 0.07, 0.05, 5, 0);
	}

	/** Pose da mão numa animação, no tick t. Cada troca leva dois ticks e meio. */
	static float[] em(String nome, boolean direita, float t) {
		float[] s = new float[NUMEROS];
		float[] q = MaosPoses.QUADROS[0];
		for (int i = 0; i < MaosPoses.NOMES.length; i++) if (MaosPoses.NOMES[i].equals(nome)) q = MaosPoses.QUADROS[i];
		int passo = 1 + 2 * NUMEROS, base = direita ? 1 : 1 + NUMEROS;
		for (int j = 0; j < NUMEROS; j++) s[j] = q[base + j];
		for (int k = passo; k < q.length; k += passo) {
			float f = Math.clamp((t - q[k]) / 2.5f, 0f, 1f);
			f = f * f * (3 - 2 * f);
			for (int j = 0; j < NUMEROS; j++) s[j] += (q[k + base + j] - s[j]) * f;
		}
		return s;
	}
}
