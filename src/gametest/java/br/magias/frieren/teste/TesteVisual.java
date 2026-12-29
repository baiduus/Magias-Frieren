package br.magias.frieren.teste;

import com.mojang.blaze3d.platform.InputConstants;

import br.magias.frieren.Anexos;
import br.magias.frieren.Magia;
import br.magias.frieren.Rede;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;

/** Joga de verdade: usa cada magia, tira capturas de tela e confere os resultados. */
@SuppressWarnings("UnstableApiUsage")
public class TesteVisual implements FabricClientGameTest {
	private ClientGameTestContext c;
	private TestSingleplayerContext s;

	private void cmd(String t) {
		s.getServer().runCommand(t);
	}

	private void foto(String nome) {
		c.takeScreenshot(nome);
	}

	private void camera(CameraType t) {
		c.runOnClient(mc -> mc.options.setCameraType(t));
	}

	private void preparar(float yaw, float pitch) {
		cmd("kill @e[type=!player]");
		cmd("tp @p 0 -60 0 " + yaw + " " + pitch);
		s.getServer().runOnServer(sv -> {
			var p = sv.getPlayerList().getPlayers().getFirst();
			Anexos.salvar(p, Anexos.dados(p).comMana(9999));
		});
		c.waitTicks(4);
	}

	private void alvos() {
		cmd("summon zombie 0 -60 9 {NoAI:1b,PersistenceRequired:1b}");
		cmd("summon zombie 2 -60 11 {NoAI:1b,PersistenceRequired:1b}");
		cmd("summon zombie -2 -60 12 {NoAI:1b,PersistenceRequired:1b}");
		c.waitTicks(6);
	}

	private void conjurar(Magia m, int... ticks) {
		c.runOnClient(mc -> ClientPlayNetworking.send(new Rede.Acao(Rede.SELECIONAR, m.ordinal())));
		c.waitTicks(4);
		c.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		int antes = 0;
		for (int t : ticks) {
			c.waitTicks(t - antes);
			antes = t;
			foto(m.id + "_" + t);
		}
		c.waitTicks(60);
	}

	private void deLado(Magia m, int... ticks) {
		preparar(0, 4);
		alvos();
		cmd("summon armor_stand -8 -59.6 5 {NoGravity:1b,Invisible:1b,Rotation:[-90f,8f]}");
		c.waitTicks(5);
		c.runOnClient(mc -> {
			for (var e : mc.level.entitiesForRendering()) if (e instanceof net.minecraft.world.entity.decoration.ArmorStand) mc.setCameraEntity(e);
			mc.options.setCameraType(CameraType.FIRST_PERSON);
			ClientPlayNetworking.send(new Rede.Acao(Rede.SELECIONAR, m.ordinal()));
		});
		c.waitTicks(4);
		c.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		int antes = 0;
		for (int t : ticks) {
			c.waitTicks(t - antes);
			antes = t;
			foto("lado_" + m.id + "_" + t);
		}
		c.waitTicks(55);
		c.runOnClient(mc -> mc.setCameraEntity(mc.player));
		camera(CameraType.THIRD_PERSON_BACK);
	}

	private static void exigir(boolean ok, String msg) {
		if (!ok) throw new AssertionError(msg);
	}

	private float mana() {
		return c.computeOnClient(mc -> Anexos.dados(mc.player).mana());
	}

