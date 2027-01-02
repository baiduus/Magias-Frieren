package br.magias.frieren.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Fuga, com a sequência e os tempos do Fuga do Yas (mod Herois_baiduu, do mesmo autor):
 * chama entre as mãos, palmas em 95, arco de 144 a 200, flecha, esfera por 80 ticks e coluna.
 */
final class Fuga {
	private static final Vec3 X = new Vec3(1, 0, 0);
	private static final Vec3 Z = new Vec3(0, 0, 1);
	private static final Vec3 CIMA = new Vec3(0, 1, 0);

	private Fuga() {
	}

	private static float fase(float t, float a, float b) {
		float f = Math.clamp((t - a) / (b - a), 0f, 1f);
		return f * f * (3 - 2 * f);
	}

	private static double acaso(int i, int k) {
		double x = Math.sin(i * 127.1 + k * 311.7) * 43758.5453;
		return x - Math.floor(x);
	}

	static final class Carga extends Efeito {
		static final int PALMAS = 95, ARCO = 144, SOLTA = 200;
		final int dono;
		final Som som;

		Carga(int dono) {
			super(SOLTA + 2);
			this.dono = dono;
			Entity e = entidade();
			som = e == null ? null : Som.tocar("fuga.carga", e.position(), 48);
			Cinematica.comecar(dono, Cinematica.FUGA, 144);
		}

		private Entity entidade() {
			var n = Minecraft.getInstance().level;
			return n == null ? null : n.getEntity(dono);
		}

		private static Vec3 frente(Entity e, float pt) {
			double y = Math.toRadians(e.getViewYRot(pt));
			return new Vec3(-Math.sin(y), 0, Math.cos(y));
		}

		@Override
		void tick(ClientLevel n) {
			Entity e = entidade();
			if (e == null || !e.isAlive()) {
				if (som != null) som.parar();
				idade = vida;
				return;
			}
			var r = n.getRandom();
			Vec3 pes = e.position();
			Tremor.vinheta(0x1A0200, 0.35f + 0.35f * fase(idade, 60, 190));
			if (idade > ARCO) Tremor.bater(pes, 0.04 + 0.05 * fase(idade, ARCO, SOLTA), 14);
			if (idade == PALMAS) {
				Tremor.bater(pes, 0.8, 16);
				Tremor.clarear(pes, 0xFFB060, 0.6f, 14);
			}
		}

		private static float janela(float t, float a, float b, float c, float d) {
			return fase(t, a, b) * (1 - fase(t, c, d));
		}

		/** Fundo de cena: preto nos closes e um céu de brasa nos planos abertos. Só para quem está vendo a cena. */
		private static void fundo(Pincel p, Vec3 c, float t, float a) {
			float aberto = Math.max(janela(t, 33, 36, 91, 94), fase(t, 143, 146));
			int alto = Pincel.misturar(0x000000, 0x1C0603, aberto), baixo = Pincel.misturar(0x000000, 0x7A2408, aberto);
			int n = 10, m = 24;
			for (int i = 0; i < n; i++) {
				double e0 = -Math.PI / 2 + i * Math.PI / n, e1 = e0 + Math.PI / n;
				int c0 = Pincel.cor(Pincel.misturar(baixo, alto, Math.clamp((i - 4) / 4f, 0f, 1f)), a), c1 = Pincel.cor(Pincel.misturar(baixo, alto, Math.clamp((i - 3) / 4f, 0f, 1f)), a);
				for (int j = 0; j < m; j++) {
					double g0 = j * Math.TAU / m, g1 = (j + 1) * Math.TAU / m;
					p.quad(casca(c, g0, e0), c0, casca(c, g1, e0), c0, casca(c, g1, e1), c1, casca(c, g0, e1), c1);
				}
			}
		}

		private static Vec3 casca(Vec3 c, double g, double e) {
			return c.add(Math.cos(g) * Math.cos(e) * 8, Math.sin(e) * 8 + 1, Math.sin(g) * Math.cos(e) * 8);
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			Entity e = entidade();
			if (e == null) return;
			Vec3 pes = e.getPosition(pt);
			if (Cinematica.ativa()) fundo(p, pes, t, fase(t, 0, 3) * some(t, 186, 191));
			boolean cena = Cinematica.ativa();
			float a = (cena ? fase(t, 0, 3) : fase(t, 6, 40)) * some(t, 194, vida), borda = cena ? a * some(t, 186, 191) : 0;
			p.anel(pes.add(0, 0.03, 0), X, Z, 0, 4.2, 0x100201, 0.96f * a, 0.94f * a, 0, Math.TAU);
			p.anel(pes.add(0, 0.03, 0), X, Z, 4.2, 8.2, 0x100201, 0.94f * a, borda, 0, Math.TAU);
		}

