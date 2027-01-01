package br.magias.frieren.client;

import java.util.Random;

import br.magias.frieren.Magia;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Expansões de domínio, da primeira pose ao fim. O tempo conta desde que a cena começa e cada acontecimento
 * está preso a uma batida da trilha. Todo o cenário é desenhado do zero, por geometria.
 */
final class Dominio extends Efeito {
	/** Nome do domínio na tela, no momento em que ele é dito. */
	record Legenda(String kanji, Component nome, int cor, float alfa, float cresce) {
	}

	static final int SAIDA = 26;
	// Santuário: sino, templo começa a subir, templo de pé, nome, explosão
	private static final int SINO = 59, SOBE = 112, DE_PE = 210, NOME_S = 212, CORTES = 237;
	// Vazio: silêncio, nome, abertura, segundo impacto, fuga da luz, clarão, volta
	private static final int SILENCIO = 40, NOME_V = 106, ABRE_V = 148, OLHO = 230, CORRE = 288, BRANCURA = 302, VOLTA = 332;
	// Jardim: estalo, explosão de sombra, segunda onda
	private static final int ESTALO = 8, ABRE_J = 61, ONDA_J = 166;

	private static final int PRETO = 0x020106;
	private static final Vec3 X = new Vec3(1, 0, 0);
	private static final Vec3 Z = new Vec3(0, 0, 1);
	private static final Vec3 CIMA = new Vec3(0, 1, 0);
	private static final int ANEIS = 14, GOMOS = 28;

	final int dono;
	final Magia tipo;
	final Vec3 c;
	final double raio;
	/** Para onde o conjurador olhava, e a direita dele. */
	final Vec3 f;
	final Vec3 l;
	final Som som;
	/** O mar do Plenilúnio, que guarda as ondas de tudo o que toca nele. */
	final Agua.Tanque mar;
	int fim = -1;

	Dominio(int dono, Magia tipo, Vec3 c, double raio, float yaw) {
		super(tipo.duracaoDominio() + 60);
		this.dono = dono;
		this.tipo = tipo;
		this.c = c;
		this.raio = raio;
		double y = Math.toRadians(yaw);
		f = new Vec3(-Math.sin(y), 0, Math.cos(y));
		l = new Vec3(-f.z, 0, f.x);
		mar = tipo == Magia.PLENILUNIO ? new Agua.Tanque(66, raio * 2) : null;
		som = Som.tocar(tipo == Magia.VAZIO ? "dominio.vazio" : tipo == Magia.SANTUARIO ? "dominio.santuario" : tipo == Magia.PLENILUNIO ? "dominio.plenilunio" : "dominio.jardim", c, 72);
		Cinematica.comecar(dono, tipo == Magia.VAZIO ? Cinematica.VAZIO : tipo == Magia.SANTUARIO ? Cinematica.SANTUARIO : tipo == Magia.PLENILUNIO ? Cinematica.PLENILUNIO : Cinematica.JARDIM, tipo.preparo);
	}

	/** Ticks de saída: no Santuário, as pedras precisam de tempo para cair até sumir no chão. */
	int saida() {
		return tipo == Magia.SANTUARIO ? 40 : SAIDA;
	}

	void acabar() {
		fim = idade;
		if (som != null) som.parar();
		if (idade > tipo.preparo) {
			Tremor.bater(c, 0.8, raio * 2);
			if (tipo == Magia.VAZIO) Tremor.clarear(c, 0xFFFFFF, 0.7f, raio * 2);
		}
	}

	private static float fase(float t, float a, float b) {
		float q = Math.clamp((t - a) / (b - a), 0f, 1f);
		return q * q * (3 - 2 * q);
	}

	private float vivo(float t) {
		return fim < 0 ? 1 : some(t, fim, fim + 22);
	}

	private boolean dentro(Vec3 q) {
		return q.distanceTo(c) < raio;
	}

	private Entity quem() {
		var n = Minecraft.getInstance().level;
		return n == null ? null : n.getEntity(dono);
	}

	Legenda legenda(float t) {
		if (fim >= 0) return null;
		int a = tipo == Magia.VAZIO ? 9 : tipo == Magia.SANTUARIO ? 12 : 12;
		int b = tipo == Magia.VAZIO ? NOME_V : tipo == Magia.SANTUARIO ? NOME_S : tipo == Magia.PLENILUNIO ? Plenilunio.ABRE + 2 : ABRE_J;
		if (t > a && t < a + 36) return new Legenda("\u9818\u57DF\u5C55\u958B", Component.translatable("tela.magiasfrieren.expansao"), tipo.cor, fase(t, a, a + 5) * some(t, a + 26, a + 36), (t - a) / 36);
		if (t > b && t < b + 40) {
			String k = tipo == Magia.VAZIO ? "\u7121\u91CF\u7A7A\u51E6" : tipo == Magia.SANTUARIO ? "\u4F0F\u9B54\u5FA1\u53A8\u5B50" : tipo == Magia.PLENILUNIO ? "\u6E80\u6708\u93E1\u6D77" : "\u5D4C\u5408\u6697\u7FF3\u5EAD";
			return new Legenda(k, tipo.nome(), tipo.cor, fase(t, b, b + 4) * some(t, b + 28, b + 40), (t - b) / 40);
		}
		return null;
	}

	// ------------------------------------------------------------------ partículas, tremor e tela

	@Override
	void tick(ClientLevel n) {
		var p = Minecraft.getInstance().player;
		if (p == null || fim >= 0) return;
		boolean aqui = dentro(p.position());
		var r = n.getRandom();
		int t = idade;
		switch (tipo) {
			case SANTUARIO -> {
				if (aqui) Tremor.vinheta(0x240004, 0.35f + 0.35f * fase(t, 20, SINO));
				if (t == SINO) {
					Tremor.bater(c, 0.55, raio * 2);
					Tremor.clarear(c, 0x000000, 0.9f, raio * 2);
					Som.corte(c, 1, 0.5f);
				}
				if (t > SOBE && t < DE_PE) Tremor.bater(c, 0.07 + 0.05 * fase(t, SOBE, DE_PE), raio * 2);
				// Um instante de nada, e então o quadro de impacto
				if (t >= CORTES - 6 && t < CORTES) Tremor.clarear(c, 0x000000, 0.3f + 0.1f * (t - CORTES + 6), raio * 3);
				if (t == CORTES) {
					Tremor.bater(c, 1, raio * 3);
					Tremor.impacto(c, raio * 1.6);
				}
				if (t == CORTES + 3) Tremor.clarear(c, 0x000000, 0.7f, raio * 3);
				if (t > CORTES + 2) {
					if (aqui && t % 5 == 0) Tremor.bater(p.position(), 0.15, 10);
					double a = r.nextDouble() * Math.TAU, d = 3 + r.nextDouble() * (raio - 3);
					Vec3 q = c.add(Math.cos(a) * d, 0.6 + r.nextDouble() * 4, Math.sin(a) * d);
					if (t % 2 == 0) Visual.somar(new Cortes.Clivar(q, 3.2, 2));
					if (t % 5 == 0) Visual.somar(new Cortes.Clivar(q.add(0, 1.5, 0), 11, 1));
				}
			}
			case VAZIO -> {
				if (aqui) Tremor.vinheta(0x000208, t < ABRE_V ? 0.25f + 0.55f * fase(t, SILENCIO, NOME_V) : 0.3f);
				if (t == ABRE_V) {
					Tremor.bater(c, 0.9, raio * 3);
					Tremor.clarear(c, 0xFFFFFF, 1, raio * 3);
				}
				if (t == OLHO) {
					Tremor.bater(c, 0.7, raio * 3);
					Tremor.clarear(c, 0x9FC8FF, 0.6f, raio * 2);
				}
				if (t > CORRE && t < BRANCURA) Tremor.bater(c, 0.09, raio * 2);
				if (t == BRANCURA - 1) Tremor.clarear(c, 0xFFFFFF, 1, raio * 2);
				if (t == VOLTA) {
					Tremor.clarear(c, 0xFFFFFF, 0.8f, raio * 2);
					Tremor.bater(c, 0.5, raio * 2);
				}
			}
			case PLENILUNIO -> Plenilunio.tick(this, n, t);
			default -> {
				if (aqui) Tremor.vinheta(0x02030A, 0.3f + 0.3f * fase(t, 20, ABRE_J));
				if (t == ESTALO) {
					Tremor.bater(c, 0.45, 14);
					Visual.somar(new EfeitosJujutsu.Sombra(c, 1.6));
				}
				if (t == ABRE_J) {
					Tremor.bater(c, 1, raio * 3);
					Tremor.clarear(c, 0x000000, 1, raio * 3);
				}
				if (t > ABRE_J && t < ABRE_J + 34) Tremor.bater(c, 0.09, raio * 2);
				if (t == ONDA_J) Tremor.bater(c, 0.6, raio * 2);
				if (t > ESTALO) {
					double a = r.nextDouble() * Math.TAU, d = Math.sqrt(r.nextDouble()) * (t < ABRE_J ? 3 : raio);
				}
			}
		}
	}

