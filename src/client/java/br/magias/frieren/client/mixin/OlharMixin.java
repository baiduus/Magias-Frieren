package br.magias.frieren.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import br.magias.frieren.client.Cinematica;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

/** Mexer o mouse durante a pose da cena não gira o corpo nem a cabeça. */
@Mixin(Entity.class)
public abstract class OlharMixin {
	@Inject(method = "turn", at = @At("HEAD"), cancellable = true)
	private void magiasfrieren$travar(double x, double y, CallbackInfo ci) {
		if (Cinematica.travada() && (Object) this == Minecraft.getInstance().player) ci.cancel();
	}
}
