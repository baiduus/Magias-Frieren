package br.magias.frieren.client;

import br.magias.frieren.Anexos;
import br.magias.frieren.Corpo;
import br.magias.frieren.Rede;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/** Pulo de longa distância e passos no ar de quem tem uma técnica. */
final class Salto {
	private static boolean chaoAntes, teclaAntes;
	private static int noAr, usados;

	private Salto() {
	}

	/** Para onde as teclas apontam; sem tecla nenhuma, zero. */
	private static Vec3 rumo(LocalPlayer p) {
		var t = p.input.keyPresses;
		double y = Math.toRadians(p.getYRot()), f = (t.forward() ? 1 : 0) - (t.backward() ? 1 : 0), l = (t.right() ? 1 : 0) - (t.left() ? 1 : 0);
		Vec3 v = new Vec3(-Math.sin(y), 0, Math.cos(y)).scale(f).add(new Vec3(-Math.cos(y), 0, -Math.sin(y)).scale(l));
		return v.lengthSqr() < 1.0e-4 ? Vec3.ZERO : v.normalize();
	}

	static void tick(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (p == null || mc.isPaused()) return;
		// Um toque rápido pode começar e acabar dentro do mesmo tick
		boolean toque = false;
		while (mc.options.keyJump.consumeClick()) toque = true;
		boolean chao = p.onGround(), tecla = mc.options.keyJump.isDown() && mc.gui.screen() == null;
		Corpo c = Corpo.de(Anexos.estilo(p));
		boolean livre = c != null && !Anexos.tem(p, Anexos.VOANDO) && !Anexos.tem(p, Anexos.CENA) && !p.getAbilities().flying && !p.isInWater() && !p.isInLava()
				&& !p.isPassenger() && !p.onClimbable() && !p.isFallFlying() && !p.isSpectator();
		noAr = chao ? 0 : noAr + 1;
		if (chao) usados = 0;
		Vec3 v = p.getDeltaMovement();
		if (livre && !chao && chaoAntes && v.y > 0.1 && tecla && p.isSprinting()) {
			p.setDeltaMovement(v.add(rumo(p).scale(c.arranque())));
			ClientPlayNetworking.send(new Rede.Acao(Rede.SALTO, 0));
		} else if (livre && (tecla || toque) && !teclaAntes && noAr > (p.getAbilities().mayfly ? 7 : 3) && usados < c.saltos()) {
			usados++;
			Vec3 r = rumo(p);
			// Parado, o impulso vai quase todo para cima
			boolean reto = r.lengthSqr() < 0.1;
			p.setDeltaMovement(r.scale(c.arFrente()).add(v.x * 0.35, reto ? Math.max(c.arCima(), 0.5) : c.arCima(), v.z * 0.35));
			p.resetFallDistance();
			ClientPlayNetworking.send(new Rede.Acao(Rede.SALTO, 1));
		}
		chaoAntes = chao;
		teclaAntes = tecla;
	}
}
