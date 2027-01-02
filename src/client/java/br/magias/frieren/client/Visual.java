package br.magias.frieren.client;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import br.magias.frieren.Anexos;
import br.magias.frieren.Magia;
import br.magias.frieren.Rede;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Guarda e desenha os efeitos ativos, os escudos e os rastros de voo. */
final class Visual {
	private static final class Escudo {
		float antes;
		float agora;
		float relogio;
		final List<float[]> impactos = new ArrayList<>();
	}

	private static final class Rastro {
		final ArrayDeque<Vec3> pontos = new ArrayDeque<>();
		Vec3 lateral = Vec3.ZERO;
	}

	private static final List<Efeito> ATIVOS = new ArrayList<>();
	private static final Map<Integer, Escudo> ESCUDOS = new HashMap<>();
	private static final Map<Integer, Rastro> RASTROS = new HashMap<>();
	private static ClientLevel nivelAtual;

	private Visual() {
	}

	static void iniciar() {
		LevelRenderEvents.COLLECT_SUBMITS.register(Visual::desenhar);
	}

	static void receber(Rede.Efeito e) {
		switch (e.tipo()) {
			case Rede.Efeito.CIRCULO -> ATIVOS.add(new Efeitos.Circulo(e.entidade(), Magia.de(e.extra())));
			case Rede.Efeito.FEIXE -> ATIVOS.add(new Efeitos.Feixe(e.de(), e.ate(), e.extra()));
			case Rede.Efeito.SALVA -> ATIVOS.add(new Efeitos.Salva(e.entidade()));
			case Rede.Efeito.RAIO -> ATIVOS.add(new Efeitos.Raio(e.de(), e.ate(), e.extra() == 1));
			case Rede.Efeito.CHAMAS -> ATIVOS.add(new Efeitos.Chamas(e.entidade()));
			case Rede.Efeito.CORTE -> ATIVOS.add(new Efeitos.Corte(e.de(), e.ate(), e.extra() == 1));
			case Rede.Efeito.CORTE_ACERTO -> ATIVOS.add(new Efeitos.CorteAcerto(e.de(), e.ate()));
			case Rede.Efeito.PASSO -> {
				ATIVOS.add(new Efeitos.Passo(e.entidade(), e.de(), e.ate()));
				Voo.impulso(e.entidade(), e.ate().subtract(e.de()));
			}
			case Rede.Efeito.FLORES -> ATIVOS.add(new Efeitos.Flores(e.de()));
			case Rede.Efeito.ESCUDO_QUEBRA -> ATIVOS.add(new Efeitos.Quebra(e.de(), e.ate()));
			case Rede.Efeito.NIVEL -> ATIVOS.add(new Efeitos.Nivel(e.entidade()));
			case Rede.Efeito.DECOLAGEM -> ATIVOS.add(e.extra() == 1 ? new EfeitosJujutsu.Subida(e.de()) : new Efeitos.Decolagem(e.de()));
			case Rede.Efeito.ESCUDO_IMPACTO -> {
				Escudo s = ESCUDOS.get(e.entidade());
				if (s != null) s.impactos.add(new float[] {(float) e.de().x, (float) e.de().y, (float) e.de().z, 0});
			}
			case Rede.Efeito.AZUL -> ATIVOS.add(new EfeitosJujutsu.Azul(e.entidade(), e.de()));
			case Rede.Efeito.VERMELHO -> ATIVOS.add(new Rubra.Disparo(e.de(), e.ate(), e.extra()));
			case Rede.Efeito.EXPLOSAO -> ATIVOS.add(e.extra() == Rubra.COR ? new Rubra.Estouro(e.de(), e.ate().x) : new EfeitosJujutsu.Explosao(e.de(), e.ate().x, e.extra()));
			case Rede.Efeito.ROXO -> ATIVOS.add(new EfeitosJujutsu.Roxo(e.de(), e.ate(), e.extra()));
			case Rede.Efeito.DESMANTELAR -> ATIVOS.add(new Cortes.Desmantelar(e.de(), e.ate(), e.extra()));
			case Rede.Efeito.CLIVAR -> ATIVOS.add(new Cortes.Clivar(e.de(), e.ate().x, e.extra()));
			case Rede.Efeito.FUGA -> ATIVOS.add(new Fuga.Flecha(e.de(), e.ate(), e.extra()));
			case Rede.Efeito.FUGA_IMPACTO -> ATIVOS.add(new Fuga.Impacto(e.entidade(), e.de(), e.ate().x));
			case Rede.Efeito.SOMBRA -> ATIVOS.add(new EfeitosJujutsu.Sombra(e.de(), e.extra()));
			case Rede.Efeito.ESPINHO -> ATIVOS.add(new EfeitosJujutsu.Espinho(e.de()));
			case Rede.Efeito.SOCO -> {
				ATIVOS.add(new EfeitosJujutsu.Soco(e.de(), e.ate(), e.extra()));
				Animador.prender(e.entidade(), e.de(), e.extra() > 1 ? 2 : 1);
			}
			case Rede.Efeito.KOKUSEN -> {
				ATIVOS.add(new EfeitosJujutsu.Kokusen(e.de(), e.ate()));
				Animador.prender(e.entidade(), e.de(), 3);
			}
			case Rede.Efeito.INFINITO -> ATIVOS.add(new EfeitosJujutsu.Infinito(e.de(), e.ate()));
			case Rede.Efeito.PREPARO -> {
				Magia m = Magia.de(e.extra());
				ATIVOS.add(m == Magia.FUGA ? new Fuga.Carga(e.entidade()) : m == Magia.PERFURANTE ? new Itadori.SangueCarga(e.entidade()) : m == Magia.SEQUENCIA ? new Itadori.Faiscas(e.entidade()) : m == Magia.CHUTE ? new Itadori.Giro(e.entidade()) : new EfeitosJujutsu.Preparo(e.entidade(), m));
			}
			case Rede.Efeito.DESPERTAR -> ATIVOS.add(new EfeitosJujutsu.Despertar(e.entidade(), e.extra()));
			case Rede.Efeito.DOMINIO -> ATIVOS.add(new Dominio(e.entidade(), Magia.de(e.extra()), e.de(), e.ate().x, (float) e.ate().z));
			case Rede.Efeito.DOMINIO_FIM -> {
				for (Efeito a : ATIVOS) if (a instanceof Dominio d && d.dono == e.entidade() && d.fim < 0) d.acabar();
			}
			case Rede.Efeito.SEGURAR -> ATIVOS.add(Magia.de(e.extra()) == Magia.TORRENTE ? new Arcana.Torrente(e.entidade()) : new EfeitosJujutsu.Segurar(e.entidade(), Magia.de(e.extra())));
			case Rede.Efeito.SEGURAR_FIM -> {
				for (Efeito a : ATIVOS) if (a instanceof EfeitosJujutsu.Segurar g && g.dono == e.entidade()) g.acabar();
				for (Efeito a : ATIVOS) if (a instanceof Arcana.Torrente g && g.dono == e.entidade()) g.acabar();
			}
			case Rede.Efeito.AZUL_MOVE -> {
				EfeitosJujutsu.Azul z = azul(e.entidade());
				if (z != null) z.mover(e.de(), e.ate().x);
			}
			case Rede.Efeito.AZUL_FIM -> {
				EfeitosJujutsu.Azul z = azul(e.entidade());
				if (z != null) z.acabar();
			}
			case Rede.Efeito.ROXO_CEU -> ATIVOS.add(new RoxoCeu(e.entidade(), e.de(), e.ate().x, e.ate().y));
			case Rede.Efeito.VERMELHO_ONDA -> ATIVOS.add(new EfeitosJujutsu.Onda(e.de(), e.ate().x));
			case Rede.Efeito.GRADE -> ATIVOS.add(new Cortes.Grade(e.de(), e.ate(), e.extra()));
			case Rede.Efeito.TEIA -> ATIVOS.add(new Cortes.Teia(e.de(), e.ate().x, e.extra()));
			case Rede.Efeito.MUNDO -> ATIVOS.add(new Cortes.Mundo(e.entidade(), e.de(), e.ate(), e.extra() & 4095, (e.extra() >> 12) / 100.0));
			case Rede.Efeito.PULO -> {
				boolean ar = (e.extra() & 16) != 0;
				ATIVOS.add(new Movimento.Pulo(e.de(), e.ate(), e.extra() & 15, ar));
				Animador.pular(e.entidade(), ar);
			}
			case Rede.Efeito.TELEPORTE -> ATIVOS.add(new Gojo.Teleporte(e.entidade(), e.de(), e.ate()));
			case Rede.Efeito.ATRACAO -> ATIVOS.add(new Gojo.Atracao(e.entidade(), e.ate()));
			case Rede.Efeito.ORBITAL -> ATIVOS.add(new Gojo.Orbital(e.entidade(), e.ate(), e.extra()));
			case Rede.Efeito.PRESSAO -> ATIVOS.add(new Gojo.Pressao(e.entidade(), e.ate().x));
			case Rede.Efeito.RELANCE -> ATIVOS.add(new Gojo.Relance(e.de(), e.ate().x));
			case Rede.Efeito.FASE -> ATIVOS.add(new Naiara.Passo(e.entidade(), e.de(), e.ate()));
			case Rede.Efeito.ONDA_PRATA -> ATIVOS.add(new Naiara.Onda(e.de(), e.ate(), e.extra() / 100.0));
			case Rede.Efeito.REFLUXO -> ATIVOS.add(new Naiara.Refluxo(e.de(), e.ate().x));
			case Rede.Efeito.ESPELHO -> ATIVOS.add(new Naiara.Espelho(e.entidade(), e.extra()));
			case Rede.Efeito.ESPELHO_BATE -> ATIVOS.add(new Naiara.Devolve(e.de(), e.ate()));
			case Rede.Efeito.ESPELHO_QUEBRA -> {
				ATIVOS.removeIf(a -> a instanceof Naiara.Espelho m && m.dono == e.entidade());
				ATIVOS.add(new Naiara.Estilhaco(e.de(), e.ate(), e.extra()));
			}
			case Rede.Efeito.CORRENTE -> ATIVOS.add(new Naiara.Corrente(e.entidade(), e.extra()));
			case Rede.Efeito.PLENA -> {
				ATIVOS.removeIf(a -> a instanceof Naiara.Plena q && q.dono == e.entidade());
				ATIVOS.add(e.extra() > 0 ? new Naiara.Plena(e.entidade(), e.extra()) : new Naiara.Dissipa(e.de(), 30));
			}
			case Rede.Efeito.DISSIPA -> ATIVOS.add(new Naiara.Dissipa(e.de(), e.extra()));
			case Rede.Efeito.ECLIPSE -> ATIVOS.add(new Naiara.Eclipse(e.de(), e.ate().x));
			case Rede.Efeito.LUA_CAI -> ATIVOS.add(new Naiara.LuaCai(e.de(), e.ate().x, e.ate().y, e.extra()));
			case Rede.Efeito.PILAR_AGUA -> ATIVOS.add(new Naiara.Pilar(e.de()));
			case Rede.Efeito.ESTRELAS -> ATIVOS.add(new Arcana.Constelacao(e.entidade(), e.extra()));
			case Rede.Efeito.ESTRELA -> ATIVOS.add(new Arcana.Estrela(e.entidade(), e.de(), e.ate(), e.extra()));
			case Rede.Efeito.ESTRELA_BATE -> {
				int cor = 0;
				for (Efeito a : ATIVOS) if (a instanceof Arcana.Estrela g && g.serie == e.extra()) {
					g.bateu = true;
					cor = g.i;
				}
				ATIVOS.add(new Arcana.Acerto(e.de(), cor));
			}
			case Rede.Efeito.GEADA -> ATIVOS.add(new Arcana.Geada(e.de(), e.ate()));
			case Rede.Efeito.CRISTAL -> ATIVOS.add(new Arcana.Preso(e.entidade(), e.de(), e.ate().x, e.ate().y, e.extra()));
			case Rede.Efeito.CRISTAL_QUEBRA -> {
				ATIVOS.removeIf(a -> a instanceof Arcana.Preso g && g.alvo == e.entidade());
				ATIVOS.add(new Arcana.Estilha(e.de(), e.ate().x, e.ate().y));
			}
			case Rede.Efeito.RAJADA -> ATIVOS.add(new Itadori.Rajada(e.entidade()));
			case Rede.Efeito.CHUTE -> {
				ATIVOS.add(new Itadori.Chute(e.de(), e.ate().x, e.extra()));
				Animador.prender(e.entidade(), e.de(), 3);
			}
			case Rede.Efeito.SANGUE -> ATIVOS.add(new Itadori.Sangue(e.entidade()));
			case Rede.Efeito.ALMA -> ATIVOS.add(new Itadori.Alma(e.de(), e.ate(), e.extra() / 100.0, (int) e.ate().y));
			default -> { }
		}
	}

