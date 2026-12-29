package br.magias.frieren;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Criatura feita de sombra. Segue e protege quem a invocou, e some depois de um tempo. */
public class Shikigami extends PathfinderMob {
	public enum Tipo { LOBO, AVE, COLOSSO }

	private static final EntityDataAccessor<Integer> VARIANTE = SynchedEntityData.defineId(Shikigami.class, EntityDataSerializers.INT);
	private static final byte ATACOU = 70;

	public final Tipo tipo;
	/** Só no cliente: tempo da animação de ataque. */
	public int ataque;
	public int ataqueAntes;
	private ServerPlayer dono;
	private int tempo = 700;
	private final Map<String, Integer> adaptacao = new HashMap<>();

	public Shikigami(EntityType<? extends Shikigami> tipoEntidade, Level nivel, Tipo tipo) {
		super(tipoEntidade, nivel);
		this.tipo = tipo;
		if (tipo == Tipo.AVE) {
			moveControl = new FlyingMoveControl<>(this, 20, true);
			setNoGravity(true);
		}
	}

	public static AttributeSupplier.Builder atributos(Tipo t) {
		return switch (t) {
			case LOBO -> createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.36).add(Attributes.ATTACK_DAMAGE, 7).add(Attributes.FOLLOW_RANGE, 32);
			case AVE -> createMobAttributes().add(Attributes.MAX_HEALTH, 36).add(Attributes.MOVEMENT_SPEED, 0.4).add(Attributes.FLYING_SPEED, 0.75).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.FOLLOW_RANGE, 32);
			case COLOSSO -> createMobAttributes().add(Attributes.MAX_HEALTH, 220).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.ATTACK_DAMAGE, 20).add(Attributes.ATTACK_KNOCKBACK, 1.6)
					.add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.STEP_HEIGHT, 1.2);
		};
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.25, true));
	}

	@Override
	protected PathNavigation createNavigation(Level nivel) {
		// Chamado pelo construtor da classe mãe, antes de "tipo" existir
		return getType() == Criaturas.AVE ? new FlyingPathNavigation(this, nivel) : super.createNavigation(nivel);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder b) {
		super.defineSynchedData(b);
		b.define(VARIANTE, 0);
	}

	public int variante() {
		return entityData.get(VARIANTE);
	}

	public ServerPlayer dono() {
		return dono;
	}

	public void preparar(ServerPlayer novoDono, int variante, int duracao) {
		dono = novoDono;
		tempo = duracao;
		entityData.set(VARIANTE, variante);
	}

	@Override
	public boolean canAttack(LivingEntity alvo) {
		if (alvo == dono || alvo instanceof Shikigami s && s.dono == dono) return false;
		if (alvo instanceof Player p && dono != null && !dono.canHarmPlayer(p)) return false;
		return super.canAttack(alvo);
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			ataqueAntes = ataque;
			if (ataque > 0) ataque--;
			return;
		}
		if (dono == null || !dono.isAlive() || dono.isRemoved() || dono.level() != level() || --tempo <= 0) {
			recolher();
			return;
		}
		if (tickCount % 8 == 0) escolherAlvo();
		double longe = distanceToSqr(dono);
		if (longe > 40 * 40) {
			snapTo(dono.getX(), dono.getY() + (tipo == Tipo.AVE ? 3 : 0), dono.getZ());
			getNavigation().stop();
		} else if (getTarget() == null && tickCount % 10 == 0) {
			if (tipo == Tipo.AVE) {
				Vec3 v = dono.position().add(0, 3.4, 0).add(Math.cos(tickCount * 0.06) * 3, 0, Math.sin(tickCount * 0.06) * 3);
				getNavigation().moveTo(v.x, v.y, v.z, 1);
			} else if (longe > 16) {
				getNavigation().moveTo(dono, 1.25);
			} else {
				getNavigation().stop();
			}
		}
	}

	private void escolherAlvo() {
		LivingEntity atual = getTarget();
		if (atual != null && atual.isAlive() && canAttack(atual) && atual.distanceToSqr(dono) < 900) return;
		LivingEntity novo = dono.getLastHurtMob();
		if (novo == null || !novo.isAlive() || !canAttack(novo) || novo.distanceToSqr(dono) > 900) novo = dono.getLastHurtByMob();
		if (novo == null || !novo.isAlive() || !canAttack(novo) || novo.distanceToSqr(dono) > 900) {
			novo = level().getEntities(this, dono.getBoundingBox().inflate(14), e -> e instanceof Enemy && e instanceof LivingEntity l && l.isAlive() && canAttack(l)).stream()
					.map(e -> (LivingEntity) e).min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
		}
		setTarget(novo);
	}

	@Override
	public boolean doHurtTarget(ServerLevel nivel, Entity alvo) {
		nivel.broadcastEntityEvent(this, ATACOU);
		boolean ok = super.doHurtTarget(nivel, alvo);
		if (!ok || dono == null) return ok;
		if (alvo instanceof LivingEntity l) l.setLastHurtByPlayer(dono, 100);
		if (tipo == Tipo.AVE) {
			Rede.efeito(dono, Rede.Efeito.RAIO, position().add(0, 1, 0), alvo.getBoundingBox().getCenter(), 0);
			nivel.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.35f, 1.9f);
		} else if (tipo == Tipo.COLOSSO) {
			Vec3 c = alvo.position();
			Rede.efeito(dono, Rede.Efeito.SOCO, c.add(0, 1, 0), c, 2);
			nivel.playSound(null, c.x, c.y, c.z, SoundEvents.MACE_SMASH_GROUND, SoundSource.PLAYERS, 0.9f, 0.7f);
			for (LivingEntity perto : Conjurador.alvos(dono, alvo.getBoundingBox().inflate(2.5))) {
				if (perto != alvo && canAttack(perto)) perto.hurtServer(nivel, damageSources().mobAttack(this), 8);
			}
		}
		return ok;
	}

	/** O colosso se adapta: cada golpe repetido do mesmo tipo machuca menos. */
	@Override
	public boolean hurtServer(ServerLevel nivel, DamageSource fonte, float dano) {
		if (dono != null && fonte.getEntity() == dono) return false;
		if (tipo == Tipo.COLOSSO) {
			String chave = fonte.getMsgId();
			int vezes = adaptacao.merge(chave, 1, Integer::sum);
			if (vezes == 4) nivel.playSound(null, getX(), getY(), getZ(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.2f, 0.7f);
			dano *= Math.max(0.1f, 1 - (vezes - 1) * 0.2f);
		}
		return super.hurtServer(nivel, fonte, dano);
	}

	public void recolher() {
		if (level() instanceof ServerLevel && dono != null) Rede.efeito(dono, Rede.Efeito.SOMBRA, position(), position(), tipo == Tipo.COLOSSO ? 3 : 1);
		discard();
	}

	@Override
	public void handleEntityEvent(byte id) {
		if (id == ATACOU) ataque = ataqueAntes = 10;
		else super.handleEntityEvent(id);
	}

	@Override
	public boolean causeFallDamage(double altura, float fator, DamageSource fonte) {
		return false;
	}

	@Override
	public boolean removeWhenFarAway(double d) {
		return false;
	}
}