		/** Chão rachado, com a brasa pulsando nas frestas. */
		static void brasas(Pincel p, Vec3 pes, float abre, double esc, int quantas, float t, float a, boolean cheio) {
			for (int i = 0; i < quantas; i++) {
				double r = 0.5 + 5.4 * Math.sqrt(acaso(i, 21)), g = acaso(i, 22) * Math.TAU, vai = acaso(i, 23) * Math.TAU;
				if (r > 6 * abre) continue;
				float luz = a * (float) (0.55 + 0.45 * Math.sin(t * 0.13 + i * 1.9)) * (float) (1 - r / 7.5);
				Vec3 q = pes.add(Math.cos(g) * r * esc, 0.05, Math.sin(g) * r * esc);
				for (int k = 0; k < 5; k++) {
					vai += (acaso(i * 7 + k, 24) - 0.5) * 1.9;
					double comp = (0.22 + acaso(i * 7 + k, 25) * 0.42) * esc, larg = (0.075 - k * 0.012) * (cheio ? 1 : 3.6) * Math.sqrt(esc);
					Vec3 z = q.add(Math.cos(vai) * comp, 0, Math.sin(vai) * comp), l = z.subtract(q).cross(CIMA).normalize().scale(larg), l1 = l.scale(0.8);
					int c = Pincel.cor(cheio ? (k < 2 ? FogoCel.OURO : FogoCel.LARANJA) : 0xFF3A08, luz * (cheio ? 0.95f : 0.8f)), f = cheio ? c : Pincel.cor(0xFF3A08, 0);
					p.quad(q, c, z, c, z.add(l1), f, q.add(l), f);
					p.quad(q, c, z, c, z.subtract(l1), f, q.subtract(l), f);
					q = z;
				}
			}
		}