	/** O Azul mais novo deste jogador que ainda está ativo. */
	static EfeitosJujutsu.Azul azul(int dono) {
		for (int i = ATIVOS.size() - 1; i >= 0; i--) if (ATIVOS.get(i) instanceof EfeitosJujutsu.Azul z && z.dono == dono && z.fim < 0) return z;
		return null;
	}

	static EfeitosJujutsu.Segurar segurando(int dono) {
		for (Efeito e : ATIVOS) if (e instanceof EfeitosJujutsu.Segurar g && g.dono == dono && g.fim < 0) return g;
		return null;
	}

	static Dominio dominioPerto(Vec3 onde) {
		for (Efeito e : ATIVOS) if (e instanceof Dominio d && d.c.distanceTo(onde) < 48) return d;
		return null;
	}

	private static final List<Efeito> NOVOS = new ArrayList<>();

	/** Soma um efeito criado por outro efeito, sem mexer na lista durante a contagem. */
	static void somar(Efeito e) {
		NOVOS.add(e);
	}

	/** Quanto o mundo está claro aqui, de 0,16 (noite fechada) a 1 (sol): o que é terra, folha ou flor escurece junto com os blocos. */
	static float claridade(ClientLevel n, double x, double y, double z) {
		n.updateSkyBrightness();
		float f = n.getMaxLocalRawBrightness(net.minecraft.core.BlockPos.containing(x, y + 0.6, z)) / 15f;
		return 0.16f + 0.84f * (float) Math.pow(Math.clamp(f, 0f, 1f), 1.25);
	}

