package br.magias.frieren.client;

import java.util.Random;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Vazio Roxo a 200%: a esfera acima da cabeça encolhe até sumir e depois apaga tudo em volta de quem a criou. */
final class RoxoCeu extends Efeito {
	/** Tick da explosão, igual ao do servidor. */
	static final int ESTOURA = 10;
	private static final Vec3 X = new Vec3(1, 0, 0);
	private static final Vec3 Z = new Vec3(0, 0, 1);
	private static final Vec3 CIMA = new Vec3(0, 1, 0);
	private static final int ANEIS = 14, GOMOS = 28;
	final Vec3 c;
	final double raio;
	final double tamanho;
	double solo = Double.NaN;

	RoxoCeu(int dono, Vec3 c, double raio, double tamanho) {
		super(96);
		this.c = c;
		this.raio = raio;
		this.tamanho = tamanho;
		Cinematica.comecar(dono, Cinematica.ROXO_CEU, 64);
	}

	private double cresce(float s) {
		return raio * Pincel.suave(s / 15) * (1 + 0.012 * Math.sin(s * 1.9));
	}

	/** Metade do círculo que a esfera desenha no chão. */
	private double noChao(double r) {
		double h = c.y - solo;
		return r > h ? Math.sqrt(r * r - h * h) : 0;
	}

	@Override
	void tick(ClientLevel n) {
		if (Double.isNaN(solo)) {
			double y = Cortes.chao(n, c.x, c.y - 3, c.z, 24);
			solo = Double.isNaN(y) ? c.y - 200 : y;
		}
		if (idade < ESTOURA) {
			Tremor.vinheta(0x000000, 0.75f);
			return;
		}
		if (idade == ESTOURA) {
			Tremor.bater(c, 1, 120);
			Tremor.clarear(c, 0xF3E6FF, 1, 120);
			Tremor.impacto(c);
		}
		if (idade < ESTOURA + 34) Tremor.bater(c, 0.13, 90);
		double r = noChao(cresce(idade - ESTOURA));
		var g = n.getRandom();
		if (r > 0 && idade < ESTOURA + 40) for (int i = 0; i < 9; i++) {
			double a = g.nextDouble() * Math.TAU;
			Vec3 q = new Vec3(c.x + Math.cos(a) * r, solo, c.z + Math.sin(a) * r);
			EfeitosJujutsu.detritos(n, q, 1.6, 6);
			n.addParticle(ParticleTypes.REVERSE_PORTAL, q.x, q.y + g.nextDouble() * 4, q.z, 0, 0.2, 0);
		}
	}

	private Vec3 em(double r, double a, double el) {
		return c.add(Math.cos(a) * Math.cos(el) * r, Math.sin(el) * r, Math.sin(a) * Math.cos(el) * r);
	}

	private void casca(Pincel p, double r, int alto, int baixo, float a) {
		for (int i = 0; i < ANEIS; i++) {
			double e0 = -Math.PI / 2 + i * Math.PI / ANEIS, e1 = e0 + Math.PI / ANEIS;
			int c0 = Pincel.cor(Pincel.misturar(baixo, alto, (float) i / ANEIS), a), c1 = Pincel.cor(Pincel.misturar(baixo, alto, (i + 1f) / ANEIS), a);
			for (int j = 0; j < GOMOS; j++) {
				double a0 = j * Math.TAU / GOMOS, a1 = (j + 1) * Math.TAU / GOMOS;
				p.quad(em(r, a0, e0), c0, em(r, a1, e0), c0, em(r, a1, e1), c1, em(r, a0, e1), c1);
			}
		}
	}

	@Override
	void sombra(Pincel p, float t, float pt) {
		float s = t - ESTOURA;
		if (s < 0) {
			p.brilho(c, tamanho * 3 * (1 - t / ESTOURA) + 0.6, 0x0B0018, 0.9f);
			return;
		}
		double r = cresce(s);
		float a = some(s, 26, 50);
		if (!Double.isNaN(solo)) {
			// O chão fica queimado por mais tempo que a luz
			double q = noChao(r);
			Vec3 o = new Vec3(c.x, solo + 0.05, c.z);
			float b = some(s, 50, 84);
			p.anel(o, X, Z, 0, q * 0.75, 0x0C0214, 0.92f * b, 0.85f * b, 0, Math.TAU);
			p.anel(o, X, Z, q * 0.75, q * 1.04, 0x0C0214, 0.85f * b, 0, 0, Math.TAU);
		}
		if (a > 0) casca(p, r, 0x5A18B8, 0x16002E, 0.55f * a);
	}