	// ------------------------------------------------------------------ peças comuns

	private Vec3 esfera(double r, double a, double elev) {
		return c.add(Math.cos(a) * Math.cos(elev) * r, Math.sin(elev) * r, Math.sin(a) * Math.cos(elev) * r);
	}

	private static float resta(float some, float alto) {
		return Math.clamp(1 - some * 1.6f + (1 - alto) * 0.6f, 0f, 1f);
	}

	/** Casca do domínio. "Ate" desenha só até uma altura (0 a 1); "some" apaga de cima para baixo, sem emendas. */
	void cupula(Pincel p, double r, int topo, int base, float alfa, float ate, float some) {
		double el0 = -0.12, vao = (Math.PI / 2 + 0.12) / ANEIS;
		for (int i = 0; i < ANEIS && i < ate * ANEIS; i++) {
			double f0 = el0 + i * vao, f1 = el0 + Math.min(i + 1, ate * ANEIS) * vao;
			int c0 = Pincel.cor(Pincel.misturar(base, topo, (float) i / ANEIS), alfa * resta(some, (float) i / ANEIS));
			int c1 = Pincel.cor(Pincel.misturar(base, topo, (float) (i + 1) / ANEIS), alfa * resta(some, (float) (i + 1) / ANEIS));
			for (int j = 0; j < GOMOS; j++) {
				double a0 = j * Math.TAU / GOMOS, a1 = (j + 1) * Math.TAU / GOMOS;
				Vec3 q0 = esfera(r, a0, f0), q1 = esfera(r, a1, f0), q2 = esfera(r, a1, f1), q3 = esfera(r, a0, f1);
				p.quad(q0, c0, q1, c0, q2, c1, q3, c1);
			}
		}
	}

	void chao(Pincel p, double r, int rgb, float alfa, float borda) {
		if (r <= 0.05) return;
		Vec3 q = c.add(0, 0.04, 0);
		p.anel(q, X, Z, 0, r * 0.8, rgb, alfa, alfa, 0, Math.TAU);
		p.anel(q, X, Z, r * 0.8, r, rgb, alfa, borda, 0, Math.TAU);
	}

	/** Chamas de energia em volta de quem conjura, durante a pose. */
	private void aura(Pincel p, float t, float pt, int cor, int claro, float a) {
		Entity e = quem();
		if (e == null || a <= 0.02f) return;
		Vec3 pes = e.getPosition(pt);
		for (int i = 0; i < 16; i++) {
			double g = i * Math.TAU / 16 + t * 0.05;
			double h = 1.5 + 0.9 * Math.sin(t * 0.4 + i * 2.1);
			Vec3 b = pes.add(Math.cos(g) * 0.55, 0.03, Math.sin(g) * 0.55);
			Vec3 m = pes.add(Math.cos(g + 0.5) * 0.62, h * 0.55, Math.sin(g + 0.5) * 0.62);
			p.fita(b, m, 0.2, 0.16, cor, a * 0.55f, a * 0.45f);
			p.fita(m, pes.add(Math.cos(g + 1) * 0.36, h + 0.5, Math.sin(g + 1) * 0.36), 0.16, 0.01, claro, a * 0.45f, 0);
		}
	}

	// ------------------------------------------------------------------ camada escura

	@Override
	void sombra(Pincel p, float t, float pt) {
		float v = vivo(t);
		if (v <= 0.01f) {
			// O resto já apagou, mas as pedras ainda estão caindo
			if (tipo == Magia.SANTUARIO) pedras(p, t);
			return;
		}
		switch (tipo) {
			case VAZIO -> {
				// Antes de abrir, o chão já vai virando céu
				if (t < ABRE_V) {
					chao(p, 7 * fase(t, SILENCIO, NOME_V + 20) * v, 0x03040E, 0.9f, 0);
					return;
				}
				double r = raio * Pincel.suave((t - ABRE_V) / 9);
				float claro = fase(t, BRANCURA - 2, BRANCURA + 1) * some(t, VOLTA - 1, VOLTA + 3);
				float racha = fim < 0 ? 0 : fase(t, fim, fim + 22);
				cupula(p, r, Pincel.misturar(0x010108, 0xFFFFFF, claro), Pincel.misturar(0x050818, 0xDCE8FF, claro), fim < 0 ? 1 : v, 1, racha);
				if (fim < 0) chao(p, r, Pincel.misturar(0x03040E, 0xF2F6FF, claro), 0.95f, 0.95f);
				if (claro > 0.02f) {
					// No clarão tudo inverte: o buraco negro continua no centro do branco
					Vec3 o = nucleo(r);
					p.brilho(o, r * 0.30, 0x05060C, claro);
					p.brilho(o, r * 0.18, 0x000000, claro);
					informacao(p, t, r, claro);
				}
			}
			case PLENILUNIO -> Plenilunio.sombra(this, p, t, pt, v);
			case JARDIM -> {
				if (t < ABRE_J) {
					chao(p, (1.2 + 2.2 * fase(t, ESTALO, ABRE_J)) * fase(t, ESTALO, ESTALO + 5) * v, 0x030309, 0.96f, 0.4f);
					tentaculos(p, t, 2.6 * fase(t, ESTALO, ABRE_J), 7, 0.55, v);
					return;
				}
				float sobe = fase(t, ABRE_J, ABRE_J + 24);
				// Ao acabar, a sombra escorre de volta para o chão
				cupula(p, raio, 0x070A1C, 0x35488F, 0.97f, sobe * v, 0);
				chao(p, raio * Pincel.suave((t - ABRE_J) / 16) * v, 0x04050E, 0.96f, 0.96f);
				costelas(p, t, fase(t, ABRE_J + 6, ABRE_J + 46) * v, false);
				tentaculos(p, t, raio * Pincel.suave((t - ABRE_J) / 16), 16, 1.6, v);
				if (t > ONDA_J) onda(p, t - ONDA_J, v);
			}
			default -> {
				float ceu = fase(t, SINO, SINO + 26) * v;
				var cam = Minecraft.getInstance().gameRenderer.mainCamera().position();
				float perto = (float) Math.clamp((44 - cam.distanceTo(c)) / 10, 0, 1);
				if (ceu * perto > 0.01f) cupula(p, 48, 0x0B0002, 0x70090F, 0.9f * ceu * perto, 1, 0);
				ceuAberto(p, t, v * perto, Cortes.Camada.NEVOA);
				ceuAberto(p, t, v * perto, Cortes.Camada.MIOLO);
				chao(p, 46 * fase(t, SINO + 2, SOBE), 0x140003, 0.92f * v * Math.max(0.35f, perto), 0.92f * v * perto);
				piso(p, t, v);
				if (t > SOBE) pedras(p, t);
				// O ar foge do centro quando os cortes começam
				if (t > CORTES && t < CORTES + 30) for (int i = 0; i < 44; i++) {
					double g = i * 2.39996, d = 1.5 + 5 * Naiara.acaso(i, 81);
					Vec3 vai = new Vec3(Math.cos(g), 0, Math.sin(g));
					Cortes.varrer(p, c.add(vai.scale(d)), vai, t - CORTES - (float) Naiara.acaso(i, 82) * 8, 7 + 9 * Naiara.acaso(i, 83), i);
				}
			}
		}
	}

