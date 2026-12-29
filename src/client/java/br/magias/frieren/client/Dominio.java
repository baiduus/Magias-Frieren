package br.magias.frieren.client;

import java.util.Random;

import br.magias.frieren.Magia;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Visual das expansões de domínio. O cenário de cada uma é desenhado do zero, por geometria. */
final class Dominio extends Efeito {
	private static final int PRETO = 0x020106;
	private static final Vec3 X = new Vec3(1, 0, 0);
	private static final Vec3 Z = new Vec3(0, 0, 1);
	private static final int ANEIS = 14, GOMOS = 28;

	final int dono;
	final Magia tipo;
	final Vec3 c;
	final double raio;
	int fim = -1;

	Dominio(int dono, Magia tipo, Vec3 c, double raio, int duracao) {
		super(duracao + 40);
		this.dono = dono;
		this.tipo = tipo;
		this.c = c;
		this.raio = raio;
		Tremor.bater(c, 1, raio * 2);
	}

	/** 0 a 1 ao abrir, e volta a 0 quando o domínio se desfaz. */
	private float abre(float t) {
		float a = Pincel.suave(t / 13);
		return fim < 0 ? a : a * some(t, fim, fim + 12);
	}

	private boolean dentro(Vec3 q) {
		return q.distanceTo(c) < raio;
	}

	@Override
	void tick(ClientLevel n) {
		var p = Minecraft.getInstance().player;
		if (fim >= 0 && idade > fim + 13 || p == null) return;
		boolean aqui = dentro(p.position());
		var r = n.getRandom();
		if (idade < 13) Tremor.bater(c, 0.12, raio * 2);
		switch (tipo) {
			case VAZIO -> {
				if (aqui) Tremor.vinheta(0x000208, 0.35f);
				for (int i = 0; i < 3; i++) {
					Vec3 q = c.add(r.nextGaussian() * 6, 1 + r.nextDouble() * 6, r.nextGaussian() * 6);
					n.addParticle(ParticleTypes.END_ROD, q.x, q.y, q.z, 0, 0.01, 0);
				}
			}
			case SANTUARIO -> {
				if (aqui) Tremor.vinheta(0x3A0006, 0.55f);
				if (aqui && idade % 6 == 0) Tremor.bater(p.position(), 0.12, 10);
				for (int i = 0; i < 4; i++) {
					double a = r.nextDouble() * Math.TAU;
					double d = r.nextDouble() * raio;
					n.addParticle(new DustParticleOptions(0x7A0A10, 1.6f), c.x + Math.cos(a) * d, c.y + r.nextDouble() * 5, c.z + Math.sin(a) * d, 0, 0.05, 0);
				}
				if (idade > 14 && fim < 0 && idade % 2 == 0) {
					double a = r.nextDouble() * Math.TAU;
					double d = 3 + r.nextDouble() * (raio - 3);
					Visual.somar(new EfeitosJujutsu.Clivar(c.add(Math.cos(a) * d, 0.6 + r.nextDouble() * 3.5, Math.sin(a) * d), 3.4, 2));
				}
			}
			default -> {
				if (aqui) Tremor.vinheta(0x02030A, 0.3f);
				double a = r.nextDouble() * Math.TAU;
				double d = Math.sqrt(r.nextDouble()) * raio;
				for (int i = 0; i < 3; i++) n.addParticle(ParticleTypes.SQUID_INK, c.x + Math.cos(a + i * 2) * d, c.y + 0.1, c.z + Math.sin(a + i * 2) * d, 0, 0.09, 0);
			}
		}
	}

	private void cupula(Pincel p, double r, int rgbTopo, int rgbBase, float alfa, float t) {
		for (int i = 0; i < ANEIS; i++) {
			double f0 = -0.12 + i * (Math.PI / 2 + 0.12) / ANEIS;
			double f1 = -0.12 + (i + 1) * (Math.PI / 2 + 0.12) / ANEIS;
			int c0 = Pincel.cor(Pincel.misturar(rgbBase, rgbTopo, (float) i / ANEIS), alfa);
			int c1 = Pincel.cor(Pincel.misturar(rgbBase, rgbTopo, (float) (i + 1) / ANEIS), alfa);
			for (int j = 0; j < GOMOS; j++) {
				double a0 = j * Math.TAU / GOMOS;
				double a1 = (j + 1) * Math.TAU / GOMOS;
				p.quad(esfera(r, a0, f0), c0, esfera(r, a1, f0), c0, esfera(r, a1, f1), c1, esfera(r, a0, f1), c1);
			}
		}
	}

