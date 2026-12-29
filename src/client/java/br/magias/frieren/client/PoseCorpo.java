package br.magias.frieren.client;

import com.zigythebird.playeranimcore.animation.AnimationData;
import com.zigythebird.playeranimcore.animation.layered.IAnimation;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;

import br.magias.frieren.Anexos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Corrida e pulo próprios de cada feiticeiro. Fica por baixo do voo, da guarda e dos golpes. */
final class PoseCorpo implements IAnimation {
	private final Player p;
	private final Corrida contas = new Corrida();
	private float peso, pesoAntes, bolso, bolsoAntes, soltos = 1, soltosAntes = 1, parcial, frente, yawAntes, giro;
	private int noAr, idade;
	private float[] pose = contas.pose(0);

	PoseCorpo(Player p) {
		this.p = p;
	}

	void pular(boolean ar) {
		contas.pular(ar);
		noAr = Math.max(noAr, 3);
	}

	void passo() {
		idade++;
		int estilo = Anexos.estilo(p);
		Vec3 v = new Vec3(p.getX() - p.xo, p.getY() - p.yo, p.getZ() - p.zo);
		double y = Math.toRadians(p.yBodyRot);
		frente += ((float) (v.x * -Math.sin(y) + v.z * Math.cos(y)) - frente) * 0.5f;
		giro += (Math.clamp(Mth.wrapDegrees(p.getYRot() - yawAntes), -25f, 25f) - giro) * 0.3f;
		yawAntes = p.getYRot();
		noAr = p.onGround() ? 0 : noAr + 1;
		boolean pode = estilo > 0 && !Anexos.tem(p, Anexos.VOANDO) && !Anexos.tem(p, Anexos.CENA) && !p.isCrouching() && !p.isVisuallySwimming() && !p.isInWater()
				&& !p.isFallFlying() && !p.isPassenger() && !p.onClimbable() && !p.getAbilities().flying && !p.isSleeping();
		boolean corre = pode && (p.isSprinting() && frente > 0.12f || noAr > 2);
		pesoAntes = peso;
		peso = Math.clamp(peso + (corre ? 0.2f : -0.16f), 0f, 1f);
		// O Gojo também anda com as mãos no bolso, se elas estiverem vazias
		boolean vazias = p.getMainHandItem().isEmpty() && p.getOffhandItem().isEmpty();
		bolsoAntes = bolso;
		bolso = Math.clamp(bolso + (pode && estilo == 1 && vazias && Math.abs(frente) > 0.03f ? 0.12f : -0.12f), 0f, 1f);
		// Minerando, batendo ou usando algo, os braços voltam a obedecer ao jogo
		soltosAntes = soltos;
		soltos = Math.clamp(soltos + (p.isSwinging() || p.isUsingItem() ? -0.34f : 0.17f), 0f, 1f);
		if (estilo > 0) contas.passo(estilo, frente, (float) v.y, noAr <= 1, giro);
		if (corre && estilo == 1 && noAr > 0 && idade % 3 == 0) Visual.somar(new Gojo.Rastro(p.getId(), p.position(), v));
		if (corre && noAr == 0 && idade % 4 == 0) Visual.somar(new Movimento.Pegada(p.position(), new Vec3(v.x, 0, v.z), estilo));
	}

	@Override
	public void setupAnim(AnimationData dados) {
		parcial = dados.getPartialTick();
		pose = contas.pose(parcial);
	}

	@Override
	public boolean isActive() {
		return peso > 0 || pesoAntes > 0 || bolso > 0 || bolsoAntes > 0;
	}

	@Override
	public void get3DTransform(PlayerAnimBone osso) {
		String n = osso.getName();
		float w = Mth.lerp(parcial, pesoAntes, peso);
		if (n.endsWith("_arm")) w = Math.max(w, Mth.lerp(parcial, bolsoAntes, bolso)) * Mth.lerp(parcial, soltosAntes, soltos);
		w = w * w * (3 - 2 * w);
		if (w <= 0) return;
		PlayerAnimBone q = new PlayerAnimBone(osso);
		float g = Mth.DEG_TO_RAD;
		float[] o = pose;
		// Andando, o Gojo vai com as mãos no bolso; correndo, os braços soltam
		float mao = Anexos.estilo(p) == 1 ? 1 - Mth.lerp(parcial, pesoAntes, peso) : 0;
		switch (n) {
			case "body" -> {
				q.rotation.set(o[Corrida.INCLINA] * g, -o[Corrida.TORCE] * g, -o[Corrida.ROLA] * g);
				q.position.set(0, o[Corrida.ALTURA], 0);
			}
			case "torso" -> {
				q.rotation.set(o[Corrida.TRONCO] * 0.35f * g, 0, 0);
				q.bend = o[Corrida.TRONCO] * 0.7f * g;
			}
			case "head" -> q.rotation.x = Math.clamp(p.getViewXRot(parcial) - o[Corrida.INCLINA] - o[Corrida.TRONCO] * 0.5f, -80f, 70f) * g;
			case "right_arm" -> membro(q, Mth.lerp(mao, o[Corrida.BD], 14), Mth.lerp(mao, o[Corrida.BD + 1], -34), Mth.lerp(mao, o[Corrida.BD + 2], 18), PoseVoo.COTOVELO * Mth.lerp(mao, o[Corrida.BD + 3], 51), g);
			case "left_arm" -> membro(q, Mth.lerp(mao, o[Corrida.BE], 14), Mth.lerp(mao, o[Corrida.BE + 1], 34), Mth.lerp(mao, o[Corrida.BE + 2], -18), PoseVoo.COTOVELO * Mth.lerp(mao, o[Corrida.BE + 3], 51), g);
			case "right_leg" -> membro(q, o[Corrida.PD], 0, o[Corrida.PD + 1], PoseVoo.JOELHO * o[Corrida.PD + 2], g);
			case "left_leg" -> membro(q, o[Corrida.PE], 0, o[Corrida.PE + 1], PoseVoo.JOELHO * o[Corrida.PE + 2], g);
			default -> {
				return;
			}
		}
		osso.scale(1 - w).add(q.scale(w));
	}

	private static void membro(PlayerAnimBone q, float pitch, float yaw, float roll, float dobra, float g) {
		q.rotation.set(pitch * g, yaw * g, roll * g);
		q.position.set(0, 0, 0);
		q.bend = dobra * g;
	}
}
