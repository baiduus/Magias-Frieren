package br.magias.frieren;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Técnicas amaldiçoadas. Usa as ferramentas do Conjurador. */
final class Jujutsu {
	/** Uma expansão de domínio aberta. */
	static final class Dominio {
		final ServerPlayer dono;
		final ServerLevel nivel;
		final Magia tipo;
		final Vec3 centro;
		final double raio;
		final float poder;
		int idade;

		Dominio(ServerPlayer dono, Magia tipo, Vec3 centro, float poder) {
			this.dono = dono;
			this.nivel = dono.level();
			this.tipo = tipo;
			this.centro = centro;
			this.poder = poder;
			this.raio = raio(tipo);
		}
	}

	private static final List<Dominio> DOMINIOS = new ArrayList<>();

	private Jujutsu() {
	}

	static double raio(Magia tipo) {
		return tipo == Magia.SANTUARIO ? 24 : 16;
	}

	static boolean dominioAberto(ServerPlayer p) {
		return DOMINIOS.stream().anyMatch(d -> d.dono == p);
	}

	static void limpar() {
		DOMINIOS.clear();
	}

	static void soltar(ServerPlayer p, Magia m, float poder) {
		switch (m) {
			case AZUL -> azul(p, poder);
			case VERMELHO -> vermelho(p, poder);
			case ROXO -> roxo(p, poder);
			case DESMANTELAR -> desmantelar(p, poder);
			case CLIVAR -> clivar(p, poder);
			case FUGA -> fuga(p, poder);
			case LOBOS -> lobos(p);
			case AVE -> invocar(p, Criaturas.AVE, 0, 900, new Vec3(0, 2.5, 0));
			case COLOSSO -> invocar(p, Criaturas.COLOSSO, 0, 900, frente(p).scale(3));
			case MERGULHO -> mergulho(p);
			case PUNHO -> punho(p, poder);
			case INVESTIDA -> investida(p, poder);
			default -> { }
		}
	}

	private static Vec3 frente(ServerPlayer p) {
		double y = Math.toRadians(p.getYRot());
		return new Vec3(-Math.sin(y), 0, Math.cos(y));
	}

	private static void lancar(LivingEntity e, Vec3 v) {
		e.setDeltaMovement(v);
		e.syncVelocity = true;
	}

	// ------------------------------------------------------------------ Ilimitado

	private static void azul(ServerPlayer p, float poder) {
		Vec3 olho = p.getEyePosition();
		Vec3 mira = Conjurador.mira(p, 16);
		Vec3 c = mira.subtract(p.getLookAngle().scale(Math.min(0.8, olho.distanceTo(mira) * 0.3)));
		Rede.efeito(p, Rede.Efeito.AZUL, c, c, 50);
		Conjurador.som(p, c, SoundEvents.CONDUIT_ACTIVATE, 1.6f, 0.6f);
		Conjurador.som(p, c, SoundEvents.PORTAL_TRIGGER, 0.35f, 1.8f);
		Conjurador.agendar(p, 0, t -> {
			for (LivingEntity e : Conjurador.alvos(p, new AABB(c, c).inflate(10))) {
				Vec3 rel = c.subtract(e.getBoundingBox().getCenter());
				double d = rel.length();
				if (d > 10) continue;
				double puxa = Math.min(d * 0.32, 0.35 + 1.1 * (1 - d / 10));
				lancar(e, d < 0.6 ? rel.scale(0.4) : rel.scale(puxa / d));
				e.resetFallDistance();
				if (t % 10 == 5 && d < 3) Conjurador.ferir(p, e, 3.5f * poder);
			}
			if (t % 12 == 0) Conjurador.som(p, c, SoundEvents.CONDUIT_ATTACK_TARGET, 0.9f, 0.7f);
			if (t < 48) return false;
			for (LivingEntity e : Conjurador.alvos(p, new AABB(c, c).inflate(3.5))) Conjurador.ferir(p, e, 9 * poder);
			Rede.efeito(p, Rede.Efeito.EXPLOSAO, c, new Vec3(3.2, 0, 0), 0x3FA0FF);
			Conjurador.som(p, c, SoundEvents.WARDEN_SONIC_BOOM, 0.6f, 1.5f);
			return true;
		});
	}

