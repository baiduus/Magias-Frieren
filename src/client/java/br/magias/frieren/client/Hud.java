package br.magias.frieren.client;

import br.magias.frieren.Anexos;
import br.magias.frieren.DadosMago;
import br.magias.frieren.Itens;
import br.magias.frieren.Magia;
import br.magias.frieren.MagiasFrieren;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;

/** Painel de mana no canto inferior esquerdo. */
final class Hud {
	private static final Identifier IMPACTO = MagiasFrieren.id("textures/gui/impacto.png");
	private static final Identifier PAINEL = MagiasFrieren.id("textures/gui/painel.png");
	static final int[] RECARGA = new int[Magia.TODAS.length];
	static final int[] RECARGA_TOTAL = new int[Magia.TODAS.length];
	private static float manaVisivel = 100;
	private static float presenca;

	private Hud() {
	}

	static Identifier icone(Magia m) {
		return MagiasFrieren.id("textures/gui/magia/" + m.id + ".png");
	}

	static void iniciar() {
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, MagiasFrieren.id("mana"), Hud::desenhar);
		HudElementRegistry.attachElementBefore(VanillaHudElements.HOTBAR, MagiasFrieren.id("tela"), Hud::tela);
		HudElementRegistry.addLast(MagiasFrieren.id("cena"), Hud::cena);
	}

	static void tick(Minecraft mc) {
		for (int i = 0; i < RECARGA.length; i++) if (RECARGA[i] > 0) RECARGA[i]--;
		LocalPlayer p = mc.player;
		if (p == null) return;
		boolean jujutsu = feiticeiro(p);
		manaVisivel += (Anexos.dados(p).reserva(jujutsu) - manaVisivel) * 0.25f;
		boolean mostrar = Itens.cajadoNaMao(p) != null || jujutsu || Anexos.tem(p, Anexos.VOANDO);
		presenca = Math.clamp(presenca + (mostrar ? 0.15f : -0.1f), 0f, 1f);
	}

	static boolean feiticeiro(LocalPlayer p) {
		return Itens.cajadoNaMao(p) == null && Anexos.dados(p).estilo() > 0;
	}

	/** Efeitos de tela inteira: vinheta, clarão e quadro de impacto. */
	private static void tela(GuiGraphicsExtractor g) {
		int w = g.guiWidth();
		int h = g.guiHeight();
		if (Tremor.vinheta() > 0) {
			int cheio = Pincel.cor(Tremor.corVinheta(), Tremor.vinheta());
			int zero = Pincel.cor(Tremor.corVinheta(), 0);
			g.fillGradient(0, 0, w, h / 3, cheio, zero);
			g.fillGradient(0, h - h / 3, w, h, zero, cheio);
		}
		if (Tremor.clarao() > 0) g.fill(0, 0, w, h, Pincel.cor(Tremor.corClarao(), Tremor.clarao()));
		if (Tremor.quadro() > 0.4f) {
			// Três desenhos seguidos, um por tick: preto riscado de branco, o negativo dele e as pontas em vermelho
			int quadro = Tremor.quadro() > 0.9f ? 0 : Tremor.quadro() > 0.6f ? 1 : 2;
			if (quadro < 2) g.fill(0, 0, w, h, quadro == 0 ? 0xFF05030A : 0xFFF8F4EE);
			pontas(g, w, h, quadro == 0 ? 0xFFFFFFFF : quadro == 1 ? 0xFF05030A : 0xE0D8101C, quadro);
			if (quadro == 1) {
				int t = (int) (Math.max(w, h) * 1.5);
				g.pose().pushMatrix();
				g.pose().translate(w / 2f, h / 2f);
				g.pose().rotate((float) Math.toRadians(Tremor.giroQuadro()));
				g.blit(GuiPipeline.TEXTURED, IMPACTO, -t / 2, -t / 2, 0, 0, t, t, 256, 256, 256, 256);
				g.pose().popMatrix();
			}
		}
	}

	/** Pontas que vêm da borda da tela e afinam até perto do centro. */
	private static void pontas(GuiGraphicsExtractor g, int w, int h, int cor, int quadro) {
		int longe = (int) Math.hypot(w, h) / 2 + 4;
		for (int i = 0; i < 46; i++) {
			double a = Naiara.acaso(i + quadro * 50, 121), dentro = 0.24 + 0.4 * Naiara.acaso(i + quadro * 50, 122) + (quadro == 2 ? 0.2 : 0);
			float grossa = (float) (h * (0.012 + 0.05 * Math.pow(Naiara.acaso(i + quadro * 50, 123), 3)));
			g.pose().pushMatrix();
			g.pose().translate(w / 2f, h / 2f);
			g.pose().rotate((float) (Math.TAU * (i + a) / 46 + Math.toRadians(Tremor.giroQuadro())));
			// Retângulos cada vez mais finos formam a ponta
			for (int k = 0; k < 7; k++) {
				int de = (int) (longe * (dentro + (1 - dentro) * k / 7)), ate = (int) (longe * (dentro + (1 - dentro) * (k + 1) / 7)), meia = Math.max(1, Math.round(grossa * (k + 1) / 7));
				g.fill(de, -meia, ate, meia, cor);
			}
			g.pose().popMatrix();
		}
	}

	/** Barra sob a mira enquanto uma técnica é segurada, com uma marca para cada variante. */
	private static void carga(GuiGraphicsExtractor g, LocalPlayer p, float pt) {
		EfeitosJujutsu.Segurar s = Visual.segurando(p.getId());
		if (s == null) return;
		float t = s.carga(s.idade + pt);
		int total = s.m.nivelSegurar(2), larg = 64, x = g.guiWidth() / 2 - larg / 2, y = g.guiHeight() / 2 + 14;
		int v = s.m.variante((int) t);
		g.fill(x - 1, y - 1, x + larg + 1, y + 4, 0xB0100A20);
		g.fill(x, y, x + Math.round(larg * Math.clamp(t / total, 0f, 1f)), y + 3, 0xFF000000 | (v == 2 ? 0xFFFFFF : s.m.cor));
		int marca = x + larg * s.m.nivelSegurar(1) / total;
		g.fill(marca, y - 1, marca + 1, y + 4, v >= 1 ? 0xFFFFFFFF : 0xA0FFFFFF);
	}

	/** Faixas de cinema e o nome do domínio, na hora em que ele é dito. */
	private static void cena(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null) return;
		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		carga(g, mc.player, pt);
		int w = g.guiWidth();
		int h = g.guiHeight();
		int alto = Math.round(h * 0.14f * Cinematica.faixas(pt));
		if (alto > 0) {
			g.fill(0, 0, w, alto, 0xFF000000);
			g.fill(0, h - alto, w, h, 0xFF000000);
		}
		Dominio d = Visual.dominioPerto(mc.player.position());
		if (d == null) return;
		Dominio.Legenda l = d.legenda(d.idade + pt);
		if (l == null) return;
		int a = (int) (255 * l.alfa());
		if (a < 8) return;
		escrever(g, mc, l.kanji(), w / 2f, h * 0.60f, 3.2f + l.cresce() * 0.25f, (a << 24) | 0xFFFFFF);
		escrever(g, mc, l.nome().getString(), w / 2f, h * 0.60f + 32, 1.15f, (a << 24) | l.cor());
	}

	private static void escrever(GuiGraphicsExtractor g, Minecraft mc, String texto, float x, float y, float escala, int cor) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(escala, escala);
		g.text(mc.font, texto, -mc.font.width(texto) / 2, 0, cor, true);
		g.pose().popMatrix();
	}

	private static void desenhar(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer p = mc.player;
		if (p == null || presenca <= 0 || p.isSpectator()) return;
		DadosMago d = Anexos.dados(p);
		boolean jujutsu = feiticeiro(p);
		Magia m = d.escolhida(jujutsu);
		int x = 6 - Math.round((1 - Pincel.suave(presenca)) * 170);
		int y = g.guiHeight() - 41;

		g.blit(GuiPipeline.TEXTURED, PAINEL, x, y, 0, 0, 160, 40, 160, 40);
		g.blit(GuiPipeline.TEXTURED, icone(m), x + 8, y + 8, 0, 0, 24, 24, 32, 32, 32, 32);
		int i = m.ordinal();
		if (RECARGA[i] > 0 && RECARGA_TOTAL[i] > 0) {
			int alto = Math.round(24f * RECARGA[i] / RECARGA_TOTAL[i]);
			g.fill(x + 8, y + 32 - alto, x + 32, y + 32, 0xB0100A20);
		}

		// Nomes compridos encolhem para não passar por cima do nível
		float cabe = Math.min(1, 90f / Math.max(1, mc.font.width(m.nome())));
		g.pose().pushMatrix();
		g.pose().translate(x + 42, y + 6 + (1 - cabe) * 4);
		g.pose().scale(cabe, cabe);
		g.text(mc.font, m.nome(), 0, 0, 0xFF000000 | Pincel.misturar(m.cor, 0xFFFFFF, 0.45f), true);
		g.pose().popMatrix();
		String nivel = String.valueOf(d.nivel());
		g.text(mc.font, nivel, x + 150 - mc.font.width(nivel), y + 6, 0xFFF2DFA0, true);

		int larg = 108;
		int cheio = Math.round(larg * Math.clamp(manaVisivel / d.manaMaxima(), 0f, 1f));
		int bx = x + 42;
		int by = y + 18;
		g.fill(bx, by, bx + larg, by + 8, 0xFF120C22);
		if (cheio > 0) {
			g.fillGradient(bx, by, bx + cheio, by + 8, jujutsu ? 0xFF7FD0FF : 0xFF9FD8FF, jujutsu ? 0xFF1F3FC8 : 0xFF6B4DE0);
			g.fill(bx, by + 1, bx + cheio, by + 2, 0x80FFFFFF);
			g.fill(bx + cheio - 1, by, bx + cheio, by + 8, 0xFFFFFFFF);
		}
		// Marca do custo da magia escolhida
		var cajado = Itens.cajadoNaMao(p);
		if (cajado != null || jujutsu) {
			int marca = bx + Math.round(larg * Math.min(1, m.custo * (jujutsu ? 1 : cajado.custo) / d.manaMaxima()));
			g.fill(marca, by, marca + 1, by + 8, 0xC0FFE08A);
		}
		if (Anexos.tem(p, Anexos.INFINITO)) g.outline(bx - 1, by - 1, larg + 2, 10, 0xFF9FE0FF);
		int xp = Math.round(larg * Math.clamp(d.xp() / d.xpNecessaria(), 0f, 1f));
		g.fill(bx, y + 29, bx + larg, y + 31, 0xFF120C22);
		g.fill(bx, y + 29, bx + xp, y + 31, 0xFFE9C46A);
	}
}