	private void tentaculos(Pincel p, float t, double r, int n, double alto, float v) {
		for (int k = 0; k < n; k++) {
			double a = k * 2.4;
			double d = (0.25 + 0.7 * ((k * 0.37) % 1)) * r;
			double h = alto * (1 + 0.8 * Math.sin(t * 0.09 + k * 1.7)) * v;
			if (h <= 0) continue;
			Vec3 b = c.add(Math.cos(a) * d, 0, Math.sin(a) * d);
			Vec3 m = b.add(Math.sin(t * 0.07 + k) * 0.3 * alto, h * 0.6, Math.cos(t * 0.08 + k) * 0.3 * alto);
			p.barra(b, m, 0.32 * alto, 0.17 * alto, 0x000000, 1, 1);
			p.barra(m, m.add(Math.sin(t * 0.1 + k) * 0.45 * alto, h * 0.5, Math.cos(t * 0.09 + k * 2) * 0.45 * alto), 0.17 * alto, 0.01, 0x000000, 1, 0.8f);
		}
	}

	/** Espinhaço gigante que se fecha sobre o jardim. Com "luz", desenha só o contorno aceso. */
	private void costelas(Pincel p, float t, float q, boolean luz) {
		if (q <= 0.01f) return;
		int pares = 7;
		Vec3 antes = null;
		for (int i = 0; i < pares; i++) {
			double z = -10 + i * 3.3;
			double larg = 10.5 * Math.sqrt(Math.max(0.1, 1 - Math.pow(z / 15, 2)));
			double alto = 9.5 * Math.sqrt(Math.max(0.1, 1 - Math.pow(z / 17, 2)));
			float qi = Math.clamp(q * 1.7f - i * 0.1f, 0f, 1f);
			for (int s = -1; s <= 1; s += 2) {
				Vec3 a = null;
				int n = 9;
				for (int k = 0; k <= n * qi; k++) {
					double h = (double) k / n;
					double ang = h * Math.PI * 0.5;
					Vec3 b = c.add(f.scale(z + Math.sin(h * 3) * 0.7)).add(l.scale(s * larg * Math.cos(ang))).add(0, alto * Math.sin(ang) - 0.2, 0);
					if (a != null) {
						double g0 = 0.62 - (h - 1.0 / n) * 0.28, g1 = 0.62 - h * 0.28;
						if (luz) p.fita(a.add(0, g0 * 0.6, 0), b.add(0, g1 * 0.6, 0), 0.16, 0.16, 0x6F8CFF, 0.5f * q, 0.5f * q);
						else p.barra(a, b, g0, g1, 0x05060F, 1, 1);
					}
					a = b;
				}
			}
			if (qi > 0.95f) {
				Vec3 v = c.add(f.scale(z)).add(0, alto, 0);
				if (!luz) {
					p.brilho(v, 1.1, 0x05060F, 1);
					p.barra(v, v.add(0, 1.5, 0).subtract(f.scale(0.8)), 0.34, 0.02, 0x05060F, 1, 1);
				}
				if (antes != null && !luz) p.barra(antes, v, 0.62, 0.62, 0x05060F, 1, 1);
				antes = v;
			}
		}
	}

	/** Segunda onda: um anel de espinhos varre o jardim. */
	private void onda(Pincel p, float s, float v) {
		for (int k = 0; k < 2; k++) {
			double r = (s - k * 12) * 0.62;
			if (r < 0.5 || r > raio) continue;
			int n = 26;
			for (int i = 0; i < n; i++) {
				double a = i * Math.TAU / n + k;
				Vec3 b = c.add(Math.cos(a) * r, 0, Math.sin(a) * r);
				double h = (2.2 + 1.3 * Math.sin(i * 2.7)) * v;
				p.barra(b, b.add(Math.cos(a) * 0.9, h, Math.sin(a) * 0.9), 0.42, 0.01, 0x000000, 1, 1);
			}
		}
	}

	/** Riscos de informação que cruzam o branco. */
	private void informacao(Pincel p, float t, double r, float a) {
		Random g = new Random(91);
		for (int i = 0; i < 90; i++) {
			double an = g.nextDouble() * Math.TAU, el = g.nextDouble() * 1.2;
			double q = (g.nextDouble() + t * 0.03) % 1;
			Vec3 b = esfera(r * 0.92, an, el), o = nucleo(r);
			p.barra(b.lerp(o, q * 0.8), b.lerp(o, Math.min(0.82, q * 0.8 + 0.06)), 0.03, 0.015, 0x10131E, 0, a * 0.8f);
		}
	}

	// ------------------------------------------------------------------ santuário de pedra

	/** Santuário original: templo de pedra e osso, com uma bocarra no lugar do altar. */
	private void templo(Pincel p, float t, float q) {
		double esc = 1.5;
		double treme = t < DE_PE ? Math.sin(t * 2.3) * 0.07 : 0;
		Vec3 lx = l.scale(esc), fx = f.scale(esc);
		Vec3 b = c.subtract(f.scale(19)).add(l.scale(treme)).add(0, -17 * (1 - q), 0);
		int pedra = 0x1B1216, claro = 0x35242A, osso = 0x9A8D7C, brasa = 0x6A0C14;
		for (int i = 0; i < 4; i++) caixa(p, b, lx, fx, 0, i * 0.5, 0, 5.6 - i * 0.6, 0.5, 3.9 - i * 0.45, i % 2 == 0 ? pedra : claro, esc);
		for (int s = -1; s <= 1; s += 2) {
			for (int k = 0; k < 3; k++) {
				double x = s * (3.4 - k * 1.1), z = 1.7 - k * 1.5;
				caixa(p, b, lx, fx, x, 2, z, 0.32, 4.4, 0.32, claro, esc);
				caixa(p, b, lx, fx, x, 2, z, 0.5, 0.35, 0.5, brasa, esc);
				caixa(p, b, lx, fx, x, 5.9, z, 0.5, 0.3, 0.5, brasa, esc);
			}
			// Costelas saindo dos lados, curvas como garras
			for (int k = 0; k < 6; k++) {
				Vec3 o = em(b, lx, fx, s * 4.3, 1.2 * esc, 1.8 - k * 0.8);
				Vec3 m = em(b, lx, fx, s * (6.3 + k * 0.12), (3.2 + (k % 3) * 0.4) * esc, 1.8 - k * 0.8);
				p.barra(o, m, 0.34, 0.24, osso, 1, 1);
				p.barra(m, em(b, lx, fx, s * 5.4, (5.4 + (k % 3) * 0.5) * esc, 1.8 - k * 0.8), 0.24, 0.015, osso, 1, 1);
			}
			// Chifres no alto
			Vec3 h0 = em(b, lx, fx, s * 1.7, 12.2 * esc, 0), h1 = em(b, lx, fx, s * 3.1, 13.4 * esc, 0.3);
			p.barra(h0, h1, 0.5, 0.34, osso, 1, 1);
			p.barra(h1, em(b, lx, fx, s * 2.7, 15.4 * esc, 0.9), 0.34, 0.02, osso, 1, 1);
		}
		// A bocarra: fundo preto, dentes em cima e embaixo
		caixa(p, b, lx, fx, 0, 2, -1.2, 2.3, 4.1, 1.2, 0x070002, esc);
		double abre = 0.35 * Math.sin(t * 0.09) + 0.35;
		for (int k = -5; k <= 5; k++) {
			double x = k * 0.42, cur = 0.09 * k * k * 0.25;
			Vec3 cimaD = em(b, lx, fx, x, (5.9 - cur) * esc, 0.12), baixoD = em(b, lx, fx, x, (2.1 + cur) * esc, 0.12);
			p.barra(cimaD, cimaD.add(0, -(1.5 - abre) * esc * (k % 2 == 0 ? 1 : 0.7), 0), 0.3, 0.015, osso, 1, 1);
			p.barra(baixoD, baixoD.add(0, (1.3 - abre) * esc * (k % 2 == 0 ? 0.75 : 1), 0), 0.3, 0.015, osso, 1, 1);
		}
		telhado(p, b, lx, fx, 6.2, 6, 4.1, 1.6, pedra, claro, esc);
		caixa(p, b, lx, fx, 0, 7.4, 0, 2.7, 1.5, 1.8, pedra, esc);
		telhado(p, b, lx, fx, 8.9, 4.3, 3, 1.5, pedra, claro, esc);
		caixa(p, b, lx, fx, 0, 10, 0, 1.7, 1.1, 1.2, claro, esc);
		telhado(p, b, lx, fx, 11, 2.9, 2.1, 1.5, pedra, claro, esc);
		for (int k = -7; k <= 7; k++) {
			Vec3 o = em(b, lx, fx, k * 0.76, 6.95 * esc, 4);
			p.barra(o, o.add(0, -1.1 - 0.4 * Math.abs(k % 2), 0), 0.2, 0.01, osso, 1, 1);
		}
		// Monte de crânios
		Random g = new Random(8);
		for (int i = 0; i < 34; i++) {
			double a = Math.PI * (0.06 + 0.88 * i / 33.0);
			double d = 5.3 + g.nextDouble() * 1.5;
			cranio(p, b, lx, fx, Math.cos(a) * d * 1.1, g.nextDouble() * 0.35, Math.sin(a) * d * 0.95, 0.34 + g.nextDouble() * 0.2, osso, esc);
		}
	}

