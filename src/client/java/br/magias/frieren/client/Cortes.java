package br.magias.frieren.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Os cortes do Santuário: linhas de energia retas, finas e afiadas, miolo quase branco, corpo vermelho e borda preta. O corte corre de uma ponta
 * à outra, acende, esfria para vinho e fecha. O que ele atravessa responde: o chão abre uma fenda brilhante, o ponto do golpe solta
 * agulhas e faíscas, e os golpes fortes arrancam lascas de pedra.
 */
final class Cortes {
	private static final int CARMIM = 0xFF0A1E, FIO = 0xFFD8D8, NANQUIM = 0x070003, SANGUE = 0x8A000E, VINHO = 0x2A0004;
	private static final Vec3 CIMA = new Vec3(0, 1, 0);

	private Cortes() {
	}

	/** Camadas de desenho de um rasgo. */
	enum Camada { NEVOA, LUZ, MIOLO }

	private static double acaso(int i, int k) {
		double v = Math.sin(i * 127.1 + k * 311.7) * 43758.5453;
		return v - Math.floor(v);
	}

	private static final int ACO = 0xFFE8E8, POEIRA = 0x8A2A30;
	private static final int PARTES = 4;

	/** Cor da energia conforme o calor: quase branco, vermelho vivo, vermelho escuro e vinho. */
	static int brasa(double calor) {
		float q = (float) Math.clamp(calor, 0, 1);
		return q > 0.55f ? Pincel.misturar(CARMIM, FIO, (q - 0.55f) / 0.45f) : q > 0.2f ? Pincel.misturar(SANGUE, CARMIM, (q - 0.2f) / 0.35f) : Pincel.misturar(VINHO, SANGUE, q / 0.2f);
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
	 * O corte inteiro, de a até b: borda preta, corpo vermelho vivo e miolo claro. "Abre" engrossa o corpo e "calor"
	 * (1 a 0) diz o quanto o miolo ainda está branco. O vermelho é pintado, não somado: assim ele não vira laranja sobre a grama.
	 */
	private static void rasgo(Pincel p, Vec3 a, Vec3 b, double w, double abre, double calor, float alfa, Camada k) {
		if (alfa <= 0.01f) return;
		Vec3 u = b.subtract(a);
		double comp = u.length();
		if (comp < 0.02) return;
		// Perto da câmera a linha afina: um corte que passa rente ao rosto continua sendo um fio, não uma parede
		Vec3 perto = a.add(u.scale(Math.clamp(p.cam.subtract(a).dot(u) / (comp * comp), 0, 1)));
		w *= Math.clamp(p.cam.distanceTo(perto) / 7, 0.12, 1);
		w = Math.min(w, comp * 0.02);
		float q = (float) Math.clamp(calor, 0, 1);
		if (k == Camada.NEVOA) {
			agulha(p, a, b, w * 7 + 0.05, NANQUIM, alfa * 0.5f, true);
		} else if (k == Camada.LUZ) {
			agulha(p, a, b, w * 7 + 0.03, CARMIM, alfa * (0.08f + 0.16f * q), true);
		} else {
			double corpo = w * (0.75 + 0.35 * Math.clamp(abre, 0, 1));
			agulha(p, a, b, corpo * 2.8 + Math.min(0.02, comp * 0.012), NANQUIM, alfa, false);
			agulha(p, a, b, corpo * 1.75 + Math.min(0.01, comp * 0.006), Pincel.misturar(SANGUE, CARMIM, Math.min(1, 0.35f + q)), alfa, false);
			agulha(p, a, b, (corpo * 0.66 + Math.min(0.004, comp * 0.002)) * (0.25 + 0.75 * q), Pincel.misturar(0xFF3A48, ACO, Math.min(1, q * 1.3f)), alfa, false);
		}
	}

	/** Agulhas finas que saem do ponto cortado para todos os lados, crescem num estalo e somem. */
	static void estouro(Pincel p, Vec3 c, Vec3 eixo, double raio, int quantas, float s, float dura, int semente, Camada k) {
		if (s < 0 || s > dura || k == Camada.NEVOA) return;
		float a = 1 - Pincel.suave((s - dura * 0.25f) / (dura * 0.75f)), q = Math.clamp(1 - s / dura, 0f, 1f);
		if (k == Camada.LUZ) {
			p.brilho(c, raio * 0.5, CARMIM, a * 0.4f);
			return;
		}
		p.brilho(c, raio * 0.34, CARMIM, a * 0.4f);
		quantas = quantas / 2;
		for (int i = 0; i < quantas; i++) {
			double y = 1 - 2 * (i + 0.5) / quantas, h = Math.sqrt(1 - y * y), g = i * 2.39996 + semente;
			// Saem para os dois lados do golpe, num feixe estreito: em todas as direções vira ouriço
			Vec3 d = new Vec3(Math.cos(g) * h, y, Math.sin(g) * h).scale(0.42).add(eixo.scale(i % 3 == 0 ? -1 : 1)).normalize();
			double comp = raio * (0.35 + 0.85 * acaso(i + semente % 50, 81)) * Pincel.suave((s + 0.6f) / 2.2f);
			Vec3 x = c.add(d.scale(comp * (0.06 + 0.5 * Pincel.suave(s / dura)))), z = c.add(d.scale(comp));
			agulha(p, x, z, 0.009 * raio + 0.012, NANQUIM, a, false);
			agulha(p, x, z, 0.0045 * raio + 0.006, CARMIM, a, false);
			if (i % 2 == 0) agulha(p, x, z, 0.0018 * raio + 0.002, Pincel.misturar(CARMIM, ACO, q), a, false);
		}
		p.brilho(c, Math.min(0.24, raio * 0.11), ACO, a);
	}

	/** Faíscas: riscos curtos e finos que saem rápido, perdem força e caem. */
	static void centelhas(Pincel p, Vec3 c, Vec3 dir, double abre, int quantas, float s, float dura, double forca, int semente, Camada k) {
		if (k != Camada.MIOLO || s < 0 || s > dura) return;
		for (int i = 0; i < quantas; i++) {
			int e = i + semente % 97;
			Vec3 d = new Vec3(acaso(e, 91) - 0.5, acaso(e, 92) - 0.35, acaso(e, 93) - 0.5).scale(2 * abre).add(dir).normalize();
			double vive = dura * (0.45 + 0.55 * acaso(e, 94)), vel = forca * (0.35 + 0.65 * acaso(e, 95));
			if (s > vive) continue;
			double f1 = (1 - Math.exp(-0.14 * s)) / 0.14, f0 = (1 - Math.exp(-0.14 * Math.max(0, s - 1.1))) / 0.14, cai = 0.011;
			Vec3 z = c.add(d.scale(vel * f1)).add(0, -cai * s * s, 0), x = c.add(d.scale(vel * f0)).add(0, -cai * Math.max(0, s - 1.1) * Math.max(0, s - 1.1), 0);
			float q = (float) (1 - s / vive);
			double g = Math.min(1, x.distanceTo(z) / 0.45);
			agulha(p, x, z, 0.026 * g, NANQUIM, q, false);
			agulha(p, x, z, 0.014 * g, Pincel.misturar(CARMIM, ACO, q), q, false);
		}
	}

	/** Lascas de pedra pontudas e escuras, com a face virada para o corte acesa de vermelho. Sobem devagar, giram e somem. */
	static void lascas(Pincel p, Vec3 c, double raio, int quantas, float s, float dura, int semente, Camada k) {
		if (k != Camada.MIOLO || s < 0 || s > dura) return;
		for (int i = 0; i < quantas; i++) {
			int e = i + semente % 89;
			double g = i * 2.39996 + semente, sai = raio * (0.35 + 0.65 * acaso(e, 101)) * Pincel.suave(s / (dura * 0.7f)), alto = (0.5 + 1.1 * acaso(e, 102)) * raio * 0.6;
			double f = s / dura, tam = (0.05 + 0.1 * acaso(e, 103)) * Math.min(1, s / 1.5) * (1 - Pincel.suave((s - dura * 0.65f) / (dura * 0.35f)));
			if (tam < 0.004) continue;
			Vec3 o = c.add(Math.cos(g) * sai, alto * 4 * f * (1 - f) * 0.9, Math.sin(g) * sai);
			double y = g + s * 0.09 * (i % 2 == 0 ? 1 : -1), b = 0.6 + acaso(e, 104) + s * 0.05;
			Vec3 m = new Vec3(Math.cos(y) * Math.cos(b), Math.sin(b), Math.sin(y) * Math.cos(b)).normalize();
			Vec3[] lados = Pincel.base(m);
			Vec3 luz = c.subtract(o);
			luz = luz.lengthSqr() < 1.0e-6 ? CIMA : luz.normalize();
			// Pedra irregular: dois bicos desiguais e uma cintura de cinco pontas tortas
			Vec3 topo = o.add(m.scale(tam * (1.5 + acaso(e, 105)))), pe = o.subtract(m.scale(tam * (1 + 0.6 * acaso(e, 106))));
			for (int j = 0; j < 5; j++) {
				Vec3 q0 = Pincel.ponto(o, lados[0], lados[1], tam * (0.7 + 0.6 * acaso(e * 5 + j, 107)), j * Math.TAU / 5), q1 = Pincel.ponto(o, lados[0], lados[1], tam * (0.7 + 0.6 * acaso(e * 5 + (j + 1) % 5, 107)), (j + 1) * Math.TAU / 5);
				for (int v = 0; v < 2; v++) {
					Vec3 bico = v == 0 ? topo : pe, n = q1.subtract(q0).cross(bico.subtract(q0)).normalize(), meio = q0.add(q1).add(bico).scale(1 / 3.0);
					if (n.dot(meio.subtract(o)) < 0) n = n.scale(-1);
					// Só as faces viradas para a câmera: a pedra é convexa, então não precisa de ordem
					if (n.dot(p.cam.subtract(meio)) <= 0) continue;
					int r = Pincel.cor(Pincel.misturar(0x140A10, 0xD0101E, (float) Math.clamp(n.dot(luz) * 0.9, 0.04, 0.85)), 1);
					p.quad(q0, r, q1, r, bico, r, bico, r);
				}
			}
		}
	}

	/** Trilha de energia: um pedaço de círculo fino, cheio na cabeça e afiado na cauda. */
	static void trilha(Pincel p, Vec3 c, Vec3 u, Vec3 v, double raio, double cabeca, double arco, double larg, float a, double calor, Camada k) {
		if (a <= 0.01f || raio < 0.05 || k == Camada.NEVOA) return;
		int n = Math.max(6, (int) (Math.abs(arco) * 9));
		Vec3 antes = Pincel.ponto(c, u, v, raio, cabeca - arco);
		double l0 = 0;
		for (int i = 1; i <= n; i++) {
			double f = (double) i / n, l1 = larg * Math.pow(f, 0.8) * (f > 0.94 ? (1 - f) / 0.06 : 1);
			Vec3 q = Pincel.ponto(c, u, v, raio, cabeca - arco * (1 - f));
			float b = a * (float) f;
			if (k == Camada.LUZ) {
				p.fita(antes, q, l0 * 6, l1 * 6, CARMIM, b * 0.25f, b * 0.25f);
			} else {
				p.barra(antes, q, l0 * 2.5, l1 * 2.5, NANQUIM, b, b);
				p.barra(antes, q, l0 * 1.3, l1 * 1.3, CARMIM, b, b);
				p.barra(antes, q, l0 * 0.65, l1 * 0.65, brasa(calor * f), b, b);
			}
			antes = q;
			l0 = l1;
		}
	}

	/** Corte em área: um anel enorme que se abre em volta, com o clarão vermelho rente ao chão onde ele passa. */
	static void anelAberto(Pincel p, Vec3 c, double raio, double alto, double larg, double gira, float a, double calor, Camada k) {
		if (a <= 0.01f || raio < 0.1) return;
		Vec3 u = new Vec3(1, 0.05, 0).normalize(), v = new Vec3(0, 0.07, 1).normalize(), o = c.add(0, alto, 0);
		trilha(p, o, u, v, raio, gira, Math.TAU * 0.98, larg, a, calor, k);
		trilha(p, o, u, v, raio, gira + Math.PI, Math.TAU * 0.98, larg, a, calor, k);
		if (k != Camada.NEVOA) return;
		int m = 48;
		for (int i = 0; i < m; i++) {
			Vec3 x = Pincel.ponto(c, new Vec3(1, 0, 0), new Vec3(0, 0, 1), raio, i * Math.TAU / m), z = Pincel.ponto(c, new Vec3(1, 0, 0), new Vec3(0, 0, 1), raio, (i + 1) * Math.TAU / m);
			int q = Pincel.cor(CARMIM, a * 0.42f), n = Pincel.cor(SANGUE, 0);
			p.quad(x, q, z, q, z.add(0, 0.5 + raio * 0.1, 0), n, x.add(0, 0.5 + raio * 0.1, 0), n);
		}
	}

	/** O pincel do traço: a cabeça larga vem na frente e a cauda afina. z é a distância atrás da ponta, de 0 a 1. */
	private static double pincelada(double z) {
		return z <= 0 ? 0 : z < 0.1 ? z / 0.1 : 1 - 0.5 * Math.min(1, (z - 0.1) / 0.9);
	}

	/** Um trecho do traço inteiro, de ponta a ponta, com a largura dada por lente e pincelada. */
	private static void corre(Pincel p, Vec3 a, Vec3 b, double larg, double ponta, double ate, int cor, float alfa, boolean macia) {
		int n = 16;
		Vec3 antes = a;
		double l0 = 0;
		for (int i = 1; i <= n; i++) {
			double f = (double) i / n, z = ponta - f, l1 = z > ate ? 0 : larg * lente(f * 2 - 1) * pincelada(z) * Math.min(1, (ate - z) / 0.2);
			Vec3 q = a.lerp(b, f);
			if (l0 + l1 > 0.0006) {
				if (macia) p.fita(antes, q, l0, l1, cor, alfa, alfa);
				else p.barra(antes, q, l0, l1, cor, alfa, alfa);
			}
			antes = q;
			l0 = l1;
		}
	}

	/**
	 * Corte aberto no ar, em camadas. Entra em uns 5 ticks: o traço desliza inteiro, com a cabeça larga e branca na frente e vento fino
	 * por fora. Depois se rasga em uns 7: vira arranhões compridos, na direção do golpe, que somem um a um. Nada se apaga por
	 * transparência.
	 */
	static void fio(Pincel p, Vec3 c, Vec3 u, double comp, double larg, float t, float dura, Camada k) {
		if (t < 0 || t > dura) return;
		float entra = Math.min(5, dura * 0.42f);
		double x = (t + 0.6) / entra, ponta = x < 1 ? 1 - (1 - x) * (1 - x) : 1 + (x - 1) * 0.55, rasga = Math.clamp((t - entra) / (dura - entra), 0, 1);
		Vec3 a = c.subtract(u.scale(comp * 0.5)), b = a.add(u.scale(comp)), perto = a.add(u.scale(Math.clamp(p.cam.subtract(a).dot(u), 0, comp)));
		// Perto da câmera a linha afina: um corte que passa rente ao rosto continua sendo um fio, não uma parede
		double w = Math.min(larg, comp * 0.02) * Math.clamp(p.cam.distanceTo(perto) / 7, 0.12, 1), corpo = w * (1 - Pincel.suave((float) rasga * 2.2f));
		if (k == Camada.NEVOA) {
			corre(p, a, b, corpo * 7, ponta, 9, NANQUIM, 0.45f, true);
			return;
		}
		if (k == Camada.LUZ) {
			corre(p, a, b, corpo * 7, ponta, 0.5, CARMIM, 0.3f, true);
			return;
		}
		Vec3 l = u.cross(c.subtract(p.cam));
		if (l.lengthSqr() < 1.0e-8) return;
		l = l.normalize();
		if (corpo > 0.001) {
			corre(p, a, b, corpo * 2.9 + 0.012, ponta, 9, NANQUIM, 1, false);
			corre(p, a, b, corpo * 1.8 + 0.006, ponta, 9, CARMIM, 1, false);
			// Só a frente do traço está quente
			corre(p, a, b, corpo * 1.1 + 0.003, ponta, 0.34, ACO, 1, false);
		}
		int semente = (int) (Math.abs(c.x * 13 + c.y * 29 + c.z * 7) * 10) % 89;
		// Vento: riscos pálidos que correm por fora, um pouco atrasados
		for (int i = 0; i < 3; i++) {
			double f = (t - 0.8 - i * 0.7) / (entra * 1.5);
			if (f <= 0 || f >= 1) continue;
			double fora = (i % 2 == 0 ? 1 : -1) * (w * 4 + comp * (0.012 + 0.02 * acaso(i + semente, 121))), ini = Math.max(0, f * 1.25 - 0.34), fim = Math.min(1, f * 1.25);
			if (fim > ini) agulha(p, a.lerp(b, ini).add(l.scale(fora)), a.lerp(b, fim).add(l.scale(fora)), 0.012 + w * 0.25, 0xD9CCCC, (float) (0.5 * (1 - f)), true);
		}
		if (rasga <= 0) return;
		for (int i = 0; i < 9; i++) {
			int e = i + semente;
			double q = rasga / (0.35 + 0.65 * acaso(e, 122));
			if (q >= 1) continue;
			double ini = 0.06 + 0.66 * acaso(e, 123), tam = 0.16 + 0.34 * acaso(e, 124), fim = Math.min(0.97, ini + tam + 0.05 * q);
			ini += (fim - ini) * Math.pow(q, 1.4);
			double grosso = w * (0.55 + 0.5 * acaso(e, 125)) * lente((ini + fim) - 1) * (1 - 0.5 * q);
			Vec3 desvia = l.scale((acaso(e, 126) - 0.5) * w * (2.4 + 2 * q)), z0 = a.lerp(b, ini).add(desvia), z1 = a.lerp(b, fim).add(desvia);
			agulha(p, z0, z1, grosso * 1.9 + 0.008, NANQUIM, 1, false);
			agulha(p, z0, z1, grosso + 0.003, q < 0.3 ? 0xFF4A55 : Pincel.misturar(CARMIM, SANGUE, (float) q), 1, false);
		}
	}

	/** Lâmina em voo: a mesma linha reta, com o ar se fechando atrás dela. u é o comprimento, v é para onde ela anda. */
	static void lamina(Pincel p, Vec3 c, Vec3 u, Vec3 v, double raio, double larg, double cauda, float a, Camada k) {
		if (a <= 0.02f || raio <= 0.02) return;
		Vec3 x = c.subtract(u.scale(raio)), z = c.add(u.scale(raio)), f = c.subtract(v.scale(cauda));
		if (k == Camada.NEVOA) {
			int m = Pincel.cor(CARMIM, a * 0.3f), o = Pincel.cor(SANGUE, 0);
			p.quad(x, o, c, m, f, o, x, o);
			p.quad(c, m, z, o, z, o, f, o);
		} else if (k == Camada.MIOLO) {
			// Fios de energia que escorrem da lâmina e mostram o caminho
			for (int i = -2; i <= 2; i++) {
				double h = i / 3.0;
				Vec3 q = c.add(u.scale(raio * h));
				Vec3 z0 = q.subtract(v.scale(cauda * (1 - Math.abs(h)) * (i % 2 == 0 ? 1.5 : 0.9)));
				p.barra(q, z0, larg * 1.1 + 0.014, 0.003, NANQUIM, a, 0);
				p.barra(q, z0, larg * 0.5 + 0.005, 0.001, CARMIM, a, 0);
			}
		}
		rasgo(p, x, z, larg, 0.7, 1, a, k);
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
				double calor = 1 - s / (dura * 0.75);
				if (k == Camada.MIOLO) {
					// Fenda de energia: corpo vermelho e miolo claro, que esfria até virar risco escuro
					int c = Pincel.cor(brasa(calor * 0.55 + 0.08), 1), m = Pincel.cor(calor > 0 ? brasa(calor + 0.15) : VINHO, 1);
					int z = Pincel.cor(NANQUIM, 1);
					Vec3 b0 = l0.scale(2.6), b1 = l1.scale(2.6), e = new Vec3(0, -0.005, 0);
					p.quad(a.subtract(b0).add(e), z, b.subtract(b1).add(e), z, b.add(b1).add(e), z, a.add(b0).add(e), z);
					p.quad(a.subtract(l0.scale(1.5)), c, b.subtract(l1.scale(1.5)), c, b.add(l1.scale(1.5)), c, a.add(l0.scale(1.5)), c);
					Vec3 h = new Vec3(0, 0.006, 0);
					p.quad(a.subtract(l0).add(h), m, b.subtract(l1).add(h), m, b.add(l1).add(h), m, a.add(l0).add(h), m);
				} else {
					float q = (float) (Math.clamp(calor, 0, 1) * 0.6 + 0.14 * fecha) * (k == Camada.LUZ ? 0.25f : 0.5f);
					int c = Pincel.cor(CARMIM, q), z = Pincel.cor(CARMIM, 0);
					Vec3 g0 = l0.scale(9), g1 = l1.scale(9);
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
		/** Só há impacto quando a lâmina encontra alguma coisa; no vazio ela passa e se rasga. */
		boolean bateu;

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
			double g = (0.12 + 0.5 * r.nextDouble()) * Math.PI / 2 * (r.nextInt(2) == 0 ? 1 : -1);
			tam = leve ? 1.5 + r.nextDouble() * 0.8 : 2.3 + ordem * 0.75;
			u = b[0].scale(Math.cos(g)).add(b[1].scale(Math.sin(g)));
			sulco = new Sulco(leve ? 0.022 : 0.035 + ordem * 0.012);
			Som.corte(de, 0.8f, 1.05f);
		}

		@Override
		void tick(ClientLevel n) {
			if (idade == 0) bateu = !n.getBlockState(BlockPos.containing(ate.add(dir.scale(0.4)))).isAir();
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
			fio(p, o, u, tam * (leve ? 2.4 : 4.4), leve ? 0.026 : 0.05 + ordem * 0.012, s, leve ? 8 : 15 + ordem * 2, k);
			if (!leve) {
				// Um segundo risco, bem mais fino, quase paralelo
				Vec3 l = u.cross(dir);
				fio(p, o.add(l.scale(0.55 + 0.25 * ordem)), u.add(l.scale(semente % 2 == 0 ? 0.16 : -0.16)).normalize().scale(-1), tam * 3.4, 0.016, s - 1.2f, 10, k);
				if (bateu) estouro(p, o, dir, 1.3 + ordem * 0.45, 12 + ordem * 4, s, 9 + ordem * 2, (int) (semente & 63), k);
				if (bateu && ordem == 2) lascas(p, ate.add(0, -0.8, 0), 1.7, 6, s, 24, (int) (semente & 63), k);
			}
			if (bateu) centelhas(p, o, u.add(dir.scale(0.6)), 0.45, leve ? 3 : 10 + ordem * 5, s, 13, 0.4, (int) (semente & 63), k);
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
			super(cortes > 6 ? 46 : 14 + cortes);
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
				// Riscos quase paralelos, espalhados pelo corpo, e um em cada três atravessado: marcas de corte, nunca uma estrela
				giro[i] = base + (i % 3 == 2 ? 1.15 : 0) + (r.nextDouble() - 0.5) * 0.34;
				desvio[i] = cortes < 2 ? 0 : ((i * 0.382 + 0.2) % 1 - 0.5) * 0.95;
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
				fio(p, perto.add(l.scale(desvio[i] * tamanho)), i % 4 < 2 ? d : d.scale(-1), tamanho * (i == 0 ? 3 : i < 3 ? 1.3 + 0.5 * i : 1.9), i == 0 ? 0.012 + tamanho * 0.011 : 0.008 + tamanho * 0.005, s, dura, k);
				if (cortes > 1) centelhas(p, perto, i % 4 < 2 ? d : d.scale(-1), 0.35, 3, s, 9, 0.3, i * 31 + 7, k);
			}
			if (cortes > 1) estouro(p, perto, u.scale(Math.cos(giro[0])).add(w.scale(Math.sin(giro[0]))), tamanho * (forte ? 0.7 : 0.45), forte ? 14 : 7, t - 0.5f, forte ? 11 : 7, cortes * 7, k);
			if (!forte) return;
			float s = t - ultimo();
			Vec3 o = c.subtract(frente.scale(0.5)), d = fim();
			fio(p, o, d, tamanho * 4.6, 0.062, s, 18, k);
			estouro(p, o, d, tamanho * 1.05, 18, s, 12, 31, k);
			centelhas(p, o, d, 0.4, 16, s, 18, 0.55, 5, k);
			centelhas(p, o, d.scale(-1), 0.4, 12, s, 18, 0.5, 46, k);
			lascas(p, c.add(0, -0.9, 0), tamanho, 9, s, 26, 12, k);
			sulco.desenhar(p, t, 30, k);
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
					// Cada fio sai do esquadro: a rede fica irregular, com cruzamentos em todo lugar
					double torto = (acaso(i, 51 + e) - 0.5) * 0.95;
					Vec3 o = c.add(y.scale(h * passo * nasce)), r = x.scale(Math.cos(torto)).add(y.scale(Math.sin(torto))), a = o.subtract(r.scale(meio)), b = o.add(r.scale(meio));
					// Recolhe para uma das pontas, alternando o lado
					if (i % 2 == 0) a = a.lerp(b, fecha);
					else b = b.lerp(a, fecha);
					if (k == Camada.NEVOA && tras > 0.05) {
						int m = Pincel.cor(CARMIM, 0.13f), z = Pincel.cor(CARMIM, 0);
						p.quad(a, z, o, m, o.subtract(dir.scale(tras)), z, a, z);
						p.quad(o, m, b, z, b, z, o.subtract(dir.scale(tras)), z);
					}
					rasgo(p, a, b, (i % 3 == 0 ? 0.046 : 0.026) * (1 - 0.6 * fecha), 0.72, solta < 0 ? (i % 3 == 0 ? 1 : 0.7) : Math.max(0.1, 1 - solta / 7), 1, k);
				}
			}
			if (solta >= 0) {
				for (int i = 0; i < 5; i++) centelhas(p, c.add(u.scale((i - 2) * 1.5)).add(w.scale((acaso(i, 5) - 0.5) * 5)), dir, 0.5, 6, solta - i * 0.5f, 14, 0.5, i * 17 + 3, k);
				estouro(p, c, dir, 3.2, 20, solta, 12, 9, k);
			}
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
			super(58);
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
			rasgo(p, o.subtract(topo.subtract(o).scale(0.25)), topo, 0.036, 0.7, 1, a, k);
		}

		private void trinca(Pincel p, Vec3 a, Vec3 b, double f0, double f1, double larg, float t, Camada k) {
			double frente = (1 + t * CORRE) / raio;
			if (frente <= f0) return;
			// O tempo desde que a rachadura passou por aqui manda na cor; a ponta que corre é branca
			double velho = (frente - (f0 + f1) * 0.5) * raio / CORRE;
			if (frente < f1) b = a.lerp(b, (frente - f0) / (f1 - f0));
			// A segunda batida reacende a teia do centro para fora
			double volta = t - 16 - (f0 + f1) * 0.5 * raio / 1.6, calor = Math.max(1 - velho / 16, volta > 0 ? 1 - volta / 16 : 0);
			double fecha = 1 - Pincel.suave((t - 38 - (float) f0 * 8) / 11);
			Vec3 l = b.subtract(a).cross(CIMA);
			if (l.lengthSqr() < 1.0e-8 || fecha <= 0.01) return;
			l = l.normalize().scale(larg * fecha);
			if (k == Camada.MIOLO) {
				int c1 = Pincel.cor(brasa(calor * 0.55 + 0.1), 1), m = Pincel.cor(calor > 0 ? brasa(calor + 0.15) : VINHO, 1);
				Vec3 g = l.scale(1.55), h = new Vec3(0, 0.006, 0), x = l.scale(2.8), e = new Vec3(0, -0.005, 0);
				int z = Pincel.cor(NANQUIM, 1);
				p.quad(a.subtract(x).add(e), z, b.subtract(x).add(e), z, b.add(x).add(e), z, a.add(x).add(e), z);
				p.quad(a.subtract(g), c1, b.subtract(g), c1, b.add(g), c1, a.add(g), c1);
				p.quad(a.subtract(l).add(h), m, b.subtract(l).add(h), m, b.add(l).add(h), m, a.add(l).add(h), m);
			} else {
				Vec3 g = l.scale(10);
				int m = Pincel.cor(CARMIM, (float) (0.12 + 0.55 * Math.clamp(calor, 0, 1)) * (k == Camada.LUZ ? 0.25f : 0.5f)), z = Pincel.cor(CARMIM, 0);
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
			// Corte em área ampla: na segunda batida, um anel se abre até a borda e fica girando; outro, mais fino, vem atrás
			float anel = t - 16;
			if (anel > 0) {
				anelAberto(p, c, 1 + (raio * 1.1 - 1) * Pincel.suave(anel / 11), 1 + 1.7 * Pincel.suave(anel / 14), 0.075, t * 0.16, some(anel, 16, 32), 1.3 - anel / 40, k);
				if (anel > 4) trilha(p, c.add(0, 0.9, 0), new Vec3(1, 0.12, 0).normalize(), new Vec3(0, -0.1, 1).normalize(), raio * 0.72 * Pincel.suave((anel - 4) / 11), -t * 0.2, 4.4, 0.03, some(anel, 15, 30), 0.8, k);
				lascas(p, c, raio * 0.7, 14, anel, 30, 21, k);
				centelhas(p, c.add(0, 0.3, 0), CIMA.scale(0.5), 1, 26, anel, 18, 0.55, 33, k);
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
			estouro(p, c.add(0, 0.25, 0), CIMA, 2.6, 18, t, 9, 4, k);
		}
	}

	// ------------------------------------------------------------------ Corte do Mundo

	/**
	 * Um único corte, em pé, que corre até o horizonte: no ar é uma linha do chão ao céu e, no mesmo plano, um risco
	 * vermelho fino corre pelo chão.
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
			super(72);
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
			// Quando o servidor abre o chão, o risco dá lugar ao buraco de verdade
			if (idade % 3 == 0) for (int i = 0; i < nos; i++) if (solo[i] != null && i * 2 < idade * PASSO - 10) oco[i] = n.getBlockState(BlockPos.containing(solo[i].x, solo[i].y - 0.6, solo[i].z)).isAir();
		}

		/** No chão, só a linha do corte: fina, reta e vermelha, sem preto. Onde o servidor já abriu o buraco, ela some. */
		private void risco(Pincel p, float t, Camada k) {
			float q = some(t, 34, 58);
			if (q <= 0 || k == Camada.NEVOA) return;
			for (int i = 1; i < nos; i++) {
				Vec3 a = solo[i - 1], b = solo[i];
				float quando = i * 2f / PASSO;
				if (a == null || b == null || t < quando || oco[i] || oco[i - 1] || Math.abs(a.y - b.y) > 3) continue;
				double calor = 1 - (t - quando) / 30;
				Vec3 l0 = fora.scale(0.11 * lente((i - 1) * 2.0 / (nos - 1) - 1)), l1 = fora.scale(0.11 * lente(i * 2.0 / (nos - 1) - 1)), h = new Vec3(0, 0.006, 0);
				if (k == Camada.MIOLO) {
					int c = Pincel.cor(CARMIM, q), m = Pincel.cor(brasa(Math.max(0.6, calor)), q);
					p.quad(a.subtract(l0), c, b.subtract(l1), c, b.add(l1), c, a.add(l0), c);
					p.quad(a.subtract(l0.scale(0.4)).add(h), m, b.subtract(l1.scale(0.4)).add(h), m, b.add(l1.scale(0.4)).add(h), m, a.add(l0.scale(0.4)).add(h), m);
				}
				int c = Pincel.cor(CARMIM, q * (k == Camada.LUZ ? 0.12f : 0.4f)), z = Pincel.cor(CARMIM, 0);
				for (int s = -1; s <= 1; s += 2) p.quad(a, c, b, c, b.add(l1.scale(s * 6)), z, a.add(l0.scale(s * 6)), z);
			}
		}

		@Override
		void forma(Pincel p, float t, Camada k) {
			risco(p, t, k);
			// A linha corre, cresce e para longe, onde fica aberta até apagar
			double longe = Math.min(alcance * 0.8, 2 + t * PASSO), alto = 5 + longe * 0.8;
			Vec3 c = de.add(eixo.scale(longe)).add(0, alto - 3, 0);
			float a = some(t, 40, 56), rastro = some(t, 3, 15) * 0.22f;
			double fecha = Pincel.suave((t - 34) / 20);
			rasgo(p, c.subtract(CIMA.scale(alto)), c.add(CIMA.scale(alto)), (0.07 + longe * 0.012) * (1 - 0.85 * fecha), Pincel.suave((t - 2) / 7) * (1 - fecha) * 0.85, 1 - (t - 4) / 26, a, k);
			// O ar sai dos dois lados do corte, rente ao chão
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
			FogoCel.linguaCor(p, pes.add(d.scale(r)).add(0, 0.02, 0), d.scale(0.1).add(0, 1, 0).normalize(), alto * (0.4 + 0.65 * acaso(i, 42)) * a, 0.15 + 0.06 * acaso(i, 43), t, i + 200, a, cheio, FogoCel.VINHO);
		}
		// Agulhas finas que sobem e somem
		if (cheio) for (int i = 0; i < 9; i++) {
			double f = (t * 0.045 + acaso(i, 44)) % 1, g = i * 2.39996 + Math.floor(t * 0.045 + acaso(i, 44)), r = 0.55 + 0.4 * acaso(i, 45);
			Vec3 q = pes.add(Math.cos(g) * r, f * 2.2 * alto, Math.sin(g) * r);
			agulha(p, q, q.add(0, 0.55 * Math.sin(Math.PI * f), 0), 0.02, CARMIM, a * (float) Math.sin(Math.PI * f), true);
		}
	}
}
