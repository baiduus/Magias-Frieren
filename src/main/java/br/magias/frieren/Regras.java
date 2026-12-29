package br.magias.frieren;

import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;

public final class Regras {
	/** Desligada por padrão, para ninguém perder construções sem querer. */
	public static final GameRule<Boolean> DESTRUIR_BLOCOS = GameRuleBuilder.forBoolean(false).category(GameRuleCategory.PLAYER).buildAndRegister(MagiasFrieren.id("destruir_blocos"));

	private Regras() {
	}

	static void iniciar() {
	}
}