	private static Vec3 em(Vec3 b, Vec3 l, Vec3 f, double x, double y, double z) {
		return b.add(l.x * x + f.x * z, y, l.z * x + f.z * z);
	}

	private static void cranio(Pincel p, Vec3 b, Vec3 l, Vec3 f, double x, double y, double z, double s, int cor, double esc) {
		caixa(p, b, l, f, x, y + s * 0.5, z, s, s * 1.5, s, cor, esc);
		caixa(p, b, l, f, x, y, z + s * 0.2, s * 0.65, s * 0.6, s * 0.7, Pincel.misturar(cor, 0, 0.25f), esc);
		for (int k = -1; k <= 1; k += 2) {
			Vec3 o = em(b, l, f, x + k * s * 0.45, (y + s * 1.15) * esc, z + s * 1.04);
			p.quad(o.add(l.scale(-s * 0.24)), 0xFF080203, o.add(l.scale(s * 0.24)), 0xFF080203, o.add(l.scale(s * 0.2)).add(0, s * 0.6, 0), 0xFF080203, o.add(l.scale(-s * 0.2)).add(0, s * 0.6, 0), 0xFF080203);
		}
	}

	private static void caixa(Pincel p, Vec3 b, Vec3 l, Vec3 f, double x, double y, double z, double mx, double alto, double mz, int cor, double esc) {
		Vec3[] v = new Vec3[8];
		for (int i = 0; i < 8; i++) v[i] = em(b, l, f, x + ((i & 1) == 0 ? -mx : mx), (y + ((i & 2) == 0 ? 0 : alto)) * esc, z + ((i & 4) == 0 ? -mz : mz));
		int fr = Pincel.cor(cor, 1), pe = Pincel.cor(Pincel.misturar(cor, 0, 0.45f), 1), la = Pincel.cor(Pincel.misturar(cor, 0, 0.35f), 1), to = Pincel.cor(Pincel.misturar(cor, 0xFF5040, 0.10f), 1);
		p.quad(v[0], la, v[1], la, v[3], la, v[2], la);
		p.quad(v[0], pe, v[4], pe, v[6], la, v[2], la);
		p.quad(v[1], pe, v[5], pe, v[7], la, v[3], la);
		p.quad(v[2], to, v[3], to, v[7], to, v[6], to);
		p.quad(v[4], pe, v[5], pe, v[7], fr, v[6], fr);
	}

	private static void telhado(Pincel p, Vec3 b, Vec3 l, Vec3 f, double y, double mx, double mz, double alto, int cor, int claro, double esc) {
		int n = 10;
		for (int s = -1; s <= 1; s += 2) {
			for (int i = 0; i < n; i++) {
				double u0 = -1 + 2.0 * i / n, u1 = -1 + 2.0 * (i + 1) / n;
				double h0 = 0.9 * u0 * u0 * u0 * u0, h1 = 0.9 * u1 * u1 * u1 * u1;
				Vec3 a0 = em(b, l, f, u0 * mx, (y + h0) * esc, s * mz), a1 = em(b, l, f, u1 * mx, (y + h1) * esc, s * mz);
				Vec3 t0 = em(b, l, f, u0 * mx * 0.7, (y + alto + h0 * 0.5) * esc, 0), t1 = em(b, l, f, u1 * mx * 0.7, (y + alto + h1 * 0.5) * esc, 0);
				int k0 = Pincel.cor(i % 2 == 0 ? cor : claro, 1), k1 = Pincel.cor(Pincel.misturar(cor, 0x6A0C14, 0.4f), 1);
				p.quad(a0, k0, a1, k0, t1, k1, t0, k1);
				int borda = Pincel.cor(0x5A0A10, 1);
				p.quad(a0, borda, a1, borda, a1.add(0, -0.22, 0), k0, a0.add(0, -0.22, 0), k0);
			}
		}
	}

	private static final int LADOS = 6;
	/** Lugar (direita e atrás), raio, altura e número de fatias de cada pedra. A primeira é o lugar do templo. */
	private static final double[][] PEDRAS = {{0, 19, 7, 23, 1}, {13.5, 13, 1.9, 12, 3}, {-13.5, 13.5, 2.0, 13.5, 3}, {17.5, 19, 2.4, 19, 4}, {-17.5, 18.5, 2.3, 17.5, 4}, {14.5, 27, 2.6, 27, 4}, {-15, 27, 2.7, 25, 4}};

	/** O céu se abre num corte só, atrás da pedra: a única fonte de luz do lugar. */
	private void ceuAberto(Pincel p, float t, float v, Cortes.Camada k) {
		if (t < SINO || v <= 0.01f) return;
		Vec3 o = c.subtract(f.scale(40)).add(0, 21, 0), u = l.scale(0.95).add(0, 0.31, 0).normalize();
		float abre = 0.28f * Pincel.suave((t - SINO) / 5) + 0.3f * fase(t, SINO + 20, DE_PE) + 0.5f * Pincel.suave((t - CORTES) / 4);
		double meio = 30 * Pincel.suave((t - SINO + 1) / 5);
		if (k == Cortes.Camada.LUZ) {
			for (int i = -3; i <= 3; i++) p.brilho(o.add(u.scale(i * 7)), 11 * (1 - 0.1 * Math.abs(i)), 0xC00812, 0.2f * abre * v);
			return;
		}
		Cortes.rasgo(p, o.subtract(u.scale(meio)), o.add(u.scale(meio)), 1.5 * abre, 1, 0.62 + 0.3 * abre, v, 41, k);
	}