	private Vec3 esfera(double r, double a, double elev) {
		return c.add(Math.cos(a) * Math.cos(elev) * r, Math.sin(elev) * r, Math.sin(a) * Math.cos(elev) * r);
	}

	@Override
	void sombra(Pincel p, float t, float pt) {
		float ab = abre(t);
		if (ab <= 0.01f) return;
		switch (tipo) {
			case VAZIO -> {
				cupula(p, raio * ab, 0x010108, 0x050818, 1, t);
				chao(p, raio * ab, 0x03040E, 0.94f);
			}
			case JARDIM -> {
				cupula(p, raio * ab, 0x070A1C, 0x35488F, 0.97f, t);
				chao(p, raio * ab, 0x04050E, 0.96f);
				// Ondas grossas na água de sombra
				for (int k = 0; k < 14; k++) {
					double a = k * 2.4;
					double d = (0.2 + 0.75 * ((k * 0.37) % 1)) * raio * ab;
					double h = 1.6 + 1.4 * Math.sin(t * 0.09 + k * 1.7);
					Vec3 b = c.add(Math.cos(a) * d, 0, Math.sin(a) * d);
					Vec3 m = b.add(Math.sin(t * 0.07 + k) * 0.5, h * 0.6, Math.cos(t * 0.08 + k) * 0.5);
					p.barra(b, m, 0.55, 0.28, 0x000000, 1, 1);
					p.barra(m, m.add(Math.sin(t * 0.1 + k) * 0.7, h * 0.5, Math.cos(t * 0.09 + k * 2) * 0.7), 0.28, 0.02, 0x000000, 1, 0.8f);
				}
			}
			default -> {
				chao(p, raio * ab, 0x1C0003, 0.8f);
				templo(p, ab);
			}
		}
	}

	private void chao(Pincel p, double r, int rgb, float alfa) {
		Vec3 q = c.add(0, 0.04, 0);
		p.anel(q, X, Z, 0, r * 0.8, rgb, alfa, alfa, 0, Math.TAU);
		p.anel(q, X, Z, r * 0.8, r, rgb, alfa, tipo == Magia.SANTUARIO ? 0 : alfa, 0, Math.TAU);
	}

	/** Santuário original: um portal de pedra escura em camadas, com lanças e telhados curvos. */
	private void templo(Pincel p, float ab) {
		var e = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(dono);
		Vec3 olho = e == null ? new Vec3(0, 0, 1) : frenteInicial(e.getYRot());
		Vec3 f = frente == null ? frente = olho : frente;
		Vec3 l = new Vec3(-f.z, 0, f.x);
		Vec3 b = c.subtract(f.scale(8)).add(0, -9 * (1 - ab), 0);
		int pedra = 0x1B1216, claro = 0x35242A, osso = 0x8E8272, brasa = 0x5A0A10;
		for (int i = 0; i < 3; i++) caixa(p, b, l, f, 0, i * 0.5, 0, 5.4 - i * 0.7, 0.5, 3.6 - i * 0.5, i % 2 == 0 ? pedra : claro);
		for (int s = -1; s <= 1; s += 2) {
			for (int k = 0; k < 2; k++) {
				caixa(p, b, l, f, s * (3.1 - k * 1.7), 1.5, k * -1.2 + 1.2, 0.34, 4.6, 0.34, claro);
				caixa(p, b, l, f, s * (3.1 - k * 1.7), 1.5, k * -1.2 + 1.2, 0.5, 0.35, 0.5, brasa);
			}
			// Lanças de osso saindo dos lados
			for (int k = 0; k < 5; k++) {
				Vec3 o = b.add(l.scale(s * (4.2 + k * 0.25))).add(f.scale(1.6 - k * 0.8)).add(0, 0.8, 0);
				p.barra(o, o.add(l.scale(s * (1.7 + k * 0.2))).add(0, 2.6 + (k % 3) * 0.7, 0), 0.2, 0.015, osso, 1, 1);
			}
		}
		telhado(p, b, l, f, 6.1, 5.2, 3.5, 1.5, pedra, claro);
		caixa(p, b, l, f, 0, 7.3, 0, 2.3, 1.4, 1.5, pedra);
		telhado(p, b, l, f, 8.7, 3.6, 2.4, 1.7, pedra, claro);
		// Dentes no beiral
		for (int k = -6; k <= 6; k++) {
			Vec3 o = b.add(l.scale(k * 0.72)).add(f.scale(3.4)).add(0, 6.05, 0);
			p.barra(o, o.add(0, -0.7 - 0.2 * Math.abs(k % 2), 0), 0.13, 0.01, osso, 1, 1);
		}
	}

