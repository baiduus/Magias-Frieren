package br.magias.frieren;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Técnicas da Naiara, personagem original do mod: a lua puxa, a maré responde. */
final class Mares {
	private Mares() {
	}

	static void soltar(ServerPlayer p, Magia m, float poder) {
		switch (m) {
			case FASE -> fase(p, poder);
			case ONDA -> onda(p, poder);
			case REFLUXO -> refluxo(p, poder);
			case ESPELHO -> espelho(p, poder);
			case CORRENTE -> corrente(p);
			case PLENA -> plena(p);
			case ECLIPSE -> eclipse(p, poder);
			case QUEDA -> queda(p, poder);
			default -> { }
		}
	}

	private static void ocupar(ServerPlayer p, int ticks) {
		Conjurador.sessao(p).ocupadoAte = Conjurador.sessao(p).relogio + ticks;
	}

	/** O chão embaixo de um ponto, ou o próprio ponto se não houver. */
	private static Vec3 chao(ServerPlayer p, Vec3 q) {
		double y = Jujutsu.solo(p.level(), q.add(0, 0.6, 0), 24);
		return Double.isNaN(y) ? q : new Vec3(q.x, y, q.z);
	}

	/** Tudo num raio, com dano cheio no centro e metade na borda, jogado para fora. */
	private static void impacto(ServerPlayer p, Vec3 c, double raio, float dano, double fora, double cima) {
		for (LivingEntity e : Conjurador.alvos(p, new AABB(c, c).inflate(raio))) {
			Vec3 rel = e.getBoundingBox().getCenter().subtract(c);
			double d = rel.length();
			if (d > raio + e.getBbWidth() * 0.5) continue;
			Conjurador.ferir(p, e, (float) (dano * (1 - 0.5 * Math.min(1, d / raio))));
			Vec3 lado = new Vec3(rel.x, 0, rel.z);
			Jujutsu.lancar(e, (lado.lengthSqr() < 0.02 ? Vec3.ZERO : lado.normalize().scale(fora)).add(0, cima, 0));
		}
	}

	/** Onda de Prata: uma parede de água que cresce e carrega quem estiver na frente. */
	private static void onda(ServerPlayer p, float poder) {
		Vec3 f = Jujutsu.frente(p), l = new Vec3(-f.z, 0, f.x), de = p.position();
		double alcance = 18 + 8 * Anexos.dados(p).progresso();
		int dura = (int) (alcance / 0.85);
		Rede.efeito(p, Rede.Efeito.ONDA_PRATA, de, f, (int) (alcance * 100));
		Conjurador.som(p, de, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2f, 0.6f);
		Conjurador.som(p, de, SoundEvents.BREEZE_WHIRL, 1.2f, 0.6f);
		Set<LivingEntity> ja = new HashSet<>();
		Conjurador.agendar(p, 0, t -> {
			double x = 1 + t * 0.85, larg = 2.6 + 4 * Math.min(1.0, t / 14.0);
			Vec3 c = de.add(f.scale(x));
			for (LivingEntity e : Conjurador.alvos(p, new AABB(c, c).inflate(larg + 1.5, 3.4, larg + 1.5))) {
				Vec3 rel = e.position().subtract(c);
				if (Math.abs(rel.dot(l)) > larg || Math.abs(rel.dot(f)) > 1.7) continue;
				if (ja.add(e)) Conjurador.ferir(p, e, 15 * poder);
				Jujutsu.lancar(e, f.scale(0.95).add(0, 0.2, 0));
				e.clearFire();
			}
			if (t % 2 == 0) for (int i = -1; i <= 1; i++) Jujutsu.quebrar(p, c.add(l.scale(i * larg * 0.6)).add(0, 1.3, 0), 1.3, 1.2f);
			if (t % 5 == 0) Conjurador.som(p, c, SoundEvents.PLAYER_SPLASH, 1.2f, 0.7f);
			if (t < dura) return false;
			Conjurador.som(p, c, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.8f, 0.8f);
			return true;
		});
	}

