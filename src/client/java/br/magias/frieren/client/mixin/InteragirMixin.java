package br.magias.frieren.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import br.magias.frieren.client.MagiasCliente;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.InteractionResult;

/** Avisa quando o botão direito já fez alguma coisa no bloco ou na criatura: abriu um baú, uma porta, uma troca. */
@Mixin(MultiPlayerGameMode.class)
public abstract class InteragirMixin {
	@Inject(method = {"useItemOn", "interact"}, at = @At("RETURN"))
	private void magiasfrieren$mexeu(CallbackInfoReturnable<InteractionResult> cir) {
		if (cir.getReturnValue().consumesAction()) MagiasCliente.mexeu = true;
	}
}