	/** O chão já está todo riscado: linhas retas e finas que acendem com o sino e ficam brancas quando tudo é cortado. */
	private void piso(Pincel p, float t, float v) {
		float corre = Pincel.suave((t - SINO) / 30), acende = Math.max(0.25f * fase(t, SINO, SOBE), some(t, CORTES + 2, CORTES + 40) * fase(t, CORTES, CORTES + 1));
		if (corre <= 0) return;
		for (int i = 0; i < 21; i++) {
			double g = (i % 3) * 1.08 + (Naiara.acaso(i, 161) - 0.5) * 0.14 + 0.3, fora = ((i / 3) - 3 + (Naiara.acaso(i, 162) - 0.5) * 0.7) / 3.6 * raio;
			double meio = Math.sqrt(Math.max(1, raio * raio * 0.9 - fora * fora)) * corre, larg = (0.02 + 0.05 * Naiara.acaso(i, 163)) * v;
			Vec3 d = new Vec3(Math.cos(g), 0, Math.sin(g)), x = new Vec3(-d.z, 0, d.x), o = c.add(x.scale(fora)).add(0, 0.06, 0);
			int q = Pincel.cor(Cortes.brasa(0.16 + 0.7 * acende), 1), z = Pincel.cor(0xFF0A1E, 0), h = Pincel.cor(0xFF0A1E, 0.28f * acende);
			Vec3 a = o.subtract(d.scale(meio)), b = o.add(d.scale(meio)), w = x.scale(larg), y = x.scale(larg * 9);
			for (int e = -1; e <= 1; e += 2) p.quad(a, z, o, h, o.add(y.scale(e)), z, a, z);
			for (int e = -1; e <= 1; e += 2) p.quad(b, z, o, h, o.add(y.scale(e)), z, b, z);
			p.quad(a, q, o.subtract(w), q, b, q, o.add(w), q);
		}
	}

	private Vec3 lugar(int i) {
		return c.add(l.scale(PEDRAS[i][0])).subtract(f.scale(PEDRAS[i][1]));
	}

	/** O templo e as seis pedras, do mais longe para a mais perta da câmera. */
	private void pedras(Pincel p, float t) {
		int n = PEDRAS.length;
		int[] ordem = new int[n];
		for (int i = 0; i < n; i++) {
			int j = i;
			double d = lugar(i).distanceToSqr(p.cam);
			for (int m = i - 1; m >= 0 && lugar(ordem[m]).distanceToSqr(p.cam) < d; m--) {
				ordem[m + 1] = ordem[m];
				j = m;
			}
			ordem[j] = i;
		}
		for (int i = 0; i < n; i++) {
			if (ordem[i] > 0) pedra(p, ordem[i], t);
			else {
				// O templo fica inteiro o tempo todo e afunda de volta quando o domínio acaba
				float q = fase(t, SOBE, DE_PE) * (fim < 0 ? 1 : 1 - fase(t, fim + 3, fim + 36));
				if (t > SOBE && q > 0.01f) templo(p, t, q);
			}
		}
	}

	/** Altura do plano que separa as fatias "i - 1" e "i", num ponto da seção. Os planos são tortos; o do topo também. */
	private static double plano(int s, int i, int fatias, double alto, double raio, double x, double z) {
		if (i == 0) return 0;
		double h = alto * (i == fatias ? 1 : (i + (Naiara.acaso(s * 9 + i, 171) - 0.5) * 0.4) / fatias), lado = (i + s) % 2 == 0 ? 1 : -1;
		return h + lado * (0.16 + 0.34 * Naiara.acaso(s * 9 + i, 172)) * x + (Naiara.acaso(s * 9 + i, 173) - 0.5) * 0.4 * z;
	}

	/**
	 * Uma pedra lascada, em pé. Ela sobe inteira, com linhas finas acesas; no corte, aparece fatiada: cada pedaço escorrega para um lado e a
	 * face cortada brilha. Quando o domínio acaba, os pedaços caem.
	 */
	private void pedra(Pincel p, int s, float t) {
		double raio = PEDRAS[s][2], alto = PEDRAS[s][3];
		int fatias = (int) PEDRAS[s][4];
		float sai = SOBE + 20 + (s - 1) * 8, q = Pincel.suave((t - sai) / 46);
		if (q <= 0) return;
		float corta = Pincel.suave((t - CORTES - 3 - s * 1.5f) / 30), acesa = 0.5f * fase(t, sai + 20, DE_PE) + 0.5f * fase(t, NOME_S, CORTES - 6), cai = fim < 0 ? 0 : Math.max(0, t - fim - 2);
		Vec3 pe = lugar(s).add(0, -(alto + 3) * (1 - q), 0);
		// De cima para baixo nas que estão acima da câmera, de baixo para cima nas outras
		int meio = 0;
		for (int i = 1; i < fatias; i++) if (pe.y + plano(s, i, fatias, alto, raio, 0, 0) < p.cam.y) meio = i;
		for (int i = fatias - 1; i > meio; i--) fatia(p, s, i, fatias, raio, alto, pe, corta, acesa, cai, t);
		for (int i = 0; i <= meio; i++) fatia(p, s, i, fatias, raio, alto, pe, corta, acesa, cai, t);
	}

	private void fatia(Pincel p, int s, int i, int fatias, double raio, double alto, Vec3 pe, float corta, float acesa, double cai, float t) {
		double vai = i == 0 ? 0 : ((i + s) % 2 == 0 ? -1 : 1) * raio * (0.14 + 0.24 * Naiara.acaso(s * 9 + i, 174)) * corta, sobe = i * (0.1 + 0.022 * raio) * corta;
		double queda = i == 0 ? 0.05 * cai * cai : 0.05 * cai * cai * (0.7 + 0.6 * Naiara.acaso(s * 9 + i, 175));
		Vec3 o = pe.add(l.scale(vai * (1 + cai * 0.06))).add(0, sobe - queda, 0);
		Vec3[] b = new Vec3[LADOS], a = new Vec3[LADOS];
		Vec3 cb = o, ca = o;
		for (int j = 0; j < LADOS; j++) {
			double g = (j + 0.5 + (Naiara.acaso(s * 7 + j, 176) - 0.5) * 0.5) * Math.TAU / LADOS, r = raio * (0.86 + 0.24 * Naiara.acaso(s * 7 + j, 177));
			double r0 = r * (1 - 0.34 * i / fatias), r1 = r * (1 - 0.34 * (i + 1) / fatias);
			double x0 = Math.cos(g) * r0, z0 = Math.sin(g) * r0 * 0.62, x1 = Math.cos(g) * r1, z1 = Math.sin(g) * r1 * 0.62;
			b[j] = o.add(l.scale(x0)).add(f.scale(z0)).add(0, plano(s, i, fatias, alto, raio, x0, z0), 0);
			a[j] = o.add(l.scale(x1)).add(f.scale(z1)).add(0, plano(s, i + 1, fatias, alto, raio, x1, z1), 0);
			cb = cb.add(b[j].subtract(o).scale(1.0 / LADOS));
			ca = ca.add(a[j].subtract(o).scale(1.0 / LADOS));
		}
		Vec3 miolo = ca.lerp(cb, 0.5);
		float quente = corta * (0.62f + 0.38f * some(t, CORTES + 3, CORTES + 30));
		for (int j = 0; j < LADOS; j++) {
			int m = (j + 1) % LADOS;
			Vec3 n = b[m].subtract(b[j]).cross(a[j].subtract(b[j]));
			if (n.lengthSqr() < 1.0e-9) continue;
			n = n.normalize();
			if (n.dot(b[j].subtract(miolo)) < 0) n = n.scale(-1);
			if (n.dot(p.cam.subtract(b[j])) <= 0) continue;
			// Claro só na quina voltada para o corte do céu; o resto é quase preto, com o pé avermelhado pelo chão aceso
			float luz = (float) Math.clamp(0.5 * Math.abs(n.dot(l)) + 0.35 * Math.max(0, -n.dot(f)), 0, 1), tom = 0.5f + 0.5f * (float) Naiara.acaso(s * 7 + j, 178);
			int alta = Pincel.cor(Pincel.misturar(0x0E090E, 0x5A2029, luz * 0.8f * tom + 0.08f), 1), baixa = Pincel.cor(Pincel.misturar(0x0E090E, i == 0 ? 0x4A0A12 : 0x33141C, luz * 0.6f + (i == 0 ? 0.3f : 0.08f)), 1);
			p.quad(b[j], baixa, b[m], baixa, a[m], alta, a[j], alta);
			p.barra(b[j], a[j], 0.02 + raio * 0.008, 0.02 + raio * 0.006, 0x6A2A34, 1, 1);
			// Antes do corte, a linha; depois, a borda acesa das duas faces
			if (i > 0) p.barra(b[j], b[m], 0.02 + 0.012 * raio * (acesa + corta), 0.02 + 0.012 * raio * (acesa + corta), Cortes.brasa(0.1 + 0.5 * acesa + 0.4 * quente), 1, 1);
			if (i < fatias - 1 && corta > 0.02f) p.barra(a[j], a[m], 0.02 + 0.014 * raio * corta, 0.02 + 0.014 * raio * corta, Cortes.brasa(0.3 + 0.6 * quente), 1, 1);
		}
		// Tampas: só aparecem quando a fatia se solta
		for (int e = 0; e < 2; e++) {
			Vec3[] q = e == 0 ? b : a;
			Vec3 o1 = e == 0 ? cb : ca, n = q[2].subtract(q[0]).cross(q[4].subtract(q[0])).normalize();
			if (n.dot(o1.subtract(miolo)) < 0) n = n.scale(-1);
			if (n.dot(p.cam.subtract(o1)) <= 0 || e == 0 && i == 0) continue;
			boolean topo = e == 1 && i == fatias - 1;
			int fora = Pincel.cor(topo ? 0x3A161E : Cortes.brasa(0.18 + 0.4 * quente), 1), dentro = Pincel.cor(topo ? 0x1A0C12 : Cortes.brasa(0.05 + 0.25 * quente), 1);
			for (int j = 0; j < LADOS; j++) p.quad(o1, dentro, q[j], fora, q[(j + 1) % LADOS], fora, o1, dentro);
		}
	}

