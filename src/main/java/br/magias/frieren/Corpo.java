package br.magias.frieren;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * O corpo de cada feiticeiro: como ele se move e quanto aguenta. Vale enquanto a técnica estiver despertada.
 * Vida, força, armadura e regeneração vão do primeiro ao segundo valor entre o nível 1 e o 50.
 */
public record Corpo(double corrida, double pulo, double queda, double gravidade, double degrau, double arranque, int saltos, double arFrente, double arCima,
		double vida1, double vida50, double forca1, double forca50, double armadura1, double armadura50, double firmeza, double cura1, double cura50, float energia) {
	/** Gojo: leve, quase não obedece à gravidade; dois passos no ar e a melhor energia. */
	private static final Corpo ILIMITADO = new Corpo(0.35, 0.14, 14, -0.3, 0.5, 0.28, 2, 0.7, 0.5, 8, 24, 1, 5, 4, 8, 0.1, 0.4, 1.2, 1.6f);
	/** Sukuna: bote longo de predador, o que mais aguenta e o que mais se cura. */
	private static final Corpo SANTUARIO = new Corpo(0.45, 0.13, 14, 0, 0.5, 0.62, 1, 1.1, 0.4, 20, 60, 4, 13, 6, 12, 0.4, 1, 3, 1.2f);
	/** Megumi: baixo e ágil, com uma investida pela sombra no ar. */
	private static final Corpo SOMBRAS = new Corpo(0.5, 0.08, 10, 0, 0.5, 0.4, 1, 1.45, 0.16, 6, 20, 2, 7, 3, 7, 0.1, 0.3, 0.8, 1.4f);
	/** Itadori: o mais rápido e o que pula mais alto, com a maior força física. */
	private static final Corpo ITADORI = new Corpo(0.65, 0.22, 18, 0, 0.6, 0.5, 1, 0.65, 0.62, 16, 50, 5, 18, 5, 10, 0.5, 0.6, 1.8, 1);

	/** Naiara: salto alto e flutuante, com dois impulsos no ar; aguenta pouco e se recupera depressa. */
	private static final Corpo NAIARA = new Corpo(0.42, 0.2, 18, -0.35, 0.5, 0.36, 2, 0.8, 0.62, 8, 26, 2, 7, 3, 8, 0.1, 0.5, 1.5, 1.5f);

	/** O corpo de um estilo, ou null para quem não tem técnica. */
	public static Corpo de(int estilo) {
		return switch (estilo) {
			case Magia.ILIMITADO -> ILIMITADO;
			case Magia.SANTUARIO_ESTILO -> SANTUARIO;
			case Magia.SOMBRAS -> SOMBRAS;
			case Magia.ITADORI -> ITADORI;
			case Magia.NAIARA -> NAIARA;
			default -> null;
		};
	}

	private static double entre(double a, double b, float f) {
		return a + (b - a) * f;
	}

	/** Meia velocidade extra andando, para não atrapalhar quem constrói; inteira correndo. */
	static void tick(ServerPlayer p, Conjurador.Sessao s) {
		DadosMago d = Anexos.dados(p);
		Corpo c = de(d.estilo());
		aplicar(p, Attributes.MOVEMENT_SPEED, c == null ? 0 : p.isSprinting() ? c.corrida : c.corrida * 0.5, AttributeModifier.Operation.ADD_MULTIPLIED_BASE, false);
		if (s.relogio % 5 != 0) return;
		Anexos.marcarEstilo(p, d.estilo());
		float f = d.progresso();
		aplicar(p, Attributes.JUMP_STRENGTH, c == null ? 0 : c.pulo, AttributeModifier.Operation.ADD_VALUE, false);
		aplicar(p, Attributes.SAFE_FALL_DISTANCE, c == null ? 0 : c.queda, AttributeModifier.Operation.ADD_VALUE, false);
		aplicar(p, Attributes.GRAVITY, c == null ? 0 : c.gravidade, AttributeModifier.Operation.ADD_MULTIPLIED_BASE, false);
		aplicar(p, Attributes.STEP_HEIGHT, c == null ? 0 : c.degrau, AttributeModifier.Operation.ADD_VALUE, false);
		aplicar(p, Attributes.ATTACK_DAMAGE, c == null ? 0 : Math.round(entre(c.forca1, c.forca50, f)), AttributeModifier.Operation.ADD_VALUE, false);
		aplicar(p, Attributes.ARMOR, c == null ? 0 : Math.round(entre(c.armadura1, c.armadura50, f)), AttributeModifier.Operation.ADD_VALUE, false);
		aplicar(p, Attributes.KNOCKBACK_RESISTANCE, c == null ? 0 : c.firmeza, AttributeModifier.Operation.ADD_VALUE, false);
		// Meio coração por vez. A vida extra fica salva, para não sumir ao sair do mundo; quem estava cheio continua cheio
		boolean cheio = p.getHealth() >= p.getMaxHealth() - 0.01f;
		if (aplicar(p, Attributes.MAX_HEALTH, c == null ? 0 : Math.round(entre(c.vida1, c.vida50, f)), AttributeModifier.Operation.ADD_VALUE, true) && (cheio || p.getHealth() > p.getMaxHealth())) p.setHealth(p.getMaxHealth());
		// A cura espera três segundos depois de apanhar; a do Sukuna não espera
		if (c == null || s.relogio % 20 != 0 || !p.isAlive() || p.getHealth() >= p.getMaxHealth()) return;
		if (d.estilo() == Magia.SANTUARIO_ESTILO || s.relogio - s.apanhou > 60) p.heal((float) entre(c.cura1, c.cura50, f));
	}

	/** Devolve true quando o valor mudou. */
	private static boolean aplicar(ServerPlayer p, Holder<Attribute> qual, double valor, AttributeModifier.Operation conta, boolean salvo) {
		var a = p.getAttribute(qual);
		if (a == null) return false;
		var id = MagiasFrieren.id("corpo");
		AttributeModifier antes = a.getModifier(id);
		if (antes == null ? valor == 0 : antes.amount() == valor) return false;
		if (antes != null) a.removeModifier(id);
		if (valor != 0) {
			AttributeModifier m = new AttributeModifier(id, valor, conta);
			if (salvo) a.addPermanentModifier(m);
			else a.addTransientModifier(m);
		}
		return true;
	}

	/** O jogador pulou correndo ou deu um passo no ar. O movimento é do cliente; aqui ele é conferido e mostrado a todos. */
	static void salto(ServerPlayer p, boolean noAr) {
		Corpo c = de(Anexos.dados(p).estilo());
		Conjurador.Sessao s = Conjurador.sessao(p);
		if (c == null || !p.isAlive() || p.isSpectator() || s.relogio - s.ultimoSalto < 3) return;
		s.ultimoSalto = s.relogio;
		if (noAr) {
			if (++s.saltosNoAr > c.saltos) return;
			p.resetFallDistance();
		} else s.saltosNoAr = 0;
		int e = Anexos.dados(p).estilo();
		Rede.efeito(p, Rede.Efeito.PULO, p.position(), p.getLookAngle(), e | (noAr ? 16 : 0));
		var som = switch (e) {
			case Magia.ILIMITADO -> net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME;
			case Magia.SOMBRAS -> net.minecraft.sounds.SoundEvents.SCULK_BLOCK_SPREAD;
			case Magia.NAIARA -> net.minecraft.sounds.SoundEvents.PLAYER_SPLASH;
			default -> net.minecraft.sounds.SoundEvents.BREEZE_WHIRL;
		};
		Conjurador.som(p, p.position(), som, 0.7f, noAr ? 1.4f : 1);
	}
}
