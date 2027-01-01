package br.magias.frieren.client;

import java.util.Random;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.world.phys.Vec3;

/** Desenha luz e sombra no mundo com geometria pura: fitas, anéis, brilhos e círculos mágicos. */
public final class Pincel {
	private final PoseStack.Pose pose;
	private final VertexConsumer vc;
	public final Vec3 cam;

	public Pincel(PoseStack.Pose pose, VertexConsumer vc, Vec3 cam) {
		this.pose = pose;
		this.vc = vc;
		this.cam = cam;
	}

	public static int cor(int rgb, float alfa) {
		return ((int) (Math.clamp(alfa, 0f, 1f) * 255) << 24) | (rgb & 0xFFFFFF);
	}

	public static int misturar(int a, int b, float t) {
		int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
		int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
		int z = (int) ((a & 255) * (1 - t) + (b & 255) * t);
		return (r << 16) | (g << 8) | z;
	}

	/** Sobe rápido e assenta devagar. */
	public static float suave(float t) {
		t = Math.clamp(t, 0f, 1f);
		return 1 - (1 - t) * (1 - t) * (1 - t);
	}

	private void vertice(Vec3 p, int cor) {
		vc.addVertex(pose, (float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z)).setColor(cor);
	}

	public void quad(Vec3 a, int ca, Vec3 b, int cb, Vec3 c, int cc, Vec3 d, int cd) {
		vertice(a, ca);
		vertice(b, cb);
		vertice(c, cc);
		vertice(d, cd);
	}

	/** Vetor lateral de um segmento, sempre de frente para a câmera. */
	private Vec3 lado(Vec3 a, Vec3 b) {
		Vec3 l = b.subtract(a).cross(a.lerp(b, 0.5).subtract(cam));
		return l.lengthSqr() < 1.0e-9 ? new Vec3(0, 1, 0) : l.normalize();
	}

	/** Fita luminosa: forte no centro e transparente nas bordas. */
	public void fita(Vec3 a, Vec3 b, double la, double lb, int rgb, float alfaA, float alfaB) {
		Vec3 l = lado(a, b);
		int ca = cor(rgb, alfaA);
		int cb = cor(rgb, alfaB);
		int zero = cor(rgb, 0);
		quad(a, ca, b, cb, b.add(l.scale(lb)), zero, a.add(l.scale(la)), zero);
		quad(a, ca, b, cb, b.add(l.scale(-lb)), zero, a.add(l.scale(-la)), zero);
	}

	/** Fita de cor cheia, sem degradê lateral. */
	public void barra(Vec3 a, Vec3 b, double la, double lb, int rgb, float alfaA, float alfaB) {
		Vec3 l = lado(a, b);
		quad(a.add(l.scale(-la)), cor(rgb, alfaA), b.add(l.scale(-lb)), cor(rgb, alfaB), b.add(l.scale(lb)), cor(rgb, alfaB), a.add(l.scale(la)), cor(rgb, alfaA));
	}

	/** Brilho redondo voltado para a câmera. */
	public void brilho(Vec3 c, double raio, int rgb, float alfa) {
		Vec3 n = c.subtract(cam);
		if (n.lengthSqr() < 1.0e-6) return;
		Vec3[] b = base(n.normalize());
		disco(c, b[0], b[1], raio, rgb, alfa, 0);
	}

	/** Clarão de impacto: um brilho que se achata no chão, que fica "desce" blocos abaixo do centro, em vez de ser cortado por ele. */
	public void clarao(Vec3 c, double raio, double desce, int rgb, float alfa) {
		Vec3 n = c.subtract(cam);
		if (n.lengthSqr() < 1.0e-6) return;
		Vec3[] b = base(n.normalize());
		int m = 32, cc = cor(rgb, alfa), cb = cor(rgb, 0);
		Vec3 antes = null;
		for (int i = 0; i <= m; i++) {
			double g = i % m * Math.TAU / m, cai = -(b[0].y * Math.cos(g) + b[1].y * Math.sin(g));
			Vec3 q = ponto(c, b[0], b[1], cai * raio > desce ? desce / cai : raio, g);
			if (antes != null) quad(c, cc, antes, cb, q, cb, q, cb);
			antes = q;
		}
	}