	/** Refluxo: a maré recua para um ponto, arrasta todos e volta de uma vez, para cima. */
	private static void refluxo(ServerPlayer p, float poder) {
		Vec3 c = chao(p, Conjurador.mira(p, 18));
		double raio = 7 + 3 * Anexos.dados(p).progresso();
		Rede.efeitoPerto(p.level(), c, 96, new Rede.Efeito(Rede.Efeito.REFLUXO, p.getId(), c, new Vec3(raio, 0, 0), 0));
		Conjurador.som(p, c, SoundEvents.CONDUIT_ACTIVATE, 1.6f, 0.7f);
		Conjurador.agendar(p, 0, t -> {
			if (t < 18) {
				for (LivingEntity e : Conjurador.alvos(p, new AABB(c, c).inflate(raio, 4, raio))) {
					Vec3 rel = c.subtract(e.position()).multiply(1, 0, 1);
					double d = rel.length();
					if (d > raio) continue;
					// Vem em espiral, como água num ralo
					Vec3 gira = new Vec3(-rel.z, 0, rel.x).scale(0.35);
					if (d > 0.5) Jujutsu.lancar(e, rel.add(gira).normalize().scale(Math.min(0.85, d * 0.22)).add(0, Math.min(0, e.getDeltaMovement().y), 0));
				}
				return false;
			}
			if (t == 18) {
				impacto(p, c, 4.2, 20 * poder, 0.12, 1.35);
				Jujutsu.quebrar(p, c.add(0, 0.4, 0), 1.8, 6);
				Conjurador.som(p, c, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2f, 0.5f);
				Conjurador.som(p, c, SoundEvents.TRIDENT_RIPTIDE_3.value(), 1.6f, 0.8f);
				return false;
			}
			if (t < 42) return false;
			// Quem subiu cai junto com a água
			for (LivingEntity e : Conjurador.alvos(p, new AABB(c, c).inflate(4.5, 14, 4.5))) {
				Conjurador.ferir(p, e, 8 * poder);
				Jujutsu.lancar(e, new Vec3(0, -1.1, 0));
			}
			return true;
		});
	}

	private static final int ESPELHO = 100;
	private static boolean devolvendo;

	/** Espelho d'Água: por cinco segundos, o que vem de frente volta para quem mandou. No fim, ou ao usar de novo, ele estilhaça. */
	private static void espelho(ServerPlayer p, float poder) {
		Conjurador.sessao(p).espelhoCarga = 0;
		Conjurador.sessao(p).espelhoAte = Conjurador.sessao(p).relogio + ESPELHO;
		Rede.efeito(p, Rede.Efeito.ESPELHO, p.position(), p.getLookAngle(), ESPELHO);
		Conjurador.som(p, p.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.6f, 0.7f);
		Conjurador.agendar(p, 0, t -> {
			if (!Conjurador.feiticeiro(p) || !p.isAlive()) {
				Conjurador.sessao(p).espelhoAte = 0;
				return true;
			}
			// espelhoAte zera quando ele é quebrado antes da hora
			if (t >= ESPELHO || Conjurador.sessao(p).espelhoAte == 0) {
				estilhacar(p, poder);
				return true;
			}
			Vec3 olho = p.getEyePosition(), dir = p.getLookAngle();
			for (var e : p.level().getEntities(p, p.getBoundingBox().inflate(3.4), e -> e instanceof Projectile)) {
				Projectile j = (Projectile) e;
				Vec3 rel = j.position().subtract(olho), v = j.getDeltaMovement();
				if (j.getOwner() == p || rel.dot(dir) < 0 || v.dot(rel) >= 0) continue;
				var dono = j.getOwner();
				Vec3 volta = dono == null ? dir : dono.getEyePosition().subtract(j.position()).normalize();
				j.setOwner(p);
				j.setDeltaMovement(volta.scale(Math.max(1.2, v.length() * 1.5)));
				j.syncVelocity = true;
				Conjurador.sessao(p).espelhoCarga += 5;
				brilhar(p, j.position());
			}
			return false;
		});
	}

	/** Pedido de quebrar antes da hora; o estilhaço sai no próximo tick. */
	static void quebrarEspelho(ServerPlayer p) {
		Conjurador.sessao(p).espelhoAte = 0;
		Rede.transmitir(p, new Rede.Animar(p.getId(), "espelho_quebra"));
	}

