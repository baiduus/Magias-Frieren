package br.magias.frieren.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Os cortes do Santuário. Um corte é uma ausência: uma fresta preta, reta e lisa, com a borda acesa. Ele nasce como um fio branco
 * quente que corre de uma ponta à outra, abre, esfria para carmim e fecha. Nada treme e nada faz curva. O que ele atravessa responde:
 * o chão ganha um sulco e o ar empurrado varre para os lados.
 */
final class Cortes {
	private static final int CARMIM = 0xE0102A, FIO = 0xFFE2DC, NANQUIM = 0x070003;
	private static final Vec3 CIMA = new Vec3(0, 1, 0);

	private Cortes() {
	}

	/** Camadas de desenho de um rasgo. */
	enum Camada { NEVOA, LUZ, MIOLO }

	private static double acaso(int i, int k) {
		double v = Math.sin(i * 127.1 + k * 311.7) * 43758.5453;
		return v - Math.floor(v);
	}

	private static final int ACO = 0xFFF4EE, POEIRA = 0x8E8070;
	private static final int PARTES = 4;

	/** Cor da borda conforme o calor: branco, coral, carmim e vinho. */
	static int brasa(double calor) {
		float q = (float) Math.clamp(calor, 0, 1);
		return q > 0.6f ? Pincel.misturar(0xFF6A58, ACO, (q - 0.6f) / 0.4f) : q > 0.25f ? Pincel.misturar(CARMIM, 0xFF6A58, (q - 0.25f) / 0.35f) : Pincel.misturar(0x7A0616, CARMIM, q / 0.25f);
	}

	/** Lente: cheia no meio e afiada nas duas pontas, sem quina. */
	private static double lente(double x) {
		return Math.pow(1 - x * x, 1.35);
	}

	/** Linha em forma de lente do ponto a ao ponto b. Com "macia", as bordas se apagam. */
	private static void agulha(Pincel p, Vec3 a, Vec3 b, double larg, int cor, float alfa, boolean macia) {
		if (larg <= 0.0004 || alfa <= 0.01f || a.distanceToSqr(b) < 1.0e-4) return;
		Vec3 antes = a;
		double l0 = 0;
		for (int i = 1; i <= PARTES * 2; i++) {
			double f = (double) i / (PARTES * 2), l1 = larg * lente(f * 2 - 1);
			Vec3 q = a.lerp(b, f);
			if (macia) p.fita(antes, q, l0, l1, cor, alfa, alfa);
			else p.barra(antes, q, l0, l1, cor, alfa, alfa);
			antes = q;
			l0 = l1;
		}
	}

	/**
	 * O corte inteiro, de a até b. "Abre" é o quanto a fresta preta aparece e "calor" (1 a 0) é a temperatura da borda.
	 */
	private static void rasgo(Pincel p, Vec3 a, Vec3 b, double w, double abre, double calor, float alfa, Camada k) {
		if (k == Camada.NEVOA || alfa <= 0.01f) return;
		Vec3 u = b.subtract(a);
		double comp = u.length();
		if (comp < 0.02) return;
		// Perto da câmera a linha afina: um corte que passa rente ao rosto continua sendo um fio, não uma parede
		Vec3 perto = a.add(u.scale(Math.clamp(p.cam.subtract(a).dot(u) / (comp * comp), 0, 1)));
		w *= Math.clamp(p.cam.distanceTo(perto) / 7, 0.12, 1);
		float q = (float) Math.clamp(calor, 0, 1);
		if (k == Camada.LUZ) {
			agulha(p, a, b, w * 3.4 + 0.02, CARMIM, alfa * (0.16f + 0.2f * q), true);
			agulha(p, a, b, w * (1.3 + 1.2 * q) + 0.012, brasa(q), alfa * (0.25f + 0.65f * q), true);
		} else {
			agulha(p, a, b, w * 1.32 + 0.003, brasa(q), alfa, false);
			agulha(p, a, b, w * Math.clamp(abre, 0, 1), NANQUIM, alfa, false);
		}
	}

	/** Corte aberto no ar, na linha do tempo completa: corre, abre, esfria e fecha. */
	static void fio(Pincel p, Vec3 c, Vec3 u, double comp, double larg, float t, float dura, Camada k) {
		if (t < 0 || t > dura) return;
		double corre = Pincel.suave((t + 0.35f) / 1.9f), abre = Pincel.suave((t - 0.9f) / 2.2f), fecha = Math.clamp((t - dura * 0.5) / (dura * 0.5), 0, 1);
		Vec3 a = c.subtract(u.scale(comp * 0.5)), b = a.add(u.scale(comp * corre));
		// Fecha das pontas para o meio
		Vec3 m = a.lerp(b, 0.5);
		double fica = 1 - 0.55 * fecha * fecha;
		rasgo(p, m.lerp(a, fica), m.lerp(b, fica), larg * (0.4 + 0.6 * abre) * (1 - fecha * fecha), abre * (1 - fecha) * 0.86, 1 - (t - 0.8) / (dura * 0.55), 1 - Pincel.suave((t - dura * 0.8f) / (dura * 0.2f)), k);
	}

