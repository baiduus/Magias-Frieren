package br.magias.frieren;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Magias de mana com tempo próprio: o Zoltraak carregado, o feixe contínuo, as estrelas que perseguem e o gelo que cresce. */
public final class Arcano {
	/** Torrente: toque curto dura isto, e segurando ela vai até o limite. */
	static final int TORRENTE_MINIMO = 14, TORRENTE_LIMITE = 110;
	public static final int ALCANCE_TORRENTE = 40;
	/** Quanto o feixe contínuo vira por tick na direção da mira. O cliente usa a mesma conta. */
	public static final double GIRO_TORRENTE = 0.24;
	/** Ticks para o gelo chegar a cada fase no alvo e quanto ele fica preso. */
	public static final int GELO_MEIO = 14, GELO_CHEIO = 30, GELO_PRESO = 60;
	public static final double GEADA_ALCANCE = 17, GEADA_PASSO = 1.15, GEADA_ABERTURA = 0.42;
	private static int serie;
	/** Criaturas que já estão cristalizando: duas geadas não somam. */
	private static final Map<Entity, Long> GELADOS = new java.util.WeakHashMap<>();

	private Arcano() {
	}

	// ------------------------------------------------------------------ segurar com mana

	private static boolean segura(ServerPlayer p, int t, int limite, float gasto) {
		if (!Conjurador.sessao(p).segurando || t >= limite || Itens.cajadoNaMao(p) == null || Anexos.tem(p, Anexos.ESCUDO)) return false;
		return gastar(p, gasto);
	}

	private static boolean gastar(ServerPlayer p, float valor) {
		if (p.isCreative()) return true;
		DadosMago d = Anexos.dados(p);
		if (d.mana() < valor) {
			Conjurador.semReserva(p, false);
			return false;
		}
		Anexos.salvar(p, d.comMana(d.mana() - valor));
		return true;
	}

	/** Toque: o feixe de sempre. Segurando, a mana se junta na ponta do cajado e o feixe sai mais largo e mais forte. */
	static void zoltraak(ServerPlayer p, float poder) {
		if (!Conjurador.sessao(p).segurando) {
			Conjurador.zoltraak(p, Conjurador.ponta(p), Conjurador.mira(p, 56), 9 * poder, 1);
			return;
		}
		Jujutsu.comecarCarga(p, Magia.ZOLTRAAK);
		Conjurador.agendar(p, 0, t -> {
			if (segura(p, t, Magia.ZOLTRAAK.limiteSegurar(), 0.45f)) {
				Jujutsu.manterCarga(p, Magia.ZOLTRAAK, t);
				if (t % 10 == 0) Conjurador.som(p, p.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 0.7f + Math.min(t, 60) * 0.018f);
				return false;
			}
			int v = Magia.ZOLTRAAK.variante(t);
			Jujutsu.acabarCarga(p, Magia.ZOLTRAAK, v);
			Rede.transmitir(p, new Rede.Animar(p.getId(), "zoltraak_solta"));
			Conjurador.zoltraak(p, Conjurador.ponta(p), Conjurador.mira(p, 56), (v == 2 ? 30 : v == 1 ? 17 : 9) * poder, 1 + v);
			if (v > 0 && !Anexos.tem(p, Anexos.VOANDO)) {
				Vec3 d = p.getLookAngle();
				p.push(-d.x * 0.22 * v, 0.04 * v, -d.z * 0.22 * v);
				p.syncVelocity = true;
			}
			return true;
		});
	}

	// ------------------------------------------------------------------ Torrente Esmeralda