		/** Tudo que é fogo nesta cena. Roda duas vezes: uma para o brilho e outra para as cores cheias. */
		private void fogo(Pincel p, Entity e, float t, float pt, boolean cheio) {
			Vec3 pes = e.getPosition(pt), f = frente(e, pt), l = new Vec3(-f.z, 0, f.x);
			float a = some(t, 197, vida);
			Vec3 d = MaosFuga.em(true, pes, f, l, t), m = MaosFuga.em(false, pes, f, l, t);
			brasas(p, pes, fase(t, 16, 80), 1, 46, t, a * fase(t, 14, 40), cheio);

			// 1. O punho em chamas, com gotas de fogo pingando
			float punho = janela(t, 1, 9, 33, 42);
			for (int i = 0; i < 11 && punho > 0; i++) {
				double g = i * Math.TAU / 11;
				Vec3 b = d.add(l.scale(Math.cos(g) * 0.1)).add(0, Math.sin(g) * 0.09, 0).add(f.scale((acaso(i, 1) - 0.5) * 0.16));
				FogoCel.lingua(p, b, l.scale(-0.75 + acaso(i, 2) * 0.35).add(0, 1, 0).add(f.scale(acaso(i, 3) * 0.3 - 0.1)).normalize(), (0.3 + 0.62 * acaso(i, 4)) * punho * (0.75 + 0.25 * fase(t, 8, 24)), 0.085, t, i, a * punho, cheio);
			}
			for (int i = 0; i < 3 && punho > 0; i++) {
				double cai = (t * 0.05 + i * 0.37) % 1;
				FogoCel.lingua(p, d.add(l.scale((i - 1) * 0.07)).add(0, -0.08 - cai * cai * 0.7, 0), new Vec3(0, 1, 0), 0.14 * (1 - cai * 0.5), 0.022, t, i + 20, a * punho, cheio);
			}

			// 2. O chicote: o fogo guarda o caminho que a mão fez
			float chicote = janela(t, 32, 40, 87, 95);
			if (chicote > 0) {
				int n = 26;
				Vec3[] v = new Vec3[n];
				double[] w = new double[n];
				for (int k = 0; k < n; k++) {
					float quando = t - k * 1.75f;
					Vec3 q = MaosFuga.em(true, pes, f, l, Math.max(34, quando));
					double sobra = Math.max(0, 34 - quando), h = k * 0.55 - t * 0.24;
					v[k] = q.add(l.scale(-sobra * 0.028 + Math.sin(h) * k * 0.009)).add(0, sobra * 0.06 + k * 0.007 + Math.cos(h * 0.9) * k * 0.006, 0).add(f.scale(Math.cos(h) * k * 0.008));
					w[k] = (0.018 + 0.075 * Math.pow(Math.sin(Math.PI * (k + 0.8) / (n + 0.8)), 0.7)) * chicote * (k < 3 ? 1.25 : 1);
				}
				FogoCel.fita(p, v, w, t, 3, a * chicote, cheio);
				for (int i = 0; i < 6; i++) FogoCel.lingua(p, d, l.scale(Math.cos(i * 1.05) * 0.8).add(0, 0.8, 0).add(f.scale(Math.sin(i * 1.05) * 0.8)).normalize(), 0.34 + 0.2 * acaso(i, 5), 0.06, t, i + 30, a * chicote, cheio);
				// Outras fitas se abrem e envolvem o corpo
				for (int j = 0; j < 5; j++) {
					float cresce = fase(t, 46 + j * 6, 68 + j * 6) * (1 - fase(t, 86, 95));
					if (cresce <= 0) continue;
					int o = 34;
					Vec3[] x = new Vec3[o];
					double[] y = new double[o];
					for (int k = 0; k < o; k++) {
						double u = k / (o - 1.0), g = j * 1.35 + u * 3.6 - t * 0.075, r = 1 + 0.2 * j + 0.34 * Math.sin(u * 9 + t * 0.12 + j) + u * 0.5;
						x[k] = pes.add(f.scale(Math.cos(g) * r)).add(l.scale(Math.sin(g) * r)).add(0, 0.35 + (j % 2 == 0 ? u : 1 - u) * 1.7 + 0.26 * Math.sin(u * 10 - t * 0.2 + j * 2), 0);
						y[k] = u < cresce ? (0.01 + 0.06 * Math.pow(Math.sin(Math.PI * Math.min(1, u / cresce)), 0.7)) * (0.7 + 0.55 * Math.sin(u * 13 - t * 0.25 + j * 3)) : 0;
					}
					FogoCel.fita(p, x, y, t, j * 7 + 11, a, cheio);
				}
			}

			// 3. Entre as palmas nasce uma bola, alimentada por filetes que vêm de longe
			float bola = janela(t, 93, 104, 116, 121);
			if (bola > 0) {
				Vec3 c = d.lerp(m, 0.5).add(f.scale(0.1));
				for (int j = 0; j < 9; j++) {
					int n = 13;
					Vec3[] v = new Vec3[n];
					double[] w = new double[n];
					double g = j * 2.39996 + t * 0.02;
					Vec3 fora = l.scale(Math.cos(g)).add(0, Math.sin(g), 0), torto = l.scale(-Math.sin(g)).add(0, Math.cos(g), 0);
					double vem = fase(t, 92 + j * 0.9f, 104 + j * 0.9f);
					for (int k = 0; k < n; k++) {
						double u = k / (n - 1.0), galho = Math.sin(u * 8 + j * 1.9 + FogoCel.quadro(t) * 0.12) * 0.13 + (acaso(j * 13 + k, 41) - 0.5) * 0.1;
						v[k] = c.add(fora.scale(0.08 + u * 1.25)).add(torto.scale(galho * Math.min(1, u * 4))).add(f.scale((acaso(j, 42) - 0.3) * u * 0.5));
						w[k] = u < 1 - vem ? 0 : (0.012 + 0.03 * acaso(j * 13 + k, 43)) * (1 - u * 0.45);
					}
					FogoCel.fita(p, v, w, t, j + 130, a * bola, cheio);
				}
				FogoCel.bola(p, c, (0.07 + 0.13 * fase(t, 95, 114)) * bola, t, a, cheio);
			}
			// ...e as mãos se afastam puxando uma coluna de chamas
			float palma = janela(t, 114, 122, 137, 146);
			if (palma > 0) {
				double vao = d.distanceTo(m);
				for (int j = 0; j < 5; j++) {
					int n = 10;
					Vec3[] v = new Vec3[n];
					double[] w = new double[n];
					for (int k = 0; k < n; k++) {
						double u = k / (n - 1.0), g = j * Math.TAU / 5 + u * 3.2 - t * 0.28, r = (0.03 + 0.09 * Math.min(1, vao)) * (0.45 + Math.sin(u * Math.PI));
						v[k] = m.lerp(d, u).add(l.scale(Math.cos(g) * r)).add(f.scale(Math.sin(g) * r));
						w[k] = (0.045 + 0.05 * Math.min(1, vao)) * (0.72 + 0.4 * Math.sin(u * Math.PI)) * (1 + 0.22 * Math.sin(u * 9 - FogoCel.quadro(t) * 0.9 + j)) * palma;
					}
					FogoCel.fita(p, v, w, t, j * 5 + 50, a * palma, cheio);
				}
				for (int i = 0; i < 8; i++) {
					double g = i * Math.TAU / 8;
					Vec3 fora = l.scale(Math.cos(g)).add(f.scale(Math.sin(g)));
					FogoCel.lingua(p, m.add(fora.scale(0.05)), fora.scale(0.8).add(0, 0.9, 0).normalize(), 0.2 + 0.14 * acaso(i, 6), 0.05, t, i + 70, a * palma, cheio);
					FogoCel.lingua(p, d.add(fora.scale(0.05)), fora.scale(0.5).add(0, 1, 0).normalize(), 0.24 + 0.2 * acaso(i, 7), 0.05, t, i + 80, a * palma, cheio);
				}
			}

			// 4. A flecha: ponta de fogo na mão da frente, haste até a mão que puxa
			float arco = fase(t, 142, 160), tensao = fase(t, 160, 194);
			if (arco > 0) {
				Vec3 olhar = e.getViewVector(pt), centro = m.add(olhar.scale(0.2));
				FogoCel.ponta(p, centro, olhar, l, (0.55 + 0.25 * tensao) * arco, t, a, cheio);
				int n = 9;
				Vec3[] v = new Vec3[n];
				double[] w = new double[n];
				for (int k = 0; k < n; k++) {
					double u = k / (n - 1.0);
					v[k] = d.lerp(centro.add(olhar.scale(0.2)), u).add(0, Math.sin(u * 9 - t * 0.5) * 0.012, 0);
					w[k] = (0.026 + 0.03 * u) * arco;
				}
				FogoCel.fita(p, v, w, t, 90, a * arco, cheio);
				for (int j = 0; j < 3; j++) {
					int o = 14;
					Vec3[] x = new Vec3[o];
					double[] y = new double[o];
					for (int k = 0; k < o; k++) {
						double u = k / (o - 1.0);
						x[k] = d.subtract(olhar.scale(u * (0.7 + 0.8 * tensao))).add(0, u * (0.5 - j * 0.28) + Math.sin(u * 6 - t * 0.32 + j * 2) * 0.13 * u, 0).add(l.scale((j - 1) * 0.16 * u));
						y[k] = (0.02 + 0.075 * Math.sin(Math.PI * Math.min(1, u * 1.05))) * tensao;
					}
					FogoCel.fita(p, x, y, t, j * 3 + 95, a * tensao, cheio);
				}
				for (int i = 0; i < 4; i++) FogoCel.lingua(p, d, l.scale(Math.cos(i * 1.6)).add(0, 0.9, 0).normalize(), 0.24, 0.05, t, i + 110, a * arco, cheio);
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			Entity e = entidade();
			if (e == null) return;
			fogo(p, e, t, pt, false);
			Vec3 pes = e.getPosition(pt), f = frente(e, pt), l = new Vec3(-f.z, 0, f.x);
			float a = some(t, 197, vida);
			Vec3 d = MaosFuga.em(true, pes, f, l, t), m = MaosFuga.em(false, pes, f, l, t);
			p.brilho(d, 0.55, 0xFF5A14, a * 0.55f * fase(t, 1, 9));
			p.brilho(m, 0.5, 0xFF5A14, a * 0.55f * fase(t, 90, 98) * (1 - 0.6f * janela(t, 93, 104, 116, 121)));
			// Fagulhas soltas, fora de foco
			for (int i = 0; i < 40; i++) {
				double sobe = (t * (0.004 + 0.004 * acaso(i, 31)) + acaso(i, 32)) % 1, g = acaso(i, 33) * Math.TAU + t * 0.004, r = 0.9 + acaso(i, 34) * 3.2;
				float luz = (float) (Math.sin(sobe * Math.PI) * (0.6 + 0.4 * Math.sin(t * 0.3 + i * 2))) * a * fase(t, 10, 40);
				p.brilho(pes.add(Math.cos(g) * r, 0.1 + sobe * 3.4, Math.sin(g) * r), 0.018 + 0.035 * acaso(i, 35), i % 3 == 0 ? 0xFFE9A0 : 0xFF9A30, luz);
			}
			if (t >= PALMAS && t < PALMAS + 22) {
				float s = t - PALMAS;
				Vec3 centro = d.lerp(m, 0.5);
				for (int k = 0; k < 3; k++) {
					double r = Pincel.suave((s - k * 2) / 14) * (3.2 - k * 0.8);
					if (s > k * 2) p.onda(centro, l, CIMA, r, r + 0.12, k == 0 ? 0xFFF0C0 : 0xFF6A1C, some(s, 2, 16), 0);
				}
				double g = Pincel.suave(s / 20) * 6;
				p.onda(pes.add(0, 0.08, 0), X, Z, g, g + 0.8, 0xFF7A28, some(s, 2, 20), 0);
			}
			float tensao = fase(t, 160, 194);
			if (tensao > 0) {
				Vec3 olhar = e.getViewVector(pt), bico = m.add(olhar.scale(1.1));
				Vec3[] b = Pincel.base(olhar);
				for (int k = 0; k < 3; k++) {
					double h = (t * 0.06 + k / 3.0) % 1;
					p.onda(bico.subtract(olhar.scale(h * 0.5)), b[0], b[1], 1.4 * (1 - h), 1.4 * (1 - h) + 0.05, 0xFF9A40, a * tensao * (float) h * 0.7f, 0);
				}
			}
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			Entity e = entidade();
			if (e != null) fogo(p, e, t, pt, true);
		}
	}