	/** Lâmina em voo: a mesma linha reta, com o ar se fechando atrás dela. u é o comprimento, v é para onde ela anda. */
	static void lamina(Pincel p, Vec3 c, Vec3 u, Vec3 v, double raio, double larg, double cauda, float a, Camada k) {
		if (a <= 0.02f || raio <= 0.02) return;
		Vec3 x = c.subtract(u.scale(raio)), z = c.add(u.scale(raio)), f = c.subtract(v.scale(cauda));
		if (k == Camada.LUZ) {
			int m = Pincel.cor(CARMIM, a * 0.2f), o = Pincel.cor(CARMIM, 0);
			p.quad(x, o, c, m, f, o, x, o);
			p.quad(c, m, z, o, z, o, f, o);
			// Fios de ar que escorrem da lâmina
			for (int i = -2; i <= 2; i++) {
				double h = i / 3.0;
				Vec3 q = c.add(u.scale(raio * h));
				p.fita(q, q.subtract(v.scale(cauda * (1 - Math.abs(h)) * (i % 2 == 0 ? 1.2 : 0.7))), larg * 0.8 + 0.006, 0.002, i % 2 == 0 ? 0xFFD8CC : CARMIM, a * 0.5f, 0);
			}
		}
		rasgo(p, x, z, larg, 0.7, 0.75, a, k);
	}

	/** Marca comprida no chão: abre quente quando o corte passa, esfria e se fecha. */
	static final class Sulco {
		final List<Vec3> v = new ArrayList<>();
		final List<Float> quando = new ArrayList<>();
		final double larg;

		Sulco(double larg) {
			this.larg = larg;
		}

		void ponto(Vec3 q, float t) {
			v.add(q);
			quando.add(t);
		}

		void desenhar(Pincel p, float t, float dura, Camada k) {
			int n = v.size();
			for (int i = 1; i < n; i++) {
				Vec3 a = v.get(i - 1), b = v.get(i);
				float s = t - quando.get(i);
				if (s < 0 || s > dura || a.distanceToSqr(b) > 6 || Math.abs(a.y - b.y) > 1.2) continue;
				double fecha = 1 - Pincel.suave((s - dura * 0.5f) / (dura * 0.5f)), f0 = (i - 1.0) / (n - 1), f1 = (double) i / (n - 1);
				Vec3 l = b.subtract(a).cross(CIMA);
				if (l.lengthSqr() < 1.0e-9) continue;
				l = l.normalize();
				Vec3 l0 = l.scale(larg * fecha * (0.12 + lente(f0 * 2 - 1))), l1 = l.scale(larg * fecha * (0.12 + lente(f1 * 2 - 1)));
				double calor = 1 - s / 13;
				if (k == Camada.MIOLO) {
					int c = Pincel.cor(brasa(calor), 1), m = Pincel.cor(NANQUIM, 1);
					p.quad(a.subtract(l0.scale(1.5)), c, b.subtract(l1.scale(1.5)), c, b.add(l1.scale(1.5)), c, a.add(l0.scale(1.5)), c);
					Vec3 h = new Vec3(0, 0.006, 0);
					p.quad(a.subtract(l0).add(h), m, b.subtract(l1).add(h), m, b.add(l1).add(h), m, a.add(l0).add(h), m);
				} else if (k == Camada.LUZ) {
					float q = (float) (Math.clamp(calor, 0, 1) * 0.6 + 0.14 * fecha);
					int c = Pincel.cor(CARMIM, q), z = Pincel.cor(CARMIM, 0);
					Vec3 g0 = l0.scale(6), g1 = l1.scale(6);
					p.quad(a, c, b, c, b.add(g1), z, a.add(g0), z);
					p.quad(a, c, b, c, b.subtract(g1), z, a.subtract(g0), z);
				}
			}
		}

		/** O ar que o corte empurra: véus de poeira rente ao chão, que saem dos dois lados e se esticam. */
		void vento(Pincel p, float t, double forca, int salto) {
			for (int i = 1; i < v.size(); i += salto) {
				Vec3 q = v.get(i), l = q.subtract(v.get(i - 1)).cross(CIMA);
				if (l.lengthSqr() < 1.0e-9) continue;
				l = l.normalize();
				for (int e = -1; e <= 1; e += 2) varrer(p, q, l.scale(e), t - quando.get(i) - (float) acaso(i, 61 + e) * 2, forca * (0.6 + 0.7 * acaso(i, 64 + e)), i * 2 + e);
			}
		}
	}

	/** Um véu de poeira: sai rápido, freia, estica e some. */
	static void varrer(Pincel p, Vec3 q, Vec3 d, float s, double forca, int i) {
		float dura = 11 + 7 * (float) acaso(i, 71);
		if (s < 0 || s > dura) return;
		double f = Pincel.suave(s / dura), vai = forca * f, comp = forca * (0.45 + 0.65 * f) * Math.min(1, s / 2);
		Vec3 desvia = new Vec3(-d.z, 0, d.x).scale((acaso(i, 72) - 0.5) * 0.5 * vai);
		Vec3 b = q.add(d.scale(vai + 0.08)).add(desvia).add(0, 0.07 + 0.3 * f * acaso(i, 73), 0), a = b.subtract(d.scale(comp)).subtract(desvia.scale(0.4)).add(0, -0.04 * f, 0);
		// Fio comprido em forma de lente, fraco e da cor da terra: de noite não acende e nunca vira losango
		agulha(p, a, b, 0.035 + 0.075 * f, POEIRA, (float) (0.4 * Math.pow(1 - s / dura, 1.2)), true);
		agulha(p, a.add(desvia.scale(0.3)).add(0, 0.05, 0), b.lerp(a, 0.3), 0.02 + 0.05 * f, POEIRA, (float) (0.28 * Math.pow(1 - s / dura, 1.2)), true);
	}

