package br.magias.frieren.client;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

import com.zigythebird.playeranim.animation.PlayerAnimResources;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.animation.AnimationData;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractModifier;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonConfiguration;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import com.zigythebird.playeranimcore.enums.PlayState;

import br.magias.frieren.Anexos;
import br.magias.frieren.MagiasFrieren;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Três camadas de animação: voo (corpo todo), escudo (braços) e magia (braços e tronco). */
public final class Animador {
	private static final Identifier VOO = MagiasFrieren.id("camada_voo");
	private static final Identifier CORPO = MagiasFrieren.id("camada_corpo");
	private static final Identifier ESCUDO = MagiasFrieren.id("camada_escudo");
	private static final Identifier MAGIA = MagiasFrieren.id("camada_magia");

	/**
	 * Mistura a camada com a pose normal e emenda uma animação na outra. Os giros são misturados pelo caminho mais curto: somar os
	 * ângulos crus fazia o braço dar a volta pelo lado errado ao entrar, ao sair e ao trocar de golpe.
	 */
	private static final class Peso extends AbstractModifier {
		float entra;
		final float sai;
		/** Ticks que faltam para a animação acabar; -1 quando ela fica até ser desligada. */
		int resta = -1;
		float antes;
		float agora;
		float alvo;
		float parcial;
		/** Última pose mostrada de cada osso e a pose de onde a troca partiu. */
		final Map<String, PlayerAnimBone> ultima = new HashMap<>();
		final Map<String, PlayerAnimBone> partida = new HashMap<>();
		int troca;
		int dura;

		Peso(float entra, float sai) {
			this.entra = entra;
			this.sai = sai;
		}

		void emendar(int ticks) {
			partida.clear();
			ultima.forEach((nome, osso) -> partida.put(nome, new PlayerAnimBone(osso)));
			troca = 0;
			dura = ticks;
		}

		void passo() {
			// Toda animação de golpe tem hora para soltar o corpo, aconteça o que acontecer
			if (resta >= 0 && --resta <= 0) {
				resta = -1;
				alvo = 0;
			}
			antes = agora;
			// Chegou no alvo, fica: antes o peso caía e voltava a cada tick e o corpo inteiro tremia
			agora = alvo > agora ? Math.min(alvo, agora + entra) : Math.max(alvo, agora - sai);
			if (dura > 0 && ++troca >= dura) dura = 0;
			if (agora <= 0 && antes <= 0) ultima.clear();
		}

		@Override
		public void setupAnim(AnimationData dados) {
			super.setupAnim(dados);
			parcial = dados.getPartialTick();
		}

		@Override
		public void get3DTransform(PlayerAnimBone osso) {
			PlayerAnimBone copia = new PlayerAnimBone(osso.getName());
			copia.copyOtherBone(osso);
			super.get3DTransform(copia);
			PlayerAnimBone de = dura > 0 ? partida.get(osso.getName()) : null;
			if (de != null) {
				PlayerAnimBone meio = new PlayerAnimBone(de);
				misturar(meio, copia, macio(Math.min(1, (troca + parcial) / dura)));
				copia.copyOtherBone(meio);
			}
			ultima.computeIfAbsent(osso.getName(), PlayerAnimBone::new).copyOtherBone(copia);
			misturar(osso, copia, macio(antes + (agora - antes) * parcial));
		}

		private static float macio(float p) {
			return p * p * (3 - 2 * p);
		}

		/** Leva "de" até "para": posição em linha reta, giro pelo caminho mais curto. */
		private static void misturar(PlayerAnimBone de, PlayerAnimBone para, float p) {
			if (p >= 0.999f) {
				de.copyOtherBone(para);
				return;
			}
			Vector3f a = new Vector3f(de.rotation), b = para.rotation;
			de.scale(1 - p).add(new PlayerAnimBone(para).scale(p));
			if (a.distanceSquared(b) < 1.0e-4f) return;
			new Quaternionf().rotationZYX(a.z, a.y, a.x).slerp(new Quaternionf().rotationZYX(b.z, b.y, b.x), p).getEulerAnglesZYX(de.rotation);
		}
	}

	/** Pausa no acerto: por poucos ticks o corpo fica preso na pose do contato. */
	private static final class Trava extends AbstractModifier {
		int falta;
		int descanso;
		float preso;

		@Override
		public void tick(AnimationData dados) {
			if (falta <= 0) super.tick(dados);
		}

		@Override
		public void setupAnim(AnimationData dados) {
			float agora = dados.getPartialTick();
			if (falta > 0) dados.setPartialTick(preso);
			else preso = agora;
			super.setupAnim(dados);
			// Os mesmos dados passam pelas outras camadas, que não param
			dados.setPartialTick(agora);
		}
	}

	/** Voando, a magia mexe só braços e tronco: o resto do corpo continua no voo. */
	private static final class SoBracosNoAr extends AbstractModifier {
		private final Player p;

		SoBracosNoAr(Player p) {
			this.p = p;
		}

		@Override
		public void get3DTransform(PlayerAnimBone osso) {
			String n = osso.getName();
			if (Anexos.tem(p, Anexos.VOANDO) && (n.endsWith("_leg") || n.equals("body"))) return;
			super.get3DTransform(osso);
		}
	}

