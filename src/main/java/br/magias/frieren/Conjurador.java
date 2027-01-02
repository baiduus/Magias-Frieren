package br.magias.frieren;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntPredicate;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Toda a lógica de magia que roda no servidor. */
public final class Conjurador {
	/** Uma ação que roda a cada tick até devolver true. */
	private record Tarefa(int inicio, IntPredicate passo) {
	}

	static final class Sessao {
		long espelhoAte;
		/** Dano que o espelho já segurou. */
		float espelhoCarga;
		long plenaAte, cicloAte;
		int ciclo;
		Magia cicloUltima;
		int apanhou = -1000, ultimoSalto, saltosNoAr;
		final long[] recargas = new long[Magia.TODAS.length];
		final List<Tarefa> tarefas = new ArrayList<>();
		final List<Tarefa> novas = new ArrayList<>();
		long escudoAte;
		long ocupadoAte;
		long cenaAte;
		int relogio;
		boolean quedaSegura;
		int combo;
		long ultimoSoco;
		long zonaAte;
		/** A tecla da técnica continua apertada. */
		boolean segurando;
		/** Técnica que está sendo segurada agora. */
		Magia carga;
	}

	static final SoundEvent ESTILHACO = SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace("block.amethyst_block.break"));
	private static final SoundEvent VIDRO = SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace("block.glass.break"));
	/** Ligado enquanto uma magia causa dano, para não contar como soco. */
	private static boolean causando;
	private static final Map<UUID, Sessao> SESSOES = new HashMap<>();
	private static final Block[] FLORES = {Blocks.DANDELION, Blocks.POPPY, Blocks.BLUE_ORCHID, Blocks.ALLIUM, Blocks.AZURE_BLUET,
			Blocks.CORNFLOWER, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER, Blocks.BLUE_ORCHID, Blocks.LILY_OF_THE_VALLEY};

	private Conjurador() {
	}

	static void iniciar() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer p : new ArrayList<>(server.getPlayerList().getPlayers())) tick(p);
			Jujutsu.tickDominios();
		});
		ServerPlayerEvents.JOIN.register(p -> {
			// Se o jogo fechou no meio de um voo, a permissão de voar não pode ficar salva
			if (!p.gameMode().isCreative() && !p.isSpectator() && p.getAbilities().mayfly) {
				p.getAbilities().mayfly = false;
				p.getAbilities().flying = false;
				p.onUpdateAbilities();
			}
			Anexos.salvar(p, Anexos.dados(p));
		});
		ServerPlayerEvents.LEAVE.register(p -> SESSOES.remove(p.getUUID()));
		ServerPlayerEvents.AFTER_RESPAWN.register((velho, novo, vivo) -> {
			SESSOES.remove(novo.getUUID());
			DadosMago d = Anexos.dados(novo);
			Anexos.salvar(novo, d.cheio());
		});
		ServerLivingEntityEvents.ALLOW_DAMAGE.register(Conjurador::defender);
		ServerLivingEntityEvents.AFTER_DAMAGE.register((alvo, fonte, base, tomado, bloqueado) -> {
			if (causando || bloqueado || tomado <= 0 || !(fonte.getEntity() instanceof ServerPlayer p) || fonte.getDirectEntity() != p) return;
			if (feiticeiro(p) && p.getMainHandItem().isEmpty() && alvo != p) Jujutsu.socoComum(p, alvo, tomado * 0.5f);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(sv -> {
			SESSOES.clear();
			Jujutsu.limpar();
		});
	}

	static Sessao sessao(ServerPlayer p) {
		return SESSOES.computeIfAbsent(p.getUUID(), u -> new Sessao());
	}

	static void agendar(ServerPlayer p, int atraso, IntPredicate passo) {
		Sessao s = sessao(p);
		s.novas.add(new Tarefa(s.relogio + atraso, passo));
	}

	static void som(ServerPlayer p, Vec3 onde, SoundEvent som, float volume, float tom) {
		p.level().playSound(null, onde.x, onde.y, onde.z, som, SoundSource.PLAYERS, volume, tom);
	}

	// ------------------------------------------------------------------ conjuração

	/** Sem cajado na mão e com uma técnica inata, o jogador luta como feiticeiro. */
	static boolean feiticeiro(ServerPlayer p) {
		return Anexos.dados(p).estilo() > 0 && Itens.cajadoNaMao(p) == null;
	}

	static void semReserva(ServerPlayer p, boolean energia) {
		p.sendOverlayMessage(Component.translatable(energia ? "mensagem.magiasfrieren.sem_energia" : "mensagem.magiasfrieren.sem_mana").withStyle(ChatFormatting.RED));
		som(p, p.position(), SoundEvents.BEACON_DEACTIVATE, 0.3f, 1.8f);
	}

	/** Desliga tudo que está ativo no jogador. */
	static void encerrar(ServerPlayer p) {
		sessao(p).cenaAte = 0;
		Anexos.marcar(p, Anexos.CENA, false);
		Anexos.marcar(p, Anexos.SUBINDO, false);
		if (Anexos.tem(p, Anexos.VOANDO)) voo(p, false);
		Anexos.marcar(p, Anexos.ESCUDO, false);
		Anexos.marcar(p, Anexos.INFINITO, false);
		Jujutsu.pararCarga(p);
	}

	static boolean podeConjurar(ServerPlayer p) {
		return sessao(p).relogio >= sessao(p).ocupadoAte;
	}

	/** Apaga a técnica inata, sem mexer no nível. */
	static boolean tirarPoder(ServerPlayer p) {
		if (Anexos.dados(p).estilo() == 0) return false;
		Sessao s = sessao(p);
		encerrar(p);
		Jujutsu.fechar(p);
		s.tarefas.clear();
		s.novas.clear();
		s.segurando = false;
		s.ocupadoAte = 0;
		s.zonaAte = 0;
		Jujutsu.recolherTodos(p);
		Rede.transmitir(p, new Rede.Animar(p.getId(), ""));
		Anexos.salvar(p, Anexos.dados(p).comEstilo(0));
		return true;
	}

	static void conjurar(ServerPlayer p, CajadoItem cajado) {
		boolean jujutsu = cajado == null;
		if (p.isSpectator() || !p.isAlive() || jujutsu && !feiticeiro(p)) return;
		Sessao s = sessao(p);
		DadosMago d = Anexos.dados(p);
		Magia m = d.escolhida(jujutsu);
		if (jujutsu && m == Magia.ESPELHO && s.relogio < s.espelhoAte) {
			Mares.quebrarEspelho(p);
			return;
		}
		if (s.relogio < s.ocupadoAte || s.relogio < s.recargas[m.ordinal()] || Anexos.tem(p, Anexos.ESCUDO)) return;
		if (m.dominio() && Jujutsu.dominioAberto(p)) return;

		float custo = m.custo * (jujutsu ? 1 : cajado.custo);
		if (!p.isCreative()) {
			if (d.reserva(jujutsu) < custo) {
				semReserva(p, jujutsu);
				return;
			}
			Anexos.salvar(p, d.comReserva(jujutsu, d.reserva(jujutsu) - custo));
		}

		int recarga = Mares.recarga(p, m);
		s.recargas[m.ordinal()] = s.relogio + recarga;
		s.ocupadoAte = s.relogio + m.preparo + (m == Magia.CHAMAS ? 44 : 3);
		if (m.cena()) {
			// Quem voa abre o domínio no ar, parado no lugar: o voo só segura a posição durante a cena
			s.cenaAte = s.relogio + m.preparo + 12;
			Anexos.marcar(p, Anexos.CENA, true);
		}
		ServerPlayNetworking.send(p, new Rede.Recarga(m.ordinal(), recarga));
		Rede.transmitir(p, new Rede.Animar(p.getId(), m.animacao));
		if (jujutsu) {
			if ((m.preparo > 3 || m == Magia.CHUTE) && !m.dominio()) Rede.efeito(p, Rede.Efeito.PREPARO, p.position(), p.position(), m.ordinal());
			// As cenas longas têm trilha própria, tocada no cliente junto com o visual
			if (!m.cena()) {
				if (m.preparo > 20) som(p, p.position(), SoundEvents.WARDEN_SONIC_CHARGE, 0.9f, m == Magia.ROXO ? 0.9f : 1.2f);
				else som(p, p.position(), SoundEvents.ILLUSIONER_PREPARE_BLINDNESS, 0.3f, 1.6f);
			}
		} else if (m.preparo > 0) {
			Rede.efeito(p, m == Magia.SALVA ? Rede.Efeito.SALVA : Rede.Efeito.CIRCULO, p.position(), p.position(), m.ordinal());
			if (m == Magia.ESTRELAS) Rede.efeito(p, Rede.Efeito.ESTRELAS, p.position(), p.position(), Arcano.quantasEstrelas(d.progresso()));
			som(p, p.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 1.2f);
			som(p, p.position(), SoundEvents.ILLUSIONER_PREPARE_MIRROR, 0.35f, 1.7f);
		}

		float poder = d.poder() * (jujutsu ? 1.15f * Mares.forca(p, m) : cajado.poder);
		if (m.dominio()) {
			Jujutsu.abrir(p, m, poder);
			return;
		}
		agendar(p, m.preparo, t -> {
			if (jujutsu) Jujutsu.soltar(p, m, poder);
			else soltar(p, m, poder);
			return true;
		});
	}

	private static void soltar(ServerPlayer p, Magia m, float poder) {
		switch (m) {
			case ZOLTRAAK -> Arcano.zoltraak(p, poder);
			case SALVA -> salva(p, poder);
			case CORTE -> corte(p, poder);
			case RAIO -> raio(p, poder);
			case CHAMAS -> chamas(p, poder);
			case PASSO -> passo(p);
			case FLORES -> flores(p);
			case TORRENTE -> Arcano.torrente(p, poder);
			case ESTRELAS -> Arcano.estrelas(p, poder);
			case GEADA -> Arcano.geada(p, poder);
			default -> { }
		}
	}

	/** Um pouco à frente do jogador, onde o círculo mágico aparece. */
	static Vec3 ponta(ServerPlayer p) {
		return p.getEyePosition().add(p.getLookAngle().scale(1.3)).add(0, -0.15, 0);
	}

	static Vec3 bloqueio(ServerPlayer p, Vec3 de, Vec3 ate) {
		HitResult r = p.level().clip(new ClipContext(de, ate, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
		return r.getType() == HitResult.Type.MISS ? ate : r.getLocation();
	}

	/** Ponto para onde o jogador olha: a primeira criatura ou o primeiro bloco. */
	static Vec3 mira(ServerPlayer p, double alcance) {
		Vec3 olho = p.getEyePosition();
		Vec3 fim = bloqueio(p, olho, olho.add(p.getLookAngle().scale(alcance)));
		return noCaminho(p, olho, fim, 0.3).stream()
				.map(e -> e.getBoundingBox().getCenter())
				.min(Comparator.comparingDouble(olho::distanceToSqr))
				.map(c -> olho.add(p.getLookAngle().scale(olho.distanceTo(c))))
				.orElse(fim);
	}

	static List<LivingEntity> alvos(ServerPlayer p, AABB area) {
		List<LivingEntity> lista = new ArrayList<>();
		for (var e : p.level().getEntities(p, area, e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator())) {
			if (e instanceof Player outro && !p.canHarmPlayer(outro)) continue;
			if (e.isAlliedTo(p) || e instanceof Shikigami s && s.dono() == p) continue;
			lista.add((LivingEntity) e);
		}
		return lista;
	}

	static List<LivingEntity> noCaminho(ServerPlayer p, Vec3 de, Vec3 ate, double folga) {
		List<LivingEntity> lista = alvos(p, new AABB(de, ate).inflate(folga + 1));
		lista.removeIf(e -> {
			AABB caixa = e.getBoundingBox().inflate(folga);
			Optional<Vec3> toque = caixa.clip(de, ate);
			return toque.isEmpty() && !caixa.contains(de);
		});
		return lista;
	}

	/** Ligado no Corte do Mundo: nem o Infinito segura. */
	static boolean atravessaInfinito;

	static boolean ferir(ServerPlayer p, LivingEntity alvo, float dano) {
		DamageSource fonte = p.level().damageSources().indirectMagic(p, p);
		alvo.setInvulnerableTime(0); // golpes seguidos da mesma magia contam todos
		boolean antes = causando;
		causando = true;
		boolean acertou;
		try {
			acertou = alvo.hurtServer(p.level(), fonte, dano);
		} finally {
			causando = antes;
		}
		if (acertou) ganharXp(p, Math.min(dano, 20) * 0.8f + (alvo.isAlive() ? 0 : 6));
		return acertou;
	}

	private static void ganharXp(ServerPlayer p, float xp) {
		DadosMago antes = Anexos.dados(p);
		DadosMago depois = antes.comXp(xp);
		if (depois.nivel() > antes.nivel()) {
			depois = depois.cheio();
			p.sendOverlayMessage(Component.translatable("mensagem.magiasfrieren.nivel", depois.nivel()).withStyle(ChatFormatting.LIGHT_PURPLE));
			Rede.efeito(p, Rede.Efeito.NIVEL, p.position(), p.position(), depois.nivel());
			som(p, p.position(), SoundEvents.PLAYER_LEVELUP, 0.7f, 1.3f);
		}
		Anexos.salvar(p, depois);
	}

	// ------------------------------------------------------------------ magias

	/** Nível 0 é o feixe fino da salva, 1 o comum, 2 e 3 os carregados. */
	static void zoltraak(ServerPlayer p, Vec3 de, Vec3 mira, float dano, int nivel) {
		boolean grande = nivel > 0;
		Vec3 dir = mira.subtract(de);
		if (dir.lengthSqr() < 1.0e-4) dir = p.getLookAngle();
		dir = dir.normalize();
		// A mira para na primeira criatura, mas o feixe atravessa todas até bater em um bloco
		Vec3 ate = bloqueio(p, de, de.add(dir.scale(56)));
		for (LivingEntity alvo : noCaminho(p, de, ate, 0.3 + 0.15 * nivel + (nivel > 1 ? 0.15 * nivel : 0))) {
			if (ferir(p, alvo, dano)) alvo.push(dir.x * 0.35, 0.08, dir.z * 0.35);
		}
		Rede.efeito(p, Rede.Efeito.FEIXE, de, ate, nivel);
		som(p, de, SoundEvents.WARDEN_SONIC_BOOM, 0.3f + 0.25f * nivel, 2f - 0.25f * nivel);
		som(p, ate, ESTILHACO, 1f, 0.7f);
		Jujutsu.quebrar(p, ate.add(dir.scale(0.4)), nivel > 1 ? 0.9 + 0.5 * nivel : grande ? 1 : 0.7, 2 + nivel);
	}

	private static void salva(ServerPlayer p, float poder) {
		agendar(p, 0, t -> {
			if (t % 3 != 0) return false;
			int i = t / 3;
			Vec3 mira = mira(p, 56);
			zoltraak(p, posicaoSalva(p.position(), p.getYRot(), i), mira, 5 * poder, 0);
			return i >= 4;
		});
	}

	/** Posição do círculo i (0 a 4) da salva, em arco atrás do conjurador. O cliente usa a mesma conta. */
	public static Vec3 posicaoSalva(Vec3 pes, float yaw, int i) {
		int[] ordem = {2, 0, 4, 1, 3};
		double a = Math.toRadians(-70 + 35 * ordem[i]);
		double lado = Math.sin(a) * 2.1;
		double alto = 1.35 + Math.cos(a) * 1.55;
		double y = Math.toRadians(yaw);
		Vec3 direita = new Vec3(-Math.cos(y), 0, -Math.sin(y));
		Vec3 frente = new Vec3(-Math.sin(y), 0, Math.cos(y));
		return pes.add(direita.scale(lado)).add(frente.scale(-0.5)).add(0, alto, 0);
	}

	private static void corte(ServerPlayer p, float poder) {
		Vec3 origem = p.getEyePosition().add(0, -0.35, 0);
		Vec3 dir = p.getLookAngle();
		Vec3 lateral = lateral(p);
		Vec3 cima = lateral.cross(dir).normalize();
		Set<LivingEntity> atingidos = new HashSet<>();
		double alcance = origem.distanceTo(bloqueio(p, origem, origem.add(dir.scale(26))));
		Rede.efeito(p, Rede.Efeito.CORTE, origem, origem.add(dir.scale(alcance)), alcance < 25.9 ? 1 : 0);
		som(p, origem, SoundEvents.TRIDENT_RIPTIDE_2.value(), 0.6f, 1.8f);
		som(p, origem, SoundEvents.PLAYER_ATTACK_SWEEP, 1.2f, 0.7f);
		agendar(p, 0, t -> {
			double perto = t * 2.0;
			Vec3 centro = origem.add(dir.scale(perto + 1));
			for (LivingEntity alvo : alvos(p, new AABB(centro, centro).inflate(4.5))) {
				if (atingidos.contains(alvo)) continue;
				Vec3 rel = alvo.getBoundingBox().getCenter().subtract(origem);
				double f = rel.dot(dir);
				if (f < perto - 0.5 || f > perto + 2.5 || Math.abs(rel.dot(lateral)) > 3.2 || Math.abs(rel.dot(cima)) > 1.5) continue;
				if (rel.length() > alcance + 1.5) continue;
				atingidos.add(alvo);
				ferir(p, alvo, 11 * poder);
				Rede.efeito(p, Rede.Efeito.CORTE_ACERTO, alvo.getBoundingBox().getCenter(), dir, 0);
				som(p, alvo.position(), ESTILHACO, 1f, 1.5f);
			}
			if (perto + 2 < alcance) return false;
			if (alcance < 25.9) Jujutsu.quebrar(p, origem.add(dir.scale(alcance + 0.4)), 1.4, 4);
			return true;
		});
	}

	private static Vec3 lateral(ServerPlayer p) {
		double y = Math.toRadians(p.getYRot());
		return new Vec3(-Math.cos(y), 0, -Math.sin(y));
	}

	private static void raio(ServerPlayer p, float poder) {
		Vec3 de = ponta(p);
		Vec3 ate = mira(p, 42);
		Rede.efeito(p, Rede.Efeito.RAIO, de, ate, 1);
		som(p, ate, SoundEvents.TRIDENT_THUNDER.value(), 1.2f, 1.4f);
		Jujutsu.quebrar(p, ate.add(p.getLookAngle().scale(0.4)), 1.5, 4);
		Set<LivingEntity> atingidos = new HashSet<>();
		for (LivingEntity alvo : alvos(p, new AABB(ate, ate).inflate(2.2))) {
			atingidos.add(alvo);
			ferir(p, alvo, 14 * poder);
			alvo.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 2), p);
		}
		// O raio salta para até quatro criaturas próximas
		int[] saltos = {0};
		Vec3[] ultimo = {ate};
		agendar(p, 3, t -> {
			if (t % 2 != 0) return false;
			LivingEntity proximo = alvos(p, new AABB(ultimo[0], ultimo[0]).inflate(8)).stream()
					.filter(e -> !atingidos.contains(e))
					.min(Comparator.comparingDouble(e -> e.distanceToSqr(ultimo[0])))
					.orElse(null);
			if (proximo == null) return true;
			Vec3 alvo = proximo.getBoundingBox().getCenter();
			Rede.efeito(p, Rede.Efeito.RAIO, ultimo[0], alvo, 0);
			som(p, alvo, SoundEvents.TRIDENT_THUNDER.value(), 0.4f, 2f);
			atingidos.add(proximo);
			ferir(p, proximo, 9 * poder);
			ultimo[0] = alvo;
			return ++saltos[0] >= 4;
		});
	}

	/** Vollzanbel: um jato contínuo que acompanha a mira. */
	private static void chamas(ServerPlayer p, float poder) {
		Vec3 de = ponta(p);
		Rede.efeito(p, Rede.Efeito.CHAMAS, de, de, 0);
		som(p, de, SoundEvents.FIRECHARGE_USE, 1.5f, 0.6f);
		som(p, de, SoundEvents.WARDEN_SONIC_BOOM, 0.5f, 1.4f);
		agendar(p, 0, t -> {
			if (Itens.cajadoNaMao(p) == null) return true;
			Vec3 olhar = p.getLookAngle();
			if (t % 5 == 2) {
				Vec3 o = ponta(p);
				// O jato leva uns instantes para chegar ao alcance máximo
				Vec3 fim = bloqueio(p, o, o.add(olhar.scale(Math.min(22, 4 + t * 2.6))));
				for (LivingEntity alvo : noCaminho(p, o, fim, 1.7)) {
					ferir(p, alvo, 3.6f * poder);
					alvo.igniteForSeconds(5);
					alvo.push(olhar.x * 0.28, 0.05, olhar.z * 0.28);
				}
				som(p, o, SoundEvents.BLAZE_SHOOT.value(), 0.8f, 0.5f + (t % 3) * 0.08f);
				som(p, fim, SoundEvents.FIRE_AMBIENT, 1.2f, 0.7f);
				Jujutsu.quebrar(p, fim.add(olhar.scale(0.4)), 0.9, 2);
			}
			if (!Anexos.tem(p, Anexos.VOANDO) && t % 4 == 0) {
				p.push(-olhar.x * 0.03, 0, -olhar.z * 0.03);
				p.syncVelocity = true;
			}
			return t >= 42;
		});
	}

	private static void passo(ServerPlayer p) {
		Vec3 dir = p.getLookAngle();
		Vec3 v = dir.scale(2.3);
		if (p.onGround() || !Anexos.tem(p, Anexos.VOANDO)) v = new Vec3(v.x, Math.clamp(v.y, -0.4, 0.75) + (p.onGround() ? 0.18 : 0), v.z);
		p.setDeltaMovement(v);
		p.syncVelocity = true;
		p.resetFallDistance();
		Rede.efeito(p, Rede.Efeito.PASSO, p.position(), p.position().add(v), 0);
		som(p, p.position(), SoundEvents.BREEZE_WHIRL, 0.8f, 1.7f);
	}

	private static void flores(ServerPlayer p) {
		ServerLevel nivel = p.level();
		Vec3 centro = p.position();
		BlockPos base = p.blockPosition();
		Rede.efeito(p, Rede.Efeito.FLORES, centro, centro, 0);
		som(p, centro, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2f, 1.1f);
		for (Player perto : nivel.players()) {
			if (perto.distanceToSqr(centro) < 49) perto.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 0), p);
		}
		agendar(p, 0, t -> {
			double r0 = t * 0.32;
			double r1 = r0 + 0.32;
			for (int x = -8; x <= 8; x++) {
				for (int z = -8; z <= 8; z++) {
					double r = Math.sqrt(x * x + z * z);
					if (r < r0 || r >= r1 || !p.mayBuild() || p.getRandom().nextFloat() > 0.55f) continue;
					for (int y = 3; y >= -3; y--) {
						BlockPos pos = base.offset(x, y, z);
						if (!nivel.isEmptyBlock(pos)) continue;
						BlockState flor = FLORES[p.getRandom().nextInt(FLORES.length)].defaultBlockState();
						if (flor.canSurvive(nivel, pos) && nivel.mayInteract(p, pos)) {
							nivel.setBlockAndUpdate(pos, flor);
							break;
						}
					}
				}
			}
			return t >= 22;
		});
	}

	// ------------------------------------------------------------------ escudo

	static void escudo(ServerPlayer p, boolean ligar) {
		Sessao s = sessao(p);
		if (ligar == Anexos.tem(p, Anexos.ESCUDO)) return;
		if (ligar) {
			if (s.relogio < s.escudoAte || Itens.cajadoNaMao(p) == null && !feiticeiro(p) || p.isSpectator()) return;
			if (!p.isCreative() && Anexos.dados(p).reserva(feiticeiro(p)) < 5) {
				semReserva(p, feiticeiro(p));
				return;
			}
			som(p, p.position(), SoundEvents.BEACON_POWER_SELECT, 0.5f, 1.9f);
		} else {
			som(p, p.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 0.6f, 0.8f);
		}
		Anexos.marcar(p, Anexos.ESCUDO, ligar);
	}

	/** Devolve false quando o escudo segura o golpe. */
	private static boolean defender(LivingEntity alvo, DamageSource fonte, float dano) {
		if (!(alvo instanceof ServerPlayer p)) return true;
		sessao(p).apanhou = sessao(p).relogio;
		if (Anexos.tem(p, Anexos.CENA) && !fonte.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
		if (!atravessaInfinito && Anexos.tem(p, Anexos.INFINITO) && !Jujutsu.defenderInfinito(p, fonte, dano)) return false;
		if (!atravessaInfinito && !Mares.defender(p, fonte, dano)) return false;
		if (!Anexos.tem(p, Anexos.ESCUDO)) return Mares.dissipar(p, fonte, dano);
		boolean jujutsu = feiticeiro(p);
		Vec3 origem = fonte.getSourcePosition();
		if (origem == null) return true;
		Vec3 rel = origem.subtract(p.position().add(0, 1, 0));
		if (rel.lengthSqr() < 1.0e-4 || rel.normalize().dot(p.getLookAngle()) < 0.15) return true;

		DadosMago d = Anexos.dados(p);
		float custo = p.isCreative() ? 0 : dano * 1.5f;
		Vec3 ponto = p.getEyePosition().add(rel.normalize().scale(1.6));
		if (d.reserva(jujutsu) < custo) {
			Anexos.salvar(p, d.comReserva(jujutsu, 0));
			Anexos.marcar(p, Anexos.ESCUDO, false);
			sessao(p).escudoAte = sessao(p).relogio + 100;
			Rede.efeito(p, Rede.Efeito.ESCUDO_QUEBRA, ponto, p.getLookAngle(), 0);
			som(p, ponto, SoundEvents.SHIELD_BREAK.value(), 1f, 1.2f);
			som(p, ponto, VIDRO, 1.5f, 0.6f);
			return true;
		}
		Anexos.salvar(p, d.comReserva(jujutsu, d.reserva(jujutsu) - custo));
		Rede.efeito(p, Rede.Efeito.ESCUDO_IMPACTO, ponto, ponto, 0);
		som(p, ponto, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.4f, 1.6f);
		return false;
	}

	// ------------------------------------------------------------------ voo

	static void voo(ServerPlayer p, boolean ligar) {
		if (ligar == Anexos.tem(p, Anexos.VOANDO)) return;
		if (Anexos.tem(p, Anexos.CENA) && p.isAlive()) return;
		if (ligar) {
			if (p.isSpectator() || p.isPassenger() || !p.isAlive()) return;
			boolean jujutsu = feiticeiro(p) && Anexos.dados(p).estilo() == Magia.ILIMITADO;
			if (Itens.cajadoNaMao(p) == null && !jujutsu) {
				p.sendOverlayMessage(Component.translatable("mensagem.magiasfrieren.precisa_cajado").withStyle(ChatFormatting.RED));
				return;
			}
			if (!p.isCreative() && Anexos.dados(p).reserva(jujutsu) < 8) {
				semReserva(p, jujutsu);
				return;
			}
			Anexos.marcar(p, Anexos.VOO_ILIMITADO, jujutsu);
			Anexos.marcar(p, Anexos.VOANDO, true);
			p.getAbilities().mayfly = true;
			p.getAbilities().flying = true;
			p.onUpdateAbilities();
			Rede.efeito(p, Rede.Efeito.DECOLAGEM, p.position(), p.position(), jujutsu ? 1 : 0);
			som(p, p.position(), SoundEvents.BREEZE_WHIRL, 0.6f, 1.3f);
			return;
		}
		Anexos.marcar(p, Anexos.VOANDO, false);
		boolean livre = p.gameMode().isCreative() || p.isSpectator();
		p.getAbilities().mayfly = livre;
		p.getAbilities().flying = p.isSpectator();
		p.onUpdateAbilities();
		p.resetFallDistance();
		sessao(p).quedaSegura = !p.onGround();
	}

	// ------------------------------------------------------------------ tick

	private static void tick(ServerPlayer p) {
		Sessao s = sessao(p);
		s.relogio++;
		if (!p.isAlive()) {
			s.tarefas.clear();
			s.novas.clear();
			if (Anexos.tem(p, Anexos.VOANDO)) voo(p, false);
			Anexos.marcar(p, Anexos.ESCUDO, false);
			Anexos.marcar(p, Anexos.INFINITO, false);
			Anexos.marcar(p, Anexos.CENA, false);
			Anexos.marcar(p, Anexos.SUBINDO, false);
			Jujutsu.pararCarga(p);
			return;
		}
		s.tarefas.addAll(s.novas);
		s.novas.clear();
		s.tarefas.removeIf(t -> s.relogio >= t.inicio && t.passo.test(s.relogio - t.inicio));

		if (s.relogio >= s.cenaAte) Anexos.marcar(p, Anexos.CENA, false);

		// Quem sai do voo no ar chega ao chão sem se machucar
		if (s.quedaSegura) {
			p.resetFallDistance();
			if (p.onGround() || p.isInWater()) s.quedaSegura = false;
		}
		boolean voando = Anexos.tem(p, Anexos.VOANDO);
		if (voando) {
			p.resetFallDistance();
			if (p.isPassenger() || p.isSpectator()) {
				voo(p, false);
				voando = false;
			}
		}
		boolean escudo = Anexos.tem(p, Anexos.ESCUDO);
		if (escudo && Itens.cajadoNaMao(p) == null && !feiticeiro(p)) {
			escudo(p, false);
			escudo = false;
		}

		boolean infinito = Anexos.tem(p, Anexos.INFINITO);
		if (infinito) Jujutsu.segurar(p);

		Corpo.tick(p, s);
		if (p.onGround()) s.saltosNoAr = 0;
		if (s.relogio % 5 != 0) return;
		DadosMago d = Anexos.dados(p);
		boolean jujutsu = feiticeiro(p);
		float ganho = 0.6f + d.manaMaxima() * 0.004f;
		// Cada técnica recupera energia no seu ritmo
		Corpo corpo = Corpo.de(d.estilo());
		if (jujutsu && corpo != null) ganho *= corpo.energia();
		float gasto = 0;
		if (!p.isCreative()) {
			if (voando && !Anexos.tem(p, Anexos.CENA)) gasto += p.isSprinting() ? 0.8f : 0.35f;
			if (escudo) gasto += 1;
		}
		float gastoInfinito = infinito && !p.isCreative() ? 0.7f : 0;
		// Quem está carregando ou mantendo uma magia não recupera mana ao mesmo tempo
		boolean parado = !voando && !escudo && (jujutsu || s.carga == null);
		DadosMago novo = d.comReserva(jujutsu, d.reserva(jujutsu) + (parado ? ganho : -gasto));
		novo = novo.comReserva(!jujutsu, novo.reserva(!jujutsu) + ganho);
		if (infinito) novo = novo.comReserva(true, novo.energia() - gastoInfinito - (parado || !jujutsu ? ganho : 0));
		Anexos.salvar(p, novo);
		if (infinito && gastoInfinito > 0 && novo.energia() <= 0) {
			Anexos.marcar(p, Anexos.INFINITO, false);
			semReserva(p, true);
		}
		if (gasto > 0 && novo.reserva(jujutsu) <= 0) {
			if (escudo) escudo(p, false);
			if (voando) {
				voo(p, false);
				p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0));
				p.sendOverlayMessage(Component.translatable("mensagem.magiasfrieren.voo_acabou").withStyle(ChatFormatting.RED));
			}
		}
	}

	/** Só para os testes automáticos: força um Kokusen no alvo à frente. */
	public static void testarKokusen(ServerPlayer p) {
		for (LivingEntity e : alvos(p, p.getBoundingBox().inflate(4))) {
			Jujutsu.kokusen(p, e, 12);
			return;
		}
	}

	/** Só para os testes automáticos: zera as recargas. */
	public static void testarSemRecarga(ServerPlayer p) {
		java.util.Arrays.fill(sessao(p).recargas, 0);
	}
}
