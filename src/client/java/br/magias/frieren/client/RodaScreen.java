package br.magias.frieren.client;

import java.util.List;

import br.magias.frieren.Anexos;
import br.magias.frieren.Magia;
import br.magias.frieren.MagiasFrieren;
import br.magias.frieren.Rede;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/** Roda de magias: segure a tecla, aponte e solte. */
final class RodaScreen extends Screen {
	private static final Identifier CIRCULO = MagiasFrieren.id("textures/gui/roda.png");
	private static final Identifier CASA = MagiasFrieren.id("textures/gui/casa.png");
	private static final Identifier CASA_ATIVA = MagiasFrieren.id("textures/gui/casa_ativa.png");
	private final long inicio = Util.getMillis();
	private final List<Magia> lista;
	private final int estilo;
	private final float[] destaque;
	private int escolhida = -1;

	RodaScreen(int estilo) {
		super(Component.translatable(estilo > 0 ? "tela.magiasfrieren.roda_jujutsu" : "tela.magiasfrieren.roda"));
		this.estilo = estilo;
		this.lista = Magia.lista(estilo);
		this.destaque = new float[lista.size()];
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		g.fillGradient(0, 0, width, height, 0x500A0618, 0x900A0618);
	}

	private void confirmar() {
		if (escolhida >= 0) ClientPlayNetworking.send(new Rede.Acao(Rede.SELECIONAR, lista.get(escolhida).ordinal()));
		onClose();
	}

	@Override
	public boolean keyReleased(KeyEvent e) {
		if ((estilo > 0 ? MagiasCliente.TECLA_RODA_JUJUTSU : MagiasCliente.TECLA_RODA).matches(e)) {
			confirmar();
			return true;
		}
		return super.keyReleased(e);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean duplo) {
		confirmar();
		return true;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		int cx = width / 2;
		int cy = height / 2;
		float abre = Pincel.suave((Util.getMillis() - inicio) / 260f);
		double mx = minecraft.mouseHandler.getScaledXPos(minecraft.getWindow()) - cx;
		double my = minecraft.mouseHandler.getScaledYPos(minecraft.getWindow()) - cy;
		int n = lista.size();
		if (mx * mx + my * my > 18 * 18) {
			double a = Math.atan2(my, mx) + Math.PI / 2;
			escolhida = Math.floorMod((int) Math.round(a / (Math.TAU / n)), n);
		}

		float t = (Util.getMillis() - inicio) / 1000f;
		g.pose().pushMatrix();
		g.pose().translate(cx, cy);
		g.pose().rotate(t * 0.12f);
		g.pose().scale(abre);
		g.blit(GuiPipeline.TEXTURED, CIRCULO, -112, -112, 0, 0, 224, 224, 256, 256, 256, 256);
		g.pose().popMatrix();

		Magia atual = minecraft.player == null ? lista.getFirst() : Anexos.dados(minecraft.player).escolhida(estilo > 0);
		for (int i = 0; i < n; i++) {
			boolean sobre = i == escolhida;
			destaque[i] += ((sobre ? 1 : 0) - destaque[i]) * 0.3f;
			double a = i * Math.TAU / n - Math.PI / 2;
			float r = 74 * abre;
			g.pose().pushMatrix();
			g.pose().translate((float) (cx + Math.cos(a) * r), (float) (cy + Math.sin(a) * r));
			g.pose().scale(abre * (1 + destaque[i] * 0.28f));
			g.blit(GuiPipeline.TEXTURED, sobre || lista.get(i) == atual ? CASA_ATIVA : CASA, -20, -20, 0, 0, 40, 40, 40, 40);
			g.blit(GuiPipeline.TEXTURED, Hud.icone(lista.get(i)), -12, -12, 0, 0, 24, 24, 32, 32, 32, 32);
			g.pose().popMatrix();
		}

		Magia m = escolhida >= 0 ? lista.get(escolhida) : atual;
		g.centeredText(font, m.nome(), cx, cy - 14, 0xFF000000 | Pincel.misturar(m.cor, 0xFFFFFF, 0.4f));
		g.centeredText(font, Component.translatable(estilo > 0 ? "tela.magiasfrieren.custo_energia" : "tela.magiasfrieren.custo", m.custo), cx, cy - 2, 0xFF9FD8FF);
		g.centeredText(font, Component.translatable("tela.magiasfrieren.recarga", String.format("%.1f", m.recarga / 20f)), cx, cy + 9, 0xFFD8CFEA);
		g.centeredText(font, m.descricao(), cx, cy + 116, 0xFFE9E2F5);
	}
}
