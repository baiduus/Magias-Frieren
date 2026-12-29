package br.magias.frieren.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import br.magias.frieren.Anexos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;

/** Durante a própria cena o jogador fica parado. */
@Mixin(KeyboardInput.class)
public abstract class TecladoMixin extends ClientInput {
	@Inject(method = "tick", at = @At("TAIL"))
	private void magiasfrieren$parar(CallbackInfo ci) {
		var p = Minecraft.getInstance().player;
		if (p == null || !Anexos.tem(p, Anexos.CENA)) return;
		this.keyPresses = Input.EMPTY;
		this.moveVector = Vec2.ZERO;
	}
}
