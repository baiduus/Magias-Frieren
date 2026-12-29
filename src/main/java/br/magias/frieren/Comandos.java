package br.magias.frieren;

import com.mojang.brigadier.arguments.IntegerArgumentType;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** /magias nivel <1-50>, para testar sem precisar treinar. */
final class Comandos {
	private Comandos() {
	}

	static void iniciar() {
		CommandRegistrationCallback.EVENT.register((dispatcher, contexto, selecao) -> dispatcher.register(
				Commands.literal("magias").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
						.then(Commands.literal("nivel").then(Commands.argument("nivel", IntegerArgumentType.integer(1, DadosMago.NIVEL_MAXIMO))
								.executes(c -> {
									ServerPlayer p = c.getSource().getPlayerOrException();
									int nivel = IntegerArgumentType.getInteger(c, "nivel");
									Anexos.salvar(p, Anexos.dados(p).comNivel(nivel));
									p.sendSystemMessage(Component.translatable("mensagem.magiasfrieren.nivel", nivel));
									return nivel;
								})))));
	}
}