	private static void vermelho(ServerPlayer p, float poder) {
		Vec3 de = Conjurador.ponta(p);
		Vec3 ate = Conjurador.mira(p, 44);
		int viagem = Math.max(1, (int) (de.distanceTo(ate) / 3.2));
		Rede.efeito(p, Rede.Efeito.VERMELHO, de, ate, viagem);
		Conjurador.som(p, de, SoundEvents.BLAZE_SHOOT.value(), 1f, 1.7f);
		Conjurador.agendar(p, viagem, t -> {
			Rede.efeito(p, Rede.Efeito.EXPLOSAO, ate, new Vec3(5.5, 0, 0), 0xFF3030);
			Conjurador.som(p, ate, SoundEvents.GENERIC_EXPLODE.value(), 1.4f, 1.1f);
			for (LivingEntity e : Conjurador.alvos(p, new AABB(ate, ate).inflate(5.5))) {
				Vec3 rel = e.getBoundingBox().getCenter().subtract(ate);
				double d = rel.length();
				if (d > 5.5) continue;
				Conjurador.ferir(p, e, (float) (18 * poder * (1 - d * 0.08)));
				Vec3 fora = d < 0.3 ? p.getLookAngle() : rel.scale(1 / d).add(p.getLookAngle().scale(0.8)).normalize();
				lancar(e, fora.scale(2.4 - d * 0.18).add(0, 0.45, 0));
			}
			quebrar(p, ate, 2.4, 12);
			return true;
		});
	}

	private static void roxo(ServerPlayer p, float poder) {
		Vec3 dir = p.getLookAngle();
		Vec3 de = p.getEyePosition().add(dir.scale(2.6)).add(0, -0.2, 0);
		Rede.efeito(p, Rede.Efeito.ROXO, de, dir, 44);
		Conjurador.som(p, de, SoundEvents.WARDEN_SONIC_BOOM, 2f, 0.55f);
		Conjurador.som(p, de, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.4f, 0.6f);
		if (!Anexos.tem(p, Anexos.VOANDO)) lancar(p, dir.scale(-0.35).add(0, 0.05, 0));
		Set<LivingEntity> atingidos = new HashSet<>();
		Conjurador.agendar(p, 0, t -> {
			Vec3 a = de.add(dir.scale(t * 1.6));
			Vec3 b = a.add(dir.scale(1.6));
			for (LivingEntity e : Conjurador.alvos(p, new AABB(a, b).inflate(3.4))) {
				if (atingidos.contains(e) || e.getBoundingBox().getCenter().distanceTo(b) > 4) continue;
				atingidos.add(e);
				Conjurador.ferir(p, e, 60 * poder);
				lancar(e, dir.scale(1.6).add(0, 0.3, 0));
			}
			quebrar(p, b, 3, 1200);
			if (t % 6 == 0) Conjurador.som(p, b, SoundEvents.LIGHTNING_BOLT_IMPACT, 1f, 0.5f);
			return t >= 44;
		});
	}

	/** Apaga blocos numa esfera, só com a regra ligada. Nunca toca em baús, blocos com dados ou bedrock. */
	private static void quebrar(ServerPlayer p, Vec3 c, double raio, float durezaMaxima) {
		ServerLevel nivel = p.level();
		if (!nivel.getGameRules().get(Regras.DESTRUIR_BLOCOS) || !p.mayBuild()) return;
		int r = (int) Math.ceil(raio);
		BlockPos meio = BlockPos.containing(c);
		for (BlockPos pos : BlockPos.betweenClosed(meio.offset(-r, -r, -r), meio.offset(r, r, r))) {
			if (Vec3.atCenterOf(pos).distanceToSqr(c) > raio * raio) continue;
			BlockState b = nivel.getBlockState(pos);
			float dureza = b.getDestroySpeed(nivel, pos);
			if (b.isAir() || dureza < 0 || dureza > durezaMaxima || b.hasBlockEntity() || !nivel.mayInteract(p, pos)) continue;
			nivel.setBlockAndUpdate(pos.immutable(), Blocks.AIR.defaultBlockState());
		}
	}