	/** Pedras soltas que pulam do chão enquanto as grandes sobem, e de novo quando elas são cortadas. */
	private void poeira(Pincel p, float t) {
		for (int i = 0; i < PEDRAS.length; i++) {
			float sai = i == 0 ? SOBE : SOBE + 20 + (i - 1) * 8;
			for (int k = 0; k < 2; k++) Cortes.lascas(p, lugar(i), PEDRAS[i][2] * 1.5, i == 0 ? 16 : 7, t - sai - k * 17, 34, i * 11 + k * 5, 1.6 + PEDRAS[i][2] * 0.5, Cortes.Camada.MIOLO);
			if (i > 0) Cortes.lascas(p, lugar(i).add(0, PEDRAS[i][3] * 0.35, 0), PEDRAS[i][2] * 1.9, 6, t - CORTES - 2, 60, i * 13, 1.4 + PEDRAS[i][2] * 0.5, Cortes.Camada.MIOLO);
		}
	}

	// ------------------------------------------------------------------ camada de luz

	@Override
	void luz(Pincel p, float t, float pt) {
		float v = vivo(t);
		if (v <= 0.01f) return;
		switch (tipo) {
			case VAZIO -> luzVazio(p, t, pt, v);
			case JARDIM -> luzJardim(p, t, pt, v);
			case PLENILUNIO -> Plenilunio.luz(this, p, t, pt, v);
			default -> luzSantuario(p, t, pt, v);
		}
	}

	private void anelChao(Pincel p, double r, double larg, int cor, float a) {
		p.anel(c.add(0, 0.09, 0), X, Z, r, r + larg, cor, a, 0, 0, Math.TAU);
	}

	private void luzSantuario(Pincel p, float t, float pt, float v) {
		Entity e = quem();
		if (e != null) Cortes.aura(p, e.getPosition(pt), t, 1 + 0.7 * fase(t, SINO, DE_PE), fase(t, 4, 24) * some(t, CORTES + 6, CORTES + 30) * v, false);
		// O sino: duas ondas desiguais que correm pelo chão
		if (t > SINO && t < SINO + 46) for (int k = 0; k < 2; k++) {
			float s = t - SINO - k * 8;
			if (s < 0) continue;
			double r = Pincel.suave(s / 34) * raio;
			p.onda(c.add(0, 0.09 + k * 0.02, 0), X, Z, r, r + 0.8, k == 0 ? 0xFF6A60 : 0xC00A18, some(s, 4, 32) * v * 0.8f, 0);
		}
		float perto = (float) Math.clamp((44 - p.cam.distanceTo(c)) / 10, 0, 1);
		if (t > SINO) {
			ceuAberto(p, t, v * perto, Cortes.Camada.LUZ);
			// Cinza acesa que sobe devagar
			for (int i = 0; i < 46; i++) {
				double a = i * 2.39996, d = raio * Math.sqrt((i + 0.5) / 46), h = (t * 0.009 + i * 0.137) % 1;
				Vec3 q = c.add(Math.cos(a + h) * d, h * 11, Math.sin(a + h) * d);
				p.fita(q, q.add(0.04, 0.22, 0.02), 0.008, 0.035, 0xFF3A28, 0, (float) Math.sin(h * Math.PI) * 0.8f * v);
			}
		}
		if (t > SOBE) {
			float q = fase(t, SOBE, DE_PE) * v;
			Vec3 boca = c.subtract(f.scale(17.2)).add(0, 6 - 17 * (1 - q), 0);
			p.brilho(boca, 5.2, 0xC00C14, 0.5f * q * (0.8f + 0.2f * (float) Math.sin(t * 0.2)));
			p.brilho(boca, 2.2, 0xFF6040, 0.35f * q);
		}
		if (t > CORTES) {
			float s = t - CORTES;
			for (int k = 0; k < 2; k++) {
				double r = Pincel.suave((s - k * 4) / 26) * raio * 1.7;
				if (s > k * 4) p.onda(c.add(0, 0.1 + k * 0.02, 0), X, Z, r, r + 1.1, k == 0 ? 0xFF8078 : 0xC00A18, some(s, 4, 26) * (k == 0 ? 0.9f : 0.6f) * v, 0);
			}
			if (fim < 0) cortesLongos(p, t, Cortes.Camada.LUZ);
		}
	}

	/** Cortes longos que atravessam a área inteira, em levas que vão ficando mais cheias. */
	private void cortesLongos(Pincel p, float t, Cortes.Camada k) {
		// Primeiro se veem as pedras fatiadas; só depois a área inteira é cortada
		if (t < CORTES + 16) return;
		// Anel de corte que se abre no primeiro golpe e continua girando no alto, em volta do templo
		float abre = Pincel.suave((t - CORTES - 16) / 24);
		Cortes.anelAberto(p, c, 2 + (raio * 0.92 - 2) * abre, 1.5 + raio * 0.3 * abre, 0.12, t * 0.05, 1, 1, k);
		Cortes.trilha(p, c.add(0, raio * 0.2 * abre + 1, 0), new Vec3(1, 0.16, 0).normalize(), new Vec3(0, -0.14, 1).normalize(), raio * 0.7 * abre, -t * 0.07, 4.2, 0.06, 0.9f, 0.9, k);
		int cheias = 3 + (int) Math.min(2, (t - CORTES) / 45);
		for (int onda = 0; onda < 2; onda++) {
			float s = t + onda * 5;
			Random g = new Random((long) (s / 10) * 17L + onda);
			for (int i = 0; i < cheias; i++) {
				double a = g.nextDouble() * Math.TAU, d = (0.25 + 0.6 * g.nextDouble()) * raio;
				Vec3 o = c.add(Math.cos(a) * d, 1.5 + g.nextDouble() * 6, Math.sin(a) * d);
				Vec3 dir = new Vec3(g.nextGaussian(), g.nextGaussian() * 0.7, g.nextGaussian()).normalize();
				Cortes.fio(p, o, dir, 17 + g.nextDouble() * 15, 0.1, s % 10 - i * 0.8f, 9, 1, k);
			}
		}
		// O chão também é cortado: sulcos retos que abrem quentes e esfriam
		for (int i = 0; i < 9; i++) {
			float s = (t + i * 5.3f) % 46;
			Random g = new Random((long) ((t + i * 5.3f) / 46) * 31L + i * 7L);
			double a = g.nextDouble() * Math.TAU, d = (0.15 + 0.75 * g.nextDouble()) * raio, vai = g.nextDouble() * Math.TAU, comp = 5 + g.nextDouble() * 6;
			Vec3 o = c.add(Math.cos(a) * d, 0.1, Math.sin(a) * d);
			Cortes.Sulco sulco = new Cortes.Sulco(0.075);
			for (int j = 0; j <= 8; j++) sulco.ponto(o.add(Math.cos(vai) * comp * (j / 8.0 - 0.5), 0, Math.sin(vai) * comp * (j / 8.0 - 0.5)), j * 0.3f);
			sulco.desenhar(p, s, 42, k);
			if (k == Cortes.Camada.MIOLO) Cortes.lascas(p, o, 1.6, 4, s, 30, i * 9, 1.6, k);
		}
	}