	private Vec3 frente;

	private static Vec3 frenteInicial(float yaw) {
		double y = Math.toRadians(yaw);
		return new Vec3(-Math.sin(y), 0, Math.cos(y));
	}

	private static Vec3 em(Vec3 b, Vec3 l, Vec3 f, double x, double y, double z) {
		return b.add(l.x * x + f.x * z, y, l.z * x + f.z * z);
	}

	private static void caixa(Pincel p, Vec3 b, Vec3 l, Vec3 f, double x, double y, double z, double mx, double alto, double mz, int cor) {
		Vec3[] v = new Vec3[8];
		for (int i = 0; i < 8; i++) v[i] = em(b, l, f, x + ((i & 1) == 0 ? -mx : mx), y + ((i & 2) == 0 ? 0 : alto), z + ((i & 4) == 0 ? -mz : mz));
		int fr = Pincel.cor(cor, 1), la = Pincel.cor(Pincel.misturar(cor, 0, 0.35f), 1), to = Pincel.cor(Pincel.misturar(cor, 0xFFFFFF, 0.08f), 1);
		p.quad(v[0], la, v[1], la, v[3], la, v[2], la);
		p.quad(v[0], la, v[4], la, v[6], la, v[2], la);
		p.quad(v[1], la, v[5], la, v[7], la, v[3], la);
		p.quad(v[2], to, v[3], to, v[7], to, v[6], to);
		p.quad(v[4], fr, v[5], fr, v[7], fr, v[6], fr);
	}

	private static void telhado(Pincel p, Vec3 b, Vec3 l, Vec3 f, double y, double mx, double mz, double alto, int cor, int claro) {
		int n = 8;
		for (int s = -1; s <= 1; s += 2) {
			for (int i = 0; i < n; i++) {
				double u0 = -1 + 2.0 * i / n, u1 = -1 + 2.0 * (i + 1) / n;
				double h0 = 0.75 * u0 * u0 * u0 * u0, h1 = 0.75 * u1 * u1 * u1 * u1;
				Vec3 a0 = em(b, l, f, u0 * mx, y + h0, s * mz), a1 = em(b, l, f, u1 * mx, y + h1, s * mz);
				Vec3 t0 = em(b, l, f, u0 * mx * 0.72, y + alto + h0 * 0.6, 0), t1 = em(b, l, f, u1 * mx * 0.72, y + alto + h1 * 0.6, 0);
				int k0 = Pincel.cor(i % 2 == 0 ? cor : claro, 1), k1 = Pincel.cor(Pincel.misturar(cor, 0x5A0A10, 0.35f), 1);
				p.quad(a0, k0, a1, k0, t1, k1, t0, k1);
			}
		}
	}

	@Override
	void luz(Pincel p, float t, float pt) {
		float ab = abre(t);
		if (ab <= 0.01f) return;
		double r = raio * ab;
		int borda = tipo == Magia.VAZIO ? 0xBFE0FF : tipo == Magia.SANTUARIO ? 0xFF2A30 : 0x5A78E0;
		p.anel(c.add(0, 0.08, 0), X, Z, r * 0.97, r, borda, 0, 0.6f * (tipo == Magia.SANTUARIO ? some(t, 4, 30) : 1), 0, Math.TAU);
		if (tipo == Magia.VAZIO) vazio(p, t, r, ab);
		else if (tipo == Magia.JARDIM) {
			for (int k = 0; k < 5; k++) {
				double f = (t * 0.012 + k / 5.0) % 1;
				p.anel(c.add(0, 0.07, 0), X, Z, r * f, r * f + 0.22, 0x5F7CF0, 0.8f * (float) (1 - f) * ab, 0, 0, Math.TAU);
			}
			// Névoa de luz rente ao horizonte, para as sombras aparecerem recortadas
			for (int k = 0; k < 12; k++) p.brilho(esfera(r * 0.88, k * Math.TAU / 12 + t * 0.002, 0.1), 4.2, 0x4A66D8, 0.2f * ab);
			olhos(p, t, r, ab);
		} else {
			p.brilho(c.subtract((frente == null ? Z : frente).scale(6.2)).add(0, 3, 0), 3.4, 0xB00A14, 0.45f * ab);
			for (int k = 0; k < 3; k++) {
				double f = (t * 0.02 + k / 3.0) % 1;
				p.anel(c.add(0, 0.09, 0), X, Z, r * f, r * f + 0.5, 0xA00812, 0.35f * (float) (1 - f) * ab, 0, 0, Math.TAU);
			}
		}
	}

