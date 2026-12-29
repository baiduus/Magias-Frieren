package br.magias.frieren;

import net.minecraft.commands.arguments.IntegerArgument;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** /magias nivel <1-50>, para testar sem precisar treinar; /magias tirarpoder, para ficar sem técnica inata. */
final class Comandos {
	private Comandos() {
	}

	static void iniciar() {
		CommandRegistrationCallback.EVENT.register((dispatcher, contexto, selecao) -> dispatcher.register(
				Commands.literal("magias").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
						.then(Commands.literal("tirarpoder").executes(c -> {
							ServerPlayer p = c.getSource().getPlayerOrException();
							boolean tinha = Conjurador.tirarPoder(p);
							p.sendSystemMessage(Component.translatable(tinha ? "mensagem.magiasfrieren.sem_poder" : "mensagem.magiasfrieren.ja_sem_poder"));
							return tinha ? 1 : 0;
						}))
						.then(Commands.literal("nivel").then(Commands.argument("nivel", IntegerArgument.integer(1, DadosMago.NIVEL_MAXIMO))
								.executes(c -> {
									ServerPlayer p = c.getSource().getPlayerOrException();
									int nivel = IntegerArgument.getInteger(c, "nivel");
									Anexos.salvar(p, Anexos.dados(p).comNivel(nivel));
									p.sendSystemMessage(Component.translatable("mensagem.magiasfrieren.nivel", nivel));
									return nivel;
								})))));
	}
}