	/** Feixe mantido: dura enquanto o botão está apertado e há mana. Ele tem peso e chega atrasado onde o jogador mira. */
	static void torrente(ServerPlayer p, float poder) {
		Jujutsu.comecarCarga(p, Magia.TORRENTE);
		Conjurador.som(p, p.position(), SoundEvents.BEACON_ACTIVATE, 1.1f, 1.7f);
		Conjurador.som(p, p.position(), SoundEvents.WARDEN_SONIC_BOOM, 0.4f, 1.9f);
		Vec3[] dir = {p.getLookAngle()};
		Conjurador.agendar(p, 0, t -> {
			Conjurador.Sessao s = Conjurador.sessao(p);
			boolean vale = Itens.cajadoNaMao(p) != null && !Anexos.tem(p, Anexos.ESCUDO);
			if (!(t < TORRENTE_MINIMO ? vale : segura(p, t, TORRENTE_LIMITE, 0.5f + Anexos.dados(p).manaMaxima() * 0.0015f))) {
				Jujutsu.acabarCarga(p, Magia.TORRENTE, 0);
				Rede.transmitir(p, new Rede.Animar(p.getId(), "torrente_solta"));
				Conjurador.som(p, p.position(), SoundEvents.BEACON_DEACTIVATE, 0.9f, 1.8f);
				return true;
			}
			s.ocupadoAte = s.relogio + 4;
			dir[0] = virar(dir[0], p.getLookAngle());
			Vec3 de = Conjurador.ponta(p), fim = Conjurador.bloqueio(p, de, de.add(dir[0].scale(alcance(t))));
			if (t % 4 == 2) {
				// Quanto mais tempo no alvo, mais quente
				float dano = (2.4f + Math.min(t, 70) * 0.035f) * poder;
				for (LivingEntity e : Conjurador.noCaminho(p, de, fim, 0.55)) {
					if (Conjurador.ferir(p, e, dano)) e.push(dir[0].x * 0.1, 0.01, dir[0].z * 0.1);
				}
			}
			if (t % 8 == 6) Jujutsu.quebrar(p, fim.add(dir[0].scale(0.4)), 0.8, 2);
			if (t % 7 == 0) {
				Conjurador.som(p, de, SoundEvents.CONDUIT_AMBIENT_SHORT, 1.3f, 1.5f);
				Conjurador.som(p, fim, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.9f, 1.2f);
			}
			// Andar é possível, mas pesado
			if (t % 5 == 0) p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 8, 1, false, false));
			return false;
		});
	}

	public static Vec3 virar(Vec3 atual, Vec3 olhar) {
		Vec3 d = atual.add(olhar.subtract(atual).scale(GIRO_TORRENTE));
		return d.lengthSqr() < 1.0e-4 ? olhar : d.normalize();
	}

	public static double alcance(float t) {
		return Math.min(ALCANCE_TORRENTE, 3 + t * 6);
	}

	// ------------------------------------------------------------------ Estrelas Caçadoras

	public static int quantasEstrelas(float progresso) {
		return 5 + Math.round(3 * progresso);
	}

	/** Lugar da estrela i de n: um arco torto acima e atrás da cabeça, como uma constelação. O cliente usa a mesma conta. */
	public static Vec3 estrela(Vec3 pes, float yaw, int i, int n) {
		double a = Math.toRadians(-82 + 164.0 * (i + 0.5) / n), r = i % 2 == 0 ? 1.95 : 1.45, y = Math.toRadians(yaw);
		Vec3 direita = new Vec3(-Math.cos(y), 0, -Math.sin(y)), frente = new Vec3(-Math.sin(y), 0, Math.cos(y));
		return pes.add(direita.scale(Math.sin(a) * r * 1.15)).add(frente.scale(-0.55)).add(0, 1.55 + Math.cos(a) * r, 0);
	}

	/** Ponto do voo: sai abrindo para o lado, só depois começa a caçar, e chega acelerando. "b" pode se mexer durante o voo. */
	public static Vec3 voo(Vec3 a, Vec3 b, int i, double f) {
		f = Math.clamp(f, 0, 1);
		double longe = a.distanceTo(b), g = i * 2.39996 + 0.6, e = Math.pow(f, 1.45), r = 1 - e;
		Vec3 d = longe < 0.01 ? new Vec3(0, 0, 1) : b.subtract(a).scale(1 / longe), l = new Vec3(-d.z, 0, d.x);
		Vec3 c = a.add(d.scale(longe * 0.3)).add(l.scale(Math.cos(g) * (2 + longe * 0.22))).add(0, 0.8 + Math.abs(Math.sin(g)) * (1 + longe * 0.08), 0);
		return a.scale(r * r).add(c.scale(2 * e * r)).add(b.scale(e * e));
	}

	static void estrelas(ServerPlayer p, float poder) {
		int n = quantasEstrelas(Anexos.dados(p).progresso());
		Vec3 olho = p.getEyePosition(), olhar = p.getLookAngle();
		List<LivingEntity> alvos = new ArrayList<>(Conjurador.alvos(p, p.getBoundingBox().inflate(34)));
		alvos.removeIf(e -> {
			Vec3 d = e.getBoundingBox().getCenter().subtract(olho);
			return d.length() > 34 || d.normalize().dot(olhar) < 0.5 || !p.hasLineOfSight(e);
		});
		// Primeiro quem está mais perto da mira
		alvos.sort(Comparator.comparingDouble(e -> -e.getBoundingBox().getCenter().subtract(olho).normalize().dot(olhar)));
		Vec3 longe = Conjurador.mira(p, 30);
		Conjurador.agendar(p, 0, t -> {
			if (t % 2 != 0) return false;
			int i = t / 2;
			lancar(p, i, n, alvos.isEmpty() ? null : alvos.get(i % alvos.size()), longe, 5.5f * poder);
			return i >= n - 1;
		});
	}

	private static void lancar(ServerPlayer p, int i, int n, LivingEntity alvo, Vec3 mira, float dano) {
		Vec3 a = estrela(p.position(), p.getYRot(), i, n), b0 = alvo == null ? mira.add(Math.sin(i * 2.4) * 1.3, 0, Math.cos(i * 2.4) * 1.3) : alvo.getBoundingBox().getCenter();
		int dura = (int) Math.clamp(7 + a.distanceTo(b0) / 1.7, 8, 30), id = ++serie & 0xFFFF;
		Rede.transmitir(p, new Rede.Efeito(Rede.Efeito.ESTRELA, alvo == null ? -1 : alvo.getId(), a, b0, dura | i << 8 | id << 12));
		Conjurador.som(p, a, SoundEvents.AMETHYST_BLOCK_CHIME, 1.1f, 1.3f + i * 0.08f);
		Conjurador.som(p, a, SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.35f, 1.9f);
		Vec3[] onde = {a, b0};
		Conjurador.agendar(p, 1, t -> {
			if (alvo != null && alvo.isAlive() && alvo.level() == p.level()) onde[1] = alvo.getBoundingBox().getCenter();
			double f = (t + 1) / (double) dura;
			Vec3 q = voo(a, onde[1], i, f), para = Conjurador.bloqueio(p, onde[0], q);
			boolean parede = para.distanceToSqr(q) > 1.0e-4;
			onde[0] = q;
			if (!parede && f < 1) return false;
			if (!parede && alvo != null && alvo.isAlive() && Conjurador.ferir(p, alvo, dano)) alvo.push(0, 0.06, 0);
			// Sem alvo marcado, ou parada no caminho, ainda queima quem está colado
			if (parede || alvo == null) for (LivingEntity e : Conjurador.alvos(p, new AABB(para, para).inflate(1.1))) Conjurador.ferir(p, e, dano * 0.7f);
			Rede.transmitir(p, new Rede.Efeito(Rede.Efeito.ESTRELA_BATE, p.getId(), para, para, id));
			Conjurador.som(p, para, Conjurador.ESTILHACO, 0.9f, 1.5f);
			Conjurador.som(p, para, SoundEvents.FIREWORK_ROCKET_TWINKLE, 0.4f, 1.6f);
			return true;
		});
	}

	// ------------------------------------------------------------------ Geada Crescente

	/** Uma frente de gelo corre pelo chão num leque. Quem ela toca cristaliza dos pés à cabeça. */
	static void geada(ServerPlayer p, float poder) {
		Vec3 o = p.position(), d = new Vec3(-Math.sin(Math.toRadians(p.getYRot())), 0, Math.cos(Math.toRadians(p.getYRot())));
		Rede.efeitoPerto(p.level(), o, 96, new Rede.Efeito(Rede.Efeito.GEADA, p.getId(), o, d, 0));
		Conjurador.som(p, o, SoundEvents.PLAYER_HURT_FREEZE, 1.2f, 0.6f);
		Conjurador.som(p, o, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.5f, 0.6f);
		List<LivingEntity> tocados = new ArrayList<>();
		Conjurador.agendar(p, 0, t -> {
			double frente = 1 + t * GEADA_PASSO;
			for (LivingEntity e : Conjurador.alvos(p, new AABB(o, o).inflate(GEADA_ALCANCE, 3, GEADA_ALCANCE))) {
				if (tocados.contains(e)) continue;
				Vec3 r = new Vec3(e.getX() - o.x, 0, e.getZ() - o.z);
				double l = r.length();
				if (l > frente || l > GEADA_ALCANCE || l > 1.5 && r.scale(1 / l).dot(d) < Math.cos(GEADA_ABERTURA + 0.5 / l)) continue;
				tocados.add(e);
				Conjurador.ferir(p, e, 3 * poder);
				cristalizar(p, e, poder);
			}
			if (t % 3 == 0) Conjurador.som(p, o.add(d.scale(frente)), Conjurador.ESTILHACO, 0.8f, 0.6f);
			return frente >= GEADA_ALCANCE;
		});
	}

	/** Lento, depois quase parado, depois preso. Um golpe no alvo preso estilhaça o gelo e dói muito mais. */
	private static void cristalizar(ServerPlayer p, LivingEntity e, float poder) {
		ServerLevel nivel = p.level();
		long agora = nivel.getGameTime();
		if (!e.isAlive() || GELADOS.getOrDefault(e, 0L) > agora) return;
		// Criaturas enormes resistem: o gelo só as deixa lentas
		boolean prende = e.getMaxHealth() <= 150;
		int fim = GELO_CHEIO + (prende ? GELO_PRESO : 20);
		GELADOS.put(e, agora + fim);
		Rede.efeitoPerto(nivel, e.position(), 96, new Rede.Efeito(Rede.Efeito.CRISTAL, e.getId(), e.position(), new Vec3(e.getBbWidth(), e.getBbHeight(), 0), fim));
		float[] vida = {e.getHealth()};
		Vec3[] preso = {null};
		Conjurador.agendar(p, 1, t -> {
			if (!e.isAlive() || e.level() != nivel) {
				quebrarGelo(p, e);
				return true;
			}
			boolean cheio = t >= GELO_CHEIO;
			if (t % 5 == 0) e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 8, cheio && prende ? 9 : t >= GELO_MEIO ? 4 : 1, false, false), p);
			if (t == GELO_MEIO || t == GELO_CHEIO) Conjurador.som(p, e.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, cheio ? 0.5f : 0.8f);
			if (cheio && prende) {
				if (preso[0] == null) {
					preso[0] = e.position();
					vida[0] = e.getHealth();
				}
				Vec3 v = e.getDeltaMovement();
				e.setDeltaMovement(0, Math.min(0, v.y), 0);
				if (e instanceof net.minecraft.world.entity.Mob m) m.getNavigation().stop();
				if (e.getHealth() < vida[0] - 0.5f) {
					quebrarGelo(p, e);
					Conjurador.ferir(p, e, 13 * poder);
					return true;
				}
			}
			if (t < fim) return false;
			quebrarGelo(p, e);
			if (prende) Conjurador.ferir(p, e, 5 * poder);
			return true;
		});
	}

	private static void quebrarGelo(ServerPlayer p, LivingEntity e) {
		GELADOS.remove(e);
		e.removeEffect(MobEffects.SLOWNESS);
		Rede.efeitoPerto(p.level(), e.position(), 96, new Rede.Efeito(Rede.Efeito.CRISTAL_QUEBRA, e.getId(), e.getBoundingBox().getCenter(), new Vec3(e.getBbWidth(), e.getBbHeight(), 0), 0));
		Conjurador.som(p, e.position(), Conjurador.ESTILHACO, 1.6f, 0.6f);
		Conjurador.som(p, e.position(), SoundEvents.PLAYER_HURT_FREEZE, 0.8f, 1.2f);
	}
}
