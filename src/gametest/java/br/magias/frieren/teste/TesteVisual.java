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
	private static final boolean DIAGNOSTICO = false;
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
		cmd("fill -20 -60 -20 20 -58 20 air");
		cmd("tp @p 0 -60 0 " + yaw + " " + pitch);
		s.getServer().runOnServer(sv -> {
			var p = sv.getPlayerList().getPlayers().getFirst();
			br.magias.frieren.Conjurador.testarSemRecarga(p);
			Anexos.salvar(p, Anexos.dados(p).comMana(9999).comReserva(true, 9999));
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

	private void foco(net.minecraft.world.entity.EntityType<?> t, float angulo, float distancia) {
		lado(angulo, distancia);
		c.runOnClient(mc -> Camera3.foco = t);
	}

	private void lado(float angulo, float distancia) {
		c.runOnClient(mc -> {
			Camera3.foco = null;
			br.magias.frieren.client.Cinematica.permitida = distancia <= 0;
			Camera3.ligada = distancia > 0;
			Camera3.angulo = angulo;
			Camera3.distancia = distancia;
			mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		});
	}

	/** Carregar, manter e cristalizar: as três coisas que só dá para provar jogando. */
	private void arcano() {
		for (float angulo : new float[] {60, 0}) {
			preparar(0, 4);
			// Um atrás do outro: o feixe tem de atravessar os três
			for (int z = 9; z <= 15; z += 3) cmd("summon zombie 0 -60 " + z + " {NoAI:1b,PersistenceRequired:1b}");
			c.runOnClient(mc -> ClientPlayNetworking.send(new Rede.Acao(Rede.SELECIONAR, Magia.ZOLTRAAK.ordinal())));
			lado(angulo, angulo > 0 ? 4 : 0);
			c.waitTicks(4);
			c.getInput().holdMouse(InputConstants.MOUSE_BUTTON_RIGHT);
			int antes = 0;
			for (int t : new int[] {16, 28, 55}) {
				c.waitTicks(t - antes);
				antes = t;
				foto("z_carga_" + (int) angulo + "_" + t);
			}
			c.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_RIGHT);
			for (int t : new int[] {2, 3, 5}) {
				c.waitTicks(t);
				foto("z_solta_" + (int) angulo + "_" + t);
			}
			c.waitTicks(40);
			solto("zoltraak carregado");
		}
		exigir(vidaDe("zombie") < 0, "o Zoltraak cheio deveria atravessar os três alvos");

		for (int modo = 0; modo < 3; modo++) {
			preparar(0, 4);
			alvos();
			c.runOnClient(mc -> ClientPlayNetworking.send(new Rede.Acao(Rede.SELECIONAR, Magia.TORRENTE.ordinal())));
			lado(modo == 0 ? 70 : 0, modo == 0 ? 8 : 0);
			if (modo == 2) camera(CameraType.FIRST_PERSON);
			c.waitTicks(4);
			float cheia = mana();
			c.getInput().holdMouse(InputConstants.MOUSE_BUTTON_RIGHT);
			c.waitTicks(40);
			foto("z_torrente_" + modo + "_40");
			c.waitTicks(20);
			foto("z_torrente_" + modo + "_60");
			float meio = mana();
			exigir(meio < cheia - 30, "a Torrente deveria gastar mana enquanto dura: " + cheia + " -> " + meio);
			c.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_RIGHT);
			c.waitTicks(4);
			foto("z_torrente_" + modo + "_fim");
			c.waitTicks(50);
			exigir(mana() > meio - 8, "soltar o botão deveria parar a Torrente");
			camera(CameraType.THIRD_PERSON_BACK);
			solto("torrente");
		}

		preparar(0, 4);
		lado(0, 0);
		cmd("summon iron_golem 0 -60 7 {NoAI:1b,PersistenceRequired:1b}");
		c.runOnClient(mc -> ClientPlayNetworking.send(new Rede.Acao(Rede.SELECIONAR, Magia.GEADA.ordinal())));
		c.waitTicks(4);
		c.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		c.waitTicks(60);
		foto("z_golem_preso");
		exigir(lento() == 9, "o golem deveria estar preso no gelo");
		float vida = vidaDe("iron_golem");
		c.runOnClient(mc -> ClientPlayNetworking.send(new Rede.Acao(Rede.SELECIONAR, Magia.PASSO.ordinal())));
		cmd("damage @e[type=iron_golem,limit=1] 2 generic");
		c.waitTicks(3);
		foto("z_golem_estilhaca");
		float depois = vidaDe("iron_golem");
		exigir(depois < vida - 12, "bater no gelo deveria estilhaçar: " + vida + " -> " + depois);
		c.waitTicks(40);
	}

	/** Nível da lentidão no golem; -1 quando não há. */
	private int lento() {
		return s.getServer().computeOnServer(sv -> {
			for (var e : sv.overworld().getAllEntities()) if (e instanceof net.minecraft.world.entity.LivingEntity v && !(e instanceof net.minecraft.world.entity.player.Player)) {
				var x = v.getEffect(net.minecraft.world.effect.MobEffects.SLOWNESS);
				if (x != null) return x.getAmplifier();
			}
			return -1;
		});
	}

	/** Shift fecha a cena sem cancelar o golpe, e a continuação dela não puxa a câmera de volta. */
	private void pularCena() {
		preparar(0, 4);
		alvos();
		c.runOnClient(mc -> ClientPlayNetworking.send(new Rede.Acao(Rede.SELECIONAR, Magia.MUNDO.ordinal())));
		c.waitTicks(4);
		c.getInput().pressKey(InputConstants.KEY_X);
		c.waitTicks(12);
		exigir(c.computeOnClient(mc -> br.magias.frieren.client.Cinematica.ativa()), "o preparo do Corte do Mundo deveria abrir a cena");
		c.getInput().holdKey(InputConstants.KEY_LSHIFT);
		c.waitTicks(4);
		c.getInput().releaseKey(InputConstants.KEY_LSHIFT);
		exigir(c.computeOnClient(mc -> !br.magias.frieren.client.Cinematica.ativa()), "Shift deveria fechar a cena");
		c.waitTicks(46);
		exigir(c.computeOnClient(mc -> !br.magias.frieren.client.Cinematica.ativa()), "a cena pulada não deveria voltar");
		foto("j_corte_do_mundo_pulado");
		c.waitTicks(80);
	}

	/** Nenhuma animação pode ficar presa no corpo depois de acabar. */
	private void solto(String quem) {
		exigir(c.computeOnClient(mc -> br.magias.frieren.client.Animador.parado(mc.player)), quem + ": a animação ficou presa no corpo");
	}

	/** Uma sequência de quadros do corpo, visto de lado. */
	private void filmar(Magia m, float angulo, float distancia, int espera, int... ticks) {
		preparar(0, 4);
		if (m == Magia.PUNHO || m == Magia.CLIVAR || m == Magia.RAJADA || m == Magia.ALMA) cmd("summon husk 0 -60 2.6 {NoAI:1b,PersistenceRequired:1b}");
		else if (m != Magia.FLORES) alvos();
		c.runOnClient(mc -> ClientPlayNetworking.send(new Rede.Acao(Rede.SELECIONAR, m.ordinal())));
		cmd("time set 1000");
		lado(angulo, distancia * 0.85f);
		c.waitTicks(6);
		if (m.estilo == 0) c.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		else c.getInput().pressKey(InputConstants.KEY_X);
		int antes = 0;
		for (int t : ticks) {
			c.waitTicks(t - antes);
			antes = t;
			foto("m_" + m.id + "_" + (t < 10 ? "0" : "") + t);
		}
		c.waitTicks(espera);
		solto(m.id);
		cmd("time set 12900");
		lado(0, 0);
	}

	private void estilo(int n) {
		cmd("clear @p");
		s.getServer().runOnServer(sv -> {
			var p = sv.getPlayerList().getPlayers().getFirst();
			Anexos.salvar(p, Anexos.dados(p).comEstilo(n));
		});
		c.waitTicks(5);
	}

	/** A sequência inteira do Fuga, com alvos longe. */
	private void fuga() {
		preparar(0, 4);
		for (int x = -4; x <= 4; x += 2) cmd("summon husk " + x + " -60 46 {NoAI:1b,PersistenceRequired:1b}");
		c.runOnClient(mc -> ClientPlayNetworking.send(new Rede.Acao(Rede.SELECIONAR, Magia.FUGA.ordinal())));
		c.waitTicks(4);
		c.getInput().pressKey(InputConstants.KEY_X);
		int antes = 0;
		for (int t : new int[] {8, 20, 30, 40, 50, 62, 72, 84, 94, 98, 104, 110, 116, 124, 136, 146, 160, 176, 186, 194, 202, 206, 212, 225, 250, 280, 292, 296, 302, 320, 380, 440, 490}) {
			c.waitTicks(t - antes);
			antes = t;
			foto("f_" + (t < 10 ? "00" : t < 100 ? "0" : "") + t);
		}
		c.waitTicks(80);
		solto("fuga");
		exigir(!c.computeOnClient(mc -> Anexos.tem(mc.player, Anexos.CENA)), "a cena do Fuga deveria soltar o jogador");
	}

	private boolean ar(int x, int y, int z) {
		return s.getServer().computeOnServer(sv -> sv.overworld().getBlockState(new net.minecraft.core.BlockPos(x, y, z)).isAir());
	}

	/** O Corte do Mundo num planalto de verdade: precisa abrir o abismo, cortar o morro e poupar o baú. */
	private void terrenoAberto() {
		preparar(0, 4);
		cmd("gamerule magiasfrieren:corte_do_mundo_destroi true");
		cmd("tp @p 0 -44 0 0 4");
		for (int z = -6; z < 118; z += 25) {
			cmd("fill -40 -60 " + z + " 40 -46 " + (z + 24) + " stone");
			cmd("fill -40 -45 " + z + " 40 -45 " + (z + 24) + " grass_block");
		}
		cmd("tp @p 0 -44 0 0 4");
		cmd("fill -16 -44 40 16 -32 54 stone");
		cmd("fill 7 -44 24 11 -34 28 oak_planks");
		cmd("fill -13 -44 20 -8 -36 25 bricks");
		cmd("setblock 0 -44 16 chest");
		for (int x = -4; x <= 4; x += 4) cmd("summon husk " + x + " -44 22 {NoAI:1b,PersistenceRequired:1b}");
		cmd("time set 1000");
		c.waitTicks(40);
		c.runOnClient(mc -> ClientPlayNetworking.send(new Rede.Acao(Rede.SELECIONAR, Magia.MUNDO.ordinal())));
		c.waitTicks(4);
		foto("w_000");
		c.getInput().pressKey(InputConstants.KEY_X);
		int antes = 0;
		for (int t : new int[] {40, 54, 57, 61, 66, 74, 84, 96, 108, 125}) {
			c.waitTicks(t - antes);
			antes = t;
			foto("w_" + (t < 100 ? "0" : "") + t);
		}
		c.waitTicks(60);
		foto("w_185");
		cmd("tp @p -26 -24 -8 -35 32");
		c.waitTicks(10);
		c.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		cmd("execute as @p at @s run setblock ~ ~-1 ~ barrier");
		cmd("tp @p -26 -24 -8 -35 32");
		c.waitTicks(25);
		foto("w_alto");
		exigir(ar(0, -46, 5) && ar(0, -46, 30) && ar(0, -47, 47) && ar(0, -48, 90), "o abismo deveria ter aberto");
		exigir(!ar(0, -44, 16), "o baú deveria ter sobrado");
		exigir(!ar(38, -46, 30), "longe do corte o chão deveria continuar inteiro");
		exigir(!c.computeOnClient(mc -> Anexos.tem(mc.player, Anexos.CENA)), "a cena do Corte do Mundo deveria soltar o jogador");
		cmd("gamerule magiasfrieren:corte_do_mundo_destroi false");
		cmd("kill @e[type=item]");
		for (int z = -6; z < 118; z += 25) for (int y = -60; y < -28; y += 16) cmd("fill -40 " + y + " " + z + " 40 " + (y + 15) + " " + (z + 24) + " air");
		cmd("tp @p 0 -60 0 0 4");
		c.waitTicks(20);
	}

	private float energiaAgora() {
		return s.getServer().computeOnServer(sv -> Anexos.dados(sv.getPlayerList().getPlayers().getFirst()).energia());
	}

	/** Um clique direito de mão vazia e quanta energia ele gastou. */
	private boolean cliqueConjura() {
		c.waitTicks(4);
		float antes = energiaAgora();
		c.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		c.waitTicks(3);
		boolean gastou = energiaAgora() < antes - 5;
		c.waitTicks(20);
		return gastou;
	}

	/** O botão direito precisa funcionar mirando em bloco e em criatura, e não pode atrapalhar baús. */
	private void botaoDireito() {
		estilo(Magia.SANTUARIO_ESTILO);
		c.runOnClient(mc -> ClientPlayNetworking.send(new Rede.Acao(Rede.SELECIONAR, Magia.DESMANTELAR.ordinal())));
		preparar(0, 70);
		exigir(cliqueConjura(), "o botão direito deveria funcionar mirando no chão");
		preparar(0, 10);
		cmd("summon cow 0 -60 2.4 {NoAI:1b,PersistenceRequired:1b}");
		c.waitTicks(4);
		exigir(cliqueConjura(), "o botão direito deveria funcionar mirando em uma criatura");
		preparar(0, 30);
		cmd("setblock 0 -60 2 chest");
		exigir(!cliqueConjura(), "abrir um baú não deveria soltar a técnica");
		c.runOnClient(mc -> mc.gui.setScreen(null));
		c.waitTicks(4);
		cmd("setblock 0 -60 2 air");
	}

	/** Quantos blocos um Vermelho arranca de uma parede de pedra. */
	private int buraco(int nivel) {
		cmd("execute as @p run magias nivel " + nivel);
		preparar(0, 0);
		cmd("fill -14 -60 8 14 -46 30 stone");
		c.waitTicks(4);
		c.runOnClient(mc -> ClientPlayNetworking.send(new Rede.Acao(Rede.SELECIONAR, Magia.VERMELHO.ordinal())));
		c.waitTicks(4);
		c.getInput().pressKey(InputConstants.KEY_X);
		c.waitTicks(40);
		foto("n_nivel_" + nivel);
		int n = s.getServer().computeOnServer(sv -> {
			int q = 0;
			for (var b : net.minecraft.core.BlockPos.betweenClosed(-14, -60, 8, 14, -46, 30)) if (sv.overworld().getBlockState(b).isAir()) q++;
			return q;
		});
		cmd("fill -14 -60 8 14 -46 30 air");
		return n;
	}

	private void nivelDestroi() {
		estilo(Magia.ILIMITADO);
		cmd("gamerule magiasfrieren:destruir_blocos true");
		int n1 = buraco(1), n25 = buraco(25), n50 = buraco(50);
		System.out.println("[magias] blocos quebrados por nível: 1=" + n1 + " 25=" + n25 + " 50=" + n50);
		exigir(n1 > 0 && n25 > n1 * 2 && n50 > n25 * 1.5, "o estrago deveria crescer com o nível: " + n1 + ", " + n25 + ", " + n50);
		cmd("gamerule magiasfrieren:destruir_blocos false");
		cmd("execute as @p run magias nivel 25");
		cmd("fill -20 -63 -5 20 -62 35 dirt");
		cmd("fill -20 -61 -5 20 -61 35 grass_block");
		camera(CameraType.THIRD_PERSON_BACK);
	}

	/** Parado, andando para cada lado e freando, com o corpo do Itadori. */
	private void passos() {
		estilo(Magia.ITADORI);
		preparar(0, 0);
		c.waitTicks(12);
		lado(80, 5);
		c.waitTicks(6);
		foto("p_parado");
		c.getInput().holdKey(o -> o.keyUp);
		c.waitTicks(14);
		for (int i = 1; i <= 4; i++) {
			c.waitTicks(2);
			foto("p_anda" + i);
		}
		c.getInput().releaseKey(o -> o.keyUp);
		lado(150, 4);
		c.getInput().holdKey(o -> o.keyRight);
		c.waitTicks(12);
		foto("p_lado1");
		c.waitTicks(4);
		foto("p_lado2");
		c.getInput().releaseKey(o -> o.keyRight);
		c.getInput().holdKey(o -> o.keyDown);
		c.waitTicks(12);
		foto("p_re1");
		c.waitTicks(4);
		foto("p_re2");
		c.getInput().releaseKey(o -> o.keyDown);
		lado(80, 5);
		c.getInput().holdKey(o -> o.keySprint);
		c.getInput().holdKey(o -> o.keyUp);
		c.waitTicks(26);
		c.getInput().releaseKey(o -> o.keyUp);
		c.getInput().releaseKey(o -> o.keySprint);
		for (int i = 1; i <= 4; i++) {
			c.waitTicks(3);
			foto("p_freia" + i);
		}
		c.waitTicks(20);
		lado(0, 0);
	}

	/** Com fotos os ticks passam mais devagar que a conta, então quem mede não fotografa. */
	private double[] corrida(int estilo, String nome) {
		if (estilo > 0) corrida(estilo, nome, true);
		return corrida(estilo, nome, false);
	}

	private double[] corrida(int estilo, String nome, boolean fotos) {
		estilo(estilo);
		preparar(0, 0);
		c.waitTicks(12);
		lado(80, 5);
		c.getInput().holdKey(o -> o.keySprint);
		c.getInput().holdKey(o -> o.keyUp);
		c.waitTicks(16);
		double z0 = c.computeOnClient(mc -> mc.player.getZ());
		for (int i = 1; i <= 4; i++) {
			c.waitTicks(3);
			if (fotos) foto("q_" + nome + "_corre" + i);
		}
		c.waitTicks(8);
		double corre = c.computeOnClient(mc -> mc.player.getZ()) - z0, z1 = c.computeOnClient(mc -> mc.player.getZ()), alto = 0;
		c.getInput().holdKeyFor(o -> o.keyJump, 2);
		for (int i = 1; i <= 60; i++) {
			c.waitTicks(1);
			alto = Math.max(alto, c.computeOnClient(mc -> mc.player.getY()) + 60);
			if (fotos && (i == 3 || i == 6 || i == 9 || i == 12 || i == 17)) foto("q_" + nome + "_pulo" + (i < 10 ? "0" : "") + i);
			if (i == 7) c.getInput().pressKey(o -> o.keyJump);
			if (i > 5 && c.computeOnClient(mc -> mc.player.onGround())) break;
		}
		double longe = c.computeOnClient(mc -> mc.player.getZ()) - z1;
		c.getInput().releaseKey(o -> o.keyUp);
		c.getInput().releaseKey(o -> o.keySprint);
		c.waitTicks(20);
		lado(0, 0);
		double vida = s.getServer().computeOnServer(sv -> (double) sv.getPlayerList().getPlayers().getFirst().getMaxHealth());
		exigir(s.getServer().computeOnServer(sv -> sv.getPlayerList().getPlayers().getFirst().getHealth()) > vida - 1, nome + ": a vida deveria estar cheia, sem dano de queda");
		if (!fotos) System.out.printf("[magias] corpo %s: corrida %.2f b/s, altura %.2f, distancia %.2f, vida %.0f%n", nome, corre, alto, longe, vida);
		return new double[] {corre, alto, longe, vida};
	}

	/** Cada personagem corre, pula e aguenta de um jeito, sempre mais que uma pessoa comum. */
	private void corpos() {
		cmd("time set 1000");
		cmd("fill -6 -60 -5 6 -50 35 air");
		passos();
		double[] comum = corrida(0, "comum"), gojo = corrida(Magia.ILIMITADO, "gojo"), sukuna = corrida(Magia.SANTUARIO_ESTILO, "sukuna"), megumi = corrida(Magia.SOMBRAS, "megumi"), itadori = corrida(Magia.ITADORI, "itadori"), naiara = corrida(Magia.NAIARA, "naiara");
		for (double[] q : new double[][] {gojo, sukuna, megumi, itadori, naiara}) {
			exigir(q[0] > comum[0] * 1.15 && q[1] > comum[1] * 1.15 && q[2] > comum[2] * 1.6 && q[3] > comum[3], "todo feiticeiro deveria correr, pular e aguentar mais");
		}
		exigir(itadori[0] > megumi[0] && megumi[0] > gojo[0] && itadori[1] > sukuna[1] && sukuna[2] > megumi[2] * 0.7 && sukuna[3] > gojo[3], "os corpos deveriam ser diferentes entre si");
		// Regeneração do Sukuna e volta ao normal sem técnica
		estilo(Magia.SANTUARIO_ESTILO);
		c.waitTicks(10);
		cmd("damage @p 12 minecraft:magic");
		c.waitTicks(3);
		float antes = s.getServer().computeOnServer(sv -> sv.getPlayerList().getPlayers().getFirst().getHealth());
		c.waitTicks(60);
		exigir(s.getServer().computeOnServer(sv -> sv.getPlayerList().getPlayers().getFirst().getHealth()) > antes + 3, "o Sukuna deveria se curar rápido");
		foto("q_vida");
		cmd("execute as @p run magias tirarpoder");
		c.waitTicks(10);
		exigir(s.getServer().computeOnServer(sv -> sv.getPlayerList().getPlayers().getFirst().getMaxHealth()) == 20, "sem o poder, a vida deveria voltar ao normal");
		exigir(br.magias.frieren.client.MagiasCliente.visaoAjustada, "o ajuste do campo de visão não foi aplicado");
		estilo(Magia.SANTUARIO_ESTILO);
		cmd("time set 12900");
	}

	private double[] onde(String seletor) {
		return s.getServer().computeOnServer(sv -> {
			for (var e : sv.overworld().getAllEntities()) if (net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath().equals(seletor)) return new double[] {e.getX(), e.getY(), e.getZ()};
			return new double[] {0, 0, -999};
		});
	}

	private void gojoNovo() {
		cmd("time set 12900");
		estilo(Magia.ILIMITADO);
		tecnica(Magia.VERMELHO, 40, 6, 10, 13, 15, 18, 24);
		filmar(Magia.VERMELHO, 70, 4, 50, 4, 8, 12, 14, 18, 26);
		tecnica(Magia.TELEPORTE, 20, 3, 5, 9);
		exigir(onde("player")[2] > 8, "o teletransporte deveria levar até as costas do alvo: " + onde("player")[2]);
		filmar(Magia.TELEPORTE, 90, 9, 30, 2, 4, 7);
		tecnica(Magia.ORBITAL, 40, 9, 16, 22, 28, 34);
		filmar(Magia.ORBITAL, 70, 6, 50, 10, 17, 24, 30);
		tecnica(Magia.PRESSAO, 30, 9, 16, 26);
		preparar(0, 4);
		cmd("summon iron_golem 0 -60 4 {PersistenceRequired:1b}");
		c.waitTicks(5);
		c.getInput().pressKey(InputConstants.KEY_X);
		double foi = 0;
		for (int t = 0; t < 34; t++) {
			c.waitTicks(1);
			foi = Math.max(foi, onde("iron_golem")[2]);
		}
		exigir(foi > 9, "a Pressão deveria empurrar o golem: " + foi);
		filmar(Magia.PRESSAO, 75, 8, 40, 5, 12, 22);
		tecnica(Magia.RELANCE, 60, 8, 12, 15, 21, 27, 34);
		// O alvo vem até o punho e sai voando
		preparar(0, 4);
		cmd("summon iron_golem 0 -60 12 {PersistenceRequired:1b}");
		c.runOnClient(mc -> ClientPlayNetworking.send(new Rede.Acao(Rede.SELECIONAR, Magia.ATRACAO.ordinal())));
		lado(75, 8);
		c.waitTicks(6);
		c.getInput().pressKey(InputConstants.KEY_X);
		double perto = 99;
		for (int t = 1; t <= 24; t++) {
			c.waitTicks(1);
			if (t == 5 || t == 9 || t == 13 || t == 15 || t == 18 || t == 23) foto("g_punho_azul_" + (t < 10 ? "0" : "") + t);
			perto = Math.min(perto, onde("iron_golem")[2]);
		}
		exigir(perto < 5, "o Punho do Azul deveria puxar o alvo: " + perto);
		lado(0, 0);
		c.waitTicks(30);
		solto("gojo novo");
	}

	/** A alma precisa ter a forma de quem levou o golpe. */
	private void almas() {
		cmd("time set 1000");
		estilo(Magia.ITADORI);
		for (String mob : new String[] {"cow", "spider", "iron_golem", "villager", "creeper", "skeleton", "wolf"}) {
			preparar(0, mob.equals("iron_golem") ? 0 : 18);
			cmd("summon " + mob + " 0 -60 2.7 {NoAI:1b,PersistenceRequired:1b,Rotation:[150f,0f]}");
			c.runOnClient(mc -> ClientPlayNetworking.send(new Rede.Acao(Rede.SELECIONAR, Magia.ALMA.ordinal())));
			lado(70, 5);
			c.waitTicks(6);
			c.getInput().pressKey(InputConstants.KEY_X);
			c.waitTicks(11);
			foto("z_alma_" + mob);
			c.waitTicks(5);
			if (mob.equals("cow")) foto("z_alma_volta");
			c.waitTicks(40);
		}
		lado(0, 0);
		cmd("time set 12900");
	}

	private float vidaDe(String tipo) {
		return s.getServer().computeOnServer(sv -> {
			for (var e : sv.overworld().getAllEntities()) if (e instanceof net.minecraft.world.entity.LivingEntity v && net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath().equals(tipo)) return v.getHealth();
			return -1f;
		});
	}

	private void naiara() {
		estilo(Magia.NAIARA);
		c.waitTicks(8);
		tecnica(Magia.FASE, 30, 4, 7, 12);
		exigir(onde("player")[2] > 7, "o Passo de Fase deveria levar até o alvo: " + onde("player")[2]);
		tecnica(Magia.ONDA, 40, 10, 14, 20, 28);
		tecnica(Magia.REFLUXO, 40, 12, 20, 28, 40, 54);
		tecnica(Magia.ESPELHO, 110, 8, 16, 40);
		tecnica(Magia.CORRENTE, 150, 14, 30, 60);
		tecnica(Magia.PLENA, 40, 12, 24, 60, 140, 220);
		tecnica(Magia.ECLIPSE, 60, 30, 42, 50, 70, 80);
		tecnica(Magia.QUEDA, 90, 50, 62, 70, 74, 78, 88, 104);
		cmd("fill -30 -60 -30 30 -56 45 air");
		cmd("fill -30 -55 -30 30 -50 45 air");
		cmd("fill -30 -63 -30 30 -62 45 dirt");
		cmd("fill -30 -61 -30 30 -61 45 grass_block");
		filmar(Magia.FASE, 90, 9, 40, 3, 5, 8, 12);
		filmar(Magia.ONDA, 80, 10, 50, 11, 16, 24);
		filmar(Magia.REFLUXO, 80, 11, 60, 12, 20, 29, 52);
		filmar(Magia.ESPELHO, 60, 4, 110, 10, 24);
		filmar(Magia.CORRENTE, 65, 9, 150, 12, 30);
		filmar(Magia.PLENA, 30, 5, 240, 8, 14, 30);
		filmar(Magia.ECLIPSE, 75, 22, 80, 34, 48, 66);
		tecnica(Magia.PLENILUNIO, 60, 20, 50, 76, 84, 98, 130, 200, 300, 318, 326, 340);
		solto("naiara");
		// O espelho devolve o golpe a quem bateu
		cmd("time set 12900");
		preparar(0, 4);
		cmd("summon husk 0 -60 2 {PersistenceRequired:1b}");
		c.runOnClient(mc -> ClientPlayNetworking.send(new Rede.Acao(Rede.SELECIONAR, Magia.ESPELHO.ordinal())));
		c.waitTicks(4);
		c.getInput().pressKey(InputConstants.KEY_X);
		c.waitTicks(8);
		float cheia = vidaDe("husk");
		cmd("damage @p 5 minecraft:mob_attack by @e[type=husk,limit=1]");
		c.waitTicks(4);
		float depois = vidaDe("husk");
		exigir(depois < cheia, "o espelho deveria devolver o golpe: " + cheia + " -> " + depois);
		// Dissipação: um golpe pelas costas, fora do espelho, dói menos do que deveria
		float eraVida = s.getServer().computeOnServer(sv -> sv.getPlayerList().getPlayers().getFirst().getHealth());
		cmd("execute positioned 0 -60 -2 run summon zombie ~ ~ ~ {NoAI:1b,PersistenceRequired:1b}");
		cmd("damage @p 12 minecraft:mob_attack by @e[type=zombie,limit=1]");
		c.waitTicks(3);
		float perdeu = eraVida - s.getServer().computeOnServer(sv -> sv.getPlayerList().getPlayers().getFirst().getHealth());
		System.out.println("[magias] dissipação: 12 viraram " + perdeu);
		exigir(perdeu < 9 && perdeu > 0, "a dissipação deveria reduzir o golpe: " + perdeu);
		// Usar de novo quebra o espelho e os cacos acertam quem está na frente
		cmd("kill @e[type=!player]");
		c.waitTicks(3);
		cmd("summon husk 0 -60 6 {NoAI:1b,PersistenceRequired:1b}");
		lado(65, 6);
		c.waitTicks(3);
		cheia = vidaDe("husk");
		c.getInput().pressKey(InputConstants.KEY_X);
		int foi = 0;
		for (int t : new int[] {4, 7, 9, 12, 16, 22}) {
			c.waitTicks(t - foi);
			foi = t;
			foto("m_espelho_quebra_" + (t < 10 ? "0" : "") + t);
		}
		depois = vidaDe("husk");
		exigir(depois < cheia, "os cacos do espelho deveriam ferir: " + cheia + " -> " + depois);
		lado(0, 0);
		c.waitTicks(40);
		cmd("kill @e[type=!player]");
		estilo(Magia.SANTUARIO_ESTILO);
	}

	private void itadori() {
		estilo(Magia.ITADORI);
		c.waitTicks(8);
		exigir(s.getServer().computeOnServer(sv -> sv.getPlayerList().getPlayers().getFirst().getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.JUMP_STRENGTH)) > 0.5, "o corpo do Itadori deveria pular mais alto");
		tecnica(Magia.RAJADA, 40, 8, 20, 40, 44);
		tecnica(Magia.CHUTE, 40, 7, 13, 16, 24);
		tecnica(Magia.PERFURANTE, 40, 12, 18, 22, 32);
		tecnica(Magia.ALMA, 40, 9, 13, 16, 20);
		tecnica(Magia.SEQUENCIA, 60, 8, 16, 27, 38, 49, 52);
		filmar(Magia.RAJADA, 70, 5, 50, 5, 14, 23, 34, 38, 42);
		filmar(Magia.CHUTE, 80, 7, 40, 3, 7, 10, 13, 18);
		filmar(Magia.PERFURANTE, 60, 5, 40, 4, 12, 17, 24);
		filmar(Magia.ALMA, 75, 5, 40, 4, 8, 12, 16);
		filmar(Magia.SEQUENCIA, 70, 9, 70, 8, 15, 26, 37, 48);
		solto("itadori");
		lado(0, 0);
		cmd("time set 12900");
		cmd("execute as @p run magias tirarpoder");
		c.waitTicks(8);
		exigir(s.getServer().computeOnServer(sv -> sv.getPlayerList().getPlayers().getFirst().getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.JUMP_STRENGTH)) < 0.45, "sem o poder, o corpo deveria voltar ao normal");
		estilo(Magia.SANTUARIO_ESTILO);
	}

	/** Usa a técnica com a câmera normal do jogo. */
	private void tecnica(Magia m, int espera, int... ticks) {
		preparar(0, 4);
		if (m == Magia.PUNHO || m == Magia.CLIVAR || m == Magia.RAJADA || m == Magia.ALMA) cmd("summon husk 0 -60 2.6 {NoAI:1b,PersistenceRequired:1b}");
		else alvos();
		if (m == Magia.SEQUENCIA) cmd("summon husk 0 -60 6 {NoAI:1b,PersistenceRequired:1b,Health:20f}");
		c.runOnClient(mc -> ClientPlayNetworking.send(new Rede.Acao(Rede.SELECIONAR, m.ordinal())));
		c.waitTicks(4);
		float antesE = c.computeOnClient(mc -> Anexos.dados(mc.player).energia());
		c.getInput().pressKey(InputConstants.KEY_X);
		c.waitTicks(3);
		float menor = c.computeOnClient(mc -> Anexos.dados(mc.player).energia());
		int antes = 3;
		for (int t : ticks) {
			c.waitTicks(t - antes);
			antes = t;
			menor = Math.min(menor, c.computeOnClient(mc -> Anexos.dados(mc.player).energia()));
			foto("j_" + m.id + "_" + (t < 10 ? "00" : t < 100 ? "0" : "") + t);
		}
		exigir(menor < antesE, m.id + " deveria gastar energia: " + antesE + " -> " + menor);
		c.waitTicks(espera);
	}

	private static void exigir(boolean ok, String msg) {
		if (!ok) throw new AssertionError(msg);
	}

	private float mana() {
		return c.computeOnClient(mc -> Anexos.dados(mc.player).mana());
	}

	// ------------------------------------------------------------------ medidor de tremedeira

	private static final java.util.List<double[]> QUADROS = new java.util.ArrayList<>();
	private static final String[] CANAIS = {"tick", "x", "y", "z", "corpo", "cabeca", "olharX", "camYaw", "camPitch", "camX", "camY", "camZ", "tremor", "estado",
			"voo.lean", "voo.y", "voo.braco", "mag.braco", "mag.torso", "mag.cabeca", "mag.perna"};
	private static boolean gravando;

	private static double osso(net.minecraft.world.entity.player.Player p, String camada, String nome, boolean posicao, float pt) {
		var l = com.zigythebird.playeranim.api.PlayerAnimationAccess.getPlayerAnimationLayer(p, br.magias.frieren.MagiasFrieren.id(camada));
		if (l == null || !l.isActive()) return 0;
		var o = new com.zigythebird.playeranimcore.bones.PlayerAnimBone(nome);
		l.get3DTransform(o);
		return posicao ? o.position.y : Math.toDegrees(o.rotation.x);
	}

	private static void ligarMedidor() {
		net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.COLLECT_SUBMITS.register(ctx -> {
			var mc = net.minecraft.client.Minecraft.getInstance();
			var p = mc.player;
			if (!gravando || p == null) return;
			float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
			var o = p.getPosition(pt);
			var cam = ctx.levelState().cameraRenderState;
			QUADROS.add(new double[] {p.tickCount + pt, o.x, o.y, o.z, net.minecraft.util.Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot), net.minecraft.util.Mth.rotLerp(pt, p.yHeadRotO, p.yHeadRot), p.getViewXRot(pt),
					cam.yRot, cam.xRot, cam.pos.x, cam.pos.y, cam.pos.z, br.magias.frieren.client.Tremor.angulo(0), p.getAttachedOrElse(Anexos.ESTADO, 0),
					osso(p, "camada_voo", "body", false, pt), osso(p, "camada_voo", "body", true, pt), osso(p, "camada_voo", "right_arm", false, pt),
					osso(p, "camada_magia", "right_arm", false, pt), osso(p, "camada_magia", "torso", false, pt), osso(p, "camada_magia", "head", false, pt), osso(p, "camada_magia", "right_leg", false, pt)});
		});
	}

	/** Conta as idas e voltas de cada canal, em janelas de 20 ticks: um corpo parado não pode ficar mudando de sentido. */
	private static void relatorio(String nome) {
		System.out.println("MEDIDA " + nome + " quadros=" + QUADROS.size());
		if (QUADROS.isEmpty()) return;
		double t0 = QUADROS.getFirst()[0];
		for (int k = 1; k < CANAIS.length; k++) {
			StringBuilder b = new StringBuilder();
			int j = 0;
			while (j < QUADROS.size()) {
				double ini = QUADROS.get(j)[0], soma = 0, ant = 0, min = 1e9, max = -1e9;
				int voltas = 0;
				for (; j < QUADROS.size() && QUADROS.get(j)[0] < ini + 20; j++) {
					double v = QUADROS.get(j)[k];
					min = Math.min(min, v);
					max = Math.max(max, v);
					if (j > 0) {
						double d = v - QUADROS.get(j - 1)[k];
						if (Math.abs(d) > 0.004) {
							if (d * ant < 0) {
								voltas++;
								soma += Math.abs(d);
							}
							ant = d;
						}
					}
				}
				if (voltas > 3) b.append(String.format(java.util.Locale.ROOT, " [%d: %dx soma %.2f faixa %.2f]", Math.round(ini - t0), voltas, soma, max - min));
			}
			if (!b.isEmpty()) System.out.println("MEDIDA " + nome + " " + CANAIS[k] + b);
		}
	}

	private void medir(String nome, boolean voando, boolean infinito, boolean inimigos, boolean mouse, boolean criativo) {
		preparar(0, 4);
		cmd("gamemode " + (criativo ? "creative" : "survival") + " @p");
		if (inimigos) for (int i = 0; i < 6; i++) cmd("summon zombie " + (i - 3) + " -60 " + (2 + i % 2) + " {PersistenceRequired:1b}");
		if (infinito) c.getInput().pressKey(InputConstants.KEY_C);
		if (voando) {
			c.getInput().pressKey(InputConstants.KEY_G);
			c.waitTicks(4);
			c.getInput().holdKeyFor(o -> o.keyJump, 14);
			c.waitTicks(20);
		}
		c.runOnClient(mc -> ClientPlayNetworking.send(new Rede.Acao(Rede.SELECIONAR, Magia.VAZIO.ordinal())));
		c.waitTicks(4);
		c.runOnClient(mc -> {
			QUADROS.clear();
			gravando = true;
		});
		c.getInput().pressKey(InputConstants.KEY_X);
		for (int t = 0; t < 372; t++) {
			if (mouse) {
				double g = Math.sin(t * 0.7) * 14;
				c.runOnClient(mc -> mc.player.turn(g, g * 0.3));
			}
			c.waitTicks(1);
			if (t == 90 || t == 200 || t == 170) foto("t_" + nome + "_" + t);
		}
		c.runOnClient(mc -> {
			gravando = false;
			relatorio(nome);
		});
		c.waitTicks(20);
		if (infinito) c.getInput().pressKey(InputConstants.KEY_C);
		if (voando && c.computeOnClient(mc -> Anexos.tem(mc.player, Anexos.VOANDO))) c.getInput().pressKey(InputConstants.KEY_G);
		c.waitTicks(20);
	}

	/** Braço parado não pode ir e voltar: era assim que o corpo tremia na expansão. */
	private void semTremer() {
		c.runOnClient(mc -> ligarMedidor());
		medir("parado", false, false, false, false, false);
		double vai = c.computeOnClient(mc -> {
			double t0 = QUADROS.getFirst()[0], soma = 0, ant = 0;
			for (int i = 1; i < QUADROS.size(); i++) {
				double t = QUADROS.get(i)[0] - t0, d = QUADROS.get(i)[17] - QUADROS.get(i - 1)[17];
				if (t < 82 || t > 135 || Math.abs(d) < 0.01) continue;
				if (d * ant < 0) soma += Math.abs(d);
				ant = d;
			}
			return soma;
		});
		System.out.println("MEDIDA tremida total " + vai);
		exigir(vai < 3, "o corpo treme na expansão: " + vai);
		medir("voando", true, false, false, true, false);
		cmd("gamemode survival @p");
	}

	/** Segura a tecla da técnica e fotografa enquanto segura e depois de soltar. */
	private void segurar(Magia m, String nome, float angulo, float distancia, int solta, int[] antes, int[] depois) {
		preparar(0, 4);
		alvos();
		c.runOnClient(mc -> ClientPlayNetworking.send(new Rede.Acao(Rede.SELECIONAR, m.ordinal())));
		lado(angulo, distancia);
		c.waitTicks(6);
		c.getInput().holdKey(InputConstants.KEY_X);
		int t = 0;
		for (int q : antes) {
			c.waitTicks(q - t);
			t = q;
			foto("h_" + nome + "_" + (q < 100 ? "0" : "") + q);
		}
		c.waitTicks(solta - t);
		c.getInput().releaseKey(InputConstants.KEY_X);
		t = 0;
		for (int q : depois) {
			c.waitTicks(q - t);
			t = q;
			foto("h_" + nome + "_z" + (q < 10 ? "0" : "") + q);
		}
		c.waitTicks(80);
		solto(nome);
		lado(0, 0);
	}

	/** A mesma detonação com a câmera de cena. */
	private void roxoCinema() {
		preparar(0, 4);
		alvos();
		c.runOnClient(mc -> ClientPlayNetworking.send(new Rede.Acao(Rede.SELECIONAR, Magia.ROXO.ordinal())));
		c.waitTicks(4);
		c.getInput().holdKey(InputConstants.KEY_X);
		c.waitTicks(150);
		foto("h_roxoCena_segura");
		c.getInput().releaseKey(InputConstants.KEY_X);
		int t = 0;
		for (int q : new int[] {5, 9, 13, 18, 26, 40, 60, 75}) {
			c.waitTicks(q - t);
			t = q;
			foto("h_roxoCena_z" + (q < 10 ? "0" : "") + q);
		}
		c.waitTicks(60);
	}

	private void vooIlimitado() {
		cmd("time set 6000");
		preparar(0, 0);
		c.getInput().pressKey(InputConstants.KEY_G);
		c.waitTicks(6);
		foto("v_decolagem");
		c.getInput().holdKeyFor(o -> o.keyJump, 20);
		for (float a : new float[] {0, 60, 120, 180}) {
			lado(a, 3.6f);
			c.waitTicks(14);
			foto("v_pairar_" + (int) a);
		}
		lado(75, 4.2f);
		c.getInput().holdKey(o -> o.keyUp);
		c.waitTicks(12);
		foto("v_anda");
		c.getInput().holdKey(o -> o.keySprint);
		c.waitTicks(16);
		foto("v_rapido_lado");
		lado(20, 4.2f);
		c.waitTicks(3);
		foto("v_rapido_frente");
		lado(0, 0);
		c.waitTicks(3);
		foto("v_rapido_costas");
		lado(60, 4.2f);
		for (int i = 0; i < 24; i++) {
			c.runOnClient(mc -> mc.player.setYRot(mc.player.getYRot() + 6));
			c.waitTicks(1);
			if (i % 6 == 5) foto("v_curva_" + i);
		}
		c.waitTicks(14);
		foto("v_reto");
		c.getInput().releaseKey(o -> o.keyUp);
		c.getInput().releaseKey(o -> o.keySprint);
		for (int i = 1; i <= 5; i++) {
			c.waitTicks(4);
			foto("v_freia_" + i);
		}
		lado(0, 0);
		c.waitTicks(20);
		c.getInput().pressKey(InputConstants.KEY_G);
		c.waitTicks(60);
		exigir(c.computeOnClient(mc -> !Anexos.tem(mc.player, Anexos.VOANDO)), "o voo do Ilimitado deveria acabar");
		cmd("time set 12900");
	}

	private void diagnostico() {
		c.runOnClient(mc -> ligarMedidor());
		cmd("clear @p");
		estilo(Magia.ILIMITADO);
		camera(CameraType.THIRD_PERSON_BACK);
		medir("parado", false, false, false, false, false);
		medir("infinito", false, true, false, false, false);
		medir("inimigos", false, true, true, false, false);
		medir("mouse", false, false, false, true, false);
		medir("voando", true, false, false, false, false);
		medir("criativo", true, true, false, false, true);
	}

	@Override
	public void runTest(ClientGameTestContext ctx) {
		c = ctx;
		c.getInput().resizeWindow(1280, 720);
		c.runOnClient(mc -> mc.options.guiScale().set(2));
		try (TestSingleplayerContext mundo = ctx.worldBuilder().create()) {
			s = mundo;
			cmd("gamerule advance_time false");
			cmd("gamerule mob_drops false");
			exigir(s.getServer().computeOnServer(sv -> sv.overworld().getGameRules().get(br.magias.frieren.Regras.CORTE_DO_MUNDO_DESTROI)), "o Corte do Mundo deveria vir abrindo o terreno");
			cmd("gamerule magiasfrieren:corte_do_mundo_destroi false");
			cmd("gamerule magiasfrieren:destruir_blocos false");
			cmd("time set 12900");
			cmd("gamemode survival @p");
			cmd("difficulty normal");
			cmd("give @p magiasfrieren:cajado_viajante");
			cmd("execute as @p run magias nivel 25");
			preparar(0, 4);
			mundo.getConnection().waitForChunksRender();
			c.waitTicks(20);
			if (DIAGNOSTICO) {
				diagnostico();
				return;
			}
			foto("a_primeira_pessoa");
			camera(CameraType.THIRD_PERSON_FRONT);
			c.waitTicks(3);
			foto("a_frente");
			camera(CameraType.THIRD_PERSON_BACK);

			float antes = mana();
			for (Magia m : Magia.lista(0)) {
				preparar(0, m == Magia.FLORES ? 25 : 4);
				if (m != Magia.FLORES) alvos();
				switch (m) {
					case ZOLTRAAK -> conjurar(m, 9, 12);
					case SALVA -> conjurar(m, 9, 18);
					case CORTE -> conjurar(m, 6, 9, 11, 14);
					case RAIO -> conjurar(m, 16);
					case CHAMAS -> conjurar(m, 14, 34, 50);
					case PASSO -> conjurar(m, 3, 7);
					case FLORES -> conjurar(m, 14, 40);
					case TORRENTE -> conjurar(m, 10, 18, 24);
					case ESTRELAS -> conjurar(m, 13, 22, 30);
					case GEADA -> conjurar(m, 16, 24, 50);
					default -> { }
				}
			}
			exigir(mana() <= antes, "a mana deveria ter sido gasta");
			int xp = c.computeOnClient(mc -> Math.round(Anexos.dados(mc.player).xp()) + Anexos.dados(mc.player).nivel() * 1000);
			exigir(xp > 25001, "acertar alvos deveria dar xp");

			filmar(Magia.ZOLTRAAK, 60, 4, 25, 3, 6, 8, 12);
			filmar(Magia.SALVA, 60, 4, 45, 5, 11, 14, 20);
			filmar(Magia.CORTE, 60, 6, 35, 2, 5, 8, 9, 10, 12, 15, 20);
			filmar(Magia.CORTE, 160, 6, 35, 5, 9, 11, 14);
			filmar(Magia.RAIO, 60, 4, 45, 4, 11, 15, 20);
			filmar(Magia.CHAMAS, 80, 9, 60, 5, 10, 15, 20, 32, 44);
			filmar(Magia.FLORES, 40, 4, 50, 8, 16, 24, 34);
			filmar(Magia.PASSO, 90, 5, 30, 2, 5);
			filmar(Magia.TORRENTE, 70, 8, 50, 6, 11, 14, 18, 24, 30);
			filmar(Magia.ESTRELAS, 60, 8, 50, 6, 14, 20, 25, 30, 36);
			filmar(Magia.GEADA, 70, 12, 90, 9, 15, 20, 26, 34, 48, 70);
			arcano();
			lado(0, 0);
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
			lado(75, 4.5f);
			c.waitTicks(3);
			foto("e_pairar_lado");
			c.getInput().holdKey(o -> o.keyUp);
			for (int i = 0; i < 4; i++) {
				c.waitTicks(4);
				foto("e_lado_1acelera" + i);
			}
			c.getInput().holdKey(o -> o.keySprint);
			for (int i = 0; i < 6; i++) {
				c.waitTicks(4);
				foto("e_lado_2rapido" + i);
			}
			lado(0, 0);
			c.waitTicks(2);
			foto("e_rapido_costas");
			for (int i = 0; i < 8; i++) {
				c.runOnClient(mc -> mc.player.setYRot(mc.player.getYRot() + 9));
				c.waitTicks(1);
			}
			for (int i = 0; i < 14; i++) {
				c.runOnClient(mc -> mc.player.setYRot(mc.player.getYRot() + 6));
				c.waitTicks(1);
			}
			foto("e_curva_direita");
			c.waitTicks(20);
			lado(75, 4.5f);
			c.waitTicks(2);
			c.getInput().releaseKey(o -> o.keyUp);
			c.getInput().releaseKey(o -> o.keySprint);
			c.waitTicks(4);
			foto("e_lado_3freia0");
			c.waitTicks(5);
			foto("e_lado_3freia1");
			lado(0, 0);
			c.waitTicks(30);
			c.getInput().pressKey(InputConstants.KEY_G);
			c.waitTicks(50);
			exigir(c.computeOnClient(mc -> !Anexos.tem(mc.player, Anexos.VOANDO) && !mc.player.getAbilities().mayfly), "o voo deveria ter terminado");
			vida = c.computeOnClient(mc -> mc.player.getHealth());
			foto("e_fim");
			exigir(vida >= 20, "sair do voo no ar não deveria machucar, vida " + vida);
			c.waitTicks(40);
			jujutsu();
		}
	}

	private long vivos(net.minecraft.world.entity.EntityType<?> tipo) {
		return c.computeOnClient(mc -> {
			long n = 0;
			for (var e : mc.level.entitiesForRendering()) if (e.getType() == tipo && e.isAlive()) n++;
			return n;
		});
	}

	private void jujutsu() {
		cmd("time set 12900");
		camera(CameraType.THIRD_PERSON_BACK);

		// As trilhas do mod e o pacote pessoal (aqui, um de mentira que vem no jar de teste)
		exigir(c.computeOnClient(mc -> mc.getSoundManager().getSoundEvent(br.magias.frieren.MagiasFrieren.id("dominio.vazio")) != null), "falta a trilha do domínio");
		exigir(c.computeOnClient(mc -> mc.getSoundManager().getSoundEvent(net.minecraft.resources.Identifier.fromNamespaceAndPath("magiasfrieren_pessoal", "fuga.solta")) != null), "o pacote pessoal não foi lido");
		exigir(c.computeOnClient(mc -> mc.getSoundManager().getSoundEvent(br.magias.frieren.MagiasFrieren.id("corte.fio")) != null), "faltou o som dos cortes");

		// As duas abas do criativo, cada uma com os seus itens
		c.runOnClient(mc -> {
			for (String n : new String[] {"magias", "jujutsu"}) {
				var aba = net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.getValue(br.magias.frieren.MagiasFrieren.id(n));
				if (aba == null) throw new AssertionError("falta a aba " + n);
			}
		});

		// Pergaminho de verdade, usado com o botão direito
		cmd("clear @p");
		cmd("give @p magiasfrieren:pergaminho_ilimitado");
		preparar(0, 4);
		c.waitTicks(4);
		c.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		c.waitTicks(8);
		foto("j_pergaminho");
		exigir(c.computeOnClient(mc -> Anexos.dados(mc.player).estilo() == Magia.ILIMITADO && mc.player.getMainHandItem().isEmpty()), "o pergaminho deveria despertar o Ilimitado e sumir");

		tecnica(Magia.AZUL, 40, 14, 34, 58);
		tecnica(Magia.VERMELHO, 40, 12, 15, 19);
		tecnica(Magia.ROXO, 60, 20, 40, 52, 60);
		filmar(Magia.AZUL, 50, 4, 60, 4, 8, 14);
		filmar(Magia.VERMELHO, 60, 4, 40, 6, 11, 14, 16);
		filmar(Magia.ROXO, 40, 4, 70, 8, 22, 38, 47);
		vooIlimitado();
		segurar(Magia.AZUL, "azul1", 60, 6, 50, new int[] {20, 45}, new int[] {3, 7});
		segurar(Magia.AZUL, "azul2", 60, 7, 90, new int[] {70, 88}, new int[] {4, 12, 22});
		segurar(Magia.VERMELHO, "vermelho1", 60, 6, 36, new int[] {18, 32}, new int[] {2, 5, 9});
		segurar(Magia.VERMELHO, "vermelho2", 60, 7, 72, new int[] {58, 70}, new int[] {2, 5, 14});
		segurar(Magia.ROXO, "roxo2", 50, 7, 116, new int[] {60, 80, 112}, new int[] {2, 6, 14});
		segurar(Magia.AZUL, "azul3", 160, 6, 90, new int[] {20, 45, 70, 88}, new int[] {4, 10, 22});
		segurar(Magia.ROXO, "roxo150", 60, 7, 88, new int[] {60, 78}, new int[] {3, 10});
		segurar(Magia.ROXO, "roxo3", 60, 12, 170, new int[] {76, 90, 110, 135, 165}, new int[] {5, 9, 13, 18, 30});
		segurar(Magia.ROXO, "roxoLonge", 60, 44, 170, new int[] {165}, new int[] {9, 13, 18, 26, 40, 55, 70});
		exigir(c.computeOnClient(mc -> {
			for (var e : mc.level.entitiesForRendering()) if (e instanceof net.minecraft.world.entity.monster.Enemy && e.isAlive()) return false;
			return true;
		}), "o Roxo a 200% deveria apagar quem está em volta");
		exigir(c.computeOnClient(mc -> !Anexos.tem(mc.player, Anexos.VOANDO) && mc.player.getHealth() >= 20), "depois do Roxo ele deveria descer inteiro");
		roxoCinema();
		semTremer();
		tecnica(Magia.VAZIO, 60, 8, 30, 60, 100, 125, 146, 150, 156, 175, 215, 236, 250, 296, 308, 325, 340, 359, 366, 374);

		// Infinito contra uma flecha
		preparar(0, 4);
		camera(CameraType.THIRD_PERSON_FRONT);
		c.getInput().pressKey(InputConstants.KEY_C);
		c.waitTicks(5);
		exigir(c.computeOnClient(mc -> Anexos.tem(mc.player, Anexos.INFINITO)), "o Infinito deveria ligar");
		cmd("summon arrow 0 -58.4 7 {Motion:[0.0,0.1,-1.6]}");
		c.waitTicks(7);
		foto("j_infinito");
		c.waitTicks(20);
		float vida = c.computeOnClient(mc -> mc.player.getHealth());
		exigir(vida >= 20, "o Infinito deveria segurar a flecha, vida " + vida);
		c.getInput().pressKey(InputConstants.KEY_C);
		c.waitTicks(5);
		camera(CameraType.THIRD_PERSON_BACK);
		c.getInput().holdKey(InputConstants.KEY_Z);
		c.waitTicks(12);
		foto("j_roda");
		c.getInput().releaseKey(InputConstants.KEY_Z);
		c.waitTicks(5);

		estilo(Magia.SANTUARIO_ESTILO);
		tecnica(Magia.DESMANTELAR, 30, 5, 9);
		tecnica(Magia.CLIVAR, 30, 6, 9, 13);
		tecnica(Magia.ENXURRADA, 50, 9, 20, 36);
		tecnica(Magia.GRADE, 40, 15, 18, 22);
		tecnica(Magia.TEIA, 50, 13, 19, 28, 42);
		tecnica(Magia.MUNDO, 90, 20, 32, 45, 51, 55, 58, 64, 80, 96, 112);
		pularCena();
		filmar(Magia.ENXURRADA, 50, 5, 40, 8, 13, 18, 30);
		filmar(Magia.GRADE, 70, 8, 40, 6, 11, 14, 18, 23);
		filmar(Magia.TEIA, 40, 8, 50, 6, 12, 18, 28);
		filmar(Magia.MUNDO, 150, 9, 70, 20, 44, 53, 57, 66, 84);
		fuga();
		filmar(Magia.DESMANTELAR, 50, 4, 30, 2, 4, 7);
		filmar(Magia.CLIVAR, 70, 4, 30, 3, 6, 10);
		tecnica(Magia.SANTUARIO, 60, 14, 50, 60, 75, 105, 120, 150, 180, 205, 218, 232, 240, 246, 252, 262, 276, 300, 400, 440, 450, 462);

		terrenoAberto();
		botaoDireito();
		nivelDestroi();
		gojoNovo();
		itadori();
		naiara();
		almas();
		corpos();

		// Tirar o poder pelo comando
		cmd("execute as @p run magias tirarpoder");
		c.waitTicks(5);
		exigir(c.computeOnClient(mc -> Anexos.dados(mc.player).estilo() == 0 && Anexos.dados(mc.player).nivel() >= 25), "o comando deveria tirar a técnica e manter o nível");
		c.getInput().pressKey(InputConstants.KEY_X);
		c.waitTicks(10);
		solto("sem poder");

		estilo(Magia.SOMBRAS);
		tecnica(Magia.LOBOS, 10, 8, 18, 30, 50);
		exigir(vivos(br.magias.frieren.Criaturas.LOBO) == 2, "deveriam existir dois lobos");
		cmd("kill @e[type=zombie]");
		cmd("time set 1000");
		c.waitTicks(30);
		foco(br.magias.frieren.Criaturas.LOBO, 35, 3);
		c.waitTicks(3);
		foto("k_lobos_0");
		c.waitTicks(6);
		foto("k_lobos_1");
		lado(0, 0);
		cmd("time set 12900");
		tecnica(Magia.AVE, 10, 20, 40, 60);
		exigir(vivos(br.magias.frieren.Criaturas.AVE) == 1, "deveria existir uma ave");
		cmd("kill @e[type=zombie]");
		cmd("time set 1000");
		foco(br.magias.frieren.Criaturas.AVE, 40, 4);
		for (int i = 0; i < 3; i++) {
			c.waitTicks(4);
			foto("k_ave_" + i);
		}
		lado(0, 0);
		cmd("time set 12900");
		tecnica(Magia.MERGULHO, 30, 4, 8);
		tecnica(Magia.COLOSSO, 10, 20, 36, 60, 90);
		exigir(vivos(br.magias.frieren.Criaturas.COLOSSO) == 1, "deveria existir um colosso");
		cmd("time set 1000");
		cmd("summon iron_golem 0 -60 7 {PersistenceRequired:1b}");
		foco(br.magias.frieren.Criaturas.COLOSSO, 40, 7);
		for (int i = 0; i < 6; i++) {
			c.waitTicks(5);
			foto("k_colosso_" + i);
		}
		lado(0, 0);
		cmd("time set 12900");
		filmar(Magia.LOBOS, 20, 7, 40, 6, 14, 20);
		filmar(Magia.AVE, 20, 8, 40, 5, 10, 16);
		filmar(Magia.COLOSSO, 20, 10, 50, 8, 22, 34, 42);
		filmar(Magia.INVESTIDA, 80, 5, 50, 2, 6, 10, 14);
		tecnica(Magia.JARDIM, 60, 9, 20, 40, 58, 62, 68, 78, 95, 130, 168, 180, 220, 262, 270);
		solto("jardim");

		filmar(Magia.PUNHO, 80, 4, 30, 3, 6, 9, 12);
		tecnica(Magia.PUNHO, 30, 7, 13);
		tecnica(Magia.INVESTIDA, 40, 6, 14, 24, 34);

		// Sequência de socos comuns
		preparar(0, 4);
		cmd("summon iron_golem 0 -60 2.6 {NoAI:1b,PersistenceRequired:1b}");
		lado(80, 4);
		c.waitTicks(6);
		for (int i = 1; i <= 4; i++) {
			c.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			c.waitTicks(3);
			foto("s_soco_" + i + "a");
			c.waitTicks(3);
			foto("s_soco_" + i + "b");
			c.waitTicks(8);
		}
		c.waitTicks(16);
		foto("s_soco_volta");
		solto("soco");
		c.getInput().holdKey(InputConstants.KEY_C);
		c.waitTicks(12);
		foto("s_guarda");
		c.getInput().releaseKey(InputConstants.KEY_C);
		c.waitTicks(10);
		lado(0, 0);
		preparar(0, 4);
		cmd("summon iron_golem 0 -60 2.6 {NoAI:1b,PersistenceRequired:1b}");
		c.waitTicks(5);
		s.getServer().runOnServer(sv -> br.magias.frieren.Conjurador.testarKokusen(sv.getPlayerList().getPlayers().getFirst()));
		c.waitTicks(2);
		foto("s_kokusen_1");
		c.waitTicks(4);
		foto("s_kokusen_2");
		c.waitTicks(30);
	}
}