	static final class Flecha extends Efeito {
		final Vec3 de;
		final Vec3 ate;
		final int viagem;
		final Vec3 abre;
		Vec3[] solo;

		Flecha(Vec3 de, Vec3 ate, int viagem) {
			super(viagem + 34);
			this.de = de;
			this.ate = ate;
			this.viagem = viagem;
			Vec3 l = ate.subtract(de).cross(CIMA);
			abre = l.lengthSqr() < 1.0e-6 ? X : l.normalize();
			Som.tocar("fuga.solta", de, 64);
			Tremor.bater(de, 1, 16);
			Tremor.clarear(de, 0xFFC080, 0.55f, 18);
		}

		@Override
		void tick(ClientLevel n) {
			if (solo != null) return;
			double comp = de.distanceTo(ate);
			int nos = (int) Math.min(70, Math.max(2, comp / 0.9));
			solo = new Vec3[nos];
			for (int i = 0; i < nos; i++) {
				Vec3 q = de.lerp(ate, (i + 0.8) / nos);
				double y = Cortes.chao(n, q.x, q.y, q.z, 5);
				if (!Double.isNaN(y) && q.y - y < 3.5) solo[i] = new Vec3(q.x, y + 0.02, q.z);
			}
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			double f = Math.min(1, t / viagem);
			p.fita(de.lerp(ate, Math.max(0, f - 0.5)), de.lerp(ate, f), 0.1, 1.5, 0x140302, 0, 0.55f * some(t, viagem, viagem + 8));
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			double f = Math.min(1, t / viagem);
			double comp = Math.max(1, de.distanceTo(ate));
			Vec3 c = de.lerp(ate, f);
			Vec3 dir = ate.subtract(de).normalize();
			Vec3 cauda = de.lerp(ate, Math.max(0, f - 11 / comp));
			float a = some(t, viagem, viagem + 8);
			rastro(p, t, false);
			p.fita(cauda, c, 0.1, 1.0, 0xE02A06, 0, a * 0.7f);
			p.fita(cauda, c, 0.03, 0.4, 0xFFA030, 0, a);
			p.fita(cauda, c, 0.01, 0.13, 0xFFF6D0, 0, a);
			Vec3[] b = Pincel.base(dir);
			for (int i = 0; i < 18; i++) {
				double g = i * 2.4 + t * 0.7;
				Vec3 lado = b[0].scale(Math.cos(g)).add(b[1].scale(Math.sin(g)));
				Fogo.labareda(p, c.subtract(dir.scale(acaso(i, 1) * 3)), lado.scale(0.4).subtract(dir).normalize(), 2.6, 0.34, t, i, Fogo.FUGA, a);
			}
			// O disparo: um aro fino de pressão e o ar jogado para trás
			double r = 0.3 + Pincel.suave(t / 9) * 2.6;
			p.onda(de, b[0], b[1], r, r + 0.05, 0xFFE0A0, some(t, 1, 9), 0);
			p.onda(de, b[0], b[1], r * 0.7, r, 0xFF5A18, 0, 0.35f * some(t, 0, 8));
			for (int i = 0; i < 16; i++) {
				double g = i * 2.39996, vai = Pincel.suave(t / 10) * (1.6 + 2.4 * acaso(i, 51));
				Vec3 fora = b[0].scale(Math.cos(g)).add(b[1].scale(Math.sin(g))).scale(0.9).subtract(dir.scale(0.75)).normalize();
				p.fita(de.add(fora.scale(vai * 0.45 + 0.3)), de.add(fora.scale(vai + 0.35)), 0.004, 0.05, 0xFFC070, 0, some(t, 3, 11) * 0.8f);
			}
			p.brilho(c, 1.7, 0xFF7A1A, a * 0.8f);
			if (f < 1) voando(p, c, dir, t, a, false);
		}

