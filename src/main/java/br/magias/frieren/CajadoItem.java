package br.magias.frieren;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

public class CajadoItem extends Item {
	public final float poder;
	public final float custo;

	public CajadoItem(Properties props, float poder, float custo) {
		super(props);
		this.poder = poder;
		this.custo = custo;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand mao) {
		if (player instanceof ServerPlayer sp) Conjurador.conjurar(sp, this);
		// CONSUME: sem o balanço de braço padrão, porque a magia tem animação própria
		return InteractionResult.CONSUME;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext contexto, TooltipDisplay display, Consumer<Component> linhas, TooltipFlag flag) {
		linhas.accept(Component.translatable("item.magiasfrieren.cajado.poder", Math.round(poder * 100)).withStyle(ChatFormatting.LIGHT_PURPLE));
		linhas.accept(Component.translatable("item.magiasfrieren.cajado.custo", Math.round(custo * 100)).withStyle(ChatFormatting.AQUA));
		linhas.accept(Component.translatable("item.magiasfrieren.cajado.uso").withStyle(ChatFormatting.GRAY));
	}
}
