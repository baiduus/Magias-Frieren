package br.magias.frieren.client;

import java.util.Random;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Técnicas novas do Ilimitado: teletransporte, Punho do Azul, Vermelho Orbital, Pressão do Infinito e o domínio de 0,2 segundo. */
final class Gojo {
	private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1), CIMA = new Vec3(0, 1, 0);
	private static final int AZUL = 0x3FA0FF, CLARO = 0xCFE8FF, BRANCO = 0xFFFFFF, NOITE = 0x03040E;

	private Gojo() {
	}

	private static Entity entidade(int id) {
		var n = Minecraft.getInstance().level;
		return n == null ? null : n.getEntity(id);
	}

	private static double acaso(int i, int k) {
		double v = Math.sin(i * 127.1 + k * 311.7) * 43758.5453;
		return v - Math.floor(v);
	}

	/** O espaço dobra e fecha: fica a imagem dele por um instante, e ele já está em outro lugar. */
	static final class Teleporte extends Efeito {
		final Vec3 de, ate, dir;
		private final Fantasma imagem;

		Teleporte(int dono, Vec3 de, Vec3 ate) {
			super(18);
			this.de = de;
			this.ate = ate;
			Vec3 d = ate.subtract(de).multiply(1, 0, 1);
			this.dir = d.lengthSqr() < 1.0e-4 ? Z : d.normalize();
			this.imagem = Fantasma.de(dono);
		}

		@Override
		void modelo(LevelSubmitContext ctx, float t, float pt) {
			if (imagem == null) return;
			imagem.desenhar(ctx, de, dir, 0, 1, 0x7FC4FF, some(t, 1, 12) * 0.75f);
			Vec3 meio = ate.subtract(de);
			for (int k = 1; k <= 3; k++) imagem.desenhar(ctx, de.add(meio.scale(k / 4.0)), dir, 8, 1, AZUL, some(t, k, 6 + k * 2) * 0.35f);
		}

		private void dobra(Pincel p, Vec3 c, float t, boolean chega) {
			// Um losango de luz que se espreme até virar uma linha
			float q = chega ? Pincel.suave(t / 5) : 1 - Pincel.suave(t / 6), a = some(t, 3, 14);
			Vec3 l = c.subtract(p.cam).multiply(1, 0, 1).cross(CIMA);
			l = l.lengthSqr() < 1.0e-6 ? X : l.normalize();
			double larg = chega ? 0.9 * (1 - q) + 0.02 : 0.9 * q + 0.02;
			Vec3 o = c.add(0, 1, 0), alto = new Vec3(0, 1.25 + 0.7 * (1 - larg), 0);
			int forte = Pincel.cor(CLARO, a * 0.9f), z = Pincel.cor(AZUL, 0);
			for (int s = -1; s <= 1; s += 2) {
				p.quad(o.add(alto), forte, o.subtract(alto), forte, o.add(l.scale(s * larg)), z, o.add(alto), forte);
				p.fita(o.add(alto.scale(0.2)), o.add(alto.scale(s * 1.5)), 0.09, 0.004, BRANCO, a, 0);
			}
			for (int k = 0; k < 3; k++) {
				double r = Pincel.suave((t - k) / 9) * (1.5 - k * 0.35);
				if (t > k) p.anel(c.add(0, 0.05 + k * 0.7, 0), X, Z, r, r + 0.07, k == 0 ? CLARO : AZUL, a, 0, 0, Math.TAU);
			}
			p.brilho(o, 1.2, AZUL, a * 0.6f);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			dobra(p, de, t, false);
			dobra(p, ate, t, true);
			float a = some(t, 0, 7);
			for (int i = 0; i < 9; i++) {
				Vec3 d = new Vec3((acaso(i, 1) - 0.5) * 0.9, 0.2 + acaso(i, 2) * 1.6, (acaso(i, 3) - 0.5) * 0.9);
				p.fita(de.add(d), ate.add(d), 0.004, 0.05, i % 3 == 0 ? BRANCO : AZUL, 0, a * 0.8f);
			}
		}
	}

	/** Punho do Azul: o Azul nasce no punho e o alvo é arrastado até ele. */
	static final class Atracao extends Efeito {
		private static final int GOLPE = 11;
		final int dono;
		final Vec3 alvo;

		Atracao(int dono, Vec3 alvo) {
			super(GOLPE + 14);
			this.dono = dono;
			this.alvo = alvo;
		}

		private Vec3 punho(Entity e, float pt) {
			return e.getEyePosition(pt).add(0, -0.35, 0).add(e.getViewVector(pt).scale(1.2));
		}

		@Override
		void tick(ClientLevel n) {
			Entity e = entidade(dono);
			if (e == null) return;
			if (idade < GOLPE) Tremor.bater(e.position(), 0.06, 12);
			if (idade == GOLPE) {
				Vec3 c = punho(e, 1);
				Tremor.bater(c, 0.9, 16);
				Tremor.clarear(c, 0xA0D0FF, 0.4f, 11);
				Tremor.impacto(c);
				EfeitosJujutsu.detritos(n, c, 3, 44);
			}
		}

		private void vento(Pincel p, float t, float pt, boolean cheio) {
			Entity e = entidade(dono);
			if (e == null) return;
			Vec3 c = punho(e, pt), f = e.getViewVector(pt);
			if (t < GOLPE) {
				// Correntes que saem do alvo e se enrolam no punho
				float a = Pincel.suave(t / 3);
				Vec3 vai = alvo.subtract(c);
				Vec3[] b = Pincel.base(vai.lengthSqr() < 0.01 ? f : vai.normalize());
				double sobra = 1 - Pincel.suave(t / GOLPE) * 0.85;
				for (int j = 0; j < 6; j++) {
					int n = 17;
					Vec3[] v = new Vec3[n];
					double[] w = new double[n];
					for (int k = 0; k < n; k++) {
						double u = k / (n - 1.0);
						v[k] = Pincel.ponto(c.add(vai.scale(u * sobra)), b[0], b[1], 0.1 + 0.85 * Math.sin(u * Math.PI * 0.9), j * Math.TAU / 6 + u * 5 + t * 0.7);
						w[k] = 0.07 * Math.sin(Math.PI * (0.1 + 0.9 * (1 - u)));
					}
					FogoCel.fitaCor(p, v, w, t, j * 3, a, cheio, FogoCel.ENERGIA);
				}
				if (!cheio) EfeitosJujutsu.orbe(p, c, 0.1 + 0.2 * t / GOLPE, 0x2F8CFF, 0xBFE2FF, a, t, 6, 2.6);
				return;
			}
			float s = t - GOLPE, a = some(s, 4, 13);
			Vec3[] b = Pincel.base(f);
			for (int i = 0; i < 16; i++) {
				double g = i * 2.39996;
				Vec3 fora = b[0].scale(Math.cos(g)).add(b[1].scale(Math.sin(g)));
				FogoCel.linguaCor(p, c.add(fora.scale(0.2)), fora.scale(0.8).add(f.scale(1.1)).normalize(), (1.4 + 1.5 * acaso(i, 4)) * Pincel.suave(s / 5), 0.17, t, i, a, cheio, FogoCel.ENERGIA);
			}
			if (cheio) return;
			for (int k = 0; k < 4; k++) {
				double r = Pincel.suave((s - k) / 9) * (2.6 - k * 0.35);
				if (s > k) p.anel(c.add(f.scale(k * 1.2)), b[0], b[1], r, r + 0.2, k == 0 ? BRANCO : AZUL, a, 0, 0, Math.TAU);
			}
			p.brilho(c, 2.4, AZUL, a * 0.8f);
			p.brilho(c, 0.9, BRANCO, some(s, 0, 6));
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			vento(p, t, pt, false);
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			vento(p, t, pt, true);
		}
	}

	/** Um dos Vermelhos que orbitam o Gojo e depois fazem a curva até o alvo. */
	static final class Orbital extends Efeito {
		final int dono, indice, espera, viagem;
		final Vec3 ate;
		private Vec3 saida;

		Orbital(int dono, Vec3 ate, int extra) {
			super((extra & 255) + (extra >> 8 & 255) + 8);
			this.dono = dono;
			this.ate = ate;
			this.espera = extra & 255;
			this.viagem = Math.max(1, extra >> 8 & 255);
			this.indice = extra >> 16;
		}

		private Vec3 orbita(Entity e, float t, float pt) {
			double g = indice * Math.TAU / 4 + t * 0.34, r = 1.5 * Pincel.suave(t / 6);
			return e.getPosition(pt).add(Math.cos(g) * r, 1.3 + 0.35 * Math.sin(g * 2 + indice), Math.sin(g) * r);
		}

		private Vec3 lugar(float t, float pt) {
			Entity e = entidade(dono);
			if (t <= espera && e != null) return saida = orbita(e, t, pt);
			if (saida == null) return ate;
			double u = Math.min(1, (t - espera) / viagem), v = 1 - u;
			// A curva abre para o lado de cada esfera antes de fechar no alvo
			Vec3 vai = ate.subtract(saida), l = vai.cross(CIMA);
			l = l.lengthSqr() < 1.0e-4 ? X : l.normalize();
			double abre = (indice % 2 == 0 ? 1 : -1) * Math.min(7, vai.length() * 0.45);
			Vec3 m = saida.add(vai.scale(0.45)).add(l.scale(abre)).add(0, 1.5 + indice % 3, 0);
			return saida.scale(v * v).add(m.scale(2 * v * u)).add(ate.scale(u * u));
		}

		private void esfera(Pincel p, float t, float pt, boolean cheio) {
			float a = Pincel.suave(t / 4) * some(t, espera + viagem, vida);
			Vec3 c = lugar(t, pt);
			int n = 12;
			Vec3[] v = new Vec3[n];
			double[] w = new double[n];
			for (int k = 0; k < n; k++) {
				float quando = t - k * 0.55f;
				v[k] = quando <= espera ? orbitaOu(c, quando, pt) : lugar(quando, pt);
				w[k] = 0.13 * (1 - k / (n - 1.0));
			}
			FogoCel.fitaCor(p, v, w, t, indice * 7, a, cheio, FogoCel.VIVO);
			if (t < espera + viagem) Rubra.nucleo(p, c, 0.17, t, a, 0.4f, cheio);
		}

		private Vec3 orbitaOu(Vec3 c, float t, float pt) {
			Entity e = entidade(dono);
			return e == null || t < 0 ? c : orbita(e, t, pt);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			esfera(p, t, pt, false);
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			esfera(p, t, pt, true);
		}
	}

	/** Pressão do Infinito: paredes de espaço que avançam uma atrás da outra e esmagam o que estiver na frente. */
	static final class Pressao extends Efeito {
		private static final int DURA = 26;
		final int dono;
		final double raio;

		Pressao(int dono, double raio) {
			super(DURA + 10);
			this.dono = dono;
			this.raio = raio;
		}

		@Override
		void tick(ClientLevel n) {
			Entity e = entidade(dono);
			if (e == null || idade > DURA) return;
			Tremor.bater(e.position(), 0.1, 16);
			Vec3 f = e.getLookAngle();
			EfeitosJujutsu.detritos(n, e.position().add(f.multiply(1, 0, 1).scale(2 + idade * 0.45)), raio * 0.7, 9);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			Entity e = entidade(dono);
			if (e == null) return;
			Vec3 f = e.getViewVector(pt), o = e.getEyePosition(pt).add(0, -0.2, 0);
			Vec3[] b = Pincel.base(f);
			float a = some(t, DURA, vida) * Pincel.suave(t / 3);
			for (int k = 0; k < 5; k++) {
				double u = (t * 0.075 + k / 5.0) % 1, d = 1.4 + u * 12, r = raio * (0.45 + 0.6 * u);
				float forca = a * (float) Math.sin(Math.PI * Math.min(1, u * 1.15 + 0.05));
				Vec3 c = o.add(f.scale(d));
				// Cada parede é uma malha de hexágonos, mais nítida na borda
				p.anel(c, b[0], b[1], r * 0.93, r, CLARO, 0, forca, 0, Math.TAU);
				p.anel(c, b[0], b[1], r, r * 1.05, AZUL, forca, 0, 0, Math.TAU);
				p.disco(c, b[0], b[1], r * 0.93, AZUL, forca * 0.02f, forca * 0.16f);
				for (int i = 0; i < 19; i++) {
					double g = i * 2.39996, l = r * 0.86 * Math.sqrt((i + 0.4) / 19);
					Vec3 m = Pincel.ponto(c, b[0], b[1], l, g);
					double h = r * 0.13;
					for (int s = 0; s < 6; s++) {
						Vec3 q0 = Pincel.ponto(m, b[0], b[1], h, s * Math.TAU / 6), q1 = Pincel.ponto(m, b[0], b[1], h, (s + 1) * Math.TAU / 6);
						p.fita(q0, q1, 0.025, 0.025, CLARO, forca * 0.45f, forca * 0.45f);
					}
				}
			}
			for (int i = 0; i < 26; i++) {
				double u = (t * 0.12 + acaso(i, 1)) % 1, g = acaso(i, 2) * Math.TAU, r = raio * (0.3 + 0.75 * acaso(i, 3));
				Vec3 q = Pincel.ponto(o.add(f.scale(1 + u * 12)), b[0], b[1], r * (0.5 + 0.5 * u), g);
				p.fita(q, q.add(f.scale(1.6)), 0.004, 0.05, i % 4 == 0 ? BRANCO : AZUL, 0, a * 0.8f * (float) (1 - u));
			}
			p.brilho(o.add(f.scale(0.9)), 0.9, AZUL, a * 0.7f);
			p.brilho(o.add(f.scale(0.9)), 0.3, BRANCO, a);
		}
	}

	/** Domínio de 0,2 segundo: o Vazio inteiro cabe num piscar de olhos. */
	static final class Relance extends Efeito {
		private static final int ABRE = 4, FICA = 11;
		final Vec3 c;
		final double raio;

		Relance(Vec3 c, double raio) {
			super(34);
			this.c = c.add(0, 1, 0);
			this.raio = raio;
			Tremor.bater(c, 1, raio * 3);
			Tremor.clarear(c, 0xFFFFFF, 0.9f, raio * 2);
			Tremor.impacto(c);
		}

		private double esfera(float t) {
			return raio * (t < FICA ? Pincel.suave(t / ABRE) : 1);
		}

		private static Vec3 ponto(Vec3 c, double r, double el, double g) {
			return c.add(Math.cos(g) * Math.cos(el) * r, Math.sin(el) * r, Math.sin(g) * Math.cos(el) * r);
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			double r = esfera(t);
			// Depois de fechar, a casca quebra em cacos que caem para dentro
			float parte = Math.clamp((t - FICA) / 14, 0f, 1f);
			if (parte >= 1) return;
			int n = 12, m = 24;
			for (int i = 0; i < n; i++) for (int j = 0; j < m; j++) {
				double e0 = -Math.PI / 2 + i * Math.PI / n, e1 = e0 + Math.PI / n, g0 = j * Math.TAU / m, g1 = (j + 1) * Math.TAU / m;
				double cai = parte * (0.6 + acaso(i * 31 + j, 1)), k = Math.max(0, 1 - cai * 1.4);
				if (k <= 0.02) continue;
				Vec3 meio = ponto(c, r * (1 - cai * 0.35), (e0 + e1) / 2, (g0 + g1) / 2).add(0, -cai * cai * 5, 0);
				Vec3 a0 = ponto(c, r, e0, g0), a1 = ponto(c, r, e0, g1), a2 = ponto(c, r, e1, g1), a3 = ponto(c, r, e1, g0), o = ponto(c, r, (e0 + e1) / 2, (g0 + g1) / 2);
				int cor = Pincel.cor((i + j) % 5 == 0 ? 0x0A1030 : NOITE, 0.97f);
				p.quad(meio.add(a0.subtract(o).scale(k)), cor, meio.add(a1.subtract(o).scale(k)), cor, meio.add(a2.subtract(o).scale(k)), cor, meio.add(a3.subtract(o).scale(k)), cor);
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			double r = esfera(t);
			float a = some(t, FICA - 1, FICA + 9);
			for (int i = 0; i < 130; i++) {
				double el = Math.asin(1 - 2 * acaso(i, 2)), g = acaso(i, 3) * Math.TAU + t * 0.03;
				p.brilho(ponto(c, r * 0.97, el, g), 0.05 + 0.16 * acaso(i, 4), i % 5 == 0 ? 0xFFC8F0 : i % 3 == 0 ? 0x9FC8FF : BRANCO, a * (0.5f + 0.5f * (float) Math.sin(t * 1.3 + i)));
			}
			// O anel do olho, visto de qualquer lado
			Vec3[] cam = Pincel.base(c.subtract(p.cam).lengthSqr() < 0.01 ? Z : c.subtract(p.cam).normalize());
			Vec3 olho = c.add(0, raio * 0.25, 0);
			p.anel(olho, cam[0], cam[1], raio * 0.2, raio * 0.26, 0xDDEEFF, 0, a, 0, Math.TAU);
			p.anel(olho, cam[0], cam[1], raio * 0.26, raio * 0.42, 0x6FA8FF, a * 0.9f, 0, 0, Math.TAU);
			for (int k = 0; k < 2; k++) {
				double e = Pincel.suave((t - k * 3) / 12) * raio * 1.5;
				if (t > k * 3) p.anel(c.add(0, -0.9, 0), X, Z, e, e + 1, k == 0 ? BRANCO : 0x7FB0FF, some(t, 2, 16), 0, 0, Math.TAU);
			}
			Random q = new Random(((long) t / 2) * 19L);
			for (int i = 0; i < 5; i++) {
				Vec3 d = new Vec3(q.nextGaussian(), q.nextGaussian(), q.nextGaussian()).normalize();
				EfeitosJujutsu.faisca(p, c.add(d.scale(r * 0.5)), c.add(d.scale(r)), q, 0.09, CLARO, a, false);
			}
		}
	}

	/** Imagens dele que ficam para trás enquanto corre. */
	static final class Rastro extends Efeito {
		final Vec3 c, dir;
		private final Fantasma imagem;

		Rastro(int dono, Vec3 c, Vec3 dir) {
			super(9);
			this.c = c;
			this.dir = dir;
			this.imagem = Fantasma.de(dono);
		}

		@Override
		void modelo(LevelSubmitContext ctx, float t, float pt) {
			if (imagem != null && t > 1.5f) imagem.desenhar(ctx, c, dir, 0, 1, 0x5FB0FF, 0.42f * (1 - t / vida));
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			float a = 0.5f * (1 - t / vida);
			p.fita(c.add(0, 1.1, 0), c.add(0, 1.1, 0).subtract(dir.normalize().scale(1.1)), 0.12, 0.01, AZUL, a, 0);
		}
	}
}