	private Vec3 nucleo(double r) {
		return c.add(f.scale(r * 0.62)).add(0, r * 0.5, 0);
	}

	private void luzVazio(Pincel p, float t, float pt, float v) {
		if (t < ABRE_V) {
			aura(p, t, pt, 0x3F8CFF, 0xCFE6FF, fase(t, 4, 24) * some(t, ABRE_V - 4, ABRE_V) * v);
			Entity e = quem();
			if (e == null) return;
			float q = fase(t, SILENCIO, NOME_V + 30) * v;
			Vec3 pes = e.getPosition(pt);
			for (int i = 0; i < 70; i++) {
				double a = i * 2.39996, d = 6.6 * Math.sqrt((i + 0.5) / 70);
				float luz = (float) (0.5 + 0.5 * Math.sin(t * 0.15 + i));
				if (d < 7 * q) p.brilho(c.add(Math.cos(a) * d, 0.08, Math.sin(a) * d), 0.06 + 0.05 * luz, i % 4 == 0 ? 0x9FC4FF : 0xFFFFFF, luz * q);
			}
			for (int k = 0; k < 3; k++) {
				double h = (t * 0.02 + k / 3.0) % 1;
				anelChao(p, 7 * (1 - h) * q, 0.14, 0x8FC0FF, (float) h * 0.6f * q);
			}
			// Na ponta dos dedos, o espaço se dobra
			Vec3 dedo = pes.add(f.scale(0.62)).add(l.scale(0.1)).add(0, 1.5, 0);
			float aperta = fase(t, NOME_V, ABRE_V);
			double r = 0.035 + 0.05 * q + 0.035 * aperta;
			p.brilho(dedo, r * 3.4, 0x4F8CFF, 0.4f * q);
			p.brilho(dedo, r, 0xFFFFFF, q);
			for (int k = 0; k < 4; k++) {
				Vec3[] b = Pincel.base(new Vec3(Math.sin(k * 2.1 + t * 0.05), Math.cos(k * 1.3 + t * 0.04), Math.sin(k * 3.7)).normalize());
				p.anel(dedo, b[0], b[1], r * (1.8 + k * 0.5), r * (2.0 + k * 0.5), 0xBFDCFF, q * 0.8f, q * 0.2f, t * 0.2 * (k % 2 == 0 ? 1 : -1), Math.TAU * 0.8);
			}
			// Linhas do mundo sendo sugadas para o ponto
			for (int i = 0; i < 24; i++) {
				double h = (t * 0.045 + i * 0.17) % 1;
				double a = i * 2.39996, el = Math.asin(((i * 0.37) % 1) * 1.6 - 0.8);
				Vec3 d = new Vec3(Math.cos(a) * Math.cos(el), Math.sin(el), Math.sin(a) * Math.cos(el));
				double r0 = 3.4 * (1 - h) + 0.15;
				p.fita(dedo.add(d.scale(r0 + 0.5)), dedo.add(d.scale(r0)), 0.005, 0.025, 0xCFE4FF, 0, aperta * (float) h * v);
			}
			return;
		}
		double r = raio * Pincel.suave((t - ABRE_V) / 9);
		float claro = fase(t, BRANCURA - 2, BRANCURA + 1) * some(t, VOLTA - 1, VOLTA + 3);
		float a = v * (1 - claro);
		if (t < ABRE_V + 16) anelChao(p, r * 1.05, 1.6, 0xE0F0FF, some(t, ABRE_V, ABRE_V + 16));
		if (a <= 0.02f) return;
		// Mergulho no infinito: riscos de luz passando em alta velocidade
		float veloz = some(t, ABRE_V + 14, ABRE_V + 52) + fase(t, CORRE - 6, CORRE + 8) * some(t, BRANCURA, BRANCURA + 1);
		if (veloz > 0.02f) {
			Random g = new Random(12);
			for (int i = 0; i < 150; i++) {
				double an = g.nextDouble() * Math.TAU, d = 2.2 + g.nextDouble() * (r * 0.72), fase = g.nextDouble();
				double h = (fase + t * (0.05 + g.nextDouble() * 0.05)) % 1;
				Vec3 eixo = c.add(0, 2.5, 0).add(l.scale(Math.cos(an) * d)).add(0, Math.sin(an) * d, 0);
				if (eixo.y < c.y) continue;
				Vec3 q = eixo.add(f.scale(r * 0.8 - h * r * 1.6));
				p.fita(q, q.add(f.scale(2.6)), 0.05, 0.01, i % 3 == 0 ? 0x8FB8FF : i % 5 == 0 ? 0xD9A8FF : 0xFFFFFF, veloz * a * (float) Math.sin(h * Math.PI), 0);
			}
		}
		ceuVazio(p, t, r, a * (1 - veloz * 0.6f));
		buraco(p, t, r, a);
		Astros.cadentes(p, c, r * 0.93, t, a, 5, 0xBFD8FF);
	}

	private void ceuVazio(Pincel p, float t, double r, float a) {
		Random g = new Random(4);
		for (int i = 0; i < 280; i++) {
			double an = g.nextDouble() * Math.TAU + t * 0.0014, el = Math.asin(g.nextDouble());
			double tam = 0.04 + g.nextDouble() * g.nextDouble() * 0.17;
			float luz = (float) (0.45 + 0.55 * Math.sin(t * 0.08 + i));
			p.brilho(esfera(r * 0.96, an, el), tam, i % 5 == 0 ? 0x9FC4FF : i % 7 == 0 ? 0xFFD0F0 : 0xFFFFFF, luz * a);
		}
		for (int i = 0; i < 80; i++) {
			double an = g.nextDouble() * Math.TAU, d = Math.sqrt(g.nextDouble()) * r * 0.95;
			p.brilho(c.add(Math.cos(an) * d, 0.09, Math.sin(an) * d), 0.05 + g.nextDouble() * 0.06, 0x9FC4FF, 0.7f * a);
		}
		// Galáxias em espiral ao longe
		for (int k = 0; k < 3; k++) {
			Vec3 o = esfera(r * 0.88, Math.atan2(f.z, f.x) + 0.62 + k * 2.05, 0.62 - 0.14 * k);
			Vec3 n = c.subtract(o).normalize().add(0, 0.8, 0.3 * k).normalize();
			Astros.galaxia(p, o, n, r * (k == 1 ? 0.34 : 0.2), a, -t * 0.006 + k);
		}
		for (int i = 0; i < 16; i++) p.brilho(esfera(r * 0.9, i * 0.52 + 0.4, 0.35 + 0.28 * Math.sin(i * 1.9)), 3.6, i % 3 == 0 ? 0x5A2FA0 : i % 3 == 1 ? 0x1F4FB0 : 0x2A8AA8, 0.15f * a);
	}