	/** Risca no sulco o caminho de "de" andando "comp" na direção dada, onde houver chão perto. */
	private static void riscar(ClientLevel n, Sulco s, Vec3 de, Vec3 dir, double comp, double passo, float inicio, double porTick, double perto) {
		for (double x = 0; x <= comp; x += passo) {
			Vec3 q = de.add(dir.scale(x));
			double y = chao(n, q.x, q.y, q.z, 5);
			if (!Double.isNaN(y) && Math.abs(q.y - y) < perto) s.ponto(new Vec3(q.x, y + 0.03, q.z), inicio + (float) (x / porTick));
		}
	}

	private static Vec3 naCamera(Vec3 c) {
		Vec3 cam = Minecraft.getInstance().gameRenderer.mainCamera().position();
		Vec3 d = c.subtract(cam);
		return d.lengthSqr() < 1.0e-4 ? new Vec3(0, 0, 1) : d.normalize();
	}

	/** Base de todo golpe de corte: desenha a mesma forma nas três camadas. */
	abstract static class Corte extends Efeito {
		Corte(int vida) {
			super(vida);
		}

		abstract void forma(Pincel p, float t, Camada k);

		@Override
		void sombra(Pincel p, float t, float pt) {
			forma(p, t, Camada.NEVOA);
		}

		@Override
		void luz(Pincel p, float t, float pt) {
			forma(p, t, Camada.LUZ);
		}

		@Override
		void sombraDepois(Pincel p, float t, float pt) {
			forma(p, t, Camada.MIOLO);
		}
	}

	/** Altura do chão perto de um ponto, ou NaN quando não há chão por perto. */
	static double chao(ClientLevel n, double x, double y, double z, int abaixo) {
		for (int k = 1; k >= -abaixo; k--) {
			BlockPos b = BlockPos.containing(x, y + k, z);
			if (!n.getBlockState(b).getCollisionShape(n, b).isEmpty()) {
				double topo = b.getY() + n.getBlockState(b).getCollisionShape(n, b).max(net.minecraft.core.Direction.Axis.Y);
				return topo > y + 1.6 ? Double.NaN : topo;
			}
		}
		return Double.NaN;
	}

	// ------------------------------------------------------------------ Desmantelar

	/**
	 * 0,00 s sai um fio branco; até 0,15 s voa, com o ar se fechando atrás e um sulco abrindo no chão; no alvo, o corte corre de uma
	 * ponta à outra, abre, solta um jato fino e fecha. Três seguidos crescem; na Enxurrada, vêm finos e curtos.
	 */
	static final class Desmantelar extends Corte {
		private static Desmantelar ultimo;
		final Vec3 de, ate, dir, u;
		final double comp;
		final float viagem;
		final double tam;
		final int ordem;
		final boolean leve;
		final Sulco sulco;
		final long semente;

		Desmantelar(Vec3 de, Vec3 ate, int semente) {
			super(38);
			this.de = de;
			this.ate = ate;
			this.semente = semente;
			leve = ultimo != null && ultimo.idade < 3;
			ordem = leve || ultimo == null || ultimo.idade > 5 ? 0 : Math.min(2, ultimo.ordem + 1);
			ultimo = this;
			Vec3 d = ate.subtract(de);
			comp = Math.max(0.1, d.length());
			dir = d.normalize();
			viagem = (float) Math.max(2.4, comp / 4.2);
			Vec3[] b = Pincel.base(dir);
			Random r = new Random(semente);
			// Sempre inclinado: nem deitado como cerca, nem em pé como poste
			double g = (0.18 + 0.64 * r.nextDouble()) * Math.PI / 2 * (r.nextInt(2) == 0 ? 1 : -1);
			tam = leve ? 1.5 + r.nextDouble() * 0.8 : 2.3 + ordem * 0.75;
			u = b[0].scale(Math.cos(g)).add(b[1].scale(Math.sin(g)));
			sulco = new Sulco(leve ? 0.022 : 0.035 + ordem * 0.012);
			Som.corte(de, 0.8f, 1.05f);
		}

		@Override
		void tick(ClientLevel n) {
			if (idade == 0) riscar(n, sulco, de.add(dir.scale(1.6)), dir, comp - 1.6, 0.7, 1.6f / (float) comp * viagem, comp / viagem, 1.9);
		}