		/** Por onde a flecha passou, o chão pega fogo: labaredas que crescem e morrem em ordem. */
		private void rastro(Pincel p, float t, boolean cheio) {
			if (solo == null) return;
			for (int i = 0; i < solo.length; i++) {
				if (solo[i] == null) continue;
				float s = t - (float) i / solo.length * viagem;
				if (s < 0 || s > 26) continue;
				float vivo = Pincel.suave(s / 4) * some(s, 9, 26);
				for (int e = -1; e <= 1; e += 2) FogoCel.lingua(p, solo[i].add(abre.scale(e * (0.12 + 0.3 * acaso(i, 52 + e)))), abre.scale(e * 0.35).add(0, 1, 0).normalize(), (0.5 + 1.2 * acaso(i, 54 + e)) * vivo, 0.13, t, i * 2 + e, Math.min(1, vivo * 2), cheio);
			}
		}

		private void voando(Pincel p, Vec3 c, Vec3 dir, float t, float a, boolean cheio) {
			Vec3[] b = Pincel.base(dir);
			FogoCel.ponta(p, c.subtract(dir.scale(1.4)), dir, b[0], 1.7, t, a, cheio);
			for (int j = 0; j < 4; j++) {
				int n = 14;
				Vec3[] v = new Vec3[n];
				double[] w = new double[n];
				double anda = Math.min(9, c.distanceTo(de));
				for (int k = 0; k < n; k++) {
					double u = k / (n - 1.0), g = j * Math.TAU / 4 + u * 5 - t * 0.6;
					v[k] = c.subtract(dir.scale(1.2 + u * anda)).add(b[0].scale(Math.cos(g) * 0.45)).add(b[1].scale(Math.sin(g) * 0.45));
					w[k] = 0.24 * (1 - u) + 0.01;
				}
				FogoCel.fita(p, v, w, t, j * 9, a, cheio);
			}
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			double f = Math.min(1, t / viagem);
			rastro(p, t, true);
			if (f < 1) voando(p, de.lerp(ate, f), ate.subtract(de).normalize(), t, some(t, viagem, viagem + 8), true);
		}
	}

