package br.magias.frieren.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import br.magias.frieren.Anexos;
import br.magias.frieren.client.MagiasCliente;
import net.minecraft.client.player.AbstractClientPlayer;

/** Correndo muito rápido, o jogo abriria a lente demais e enjoaria. */
@Mixin(AbstractClientPlayer.class)
public abstract class VisaoMixin {
	@Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true, require = 0)
	private void magiasfrieren$lente(CallbackInfoReturnable<Float> cir) {
		MagiasCliente.visaoAjustada = true;
		float v = cir.getReturnValueF();
		if (v > 1.12f && Anexos.estilo((AbstractClientPlayer) (Object) this) > 0) cir.setReturnValue(1.12f + (v - 1.12f) * 0.2f);
	}
}