	/** O centro do vazio. Até o segundo impacto ele é um ponto distante; depois se abre inteiro. */
	private void buraco(Pincel p, float t, double r, float a) {
		double esc = 0.34 + 0.66 * Pincel.suave((t - OLHO) / 14) + 0.5 * fase(t, CORRE, BRANCURA);
		Vec3 o = nucleo(r);
		Vec3 olha = c.add(0, 1.6, 0).subtract(o).normalize();
		Vec3[] b = Pincel.base(olha.add(0, 1.15, 0).normalize());
		Vec3[] face = Pincel.base(olha);
		double u = r * esc;
		p.brilho(o, u * 0.42, 0x4F86FF, 0.4f * a);
		// Disco de acreção em fios, cada raio com a sua velocidade
		for (int k = 0; k < 13; k++) {
			double r0 = u * (0.135 + k * 0.017);
			double gira = t * (0.16 - k * 0.0085);
			for (int s = 0; s < 3; s++) {
				p.anel(o, b[0], b[1], r0, r0 + u * 0.013, k < 4 ? 0xFFFFFF : k < 8 ? 0xBFD8FF : 0x6F9CFF, (0.95f - k * 0.055f) * a, 0.15f * a, gira + s * Math.TAU / 3 + k * 0.7, Math.TAU * (0.2 + 0.1 * ((k * 0.61 + s * 0.37) % 1)));
			}
		}
		// Anel de fótons, sempre de frente
		p.anel(o, face[0], face[1], u * 0.112, u * 0.128, 0xFFFFFF, a, 0.3f * a, 0, Math.TAU);
		p.anel(o, face[0], face[1], u * 0.128, u * 0.17, 0x9FC4FF, 0.5f * a, 0, 0, Math.TAU);
		for (int i = 0; i < 30; i++) {
			double an = i * Math.TAU / 30 + t * 0.03, longe = u * (0.42 + 0.1 * Math.sin(i * 2.7 + t * 0.05));
			p.fita(Pincel.ponto(o, b[0], b[1], u * 0.33, an), Pincel.ponto(o, b[0], b[1], longe, an + 0.35), 0.09, 0.01, 0xBFD8FF, 0.5f * a, 0);
		}
		if (t > OLHO && t < OLHO + 34) {
			double q = Pincel.suave((t - OLHO) / 30) * r * 1.3;
			p.anel(o, face[0], face[1], q, q + 0.9, 0xE8F2FF, some(t, OLHO, OLHO + 32) * a, 0, 0, Math.TAU);
			anelChao(p, q, 0.8, 0x9FC8FF, some(t, OLHO, OLHO + 32) * a);
		}
	}

	@Override
	void sombraDepois(Pincel p, float t, float pt) {
		if (tipo == Magia.JARDIM && t > ABRE_J && fim < 0) {
			Vec3 lua = c.add(f.scale(9)).add(0, 11.5, 0);
			Naiara.lua(p, lua, 1.55, p.cam.subtract(lua).normalize().add(l.scale(1.2)).normalize(), 0.06, fase(t, ABRE_J + 10, ABRE_J + 40), t * 0.003, 32);
		}
		if (tipo == Magia.PLENILUNIO) {
			Plenilunio.depois(this, p, t, pt, vivo(t));
			return;
		}
		if (tipo == Magia.VAZIO && t >= ABRE_V && fim < 0) {
			// Planeta e lua do outro lado do céu, apagados no clarão
			float vivo = Pincel.suave((t - ABRE_V - 6) / 20) * (1 - fase(t, BRANCURA - 2, BRANCURA + 1) * some(t, VOLTA - 1, VOLTA + 3));
			double q = raio * Pincel.suave((t - ABRE_V) / 9), g = Math.atan2(f.z, f.x);
			Astros.saturno(p, esfera(q * 0.84, g - 1.15 + t * 0.0004, 0.42), q * 0.13, new Vec3(0.35, 1, 0.25), f.add(0, 0.5, 0).normalize(), vivo, t);
			Naiara.lua(p, esfera(q * 0.86, g + 0.95, 0.72), q * 0.055, f.add(0, 0.4, 0).normalize(), 0.05, vivo, t * 0.003, 32);
		}
		// O miolo do buraco negro é preto de verdade, por cima da luz
		if (tipo == Magia.SANTUARIO) {
			Entity e = quem();
			if (e != null) Cortes.aura(p, e.getPosition(pt), t, 1 + 0.7 * fase(t, SINO, DE_PE), fase(t, 4, 24) * some(t, CORTES + 6, CORTES + 30) * vivo(t), true);
			if (t > SOBE && fim < 0) poeira(p, t);
			if (t > CORTES && fim < 0) cortesLongos(p, t, Cortes.Camada.MIOLO);
		}
		if (tipo != Magia.VAZIO || t < ABRE_V || fim >= 0) return;
		double r = raio * Pincel.suave((t - ABRE_V) / 9);
		double esc = 0.34 + 0.66 * Pincel.suave((t - OLHO) / 14) + 0.5 * fase(t, CORRE, BRANCURA);
		Vec3 o = nucleo(r);
		Vec3[] face = Pincel.base(c.add(0, 1.6, 0).subtract(o).normalize());
		p.disco(o, face[0], face[1], r * esc * 0.111, 0x000000, 1, 1);
	}

	private void luzJardim(Pincel p, float t, float pt, float v) {
		aura(p, t, pt, 0x24386E, 0x7F98F0, fase(t, 2, 14) * some(t, ABRE_J, ABRE_J + 20) * v);
		if (t < ABRE_J) {
			if (t > ESTALO) for (int k = 0; k < 3; k++) {
				float s = t - ESTALO - k * 14;
				if (s > 0) anelChao(p, Pincel.suave(s / 22) * 4.5, 0.25, 0x6F8CFF, some(s, 2, 22) * v);
			}
			return;
		}
		float ab = fase(t, ABRE_J, ABRE_J + 24) * v;
		if (t < ABRE_J + 30) {
			double r = Pincel.suave((t - ABRE_J) / 18) * raio;
			anelChao(p, r, 1.4, 0x9FB4FF, some(t, ABRE_J + 4, ABRE_J + 28) * v);
		}
		p.anel(c.add(0, 0.08, 0), X, Z, raio * 0.97, raio, 0x5A78E0, 0, 0.6f * ab, 0, Math.TAU);
		for (int k = 0; k < 5; k++) {
			double q = (t * 0.012 + k / 5.0) % 1;
			anelChao(p, raio * q, 0.22, 0x5F7CF0, 0.8f * (float) (1 - q) * ab);
		}
		for (int k = 0; k < 12; k++) p.brilho(esfera(raio * 0.88, k * Math.TAU / 12 + t * 0.002, 0.1), 4.2, 0x4A66D8, 0.2f * ab);
		// Lua fria no alto, recortando as costelas
		Vec3 lua = c.add(f.scale(9)).add(0, 11.5, 0);
		p.brilho(lua, 5.5, 0x3F5ED0, 0.35f * ab);
		costelas(p, t, fase(t, ABRE_J + 6, ABRE_J + 46) * v, true);
		Random g = new Random(17);
		for (int i = 0; i < 26; i++) {
			Vec3 q = esfera(raio * 0.93, g.nextDouble() * Math.TAU, 0.08 + g.nextDouble() * 0.6);
			double pisca = Math.max(0, Math.sin(t * 0.05 + g.nextDouble() * 6)) * (1 + fase(t, ONDA_J, ONDA_J + 6) * 0.6);
			Vec3 lado = q.subtract(c).cross(CIMA).normalize().scale(0.28);
			for (int s = -1; s <= 1; s += 2) p.fita(q.add(lado.scale(s)).add(0, -0.05, 0), q.add(lado.scale(s * 2.1)).add(0, 0.09, 0), 0.14 * pisca, 0.03 * pisca, t > ONDA_J ? 0xFFC0B8 : 0xC8D6FF, ab, ab);
		}
		if (t > ONDA_J) anelChao(p, (t - ONDA_J) * 0.62, 0.7, 0x8FA8FF, some(t, ONDA_J, ONDA_J + 30) * v);
	}
}