	/** Esfera que incha engolindo tudo, estoura em coluna e depois recolhe. */
	static final class Impacto extends Efeito {
		static final int ESFERA = 80, RECUO = 225, FIM = 305;
		final int dono;
		final Vec3 c;
		final double raio;

		Impacto(int dono, Vec3 c, double raio) {
			super(FIM + 70);
			this.dono = dono;
			this.c = c;
			this.raio = raio;
			Som.tocar("fuga.fim", c, 110);
			Tremor.bater(c, 0.9, 50);
			Tremor.clarear(c, 0xFFB060, 0.5f, 40);
			Marcas.por(new Marcas.Poca(c, raio * 1.15, Marcas.INFERNO, 100, 215), true);
		}

		@Override
		void tick(ClientLevel n) {
			var r = n.getRandom();
			if (idade == ESFERA - 16) {
				var eu = Minecraft.getInstance().player;
				if (eu != null && eu.position().distanceTo(c) > 18) Cinematica.comecar(dono, Cinematica.FUGA_FIM, 0, c);
			}
			if (idade < ESFERA) {
				// Nos últimos ticks tudo cala e escurece; é o escuro que dá força ao estouro
				if (idade < ESFERA - 10) Tremor.bater(c, 0.05 + 0.09 * idade / ESFERA, 45);
				else Tremor.clarear(c, 0x000000, 0.25f + 0.07f * (idade - ESFERA + 10), 110);
				return;
			}
			if (idade == ESFERA) {
				Tremor.bater(c, 1, 90);
				Tremor.impacto(c, 110);
			}
			if (idade == ESFERA + 4) Tremor.clarear(c, 0xFFC890, 0.6f, 110);
			if (idade < RECUO) {
				Tremor.bater(c, 0.12, 55);
			}
		}

		private double esfera(float t) {
			// Nasce, incha em pulsos e encolhe um instante antes de estourar
			double cresce = 0.8 + 5.0 * fase(t, 2, 68) + 0.25 * Math.sin(t * 0.5);
			return cresce * Pincel.suave(t / 5) * (1 - 0.8 * fase(t, 71, ESFERA));
		}