		@Override
		void forma(Pincel p, float t, Camada k) {
			float f = t / viagem;
			if (f <= 1) {
				double cresce = tam * (0.35 + 0.65 * Pincel.suave(f * 1.4f));
				lamina(p, de.add(dir.scale(f * comp)), u, dir, cresce, leve ? 0.018 : 0.03 + ordem * 0.006, Math.min(f * comp + 0.2, 2 + comp * 0.12), Math.min(1, t + 0.3f), k);
			}
			float s = t - viagem;
			Vec3 o = ate.subtract(dir.scale(0.15));
			fio(p, o, u, tam * (leve ? 2 : 2.7), leve ? 0.024 : 0.042 + ordem * 0.01, s, leve ? 8 : 13 + ordem * 2, k);
			if (k == Camada.LUZ && s >= 0) {
				Choque.faiscas(p, o, u.add(dir.scale(0.6)), 0.28, leve ? 3 : 8 + ordem * 4, s, 0.6f, 10, 0.42, CARMIM, ACO, semente);
				if (s < 1.4f && !leve) p.brilho(o, 0.5 + ordem * 0.2, ACO, (1 - s / 1.4f) * 0.7f);
			}
			sulco.desenhar(p, t, leve ? 14 : 28, k);
			if (k == Camada.NEVOA) sulco.vento(p, t, leve ? 0.8 : 1.5 + ordem * 0.5, leve ? 4 : 2);
		}
	}

	// ------------------------------------------------------------------ Clivar

	/**
	 * Os cortes caem no corpo cada vez mais depressa e maiores. Nos golpes fortes, tudo para por um instante e um último corte
	 * divide o alvo.
	 */
	static final class Clivar extends Corte {
		final Vec3 c, u, w, frente;
		final double tamanho;
		final int cortes;
		final float junta;
		final boolean forte;
		final double[] giro, desvio;
		final Sulco sulco = new Sulco(0.055);

		Clivar(Vec3 c, double tamanho, int cortes) {
			super(cortes > 6 ? 40 : 14 + cortes);
			this.c = c;
			this.tamanho = tamanho;
			this.cortes = cortes;
			forte = cortes > 6;
			junta = cortes * 0.68f;
			frente = naCamera(c);
			Vec3[] b = Pincel.base(frente);
			u = b[0];
			w = b[1];
			Random r = new Random(System.nanoTime());
			double base = r.nextDouble() * Math.PI;
			giro = new double[cortes];
			desvio = new double[cortes];
			for (int i = 0; i < cortes; i++) {
				// Cruzados, mas nunca no mesmo ângulo: não vira grade
				giro[i] = base + (i % 2) * Math.PI * 0.5 + (r.nextDouble() - 0.5) * 0.5;
				desvio[i] = cortes < 3 ? 0 : ((i * 0.382 + 0.2) % 1 - 0.5) * 0.95;
			}
			Som.corte(c, forte ? 1 : cortes > 2 ? 0.75f : 0.5f, forte ? 0.85f : 1.1f);
		}

		private Vec3 fim() {
			return u.scale(0.8).add(w.scale(0.6)).normalize();
		}

		private float ultimo() {
			return junta + 2.6f;
		}

		@Override
		void tick(ClientLevel n) {
			if (!forte) return;
			if (idade == 0) {
				Vec3 d = new Vec3(fim().x, 0, fim().z);
				double y = chao(n, c.x, c.y, c.z, 6);
				if (d.lengthSqr() < 0.01 || Double.isNaN(y) || Math.abs(fim().y) < 0.15) return;
				// Só onde a linha encosta no chão
				Vec3 toca = c.add(fim().scale((y - c.y) / fim().y));
				riscar(n, sulco, toca.add(0, 0.3, 0).subtract(d.normalize().scale(tamanho * 0.7)), d.normalize(), tamanho * 1.4, 0.25, ultimo(), 5, tamanho);
			}
			if (idade == (int) ultimo()) {
				Som.corte(c, 1, 0.7f);
				Tremor.clarear(c, 0x300006, 0.35f, 12);
				Tremor.bater(c, 0.4, 14);
			}
		}

		/** A hora de cada corte: os intervalos vão encolhendo. */
		private float hora(int i) {
			double f = (double) i / cortes;
			return (float) (junta * (1 - Math.pow(1 - f, 1.8)));
		}

		@Override
		void forma(Pincel p, float t, Camada k) {
			Vec3 perto = c.subtract(frente.scale(0.35));
			for (int i = 0; i < cortes; i++) {
				Vec3 d = u.scale(Math.cos(giro[i])).add(w.scale(Math.sin(giro[i]))), l = u.scale(-Math.sin(giro[i])).add(w.scale(Math.cos(giro[i])));
				double f = cortes < 3 ? 0.35 : (double) i / (cortes - 1);
				float s = t - hora(i), dura = forte ? 7 + ultimo() - hora(i) : 10;
				fio(p, perto.add(l.scale(desvio[i] * tamanho)), i % 4 < 2 ? d : d.scale(-1), tamanho * (1.15 + 0.85 * f), 0.008 + tamanho * (0.005 + 0.005 * f), s, dura, k);
				if (k == Camada.LUZ && cortes > 1) Choque.faiscas(p, perto, i % 4 < 2 ? d : d.scale(-1), 0.22, 3, s, 0.4f, 8, 0.3, CARMIM, ACO, i * 31L + 7);
			}
			if (!forte) return;
			float s = t - ultimo();
			Vec3 o = c.subtract(frente.scale(0.5)), d = fim();
			fio(p, o, d, tamanho * 4.6, 0.062, s, 18, k);
			if (k == Camada.LUZ && s >= 0) {
				Choque.faiscas(p, o, d, 0.2, 16, s, 0.8f, 14, 0.6, CARMIM, ACO, 5);
				Choque.faiscas(p, o, d.scale(-1), 0.2, 12, s, 0.8f, 14, 0.5, CARMIM, ACO, 6);
				if (s < 2) p.brilho(o, 0.6, ACO, (1 - s / 2) * 0.8f);
			}
			sulco.desenhar(p, t, 22, k);
			if (k == Camada.NEVOA) sulco.vento(p, t, 2.2, 1);
		}
	}