	/** A cor do bloco que está debaixo deste ponto, como no mapa do jogo. */
	static int corDoChao(ClientLevel n, double x, double y, double z) {
		net.minecraft.core.BlockPos b = net.minecraft.core.BlockPos.containing(x, y - 0.05, z);
		int c = n.getBlockState(b).getMapColor(n, b).col;
		return c == 0 ? 0x8A8378 : Pincel.misturar(c, 0x000000, 0.14f);
	}

	static int quantos() {
		return ATIVOS.size() + NOVOS.size();
	}

	static void tick(Minecraft mc) {
		if (mc.level != nivelAtual) {
			ATIVOS.clear();
			Cinematica.parar();
			ESCUDOS.clear();
			RASTROS.clear();
			nivelAtual = mc.level;
		}
		if (mc.level == null || mc.isPaused()) return;
		if (mc.player != null && Anexos.dados(mc.player).estilo() == Magia.NAIARA && ATIVOS.stream().noneMatch(e -> e instanceof Leitura)) ATIVOS.add(new Leitura());
		for (Efeito e : ATIVOS) {
			e.tick(mc.level);
			e.idade++;
		}
		ATIVOS.addAll(NOVOS);
		NOVOS.clear();
		ATIVOS.removeIf(e -> e.acabou() || e instanceof Dominio d && d.fim >= 0 && d.idade > d.fim + d.saida());

		for (Player p : mc.level.players()) {
			if (Anexos.tem(p, Anexos.ESCUDO)) ESCUDOS.computeIfAbsent(p.getId(), k -> new Escudo());
			if (Anexos.tem(p, Anexos.VOANDO)) {
				Rastro r = RASTROS.computeIfAbsent(p.getId(), k -> new Rastro());
				Vec3 passo = new Vec3(p.getX() - p.xo, 0, p.getZ() - p.zo);
				if (passo.lengthSqr() > 0.01) r.lateral = passo.normalize().cross(new Vec3(0, 1, 0));
			}
		}
		for (Iterator<Map.Entry<Integer, Escudo>> it = ESCUDOS.entrySet().iterator(); it.hasNext();) {
			var par = it.next();
			Escudo s = par.getValue();
			boolean ligado = mc.level.getEntity(par.getKey()) instanceof Player p && Anexos.tem(p, Anexos.ESCUDO);
			s.antes = s.agora;
			s.agora = Math.clamp(s.agora + (ligado ? 0.14f : -0.2f), 0f, 1f);
			s.relogio++;
			for (float[] i : s.impactos) i[3]++;
			s.impactos.removeIf(i -> i[3] > 14);
			if (!ligado && s.agora <= 0 && s.antes <= 0) it.remove();
		}
		for (Iterator<Map.Entry<Integer, Rastro>> it = RASTROS.entrySet().iterator(); it.hasNext();) {
			var par = it.next();
			Rastro r = par.getValue();
			if (mc.level.getEntity(par.getKey()) instanceof Player p && Anexos.tem(p, Anexos.VOANDO)) {
				r.pontos.addFirst(p.position().add(0, 0.7, 0));
				if (r.pontos.size() > 18) r.pontos.removeLast();
			} else {
				if (!r.pontos.isEmpty()) r.pontos.removeLast();
				if (r.pontos.isEmpty()) it.remove();
			}
		}
	}

