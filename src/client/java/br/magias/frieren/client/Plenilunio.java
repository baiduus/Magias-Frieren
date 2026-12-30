package br.magias.frieren.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** O domínio da Naiara: noite sem fim, um mar que espelha tudo e uma lua que desce até tocá-lo. */
final class Plenilunio {
	/** Os mesmos tempos de Mares.java, contados desde o começo da cena. */
	static final int ABRE = 80, MARE = 45, TOQUE = 320;
	private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);

	private Plenilunio() {
	}

	private static float fase(float t, float a, float b) {
		float q = Math.clamp((t - a) / (b - a), 0f, 1f);
		return q * q * (3 - 2 * q);
	}

	private static float some(float t, float a, float b) {
		return 1 - Math.clamp((t - a) / (b - a), 0f, 1f);
	}

	static void tick(Dominio d, ClientLevel n, int t) {
		var r = n.getRandom();
		if (t == ABRE) {
			Tremor.bater(d.c, 0.8, d.raio * 3);
			Tremor.clarear(d.c, 0xDCE6FF, 1, d.raio * 3);
		}
		if (t > ABRE && t < TOQUE && (t - ABRE) % MARE == 15) Tremor.bater(d.c, 0.35, d.raio * 2);
		if (t > TOQUE - 40 && t < TOQUE) Tremor.bater(d.c, 0.08, d.raio * 2);
		if (t == TOQUE) {
			Tremor.bater(d.c, 1, d.raio * 3);
			Tremor.clarear(d.c, 0xFFFFFF, 1, d.raio * 3);
		}
		if (t > ABRE && d.mar != null && d.fim < 0) {
			d.mar.passo();
			// Tudo o que anda sobre o mar deixa ondas; quem fica parado quase não mexe nele
			for (Entity e : n.entitiesForRendering()) {
				Vec3 q = e.position().subtract(d.c);
				if (q.horizontalDistance() > d.raio * 0.95 || Math.abs(q.y) > 1.2) continue;
				double anda = new Vec3(e.getX() - e.xo, e.getY() - e.yo, e.getZ() - e.zo).length();
				if ((t + e.getId()) % 3 == 0 && anda > 0.03) d.mar.bater(q.x, q.z, 0.8, -Math.min(0.32, 0.08 + anda * 0.6));
				else if ((t + e.getId()) % 24 == 0) d.mar.bater(q.x, q.z, 0.7, -0.07);
			}
			if (t % 7 == 0) d.mar.bater((r.nextDouble() - 0.5) * d.raio * 1.3, (r.nextDouble() - 0.5) * d.raio * 1.3, 0.7, -0.12);
			if (t < TOQUE && (t - ABRE) % MARE == 15) d.mar.bater(0, 0, 2.4, 0.8);
			if (t == TOQUE) d.mar.bater(d.f.x * 7.5, d.f.z * 7.5, 5, -1.7);
		}
		if (t > 20) for (int i = 0; i < 3; i++) {
			double g = r.nextDouble() * Math.TAU, q = Math.sqrt(r.nextDouble()) * (t < ABRE ? 3 : d.raio * 0.9);
			n.addParticle(ParticleTypes.END_ROD, d.c.x + Math.cos(g) * q, d.c.y + 0.1, d.c.z + Math.sin(g) * q, 0, 0.035, 0);
		}
	}

	/** Onde a lua está e o tamanho dela: nas mãos, no céu e, no fim, dentro do mar. */
	private static Vec3 onde(Dominio d, float t) {
		double cai = Math.pow(fase(t, TOQUE - 62, TOQUE), 1.6);
		return d.c.add(d.f.scale(13.5 - 6 * cai)).add(0, 11.5 - 9.5 * cai + 0.25 * Math.sin(t * 0.04), 0);
	}

	private static double tamanho(float t) {
		return 4.2 * Pincel.suave((t - ABRE) / 14) + 2 * fase(t, TOQUE - 62, TOQUE);
	}

	private static Vec3 maos(Dominio d, float t, float pt) {
		Entity e = Naiara.entidade(d.dono);
		Vec3 pes = e == null ? d.c : e.getPosition(pt);
		return pes.add(d.f.scale(0.62 * (1 - fase(t, 36, 60)))).add(0, 1.32 + 1.5 * fase(t, 36, 74), 0);
	}

	static void sombra(Dominio d, Pincel p, float t, float pt, float v) {
		if (t < ABRE) {
			d.chao(p, 6.5 * fase(t, 14, ABRE) * v, 0x060C30, 0.93f, 0);
			return;
		}
		double r = d.raio * Pincel.suave((t - ABRE) / 10);
		float claro = fase(t, TOQUE - 1, TOQUE + 2) * some(t, TOQUE + 6, TOQUE + 24), racha = d.fim < 0 ? 0 : fase(t, d.fim, d.fim + 22);
		d.cupula(p, r, Pincel.misturar(0x02030E, 0xFFFFFF, claro), Pincel.misturar(0x1C2E78, 0xDCE8FF, claro), d.fim < 0 ? 0.98f : v, 1, racha);
		if (d.fim >= 0) return;
		d.chao(p, r, Pincel.misturar(0x08123E, 0xF2F6FF, claro), 0.96f, 0.96f);
		d.mar.desenhar(p, d.c.add(0, 0.09, 0), r * 0.98, onde(d, t), Pincel.misturar(0x0A1848, 0xE8EEFF, claro), Pincel.misturar(0x5C86E8, 0xFFFFFF, claro), 0xF6F8FF, 0.94f, pt);
		// O reflexo da lua, deitado no mar
		Vec3 o = onde(d, t);
		double longe = Math.min(r * 0.8, o.subtract(d.c).horizontalDistance());
		p.disco(d.c.add(d.f.scale(longe)).add(0, 0.05, 0), d.l, d.f, tamanho(t) * 0.95, 0xAEBEFF, 0.75f, 0);
	}

	private static void mare(Dominio d, Pincel p, float t, float v, boolean cheio) {
		float s = (t - ABRE - 15) % MARE;
		if (t < ABRE + 15 || s > 26) return;
		double r = 1.5 + (d.raio - 2) * Pincel.suave(s / 24), h = 2.1 * Math.sin(Math.PI * Math.min(1, 0.1 + s / 28));
		float a = some(s, 16, 26) * v;
		int n = 44;
		for (int i = 0; i < n; i++) {
			double g0 = i * Math.TAU / n, g1 = (i + 1) * Math.TAU / n;
			double h0 = h * (0.85 + 0.15 * Math.sin(g0 * 9 + t * 0.2)), h1 = h * (0.85 + 0.15 * Math.sin(g1 * 9 + t * 0.2));
			Vec3 f0 = new Vec3(Math.cos(g0), 0, Math.sin(g0)), f1 = new Vec3(Math.cos(g1), 0, Math.sin(g1));
			Vec3 b0 = d.c.add(f0.scale(r - 2)).add(0, 0.05, 0), b1 = d.c.add(f1.scale(r - 2)).add(0, 0.05, 0), t0 = d.c.add(f0.scale(r)).add(0, h0, 0), t1 = d.c.add(f1.scale(r)).add(0, h1, 0);
			if (cheio) {
				int fundo = Pincel.cor(0x10308C, a * 0.8f), meio = Pincel.cor(0x3C86EC, a * 0.85f), crista = Pincel.cor(0xF0F8FF, a);
				Vec3 m0 = b0.lerp(t0, 0.62).add(0, -0.12 * h, 0), m1 = b1.lerp(t1, 0.62).add(0, -0.12 * h, 0);
				p.quad(b0, fundo, b1, fundo, m1, meio, m0, meio);
				p.quad(m0, meio, m1, meio, t1, crista, t0, crista);
				p.barra(t0, t1, 0.07, 0.07, 0xFFFFFF, a, a);
			} else p.fita(t0, t1, 0.6, 0.6, 0x6A9CFF, a * 0.5f, a * 0.5f);
		}
	}

	static void luz(Dominio d, Pincel p, float t, float pt, float v) {
		if (t < ABRE) {
			Vec3 o = maos(d, t, pt);
			float a = fase(t, 8, 20) * v;
			double r = 0.12 + 0.3 * fase(t, 10, 74);
			p.brilho(o, r * 5, 0x8FA6FF, a * 0.7f);
			for (int i = 0; i < 8; i++) Naiara.centelha(p, Pincel.ponto(o, X, Z, r * 2.4, i * Math.TAU / 8 + t * 0.06).add(0, 0.12 * Math.sin(t * 0.1 + i), 0), 0.12, 0xE8EEFF, a);
			for (int k = 0; k < 4; k++) {
				double f = (t * 0.022 + k / 4.0) % 1;
				p.anel(d.c.add(0, 0.07, 0), X, Z, 6 * f, 6 * f + 0.12, 0x9FB8FF, a * (float) (1 - f) * 0.8f, 0, 0, Math.TAU);
			}
			return;
		}
		if (d.fim >= 0) return;
		double r = d.raio * Pincel.suave((t - ABRE) / 10);
		Vec3 o = onde(d, t);
		double tam = tamanho(t);
		// Estrelas e o reflexo de cada uma
		for (int i = 0; i < 150; i++) {
			double el = 0.08 + 1.4 * Naiara.acaso(i, 1), g = Naiara.acaso(i, 2) * Math.TAU, q = r * 0.96;
			Vec3 e = d.c.add(Math.cos(g) * Math.cos(el) * q, Math.sin(el) * q, Math.sin(g) * Math.cos(el) * q);
			float pisca = (float) (0.65 + 0.35 * Math.sin(t * 0.07 + i * 1.9)) * v;
			if (i % 9 == 0) Naiara.centelha(p, e, 0.55, i % 2 == 0 ? 0xFFF2CC : 0xCFDCFF, pisca);
			else p.brilho(e, 0.1 + 0.1 * Naiara.acaso(i, 3), 0xDCE6FF, pisca);
			if (i % 3 == 0) p.brilho(d.c.add(Math.cos(g) * q * Math.cos(el) * 0.95, 0.07, Math.sin(g) * q * Math.cos(el) * 0.95), 0.09, 0x9FB4FF, pisca * 0.7f);
		}
		Astros.cadentes(p, d.c, r * 0.94, t, v, 7, 0xDCE6FF);
		// Halos em volta da lua
		Vec3[] b = Pincel.base(p.cam.subtract(o).normalize());
		p.brilho(o, tam * 2.7, 0x90A8FF, 0.7f * v);
		for (int k = 0; k < 2; k++) p.anel(o, b[0], b[1], tam * (1.5 + k * 0.45), tam * (1.53 + k * 0.45), 0xDCE6FF, 0.45f * v, 0.2f * v, 0, Math.TAU);
		// Caminho de luz sobre a água, do conjurador até a lua
		for (int i = 0; i < 22; i++) {
			double x = 1.2 + i * 0.66, larg = (0.35 + 0.075 * i) * (0.7 + 0.3 * Math.sin(t * 0.1 + i * 2.3));
			if (x > r - 2) break;
			Vec3 q = d.c.add(d.f.scale(x)).add(d.l.scale(0.22 * Math.sin(t * 0.06 + i * 1.3))).add(0, 0.08, 0);
			int cor = Pincel.cor(0xE8EEFF, 0.6f * v), z = Pincel.cor(0xE8EEFF, 0);
			Vec3 y = d.f.scale(0.08), m = d.l.scale(larg);
			p.quad(q.subtract(y), cor, q.add(m), z, q.add(y), cor, q.subtract(m), z);
		}
		for (int k = 0; k < 5; k++) {
			double f = (t * 0.008 + k / 5.0) % 1;
			p.anel(d.c.add(0, 0.07, 0), X, Z, r * f, r * f + 0.1, 0x7F9CFF, 0.55f * (float) (1 - f) * v, 0, 0, Math.TAU);
		}
		mare(d, p, t, v, false);
		float s = t - TOQUE;
		if (s > 0) {
			p.anel(d.c.add(0, 0.1, 0), X, Z, r * Pincel.suave(s / 14) - 2, r * Pincel.suave(s / 14), 0xFFFFFF, 0, some(s, 4, 18), 0, Math.TAU);
			p.fita(d.c.add(d.f.scale(7.5)), d.c.add(d.f.scale(7.5)).add(0, d.raio, 0), 5 * some(s, 0, 18), 2, 0xDCE6FF, some(s, 0, 18), 0);
		}
	}

	static void depois(Dominio d, Pincel p, float t, float pt, float v) {
		if (t < ABRE) {
			Vec3 o = maos(d, t, pt);
			Naiara.lua(p, o, 0.12 + 0.3 * fase(t, 10, 74), p.cam.subtract(o).normalize().add(d.l.scale(0.9)).normalize(), 0.12, fase(t, 8, 16) * v, t * 0.05, 32);
			return;
		}
		if (d.fim >= 0) return;
		Vec3 o = onde(d, t), k = p.cam.subtract(o).normalize();
		Naiara.lua(p, o, tamanho(t), k.add(d.l.scale(0.9)).add(0, 0.5, 0).normalize(), 0.2, v * some(t, TOQUE + 1, TOQUE + 8), t * 0.004, 96);
		mare(d, p, t, v, true);
		float s = t - TOQUE;
		if (s > 0) Naiara.coroa(p, d.c.add(d.f.scale(7.5)), 3 + s * 0.4, 9 * Math.sin(Math.PI * Math.min(1, 0.1 + s / 26)), s, some(s, 16, 28) * v, true, 24);
	}
}