	// ------------------------------------------------------------------ Grade

	/**
	 * A rede nasce num ponto entre as mãos e se abre fio por fio; avança inteira, e cada fio que toca o chão deixa um sulco. No fim, os
	 * fios se recolhem um depois do outro.
	 */
	static final class Grade extends Corte {
		private static final double LADO = 3.7;
		private static final int FIOS = 6;
		final Vec3 de, dir, u, w;
		final double comp;
		final int viagem;
		final Sulco[] sulcos = new Sulco[FIOS + 1];

		Grade(Vec3 de, Vec3 ate, int viagem) {
			super(viagem + 30);
			this.de = de;
			this.viagem = Math.max(1, viagem);
			comp = de.distanceTo(ate);
			dir = ate.subtract(de).normalize();
			Vec3[] b = Pincel.base(dir);
			// Inclinada, para ler como corte e não como cerca
			u = b[0].scale(0.924).add(b[1].scale(0.383));
			w = b[1].scale(0.924).subtract(b[0].scale(0.383));
			for (int i = 0; i <= FIOS; i++) sulcos[i] = new Sulco(0.04);
			Som.corte(de, 1, 0.82f);
			Som.corte(de, 1, 1.2f);
		}

		@Override
		void tick(ClientLevel n) {
			if (idade != 0) return;
			double y = chao(n, de.x, de.y, de.z, 6);
			if (Double.isNaN(y) || Math.abs(w.y) < 0.2) return;
			for (int i = 0; i <= FIOS; i++) {
				// Onde cada fio em pé encosta no chão enquanto a rede anda
				Vec3 o = de.add(u.scale((i - FIOS / 2.0) * LADO * 2 / FIOS));
				double desce = (y + 0.4 - o.y) / w.y;
				if (Math.abs(desce) > LADO * 1.12) continue;
				riscar(n, sulcos[i], o.add(w.scale(desce)).add(dir.scale(2)), dir, comp - 2, 1, (float) (2 / comp * viagem), comp / viagem, 2.2);
			}
		}

		@Override
		void forma(Pincel p, float t, Camada k) {
			float solta = t - viagem;
			double f = Math.clamp(t / viagem, 0, 1), passo = LADO * 2 / FIOS, nasce = Pincel.suave(t / 4.5f);
			Vec3 c = de.add(dir.scale(f * comp));
			double tras = Math.min(f * comp, 3.2) * (1 - Pincel.suave(solta / 5));
			for (int e = 0; e < 2; e++) {
				Vec3 x = e == 0 ? u : w, y = e == 0 ? w : u;
				for (int i = 0; i <= FIOS; i++) {
					double h = i - FIOS / 2.0;
					// Os do meio abrem primeiro e fecham por último
					double abre = Pincel.suave((t - (float) Math.abs(h) * 0.5f) / 3.2f), fecha = Pincel.suave((solta - 1.5f - (3 - (float) Math.abs(h)) * 1.3f - e * 0.8f) / 4.5f);
					double meio = LADO * 1.12 * abre;
					if (meio < 0.02 || fecha >= 1) continue;
					Vec3 o = c.add(y.scale(h * passo * nasce)), a = o.subtract(x.scale(meio)), b = o.add(x.scale(meio));
					// Recolhe para uma das pontas, alternando o lado
					if (i % 2 == 0) a = a.lerp(b, fecha);
					else b = b.lerp(a, fecha);
					if (k == Camada.LUZ && tras > 0.05) {
						int m = Pincel.cor(CARMIM, 0.1f), z = Pincel.cor(CARMIM, 0);
						p.quad(a, z, o, m, o.subtract(dir.scale(tras)), z, a, z);
						p.quad(o, m, b, z, b, z, o.subtract(dir.scale(tras)), z);
					}
					rasgo(p, a, b, 0.032 * (1 - 0.6 * fecha), 0.72, solta < 0 ? 0.55 + 0.45 * (1 - f) : Math.max(0.1, 1 - solta / 7), 1, k);
				}
			}
			if (k == Camada.LUZ && solta < 0) for (int i = 0; i <= FIOS; i++) for (int j = 0; j <= FIOS; j++) {
				// Os nós cintilam em ordem, como luz correndo pela rede
				Vec3 o = c.add(w.scale((i - FIOS / 2.0) * passo * nasce)).add(u.scale((j - FIOS / 2.0) * passo * nasce));
				float pisca = (float) Math.pow(Math.max(0, Math.sin(t * 0.9 - (i + j) * 0.7)), 4);
				p.brilho(o, 0.05 + 0.07 * pisca, ACO, 0.35f + 0.65f * pisca);
			}
			if (k == Camada.LUZ && solta >= 0) for (int i = 0; i < 5; i++) Choque.faiscas(p, c.add(u.scale((i - 2) * 1.5)).add(w.scale((acaso(i, 5) - 0.5) * 5)), dir, 0.35, 5, solta, i * 0.5f, 11, 0.5, CARMIM, ACO, i * 17L + 3);
			for (int i = 0; i <= FIOS; i++) {
				sulcos[i].desenhar(p, t, 26, k);
				if (k == Camada.NEVOA && (i == 0 || i == FIOS || i == 3)) sulcos[i].vento(p, t, 1.7, 2);
			}
		}
	}