	private static void desenhar(LevelSubmitContext ctx) {
		if (ATIVOS.isEmpty() && ESCUDOS.isEmpty() && RASTROS.isEmpty()) return;
		Vec3 cam = ctx.levelState().cameraRenderState.pos;
		float pt = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
		// Listas copiadas: o desenho acontece depois da coleta
		List<Efeito> efeitos = List.copyOf(ATIVOS);
		for (Efeito e : efeitos) e.modelo(ctx, e.idade + pt, pt);
		ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(), Tintas.SOMBRA, (pose, vc) -> {
			Pincel p = new Pincel(pose, vc, cam);
			for (Efeito e : efeitos) e.sombra(p, e.idade + pt, pt);
		});
		ctx.submitNodeCollector().order(1).submitCustomGeometry(ctx.poseStack(), Tintas.LUZ, (pose, vc) -> {
			Pincel p = new Pincel(pose, vc, cam);
			for (Efeito e : efeitos) e.luz(p, e.idade + pt, pt);
			escudos(p, pt);
			rastros(p, pt);
		});
		ctx.submitNodeCollector().order(2).submitCustomGeometry(ctx.poseStack(), Tintas.SOMBRA, (pose, vc) -> {
			Pincel p = new Pincel(pose, vc, cam);
			for (Efeito e : efeitos) e.sombraDepois(p, e.idade + pt, pt);
		});
	}

	// ------------------------------------------------------------------ escudo hexagonal

	private static void escudos(Pincel p, float pt) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return;
		ESCUDOS.forEach((id, s) -> {
			if (!(mc.level.getEntity(id) instanceof Player j)) return;
			float prog = s.antes + (s.agora - s.antes) * pt;
			if (prog <= 0) return;
			boolean fp = j == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
			Vec3 dir = j.getViewVector(pt);
			Vec3 centro = j.getPosition(pt).add(0, fp ? j.getEyeHeight() : 1.1, 0);
			if (br.magias.frieren.Itens.cajadoNaMao(j) == null) {
				guarda(p, j.getPosition(pt), prog, s.relogio + pt, s.impactos.size(), fp);
				Agua.bolha(p, j.getPosition(pt).add(0, 0.95, 0), fp ? 1.5 : 1.15 * (0.6 + 0.4 * prog), 1.12, 0x4F96FF, prog * (fp ? 0.45f : 0.8f), s.impactos, pt);
				return;
			}
			domo(p, centro, dir, fp ? 1.9 : 1.65, prog, s.relogio + pt, s.impactos, pt, fp ? 0.45f : 1f);
		});
	}

	/** Guarda do feiticeiro: energia que envolve o corpo. */
	private static void guarda(Pincel p, Vec3 pes, float prog, float t, int golpes, boolean fp) {
		float a = prog * (fp ? 0.3f : 0.75f) * (1 + golpes * 0.5f);
		for (int i = 0; i < 12; i++) {
			double g = i * Math.TAU / 12 - t * 0.07;
			double h = 1.5 + 0.6 * Math.sin(t * 0.5 + i * 2.3);
			Vec3 b = pes.add(Math.cos(g) * 0.62, 0.05, Math.sin(g) * 0.62);
			Vec3 m = pes.add(Math.cos(g + 0.5) * 0.72, h * 0.6, Math.sin(g + 0.5) * 0.72);
			p.fita(b, m, 0.22, 0.17, 0x3F8CFF, a * 0.7f, a * 0.5f);
			p.fita(m, pes.add(Math.cos(g + 1) * 0.4, h + 0.4, Math.sin(g + 1) * 0.4), 0.17, 0.01, 0xA8D0FF, a * 0.5f, 0);
		}
	}

	private static Vec3 esfera(Vec3 centro, Vec3 dir, Vec3[] b, double raio, double x, double y) {
		double d = Math.sqrt(x * x + y * y);
		if (d < 1.0e-6) return centro.add(dir.scale(raio));
		double s = Math.sin(d) / d;
		return centro.add(dir.scale(Math.cos(d) * raio)).add(b[0].scale(x * s * raio)).add(b[1].scale(y * s * raio));
	}

	private static void domo(Pincel p, Vec3 centro, Vec3 dir, double raio, float prog, float t, List<float[]> impactos, float pt, float forca) {
		Vec3[] b = Pincel.base(dir);
		double tam = 0.19;
		int n = 4;
		for (int q = -n; q <= n; q++) {
			for (int r = Math.max(-n, -q - n); r <= Math.min(n, -q + n); r++) {
				double hx = tam * Math.sqrt(3) * (q + r / 2.0);
				double hy = tam * 1.5 * r;
				double dist = Math.sqrt(hx * hx + hy * hy);
				float nasce = Pincel.suave(prog * 2.1f - (float) dist * 0.95f);
				if (nasce <= 0) continue;
				Vec3 meio = esfera(centro, dir, b, raio, hx, hy);
				// As placas perto da pancada afundam e a ondulação corre pelas vizinhas
				double fundo0 = 0;
				for (float[] i : impactos) {
					double idade = i[3] + pt, longe = meio.distanceTo(new Vec3(i[0], i[1], i[2])), vivo = Math.max(0, 1 - idade / 14);
					fundo0 += Math.sin(idade * 0.8 - longe * 5.5 - 1.4) * vivo * Math.max(0, 1.2 - longe) * 0.26;
				}
				double curva = raio * (1 + fundo0);
				meio = esfera(centro, dir, b, curva, hx, hy);
				double luz = 0.5 + 0.22 * Math.sin(t * 0.16 - dist * 5);
				for (float[] i : impactos) {
					double idade = i[3] + pt;
					double longe = meio.distanceTo(new Vec3(i[0], i[1], i[2]));
					double onda = Math.abs(longe - idade * 0.17);
					luz += Math.max(0, 1 - onda * 3) * Math.max(0, 1 - idade / 14) * 1.6;
				}
				float a = (float) (luz * nasce * forca * (1 - dist * 0.38));
				double e = tam * (0.35 + 0.6 * nasce);
				Vec3[] fora = new Vec3[6];
				Vec3[] dentro = new Vec3[6];
				for (int k = 0; k < 6; k++) {
					double ang = Math.PI / 6 + k * Math.PI / 3;
					fora[k] = esfera(centro, dir, b, curva, hx + Math.cos(ang) * e, hy + Math.sin(ang) * e);
					dentro[k] = esfera(centro, dir, b, curva, hx + Math.cos(ang) * e * 0.87, hy + Math.sin(ang) * e * 0.87);
				}
				int borda = Pincel.cor(0xD6EEFF, a);
				int macio = Pincel.cor(0x6FB6FF, a * 0.42f);
				int fundo = Pincel.cor(0x3F7BFF, a * 0.10f);
				for (int k = 0; k < 6; k++) {
					int m = (k + 1) % 6;
					p.quad(fora[k], borda, fora[m], borda, dentro[m], macio, dentro[k], macio);
				}
				for (int k = 0; k < 6; k += 2) {
					p.quad(meio, fundo, dentro[k], macio, dentro[(k + 1) % 6], macio, dentro[(k + 2) % 6], macio);
				}
			}
		}
	}

	// ------------------------------------------------------------------ rastro de voo

	private static void rastros(Pincel p, float pt) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return;
		RASTROS.forEach((id, r) -> {
			if (r.pontos.size() < 3) return;
			boolean fp = mc.level.getEntity(id) == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
			if (fp) return;
			List<Vec3> l = new ArrayList<>(r.pontos);
			var dono = mc.level.getEntity(id);
			if (dono != null) l.set(0, dono.getPosition(pt).add(0, 0.7, 0));
			if (dono instanceof Player j && Anexos.tem(j, Anexos.VOO_ILIMITADO)) {
				rastroIlimitado(p, l);
				return;
			}
			for (int lado = -1; lado <= 1; lado++) {
				Vec3 desvio = r.lateral.scale(lado * 0.34);
				for (int i = 1; i < l.size(); i++) {
					double vel = l.get(i - 1).distanceTo(l.get(i));
					if (vel < 0.12) continue;
					float f0 = 1 - (float) (i - 1) / l.size();
					float f1 = 1 - (float) i / l.size();
					float a = (float) Math.min(1, vel * 0.9) * (lado == 0 ? 0.3f : 0.65f);
					double larg = lado == 0 ? 0.3 : 0.07;
					p.fita(l.get(i - 1).add(desvio), l.get(i).add(desvio), larg * f0, larg * f1, lado == 0 ? 0x86B7FF : 0xE4F1FF, a * f0 * f0, a * f1 * f1);
				}
			}
		});
	}

	/** O Ilimitado não corta o vento: o espaço ondula onde ele passou. */
	private static void rastroIlimitado(Pincel p, List<Vec3> l) {
		double vel = l.get(1).distanceTo(l.get(2));
		float q = (float) Math.clamp((vel - 0.25) / 0.7, 0, 1);
		if (q <= 0) return;
		for (int i = 2; i < l.size() - 1; i += 3) {
			Vec3 d = l.get(i - 1).subtract(l.get(i + 1));
			if (d.lengthSqr() < 0.05) continue;
			float f = 1 - (float) i / l.size();
			Vec3[] b = Pincel.base(d.normalize());
			double r = 0.35 + (1 - f) * 1.5;
			p.anel(l.get(i), b[0], b[1], r, r + 0.07, 0xCFEAFF, q * f * 0.7f, q * f * 0.1f, 0, Math.TAU);
		}
		for (int i = 1; i < l.size(); i++) {
			float f0 = 1 - (float) (i - 1) / l.size(), f1 = 1 - (float) i / l.size();
			p.fita(l.get(i - 1), l.get(i), 0.42 * f0, 0.42 * f1, 0x2F7BFF, q * f0 * f0 * 0.35f, q * f1 * f1 * 0.35f);
		}
	}
}