		@Override
		void sombra(Pincel p, float t, float pt) {
			float a = some(t, FIM, vida);
			p.disco(c.add(0, 0.04, 0), X, Z, raio * 1.35 * fase(t, 0, 90), 0x0C0201, 0.9f * a, 0);
			if (t < ESFERA) {
				double r = esfera(t);
				Vec3 o = c.add(0, r * 0.75, 0);
				p.brilho(o, r * 1.9, 0x140201, 0.8f);
				for (int i = 0; i < 30; i++) {
					double el = Math.asin(1 - 2 * (i + 0.5) / 30), g = i * 2.39996 - t * 0.04;
					Vec3 d = new Vec3(Math.cos(g) * Math.cos(el), Math.sin(el), Math.sin(g) * Math.cos(el));
					Fogo.corpo(p, o.add(d.scale(r * 0.7)), d.add(d.cross(CIMA).scale(0.9)).add(0, 0.6, 0).normalize(), r * 1.2, r * 0.26, t, i + 30, Fogo.FUGA, 0.85f);
				}
				return;
			}
			float col = fase(t, ESFERA, ESFERA + 8) * some(t, RECUO, FIM);
			for (int i = 0; i < 14; i++) {
				double g = i * Math.TAU / 14 + t * 0.012;
				double r = raio * (0.5 + 0.45 * col);
				Fogo.fumaca(p, c.add(Math.cos(g) * r, 0, Math.sin(g) * r), new Vec3(Math.cos(g) * 0.12, 1, Math.sin(g) * 0.12).normalize(), 46 * fase(t, ESFERA, ESFERA + 26), 3.4, t, i, 0.5f * a * Math.max(col, 0.35f));
			}
			double r = raio * (0.12 + 0.88 * some(t, RECUO, FIM)), alto = 64 * Pincel.suave((t - ESFERA) / 16);
			for (int i = 0; i < 40; i++) {
				double sobe = (t * (0.02 + 0.01 * acaso(i, 13)) + acaso(i, 14)) % 1;
				double g = i * 2.39996 + t * 0.09 + sobe * 3;
				Vec3 radial = new Vec3(Math.cos(g), 0, Math.sin(g)), giro = new Vec3(-Math.sin(g), 0, Math.cos(g));
				Fogo.corpo(p, c.add(radial.scale(r * 0.95)).add(0, sobe * alto * 0.8, 0), giro.scale(0.5).add(radial.scale(0.25)).add(0, 1.1, 0).normalize(), 9 + 6 * acaso(i, 15), r * 0.26, t, i + 90, Fogo.FUGA, 0.85f * col * (float) Math.min(1, (1 - sobe) * 1.6));
			}
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			if (t < ESFERA) {
				double r = esfera(t);
				Vec3 o = c.add(0, r * 0.75, 0);
				p.brilho(o, r * 2.6, 0xFF3A08, 0.45f);
				p.brilho(o, r * 1.25, 0xFF7A1C, 0.85f);
				p.brilho(o, r * 0.8, 0xFFE9B0, 1);
				for (int i = 0; i < 44; i++) {
					double el = Math.asin(1 - 2 * (i + 0.5) / 44), g = i * 2.39996 + t * 0.05;
					Vec3 d = new Vec3(Math.cos(g) * Math.cos(el), Math.sin(el), Math.sin(g) * Math.cos(el));
					Vec3 tang = d.cross(CIMA);
					Fogo.labareda(p, o.add(d.scale(r * 0.8)), d.add(tang.scale(0.9)).add(0, 0.6, 0).normalize(), r * (0.7 + acaso(i, 2) * 0.7), r * 0.2, t, i, Fogo.FUGA, 0.9f);
				}
				for (int k = 0; k < 4; k++) {
					double f = 1 - (t * 0.035 + k / 4.0) % 1;
					p.onda(c.add(0, 0.1, 0), X, Z, raio * 1.2 * f, raio * 1.2 * f + 0.7, 0xFF5A18, 0.7f * (float) (1 - f), 0);
				}
				return;
			}
			float s = t - ESFERA;
			float vivo = fase(t, ESFERA, ESFERA + 6);
			float recolhe = some(t, RECUO, FIM);
			float a = some(t, FIM - 20, FIM + 4);
			double r = raio * (0.35 + 0.65 * vivo) * (0.12 + 0.88 * recolhe) * (1 + 0.04 * Math.sin(t * 0.8));
			double alto = 64 * Pincel.suave(s / 16);
			// Miolo e corpo da coluna
			p.fita(c, c.add(0, alto, 0), r * 1.25, r * 0.9, 0xE82A06, 0.55f * a, 0.1f * a);
			p.fita(c, c.add(0, alto, 0), r * 0.8, r * 0.5, 0xFF7A1E, 0.6f * a, 0.15f * a);
			p.fita(c, c.add(0, alto * 0.95, 0), r * 0.4, r * 0.2, 0xFFE6A8, 0.75f * a, 0.1f * a);
			for (int i = 0; i < 46; i++) {
				double sobe = (t * (0.022 + 0.01 * acaso(i, 3)) + acaso(i, 4)) % 1;
				double g = i * 2.39996 + t * 0.10 + sobe * 3;
				Vec3 radial = new Vec3(Math.cos(g), 0, Math.sin(g));
				Vec3 giro = new Vec3(-Math.sin(g), 0, Math.cos(g));
				Vec3 b = c.add(radial.scale(r * (0.86 + 0.2 * Math.sin(i))).add(0, sobe * alto * 0.85, 0));
				Fogo.labareda(p, b, giro.scale(0.55).add(radial.scale(0.25)).add(0, 1.1, 0).normalize(), 7 + 6 * acaso(i, 5), r * 0.2, t, i, Fogo.FUGA, a * (float) Math.min(1, (1 - sobe) * 1.6) * 0.9f);
			}
			// Saia de fogo rente ao chão
			for (int i = 0; i < 40; i++) {
				double g = i * Math.TAU / 40 + acaso(i, 6);
				Vec3 d = new Vec3(Math.cos(g), 0, Math.sin(g));
				Fogo.labareda(p, c.add(d.scale(r * 1.08)), d.scale(0.55).add(0, 1, 0).normalize(), 2.4 + 3 * acaso(i, 7), 0.8, t, i + 60, Fogo.FUGA, a);
			}
			for (int k = 0; k < 3; k++) {
				double onda = Pincel.suave((s - k * 4) / 34) * raio * (3.4 - k * 0.7);
				if (s > k * 4) p.onda(c.add(0, 0.14 + k * 0.05, 0), X, Z, onda, onda + (k == 0 ? 0.35 : 0.7), k == 0 ? 0xFFF0C8 : 0xFF6A1C, some(s, 4, 36), 0);
			}
			frente(p, s, t, false);
			resto(p, t, false);
			if (s < 14) p.fita(c, c.add(0, 150, 0), 2.6 * (1 - s / 14), 1.2 * (1 - s / 14), 0xFFD9A0, 1, 0.3f);
			p.brilho(c.add(0, 4, 0), r * 2.6, 0xFF5A14, 0.4f * a);
		}

		/** O miolo escuro do estouro: por meio segundo a coluna é quase só fumaça e pedra, com o fogo vazando pelas frestas. */
		private void escuro(Pincel p, float s, float t) {
			float a = some(s, 16, 40);
			if (s < 1 || a <= 0) return;
			for (int i = 0; i < 30; i++) {
				double g = i * 2.39996, r = raio * (0.5 + 0.75 * Pincel.suave(s / 26)) * (0.6 + 0.5 * acaso(i, 71)), sobe = (3 + 26 * acaso(i, 72)) * Pincel.suave(s / 20);
				Vec3 fora = new Vec3(Math.cos(g), 0, Math.sin(g));
				FogoCel.linguaCor(p, c.add(fora.scale(r)).add(0, sobe * 0.7, 0), fora.scale(0.5).add(0, 1, 0).normalize(), (7 + 8 * acaso(i, 73)) * Pincel.suave(s / 8), raio * (0.16 + 0.1 * acaso(i, 74)), t, i + 500, a, true, FogoCel.CARVAO);
			}
			Cortes.lascas(p, c, raio * 1.5, 40, s, 70, 17, 9, Cortes.Camada.MIOLO);
		}