	// ------------------------------------------------------------------ Teia

	/**
	 * A mão toca o chão: rachaduras correm dela para fora, brancas na ponta e escuras atrás, e se ligam numa teia. Duas ondas de lâminas em
	 * pé seguem pelos raios e, no fim, o chão solta cortes para o alto, do centro para a borda.
	 */
	static final class Teia extends Corte {
		private static final int RAIOS = 12, NOS = 6;
		private static final double CORRE = 1.15;
		final Vec3 c;
		final double raio;
		final Vec3[][] no = new Vec3[RAIOS][NOS + 1];
		final long semente;
		boolean pronto;

		Teia(Vec3 c, double raio, int semente) {
			super(54);
			this.c = c;
			this.raio = raio;
			this.semente = semente;
			Tremor.clarear(c, 0x200004, 0.4f, 14);
			Tremor.bater(c, 0.35, 14);
			Som.corte(c, 1, 0.75f);
		}

		@Override
		void tick(ClientLevel n) {
			if (!pronto) {
				double gira = (semente & 63) / 64.0;
				for (int i = 0; i < RAIOS; i++) for (int j = 0; j <= NOS; j++) {
					// Raios e voltas levemente fora de esquadro, como rachadura de verdade
					double d = raio * j / NOS * (1 + (acaso(i * 7 + j, 21) - 0.5) * 0.14), a = (i + gira + (acaso(i, 22) - 0.5) * 0.35) * Math.TAU / RAIOS;
					double x = c.x + Math.cos(a) * d, z = c.z + Math.sin(a) * d, y = chao(n, x, c.y + 0.6, z, 4);
					no[i][j] = new Vec3(x, (Double.isNaN(y) ? c.y : y) + 0.04, z);
				}
				pronto = true;
			}
			if (idade == 16) {
				Som.corte(c, 1, 1);
				Tremor.bater(c, 0.45, 16);
			}
		}

		/** Lâmina em pé que corre pelo raio. */
		private void barbatana(Pincel p, Vec3 o, Vec3 vai, double alto, float a, Camada k) {
			Vec3 topo = o.add(0, alto, 0).subtract(vai.scale(alto * 0.4)), tras = o.subtract(vai.scale(alto * 1.3));
			if (k == Camada.LUZ) {
				int m = Pincel.cor(CARMIM, a * 0.26f), z = Pincel.cor(CARMIM, 0);
				p.quad(o, m, topo, z, topo, z, tras, z);
			}
			rasgo(p, o.subtract(topo.subtract(o).scale(0.25)), topo, 0.034, 0.7, 0.7, a, k);
		}

		private void trinca(Pincel p, Vec3 a, Vec3 b, double f0, double f1, double larg, float t, Camada k) {
			double frente = (1 + t * CORRE) / raio;
			if (frente <= f0 || k == Camada.NEVOA) return;
			// O tempo desde que a rachadura passou por aqui manda na cor; a ponta que corre é branca
			double velho = (frente - (f0 + f1) * 0.5) * raio / CORRE;
			if (frente < f1) b = a.lerp(b, (frente - f0) / (f1 - f0));
			// A segunda batida reacende a teia do centro para fora
			double volta = t - 16 - (f0 + f1) * 0.5 * raio / 1.6, calor = Math.max(1 - velho / 9, volta > 0 ? 0.8 - volta / 8 : 0);
			double fecha = 1 - Pincel.suave((t - 34 - (float) f0 * 8) / 11);
			Vec3 l = b.subtract(a).cross(CIMA);
			if (l.lengthSqr() < 1.0e-8 || fecha <= 0.01) return;
			l = l.normalize().scale(larg * fecha);
			if (k == Camada.MIOLO) {
				int c1 = Pincel.cor(brasa(calor), 1), m = Pincel.cor(NANQUIM, 1);
				Vec3 g = l.scale(1.55), h = new Vec3(0, 0.006, 0);
				p.quad(a.subtract(g), c1, b.subtract(g), c1, b.add(g), c1, a.add(g), c1);
				p.quad(a.subtract(l).add(h), m, b.subtract(l).add(h), m, b.add(l).add(h), m, a.add(l).add(h), m);
			} else {
				Vec3 g = l.scale(6);
				int m = Pincel.cor(brasa(calor * 0.7), (float) (0.12 + 0.6 * Math.clamp(calor, 0, 1))), z = Pincel.cor(CARMIM, 0);
				p.quad(a, m, b, m, b.add(g), z, a.add(g), z);
				p.quad(a, m, b, m, b.subtract(g), z, a.subtract(g), z);
			}
		}