	@Override
	void luz(Pincel p, float t, float pt) {
		Random g = new Random(8);
		if (t < ESTOURA) {
			// Silêncio: tudo é sugado para um ponto
			float q = t / ESTOURA;
			double r = tamanho * Math.pow(1 - q, 1.6) + 0.12;
			EfeitosJujutsu.orbe(p, c, r, 0x8A2BFF, 0xE9CCFF, 1, t * 3, 14, 2.4);
			for (int i = 0; i < 60; i++) {
				double el = Math.asin(g.nextDouble() * 2 - 1), a = g.nextDouble() * Math.TAU, d = (3 + g.nextDouble() * 13) * (1 - q) + 0.3;
				p.fita(em(d + 1.5, a, el), em(d, a, el), 0.004, 0.06, i % 3 == 0 ? 0x5FA0FF : i % 3 == 1 ? 0xFF5A6A : 0xFFFFFF, 0, q);
			}
			return;
		}
		float s = t - ESTOURA;
		double r = cresce(s);
		float a = some(s, 24, 48);
		if (s < 20) p.fita(c.add(0, -60, 0), c.add(0, 110, 0), 5 * some(s, 0, 20), 3 * some(s, 0, 20), 0xC48CFF, some(s, 4, 20), 0);
		if (a <= 0) return;
		p.brilho(c, r * 0.95, 0x7A1FE0, 0.4f * a);
		p.brilho(c, raio * 0.5 * some(s, 0, 34), 0xFFFFFF, 0.9f * some(s, 2, 30));
		Vec3[] cam = Pincel.base(c.subtract(p.cam).normalize());
		p.anel(c, cam[0], cam[1], r * 0.8, r, 0xE3C2FF, 0, 0.9f * a, 0, Math.TAU);
		p.anel(c, cam[0], cam[1], r, r * 1.09, 0x8A2BFF, 0.9f * a, 0, 0, Math.TAU);
		// Azul e Vermelho ainda correm pela superfície, sem se misturar
		for (int k = 0; k < 6; k++) {
			Vec3 ant = null;
			for (int i = 0; i <= 26; i++) {
				double f = i / 26.0;
				Vec3 q = em(r * 1.005, k * Math.TAU / 6 + f * 4.5 + t * 0.07, (f - 0.5) * 2.9);
				float b = a * (float) Math.sin(f * Math.PI);
				if (ant != null) p.fita(ant, q, 0.55 * Math.sin(f * Math.PI) + 0.02, 0.55 * Math.sin(f * Math.PI) + 0.02, k % 2 == 0 ? 0x3F8CFF : 0xFF3A4A, b * 0.8f, b * 0.8f);
				ant = q;
			}
		}
		Random h = new Random((long) (t / 2) * 91L);
		for (int i = 0; i < 16; i++) {
			double a0 = h.nextDouble() * Math.TAU, el = h.nextGaussian() * 0.6;
			EfeitosJujutsu.faisca(p, em(r, a0, el), em(r * 1.03, a0 + h.nextGaussian() * 0.5, el + h.nextGaussian() * 0.4), h, 0.11, i % 2 == 0 ? 0xF0DCFF : 0xFF8AD8, a, false);
		}
		if (!Double.isNaN(solo)) {
			Vec3 q = new Vec3(c.x, solo + 0.12, c.z);
			double b = noChao(r);
			if (b > 0) {
				p.anel(q, X, Z, b * 0.93, b, 0xE9CCFF, 0, a, 0, Math.TAU);
				p.anel(q, X, Z, b, b + 2.2, 0x9A3DFF, a, 0, 0, Math.TAU);
			}
			for (int k = 0; k < 3; k++) {
				double o = Pincel.suave((s - 5 - k * 4) / 30) * raio * (2 - k * 0.3);
				if (s > 5 + k * 4) p.anel(q, X, Z, o, o + 1.6, k == 0 ? 0xFFFFFF : 0xB06BFF, some(s, 8, 36) * 0.8f, 0, 0, Math.TAU);
			}
			// O que sobrou do chão sobe em riscos
			for (int i = 0; i < 46; i++) {
				double an = g.nextDouble() * Math.TAU, d = Math.sqrt(g.nextDouble()) * b, alto = (s * (0.25 + g.nextDouble() * 0.4) + g.nextDouble() * 8) % 14;
				Vec3 e = q.add(Math.cos(an) * d, alto, Math.sin(an) * d);
				p.fita(e, e.add(CIMA.scale(1.6)), 0.06, 0.005, i % 3 == 0 ? 0xFFFFFF : 0xB47BFF, a * (float) (1 - alto / 14), 0);
			}
		}
	}
}