	static void infinito(ServerPlayer p) {
		boolean ligar = !Anexos.tem(p, Anexos.INFINITO);
		if (ligar && !p.isCreative() && Anexos.dados(p).energia() < 5) {
			Conjurador.semReserva(p, true);
			return;
		}
		Anexos.marcar(p, Anexos.INFINITO, ligar);
		p.sendOverlayMessage(Component.translatable(ligar ? "mensagem.magiasfrieren.infinito_on" : "mensagem.magiasfrieren.infinito_off").withStyle(ChatFormatting.AQUA));
		Conjurador.som(p, p.position(), ligar ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE, 0.4f, 1.8f);
	}

	/** Tudo que se aproxima fica cada vez mais lento e nunca chega. */
	static void segurar(ServerPlayer p) {
		Vec3 c = p.position().add(0, 1, 0);
		for (var e : p.level().getEntities(p, p.getBoundingBox().inflate(5), e -> e instanceof Projectile || e instanceof LivingEntity)) {
			Vec3 rel = e.position().subtract(c);
			double d = Math.max(0.1, rel.length());
			if (e instanceof Projectile j) {
				if (j.getOwner() == p) continue;
				Vec3 v = j.getDeltaMovement();
				if (v.dot(rel) >= 0) continue;
				if (v.lengthSqr() > 0.05) Rede.efeito(p, Rede.Efeito.INFINITO, j.position(), c, 0);
				j.setDeltaMovement(v.scale(d < 2.4 ? 0.02 : 0.35));
				j.syncVelocity = true;
			} else if (e instanceof Mob m && d < 2 && !(m instanceof Shikigami s && s.dono() == p) && m.getTarget() == p) {
				Vec3 fora = new Vec3(rel.x, 0, rel.z).normalize().scale(0.12);
				m.setDeltaMovement(m.getDeltaMovement().multiply(0.2, 1, 0.2).add(fora));
			}
		}
	}

	// ------------------------------------------------------------------ Santuário

	private static void desmantelar(ServerPlayer p, float poder) {
		Conjurador.agendar(p, 0, t -> {
			if (t % 3 != 0) return false;
			Vec3 de = p.getEyePosition().add(0, -0.3, 0).add(p.getLookAngle().scale(1.2));
			Vec3 ate = Conjurador.bloqueio(p, de, de.add(p.getLookAngle().scale(30)));
			Rede.efeito(p, Rede.Efeito.DESMANTELAR, de, ate, p.getRandom().nextInt());
			Conjurador.som(p, de, SoundEvents.PLAYER_ATTACK_SWEEP, 1f, 1.5f + p.getRandom().nextFloat() * 0.4f);
			Conjurador.som(p, ate, SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.4f, 2f);
			for (LivingEntity e : Conjurador.noCaminho(p, de, ate, 1)) {
				Conjurador.ferir(p, e, 7.5f * poder);
				Rede.efeito(p, Rede.Efeito.CLIVAR, e.getBoundingBox().getCenter(), new Vec3(e.getBbHeight(), 0, 0), 2);
			}
			quebrar(p, ate, 1.3, 3);
			return t >= 6;
		});
	}

	/** Clivar se ajusta ao alvo: quanto mais vida ele tem, mais fundo corta. */
	private static void clivar(ServerPlayer p, float poder) {
		LivingEntity e = perto(p, 5);
		if (e == null) {
			Conjurador.som(p, p.position(), SoundEvents.PLAYER_ATTACK_NODAMAGE, 1f, 1.4f);
			return;
		}
		Rede.efeito(p, Rede.Efeito.CLIVAR, e.getBoundingBox().getCenter(), new Vec3(e.getBbHeight(), 0, 0), 9);
		Conjurador.som(p, e.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, 0.7f);
		Conjurador.som(p, e.position(), SoundEvents.TRIDENT_RIPTIDE_3.value(), 0.7f, 1.7f);
		Conjurador.agendar(p, 3, t -> {
			if (e.isAlive()) Conjurador.ferir(p, e, Math.min(70, 10 * poder + e.getMaxHealth() * 0.25f));
			return true;
		});
	}

	private static LivingEntity perto(ServerPlayer p, double alcance) {
		Vec3 olho = p.getEyePosition();
		return Conjurador.noCaminho(p, olho, Conjurador.bloqueio(p, olho, olho.add(p.getLookAngle().scale(alcance))), 0.6).stream()
				.min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
	}

	private static final int ESFERA = 80, RECUO = 225, FIM = 305;
	private static final double RAIO_COLUNA = 12;

