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
	}

	static void tick(Minecraft mc) {
		for (int i = 0; i < RECARGA.length; i++) if (RECARGA[i] > 0) RECARGA[i]--;
		LocalPlayer p = mc.player;
		if (p == null) return;
		manaVisivel += (Anexos.dados(p).mana() - manaVisivel) * 0.25f;
		boolean mostrar = Itens.cajadoNaMao(p) != null || Anexos.tem(p, Anexos.VOANDO);
		presenca = Math.clamp(presenca + (mostrar ? 0.15f : -0.1f), 0f, 1f);
	}

	private static void desenhar(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer p = mc.player;
		if (p == null || presenca <= 0 || p.isSpectator()) return;
		DadosMago d = Anexos.dados(p);
		Magia m = Magia.de(d.magia());
		int x = 6 - Math.round((1 - Pincel.suave(presenca)) * 170);
		int y = g.guiHeight() - 46;

		g.blit(GuiPipeline.TEXTURED, PAINEL, x, y, 0, 0, 160, 40, 160, 40);
		g.blit(GuiPipeline.TEXTURED, icone(m), x + 8, y + 8, 0, 0, 24, 24, 32, 32, 32, 32);
		int i = m.ordinal();
		if (RECARGA[i] > 0 && RECARGA_TOTAL[i] > 0) {
			int alto = Math.round(24f * RECARGA[i] / RECARGA_TOTAL[i]);
			g.fill(x + 8, y + 32 - alto, x + 32, y + 32, 0xB0100A20);
		}

		g.text(mc.font, m.nome(), x + 42, y + 6, 0xFF000000 | Pincel.misturar(m.cor, 0xFFFFFF, 0.45f), true);
		String nivel = String.valueOf(d.nivel());
		g.text(mc.font, nivel, x + 150 - mc.font.width(nivel), y + 6, 0xFFF2DFA0, true);

		int larg = 108;
		int cheio = Math.round(larg * Math.clamp(manaVisivel / d.manaMaxima(), 0f, 1f));
		int bx = x + 42;
		int by = y + 18;
		g.fill(bx, by, bx + larg, by + 8, 0xFF120C22);
		if (cheio > 0) {
			g.fillGradient(bx, by, bx + cheio, by + 8, 0xFF9FD8FF, 0xFF6B4DE0);
			g.fill(bx, by + 1, bx + cheio, by + 2, 0x80FFFFFF);
			g.fill(bx + cheio - 1, by, bx + cheio, by + 8, 0xFFFFFFFF);
		}
		// Marca do custo da magia escolhida
		var cajado = Itens.cajadoNaMao(p);
		if (cajado != null) {
			int marca = bx + Math.round(larg * Math.min(1, m.custo * cajado.custo / d.manaMaxima()));
			g.fill(marca, by, marca + 1, by + 8, 0xC0FFE08A);
		}
		int xp = Math.round(larg * Math.clamp(d.xp() / d.xpNecessaria(), 0f, 1f));
		g.fill(bx, y + 29, bx + larg, y + 31, 0xFF120C22);
		g.fill(bx, y + 29, bx + xp, y + 31, 0xFFE9C46A);
	}
}
