package br.magias.frieren.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Os cortes do Santuário. A ideia de todos: o golpe já aconteceu, só falta aparecer. Primeiro um fio claro quase invisível, depois um
 * instante parado, e então o corte abre inteiro. O traço é uma pincelada reta: tinta preta por fora, vermelho no corpo e branco só enquanto
 * está quente; no fim ele se rasga em ilhas e cerdas.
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

	/** Ruído liso ao longo do traço. Depende só da posição: o desenho nunca treme. */
	private static double fibra(double x, int s) {
		double i = Math.floor(x), f = x - i;
		f = f * f * (3 - 2 * f);
		return acaso((int) i, s) * (1 - f) + acaso((int) i + 1, s) * f;
	}

	/** Um fio de cerda: duas pontas e uma barriga, em dois pedaços. */
	private static void cerda(Pincel p, Vec3 a, Vec3 b, double larg, int cor) {
		Vec3 m = a.lerp(b, 0.38);
		p.barra(a, m, 0, larg, cor, 1, 1);
		p.barra(m, b, larg, 0, cor, 1, 1);
	}

	/** Uma camada da pincelada: cabeça cheia perto do começo, ponta comprida no fim e bordas levemente irregulares. */
	private static void camada(Pincel p, Vec3 a, Vec3 b, Vec3 l, double w, double ini, double fim, double rasga, int s, int n, int cor) {
		if (fim - ini < 0.01 || w < 0.0008) return;
		Vec3 a0 = a, a1 = a;
		double comp = a.distanceTo(b), soma0 = 0;
		int c = Pincel.cor(cor, 1);
		for (int i = 0; i <= n; i++) {
			double f = (double) i / n, x = ini + (fim - ini) * f, e = Math.pow(Math.min(1, f / 0.16), 0.8) * Math.pow(Math.min(1, (1 - f) / 0.62), 0.85);
			// Ao se rasgar, a tinta abre buracos compridos e sobram ilhas com ponta
			if (rasga > 0) e *= Math.clamp((fibra(x * 9 + s, 131) - rasga * 1.3 + 0.24) / 0.24, 0, 1);
			double alto = w * e * (0.86 + 0.28 * fibra(x * 17, s % 50 + 132)), baixo = w * e * (0.86 + 0.28 * fibra(x * 13, s % 50 + 183));
			Vec3 o = a.add(b.subtract(a).scale(x)), q0 = o.add(l.scale(alto)), q1 = o.subtract(l.scale(baixo));
			if (i > 0 && soma0 + alto + baixo > 0.0012) p.quad(a0, c, q0, c, q1, c, a1, c);
			a0 = q0;
			a1 = q1;
			soma0 = alto + baixo;
		}
	}

	/**
	 * A pincelada inteira: tinta preta por fora, corpo vermelho e, só enquanto está quente, um miolo claro fora do centro. Nas pontas e nas
	 * bordas sobram cerdas soltas. "ini" e "fim" dizem que parte do caminho de a até b já foi pintada.
	 */
	private static void tinta(Pincel p, Vec3 a, Vec3 b, double w, double ini, double fim, double rasga, double calor, int s, int n) {
		Vec3 l = b.subtract(a).cross(a.lerp(b, 0.5).subtract(p.cam));
		if (l.lengthSqr() < 1.0e-9 || rasga >= 1 || fim <= ini) return;
		l = l.normalize();
		double vai = fim - ini, comp = a.distanceTo(b);
		Vec3 d = b.subtract(a);
		camada(p, a, b, l, w, ini, fim, rasga, s, n, NANQUIM);
		// Cerdas: fios finos que passam do traço, mais numerosos na saída
		for (int i = 0; i < 7; i++) {
			double q = rasga * (0.9 + 0.7 * acaso(i + s, 141));
			if (q >= 1) continue;
			double x = i < 4 ? -0.05 + 0.1 * acaso(i + s, 142) : 0.2 + 0.5 * acaso(i + s, 142), tam = (0.14 + 0.24 * acaso(i + s, 143)) * (1 - 0.6 * q), lado = (i % 2 == 0 ? 1 : -1) * w * (0.55 + 0.75 * acaso(i + s, 144) + 0.5 * q);
			x = ini + vai * (x + 0.07 * q);
			if (x + tam * vai > fim + 0.02) continue;
			Vec3 z0 = a.add(d.scale(x)).add(l.scale(lado)), z1 = a.add(d.scale(x + tam * vai)).add(l.scale(lado));
			cerda(p, z0, z1, w * 0.17 * (1 - 0.5 * q) + 0.003, i % 3 == 1 ? SANGUE : NANQUIM);
		}
		camada(p, a.add(l.scale(w * 0.06)), b.add(l.scale(w * 0.06)), l, w * 0.6, ini + vai * 0.025, fim - vai * 0.05, rasga * 1.06, s + 3, n, Pincel.misturar(SANGUE, CARMIM, (float) Math.clamp(0.5 + calor, 0, 1)));
		if (calor <= 0.03) return;
		Vec3 sobe = l.scale(w * 0.27);
		double ate = fim - vai * (0.1 + 0.55 * (1 - calor));
		camada(p, a.add(sobe), b.add(sobe), l, w * 0.17 * (0.45 + 0.55 * calor), ini + vai * 0.05, ate, rasga * 1.1, s + 6, n, Pincel.misturar(0xFF4A58, ACO, (float) Math.min(1, calor * 1.5)));
	}

	/** Fio quase invisível: o corte antes de abrir. */
	static void medida(Pincel p, Vec3 a, Vec3 b, double larg, float a1, Camada k) {
		if (a1 <= 0.02f) return;
		larg *= Math.pow(longe(p, a, b), 0.6);
		if (k == Camada.LUZ) agulha(p, a, b, larg * 6 + 0.01, CARMIM, a1 * 0.22f, true);
		if (k != Camada.MIOLO) return;
		agulha(p, a, b, larg * 2.4 + 0.002, NANQUIM, a1, false);
		agulha(p, a, b, larg, ACO, a1, false);
	}

	/** Afina perto da câmera: um corte que passa rente ao rosto continua sendo um fio, não uma parede. */
	private static double longe(Pincel p, Vec3 a, Vec3 b) {
		Vec3 u = b.subtract(a);
		double q = u.lengthSqr();
		if (q < 1.0e-6) return 0;
		return Math.clamp(p.cam.distanceTo(a.add(u.scale(Math.clamp(p.cam.subtract(a).dot(u) / q, 0, 1)))) / 7, 0.12, 1);
	}

	/**
	 * Traço já aberto, de a até b. "Abre" engrossa o corpo e "calor" (1 a 0) diz o quanto o miolo ainda está branco. Quando "vivo" cai, ele
	 * não fica transparente: a tinta se rasga. O vermelho é pintado, não somado: assim ele não vira laranja sobre a grama.
	 */
	static void rasgo(Pincel p, Vec3 a, Vec3 b, double w, double abre, double calor, float vivo, int s, Camada k) {
		if (vivo <= 0.01f) return;
		double comp = a.distanceTo(b);
		if (comp < 0.02) return;
		w = Math.min(w * longe(p, a, b), comp * 0.02);
		double q = Math.clamp(calor, 0, 1);
		if (k == Camada.NEVOA) agulha(p, a, b, w * 8 + 0.05, NANQUIM, vivo * 0.5f, true);
		else if (k == Camada.LUZ) agulha(p, a, b, w * 7 + 0.03, CARMIM, vivo * (float) (0.06 + 0.14 * q), true);
		else tinta(p, a, b, w * (2 + 0.8 * Math.clamp(abre, 0, 1)) + Math.min(0.012, comp * 0.008), 0, 1, 1 - vivo, q, s, comp > 30 ? 44 : comp > 5 ? 24 : 14);
	}

	/** Agulhas finas que saem do ponto cortado para todos os lados, crescem num estalo e somem. */
	static void estouro(Pincel p, Vec3 c, Vec3 eixo, double raio, int quantas, float s, float dura, int semente, Camada k) {
		if (s < 0 || s > dura || k == Camada.NEVOA) return;
		float a = 1 - Pincel.suave((s - dura * 0.25f) / (dura * 0.75f)), q = Math.clamp(1 - s / dura, 0f, 1f);
		if (k == Camada.LUZ) {
			p.brilho(c, raio * 0.45, CARMIM, a * 0.2f);
			return;
		}
		p.brilho(c, raio * 0.3, CARMIM, a * 0.25f);
		quantas = quantas / 2;
		for (int i = 0; i < quantas; i++) {
			double y = 1 - 2 * (i + 0.5) / quantas, h = Math.sqrt(1 - y * y), g = i * 2.39996 + semente;
			// Saem para os dois lados do golpe, num feixe estreito: em todas as direções vira ouriço
			Vec3 d = new Vec3(Math.cos(g) * h, y, Math.sin(g) * h).scale(0.42).add(eixo.scale(i % 3 == 0 ? -1 : 1)).normalize();
			double comp = raio * (0.35 + 0.85 * acaso(i + semente % 50, 81)) * Pincel.suave((s + 0.6f) / 2.2f);
			Vec3 x = c.add(d.scale(comp * (0.06 + 0.5 * Pincel.suave(s / dura)))), z = c.add(d.scale(comp));
			agulha(p, x, z, 0.009 * raio + 0.012, NANQUIM, a, false);
			agulha(p, x, z, 0.0045 * raio + 0.006, CARMIM, a, false);
			if (i % 4 == 0) agulha(p, x, z, 0.0018 * raio + 0.002, Pincel.misturar(CARMIM, ACO, q), a, false);
		}
		p.brilho(c, Math.min(0.16, raio * 0.08), ACO, a);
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
		lascas(p, c, raio, quantas, s, dura, semente, 1, k);
	}

	static void lascas(Pincel p, Vec3 c, double raio, int quantas, float s, float dura, int semente, double esc, Camada k) {
		if (k != Camada.MIOLO || s < 0 || s > dura) return;
		for (int i = 0; i < quantas; i++) {
			int e = i + semente % 89;
			double g = i * 2.39996 + semente, sai = raio * (0.35 + 0.65 * acaso(e, 101)) * Pincel.suave(s / (dura * 0.7f)), alto = (0.5 + 1.1 * acaso(e, 102)) * raio * 0.6;
			double f = s / dura, tam = esc * (0.05 + 0.1 * acaso(e, 103)) * Math.min(1, s / 1.5) * (1 - Pincel.suave((s - dura * 0.65f) / (dura * 0.35f)));
			if (tam < 0.004) continue;
			Vec3 o = c.add(Math.cos(g) * sai, alto * 4 * f * (1 - f) * 0.9, Math.sin(g) * sai);
			// Uma pedra que passa rente à câmera taparia a cena
			tam *= Math.clamp((p.cam.distanceTo(o) - 1.5) / 5, 0, 1);
			if (tam < 0.004) continue;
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

	/** Corte em área: dois arcos enormes, um de cada lado, que se abrem girando. Nunca fecham um círculo. */
	static void anelAberto(Pincel p, Vec3 c, double raio, double alto, double larg, double gira, float a, double calor, Camada k) {
		if (a <= 0.01f || raio < 0.1) return;
		Vec3 u = new Vec3(1, 0.05, 0).normalize(), v = new Vec3(0, 0.07, 1).normalize(), o = c.add(0, alto, 0);
		trilha(p, o, u, v, raio, gira, Math.TAU * 0.4, larg, a, calor, k);
		trilha(p, o, u, v, raio * 0.94, gira + Math.PI, Math.TAU * 0.34, larg * 0.8, a, calor, k);
	}

	/** O corte com o aviso curto de sempre: um fio que aparece dois ticks e meio antes. */
	static void fio(Pincel p, Vec3 c, Vec3 u, double comp, double larg, float t, float dura, Camada k) {
		fio(p, c, u, comp, larg, t, dura, 2.5f, k);
	}

	/**
	 * O corte inteiro no tempo. Antes de zero, só um fio quase invisível mostra onde ele já passou. No zero o traço abre de uma vez, em dois
	 * ticks, passa um pouco da largura, assenta, segura e então se rasga em ilhas e cerdas. Nada se apaga por transparência.
	 */
	static void fio(Pincel p, Vec3 c, Vec3 u, double comp, double larg, float t, float dura, float aviso, Camada k) {
		if (t < -aviso || t > dura) return;
		Vec3 a = c.subtract(u.scale(comp * 0.5)), b = a.add(u.scale(comp));
		double w = Math.min(larg, comp * 0.02) * longe(p, a, b);
		if (t < 0) {
			float q = Pincel.suave((t + aviso) / Math.min(2, aviso));
			medida(p, c.subtract(u.scale(comp * 0.46 * q)), c.add(u.scale(comp * 0.46 * q)), 0.003 + w * 0.12, 0.85f, k);
			return;
		}
		double segura = dura * 0.34, rasga = Math.clamp((t - segura) / (dura - segura), 0, 1), passa = t < 1 ? 0.45 + 0.85 * t : 1 + 0.3 * Math.exp(-(t - 1) * 1.1);
		double ponta = Math.min(1, 0.55 + 0.45 * Pincel.suave(t / 1.6f)), calor = Math.clamp(1.15 - t / (dura * 0.42), 0, 1);
		if (k == Camada.NEVOA) {
			// O escuro em volta é o que faz o vermelho saltar
			agulha(p, a, b, w * 9 * (1 - 0.5 * rasga), NANQUIM, 0.5f * (float) (1 - rasga), true);
			return;
		}
		if (k == Camada.LUZ) {
			agulha(p, a, b, w * 8, CARMIM, 0.3f * (float) (calor * (1 - rasga)), true);
			return;
		}
		int s = (int) (Math.abs(c.x * 13 + c.y * 29 + c.z * 7) * 10) % 89;
		Vec3 corre = u.scale(comp * 0.035 * rasga * rasga);
		tinta(p, a.add(corre), b.add(corre), w * 2.7 * passa + 0.008, 0, ponta, Math.pow(rasga, 1.25), calor, s, comp > 9 ? 30 : comp > 3 ? 20 : 12);
		// Vento: dois riscos pálidos que correm por fora, um pouco atrasados
		Vec3 l = u.cross(c.subtract(p.cam));
		if (l.lengthSqr() < 1.0e-8) return;
		l = l.normalize();
		for (int i = 0; i < 2; i++) {
			double f = (t - 0.6 - i * 0.8) / 6;
			if (f <= 0 || f >= 1) continue;
			double fora = (i == 0 ? 1 : -1) * (w * 5 + comp * (0.012 + 0.02 * acaso(i + s, 121))), ini = Math.max(0, f * 1.3 - 0.3), fim = Math.min(1, f * 1.3);
			if (fim > ini) agulha(p, a.lerp(b, ini).add(l.scale(fora)), a.lerp(b, fim).add(l.scale(fora)), 0.01 + w * 0.2, 0xD9CCCC, (float) (0.5 * (1 - f)), true);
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
		rasgo(p, x, z, larg, 0.7, 1, a, 11, k);
	}

	/** Marca comprida no chão: abre quente quando o corte passa, esfria e se fecha. */
	static final class Sulco {
		final List<Vec3> v = new ArrayList<>();
		final List<Float> quando = new ArrayList<>();
		final double larg;
		/** Tick em que a marca esquenta de novo, do ponto mais antigo ao mais novo; negativo = nunca. */
		float volta = -1;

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
				// Rente à câmera a marca afina, para continuar sendo um corte e não uma faixa
				Vec3 l0 = l.scale(larg * fecha * (0.12 + lente(f0 * 2 - 1)) * Math.clamp(p.cam.distanceTo(a) / 8, 0.25, 1)), l1 = l.scale(larg * fecha * (0.12 + lente(f1 * 2 - 1)) * Math.clamp(p.cam.distanceTo(b) / 8, 0.25, 1));
				double calor = 1 - s / (dura * 0.75), outra = volta < 0 ? -1 : t - volta - quando.get(i) * 0.5;
				if (outra >= 0) calor = Math.max(calor, 1.1 - outra / 14);
				if (k == Camada.MIOLO) {
					// Fenda de energia: corpo vermelho e miolo claro, que esfria até virar risco escuro
					int c = Pincel.cor(brasa(Math.min(0.55, calor * 0.6 + 0.08)), 1), m = Pincel.cor(brasa(Math.max(outra >= 0 && outra < 5 ? 1 - outra / 6 : 0, Math.max(0.5 * calor, 1 - s / 6))), 1);
					int z = Pincel.cor(NANQUIM, 1);
					Vec3 b0 = l0.scale(2.6), b1 = l1.scale(2.6), e = new Vec3(0, -0.005, 0);
					p.quad(a.subtract(b0).add(e), z, b.subtract(b1).add(e), z, b.add(b1).add(e), z, a.add(b0).add(e), z);
					p.quad(a.subtract(l0.scale(1.5)), c, b.subtract(l1.scale(1.5)), c, b.add(l1.scale(1.5)), c, a.add(l0.scale(1.5)), c);
					Vec3 h = new Vec3(0, 0.006, 0);
					Vec3 m0 = l0.scale(0.5), m1 = l1.scale(0.5);
					p.quad(a.subtract(m0.scale(0.3)).add(h), m, b.subtract(m1.scale(0.3)).add(h), m, b.add(m1.scale(1.6)).add(h), m, a.add(m0.scale(1.6)).add(h), m);
				} else {
					float q = (float) (Math.clamp(calor, 0, 1) * 0.42 + 0.1 * fecha) * (k == Camada.LUZ ? 0.25f : 0.5f);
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
	 * O talho voa em pé, curto e preto, riscando o chão. Um instante antes de ele chegar, um fio claro já marca o alvo; no tick do dano o
	 * corte abre inteiro. Três seguidos formam um desenho só: um para cada lado e o maior, quase deitado, por cima dos dois. Na Enxurrada,
	 * vêm finos e curtos.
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
			double g = leve ? (0.12 + 0.5 * r.nextDouble()) * Math.PI / 2 * (r.nextInt(2) == 0 ? 1 : -1) : (ordem == 0 ? 0.78 : ordem == 1 ? -0.66 : 0.2) + (r.nextDouble() - 0.5) * 0.16;
			tam = leve ? 1.3 + r.nextDouble() * 0.7 : 1.9 + ordem * 0.85;
			u = b[0].scale(Math.cos(g)).add(b[1].scale(Math.sin(g)));
			sulco = new Sulco(leve ? 0.022 : 0.035 + ordem * 0.012);
			Som.corte(de, 0.8f, 1.05f);
		}

		@Override
		void tick(ClientLevel n) {
			if (ordem == 2 && idade == (int) viagem && bateu) Tremor.bater(ate, 0.3, 16);
			if (idade == 0) bateu = !n.getBlockState(BlockPos.containing(ate.add(dir.scale(0.4)))).isAir();
			if (idade == 0) riscar(n, sulco, de.add(dir.scale(1.6)), dir, comp - 1.6, 0.7, 1.6f / (float) comp * viagem, comp / viagem, 1.9);
		}

		@Override
		void forma(Pincel p, float t, Camada k) {
			float f = t / viagem;
			if (f <= 1) {
				double cresce = tam * (0.35 + 0.65 * Pincel.suave(f * 1.4f));
				lamina(p, de.add(dir.scale(f * comp)), u, dir, cresce, leve ? 0.02 : 0.04 + ordem * 0.01, Math.min(f * comp + 0.2, 2 + comp * 0.12), Math.min(1, t + 0.3f), k);
			}
			float s = t - viagem;
			Vec3 o = ate.subtract(dir.scale(0.15));
			fio(p, o, u, tam * (leve ? 2.4 : 4.2), leve ? 0.03 : 0.07 + ordem * 0.03, s, leve ? 9 : 16 + ordem * 4, leve ? 1.5f : 2.5f, k);
			if (!leve && bateu && ordem == 2) {
				estouro(p, o, dir, 1.1 + ordem * 0.4, 8 + ordem * 3, s, 8 + ordem * 2, (int) (semente & 63), k);
				lascas(p, ate.add(0, -0.8, 0), 1.9, 8, s, 26, (int) (semente & 63), 1.6, k);
			}
			if (bateu) centelhas(p, o, u.add(dir.scale(0.6)), 0.45, leve ? 3 : 10 + ordem * 5, s, 13, 0.4, (int) (semente & 63), k);
			sulco.desenhar(p, t, leve ? 14 : 28, k);
			if (k == Camada.NEVOA) sulco.vento(p, t, leve ? 0.8 : 1.5 + ordem * 0.5, leve ? 4 : 2);
		}
	}

	// ------------------------------------------------------------------ Clivar

	/**
	 * No golpe forte, fios finos medem o corpo um a um, tudo para por um instante e, no tick do dano, todos abrem juntos com um corte
	 * enorme por cima. Nos golpes leves, que são a marca de outro ataque, os cortes abrem na hora.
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
			junta = forte ? 5 : cortes * 0.5f;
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
			return 8;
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
				// Forte: todos abrem no mesmo tick, e cada um avisa desde a hora em que mediu o corpo
				float abre = forte ? ultimo() : hora(i), s = t - abre, aviso = forte ? ultimo() - hora(i) : 1.2f;
				fio(p, perto.add(l.scale(desvio[i] * tamanho)), i % 4 < 2 ? d : d.scale(-1), tamanho * (cortes == 2 ? 1.1 + 0.3 * i : i == 0 ? 2.4 : 1.2 + 0.9 * acaso(i, 27)), (i == 0 && cortes != 2 ? 0.02 : 0.012) + tamanho * 0.008, s, forte ? 11 + i % 3 * 2 : cortes == 2 ? 7 : 11, aviso, k);
				if (cortes > 1) centelhas(p, perto, i % 4 < 2 ? d : d.scale(-1), 0.35, 3, s, 9, 0.3, i * 31 + 7, k);
			}
			if (!forte) {
				if (cortes > 2) estouro(p, perto, u.scale(Math.cos(giro[0])).add(w.scale(Math.sin(giro[0]))), tamanho * 0.45, 7, t - 0.5f, 7, cortes * 7, k);
				return;
			}
			float s = t - ultimo();
			Vec3 o = c.subtract(frente.scale(0.5)), d = fim();
			// O silêncio: uma sombra se fecha em volta do alvo e some na hora da soltura
			if (k == Camada.NEVOA && s < 0) p.brilho(c, tamanho * (2.4 - 1.1 * Pincel.suave(t / 8)), NANQUIM, 0.6f * Pincel.suave(t / 6));
			fio(p, o, d, tamanho * 4.8, 0.13, s, 22, 1.5f, k);
			estouro(p, o, d, tamanho * 1.05, 14, s, 10, 31, k);
			centelhas(p, o, d, 0.4, 16, s, 18, 0.55, 5, k);
			centelhas(p, o, d.scale(-1), 0.4, 12, s, 18, 0.5, 46, k);
			lascas(p, c.add(0, -0.9, 0), tamanho, 10, s, 26, 12, 1.5, k);
			sulco.desenhar(p, t, 30, k);
			if (k == Camada.NEVOA) sulco.vento(p, t, 2.2, 1);
		}
	}

	// ------------------------------------------------------------------ Grade

	/**
	 * A rede já nasce do tamanho dela, em fios quase invisíveis; em três ticks cada fio vira uma pincelada de grossura própria. Ela avança
	 * arrastando as cerdas, risca o chão e, no fim, a tinta se rasga onde a rede parou.
	 */
	static final class Grade extends Corte {
		private static final double LADO = 3.7;
		private static final int FIOS = 4;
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
					double h = i - FIOS / 2.0, quando = 1 + 2 * acaso(i, 52 + e), grosso = 0.03 + 0.055 * acaso(i, 54 + e);
					// Cada fio sai do esquadro: a rede fica irregular, com cruzamentos em todo lugar
					double torto = (acaso(i, 51 + e) - 0.5) * 0.7, meio = LADO * (0.95 + 0.3 * acaso(i, 56 + e));
					Vec3 o = c.add(y.scale((h + (acaso(i, 57 + e) - 0.5) * 0.5) * passo)), r = x.scale(Math.cos(torto)).add(y.scale(Math.sin(torto))).scale(i % 2 == 0 ? 1 : -1), a = o.subtract(r.scale(meio)), b = o.add(r.scale(meio));
					if (t < quando) {
						medida(p, a, b, 0.006, 0.9f, k);
						continue;
					}
					double some = Math.clamp((solta - 2 - 3 * acaso(i, 58 + e)) / 11, 0, 1);
					if (some >= 1) continue;
					if (k == Camada.MIOLO && solta < 4) for (int j = 0; j < 4; j++) {
						// As cerdas que a rede arrasta
						Vec3 q = a.lerp(b, 0.16 + 0.2 * j + 0.1 * acaso(i * 4 + j, 59 + e));
						double puxa = tras * (0.3 + 0.7 * acaso(i * 4 + j, 60 + e));
						if (puxa > 0.1) cerda(p, q, q.subtract(dir.scale(puxa)), 0.014 + grosso * 0.2, j % 2 == 0 ? NANQUIM : SANGUE);
					}
					rasgo(p, a, b, grosso * (0.5 + 0.5 * Pincel.suave((float) (t - quando) / 2)), 1, solta < 0 ? 0.75 : 0.75 - solta / 8, (float) (1 - some), i * 7 + e * 31, k);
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
	 * A mão toca o chão e ele aparece riscado como uma tábua de corte: linhas retas e compridas, em três direções, que se abrem do centro para
	 * a borda na velocidade do dano. Na segunda batida as marcas esquentam de novo e cortes em pé saltam delas.
	 */
	static final class Teia extends Corte {
		private static final int CORDAS = 17;
		private static final double CORRE = 1.1;
		final Vec3 c;
		final double raio;
		final long semente;
		final Sulco[] corda = new Sulco[CORDAS];
		/** Onde saltam os cortes em pé, e a distância de cada um até a mão. */
		final Vec3[] salta = new Vec3[24];
		boolean pronto;

		Teia(Vec3 c, double raio, int semente) {
			super(64);
			this.c = c;
			this.raio = raio;
			this.semente = semente;
			Tremor.clarear(c, 0x100002, 0.55f, 16);
			Tremor.bater(c, 0.35, 14);
			Som.corte(c, 1, 0.75f);
		}

		@Override
		void tick(ClientLevel n) {
			if (!pronto) {
				double gira = (semente & 63) / 64.0 * Math.PI;
				int j = 0;
				for (int i = 0; i < CORDAS; i++) {
					// Três direções que não formam estrela: nenhuma linha passa pelo centro
					double g = gira + (i % 3) * 1.08 + (acaso(i, 21) - 0.5) * 0.16, fora = ((i / 3) - 2.4 + (acaso(i, 22) - 0.5) * 0.7) / 3 * raio;
					if (Math.abs(fora) < 0.9) fora = fora < 0 ? -0.9 : 0.9;
					double meio = Math.sqrt(Math.max(1, raio * raio - fora * fora)) * (0.72 + 0.28 * acaso(i, 23)), desliza = (acaso(i, 24) - 0.5) * 0.3 * meio;
					Vec3 d = new Vec3(Math.cos(g), 0, Math.sin(g)), o = c.add(-d.z * fora, 0, d.x * fora);
					corda[i] = new Sulco(0.045 + 0.06 * acaso(i, 25) * acaso(i, 26));
					corda[i].volta = 16;
					int m = (int) (meio * 2 / 0.55);
					for (int q = 0; q <= m; q++) {
						Vec3 x = o.add(d.scale(desliza - meio + 2 * meio * q / m));
						double y = chao(n, x.x, c.y + 0.6, x.z, 4);
						if (Double.isNaN(y)) continue;
						Vec3 z = new Vec3(x.x, y + 0.04, x.z);
						corda[i].ponto(z, (float) Math.max(0, (z.distanceTo(c) - 1.5) / CORRE));
						if (j < salta.length && q == (int) (m * (0.2 + 0.6 * acaso(i + j, 27)))) salta[j++] = z;
					}
				}
				pronto = true;
			}
			if (idade == 16) {
				Som.corte(c, 1, 1);
				Tremor.bater(c, 0.45, 16);
				Tremor.clarear(c, 0x000000, 0.4f, 16);
			}
		}

		@Override
		void forma(Pincel p, float t, Camada k) {
			if (!pronto) return;
			for (int i = 0; i < CORDAS; i++) {
				corda[i].desenhar(p, t, 46, k);
				if (k == Camada.NEVOA && i % 2 == 0) corda[i].vento(p, t, 1.3, 5);
			}
			float anel = t - 16;
			for (int i = 0; i < salta.length; i++) {
				if (salta[i] == null) continue;
				double longe = salta[i].distanceTo(c), alto = 2.6 + 3.4 * acaso(i, 28);
				Vec3 d = CIMA.add((acaso(i, 29) - 0.5) * 0.3, 0, (acaso(i, 30) - 0.5) * 0.3).normalize();
				// Na primeira passada só lâminas baixas; na segunda, as altas
				if (i % 2 == 0) fio(p, salta[i].add(d.scale(0.55)), d, 1.3, 0.024, t - (float) ((longe - 1.5) / CORRE), 8, 0.5f, k);
				fio(p, salta[i].add(d.scale(alto * 0.46)), d, alto, 0.045 + 0.03 * acaso(i, 31), anel - (float) longe * 0.28f, 14, 4, k);
			}
			// Corte em área ampla: um anel só, que se abre até a borda e se rasga
			if (anel > 0) {
				anelAberto(p, c, 1 + (raio * 1.1 - 1) * Pincel.suave(anel / 9), 0.7 + 0.8 * Pincel.suave(anel / 12), 0.06, t * 0.16, some(anel, 9, 20), 1.3 - anel / 20, k);
				lascas(p, c, raio * 0.7, 16, anel, 32, 21, 2, k);
				centelhas(p, c.add(0, 0.3, 0), CIMA.scale(0.5), 1, 22, anel, 18, 0.55, 33, k);
			}
			if (k == Camada.NEVOA) for (int b = 0; b < 2; b++) for (int i = 0; i < 22; i++) {
				double g = i * 2.39996 + b;
				Vec3 d = new Vec3(Math.cos(g), 0, Math.sin(g));
				varrer(p, c.add(d.scale(0.8)), d, t - b * 16 - (float) acaso(i, 25) * 3, raio * (0.35 + 0.4 * acaso(i, 26)), i + b * 40);
			}
		}
	}

	// ------------------------------------------------------------------ Corte do Mundo

	/**
	 * Um único corte, em pé. O quadro de impacto abre a cena; a pincelada corre até o horizonte crescendo até o céu, para ali, aberta, e se
	 * rasga devagar. No chão fica só o risco vermelho fino. As pedras sobem dos dois lados e demoram a cair.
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
			super(90);
			this.alcance = alcance;
			this.porte = porte;
			this.nos = alcance / 2 + 1;
			this.solo = new Vec3[nos];
			this.oco = new boolean[nos];
			this.de = de;
			Vec3 d = dir.normalize();
			fora = Math.abs(d.y) > 0.98 ? new Vec3(1, 0, 0) : d.cross(CIMA).normalize();
			eixo = CIMA.cross(fora).normalize();
			Tremor.impacto(de, 48);
			Tremor.bater(de, 0.7, 160);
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
			// Depois do quadro branco, a cena volta do preto: o corte aparece antes do resto do mundo
			if (idade == 3) Tremor.clarear(de, 0x000000, 0.75f, 120);
			if (idade == 8) Tremor.bater(de, 0.5, 160);
			// Quando o servidor abre o chão, o risco dá lugar ao buraco de verdade
			if (idade % 3 == 0) for (int i = 0; i < nos; i++) if (solo[i] != null && i * 2 < idade * PASSO - 10) oco[i] = n.getBlockState(BlockPos.containing(solo[i].x, solo[i].y - 0.6, solo[i].z)).isAir();
		}

		/** No chão, só a linha do corte: fina, reta e vermelha, sem preto. Onde o servidor já abriu o buraco, ela some. */
		private void risco(Pincel p, float t, Camada k) {
			float q = some(t, 40, 66);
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
			double longe = Math.min(alcance * 0.6, 3 + t * PASSO), alto = 6 + longe * 0.85;
			Vec3 pe = de.add(eixo.scale(longe)).add(0, -3, 0), topo = pe.add(0, alto * 2, 0);
			// Abre de estalo, segura e se rasga de ponta a ponta
			double chega = alcance * 0.6 / PASSO, passa = 1 + 0.35 * Math.exp(-Math.max(0, t - chega) * 0.5), some = Pincel.suave((t - 34) / 46);
			rasgo(p, pe, topo, (0.09 + longe * 0.011) * passa, Pincel.suave(t / 4), 1.1 - t / 32, (float) (1 - some), 23, k);
			// O ar sai dos dois lados do corte, rente ao chão, e as pedras sobem atrás dele
			if (k == Camada.NEVOA) for (int i = 1; i < nos; i++) {
				if (solo[i] == null) continue;
				for (int e = -1; e <= 1; e += 2) for (int j = 0; j < 2; j++) varrer(p, solo[i].add(fora.scale(e * boca(i))), fora.scale(e), t - i * 2f / PASSO - 3 - j * 7 - (float) acaso(i, 31 + j) * 4, 2.5 + 3.5 * acaso(i, 33 + e), i * 4 + e + j * 90);
			}
			for (int i = 3; i < nos; i += 4) if (solo[i] != null) lascas(p, solo[i], 2.6 + i * 0.13, 6, t - i * 2f / PASSO - 1, 58, i * 7, 2.6 + i * 0.17, k);
		}
	}

	/** Enquanto o Corte do Mundo é preparado, fios em pé espalhados à frente dele se juntam, um a um, numa linha só. */
	static void anuncio(Pincel p, Vec3 pes, Vec3 olhar, float t, float preparo, Camada k) {
		if (t > preparo) return;
		Vec3 f = new Vec3(olhar.x, 0, olhar.z);
		f = f.lengthSqr() < 1.0e-6 ? new Vec3(0, 0, 1) : f.normalize();
		Vec3 l = new Vec3(-f.z, 0, f.x), c = pes.add(f.scale(1.7)).add(0, 1.4, 0);
		for (int i = -3; i <= 3; i++) {
			float nasce = Math.abs(i) * 3 + (i > 0 ? 2 : 0), q = Pincel.suave((t - nasce) / 9);
			if (q <= 0) continue;
			double junta = Pincel.suave((t - preparo * 0.45f - (3 - Math.abs(i)) * 2) / (preparo * 0.4f)), alto = (i == 0 ? 2.6 : 1.1 + 0.9 * acaso(i + 3, 47)) * q;
			if (i != 0 && junta >= 0.995) continue;
			Vec3 o = c.add(l.scale(i * 0.62 * (1 - junta))).add(0, i == 0 ? 0 : (acaso(i + 3, 48) - 0.5) * 1.2 * (1 - junta), 0);
			medida(p, o.subtract(CIMA.scale(alto)), o.add(CIMA.scale(alto)), i == 0 ? 0.005 + 0.012 * Math.pow(t / preparo, 3) : 0.004, 1, k);
		}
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