		@Override
		void forma(Pincel p, float t, Camada k) {
			if (!pronto) return;
			for (int i = 0; i < RAIOS; i++) {
				int s = (i + 1) % RAIOS;
				for (int j = 0; j < NOS; j++) {
					double f0 = (double) j / NOS, f1 = (j + 1.0) / NOS;
					trinca(p, no[i][j], no[i][j + 1], f0, f1, 0.03 * (1.1 - 0.6 * f0), t, k);
					// Fios retos que ligam um raio ao outro; alguns faltam
					if (acaso(i * 11 + j, 23) < 0.16) continue;
					Vec3 meio = no[i][j + 1].lerp(no[s][j + 1], 0.5);
					trinca(p, no[i][j + 1], meio, f1, f1 + 0.1, 0.016, t, k);
					trinca(p, no[s][j + 1], meio, f1, f1 + 0.1, 0.016, t, k);
				}
			}
			for (int onda = 0; onda < 2; onda++) for (int i = 0; i < RAIOS; i++) {
				float s = t - onda * 14 - 1 - (i % 3) * 0.8f, dura = 12;
				if (s < 0 || s > dura) continue;
				double f = Pincel.suave(s / dura) * NOS * 0.98;
				int j = (int) f;
				Vec3 o = no[i][j].lerp(no[i][Math.min(NOS, j + 1)], f - j), vai = no[i][Math.min(NOS, j + 1)].subtract(no[i][j]);
				if (vai.lengthSqr() < 1.0e-6) continue;
				vai = vai.normalize();
				double alto = (1.1 + onda * 0.9 + 0.7 * acaso(i, 24)) * Math.sin(Math.PI * Math.min(1, s / dura * 1.05 + 0.1));
				if (alto > 0.05) barbatana(p, o, vai, alto, some(s, dura - 3, dura), k);
			}
			if (k == Camada.NEVOA) for (int b = 0; b < 2; b++) for (int i = 0; i < 26; i++) {
				double g = i * 2.39996 + b;
				Vec3 d = new Vec3(Math.cos(g), 0, Math.sin(g));
				varrer(p, c.add(d.scale(0.8)), d, t - b * 15 - (float) acaso(i, 25) * 3, raio * (0.35 + 0.4 * acaso(i, 26)), i + b * 40);
			}
			// O chão inteiro solta cortes para o alto, do centro para a borda
			for (int i = 0; i < 22; i++) {
				int a = i * 5 % RAIOS, j = 1 + i % (NOS - 1);
				double alto = 2 + 3.2 * acaso(i, 15);
				fio(p, no[a][j].add(0, alto * 0.42, 0), CIMA, alto, 0.026, t - 17 - j * 1.6f - (float) acaso(i, 16) * 2, 10, k);
			}
			if (k == Camada.LUZ && t < 5) p.brilho(c.add(0, 0.2, 0), 1.6 * Pincel.suave((t + 1) / 3), ACO, (1 - t / 5) * 0.7f);
		}
	}

	// ------------------------------------------------------------------ Corte do Mundo

	/**
	 * Um único corte, em pé, que corre até o horizonte: no ar é uma linha do chão ao céu e, no mesmo plano, o chão se abre numa fenda
	 * que começa e termina em ponta.
	 */
	static final class Mundo extends Corte {
		/** Blocos por tick: o mesmo do servidor. O alcance e o porte vêm dele, conforme o nível. */
		static final int PASSO = 7;
		final int alcance, nos;
		final double porte;
		final Vec3 de, eixo, fora;
		final Vec3[] solo;
		final boolean[] oco;

		Mundo(int dono, Vec3 de, Vec3 dir, int alcance, double porte) {
			super(104);
			this.alcance = alcance;
			this.porte = porte;
			this.nos = alcance / 2 + 1;
			this.solo = new Vec3[nos];
			this.oco = new boolean[nos];
			this.de = de;
			Vec3 d = dir.normalize();
			fora = Math.abs(d.y) > 0.98 ? new Vec3(1, 0, 0) : d.cross(CIMA).normalize();
			eixo = CIMA.cross(fora).normalize();
			Tremor.bater(de, 0.3, 160);
			Tremor.clarear(de, 0x000000, 0.95f, 90);
			Som.corte(de, 1, 0.5f);
			Cinematica.comecar(dono, Cinematica.MUNDO, 0);
		}

		/** Meia largura da fenda a uma distância: a mesma conta do servidor. */
		private double boca(int i) {
			return porte * (0.12 + 1.15 * Math.max(0, Math.sin(Math.PI * Math.min(1, i * 2.0 / alcance))));
		}

		@Override
		void tick(ClientLevel n) {
			if (idade == 0) for (int i = 0; i < nos; i++) {
				Vec3 q = de.add(eixo.scale(i * 2));
				double y = Cortes.chao(n, q.x, q.y + 1, q.z, 16);
				solo[i] = Double.isNaN(y) ? null : new Vec3(q.x, y + 0.04, q.z);
			}
			if (idade == 3) Tremor.impacto(de);
			// Quando o servidor abre o chão, a faixa preta dá lugar ao buraco de verdade
			if (idade % 3 == 0) for (int i = 0; i < nos; i++) if (solo[i] != null && i * 2 < idade * PASSO - 10) oco[i] = n.getBlockState(BlockPos.containing(solo[i].x, solo[i].y - 0.6, solo[i].z)).isAir();
		}