	public void disco(Vec3 c, Vec3 u, Vec3 v, double raio, int rgb, float centro, float borda) {
		int n = 16;
		int cc = cor(rgb, centro);
		int cb = cor(rgb, borda);
		for (int i = 0; i < n; i += 2) {
			quad(c, cc, ponto(c, u, v, raio, i * Math.TAU / n), cb, ponto(c, u, v, raio, (i + 1) * Math.TAU / n), cb, ponto(c, u, v, raio, (i + 2) * Math.TAU / n), cb);
		}
	}

	public static Vec3[] base(Vec3 n) {
		Vec3 ref = Math.abs(n.y) > 0.98 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
		Vec3 u = ref.cross(n).normalize();
		return new Vec3[] {u, n.cross(u).normalize()};
	}

	public static Vec3 ponto(Vec3 c, Vec3 u, Vec3 v, double r, double a) {
		double x = Math.cos(a) * r;
		double y = Math.sin(a) * r;
		return new Vec3(c.x + u.x * x + v.x * y, c.y + u.y * x + v.y * y, c.z + u.z * x + v.z * y);
	}

	public void anel(Vec3 c, Vec3 u, Vec3 v, double r0, double r1, int rgb, float a0, float a1, double inicio, double arco) {
		int n = Math.max(4, (int) (48 * arco / Math.TAU));
		int c0 = cor(rgb, a0);
		int c1 = cor(rgb, a1);
		Vec3 p0 = ponto(c, u, v, r0, inicio);
		Vec3 p1 = ponto(c, u, v, r1, inicio);
		for (int i = 1; i <= n; i++) {
			double a = inicio + arco * i / n;
			Vec3 q0 = ponto(c, u, v, r0, a);
			Vec3 q1 = ponto(c, u, v, r1, a);
			quad(p0, c0, q0, c0, q1, c1, p1, c1);
			p0 = q0;
			p1 = q1;
		}
	}

	/** Onda de choque: um anel vivo, de grossura desigual e com uma abertura, como uma pincelada. */
	public void onda(Vec3 c, Vec3 u, Vec3 v, double r0, double r1, int rgb, float a0, float a1) {
		if (r0 < 0.02) {
			anel(c, u, v, r0, r1, rgb, a0, a1, 0, Math.TAU);
			return;
		}
		int n = 64;
		double s = (rgb % 97) * 0.37 + Math.abs(c.x + c.z) % 7, vao = s * 2.1 % Math.TAU;
		Vec3 p0 = null, p1 = null;
		int c0 = 0, c1 = 0;
		for (int i = 0; i <= n; i++) {
			double g = i % n * Math.TAU / n, q = 0.5 + 0.28 * Math.sin(g * 2 + s) + 0.22 * Math.sin(g * 5 - s * 2), longe = Math.abs(g - vao);
			longe = Math.min(longe, Math.TAU - longe);
			double larg = (r1 - r0) * (0.4 + 1.1 * q) * Math.clamp((longe - 0.16) / 0.5, 0, 1), r = r0 * (1 + 0.02 * Math.sin(g * 3 + s));
			float f = (float) (0.45 + 0.55 * q);
			Vec3 q0 = ponto(c, u, v, r, g), q1 = ponto(c, u, v, r + larg, g);
			int k0 = cor(rgb, a0 * f), k1 = cor(rgb, a1 * f);
			if (p0 != null) quad(p0, c0, q0, k0, q1, k1, p1, c1);
			p0 = q0;
			p1 = q1;
			c0 = k0;
			c1 = k1;
		}
	}

	/** Traço dentro do plano do círculo. */
	private void traco(Vec3 a, Vec3 b, Vec3 n, double largura, int cor) {
		Vec3 l = b.subtract(a).cross(n);
		if (l.lengthSqr() < 1.0e-9) return;
		l = l.normalize().scale(largura);
		quad(a.subtract(l), cor, b.subtract(l), cor, b.add(l), cor, a.add(l), cor);
	}

