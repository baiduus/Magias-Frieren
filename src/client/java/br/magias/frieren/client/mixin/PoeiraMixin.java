package br.magias.frieren.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import br.magias.frieren.Anexos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Quem tem um poder corre com as próprias marcas, sem os quadradinhos de terra do jogo. */
@Mixin(Entity.class)
abstract class PoeiraMixin {
	@Inject(method = "canSpawnSprintParticle", at = @At("HEAD"), cancellable = true)
	private void magias$semQuadrados(CallbackInfoReturnable<Boolean> r) {
		if ((Object) this instanceof Player p && p.level().isClientSide() && Anexos.estilo(p) > 0) r.setReturnValue(false);
	}
}