	private static final class Pose {
		boolean escudo;
	}

	private static final Map<Integer, Pose> POSES = new HashMap<>();
	private static final Map<PlayerAnimationController, Peso> PESOS = new WeakHashMap<>();
	private static final Map<PlayerAnimationController, Trava> TRAVAS = new WeakHashMap<>();

	private Animador() {
	}

	static void iniciar() {
		PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(CORPO, 800, avatar -> avatar instanceof Player p ? new PoseCorpo(p) : null);
		PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(VOO, 1000, avatar -> avatar instanceof Player p ? new PoseVoo(p) : null);
		PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(ESCUDO, 1500, avatar -> comPeso(criar(avatar, true), 0.2f, 0.16f));
		PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(MAGIA, 2000, avatar -> {
			PlayerAnimationController c = comPeso(criar(avatar, true), 0.5f, 0.11f);
			if (c != null) {
				c.addModifierLast(new SoBracosNoAr((Player) avatar));
				Trava trava = new Trava();
				c.addModifierLast(trava);
				TRAVAS.put(c, trava);
			}
			return c;
		});
	}

	private static PlayerAnimationController comPeso(PlayerAnimationController c, float entra, float sai) {
		if (c == null) return null;
		Peso p = new Peso(entra, sai);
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
		if (peso != null && peso.agora > 0) peso.emendar(transicao);
		c.triggerAnimation(MagiasFrieren.id(nome));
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
		if (nivel == null || !(nivel.getEntity(entidade) instanceof Player p)) return;
		trocar(p, MAGIA, nome, nome.startsWith("soco") ? 3 : nome.endsWith("_segurar") ? 7 : 5);
		if (nome.isEmpty()) {
			Peso q = PESOS.get(camada(p, MAGIA));
			if (q != null) q.resta = -1;
			return;
		}
		PlayerAnimationController c = camada(p, MAGIA);
		Peso peso = c == null ? null : PESOS.get(c);
		var animacao = PlayerAnimResources.getAnimation(MagiasFrieren.id(nome));
		// O soco já nasce armado; os outros gestos têm tempo de sair da pose normal
		if (peso != null) peso.entra = nome.startsWith("soco") ? 0.5f : 0.25f;
		if (peso != null) peso.resta = animacao == null ? 1 : nome.endsWith("_segurar") ? 230 : Math.max(2, (int) animacao.length() - 9);
		if (nome.startsWith("soco")) Visual.somar(new EfeitosJujutsu.Rasgo(p.getId(), nome));
	}

	/** Só prende quem está perto do que acertou: criaturas invocadas batem em nome do dono, de longe. */
	static void prender(int entidade, net.minecraft.world.phys.Vec3 onde, int ticks) {
		var n = Minecraft.getInstance().level;
		if (n == null || !(n.getEntity(entidade) instanceof Player p) || p.position().distanceTo(onde) > 7) return;
		PlayerAnimationController c = camada(p, MAGIA);
		Trava trava = c == null ? null : TRAVAS.get(c);
		Peso peso = c == null ? null : PESOS.get(c);
		if (trava == null || peso == null || peso.alvo <= 0 || trava.descanso > 0) return;
		trava.falta = ticks;
		// Uma rajada de socos não pode virar uma sequência de paradas
		trava.descanso = ticks + 5;
		if (peso.resta >= 0) peso.resta += ticks;
	}

	static void pular(int entidade, boolean ar) {
		var n = Minecraft.getInstance().level;
		if (n != null && n.getEntity(entidade) instanceof Player p && PlayerAnimationAccess.getPlayerAnimationLayer(p, CORPO) instanceof PoseCorpo c) c.pular(ar);
	}

	/** Verdadeiro quando nenhuma pose de golpe ou magia está segurando o corpo. */
	public static boolean parado(Player p) {
		PlayerAnimationController c = camada(p, MAGIA);
		Peso peso = c == null ? null : PESOS.get(c);
		return peso == null || peso.agora <= 0 && peso.alvo <= 0;
	}

	static void tick(Minecraft mc) {
		if (mc.level == null) {
			POSES.clear();
			return;
		}
		for (Player p : mc.level.players()) {
			Pose pose = POSES.computeIfAbsent(p.getId(), k -> new Pose());
			if (PlayerAnimationAccess.getPlayerAnimationLayer(p, CORPO) instanceof PoseCorpo corpo) corpo.passo();
			if (PlayerAnimationAccess.getPlayerAnimationLayer(p, VOO) instanceof PoseVoo voo) voo.passo();
			boolean escudo = Anexos.tem(p, Anexos.ESCUDO);
			if (escudo != pose.escudo) {
				trocar(p, ESCUDO, !escudo ? "" : br.magias.frieren.Itens.cajadoNaMao(p) == null ? "guarda_punhos" : "escudo", 5);
				pose.escudo = escudo;
			}

			pesar(p, ESCUDO);
			pesar(p, MAGIA);
			Trava trava = TRAVAS.get(camada(p, MAGIA));
			if (trava != null) {
				trava.falta--;
				trava.descanso--;
			}
		}
		POSES.keySet().removeIf(id -> mc.level.getEntity(id) == null);
	}
}
