package br.magias.frieren.client;

import java.util.Random;

import net.minecraft.world.phys.Vec3;

/**
 * O peso dos golpes: faíscas que freiam no ar, onda de choque com altura e o espaço que racha em placas. Faíscas e onda
 * seguem o godot-4-free-vfx (kai777123, MIT), o ritmo do acerto segue o hitfeel (villager-dusk, MIT) e as placas de ar
 * seguem o 00GameDevs-VFX-Library (00vchannel, MIT).
 */
final class Choque {
	private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);

	private Choque() {
	}

	private static Vec3 rumo(Random r) {
		return new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()).normalize();
	}

	/**
	 * Riscos de luz que saem rápido, perdem força e caem. "Para" é o tempo em que o golpe fica preso no alvo: as faíscas
	 * só andam depois dele.
	 */
	static void faiscas(Pincel p, Vec3 c, Vec3 dir, double abre, int quantas, float t, float para, float dura, double forca, int cor, int quente, long semente) {
		float s = t - para;
		if (s < 0 || s > dura) return;
		Random r = new Random(semente);
		for (int i = 0; i < quantas; i++) {
			Vec3 d = rumo(r).scale(abre).add(dir).normalize();
			double vel = forca * (0.35 + 0.65 * r.nextDouble()), vive = dura * (0.45 + 0.55 * r.nextDouble());
			boolean branca = r.nextInt(3) == 0;
			if (s > vive) continue;
			float a = (float) (1 - s / vive);
			Vec3 frente = voo(c, d, vel, s), tras = voo(c, d, vel, Math.max(0, s - 0.9));
			p.fita(tras, frente, 0.004, 0.045 * (0.5 + 0.5 * a), branca ? 0xFFFFFF : s < vive * 0.3 ? quente : cor, 0, a);
		}
	}

	private static Vec3 voo(Vec3 c, Vec3 d, double vel, double s) {
		double k = 0.13, e = (1 - Math.exp(-k * s)) / k, cai = 0.035 / k * (s - e);
		return new Vec3(c.x + d.x * vel * e, c.y + d.y * vel * e - cai, c.z + d.z * vel * e);
	}

	/** Pontas finas que saem do contato durante a pausa: é o instante congelado do golpe. */
	static void contato(Pincel p, Vec3 c, double raio, float t, float para, int cor, int semente) {
		float a = 1 - Math.clamp((t - para) / 4, 0f, 1f);
		if (a <= 0) return;
		Vec3[] b = Pincel.base(p.cam.subtract(c).normalize());
		for (int i = 0; i < 11; i++) {
			// O ângulo de ouro espalha as pontas sem repetir desenho
			double g = i * 2.39996 + semente, comp = raio * (0.55 + 0.75 * Naiara.acaso(i + semente, 91)) * Pincel.suave((t + 1) / 2.5f);
			Vec3 d = b[0].scale(Math.cos(g)).add(b[1].scale(Math.sin(g)));
			p.fita(c.add(d.scale(comp * 0.12)), c.add(d.scale(comp)), 0.075 * raio, 0.003, i % 3 == 0 ? 0xFFFFFF : cor, a, a * 0.6f);
		}
		p.brilho(c, raio * 0.55, 0xFFFFFF, a);
	}

	/** Anel no chão com crista: sobe na frente e escorre para trás. */
	static void onda(Pincel p, Vec3 c, double raio, double alto, float t, float dura, int cor, float forca) {
		if (t < 0 || t > dura) return;
		float a = (1 - t / dura) * forca;
		double r = raio * (1 - Math.exp(-4.2 * t / dura)), h = alto * (1 - t / dura) * Math.min(1, t / 2);
		int n = 44, zero = Pincel.cor(cor, 0), forte = Pincel.cor(Pincel.misturar(cor, 0xFFFFFF, 0.55f), a), meio = Pincel.cor(cor, a * 0.45f);
		for (int i = 0; i < n; i++) {
			double g0 = i * Math.TAU / n, g1 = (i + 1) * Math.TAU / n, h0 = h * (0.85 + 0.15 * Math.sin(g0 * 7)), h1 = h * (0.85 + 0.15 * Math.sin(g1 * 7)), larg = 0.2 * raio * (0.4 + 0.6 * a);
			Vec3 q0 = c.add(Math.cos(g0) * r, h0 + 0.05, Math.sin(g0) * r), q1 = c.add(Math.cos(g1) * r, h1 + 0.05, Math.sin(g1) * r);
			Vec3 d0 = c.add(Math.cos(g0) * Math.max(0, r - larg), 0.05, Math.sin(g0) * Math.max(0, r - larg)), d1 = c.add(Math.cos(g1) * Math.max(0, r - larg), 0.05, Math.sin(g1) * Math.max(0, r - larg));
			Vec3 f0 = c.add(Math.cos(g0) * (r + larg * 0.22), 0.05, Math.sin(g0) * (r + larg * 0.22)), f1 = c.add(Math.cos(g1) * (r + larg * 0.22), 0.05, Math.sin(g1) * (r + larg * 0.22));
			p.quad(d0, zero, d1, zero, q1, forte, q0, forte);
			p.quad(q0, forte, q1, forte, f1, meio, f0, meio);
		}
	}

	// ------------------------------------------------------------------ espaço rachado
}
