package br.magias.frieren.client;

import com.mojang.blaze3d.platform.InputConstants;

import br.magias.frieren.Anexos;
import br.magias.frieren.Itens;
import br.magias.frieren.MagiasFrieren;
import br.magias.frieren.Rede;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public class MagiasCliente implements ClientModInitializer {
	private static final KeyMapping.Category CATEGORIA = KeyMapping.Category.register(MagiasFrieren.id("magias"));
	static final KeyMapping TECLA_RODA = tecla("roda", InputConstants.KEY_R);
	static final KeyMapping TECLA_ESCUDO = tecla("escudo", InputConstants.KEY_V);
	static final KeyMapping TECLA_VOO = tecla("voo", InputConstants.KEY_G);
	private static boolean escudoPedido;

	private static KeyMapping tecla(String nome, int codigo) {
		return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.magiasfrieren." + nome, InputConstants.Type.KEYBOARD, codigo, CATEGORIA));
	}

	@Override
	public void onInitializeClient() {
		Visual.iniciar();
		Animador.iniciar();
		Hud.iniciar();
		ClientPlayNetworking.registerGlobalReceiver(Rede.Animar.TYPE, (a, ctx) -> Animador.tocar(a.entidade(), a.nome()));
		ClientPlayNetworking.registerGlobalReceiver(Rede.Efeito.TYPE, (e, ctx) -> Visual.receber(e));
		ClientPlayNetworking.registerGlobalReceiver(Rede.Recarga.TYPE, (r, ctx) -> {
			Hud.RECARGA[r.magia()] = r.ticks();
			Hud.RECARGA_TOTAL[r.magia()] = r.ticks();
		});
		ClientTickEvents.START_CLIENT_TICK.register(Voo::tick);
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			teclas(mc);
			Visual.tick(mc);
			Animador.tick(mc);
			Hud.tick(mc);
		});
	}

	private static void teclas(Minecraft mc) {
		if (mc.player == null) {
			escudoPedido = false;
			return;
		}
		while (TECLA_VOO.consumeClick()) {
			ClientPlayNetworking.send(new Rede.Acao(Rede.VOO, Anexos.tem(mc.player, Anexos.VOANDO) ? 0 : 1));
		}
		boolean cajado = Itens.cajadoNaMao(mc.player) != null;
		while (TECLA_RODA.consumeClick()) {
			if (cajado && mc.gui.screen() == null) mc.gui.setScreen(new RodaScreen());
		}
		boolean quer = cajado && TECLA_ESCUDO.isDown();
		if (quer != escudoPedido) {
			escudoPedido = quer;
			ClientPlayNetworking.send(new Rede.Acao(Rede.ESCUDO, quer ? 1 : 0));
		}
	}
}