	/** Os cacos saem em leque; cada golpe que o espelho segurou deixa todos mais fortes. */
	private static void estilhacar(ServerPlayer p, float poder) {
		Conjurador.Sessao s = Conjurador.sessao(p);
		float carga = Math.min(60, s.espelhoCarga);
		s.espelhoAte = 0;
		s.espelhoCarga = 0;
		ocupar(p, 8);
		Vec3 dir = p.getLookAngle(), de = p.getEyePosition().add(0, -0.25, 0).add(dir.scale(1.55));
		Rede.efeito(p, Rede.Efeito.ESPELHO_QUEBRA, de, dir, (int) carga);
		Conjurador.som(p, de, SoundEvents.SHIELD_BREAK.value(), 1.6f, 1.3f);
		Conjurador.som(p, de, SoundEvents.AMETHYST_BLOCK_BREAK, 2f, 0.7f);
		Set<LivingEntity> ja = new HashSet<>();
		Conjurador.agendar(p, CACOS, t -> {
			double longe = 1 + t * 1.35;
			for (LivingEntity e : Conjurador.alvos(p, new AABB(de, de.add(dir.scale(longe))).inflate(longe * 0.5 + 1))) {
				Vec3 rel = e.getBoundingBox().getCenter().subtract(de);
				double d = rel.length();
				if (d > longe + 0.8 || d > 1.5 && rel.scale(1 / d).dot(dir) < 0.82 || !p.hasLineOfSight(e) || !ja.add(e)) continue;
				Conjurador.ferir(p, e, 12 * poder + carga * 1.2f);
				e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1, false, false), p);
				Jujutsu.lancar(e, dir.scale(0.7).add(0, 0.25, 0));
				Conjurador.som(p, e.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f, 1.5f);
			}
			return t >= 11;
		});
	}

	/** Ticks em que o espelho racha parado antes de os cacos voarem. */
	private static final int CACOS = 5;

	private static void brilhar(ServerPlayer p, Vec3 onde) {
		Rede.efeito(p, Rede.Efeito.ESPELHO_BATE, onde, p.getLookAngle(), 0);
		Conjurador.som(p, onde, SoundEvents.AMETHYST_BLOCK_CHIME, 1.6f, 0.6f);
		Conjurador.som(p, onde, SoundEvents.PLAYER_SPLASH, 0.8f, 1.5f);
	}

	/** Devolve false quando o espelho pega o golpe; o atacante leva a mesma força de volta. */
	static boolean defender(ServerPlayer p, DamageSource fonte, float dano) {
		Conjurador.Sessao s = Conjurador.sessao(p);
		Vec3 origem = fonte.getSourcePosition();
		if (devolvendo || s.relogio >= s.espelhoAte || origem == null || fonte.getEntity() == p) return true;
		Vec3 rel = origem.subtract(p.position().add(0, 1, 0));
		if (rel.lengthSqr() > 1.0e-4 && rel.normalize().dot(p.getLookAngle()) < 0) return true;
		s.espelhoCarga += dano;
		brilhar(p, p.getEyePosition().add(p.getLookAngle().scale(1.5)));
		if (fonte.getEntity() instanceof LivingEntity e && e.isAlive()) {
			devolvendo = true;
			try {
				Conjurador.ferir(p, e, Math.min(60, dano * 1.2f));
			} finally {
				devolvendo = false;
			}
			Vec3 fora = e.position().subtract(p.position()).multiply(1, 0, 1);
			if (fora.lengthSqr() > 0.01) Jujutsu.lancar(e, fora.normalize().scale(0.9).add(0, 0.35, 0));
		}
		return false;
	}

	/** Passo de Fase: some na lua nova e reaparece perto; com alguém na mira, sai pelo flanco dele, já virada. */
	private static void fase(ServerPlayer p, float poder) {
		double alcance = 9 + 3 * Anexos.dados(p).progresso();
		LivingEntity alvo = Jujutsu.perto(p, alcance + 3);
		Vec3 de = p.position(), destino;
		if (alvo != null) {
			Vec3 vai = alvo.position().subtract(de).multiply(1, 0, 1);
			vai = vai.lengthSqr() < 1.0e-4 ? Jujutsu.frente(p) : vai.normalize();
			double lado = p.getRandom().nextBoolean() ? 1 : -1;
			destino = alvo.position().add(new Vec3(-vai.z, 0, vai.x).scale(lado * (alvo.getBbWidth() * 0.5 + 1.2))).add(vai.scale(0.7));
		} else destino = Conjurador.mira(p, alcance).subtract(p.getLookAngle().scale(0.6));
		Vec3 achado = Jujutsu.ondeCabe(p, de, destino);
		if (achado == null) return;
		Rede.efeitoPerto(p.level(), de, 96, new Rede.Efeito(Rede.Efeito.FASE, p.getId(), de, achado, 0));
		Conjurador.som(p, de, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f, 0.6f);
		p.teleportTo(achado.x, achado.y, achado.z);
		if (alvo != null) p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, alvo.getEyePosition());
		p.setDeltaMovement(Vec3.ZERO);
		p.resetFallDistance();
		Conjurador.sessao(p).quedaSegura = true;
		// Quem estava colado no ponto de partida perde o alvo de vista
		for (LivingEntity e : Conjurador.alvos(p, new AABB(de, de).inflate(3))) e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 2, false, false), p);
		if (alvo != null) Conjurador.ferir(p, alvo, 6 * poder);
		Conjurador.som(p, achado, SoundEvents.BREEZE_JUMP, 0.8f, 1.5f);
	}

	private static final int CORRENTE = 140;

	/** Corrente Guiada: a maré em volta dela tira o rumo de quem vem e traz o alvo da mira para o alcance do golpe. */
	private static void corrente(ServerPlayer p) {
		Rede.efeito(p, Rede.Efeito.CORRENTE, p.position(), p.position(), CORRENTE);
		Conjurador.som(p, p.position(), SoundEvents.CONDUIT_ACTIVATE, 1.4f, 1.3f);
		Conjurador.agendar(p, 0, t -> {
			if (t >= CORRENTE || !Conjurador.feiticeiro(p) || !p.isAlive()) return true;
			Vec3 olho = p.getEyePosition(), dir = p.getLookAngle();
			LivingEntity foco = Conjurador.alvos(p, p.getBoundingBox().inflate(6)).stream()
					.filter(e -> e.getBoundingBox().getCenter().subtract(olho).normalize().dot(dir) > 0.9).min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
			for (LivingEntity e : Conjurador.alvos(p, p.getBoundingBox().inflate(6))) {
				Vec3 rel = p.position().subtract(e.position()).multiply(1, 0, 1), v = e.getDeltaMovement();
				double d = rel.length();
				if (d > 6 || d < 0.1) continue;
				if (e == foco) {
					if (d > 2.4) Jujutsu.lancar(e, rel.scale(0.28 / d).add(0, v.y, 0));
				} else if (v.dot(rel) > 0 || d < 2.5) {
					// Escorrega em curva em volta dela, sem chegar perto
					Vec3 gira = new Vec3(-rel.z, 0, rel.x).scale(0.3 / d);
					Jujutsu.lancar(e, gira.add(rel.scale(d < 3 ? -0.18 / d : 0)).add(0, v.y, 0));
				}
			}
			// Os projéteis dela corrigem a rota até o alvo mais próximo da linha
			for (var o : p.level().getEntities(p, p.getBoundingBox().inflate(32), o -> o instanceof Projectile j && j.getOwner() == p)) {
				Vec3 v = o.getDeltaMovement();
				double vel = v.length();
				if (vel < 0.2) continue;
				Conjurador.alvos(p, o.getBoundingBox().inflate(9)).stream().filter(e -> e.getBoundingBox().getCenter().subtract(o.position()).dot(v) > 0).min(Comparator.comparingDouble(o::distanceToSqr)).ifPresent(e -> {
					Vec3 quer = e.getBoundingBox().getCenter().subtract(o.position()).normalize();
					Jujutsu.lancar(o, v.scale(1 / vel).lerp(quer, 0.3).normalize().scale(vel));
				});
			}
			return false;
		});
	}

	private static final int PLENA = 240;

	/** Lua Plena: doze segundos com mais força e recarga menor, gastando energia. Se a energia acabar, ela perde o controle. */
	private static void plena(ServerPlayer p) {
		Conjurador.Sessao s = Conjurador.sessao(p);
		s.plenaAte = s.relogio + PLENA;
		Rede.efeito(p, Rede.Efeito.PLENA, p.position(), p.position(), PLENA);
		Conjurador.som(p, p.position(), SoundEvents.BEACON_ACTIVATE, 1.8f, 1.2f);
		Conjurador.agendar(p, 0, t -> {
			if (!p.isAlive() || !Conjurador.feiticeiro(p)) {
				s.plenaAte = 0;
				return true;
			}
			if (t >= PLENA) return true;
			if (Jujutsu.gastar(p, 0.3f)) return false;
			s.plenaAte = 0;
			Rede.efeito(p, Rede.Efeito.PLENA, p.position(), p.position(), 0);
			p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 1, false, false));
			p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1, false, false));
			Conjurador.som(p, p.position(), SoundEvents.BEACON_DEACTIVATE, 1.8f, 0.7f);
			return true;
		});
	}

	// ------------------------------------------------------------------ passivas

	/** Ciclo: cada técnica diferente da anterior, dentro de seis segundos, soma 8% de força, até 40%. Também conta a Lua Plena. */
	static float forca(ServerPlayer p, Magia m) {
		if (Anexos.dados(p).estilo() != Magia.NAIARA) return 1;
		Conjurador.Sessao s = Conjurador.sessao(p);
		s.ciclo = s.relogio < s.cicloAte && m != s.cicloUltima ? Math.min(5, s.ciclo + 1) : 0;
		s.cicloUltima = m;
		s.cicloAte = s.relogio + 120 + m.preparo;
		if (s.ciclo > 0) p.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("mensagem.magiasfrieren.ciclo", s.ciclo * 8).withColor(0xFFF0C0));
		return (1 + 0.08f * s.ciclo) * (s.relogio < s.plenaAte ? 1.5f : 1);
	}

	/** Na Lua Plena, a recarga cai para 60%. */
	static int recarga(ServerPlayer p, Magia m) {
		Conjurador.Sessao s = Conjurador.sessao(p);
		return m.estilo == Magia.NAIARA && m != Magia.PLENA && s.relogio < s.plenaAte ? Math.round(m.recarga * 0.6f) : m.recarga;
	}

	private static boolean dissipando;

	/** Dissipação: um terço do golpe se espalha pelo chão, como onda. Devolve false quando o golpe já foi aplicado menor. */
	static boolean dissipar(ServerPlayer p, DamageSource fonte, float dano) {
		if (dissipando || dano < 2 || fonte.getEntity() == null || Anexos.dados(p).estilo() != Magia.NAIARA || !Conjurador.feiticeiro(p)) return true;
		if (!Jujutsu.gastar(p, Math.min(8, dano * 0.4f))) return true;
		dissipando = true;
		try {
			p.hurtServer(p.level(), fonte, dano * 0.67f);
		} finally {
			dissipando = false;
		}
		Rede.efeito(p, Rede.Efeito.DISSIPA, p.position(), p.position(), (int) Math.min(30, dano));
		for (LivingEntity e : Conjurador.alvos(p, p.getBoundingBox().inflate(3))) {
			Vec3 fora = e.position().subtract(p.position()).multiply(1, 0, 1);
			if (fora.lengthSqr() > 0.01) Jujutsu.lancar(e, fora.normalize().scale(0.45).add(0, 0.15, 0));
		}
		return false;
	}

	/** Eclipse: um sol negro se fecha sobre o alvo e derrama a coroa num feixe. */
	private static void eclipse(ServerPlayer p, float poder) {
		Vec3 c = chao(p, Conjurador.mira(p, 40));
		double raio = 3.4 + 1.4 * Anexos.dados(p).progresso();
		Rede.efeitoPerto(p.level(), c, 160, new Rede.Efeito(Rede.Efeito.ECLIPSE, p.getId(), c, new Vec3(raio, 0, 0), 0));
		Conjurador.som(p, c, SoundEvents.BEACON_DEACTIVATE, 3f, 0.5f);
		Conjurador.agendar(p, 0, t -> {
			if (t == 20) {
				Conjurador.som(p, c, SoundEvents.WARDEN_SONIC_BOOM, 2.6f, 0.6f);
				Jujutsu.quebrar(p, c, 2.4, 20);
			}
			if (t < 52) for (LivingEntity e : Conjurador.alvos(p, new AABB(c, c).inflate(raio * 2.4, 14, raio * 2.4))) {
				Vec3 rel = c.subtract(e.position()).multiply(1, 0, 1);
				double d = rel.length();
				if (d > raio * 2.4) continue;
				if (d > 0.6) Jujutsu.lancar(e, rel.scale(Math.min(0.3, d * 0.12) / d).add(0, Math.min(0.02, e.getDeltaMovement().y), 0));
				if (t >= 20 && t % 4 == 0 && d < raio + 0.6) Conjurador.ferir(p, e, 6.5f * poder);
			}
			if (t >= 20 && t % 6 == 0) Conjurador.som(p, c, SoundEvents.CONDUIT_ATTACK_TARGET, 1.6f, 0.5f);
			if (t < 54) return false;
			impacto(p, c, raio * 2, 20 * poder, 0.9, 0.7);
			Jujutsu.quebrar(p, c, 3, 20);
			Conjurador.som(p, c, SoundEvents.GENERIC_EXPLODE.value(), 2.6f, 0.6f);
			return true;
		});
	}

	static final int DESCE = 36;

	/** Queda da Lua: uma lua inteira desce sobre o ponto da mira. */
	private static void queda(ServerPlayer p, float poder) {
		ServerLevel nivel = p.level();
		Vec3 c = chao(p, Conjurador.mira(p, 52));
		float f = Anexos.dados(p).progresso();
		double lua = 5 + 4 * f, raio = 13 + 9 * f;
		Rede.efeitoPerto(nivel, c, 220, new Rede.Efeito(Rede.Efeito.LUA_CAI, p.getId(), c, new Vec3(lua, raio, 0), DESCE));
		Conjurador.som(p, c, SoundEvents.WARDEN_SONIC_CHARGE, 4f, 0.5f);
		Conjurador.agendar(p, 0, t -> {
			if (t < DESCE) {
				if (t % 6 == 0) {
					Conjurador.som(p, c, SoundEvents.BREEZE_WHIRL, 3f, 0.5f + t * 0.01f);
					for (LivingEntity e : Conjurador.alvos(p, new AABB(c, c).inflate(raio))) e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 14, 3, false, false), p);
				}
				return false;
			}
			impacto(p, c, raio, 95 * poder, 1.5, 0.9);
			if (nivel.getGameRules().get(Regras.DESTRUIR_BLOCOS) && p.mayBuild()) Jujutsu.cratera(p, nivel, c.add(0, 1, 0), lua * 0.95 * (0.7 + 0.45 * f));
			Conjurador.som(p, c, SoundEvents.GENERIC_EXPLODE.value(), 5f, 0.4f);
			Conjurador.som(p, c, SoundEvents.MACE_SMASH_GROUND_HEAVY, 4f, 0.5f);
			return true;
		});
	}

	// ------------------------------------------------------------------ domínio

	/** Marés do domínio, contadas depois da abertura; a última é a lua tocando o mar. */
	static final int MARE = 45, TOQUE = 240;

	/** Mar de Plenilúnio: o corpo pesa na água, a maré sobe a cada 45 ticks e a lua fecha a cena. */
	static void dominio(ServerPlayer p, LivingEntity e, int t, float poder) {
		e.setDeltaMovement(e.getDeltaMovement().multiply(0.35, 1, 0.35));
		if (t % 5 == 0) e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 4, false, false), p);
		if (t == TOQUE) {
			Conjurador.ferir(p, e, 45 * poder);
			Jujutsu.lancar(e, new Vec3(0, 0.6, 0));
		} else if (t > 0 && t < TOQUE && t % MARE == 15) {
			Conjurador.ferir(p, e, 12 * poder);
			Jujutsu.lancar(e, new Vec3(0, 0.95, 0));
			Rede.efeito(p, Rede.Efeito.PILAR_AGUA, e.position(), e.position(), 0);
			Conjurador.som(p, e.position(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.4f, 0.7f);
		}
	}
}
