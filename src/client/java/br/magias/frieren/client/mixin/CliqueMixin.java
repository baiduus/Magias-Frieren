package br.magias.frieren.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import br.magias.frieren.client.MagiasCliente;
import net.minecraft.client.Minecraft;

/** Um clique rápido começa e termina entre dois ticks; aqui ele é contado mesmo assim. */
@Mixin(Minecraft.class)
public abstract class CliqueMixin {
	@Inject(method = "startUseItem", at = @At("HEAD"))
	private void magiasfrieren$clicou(CallbackInfo ci) {
		MagiasCliente.clicou = true;
	}
}