	/** Fuga: a mesma sequência do Fuga do Yas. Flecha, esfera que cresce por 80 ticks, coluna de fogo e recuo. */
	private static void fuga(ServerPlayer p, float poder) {
		Vec3 de = Conjurador.ponta(p);
		Vec3 ate = Conjurador.mira(p, 90);
		int viagem = Math.max(2, (int) (de.distanceTo(ate) / 4));
		Rede.efeito(p, Rede.Efeito.FUGA, de, ate, viagem);
		Conjurador.som(p, de, SoundEvents.TRIDENT_THUNDER.value(), 0.6f, 1.6f);
		Vec3 chao = Conjurador.bloqueio(p, ate.add(0, 0.3, 0), ate.add(0, -14, 0));
		Conjurador.agendar(p, viagem, t -> {
			if (t == 0) {
				Rede.efeitoPerto(p.level(), chao, 128, new Rede.Efeito(Rede.Efeito.FUGA_IMPACTO, p.getId(), chao, new Vec3(RAIO_COLUNA, 0, 0), 0));
				for (LivingEntity e : Conjurador.alvos(p, new AABB(ate, ate).inflate(3))) Conjurador.ferir(p, e, 12 * poder);
			}
			if (t < ESFERA) {
				// A esfera puxa tudo para perto antes de estourar
				if (t % 2 == 0) for (LivingEntity e : Conjurador.alvos(p, new AABB(chao, chao).inflate(RAIO_COLUNA + 3))) {
					Vec3 rel = chao.subtract(e.position());
					double d = rel.horizontalDistance();
					if (d > 1.5) lancar(e, e.getDeltaMovement().multiply(0.4, 1, 0.4).add(rel.x / d * 0.16, 0, rel.z / d * 0.16));
				}
				return false;
			}
			if (t == ESFERA) {
				for (LivingEntity e : naColuna(p, chao, RAIO_COLUNA)) {
					Conjurador.ferir(p, e, 70 * poder);
					e.igniteForSeconds(12);
					lancar(e, new Vec3(0, 0.9, 0));
				}
				Conjurador.som(p, chao, SoundEvents.GENERIC_EXPLODE.value(), 4f, 0.5f);
				quebrar(p, chao, 7, 30);
				return false;
			}
			double raio = t < RECUO ? RAIO_COLUNA : RAIO_COLUNA * (FIM - t) / (FIM - RECUO);
			if (t % 10 == 0) for (LivingEntity e : naColuna(p, chao, raio)) {
				Conjurador.ferir(p, e, 5 * poder);
				e.igniteForSeconds(6);
			}
			return t >= FIM;
		});
	}

	private static List<LivingEntity> naColuna(ServerPlayer p, Vec3 chao, double raio) {
		List<LivingEntity> lista = Conjurador.alvos(p, new AABB(chao.x - raio, chao.y - 3, chao.z - raio, chao.x + raio, chao.y + 40, chao.z + raio));
		lista.removeIf(e -> e.position().subtract(chao).horizontalDistance() > raio);
		return lista;
	}

	// ------------------------------------------------------------------ Dez Sombras

	private static void recolherTipo(ServerPlayer p, EntityType<Shikigami> tipo) {
		for (var e : p.level().getEntities(p, p.getBoundingBox().inflate(64), e -> e instanceof Shikigami s && s.dono() == p && s.getType() == tipo)) ((Shikigami) e).recolher();
	}

	private static void lobos(ServerPlayer p) {
		double y = Math.toRadians(p.getYRot());
		Vec3 lado = new Vec3(-Math.cos(y), 0, -Math.sin(y));
		invocar(p, Criaturas.LOBO, 0, 900, frente(p).scale(1.6).add(lado.scale(1.3)));
		surgir(p, Criaturas.LOBO, 1, 900, frente(p).scale(1.6).add(lado.scale(-1.3)));
		Conjurador.som(p, p.position(), SoundEvents.WARDEN_ANGRY, 0.5f, 1.8f);
	}

	private static void invocar(ServerPlayer p, EntityType<Shikigami> tipo, int variante, int duracao, Vec3 onde) {
		recolherTipo(p, tipo);
		surgir(p, tipo, variante, duracao, onde);
	}