	/** Olhos que se abrem na escuridão do jardim. */
	private void olhos(Pincel p, float t, double r, float ab) {
		Random g = new Random(17);
		for (int i = 0; i < 22; i++) {
			Vec3 q = esfera(r * 0.93, g.nextDouble() * Math.TAU, 0.08 + g.nextDouble() * 0.6);
			double pisca = Math.max(0, Math.sin(t * 0.05 + g.nextDouble() * 6));
			Vec3 lado = q.subtract(c).cross(new Vec3(0, 1, 0)).normalize().scale(0.28);
			for (int s = -1; s <= 1; s += 2) p.fita(q.add(lado.scale(s)).add(0, -0.05, 0), q.add(lado.scale(s * 2.1)).add(0, 0.09, 0), 0.14 * pisca, 0.03 * pisca, 0xC8D6FF, ab, ab);
		}
	}

	private void vazio(Pincel p, float t, double r, float ab) {
		Random g = new Random(4);
		// Estrelas em todas as direções, também no chão
		for (int i = 0; i < 260; i++) {
			double a = g.nextDouble() * Math.TAU + t * 0.0012;
			double el = Math.asin(g.nextDouble());
			double tam = 0.05 + g.nextDouble() * g.nextDouble() * 0.2;
			float luz = (float) (0.45 + 0.55 * Math.sin(t * 0.08 + i));
			p.brilho(esfera(r * 0.96, a, el), tam, i % 5 == 0 ? 0x9FC4FF : i % 7 == 0 ? 0xFFD0F0 : 0xFFFFFF, luz * ab);
		}
		for (int i = 0; i < 70; i++) {
			double a = g.nextDouble() * Math.TAU;
			double d = Math.sqrt(g.nextDouble()) * r * 0.95;
			p.brilho(c.add(Math.cos(a) * d, 0.09, Math.sin(a) * d), 0.05 + g.nextDouble() * 0.06, 0x9FC4FF, 0.7f * ab);
		}
		// Nebulosas
		for (int i = 0; i < 16; i++) {
			Vec3 q = esfera(r * 0.9, i * 0.52 + 0.4, 0.35 + 0.28 * Math.sin(i * 1.9));
			p.brilho(q, 3.6, i % 3 == 0 ? 0x5A2FA0 : i % 3 == 1 ? 0x1F4FB0 : 0x2A8AA8, 0.16f * ab);
		}
		// O centro: um disco de luz em torno de um núcleo escuro, no alto
		Vec3 centro = c.add((frente == null ? frente = direcaoDono() : frente).scale(r * 0.62)).add(0, r * 0.5, 0);
		Vec3 n = c.add(0, 1.6, 0).subtract(centro).normalize();
		Vec3[] b = Pincel.base(n.add(0, 0.9, 0).normalize());
		double gira = t * 0.03;
		p.brilho(centro, r * 0.36, 0x6FA8FF, 0.4f * ab);
		for (int k = 0; k < 5; k++) {
			double r0 = r * (0.13 + k * 0.035);
			p.anel(centro, b[0], b[1], r0, r0 + r * 0.028, k % 2 == 0 ? 0xE8F2FF : 0x7FB4FF, 0.75f * ab, 0.12f * ab, gira * (1 + k * 0.4), Math.TAU);
		}
		Vec3[] face = Pincel.base(n);
		p.anel(centro, face[0], face[1], r * 0.105, r * 0.125, 0xFFFFFF, ab, 0.2f * ab, 0, Math.TAU);
		for (int i = 0; i < 26; i++) {
			double a = i * Math.TAU / 26 + gira;
			double longe = r * (0.3 + 0.08 * Math.sin(i * 2.7 + t * 0.05));
			p.fita(Pincel.ponto(centro, b[0], b[1], r * 0.29, a), Pincel.ponto(centro, b[0], b[1], longe + r * 0.12, a + 0.25), 0.09, 0.01, 0xBFD8FF, 0.5f * ab, 0);
		}
	}

	private Vec3 direcaoDono() {
		var e = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(dono);
		return e == null ? Z : frenteInicial(e.getYRot());
	}
}
