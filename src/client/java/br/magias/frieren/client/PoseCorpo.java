package br.magias.frieren.client;

import com.zigythebird.playeranimcore.animation.AnimationData;
import com.zigythebird.playeranimcore.animation.layered.IAnimation;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;

import br.magias.frieren.Anexos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** O corpo de quem tem um poder: parado, andando, correndo e saltando. Fica por baixo do voo, da guarda e dos golpes. */
final class PoseCorpo implements IAnimation {
	private final Player p;
	private final Corrida contas = new Corrida();
	private float peso, pesoAntes, bolso, bolsoAntes, soltos = 1, soltosAntes = 1, parcial, lado, frente, yawAntes, giro;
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
		lado += ((float) (-v.x * Math.cos(y) - v.z * Math.sin(y)) - lado) * 0.6f;
		frente += ((float) (v.x * -Math.sin(y) + v.z * Math.cos(y)) - frente) * 0.6f;
		giro += (Math.clamp(Mth.wrapDegrees(p.getYRot() - yawAntes), -25f, 25f) - giro) * 0.3f;
		yawAntes = p.getYRot();
		noAr = p.onGround() ? 0 : noAr + 1;
		boolean pode = estilo > 0 && !Anexos.tem(p, Anexos.VOANDO) && !Anexos.tem(p, Anexos.CENA) && !p.isCrouching() && !p.isVisuallySwimming() && !p.isInWater()
				&& !p.isFallFlying() && !p.isPassenger() && !p.onClimbable() && !p.getAbilities().flying && !p.isSleeping();
		boolean corre = pode && (p.isSprinting() && frente > 0.12f || noAr > 2);
		float olhar = Mth.wrapDegrees(p.yHeadRot - p.yBodyRot);
		pesoAntes = peso;
		peso = Math.clamp(peso + (pode ? 0.2f : -0.25f), 0f, 1f);
		// O Gojo também anda com as mãos no bolso, se elas estiverem vazias
		boolean vazias = p.getMainHandItem().isEmpty() && p.getOffhandItem().isEmpty();
		bolsoAntes = bolso;
		bolso = Math.clamp(bolso + (pode && estilo == 1 && vazias && Math.abs(frente) > 0.03f && !p.isSprinting() && noAr == 0 ? 0.12f : -0.12f), 0f, 1f);
		// Minerando, batendo ou usando algo, os braços voltam a obedecer ao jogo
		soltosAntes = soltos;
		soltos = Math.clamp(soltos + (p.isSwinging() || p.isUsingItem() || p.getMainHandItem().is(Items.CROSSBOW) || p.getOffhandItem().is(Items.CROSSBOW) ? -0.34f : 0.17f), 0f, 1f);
		if (estilo > 0) contas.passo(estilo, lado, frente, (float) v.y, noAr <= 1, p.isSprinting(), olhar, giro);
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
		return peso > 0 || pesoAntes > 0;
	}

	@Override
	public void get3DTransform(PlayerAnimBone osso) {
		String n = osso.getName();
		float w = Mth.lerp(parcial, pesoAntes, peso);
		if (n.endsWith("_arm")) w *= Mth.lerp(parcial, soltosAntes, soltos);
		w = w * w * (3 - 2 * w);
		if (w <= 0) return;
		PlayerAnimBone q = new PlayerAnimBone(osso);
		float g = Mth.DEG_TO_RAD;
		float[] o = pose;
		float mao = Mth.lerp(parcial, bolsoAntes, bolso);
		mao = mao * mao * (3 - 2 * mao);
		switch (n) {
			case "body" -> {
				q.rotation.set(0, -o[Corrida.TORCE] * g, 0);
				q.position.set(0, o[Corrida.ALTURA], 0);
			}
			case "torso" -> parte(q, o, Corrida.TRONCO, 0, 0, 0, g);
			case "head" -> {
				q.position.set(o[Corrida.TRONCO], -o[Corrida.TRONCO + 1], o[Corrida.TRONCO + 2]);
				q.rotation.x = Math.clamp(q.rotation.x + o[Corrida.CABECA] * g, -1.4f, 1.4f);
				q.rotation.z += o[Corrida.CABECA + 1] * g;
			}
			case "right_arm" -> braco(q, o, Corrida.BD, -5, mao, 1, p.getMainArm() == HumanoidArm.RIGHT ? p.getMainHandItem() : p.getOffhandItem(), g);
			case "left_arm" -> braco(q, o, Corrida.BE, 5, mao, -1, p.getMainArm() == HumanoidArm.RIGHT ? p.getOffhandItem() : p.getMainHandItem(), g);
			case "right_leg" -> parte(q, o, Corrida.PD, -1.9f, 12, 0.1f, g);
			case "left_leg" -> parte(q, o, Corrida.PE, 1.9f, 12, 0.1f, g);
			default -> {
				return;
			}
		}
		osso.scale(1 - w).add(q.scale(w));
	}

	/** Põe a parte no lugar calculado; x, y e z são onde ela fica no modelo parado. */
	private static void parte(PlayerAnimBone q, float[] o, int i, float x, float y, float z, float g) {
		q.position.set(o[i] - x, -(o[i + 1] - y), o[i + 2] - z);
		q.rotation.set(o[i + 3] * g, o[i + 4] * g, o[i + 5] * g);
		q.bend = i == Corrida.TRONCO ? 0 : PoseVoo.JOELHO * o[i + 6] * g;
	}

	/** Mão no bolso muda o gesto, não o ombro; com algo na mão, o braço balança menos e segura o item à frente. */
	private static void braco(PlayerAnimBone q, float[] o, int i, float x, float mao, float lado, ItemStack item, float g) {
		parte(q, o, i, x, 2, 0, g);
		float firme = item.isEmpty() ? 0 : 0.35f, rumo = o[Corrida.TRONCO + 4];
		q.rotation.set(Mth.lerp(mao, Mth.lerp(firme, o[i + 3], -18), 14) * g, Mth.lerp(mao, o[i + 4], rumo - 34 * lado) * g, Mth.lerp(mao, o[i + 5], 18 * lado) * g);
		q.bend = PoseVoo.COTOVELO * Mth.lerp(mao, o[i + 6] + firme * 30, 51) * g;
	}
}