	private static void surgir(ServerPlayer p, EntityType<Shikigami> tipo, int variante, int duracao, Vec3 onde) {
		Shikigami s = tipo.create(p.level(), EntitySpawnReason.MOB_SUMMONED);
		if (s == null) return;
		Vec3 pos = p.position().add(onde);
		s.snapTo(pos.x, pos.y, pos.z, p.getYRot(), 0);
		if (!p.level().noCollision(s)) s.snapTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);
		s.preparar(p, variante, duracao);
		p.level().addFreshEntity(s);
		Rede.efeito(p, Rede.Efeito.SOMBRA, new Vec3(pos.x, p.getY(), pos.z), pos, tipo == Criaturas.COLOSSO ? 3 : 1);
		Conjurador.som(p, pos, SoundEvents.SCULK_CATALYST_BLOOM, 1.5f, 0.7f);
		if (tipo == Criaturas.COLOSSO) Conjurador.som(p, pos, SoundEvents.RAVAGER_ROAR, 1.6f, 0.55f);
		if (tipo == Criaturas.AVE) Conjurador.som(p, pos, SoundEvents.PHANTOM_SWOOP, 1.4f, 0.8f);
	}

	private static void mergulho(ServerPlayer p) {
		LivingEntity alvo = perto(p, 22);
		Vec3 de = p.position();
		Vec3 destino;
		if (alvo != null) {
			Vec3 atras = new Vec3(alvo.getX() - p.getX(), 0, alvo.getZ() - p.getZ()).normalize().scale(alvo.getBbWidth() * 0.5 + 1.2);
			destino = alvo.position().add(atras);
		} else {
			destino = Conjurador.mira(p, 22).subtract(p.getLookAngle().scale(0.6));
		}
		// Recua pelo caminho até achar um lugar onde o corpo cabe
		Vec3 achado = null;
		for (int i = 0; i <= 12 && achado == null; i++) {
			Vec3 q = destino.lerp(de, i / 12.0);
			for (double sobe = 0; sobe <= 1.01 && achado == null; sobe += 0.5) {
				Vec3 c = q.add(0, sobe, 0);
				if (p.level().noCollision(p, p.getBoundingBox().move(c.subtract(de)))) achado = c;
			}
		}
		if (achado == null) return;
		Rede.efeito(p, Rede.Efeito.SOMBRA, de, de, 1);
		p.teleportTo(achado.x, achado.y, achado.z);
		p.resetFallDistance();
		Rede.efeito(p, Rede.Efeito.SOMBRA, achado, achado, 1);
		Conjurador.som(p, achado, SoundEvents.SCULK_BLOCK_SPREAD, 1.6f, 0.6f);
	}

	// ------------------------------------------------------------------ corpo a corpo

	private static void punho(ServerPlayer p, float poder) {
		LivingEntity e = perto(p, 4.5);
		if (!Anexos.tem(p, Anexos.VOANDO)) lancar(p, p.getLookAngle().multiply(0.7, 0.2, 0.7));
		if (e == null) {
			Conjurador.som(p, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, 0.8f);
			return;
		}
		Vec3 dir = p.getLookAngle();
		golpe(p, e, 9 * poder, 1);
		// A energia chega atrasada: o segundo impacto
		Conjurador.agendar(p, 6, t -> {
			if (!e.isAlive()) return true;
			golpe(p, e, 12 * poder, 2);
			lancar(e, dir.multiply(1.5, 0, 1.5).add(0, 0.4, 0));
			return true;
		});
	}

	private static void golpe(ServerPlayer p, LivingEntity e, float dano, int forca) {
		Conjurador.ferir(p, e, dano);
		Rede.efeito(p, Rede.Efeito.SOCO, e.getBoundingBox().getCenter(), p.getLookAngle(), forca);
		Conjurador.som(p, e.position(), forca > 1 ? SoundEvents.MACE_SMASH_AIR : SoundEvents.PLAYER_ATTACK_STRONG, 1.2f, forca > 1 ? 0.8f : 0.7f);
	}

	private static void investida(ServerPlayer p, float poder) {
		LivingEntity e = perto(p, 14);
		if (e == null) {
			lancar(p, p.getLookAngle().multiply(1.6, 0.5, 1.6).add(0, 0.1, 0));
			return;
		}
		Conjurador.agendar(p, 0, t -> {
			if (!e.isAlive() || t > 40) return true;
			Vec3 rel = e.position().subtract(p.position());
			double d = rel.length();
			if (d > 2.6) {
				lancar(p, rel.scale(Math.min(1.7, d * 0.5) / d));
				return t > 14;
			}
			if (t % 4 != 0) return false;
			int n = t / 4;
			lancar(p, Vec3.ZERO);
			boolean fim = n >= 6 || t >= 30;
			if (fim) {
				Rede.transmitir(p, new Rede.Animar(p.getId(), "soco_final"));
				if (p.getRandom().nextFloat() < 0.35f) kokusen(p, e, 14 * poder);
				else golpe(p, e, 14 * poder, 2);
				lancar(e, p.getLookAngle().multiply(1.8, 0, 1.8).add(0, 0.55, 0));
				return true;
			}
			golpe(p, e, 3.5f * poder, 1);
			lancar(e, new Vec3(0, 0.05, 0));
			return false;
		});
	}

	static void kokusen(ServerPlayer p, LivingEntity e, float dano) {
		Vec3 c = e.getBoundingBox().getCenter();
		Rede.efeito(p, Rede.Efeito.KOKUSEN, c, p.getLookAngle(), 0);
		Conjurador.som(p, c, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.6f, 0.7f);
		Conjurador.som(p, c, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.4f, 0.8f);
		p.sendOverlayMessage(Component.translatable("mensagem.magiasfrieren.kokusen").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
		Conjurador.sessao(p).zonaAte = Conjurador.sessao(p).relogio + 160;
		if (e.isAlive()) Conjurador.ferir(p, e, (float) Math.min(120, Math.pow(Math.max(1, dano), 1.3)));
	}

	/** Golpes comuns de mão vazia: energia no punho, animação própria e chance de Kokusen. */
	static void socoComum(ServerPlayer p, LivingEntity e, float dano) {
		Conjurador.Sessao s = Conjurador.sessao(p);
		s.combo = s.relogio - s.ultimoSoco > 22 ? 0 : (s.combo + 1) % 4;
		s.ultimoSoco = s.relogio;
		Rede.transmitir(p, new Rede.Animar(p.getId(), "soco_" + (s.combo + 1)));
		boolean zona = s.relogio < s.zonaAte;
		if (p.getRandom().nextFloat() < (zona ? 0.25f : 0.07f)) {
			kokusen(p, e, dano + 9 * Anexos.dados(p).poder());
			return;
		}
		Rede.efeito(p, Rede.Efeito.SOCO, e.getBoundingBox().getCenter(), p.getLookAngle(), s.combo == 3 ? 2 : 1);
		if (e.isAlive()) Conjurador.ferir(p, e, dano + 4 * Anexos.dados(p).poder());
		if (s.combo == 3) lancar(e, p.getLookAngle().multiply(1, 0, 1).add(0, 0.4, 0));
	}

	// ------------------------------------------------------------------ expansão de domínio

	/** Começa a cena. O domínio só fere depois da abertura, no instante da explosão do áudio. */
	static void abrir(ServerPlayer p, Magia m, float poder) {
		DOMINIOS.removeIf(d -> d.dono == p);
		Dominio d = new Dominio(p, m, p.position(), poder);
		DOMINIOS.add(d);
		Rede.efeitoPerto(d.nivel, d.centro, 128, new Rede.Efeito(Rede.Efeito.DOMINIO, p.getId(), d.centro, new Vec3(d.raio, m.duracaoDominio(), p.getYRot()), m.ordinal()));
	}

	static void tickDominios() {
		DOMINIOS.removeIf(d -> {
			d.idade++;
			ServerPlayer p = d.dono;
			int abertura = d.tipo.preparo;
			boolean fim = d.idade > d.tipo.duracaoDominio() || !p.isAlive() || p.isRemoved() || p.level() != d.nivel || p.position().distanceTo(d.centro) > d.raio + 6;
			if (fim) {
				Rede.efeitoPerto(d.nivel, d.centro, 128, new Rede.Efeito(Rede.Efeito.DOMINIO_FIM, p.getId(), d.centro, new Vec3(d.raio, 0, 0), d.tipo.ordinal()));
				Conjurador.som(p, d.centro, SoundEvents.SHIELD_BREAK.value(), 1.6f, 0.6f);
				return true;
			}
			if (d.idade < abertura) {
				// Quem está dentro sente a pressão enquanto o domínio se forma
				if (d.idade % 10 == 1) for (LivingEntity e : Conjurador.alvos(p, new AABB(d.centro, d.centro).inflate(d.raio))) e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 25, 9, false, false), p);
				// Quem está colado é empurrado para fora logo no começo da pose
				if (d.idade == 2) for (LivingEntity e : Conjurador.alvos(p, p.getBoundingBox().inflate(5))) {
					Vec3 rel = e.position().subtract(p.position()).multiply(1, 0, 1);
					if (rel.lengthSqr() > 0.01) lancar(e, rel.normalize().scale(0.9).add(0, 0.3, 0));
				}
				return false;
			}
			if (d.tipo == Magia.JARDIM && (d.idade == abertura + 14 || d.idade == abertura + 105)) {
				// Os lobos se multiplicam na sombra
				int n = d.idade == abertura + 14 ? 3 : 2;
				for (int i = 0; i < n; i++) {
					double a = Math.TAU * i / n + p.getRandom().nextDouble();
					surgir(p, Criaturas.LOBO, i % 2, d.tipo.duracaoDominio() - d.idade, d.centro.subtract(p.position()).add(Math.cos(a) * 5, 0.1, Math.sin(a) * 5));
				}
			}
			for (LivingEntity e : Conjurador.alvos(p, new AABB(d.centro, d.centro).inflate(d.raio))) {
				double longe = e.position().distanceTo(d.centro);
				if (longe > d.raio) continue;
				switch (d.tipo) {
					case VAZIO -> {
						// Informação sem fim: a mente trava e o corpo para
						e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
						if (d.idade % 5 == 0) {
							e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 9, false, false), p);
							e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 9, false, false), p);
							e.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 60, 4, false, false), p);
						}
						if (e instanceof Mob m) {
							m.setTarget(null);
							m.getNavigation().stop();
						}
						if (d.idade % 20 == 0) Conjurador.ferir(p, e, 3 * d.poder);
					}
					case SANTUARIO -> {
						// Acerto garantido: cortes sem parar em tudo que está dentro
						if ((d.idade + e.getId()) % 6 == 0) {
							Conjurador.ferir(p, e, 4.5f * d.poder);
							Rede.efeito(p, Rede.Efeito.CLIVAR, e.getBoundingBox().getCenter(), new Vec3(e.getBbHeight(), 0, 0), 2);
						}
					}
					default -> {
						e.setDeltaMovement(e.getDeltaMovement().multiply(0.3, 1, 0.3));
						if (d.idade % 5 == 0) e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 3, false, false), p);
						if ((d.idade + e.getId()) % 14 == 0) {
							Conjurador.ferir(p, e, 7 * d.poder);
							Rede.efeito(p, Rede.Efeito.ESPINHO, e.position(), e.position(), 0);
						}
					}
				}
			}
			if (d.tipo == Magia.SANTUARIO && d.idade % 4 == 0) {
				double a = p.getRandom().nextDouble() * Math.TAU;
				double r = 4 + p.getRandom().nextDouble() * (d.raio - 4);
				Vec3 q = d.centro.add(Math.cos(a) * r, 1, Math.sin(a) * r);
				quebrar(p, Conjurador.bloqueio(p, q.add(0, 8, 0), q.add(0, -4, 0)), 1.5, 3);
				if (d.idade % 8 == 0) Conjurador.som(p, q, SoundEvents.PLAYER_ATTACK_SWEEP, 1f, 1.2f + p.getRandom().nextFloat() * 0.7f);
			}
			return false;
		});
	}

	/** O Infinito segura qualquer golpe que tenha origem. */
	static boolean defenderInfinito(ServerPlayer p, DamageSource fonte, float dano) {
		if (fonte.getSourcePosition() == null || fonte.getEntity() == p) return true;
		DadosMago d = Anexos.dados(p);
		float custo = p.isCreative() ? 0 : dano * 0.8f;
		if (d.energia() < custo) {
			Anexos.marcar(p, Anexos.INFINITO, false);
			Conjurador.semReserva(p, true);
			return true;
		}
		Anexos.salvar(p, d.comReserva(true, d.energia() - custo));
		Vec3 c = p.position().add(0, 1.1, 0);
		Rede.efeito(p, Rede.Efeito.INFINITO, c.add(fonte.getSourcePosition().subtract(c).normalize().scale(1.1)), c, 0);
		Conjurador.som(p, c, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8f, 0.6f);
		return false;
	}
}