		/** A frente de fogo que corre pelo chão quando a esfera estoura: alta no começo, morre longe. */
		private void frente(Pincel p, float s, float t, boolean cheio) {
			if (s < 0 || s > 34) return;
			double r = raio * (0.7 + 1.35 * Pincel.suave(s / 34));
			float a = some(s, 16, 34);
			int n = 72;
			for (int i = 0; i < n; i++) {
				double g = i * Math.TAU / n + acaso(i, 61) * 0.1, d = r * (0.9 + 0.2 * acaso(i, 62));
				Vec3 fora = new Vec3(Math.cos(g), 0, Math.sin(g));
				FogoCel.lingua(p, c.add(fora.scale(d)).add(0, 0.03, 0), fora.scale(0.55).add(0, 1, 0).normalize(), (2.8 + 3 * acaso(i, 63)) * Math.sqrt(a) * Pincel.suave((s + 1) / 5), 0.42, t, i + 300, Math.min(1, a * 2), cheio);
			}
		}

		/** O que sobra: chão rachado em brasa, que vai esfriando, e fagulhas que sobem devagar. */
		private void resto(Pincel p, float t, boolean cheio) {
			float a = fase(t, ESFERA + 6, ESFERA + 40) * some(t, FIM, vida);
			if (a <= 0.02f) return;
			Carga.brasas(p, c, fase(t, ESFERA, ESFERA + 40), raio * 0.3, 90, t, a, cheio);
			if (cheio) return;
			for (int i = 0; i < 90; i++) {
				double sobe = (t * (0.003 + 0.004 * acaso(i, 64)) + acaso(i, 65)) % 1, g = acaso(i, 66) * Math.TAU + sobe * 1.5, r = raio * 1.5 * Math.sqrt(acaso(i, 67));
				Vec3 q = c.add(Math.cos(g) * r, 0.2 + sobe * 18, Math.sin(g) * r);
				p.fita(q, q.add(0.05, 0.28, 0.04), 0.01, 0.05, i % 3 == 0 ? 0xFFE9A0 : 0xFF7A28, 0, a * (float) Math.sin(sobe * Math.PI));
			}
		}

		/** O corpo desenhado do fogo, por cima do clarão. */
		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			if (t < ESFERA) {
				double r = esfera(t);
				Vec3 o = c.add(0, r * 0.75, 0);
				for (int i = 0; i < 26; i++) {
					double el = Math.asin(1 - 2 * (i + 0.5) / 26), g = i * 2.39996 + t * 0.045;
					Vec3 d = new Vec3(Math.cos(g) * Math.cos(el), Math.sin(el), Math.sin(g) * Math.cos(el));
					FogoCel.lingua(p, o.add(d.scale(r * 0.72)), d.scale(0.8).add(d.cross(CIMA).scale(0.8)).add(0, 0.55, 0).normalize(), r * (0.7 + 0.6 * acaso(i, 2)), r * 0.13, t, i, 1, true);
				}
				return;
			}
			frente(p, t - ESFERA, t, true);
			resto(p, t, true);
			float col = fase(t, ESFERA, ESFERA + 8) * some(t, RECUO, FIM), a = Math.min(1, col * 1.6f);
			double r = raio * (0.12 + 0.88 * some(t, RECUO, FIM)), alto = 64 * Pincel.suave((t - ESFERA) / 16);
			for (int i = 0; i < 34; i++) {
				double sobe = (t * (0.018 + 0.01 * acaso(i, 13)) + acaso(i, 14)) % 1, g = i * 2.39996 + t * 0.09 + sobe * 3;
				Vec3 radial = new Vec3(Math.cos(g), 0, Math.sin(g)), giro = new Vec3(-Math.sin(g), 0, Math.cos(g));
				FogoCel.lingua(p, c.add(radial.scale(r * 0.96)).add(0, sobe * alto * 0.7, 0), giro.scale(0.55).add(radial.scale(0.2)).add(0, 1.1, 0).normalize(), 8 + 7 * acaso(i, 15), r * 0.1, t, i, a * (float) Math.min(1, (1 - sobe) * 2), true);
			}
			for (int i = 0; i < 26; i++) {
				double g = i * Math.TAU / 26 + acaso(i, 6);
				Vec3 d = new Vec3(Math.cos(g), 0, Math.sin(g));
				FogoCel.lingua(p, c.add(d.scale(r * 1.06)), d.scale(0.5).add(0, 1, 0).normalize(), 2.4 + 2.6 * acaso(i, 7), 0.5, t, i + 60, a, true);
			}
			escuro(p, t - ESFERA, t);
		}
	}
}
