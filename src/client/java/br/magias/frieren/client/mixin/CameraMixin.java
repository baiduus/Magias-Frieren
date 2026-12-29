package br.magias.frieren.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import br.magias.frieren.client.Cinematica;
import br.magias.frieren.client.Tremor;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Aplica o tremor depois que a câmera já foi posicionada. Ponto de encaixe aprendido com o VFX Weaver (MIT, Artition). */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@Shadow
	private float xRot;
	@Shadow
	private float yRot;

	@Shadow
	protected abstract void setRotation(float yRot, float xRot);

	@Shadow
	protected abstract void setPosition(Vec3 lugar);

	/** Na terceira pessoa o jogo termina recuando a câmera; é aí que a câmera de cena assume. */
	@Inject(method = "move", at = @At("TAIL"))
	private void magiasfrieren$cena(float a, float b, float c, CallbackInfo ci) {
		if (!Cinematica.ativa()) return;
		Cinematica.Pose p = Cinematica.pose(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false));
		setPosition(p.lugar());
		setRotation(p.yaw(), p.pitch());
	}

	@Inject(method = "update(Lnet/minecraft/client/DeltaTracker;)V", at = @At("TAIL"))
	private void magiasfrieren$tremer(DeltaTracker tempo, CallbackInfo ci) {
		float x = Tremor.angulo(0);
		float y = Tremor.angulo(1);
		if (x != 0 || y != 0) setRotation(yRot + x, xRot + y);
	}
}
