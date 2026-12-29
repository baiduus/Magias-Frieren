package br.magias.frieren.teste.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import br.magias.frieren.teste.Camera3;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

@Mixin(Camera.class)
public abstract class CameraDeTeste {
	@Shadow
	protected abstract void setRotation(float yRot, float xRot);

	@Shadow
	protected abstract void setPosition(Vec3 v);

	@Inject(method = "move", at = @At("TAIL"))
	private void teste$girar(float a, float b, float c, CallbackInfo ci) {
		var p = Minecraft.getInstance().player;
		if (!Camera3.ligada || p == null) return;
		net.minecraft.world.entity.Entity q = p;
		if (Camera3.foco != null) for (var e : Minecraft.getInstance().level.entitiesForRendering()) if (e.getType() == Camera3.foco) q = e;
		double y = Math.toRadians(p.getYRot() + Camera3.angulo);
		Vec3 fora = new Vec3(-Math.sin(y), 0, Math.cos(y)).scale(Camera3.distancia);
		setPosition(q.getPosition(1).add(fora).add(0, q == p ? Camera3.altura + 0.35 : q.getBbHeight() * 0.7 + 0.4, 0));
		setRotation(p.getYRot() + Camera3.angulo + 180, 5);
	}
}