	@Override
	public void runTest(ClientGameTestContext ctx) {
		c = ctx;
		c.getInput().resizeWindow(1280, 720);
		c.runOnClient(mc -> mc.options.guiScale().set(2));
		try (TestSingleplayerContext mundo = ctx.worldBuilder().create()) {
			s = mundo;
			cmd("gamerule advance_time false");
			cmd("time set 12900");
			cmd("gamemode survival @p");
			cmd("difficulty normal");
			cmd("give @p magiasfrieren:cajado_viajante");
			cmd("execute as @p run magias nivel 25");
			preparar(0, 4);
			mundo.getConnection().waitForChunksRender();
			c.waitTicks(20);
			foto("a_primeira_pessoa");
			camera(CameraType.THIRD_PERSON_FRONT);
			c.waitTicks(3);
			foto("a_frente");
			camera(CameraType.THIRD_PERSON_BACK);

			float antes = mana();
			for (Magia m : Magia.TODAS) {
				preparar(0, m == Magia.FLORES ? 25 : 4);
				if (m != Magia.FLORES) alvos();
				switch (m) {
					case ZOLTRAAK -> conjurar(m, 5, 9, 11, 14);
					case SALVA -> conjurar(m, 9, 16, 22);
					case CORTE -> conjurar(m, 4, 7, 9);
					case RAIO -> conjurar(m, 10, 16, 20);
					case CHAMAS -> conjurar(m, 12, 28, 48);
					case PASSO -> conjurar(m, 3, 7);
					case FLORES -> conjurar(m, 12, 30, 44);
				}
			}
			exigir(mana() <= antes, "a mana deveria ter sido gasta");
			int xp = c.computeOnClient(mc -> Math.round(Anexos.dados(mc.player).xp()) + Anexos.dados(mc.player).nivel() * 1000);
			exigir(xp > 25001, "acertar alvos deveria dar xp");

			deLado(Magia.ZOLTRAAK, 5, 9, 12);
			deLado(Magia.CORTE, 4, 7, 9);
			deLado(Magia.RAIO, 11, 17);
			deLado(Magia.CHAMAS, 15, 36);
			camera(CameraType.FIRST_PERSON);
			preparar(0, 4);
			alvos();
			c.runOnClient(mc -> ClientPlayNetworking.send(new Rede.Acao(Rede.SELECIONAR, 0)));
			c.waitTicks(4);
			c.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
			c.waitTicks(6);
			foto("b_fp_preparo");
			c.waitTicks(4);
			foto("b_fp_feixe");
			c.waitTicks(30);

			// Escudo
			preparar(0, 4);
			c.getInput().holdKey(InputConstants.KEY_V);
			c.waitTicks(14);
			foto("c_escudo_fp");
			camera(CameraType.THIRD_PERSON_BACK);
			c.waitTicks(3);
			foto("c_escudo_costas");
			camera(CameraType.THIRD_PERSON_FRONT);
			cmd("summon arrow 0 -58.4 6 {Motion:[0.0,0.1,-1.6]}");
			c.waitTicks(8);
			foto("c_escudo_impacto");
			float vida = c.computeOnClient(mc -> mc.player.getHealth());
			exigir(vida >= 20, "o escudo deveria segurar a flecha, vida " + vida);
			c.getInput().releaseKey(InputConstants.KEY_V);
			c.waitTicks(10);

			// Roda
			camera(CameraType.FIRST_PERSON);
			c.getInput().holdKey(InputConstants.KEY_R);
			c.waitTicks(3);
			c.getInput().setCursorPos(900, 300);
			c.waitTicks(12);
			foto("d_roda");
			c.getInput().releaseKey(InputConstants.KEY_R);
			c.waitTicks(6);
			exigir(c.computeOnClient(mc -> mc.gui.screen() == null), "a roda deveria fechar ao soltar");

			// Voo
			cmd("time set 6000");
			preparar(0, 0);
			camera(CameraType.THIRD_PERSON_BACK);
			c.getInput().pressKey(InputConstants.KEY_G);
			c.waitTicks(6);
			foto("e_decolagem");
			c.getInput().holdKeyFor(o -> o.keyJump, 20);
			c.waitTicks(25);
			foto("e_pairar");
			exigir(c.computeOnClient(mc -> mc.player.getY()) > -58, "deveria estar no ar");
			camera(CameraType.THIRD_PERSON_FRONT);
			c.waitTicks(3);
			foto("e_pairar_frente");
			camera(CameraType.THIRD_PERSON_BACK);
			c.getInput().holdKey(o -> o.keyUp);
			c.waitTicks(18);
			foto("e_frente");
			c.getInput().holdKey(o -> o.keySprint);
			c.waitTicks(24);
			foto("e_rapido");
			c.runOnClient(mc -> mc.player.setYRot(40));
			c.waitTicks(5);
			foto("e_curva");
			c.getInput().releaseKey(o -> o.keyUp);
			c.getInput().releaseKey(o -> o.keySprint);
			c.waitTicks(30);
			c.getInput().pressKey(InputConstants.KEY_G);
			c.waitTicks(50);
			exigir(c.computeOnClient(mc -> !Anexos.tem(mc.player, Anexos.VOANDO) && !mc.player.getAbilities().mayfly), "o voo deveria ter terminado");
			vida = c.computeOnClient(mc -> mc.player.getHealth());
			foto("e_fim");
			exigir(vida >= 20, "sair do voo no ar não deveria machucar, vida " + vida);
			c.waitTicks(40);
		}
	}
}
