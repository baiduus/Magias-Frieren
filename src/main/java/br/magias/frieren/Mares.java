package br.magias.frieren;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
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
			case CRESCENTE -> crescente(p, poder);
			case ONDA -> onda(p, poder);
			case REFLUXO -> refluxo(p, poder);
			case ESPELHO -> espelho(p, poder);
			case FASES -> fases(p, poder);
			case SALTO -> salto(p, poder);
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

	static final int VOLTA = 24;

	/** Caminho da lâmina: uma volta em forma de folha, que sai por um lado e chega pelo outro. O cliente faz a mesma conta. */
	private static Vec3 caminho(Vec3 de, Vec3 dir, double alcance, double f) {
		Vec3 lado = dir.cross(new Vec3(0, 1, 0));
		lado = lado.lengthSqr() < 1.0e-4 ? new Vec3(1, 0, 0) : lado.normalize();
		return de.add(dir.scale(alcance * Math.sin(Math.PI * f))).add(lado.scale(alcance * 0.24 * Math.sin(Math.TAU * f)));
	}

	/** Lâmina Crescente: vai e volta, e corta nas duas passagens. */
	private static void crescente(ServerPlayer p, float poder) {
		Vec3 dir = p.getLookAngle(), de = p.getEyePosition().add(0, -0.35, 0).add(dir.scale(0.8));
		double alcance = de.distanceTo(Conjurador.bloqueio(p, de, de.add(dir.scale(20))));
		Rede.efeito(p, Rede.Efeito.CRESCENTE, de, dir, (int) (alcance * 100));
		Conjurador.som(p, de, SoundEvents.TRIDENT_THROW.value(), 1.2f, 1.3f);
		List<Set<LivingEntity>> ja = List.of(new HashSet<>(), new HashSet<>());
		Conjurador.agendar(p, 0, t -> {
			Vec3 a = caminho(de, dir, alcance, Math.max(0, t - 1.0) / VOLTA), b = caminho(de, dir, alcance, (double) t / VOLTA);
			Set<LivingEntity> feitos = ja.get(t <= VOLTA / 2 ? 0 : 1);
			for (LivingEntity e : Conjurador.alvos(p, new AABB(a, b).inflate(1.7))) {
				if (!feitos.add(e)) continue;
				Conjurador.ferir(p, e, 11 * poder);
				Conjurador.som(p, e.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1f, 1.5f);
			}
			if (t % 3 == 0) Jujutsu.quebrar(p, b, 0.9, 1);
			if (t == VOLTA / 2) Conjurador.som(p, b, SoundEvents.TRIDENT_RETURN, 1.4f, 1.2f);
			return t >= VOLTA;
		});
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

	/** Oito Fases: da nova à cheia, cada lua sai do arco nas costas e persegue um alvo. */
	private static void fases(ServerPlayer p, float poder) {
		Vec3 olho = p.getEyePosition(), olhar = p.getLookAngle();
		List<LivingEntity> lista = Conjurador.alvos(p, p.getBoundingBox().inflate(34));
		lista.removeIf(e -> e.getBoundingBox().getCenter().subtract(olho).normalize().dot(olhar) < 0.2 || !p.hasLineOfSight(e));
		lista.sort(Comparator.comparingDouble(p::distanceToSqr));
		Vec3 mira = Conjurador.mira(p, 34);
		ocupar(p, 30);
		Conjurador.som(p, p.position(), SoundEvents.BEACON_POWER_SELECT, 0.9f, 1.5f);
		for (int i = 0; i < 8; i++) {
			LivingEntity alvo = lista.isEmpty() ? null : lista.get(i % lista.size());
			Vec3 ate = alvo == null ? mira.add(Math.sin(i * 2.1) * 1.2, Math.cos(i * 1.7) * 0.8, 0) : alvo.getBoundingBox().getCenter();
			int espera = 12 + i * 3, viagem = Math.max(6, (int) (olho.distanceTo(ate) / 1.8)), n = i;
			Rede.efeitoPerto(p.level(), p.position(), 96, new Rede.Efeito(Rede.Efeito.FASES, p.getId(), p.position(), ate, espera | viagem << 8 | i << 16));
			Conjurador.agendar(p, espera, t -> {
				if (t == 0) Conjurador.som(p, p.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 0.7f + n * 0.12f);
				if (t < viagem) return false;
				// A lua cheia, no meio da fila, é a que bate mais forte
				impacto(p, ate, 2.6, (n == 4 ? 14 : 8) * poder, 0.25, 0.2);
				Conjurador.som(p, ate, SoundEvents.GENERIC_EXPLODE.value(), 0.7f, 1.7f);
				return true;
			});
		}
	}

	/** Salto Lunar: a gravidade solta, ela passa por cima de tudo e desce com o peso da lua. */
	private static void salto(ServerPlayer p, float poder) {
		Vec3 alvo = chao(p, Conjurador.mira(p, 22)), vai = alvo.subtract(p.position()).multiply(1, 0, 1);
		double longe = Math.min(18, vai.length());
		Vec3 dir = vai.lengthSqr() < 0.01 ? Jujutsu.frente(p) : vai.normalize();
		Conjurador.sessao(p).quedaSegura = true;
		ocupar(p, 22);
		Rede.efeito(p, Rede.Efeito.SALTO_LUNAR, p.position(), dir, 0);
		Conjurador.som(p, p.position(), SoundEvents.BREEZE_JUMP, 1.4f, 0.8f);
		double[] andou = {0};
		Conjurador.agendar(p, 0, t -> {
			if (!Conjurador.feiticeiro(p)) return true;
			// Subida em arco e uma queda reta; a velocidade é refeita a cada tick para o ar não segurar
			double passo = t < 14 ? longe / 14 : 0;
			andou[0] += passo;
			if (t < 14) Jujutsu.lancar(p, dir.scale(passo).add(0, 0.95 - t * 0.075, 0));
			else Jujutsu.lancar(p, new Vec3(0, -1.9, 0));
			p.resetFallDistance();
			if (t < 15 || !p.onGround() && t < 40) return false;
			Vec3 c = p.position();
			double raio = 4.6 + 2 * Anexos.dados(p).progresso();
			Rede.efeito(p, Rede.Efeito.SALTO_LUNAR, c, new Vec3(raio, 0, 0), 1);
			impacto(p, c, raio, 20 * poder, 0.6, 0.75);
			Jujutsu.quebrar(p, c.add(dir.scale(1.4)), 1.8, 8);
			Conjurador.som(p, c, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.7f, 0.8f);
			Conjurador.som(p, c, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.2f, 0.9f);
			return true;
		});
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