		private void fenda(Pincel p, float t, Camada k) {
			float q = some(t, 58, 98);
			if (q <= 0 || k == Camada.NEVOA) return;
			for (int i = 1; i < nos; i++) {
				Vec3 a = solo[i - 1], b = solo[i];
				float quando = i * 2f / PASSO;
				if (a == null || b == null || t < quando || Math.abs(a.y - b.y) > 3) continue;
				double abre = Pincel.suave((t - quando - 2) / 9), l0 = boca(i - 1) * abre, l1 = boca(i) * abre;
				for (int s = -1; s <= 1; s += 2) {
					Vec3 a1 = a.add(fora.scale(s * l0)), b1 = b.add(fora.scale(s * l1));
					if (k == Camada.MIOLO) {
						int c = Pincel.cor(NANQUIM, q);
						if (!oco[i] && !oco[i - 1]) p.quad(a, c, b, c, b1, c, a1, c);
					} else {
						// Só a borda acesa, fina
						Vec3 a2 = a1.add(fora.scale(s * 0.4)), b2 = b1.add(fora.scale(s * 0.4)), h = fora.scale(s * 0.05);
						int c = Pincel.cor(CARMIM, q * 0.8f), z = Pincel.cor(CARMIM, 0), f = Pincel.cor(FIO, q);
						p.quad(a1, c, b1, c, b2, z, a2, z);
						p.quad(a1.subtract(h), f, b1.subtract(h), f, b1.add(h), f, a1.add(h), f);
					}
				}
			}
		}

		@Override
		void forma(Pincel p, float t, Camada k) {
			fenda(p, t, k);
			// A linha corre, cresce e para longe, onde fica aberta até apagar
			double longe = Math.min(alcance * 0.8, 2 + t * PASSO), alto = 5 + longe * 0.8;
			Vec3 c = de.add(eixo.scale(longe)).add(0, alto - 3, 0);
			float a = some(t, 40, 56), rastro = some(t, 3, 15) * 0.22f;
			double fecha = Pincel.suave((t - 34) / 20);
			rasgo(p, c.subtract(CIMA.scale(alto)), c.add(CIMA.scale(alto)), (0.07 + longe * 0.012) * (1 - 0.85 * fecha), Pincel.suave((t - 2) / 7) * (1 - fecha) * 0.85, 1 - (t - 4) / 26, a, k);
			// A fenda abre e o ar sai dela, rente ao chão
			if (k == Camada.NEVOA) for (int i = 1; i < nos; i++) {
				if (solo[i] == null) continue;
				for (int e = -1; e <= 1; e += 2) for (int j = 0; j < 2; j++) varrer(p, solo[i].add(fora.scale(e * boca(i))), fora.scale(e), t - i * 2f / PASSO - 3 - j * 7 - (float) acaso(i, 31 + j) * 4, 2.5 + 3.5 * acaso(i, 33 + e), i * 4 + e + j * 90);
			}
			if (k == Camada.LUZ && rastro > 0) {
				// O plano por onde a linha passou, liso e quase transparente
				int m = Pincel.cor(CARMIM, rastro), z = Pincel.cor(CARMIM, 0);
				p.quad(c.add(0, -alto, 0), z, c, m, de, z, de.add(0, -1.3, 0), z);
				p.quad(c, m, c.add(0, alto, 0), z, de.add(0, 1, 0), z, de, z);
			}
		}
	}

	/** Enquanto o Corte do Mundo é preparado, uma única linha fina nasce em pé à frente dele e esquenta até ficar branca. */
	static void anuncio(Pincel p, Vec3 pes, Vec3 olhar, float t, float preparo, Camada k) {
		float q = Pincel.suave(t / preparo);
		Vec3 c = pes.add(olhar.x * 1.6, 1.4, olhar.z * 1.6);
		rasgo(p, c.subtract(CIMA.scale(2.6 * q)), c.add(CIMA.scale(2.6 * q)), 0.012 + 0.014 * q, 0.6, t / preparo, Pincel.suave(t / 8) * Efeito.some(t, preparo - 1, preparo + 1), k);
	}

	/** Energia do Santuário no corpo: chamas baixas, escuras e carmim, que sobem dos pés e deixam o corpo à mostra. */
	static void aura(Pincel p, Vec3 pes, float t, double alto, float a, boolean cheio) {
		if (a <= 0.02f) return;
		for (int i = 0; i < 13; i++) {
			double g = i * Math.TAU / 13 + t * 0.03, r = 0.5 + 0.12 * acaso(i, 41);
			Vec3 d = new Vec3(Math.cos(g), 0, Math.sin(g));
			FogoCel.linguaCor(p, pes.add(d.scale(r)).add(0, 0.02, 0), d.scale(0.22).add(0, 1, 0).normalize(), alto * (0.4 + 0.7 * acaso(i, 42)) * a, 0.06 + 0.045 * acaso(i, 43), t, i + 200, a, cheio, FogoCel.VINHO);
		}
		// Agulhas finas que sobem e somem
		if (!cheio) for (int i = 0; i < 9; i++) {
			double f = (t * 0.045 + acaso(i, 44)) % 1, g = i * 2.39996 + Math.floor(t * 0.045 + acaso(i, 44)), r = 0.55 + 0.4 * acaso(i, 45);
			Vec3 q = pes.add(Math.cos(g) * r, f * 2.2 * alto, Math.sin(g) * r);
			agulha(p, q, q.add(0, 0.55 * Math.sin(Math.PI * f), 0), 0.02, 0xFF6A58, a * (float) Math.sin(Math.PI * f), true);
		}
	}
}
