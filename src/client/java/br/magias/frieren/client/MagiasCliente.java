package br.magias.frieren.client;

import com.mojang.blaze3d.platform.InputConstants;

import br.magias.frieren.Anexos;
import br.magias.frieren.Itens;
import br.magias.frieren.Magia;
import br.magias.frieren.MagiasFrieren;
import br.magias.frieren.Rede;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class MagiasCliente implements ClientModInitializer {
	private static final KeyMapping.Category CATEGORIA = KeyMapping.Category.register(MagiasFrieren.id("magias"));
	private static final KeyMapping.Category JUJUTSU = KeyMapping.Category.register(MagiasFrieren.id("jujutsu"));
	static final KeyMapping TECLA_RODA = tecla("roda", InputConstants.KEY_R, CATEGORIA);
	static final KeyMapping TECLA_ESCUDO = tecla("escudo", InputConstants.KEY_V, CATEGORIA);
	static final KeyMapping TECLA_VOO = tecla("voo", InputConstants.KEY_G, CATEGORIA);
	static final KeyMapping TECLA_TECNICA = tecla("tecnica", InputConstants.KEY_X, JUJUTSU);
	static final KeyMapping TECLA_RODA_JUJUTSU = tecla("roda_jujutsu", InputConstants.KEY_Z, JUJUTSU);
	static final KeyMapping TECLA_GUARDA = tecla("guarda", InputConstants.KEY_C, JUJUTSU);
	private static boolean escudoPedido;
	private static boolean usoAntes;
	private static boolean segurando;

	private static KeyMapping tecla(String nome, int codigo, KeyMapping.Category categoria) {
		return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.magiasfrieren." + nome, InputConstants.Type.KEYBOARD, codigo, categoria));
	}

	@Override
	public void onInitializeClient() {
		Visual.iniciar();
		Animador.iniciar();
		Hud.iniciar();
		Criatura.iniciar();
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
			if (!mc.isPaused()) Cinematica.tick(mc);
			Hud.tick(mc);
			if (!mc.isPaused()) Tremor.tick();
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
		int estilo = Anexos.dados(mc.player).estilo();
		boolean feiticeiro = !cajado && estilo > 0;
		while (TECLA_RODA.consumeClick()) {
			if (cajado && mc.gui.screen() == null) mc.gui.setScreen(new RodaScreen(0));
		}
		while (TECLA_RODA_JUJUTSU.consumeClick()) {
			if (feiticeiro && mc.gui.screen() == null) mc.gui.setScreen(new RodaScreen(estilo));
		}
		boolean conjurar = false;
		while (TECLA_TECNICA.consumeClick()) conjurar = true;
		// Botão direito de mão vazia, desde que não esteja mexendo em um bloco ou falando com alguém
		boolean uso = mc.options.keyUse.isDown() && mc.gui.screen() == null;
		if (uso && !usoAntes && mc.player.getMainHandItem().isEmpty()) {
			boolean livre = mc.hitResult == null || mc.hitResult.getType() == HitResult.Type.MISS
					|| mc.hitResult instanceof EntityHitResult e && (e.getEntity() instanceof Enemy || e.getEntity() instanceof Player);
			conjurar |= livre;
		}
		usoAntes = uso;
		boolean apertada = TECLA_TECNICA.isDown() || uso;
		if (conjurar && feiticeiro) {
			ClientPlayNetworking.send(new Rede.Acao(Rede.CONJURAR, 0));
			segurando = true;
		}
		if (segurando && (!apertada || !feiticeiro)) {
			segurando = false;
			ClientPlayNetworking.send(new Rede.Acao(Rede.SOLTAR, 0));
		}
		boolean ilimitado = feiticeiro && estilo == Magia.ILIMITADO;
		while (TECLA_GUARDA.consumeClick()) {
			if (ilimitado) ClientPlayNetworking.send(new Rede.Acao(Rede.INFINITO, 0));
		}
		boolean quer = cajado && TECLA_ESCUDO.isDown() || feiticeiro && !ilimitado && TECLA_GUARDA.isDown();
		if (quer != escudoPedido) {
			escudoPedido = quer;
			ClientPlayNetworking.send(new Rede.Acao(Rede.ESCUDO, quer ? 1 : 0));
		}
	}
}
