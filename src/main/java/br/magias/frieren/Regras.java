package br.magias.frieren;

import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;

public final class Regras {
	/** Os golpes quebram blocos, e quanto maior o nível maior o estrago. Vem ligada; dá para desligar em cada mundo. */
	public static final GameRule<Boolean> DESTRUIR_BLOCOS = GameRuleBuilder.forBoolean(true).category(GameRuleCategory.PLAYER).buildAndRegister(MagiasFrieren.id("destruir_blocos"));

	/** O Corte do Mundo abre o terreno mesmo com a regra de cima desligada. Vem ligada; dá para desligar em cada mundo. */
	public static final GameRule<Boolean> CORTE_DO_MUNDO_DESTROI = GameRuleBuilder.forBoolean(true).category(GameRuleCategory.PLAYER).buildAndRegister(MagiasFrieren.id("corte_do_mundo_destroi"));

	private Regras() {
	}

	static void iniciar() {
	}
}
