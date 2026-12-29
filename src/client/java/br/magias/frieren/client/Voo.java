package br.magias.frieren.client;

import br.magias.frieren.Anexos;
import br.magias.frieren.Rede;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/** Voo com inércia, na direção do olhar. */
final class Voo {
	private static Vec3 velocidade = Vec3.ZERO;
	private static boolean antes;
	private static int noChao;

	private Voo() {
	}

	static void impulso(int entidade, Vec3 v) {
		LocalPlayer p = Minecraft.getInstance().player;
		if (p != null && p.getId() == entidade && Anexos.tem(p, Anexos.VOANDO)) velocidade = v;
	}

	static void tick(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (p == null) {
			antes = false;
			return;
		}
		boolean voando = Anexos.tem(p, Anexos.VOANDO);
		if (!voando) {
			if (antes) p.getAbilities().setFlyingSpeed(0.05f);
			antes = false;
			return;
		}
		if (mc.isPaused()) return;
		if (!antes) {
			antes = true;
			noChao = 0;
			velocidade = p.getDeltaMovement().add(0, 0.42, 0);
		}
		p.getAbilities().setFlyingSpeed(0);
		p.getAbilities().flying = true;

		if (Anexos.tem(p, Anexos.CENA)) {
			velocidade = Anexos.tem(p, Anexos.SUBINDO) ? velocidade.lerp(new Vec3(0, 0.3, 0), 0.16) : velocidade.scale(0.78);
			p.setDeltaMovement(velocidade);
			return;
		}
		var t = p.input.keyPresses;
		boolean rapido = p.isSprinting() || mc.options.keySprint.isDown();
		Vec3 olhar = p.getLookAngle();
		double y = Math.toRadians(p.getYRot());
		Vec3 direita = new Vec3(-Math.cos(y), 0, -Math.sin(y));
		Vec3 alvo = Vec3.ZERO;
		if (t.forward()) alvo = alvo.add(olhar);
		if (t.backward()) alvo = alvo.subtract(olhar.scale(0.6));
		if (t.right()) alvo = alvo.add(direita.scale(0.8));
		if (t.left()) alvo = alvo.subtract(direita.scale(0.8));
		if (t.jump()) alvo = alvo.add(0, 0.8, 0);
		if (t.shift()) alvo = alvo.add(0, -0.8, 0);
		boolean movendo = alvo.lengthSqr() > 1.0e-4;
		if (movendo) {
			double forca = Math.min(1, alvo.length());
			alvo = alvo.normalize().scale(forca * (rapido && t.forward() ? 1.2 : 0.48));
		} else {
			// Parado no ar: sobe e desce de leve
			alvo = new Vec3(0, Math.sin(p.tickCount * 0.09) * 0.018, 0);
		}
		// O Ilimitado não luta contra o ar: arranca e para mais depressa
		boolean ilimitado = Anexos.tem(p, Anexos.VOO_ILIMITADO);
		velocidade = velocidade.lerp(alvo, ilimitado ? (movendo ? 0.2 : 0.19) : movendo ? 0.13 : 0.10);
		if (p.horizontalCollision) velocidade = new Vec3(velocidade.x * 0.5, velocidade.y, velocidade.z * 0.5);
		p.setDeltaMovement(velocidade);

		// Pousar: encostar no chão descendo ou sem pedir para subir
		noChao = p.onGround() && !t.jump() ? noChao + 1 : 0;
		if (noChao > 4) {
			noChao = 0;
			ClientPlayNetworking.send(new Rede.Acao(Rede.VOO, 0));
		}
	}
}
