package br.magias.frieren.client;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.animation.AnimationData;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractModifier;
import com.zigythebird.playeranimcore.animation.layered.modifier.AdjustmentModifier;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonConfiguration;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import com.zigythebird.playeranimcore.easing.EasingType;
import com.zigythebird.playeranimcore.enums.PlayState;
import com.zigythebird.playeranimcore.math.Vec3f;

import br.magias.frieren.Anexos;
import br.magias.frieren.MagiasFrieren;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Três camadas de animação: voo (corpo todo), escudo (braços) e magia (braços e tronco). */
final class Animador {
	private static final Identifier VOO = MagiasFrieren.id("camada_voo");
	private static final Identifier ESCUDO = MagiasFrieren.id("camada_escudo");
	private static final Identifier MAGIA = MagiasFrieren.id("camada_magia");

	/** Mistura a camada com a pose normal, para entrar e sair sem tranco. */
	private static final class Peso extends AbstractModifier {
		float antes;
		float agora;
		float alvo;
		float parcial;

		void passo() {
			antes = agora;
			agora = Math.clamp(agora + (alvo > agora ? 0.2f : -0.16f), 0f, 1f);
			if (alvo > 0 && agora > 0.99f) agora = 1;
		}

		@Override
		public void setupAnim(AnimationData dados) {
			super.setupAnim(dados);
			parcial = dados.getPartialTick();
		}

		@Override
		public void get3DTransform(PlayerAnimBone osso) {
			float p = antes + (agora - antes) * parcial;
			p = p * p * (3 - 2 * p);
			if (p >= 0.999f) {
				super.get3DTransform(osso);
				return;
			}
			PlayerAnimBone copia = new PlayerAnimBone(osso.getName());
			copia.copyOtherBone(osso);
			super.get3DTransform(copia);
			osso.scale(1 - p).add(copia.scale(p));
		}
	}

	private static final class Pose {
		String voo = "";
		boolean escudo;
		float inclinacao;
		float curva;
		float yawAntes;
	}

	private static final Map<Integer, Pose> POSES = new HashMap<>();
	private static final Map<PlayerAnimationController, Peso> PESOS = new WeakHashMap<>();

	private Animador() {
	}

	static void iniciar() {
		PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(VOO, 1000, avatar -> {
			PlayerAnimationController c = criar(avatar, false);
			if (c != null) c.addModifier(new AdjustmentModifier(parte -> ajuste(avatar, parte)), 0);
			return comPeso(c);
		});
		PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(ESCUDO, 1500, avatar -> comPeso(criar(avatar, true)));
		PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(MAGIA, 2000, avatar -> criar(avatar, true));
	}

	private static PlayerAnimationController comPeso(PlayerAnimationController c) {
		if (c == null) return null;
		Peso p = new Peso();
		c.addModifierLast(p);
		PESOS.put(c, p);
		return c;
	}

	private static PlayerAnimationController criar(Avatar avatar, boolean emPrimeiraPessoa) {
		if (!(avatar instanceof Player)) return null;
		PlayerAnimationController c = new PlayerAnimationController(avatar, (controle, dados, definir) -> PlayState.STOP);
		if (emPrimeiraPessoa) {
			c.setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL);
			c.setFirstPersonConfiguration(new FirstPersonConfiguration(true, true, true, true));
		}
		return c;
	}

	/** Inclina o corpo conforme o olhar e a curva durante o voo rápido. */
	private static Optional<AdjustmentModifier.PartModifier> ajuste(Avatar avatar, String parte) {
		Pose p = POSES.get(avatar.getId());
		if (p == null || !parte.equals("body")) return Optional.empty();
		return Optional.of(new AdjustmentModifier.PartModifier(
				new Vec3f(p.inclinacao * Mth.DEG_TO_RAD, 0, p.curva * Mth.DEG_TO_RAD), Vec3f.ZERO));
	}

	private static PlayerAnimationController camada(Player p, Identifier id) {
		return PlayerAnimationAccess.getPlayerAnimationLayer(p, id) instanceof PlayerAnimationController c ? c : null;
	}

	private static void trocar(Player p, Identifier camada, String nome, int transicao) {
		PlayerAnimationController c = camada(p, camada);
		if (c == null) return;
		Peso peso = PESOS.get(c);
		if (nome.isEmpty()) {
			if (peso != null) peso.alvo = 0;
			return;
		}
		if (peso != null && peso.agora <= 0) {
			c.triggerAnimation(MagiasFrieren.id(nome));
		} else {
			c.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(transicao, EasingType.EASE_IN_OUT_SINE), MagiasFrieren.id(nome));
		}
		if (peso != null) peso.alvo = 1;
	}

	private static void pesar(Player p, Identifier camada) {
		PlayerAnimationController c = camada(p, camada);
		Peso peso = c == null ? null : PESOS.get(c);
		if (peso == null) return;
		peso.passo();
		if (peso.alvo <= 0 && peso.agora <= 0 && peso.antes <= 0) c.stopTriggeredAnimation();
	}

	static void tocar(int entidade, String nome) {
		var nivel = Minecraft.getInstance().level;
		if (nivel != null && nivel.getEntity(entidade) instanceof Player p) trocar(p, MAGIA, nome, 3);
	}

	static void tick(Minecraft mc) {
		if (mc.level == null) {
			POSES.clear();
			return;
		}
		for (Player p : mc.level.players()) {
			Pose pose = POSES.computeIfAbsent(p.getId(), k -> new Pose());
			Vec3 v = new Vec3(p.getX() - p.xo, p.getY() - p.yo, p.getZ() - p.zo);
			boolean voando = Anexos.tem(p, Anexos.VOANDO);
			double y = Math.toRadians(p.getYRot());
			double frente = v.dot(new Vec3(-Math.sin(y), 0, Math.cos(y)));
			double total = v.length();

			String quer = "";
			if (voando) {
				if (total > 0.72 && frente > 0.1 || total > 0.72 && Math.abs(p.getXRot()) > 60) quer = "voo_rapido";
				else if (frente > 0.14 || total > 0.3) quer = frente < -0.1 ? "voo_recuar" : "voo_frente";
				else quer = "voo_pairar";
			}
			if (!quer.equals(pose.voo)) {
				trocar(p, VOO, quer, quer.isEmpty() ? 6 : 9);
				pose.voo = quer;
			}
			boolean escudo = Anexos.tem(p, Anexos.ESCUDO);
			if (escudo != pose.escudo) {
				trocar(p, ESCUDO, escudo ? "escudo" : "", 5);
				pose.escudo = escudo;
			}

			pesar(p, VOO);
			pesar(p, ESCUDO);

			float giro = Mth.wrapDegrees(p.getYRot() - pose.yawAntes);
			pose.yawAntes = p.getYRot();
			boolean rapido = quer.equals("voo_rapido");
			float curvaAlvo = voando ? Math.clamp(giro * (rapido ? 3.2f : 1.4f), -38f, 38f) : 0;
			float inclinaAlvo = rapido ? -p.getXRot() * 0.85f : 0;
			pose.curva += (curvaAlvo - pose.curva) * 0.18f;
			pose.inclinacao += (inclinaAlvo - pose.inclinacao) * 0.2f;
		}
		POSES.keySet().removeIf(id -> mc.level.getEntity(id) == null);
	}
}
