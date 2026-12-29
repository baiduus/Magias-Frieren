package br.magias.frieren;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** Grava uma técnica inata no jogador. */
public class PergaminhoItem extends Item {
	private final int estilo;

	public PergaminhoItem(Properties p, int estilo) {
		super(p);
		this.estilo = estilo;
	}

	@Override
	public InteractionResult use(Level nivel, Player jogador, InteractionHand mao) {
		if (jogador instanceof ServerPlayer p) {
			if (Anexos.dados(p).estilo() == estilo) return InteractionResult.PASS;
			Conjurador.encerrar(p);
			Anexos.salvar(p, Anexos.dados(p).comEstilo(estilo));
			p.sendOverlayMessage(Component.translatable("mensagem.magiasfrieren.estilo." + estilo).withStyle(ChatFormatting.AQUA));
			Rede.efeito(p, Rede.Efeito.DESPERTAR, p.position(), p.position(), estilo);
			Conjurador.som(p, p.position(), SoundEvents.TOTEM_USE, 0.6f, 0.7f);
			p.getItemInHand(mao).consume(1, p);
		}
		return InteractionResult.CONSUME;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext contexto, TooltipDisplay display, Consumer<Component> linhas, TooltipFlag flag) {
		for (Magia m : Magia.lista(estilo)) linhas.accept(Component.literal("• ").append(m.nome()).withStyle(s -> s.withColor(m.cor)));
		linhas.accept(Component.translatable("item.magiasfrieren.pergaminho.corpo." + estilo).withStyle(ChatFormatting.GOLD));
		linhas.accept(Component.translatable("item.magiasfrieren.pergaminho.uso").withStyle(ChatFormatting.GRAY));
	}
}