	/**
	 * Círculo mágico completo. O progresso (0 a 1) desenha as linhas aos poucos.
	 */
	public void circulo(Vec3 c, Vec3 normal, double raio, int rgb, float alfa, double giro, float progresso, long semente) {
		if (alfa <= 0.01f || progresso <= 0.01f || raio <= 0.01) return;
		Vec3 n = normal.normalize();
		Vec3[] b = base(n);
		Vec3 u = b[0];
		Vec3 v = b[1];
		int claro = misturar(rgb, 0xFFFFFF, 0.55f);
		// O círculo nunca fecha: sobra uma abertura, com um selo pequeno fora de alinhamento nela
		double arco = Math.TAU * Math.min(0.94, progresso * 1.25);
		if (progresso > 0.8f) {
			Vec3 selo = ponto(c, u, v, raio * 1.02, giro - Math.TAU * 0.03);
			anel(selo, u, v, raio * 0.035, raio * 0.05, claro, alfa, alfa, giro * 2, Math.TAU * 0.8);
			traco(ponto(selo, u, v, raio * 0.085, giro + 0.7), ponto(selo, u, v, raio * 0.085, giro + 3.5), n, raio * 0.007, cor(claro, alfa));
		}
		// Anéis externos com halo
		anel(c, u, v, raio * 0.965, raio, claro, alfa, alfa, giro, arco);
		anel(c, u, v, raio, raio * 1.12, rgb, alfa * 0.55f, 0, giro, arco);
		anel(c, u, v, raio * 0.80, raio * 0.965, rgb, alfa * 0.05f, alfa * 0.28f, giro, arco);
		anel(c, u, v, raio * 0.775, raio * 0.80, claro, alfa * 0.9f, alfa * 0.9f, -giro, arco);
		// Runas entre os anéis
		Random r = new Random(semente);
		int runas = 18;
		int visiveis = (int) (runas * Math.min(1, progresso * 1.2));
		for (int i = 0; i < runas; i++) {
			double a = giro * 0.7 + i * Math.TAU / runas;
			Vec3 centro = ponto(c, u, v, raio * 0.883, a);
			Vec3 radial = centro.subtract(c).normalize();
			Vec3 tang = n.cross(radial);
			for (int k = 0; k < 3; k++) {
				double x0 = (r.nextInt(3) - 1) * 0.032 * raio;
				double y0 = (r.nextInt(3) - 1) * 0.045 * raio;
				double x1 = (r.nextInt(3) - 1) * 0.032 * raio;
				double y1 = (r.nextInt(3) - 1) * 0.045 * raio;
				if (i >= visiveis) continue;
				traco(centro.add(tang.scale(x0)).add(radial.scale(y0)), centro.add(tang.scale(x1)).add(radial.scale(y1)), n, raio * 0.008, cor(claro, alfa));
			}
		}
		// Estrela de seis pontas girando ao contrário
		float estrela = Math.clamp(progresso * 1.6f - 0.4f, 0f, 1f);
		if (estrela > 0) {
			for (int i = 0; i < 6; i++) {
				Vec3 p0 = ponto(c, u, v, raio * 0.775, -giro + i * Math.TAU / 6);
				Vec3 p1 = ponto(c, u, v, raio * 0.775, -giro + (i + 2) * Math.TAU / 6);
				traco(p0, p0.lerp(p1, estrela), n, raio * 0.011, cor(claro, alfa * 0.9f));
				anel(p0, u, v, raio * 0.05, raio * 0.068, claro, alfa * estrela, alfa * estrela, 0, Math.TAU);
			}
			anel(c, u, v, raio * 0.385, raio * 0.405, claro, alfa * estrela, alfa * estrela, giro, Math.TAU);
			for (int i = 0; i < 12; i++) {
				double a = giro * 1.6 + i * Math.TAU / 12;
				traco(ponto(c, u, v, raio * (i % 3 == 0 ? 0.26 : 0.32), a), ponto(c, u, v, raio * 0.385, a), n, raio * 0.008, cor(claro, alfa * estrela * 0.8f));
			}
			for (int i = 0; i < 4; i++) {
				double a = giro * 1.6 + i * Math.TAU / 4;
				traco(ponto(c, u, v, raio * 0.24, a), ponto(c, u, v, raio * 0.24, a + Math.TAU / 4), n, raio * 0.009, cor(claro, alfa * estrela));
			}
		}
		disco(c, u, v, raio * 0.8, rgb, alfa * 0.22f, alfa * 0.02f);
	}
}
