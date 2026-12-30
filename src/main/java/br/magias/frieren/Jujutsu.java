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
import net.minecraft.world.entity.item.FallingBlockEntity;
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
		return tipo == Magia.SANTUARIO ? 24 : tipo == Magia.PLENILUNIO ? 20 : 16;
	}

	static boolean dominioAberto(ServerPlayer p) {
		return DOMINIOS.stream().anyMatch(d -> d.dono == p);
	}

	/** Fecha o domínio do jogador no próximo tick. */
	static void fechar(ServerPlayer p) {
		for (Dominio d : DOMINIOS) if (d.dono == p) d.idade = 100000;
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
			case ENXURRADA -> enxurrada(p, poder);
			case GRADE -> grade(p, poder);
			case TEIA -> teia(p, poder);
			case MUNDO -> mundo(p, poder);
			case LOBOS -> lobos(p);
			case AVE -> invocar(p, Criaturas.AVE, 0, 900, new Vec3(0, 2.5, 0));
			case COLOSSO -> invocar(p, Criaturas.COLOSSO, 0, 900, frente(p).scale(3));
			case MERGULHO -> mergulho(p);
			case PUNHO -> punho(p, poder);
			case INVESTIDA -> investida(p, poder);
			case RAJADA -> rajada(p, poder);
			case TELEPORTE -> teleporte(p);
			case ATRACAO -> atracao(p, poder);
			case ORBITAL -> orbital(p, poder);
			case PRESSAO -> pressao(p, poder);
			case RELANCE -> relance(p, poder);
			case CHUTE -> chute(p, poder);
			case PERFURANTE -> sangue(p, poder);
			case ALMA -> alma(p, poder);
			case SEQUENCIA -> sequencia(p, poder);
			default -> Mares.soltar(p, m, poder);
		}
	}

	static Vec3 frente(ServerPlayer p) {
		double y = Math.toRadians(p.getYRot());
		return new Vec3(-Math.sin(y), 0, Math.cos(y));
	}

	static void lancar(net.minecraft.world.entity.Entity e, Vec3 v) {
		e.setDeltaMovement(v);
		e.syncVelocity = true;
	}

	// ------------------------------------------------------------------ Ilimitado

	/** Gasto por tick enquanto a técnica está sendo segurada. Devolve false quando a energia acaba. */
	private static boolean gastar(ServerPlayer p, float valor) {
		if (p.isCreative()) return true;
		DadosMago d = Anexos.dados(p);
		if (d.energia() < valor) return false;
		Anexos.salvar(p, d.comReserva(true, d.energia() - valor));
		return true;
	}

	private static boolean segurando(ServerPlayer p, Magia m, int t) {
		return Conjurador.sessao(p).segurando && t < m.limiteSegurar() && Conjurador.feiticeiro(p) && gastar(p, m == Magia.AZUL ? 0.45f : 0.3f);
	}

	private static void comecarCarga(ServerPlayer p, Magia m) {
		Conjurador.sessao(p).carga = m;
		Rede.efeito(p, Rede.Efeito.SEGURAR, p.position(), p.position(), m.ordinal());
		Rede.transmitir(p, new Rede.Animar(p.getId(), m.id + "_segurar"));
	}

	/** Mantém o jogador ocupado enquanto segura e avisa quando uma variante fica pronta. */
	private static void manterCarga(ServerPlayer p, Magia m, int t) {
		Conjurador.Sessao s = Conjurador.sessao(p);
		s.ocupadoAte = s.relogio + 4;
		s.recargas[m.ordinal()] = s.relogio + m.recarga;
		for (int n = 1; n <= 2; n++) if (t == m.nivelSegurar(n)) {
			p.sendOverlayMessage(Component.translatable("magia.magiasfrieren." + m.id + "." + n).withColor(m.cor));
			Conjurador.som(p, p.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.4f, n == 1 ? 0.9f : 0.6f);
			Conjurador.som(p, p.position(), SoundEvents.WARDEN_SONIC_CHARGE, 0.5f, n == 1 ? 1.6f : 1.2f);
		}
	}

	private static void acabarCarga(ServerPlayer p, Magia m, int variante) {
		Conjurador.Sessao s = Conjurador.sessao(p);
		s.carga = null;
		s.recargas[m.ordinal()] = s.relogio + m.recarga;
		s.ocupadoAte = s.relogio + 6;
		net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new Rede.Recarga(m.ordinal(), m.recarga));
		Rede.efeito(p, Rede.Efeito.SEGURAR_FIM, p.position(), p.position(), variante);
	}

	/** Interrompe o que estiver sendo segurado, por morte ou troca de técnica. */
	static void pararCarga(ServerPlayer p) {
		Conjurador.Sessao s = Conjurador.sessao(p);
		s.segurando = false;
		if (s.carga == null) return;
		acabarCarga(p, s.carga, 0);
		Rede.transmitir(p, new Rede.Animar(p.getId(), ""));
	}

	/**
	 * Azul. Toque: um ponto de atração parado. Segurando: ele cresce e segue a mira.
	 * Variante 1, Azul Guiado: o colapso é maior. Variante 2, Azul Máximo: ao soltar, ele atravessa o campo arrastando tudo.
	 */
	private static void azul(ServerPlayer p, float poder) {
		Vec3 olho = p.getEyePosition();
		Vec3 mira = Conjurador.mira(p, 16);
		Vec3[] c = {mira.subtract(p.getLookAngle().scale(Math.min(0.8, olho.distanceTo(mira) * 0.3)))};
		Rede.efeito(p, Rede.Efeito.AZUL, c[0], c[0], 50);
		Conjurador.som(p, c[0], SoundEvents.CONDUIT_ACTIVATE, 1.6f, 0.6f);
		Conjurador.som(p, c[0], SoundEvents.PORTAL_TRIGGER, 0.35f, 1.8f);
		int[] solto = {-1, 0}; // tick em que soltou e a variante
		boolean[] carga = {false};
		Vec3[] rumo = {Vec3.ZERO};
		Conjurador.agendar(p, 0, t -> {
			boolean segura = solto[0] < 0 && segurando(p, Magia.AZUL, t);
			if (solto[0] < 0 && segura) {
				if (t == 6) {
					carga[0] = true;
					comecarCarga(p, Magia.AZUL);
				}
				if (t >= 6) {
					manterCarga(p, Magia.AZUL, t);
					Vec3 alvo = Conjurador.mira(p, 18);
					alvo = alvo.subtract(p.getLookAngle().scale(Math.min(1.4, p.getEyePosition().distanceTo(alvo) * 0.3)));
					Vec3 vai = alvo.subtract(c[0]);
					double passo = Math.min(0.75, vai.length() * 0.16);
					if (vai.lengthSqr() > 1.0e-4) c[0] = c[0].add(vai.normalize().scale(passo));
				}
			} else if (solto[0] < 0) {
				solto[0] = t;
				solto[1] = carga[0] ? Magia.AZUL.variante(t) : 0;
				if (carga[0]) {
					acabarCarga(p, Magia.AZUL, solto[1]);
					Rede.transmitir(p, new Rede.Animar(p.getId(), solto[1] == 2 ? "vermelho_disparo" : "azul_fecha"));
				}
				rumo[0] = p.getLookAngle();
				if (solto[1] == 2) Conjurador.som(p, c[0], SoundEvents.WARDEN_SONIC_BOOM, 1.4f, 0.7f);
			}
			int v = solto[0] < 0 ? Magia.AZUL.variante(t) : solto[1];
			double forca = v == 2 ? 1.7 : v == 1 ? 1.3 : 1;
			int fora = solto[0] < 0 ? 0 : t - solto[0];
			boolean voando = v == 2 && solto[0] >= 0;
			if (voando) c[0] = c[0].add(rumo[0].scale(1.15));
			if (carga[0] || voando) if (t % 2 == 0 || voando) Rede.efeito(p, Rede.Efeito.AZUL_MOVE, c[0], new Vec3(forca, 0, 0), t);
			double alcance = 10 * (0.75 + forca * 0.25) + (v == 2 ? 2 : 0);
			for (LivingEntity e : Conjurador.alvos(p, new AABB(c[0], c[0]).inflate(alcance))) {
				Vec3 rel = c[0].subtract(e.getBoundingBox().getCenter());
				double d = rel.length();
				if (d > alcance) continue;
				double puxa = Math.min(d * 0.32, (0.35 + 1.1 * (1 - d / alcance)) * (voando ? 1.7 : forca));
				lancar(e, d < 0.6 ? rel.scale(0.4) : rel.scale(puxa / d));
				e.resetFallDistance();
				if (t % 10 == 5 && d < 3 * forca) Conjurador.ferir(p, e, (float) (3.5 * poder * forca));
			}
			if (v == 2 && t % 3 == 0) quebrar(p, c[0], 2.6, 12);
			if (t % 12 == 0) Conjurador.som(p, c[0], SoundEvents.CONDUIT_ATTACK_TARGET, 0.9f, v == 2 ? 0.5f : 0.7f);
			// O toque simples dura o mesmo de antes; quem segurou fecha logo depois de soltar
			boolean fim = solto[0] >= 0 && (voando ? fora >= 20 : carga[0] ? fora >= 5 && t >= 48 : t >= 48);
			if (!fim) return false;
			double raio = v == 2 ? 7.5 : v == 1 ? 5 : 3.5;
			for (LivingEntity e : Conjurador.alvos(p, new AABB(c[0], c[0]).inflate(raio))) Conjurador.ferir(p, e, (v == 2 ? 34 : v == 1 ? 18 : 9) * poder);
			Rede.efeito(p, Rede.Efeito.AZUL_FIM, c[0], c[0], 0);
			Rede.efeito(p, Rede.Efeito.EXPLOSAO, c[0], new Vec3(raio * 0.92, 0, 0), 0x3FA0FF);
			if (v == 2) quebrar(p, c[0], 4, 25);
			Conjurador.som(p, c[0], SoundEvents.WARDEN_SONIC_BOOM, 0.6f + v * 0.4f, 1.5f - v * 0.3f);
			return true;
		});
	}

	/**
	 * Vermelho. Toque: um disparo. Variante 1, Vermelho Perfurante: atravessa os alvos e explode em sequência.
	 * Variante 2, Vermelho Máximo: uma onda expulsa tudo em volta e a esfera leva o resto.
	 */
	private static void vermelho(ServerPlayer p, float poder) {
		if (!Conjurador.sessao(p).segurando) {
			vermelhoSimples(p, poder, 1);
			return;
		}
		comecarCarga(p, Magia.VERMELHO);
		Conjurador.agendar(p, 0, t -> {
			if (segurando(p, Magia.VERMELHO, t)) {
				manterCarga(p, Magia.VERMELHO, t);
				if (t % 16 == 0) Conjurador.som(p, p.position(), SoundEvents.CONDUIT_AMBIENT_SHORT, 1.2f, 1.2f + t * 0.006f);
				return false;
			}
			int v = Magia.VERMELHO.variante(t);
			acabarCarga(p, Magia.VERMELHO, v);
			Rede.transmitir(p, new Rede.Animar(p.getId(), "vermelho_disparo"));
			if (v == 0) vermelhoSimples(p, poder, 1);
			else if (v == 1) perfurante(p, poder);
			else {
				Vec3 c = p.position().add(0, 1, 0);
				Rede.efeito(p, Rede.Efeito.VERMELHO_ONDA, c, new Vec3(9, 0, 0), 0);
				Conjurador.som(p, c, SoundEvents.GENERIC_EXPLODE.value(), 2f, 0.6f);
				for (LivingEntity e : Conjurador.alvos(p, new AABB(c, c).inflate(9))) {
					Vec3 rel = e.getBoundingBox().getCenter().subtract(c);
					if (rel.length() > 9) continue;
					Conjurador.ferir(p, e, 12 * poder);
					lancar(e, (rel.lengthSqr() < 0.01 ? p.getLookAngle() : rel.normalize()).scale(2.6).add(0, 0.5, 0));
				}
				vermelhoSimples(p, poder * 2.1f, 1.8);
			}
			return true;
		});
	}

	private static void vermelhoSimples(ServerPlayer p, float poder, double tamanho) {
		Vec3 de = Conjurador.ponta(p);
		Vec3 ate = Conjurador.mira(p, 44);
		int viagem = Math.max(1, (int) (de.distanceTo(ate) / 3.2));
		Rede.efeito(p, Rede.Efeito.VERMELHO, de, ate, viagem | (int) (tamanho * 10) << 8);
		Conjurador.som(p, de, SoundEvents.BLAZE_SHOOT.value(), 1f, tamanho > 1 ? 1.1f : 1.7f);
		Conjurador.agendar(p, viagem, t -> {
			estouroVermelho(p, ate, 5.5 * tamanho, 18 * poder);
			quebrar(p, ate, 2.4 * tamanho, 12);
			return true;
		});
	}

	private static void estouroVermelho(ServerPlayer p, Vec3 c, double raio, float dano) {
		Rede.efeito(p, Rede.Efeito.EXPLOSAO, c, new Vec3(raio, 0, 0), 0xFF3030);
		Conjurador.som(p, c, SoundEvents.GENERIC_EXPLODE.value(), 1.4f, raio > 6 ? 0.8f : 1.1f);
		for (LivingEntity e : Conjurador.alvos(p, new AABB(c, c).inflate(raio))) {
			Vec3 rel = e.getBoundingBox().getCenter().subtract(c);
			double d = rel.length();
			if (d > raio) continue;
			Conjurador.ferir(p, e, (float) (dano * (1 - 0.44 * d / raio)));
			Vec3 fora = d < 0.3 ? p.getLookAngle() : rel.scale(1 / d).add(p.getLookAngle().scale(0.8)).normalize();
			lancar(e, fora.scale(2.4 - d / raio).add(0, 0.45, 0));
		}
	}

	private static void perfurante(ServerPlayer p, float poder) {
		Vec3 de = Conjurador.ponta(p);
		Vec3 dir = p.getLookAngle();
		Vec3 ate = Conjurador.bloqueio(p, de, de.add(dir.scale(44)));
		double longe = de.distanceTo(ate);
		int viagem = Math.max(1, (int) (longe / 5));
		Rede.efeito(p, Rede.Efeito.VERMELHO, de, ate, viagem | 13 << 8);
		Conjurador.som(p, de, SoundEvents.BLAZE_SHOOT.value(), 1.3f, 1.3f);
		for (LivingEntity e : Conjurador.noCaminho(p, de, ate, 0.8)) Conjurador.ferir(p, e, 14 * poder);
		int n = Math.max(1, (int) Math.round(longe / 8));
		Conjurador.agendar(p, 1, t -> {
			if (t % 2 != 0) return false;
			int i = t / 2 + 1;
			estouroVermelho(p, de.add(dir.scale(longe * i / n)), 4, 13 * poder);
			return i >= n;
		});
	}

	private static final int DETONA = 10;

	/** Raio da detonação do Roxo a 200%: de 16 a 27 blocos, conforme o nível. */
	private static double raioDoRoxo(ServerPlayer p) {
		return 16 + 11 * Anexos.dados(p).progresso();
	}

	/**
	 * Roxo. Segurando, a esfera cresce à frente do corpo e sai a 150%. Continuando, ele sobe, leva a esfera para
	 * cima da cabeça e, a 200%, ela não é disparada: explode e apaga tudo em volta dele.
	 */
	private static void roxo(ServerPlayer p, float poder) {
		if (!Conjurador.sessao(p).segurando) {
			dispararRoxo(p, poder, 0);
			return;
		}
		comecarCarga(p, Magia.ROXO);
		boolean[] noCeu = {false, false}; // subiu; já voava antes
		double[] base = {0};
		Conjurador.agendar(p, 0, t -> {
			Conjurador.Sessao s = Conjurador.sessao(p);
			if (segurando(p, Magia.ROXO, t)) {
				manterCarga(p, Magia.ROXO, t);
				if (t % 18 == 0) Conjurador.som(p, p.position(), SoundEvents.CONDUIT_AMBIENT_SHORT, 1.5f, 0.6f);
				if (t == Magia.ROXO_SOBE) {
					noCeu[0] = true;
					noCeu[1] = Anexos.tem(p, Anexos.VOANDO);
					base[0] = p.getY();
					Conjurador.voo(p, true);
					Rede.transmitir(p, new Rede.Animar(p.getId(), "roxo_ceu_segurar"));
					Conjurador.som(p, p.position(), SoundEvents.WARDEN_SONIC_CHARGE, 1.6f, 0.5f);
				}
				if (noCeu[0]) {
					s.cenaAte = s.relogio + 5;
					Anexos.marcar(p, Anexos.CENA, true);
					Anexos.marcar(p, Anexos.SUBINDO, p.getY() < base[0] + 7 && t < Magia.ROXO_SOBE + 45);
					if (t % 10 == 0) Conjurador.som(p, p.position(), SoundEvents.LIGHTNING_BOLT_IMPACT, 0.5f, 0.5f + t * 0.004f);
				}
				return false;
			}
			int v = Magia.ROXO.variante(t);
			acabarCarga(p, Magia.ROXO, v);
			Anexos.marcar(p, Anexos.SUBINDO, false);
			if (v == 2 && noCeu[0]) {
				detonarRoxo(p, poder, Magia.raioRoxo(t), noCeu[1]);
				return true;
			}
			Rede.transmitir(p, new Rede.Animar(p.getId(), "roxo_disparo"));
			dispararRoxo(p, poder, v);
			if (noCeu[0]) descer(p, 12, noCeu[1]);
			return true;
		});
	}

	/** Solta a cena e, se ele não estava voando antes, deixa descer sem se machucar. */
	private static void descer(ServerPlayer p, int espera, boolean voava) {
		Conjurador.Sessao s = Conjurador.sessao(p);
		s.cenaAte = s.relogio + espera;
		s.ocupadoAte = s.relogio + espera;
		Conjurador.agendar(p, espera + 1, t -> {
			if (!voava) Conjurador.voo(p, false);
			return true;
		});
	}

	private static void detonarRoxo(ServerPlayer p, float poder, double tamanho, boolean voava) {
		Vec3 c = p.position().add(0, 2.9 + tamanho, 0);
		double raio = raioDoRoxo(p), estrago = 0.7 + 0.2 * Anexos.dados(p).progresso();
		Rede.transmitir(p, new Rede.Animar(p.getId(), "roxo_ceu_solta"));
		Rede.efeitoPerto(p.level(), c, 160, new Rede.Efeito(Rede.Efeito.ROXO_CEU, p.getId(), c, new Vec3(raio, tamanho, 0), 0));
		Conjurador.som(p, c, SoundEvents.CONDUIT_DEACTIVATE, 3f, 0.5f);
		descer(p, 66, voava);
		Set<LivingEntity> atingidos = new HashSet<>();
		Conjurador.agendar(p, DETONA, t -> {
			if (t == 0) {
				Conjurador.som(p, c, SoundEvents.WARDEN_SONIC_BOOM, 6f, 0.4f);
				Conjurador.som(p, c, SoundEvents.GENERIC_EXPLODE.value(), 6f, 0.45f);
				Conjurador.som(p, c, SoundEvents.TRIDENT_THUNDER.value(), 5f, 0.5f);
			}
			double de = raio * t / 12.0, ate = raio * (t + 1) / 12.0;
			for (LivingEntity e : Conjurador.alvos(p, new AABB(c, c).inflate(ate))) {
				Vec3 rel = e.getBoundingBox().getCenter().subtract(c);
				if (rel.length() > ate || !atingidos.add(e)) continue;
				Conjurador.ferir(p, e, 130 * poder);
				Vec3 fora = new Vec3(rel.x, 0, rel.z);
				lancar(e, (fora.lengthSqr() < 0.01 ? p.getLookAngle() : fora.normalize()).scale(1.8).add(0, 0.6, 0));
			}
			// O estrago nos blocos para antes da borda, para não abrir um buraco do tamanho da explosão
			quebrarCasca(p, c, de * estrago, ate * estrago, 1200);
			return t >= 11;
		});
	}

	private static boolean quebravel(ServerPlayer p, ServerLevel nivel, BlockPos pos, float durezaMaxima) {
		BlockState b = nivel.getBlockState(pos);
		float dureza = b.getDestroySpeed(nivel, pos);
		return !b.isAir() && dureza >= 0 && dureza <= durezaMaxima && !b.hasBlockEntity() && nivel.mayInteract(p, pos);
	}

	/** Como quebrar(), mas só entre dois raios: divide uma explosão grande em vários ticks. */
	private static void quebrarCasca(ServerPlayer p, Vec3 c, double r0, double r1, float durezaMaxima) {
		ServerLevel nivel = p.level();
		if (!nivel.getGameRules().get(Regras.DESTRUIR_BLOCOS) || !p.mayBuild()) return;
		int r = (int) Math.ceil(r1);
		BlockPos meio = BlockPos.containing(c);
		for (BlockPos pos : BlockPos.betweenClosed(meio.offset(-r, -r, -r), meio.offset(r, r, r))) {
			double d = Vec3.atCenterOf(pos).distanceToSqr(c);
			if (d >= r0 * r0 && d < r1 * r1 && quebravel(p, nivel, pos, durezaMaxima)) nivel.setBlockAndUpdate(pos.immutable(), Blocks.AIR.defaultBlockState());
		}
	}

	private static void dispararRoxo(ServerPlayer p, float poder, int v) {
		double tamanho = v == 2 ? 2 : v == 1 ? 1.45 : 1;
		int dura = v == 2 ? 62 : v == 1 ? 52 : 44;
		float dano = (v == 2 ? 130 : v == 1 ? 90 : 60) * poder;
		Vec3 dir = p.getLookAngle();
		Vec3 de = p.getEyePosition().add(dir.scale(1.6 + tamanho)).add(0, -0.2, 0);
		Rede.efeito(p, Rede.Efeito.ROXO, de, dir.scale(tamanho), dura);
		Conjurador.som(p, de, SoundEvents.WARDEN_SONIC_BOOM, 2f, 0.55f / (float) Math.sqrt(tamanho));
		Conjurador.som(p, de, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.4f, 0.6f);
		if (!Anexos.tem(p, Anexos.VOANDO)) lancar(p, dir.scale(-0.35 * tamanho).add(0, 0.05, 0));
		Set<LivingEntity> atingidos = new HashSet<>();
		Conjurador.agendar(p, 0, t -> {
			Vec3 a = de.add(dir.scale(t * 1.6));
			Vec3 b = a.add(dir.scale(1.6));
			for (LivingEntity e : Conjurador.alvos(p, new AABB(a, b).inflate(3.4 * tamanho))) {
				if (atingidos.contains(e) || e.getBoundingBox().getCenter().distanceTo(b) > 4 * tamanho) continue;
				atingidos.add(e);
				Conjurador.ferir(p, e, dano);
				lancar(e, dir.scale(1.6).add(0, 0.3, 0));
			}
			quebrar(p, b, 3 * tamanho, 1200);
			if (t % 6 == 0) Conjurador.som(p, b, SoundEvents.LIGHTNING_BOLT_IMPACT, 1f, 0.5f);
			return t >= dura;
		});
	}

	/** Apaga blocos numa esfera que cresce com o nível, só com a regra ligada. Nunca toca em baús, blocos com dados ou bedrock. */
	static void quebrar(ServerPlayer p, Vec3 c, double raioBase, float durezaBase) {
		ServerLevel nivel = p.level();
		if (!nivel.getGameRules().get(Regras.DESTRUIR_BLOCOS) || !p.mayBuild()) return;
		DadosMago d = Anexos.dados(p);
		double raio = raioBase * d.destruicao();
		float durezaMaxima = durezaBase * (1 + 3 * d.progresso());
		int r = (int) Math.ceil(raio);
		BlockPos meio = BlockPos.containing(c);
		for (BlockPos pos : BlockPos.betweenClosed(meio.offset(-r, -r, -r), meio.offset(r, r, r))) {
			if (Vec3.atCenterOf(pos).distanceToSqr(c) > raio * raio) continue;
			if (!quebravel(p, nivel, pos, durezaMaxima)) continue;
			nivel.setBlockAndUpdate(pos.immutable(), Blocks.AIR.defaultBlockState());
		}
	}

	/** Teletransporte: dobra o espaço com o Azul. Mirando em alguém, aparece nas costas dele. */
	private static void teleporte(ServerPlayer p) {
		double alcance = 24 + 24 * Anexos.dados(p).progresso();
		LivingEntity alvo = perto(p, alcance);
		Vec3 de = p.position(), destino;
		if (alvo != null) {
			Vec3 vai = new Vec3(alvo.getX() - p.getX(), 0, alvo.getZ() - p.getZ());
			destino = alvo.position().add((vai.lengthSqr() < 1.0e-4 ? frente(p) : vai.normalize()).scale(alvo.getBbWidth() * 0.5 + 1.3));
		} else destino = Conjurador.mira(p, alcance).subtract(p.getLookAngle().scale(0.6));
		Vec3 achado = ondeCabe(p, de, destino);
		if (achado == null) return;
		Rede.efeitoPerto(p.level(), de, 96, new Rede.Efeito(Rede.Efeito.TELEPORTE, p.getId(), de, achado, 0));
		Conjurador.som(p, de, SoundEvents.PLAYER_TELEPORT, 0.9f, 1.7f);
		p.teleportTo(achado.x, achado.y, achado.z);
		if (alvo != null) p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, alvo.getEyePosition());
		p.setDeltaMovement(Vec3.ZERO);
		p.resetFallDistance();
		Conjurador.sessao(p).quedaSegura = true;
		Conjurador.som(p, achado, SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 0.7f);
	}

	/** Punho do Azul: o Azul no punho arrasta o alvo até o soco. */
	private static void atracao(ServerPlayer p, float poder) {
		LivingEntity e = perto(p, 22);
		Vec3 fim = e == null ? Conjurador.mira(p, 6) : e.getBoundingBox().getCenter();
		Conjurador.sessao(p).ocupadoAte = Conjurador.sessao(p).relogio + 18;
		Rede.efeito(p, Rede.Efeito.ATRACAO, p.position(), fim, 0);
		Conjurador.som(p, p.position(), SoundEvents.CONDUIT_ACTIVATE, 1.4f, 0.9f);
		boolean[] bateu = {false};
		Conjurador.agendar(p, 0, t -> {
			if (bateu[0] || !Conjurador.feiticeiro(p)) return true;
			Vec3 dir = p.getLookAngle(), punho = p.getEyePosition().add(0, -0.4, 0).add(dir.scale(1.6));
			if (t < 11) {
				// Quem estiver na linha vem junto
				for (LivingEntity o : Conjurador.noCaminho(p, p.getEyePosition(), p.getEyePosition().add(dir.scale(22)), 1.4)) {
					Vec3 vem = punho.subtract(o.getBoundingBox().getCenter());
					double d = vem.length();
					lancar(o, d < 0.8 ? Vec3.ZERO : vem.scale(Math.min(2.4, d * 0.45) / d));
					o.resetFallDistance();
				}
				return false;
			}
			bateu[0] = true;
			for (LivingEntity o : Conjurador.alvos(p, new AABB(punho, punho).inflate(2.6))) {
				golpe(p, o, 24 * poder, 2);
				lancar(o, dir.multiply(2.6, 0.6, 2.6).add(0, 0.4, 0));
			}
			quebrar(p, punho.add(dir.scale(2)), 2, 8);
			Conjurador.som(p, punho, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.6f, 0.8f);
			Conjurador.som(p, punho, SoundEvents.WARDEN_SONIC_BOOM, 0.7f, 1.6f);
			return true;
		});
	}

	/** Vermelho Orbital: quatro esferas giram em volta dele e cada uma faz a curva até um alvo. */
	private static void orbital(ServerPlayer p, float poder) {
		Vec3 olho = p.getEyePosition(), olhar = p.getLookAngle();
		List<LivingEntity> lista = Conjurador.alvos(p, p.getBoundingBox().inflate(32));
		lista.removeIf(e -> e.getBoundingBox().getCenter().subtract(olho).normalize().dot(olhar) < 0.25 || !p.hasLineOfSight(e));
		lista.sort(Comparator.comparingDouble(p::distanceToSqr));
		Vec3 mira = Conjurador.mira(p, 32);
		Conjurador.sessao(p).ocupadoAte = Conjurador.sessao(p).relogio + 26;
		Conjurador.som(p, p.position(), SoundEvents.BEACON_ACTIVATE, 0.8f, 1.6f);
		for (int i = 0; i < 4; i++) {
			LivingEntity alvo = lista.isEmpty() ? null : lista.get(i % lista.size());
			Vec3 ate = alvo == null ? mira : alvo.getBoundingBox().getCenter();
			int espera = 14 + i * 4, viagem = Math.max(6, (int) (olho.distanceTo(ate) / 1.9));
			Rede.efeitoPerto(p.level(), p.position(), 96, new Rede.Efeito(Rede.Efeito.ORBITAL, p.getId(), p.position(), ate, espera | viagem << 8 | i << 16));
			Conjurador.agendar(p, espera, t -> {
				if (t == 0) Conjurador.som(p, p.position(), SoundEvents.BLAZE_SHOOT.value(), 0.9f, 1.6f);
				if (t < viagem) return false;
				estouroVermelho(p, ate, 3.6, 13 * poder);
				quebrar(p, ate, 1.6, 10);
				return true;
			});
		}
	}

	/** Pressão do Infinito: o espaço à frente avança e prensa tudo contra o que houver atrás. */
	private static void pressao(ServerPlayer p, float poder) {
		double raio = 3.2 + 1.6 * Anexos.dados(p).progresso();
		Conjurador.sessao(p).ocupadoAte = Conjurador.sessao(p).relogio + 28;
		Rede.efeito(p, Rede.Efeito.PRESSAO, p.position(), new Vec3(raio, 0, 0), 0);
		Conjurador.som(p, p.position(), SoundEvents.WARDEN_SONIC_CHARGE, 1.6f, 0.6f);
		Conjurador.agendar(p, 0, t -> {
			if (t > 26 || !Conjurador.feiticeiro(p)) return true;
			Vec3 dir = p.getLookAngle(), olho = p.getEyePosition().add(0, -0.2, 0);
			for (LivingEntity e : Conjurador.alvos(p, new AABB(olho, olho.add(dir.scale(14))).inflate(raio))) {
				Vec3 rel = e.getBoundingBox().getCenter().subtract(olho);
				double f = rel.dot(dir);
				if (f < 0 || f > 14 || rel.subtract(dir.scale(f)).length() > raio * (0.5 + 0.6 * f / 14) + e.getBbWidth() * 0.5) continue;
				lancar(e, dir.scale(0.95).add(0, dir.y < -0.5 ? 0 : 0.04, 0));
				if (t % 4 != 0) continue;
				// Sem ter para onde ir, o corpo é esmagado
				boolean prensado = e.horizontalCollision || dir.y < -0.5 && e.onGround();
				Conjurador.ferir(p, e, (prensado ? 11 : 4.5f) * poder);
				if (prensado) Conjurador.som(p, e.position(), SoundEvents.MACE_SMASH_GROUND, 1f, 0.7f);
			}
			if (t % 3 == 0) quebrar(p, Conjurador.bloqueio(p, olho, olho.add(dir.scale(2 + t * 0.45))).add(dir.scale(0.6)), 1.9, 6);
			if (t % 6 == 0) Conjurador.som(p, olho.add(dir.scale(3)), SoundEvents.CONDUIT_ATTACK_TARGET, 1.2f, 0.5f);
			return false;
		});
	}

	/** Expansão de 0,2 segundo: um piscar do Vazio Ilimitado, que deixa todos em volta parados por seis segundos. */
	private static void relance(ServerPlayer p, float poder) {
		ServerLevel nivel = p.level();
		Vec3 c = p.position();
		double raio = 13 + 9 * Anexos.dados(p).progresso();
		Rede.efeitoPerto(nivel, c, 128, new Rede.Efeito(Rede.Efeito.RELANCE, p.getId(), c, new Vec3(raio, 0, 0), 0));
		Conjurador.som(p, c, SoundEvents.WARDEN_SONIC_BOOM, 3f, 0.5f);
		Conjurador.som(p, c, SoundEvents.BEACON_DEACTIVATE, 2f, 0.5f);
		List<LivingEntity> presos = Conjurador.alvos(p, new AABB(c, c).inflate(raio));
		presos.removeIf(e -> e.position().distanceTo(c) > raio);
		for (LivingEntity e : presos) Conjurador.ferir(p, e, 15 * poder);
		Conjurador.agendar(p, 0, t -> {
			if (t > 120) return true;
			for (LivingEntity e : presos) {
				if (!e.isAlive()) continue;
				e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
				if (e instanceof Mob m) {
					m.setTarget(null);
					m.getNavigation().stop();
				}
				if (t % 10 != 1) continue;
				e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 9, false, false), p);
				e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20, 9, false, false), p);
				Vec3 q = e.getEyePosition();
				nivel.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, q.x, q.y + 0.3, q.z, 2, 0.25, 0.2, 0.25, 0.01);
			}
			return false;
		});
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
		Conjurador.agendar(p, 3, t -> {
			if (e.isAlive()) Conjurador.ferir(p, e, Math.min(70 * poder, 10 * poder + e.getMaxHealth() * 0.25f));
			return true;
		});
	}

	/** Enxurrada: dois segundos de cortes que acompanham a mira. */
	private static void enxurrada(ServerPlayer p, float poder) {
		Conjurador.sessao(p).ocupadoAte = Conjurador.sessao(p).relogio + 44;
		Conjurador.agendar(p, 0, t -> {
			if (!Conjurador.feiticeiro(p)) return true;
			if (t % 2 != 0) return t >= 40;
			var r = p.getRandom();
			Vec3 dir = p.getLookAngle().add(r.nextGaussian() * 0.045, r.nextGaussian() * 0.03, r.nextGaussian() * 0.045).normalize();
			Vec3 de = p.getEyePosition().add(0, -0.3, 0).add(dir.scale(1.2));
			Vec3 ate = Conjurador.bloqueio(p, de, de.add(dir.scale(24)));
			Rede.efeito(p, Rede.Efeito.DESMANTELAR, de, ate, r.nextInt());
			for (LivingEntity e : Conjurador.noCaminho(p, de, ate, 1.1)) {
				Conjurador.ferir(p, e, 3.4f * poder);
				if (t % 4 == 0) Rede.efeito(p, Rede.Efeito.CLIVAR, e.getBoundingBox().getCenter(), new Vec3(e.getBbHeight(), 0, 0), 2);
			}
			quebrar(p, ate, 1.2, 3);
			return t >= 40;
		});
	}

	/** Grade: uma parede de cortes cruzados que avança e fatia tudo no caminho. */
	private static void grade(ServerPlayer p, float poder) {
		Vec3 dir = p.getLookAngle();
		Vec3 de = p.getEyePosition().add(0, 0.2, 0).add(dir.scale(1.5));
		double longe = Math.max(4, de.distanceTo(Conjurador.bloqueio(p, de, de.add(dir.scale(30)))));
		Vec3 lado = Math.abs(dir.y) > 0.98 ? frente(p).cross(new Vec3(0, 1, 0)) : dir.cross(new Vec3(0, 1, 0)).normalize();
		Vec3 cima = lado.cross(dir).normalize();
		int viagem = Math.max(2, (int) (longe / 1.6));
		Rede.efeito(p, Rede.Efeito.GRADE, de, de.add(dir.scale(longe)), viagem);
		Set<LivingEntity> atingidos = new HashSet<>();
		Conjurador.agendar(p, 0, t -> {
			Vec3 c = de.add(dir.scale(t * 1.6));
			for (LivingEntity e : Conjurador.alvos(p, new AABB(c, c).inflate(5))) {
				Vec3 rel = e.getBoundingBox().getCenter().subtract(de);
				double f = rel.dot(dir);
				if (atingidos.contains(e) || f < t * 1.6 - 1 || f > t * 1.6 + 1.8 || Math.abs(rel.dot(lado)) > 3.7 || Math.abs(rel.dot(cima)) > 3.7) continue;
				atingidos.add(e);
				Conjurador.ferir(p, e, 26 * poder);
				Rede.efeito(p, Rede.Efeito.CLIVAR, e.getBoundingBox().getCenter(), new Vec3(e.getBbHeight(), 0, 0), 5);
				lancar(e, dir.scale(0.5).add(0, 0.15, 0));
			}
			quebrar(p, c, 2.6, 6);
			return t >= viagem;
		});
	}

	/** Teia: a palma toca o chão e o corte se espalha em volta, abrindo o terreno como uma teia. */
	private static void teia(ServerPlayer p, float poder) {
		Vec3 c = Conjurador.bloqueio(p, p.position().add(0, 0.3, 0), p.position().add(0, -6, 0));
		Rede.efeito(p, Rede.Efeito.TEIA, c, new Vec3(10, 0, 0), p.getRandom().nextInt());
		Conjurador.som(p, c, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.5f, 0.6f);
		Set<LivingEntity> atingidos = new HashSet<>();
		Conjurador.agendar(p, 0, t -> {
			double raio = Math.min(10, 1.5 + t * 1.1);
			for (LivingEntity e : Conjurador.alvos(p, new AABB(c, c).inflate(raio, 4, raio))) {
				if (e.position().subtract(c).horizontalDistance() > raio) continue;
				if (atingidos.add(e)) {
					Conjurador.ferir(p, e, Math.min(50, 16 * poder + e.getMaxHealth() * 0.08f));
					lancar(e, new Vec3(0, 0.75, 0));
					Rede.efeito(p, Rede.Efeito.CLIVAR, e.getBoundingBox().getCenter(), new Vec3(e.getBbHeight(), 0, 0), 4);
				} else if (t == 16) {
					Conjurador.ferir(p, e, 10 * poder);
					Rede.efeito(p, Rede.Efeito.CLIVAR, e.getBoundingBox().getCenter(), new Vec3(e.getBbHeight(), 0, 0), 3);
				}
			}
			if (t == 8) Conjurador.som(p, c, SoundEvents.GENERIC_EXPLODE.value(), 0.8f, 1.4f);
			return t >= 16;
		});
	}

	private static final int MUNDO_PASSO = 7;

	private static void abrirBloco(ServerPlayer p, ServerLevel nivel, Vec3 onde) {
		BlockPos pos = BlockPos.containing(onde);
		if (nivel.isLoaded(pos) && quebravel(p, nivel, pos, 60)) nivel.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
	}

	/** Abre uma cratera de borda irregular e joga parte da casca para o alto, como blocos de verdade que caem em volta. */
	static void cratera(ServerPlayer p, ServerLevel nivel, Vec3 c, double raio) {
		int r = (int) Math.ceil(raio);
		double g1 = p.getRandom().nextDouble() * 6, g2 = p.getRandom().nextDouble() * 6;
		BlockPos meio = BlockPos.containing(c);
		int voando = 0;
		for (BlockPos q : BlockPos.betweenClosed(meio.offset(-r, -r, -r), meio.offset(r, r, r))) {
			Vec3 d = Vec3.atCenterOf(q).subtract(c);
			double ang = Math.atan2(d.z, d.x), borda = raio * (0.86 + 0.1 * Math.sin(ang * 3 + g1) + 0.06 * Math.sin(ang * 7 + g2));
			double dist = Math.sqrt(d.x * d.x + d.y * d.y * 1.4 + d.z * d.z);
			if (dist > borda || !nivel.isLoaded(q)) continue;
			BlockPos pos = q.immutable();
			if (!quebravel(p, nivel, pos, 60)) continue;
			BlockState b = nivel.getBlockState(pos);
			if (voando < 14 && dist > borda * 0.55 && p.getRandom().nextInt(16) == 0 && b.getFluidState().isEmpty() && b.isCollisionShapeFullBlock(nivel, pos)) {
				voando++;
				FallingBlockEntity pedra = FallingBlockEntity.fall(nivel, pos, b);
				pedra.disableDrop();
				lancar(pedra, new Vec3(d.x / raio * 0.7, 0.7 + p.getRandom().nextDouble() * 0.7, d.z / raio * 0.7));
			} else {
				nivel.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
			}
		}
	}

	/** Altura do primeiro bloco sólido abaixo de um ponto, ou NaN. */
	static double solo(ServerLevel nivel, Vec3 q, int abaixo) {
		for (int k = 0; k <= abaixo; k++) {
			BlockPos b = BlockPos.containing(q.x, q.y - k, q.z);
			if (nivel.isLoaded(b) && !nivel.getBlockState(b).getCollisionShape(nivel, b).isEmpty()) return b.getY() + 1;
		}
		return Double.NaN;
	}

	/**
	 * Corte do Mundo. Um leque de 48 a 160 blocos, conforme o nível, fatia tudo na altura da mira, um abismo se abre no chão por baixo dele
	 * e, depois que o corte passa, o caminho inteiro explode de perto para longe. Nem o Infinito segura.
	 */
	private static void mundo(ServerPlayer p, float poder) {
		ServerLevel nivel = p.level();
		Vec3 dir = p.getLookAngle();
		Vec3 de = p.getEyePosition().add(0, -0.25, 0).add(dir.scale(1.4));
		double g = Math.toRadians(-6);
		Vec3 plano = Math.abs(dir.y) > 0.98 ? new Vec3(1, 0, 0) : dir.cross(new Vec3(0, 1, 0)).normalize();
		Vec3 lado = plano.scale(Math.cos(g)).add(plano.cross(dir).normalize().scale(Math.sin(g)));
		Vec3 normal = lado.cross(dir).normalize();
		Vec3 eixo = new Vec3(0, 1, 0).cross(plano).normalize();
		float progresso = Anexos.dados(p).progresso();
		int alcance = Math.round(48 + 112 * progresso);
		double porte = 0.7 + 0.8 * progresso;
		boolean destroi = (nivel.getGameRules().get(Regras.CORTE_DO_MUNDO_DESTROI) || nivel.getGameRules().get(Regras.DESTRUIR_BLOCOS)) && p.mayBuild();
		Rede.efeitoPerto(nivel, de, 160, new Rede.Efeito(Rede.Efeito.MUNDO, p.getId(), de, dir, alcance | (int) (porte * 100) << 12));
		Conjurador.som(p, de, SoundEvents.TRIDENT_THUNDER.value(), 6f, 0.5f);
		Conjurador.som(p, de, SoundEvents.WARDEN_SONIC_BOOM, 4f, 0.5f);
		Conjurador.Sessao s = Conjurador.sessao(p);
		s.cenaAte = s.relogio + 50;
		s.ocupadoAte = s.relogio + 50;
		Anexos.marcar(p, Anexos.CENA, true);
		// Medido antes de abrir o chão, para a segunda onda saber onde ele estava
		double[] altura = new double[alcance + 1];
		for (int f = 0; f <= alcance; f++) altura[f] = solo(nivel, de.add(eixo.scale(f)).add(0, 3, 0), 28);
		Set<LivingEntity> atingidos = new HashSet<>();
		int[] passo = {0};
		Conjurador.agendar(p, 0, t -> {
			double a = passo[0]++ * MUNDO_PASSO, b = a + MUNDO_PASSO;
			Vec3 m = de.add(dir.scale(a + MUNDO_PASSO * 0.5));
			for (LivingEntity e : Conjurador.alvos(p, new AABB(m, m).inflate(10 + b * 0.42))) {
				Vec3 rel = e.getBoundingBox().getCenter().subtract(de);
				double f = rel.dot(dir);
				if (atingidos.contains(e) || f < a - 1 || f > b + 1) continue;
				boolean noLeque = Math.abs(rel.dot(lado)) < 3 + f * 0.42 && Math.abs(rel.dot(normal)) < 1.2 + e.getBbHeight() * 0.6 + f * 0.02;
				boolean noAbismo = Math.abs(rel.dot(plano)) < 9 * porte && rel.y < 4 && rel.y > -14;
				if (!noLeque && !noAbismo) continue;
				atingidos.add(e);
				Conjurador.atravessaInfinito = true;
				try {
					Conjurador.ferir(p, e, (noLeque ? 260 : 120) * poder);
				} finally {
					Conjurador.atravessaInfinito = false;
				}
				lancar(e, dir.multiply(1, 0, 1).scale(1.2).add(0, 0.9, 0));
				Rede.efeito(p, Rede.Efeito.CLIVAR, e.getBoundingBox().getCenter(), new Vec3(e.getBbHeight() * 1.6, 0, 0), 6);
			}
			if (destroi) for (int f = (int) a; f < b && f <= alcance; f++) {
				double meia = Math.min(42, 2 + f * 0.4);
				for (double x = -meia; x <= meia; x++) for (int n = -1; n <= 1; n++) abrirBloco(p, nivel, de.add(dir.scale(f)).add(lado.scale(x)).add(normal.scale(n)));
				double y = altura[f];
				if (Double.isNaN(y)) continue;
				double larg = porte * (2 + Math.min(6, f * 0.12)) * (0.85 + p.getRandom().nextDouble() * 0.3), fundo = porte * (5 + Math.min(11, f * 0.18));
				Vec3 c = de.add(eixo.scale(f));
				for (double x = -larg; x <= larg; x += 0.7) {
					double desce = fundo * Math.sqrt(Math.max(0, 1 - x * x / (larg * larg)));
					for (double d = -3; d <= desce; d++) abrirBloco(p, nivel, new Vec3(c.x + plano.x * x, y - 0.5 - d, c.z + plano.z * x));
				}
			}
			return b >= alcance;
		});
		// Segunda onda: o que foi cortado explode em sequência
		Conjurador.agendar(p, 20, t -> {
			if (t % 2 != 0) return false;
			int f = 6 + t / 2 * 9;
			if (f > alcance) return true;
			double y = Double.isNaN(altura[f]) ? de.y : altura[f];
			Vec3 c = new Vec3(de.x + eixo.x * f, y, de.z + eixo.z * f);
			Rede.efeitoPerto(nivel, c, 160, new Rede.Efeito(Rede.Efeito.EXPLOSAO, p.getId(), c, new Vec3(9, 0, 0), 0xE01028));
			Conjurador.som(p, c, SoundEvents.GENERIC_EXPLODE.value(), 5f, 0.5f + t * 0.01f);
			for (LivingEntity e : Conjurador.alvos(p, new AABB(c, c).inflate(10))) {
				if (e.getBoundingBox().getCenter().distanceTo(c) > 10) continue;
				Conjurador.ferir(p, e, 60 * poder);
				lancar(e, new Vec3(0, 1.1, 0));
			}
			if (destroi) cratera(p, nivel, c.add(0, -1, 0), porte * (5.5 + Math.min(4, f * 0.07)));
			return false;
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
				return false;
			}
			// A cratera abre aos poucos, para uma cratera grande não travar o jogo
			if (t <= ESFERA + 10) {
				double fundo = 7 * Anexos.dados(p).destruicao();
				quebrarCasca(p, chao, fundo * (t - ESFERA - 1) / 10, fundo * (t - ESFERA) / 10, 60);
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

	/** As sombras voltam para o chão quando a técnica é removida. */
	static void recolherTodos(ServerPlayer p) {
		recolherTipo(p, Criaturas.LOBO);
		recolherTipo(p, Criaturas.AVE);
		recolherTipo(p, Criaturas.COLOSSO);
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

	/** Recua pelo caminho até achar um lugar onde o corpo cabe. */
	private static Vec3 ondeCabe(ServerPlayer p, Vec3 de, Vec3 destino) {
		for (int i = 0; i <= 12; i++) {
			Vec3 q = destino.lerp(de, i / 12.0);
			for (double sobe = 0; sobe <= 1.01; sobe += 0.5) {
				Vec3 c = q.add(0, sobe, 0);
				if (p.level().noCollision(p, p.getBoundingBox().move(c.subtract(de)))) return c;
			}
		}
		return null;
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
		Vec3 achado = ondeCabe(p, de, destino);
		if (achado == null) return;
		Rede.efeito(p, Rede.Efeito.SOMBRA, de, de, 1);
		p.teleportTo(achado.x, achado.y, achado.z);
		p.resetFallDistance();
		Rede.efeito(p, Rede.Efeito.SOMBRA, achado, achado, 1);
		Conjurador.som(p, achado, SoundEvents.SCULK_BLOCK_SPREAD, 1.6f, 0.6f);
	}

	// ------------------------------------------------------------------ corpo a corpo

	private static void punho(ServerPlayer p, float base) {
		// O Punho Divergente é o golpe do Itadori: na mão dele pesa mais
		float poder = base * (itadori(p) ? 1.4f : 1);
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
		if (e.isAlive()) Conjurador.ferir(p, e, (float) Math.min(120 * Anexos.dados(p).poder(), Math.pow(Math.max(1, dano), 1.3)));
	}

	/** Golpes comuns de mão vazia: energia no punho, animação própria e chance de Kokusen. */
	static void socoComum(ServerPlayer p, LivingEntity e, float dano) {
		Conjurador.Sessao s = Conjurador.sessao(p);
		s.combo = s.relogio - s.ultimoSoco > 22 ? 0 : (s.combo + 1) % 4;
		s.ultimoSoco = s.relogio;
		Rede.transmitir(p, new Rede.Animar(p.getId(), "soco_" + (s.combo + 1)));
		boolean zona = s.relogio < s.zonaAte;
		if (p.getRandom().nextFloat() < (itadori(p) ? zona ? 0.4f : 0.14f : zona ? 0.25f : 0.07f)) {
			kokusen(p, e, dano + 9 * Anexos.dados(p).poder());
			return;
		}
		Rede.efeito(p, Rede.Efeito.SOCO, e.getBoundingBox().getCenter(), p.getLookAngle(), s.combo == 3 ? 2 : 1);
		if (e.isAlive()) Conjurador.ferir(p, e, dano + (itadori(p) ? 7 : 4) * Anexos.dados(p).poder());
		if (s.combo == 3) lancar(e, p.getLookAngle().multiply(1, 0, 1).add(0, 0.4, 0));
	}

	// ------------------------------------------------------------------ Itadori

	private static boolean itadori(ServerPlayer p) {
		return Anexos.dados(p).estilo() == Magia.ITADORI;
	}

	/** Rajada Divergente: dez socos em um segundo e a energia de todos eles estoura junta, atrasada. */
	private static void rajada(ServerPlayer p, float poder) {
		Conjurador.sessao(p).ocupadoAte = Conjurador.sessao(p).relogio + 34;
		Rede.efeito(p, Rede.Efeito.RAJADA, p.position(), p.position(), 0);
		Set<LivingEntity> marcados = new HashSet<>();
		int[] n = {0};
		Conjurador.agendar(p, 0, t -> {
			if (!Conjurador.feiticeiro(p)) return true;
			Vec3 dir = p.getLookAngle();
			Vec3 olho = p.getEyePosition().add(0, -0.3, 0);
			if (n[0] < 10) {
				if (t % 3 != 1) return false;
				n[0]++;
				if (!Anexos.tem(p, Anexos.VOANDO)) lancar(p, new Vec3(dir.x * 0.16, p.getDeltaMovement().y, dir.z * 0.16));
				Vec3 fim = Conjurador.bloqueio(p, olho, olho.add(dir.scale(4.5)));
				for (LivingEntity e : Conjurador.noCaminho(p, olho, fim, 1.1)) {
					marcados.add(e);
					Conjurador.ferir(p, e, 3.2f * poder);
					Rede.efeito(p, Rede.Efeito.SOCO, e.getBoundingBox().getCenter().add(p.getRandom().nextGaussian() * 0.25, p.getRandom().nextGaussian() * 0.3, p.getRandom().nextGaussian() * 0.25), dir, 1);
					lancar(e, new Vec3(dir.x * 0.1, 0.03, dir.z * 0.1));
				}
				Conjurador.som(p, olho, SoundEvents.PLAYER_ATTACK_STRONG, 1f, 0.8f + n[0] * 0.04f);
				return false;
			}
			if (t < 34) return false;
			// Os alvos saem voando com a segunda onda
			for (LivingEntity e : marcados) {
				if (!e.isAlive() || e.distanceTo(p) > 14) continue;
				golpe(p, e, 16 * poder, 2);
				lancar(e, dir.multiply(1.9, 0, 1.9).add(0, 0.5, 0));
			}
			Vec3 frente = Conjurador.bloqueio(p, olho, olho.add(dir.scale(5)));
			quebrar(p, frente.add(dir.scale(0.4)), 1.8, 5);
			Conjurador.som(p, frente, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.3f, 0.7f);
			return true;
		});
	}

	/** Chute Manji: salta girando e desce com o calcanhar. O chão racha e quem está em volta sobe. */
	private static void chute(ServerPlayer p, float poder) {
		Vec3 f = frente(p);
		LivingEntity alvo = perto(p, 9);
		double longe = alvo == null ? 3.2 : Math.max(0.6, alvo.position().subtract(p.position()).horizontalDistance() - 0.8);
		Conjurador.sessao(p).ocupadoAte = Conjurador.sessao(p).relogio + 16;
		Conjurador.sessao(p).quedaSegura = true;
		lancar(p, f.scale(longe / 8.5).add(0, 0.62, 0));
		Conjurador.som(p, p.position(), SoundEvents.BREEZE_WHIRL, 0.8f, 1.4f);
		Conjurador.agendar(p, 7, t -> {
			if (t == 0) {
				lancar(p, new Vec3(f.x * longe / 12, -1.4, f.z * longe / 12));
				return false;
			}
			if (!p.onGround() && t < 12) return false;
			p.resetFallDistance();
			Vec3 c = p.position().add(f.scale(1.1));
			double y = solo(p.level(), c.add(0, 1.5, 0), 5);
			Vec3 chao = Double.isNaN(y) ? c : new Vec3(c.x, y, c.z);
			double raio = 3.4 + 1.6 * Anexos.dados(p).progresso();
			Rede.efeito(p, Rede.Efeito.CHUTE, chao, new Vec3(raio, 0, 0), p.getRandom().nextInt(1000));
			Conjurador.som(p, chao, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.6f, 0.7f);
			for (LivingEntity e : Conjurador.alvos(p, new AABB(chao, chao).inflate(raio))) {
				Vec3 rel = e.position().subtract(chao);
				if (rel.length() > raio) continue;
				Conjurador.ferir(p, e, 19 * poder);
				Vec3 fora = new Vec3(rel.x, 0, rel.z);
				lancar(e, (fora.lengthSqr() < 0.04 ? f : fora.normalize()).scale(0.55).add(0, 0.85, 0));
			}
			if (p.level().getGameRules().get(Regras.DESTRUIR_BLOCOS) && p.mayBuild()) cratera(p, p.level(), chao.add(f.scale(1.2)).add(0, 0.4, 0), 1.9 * Anexos.dados(p).destruicao());
			return true;
		});
	}

	/** Sangue Perfurante: um fio de sangue comprimido, que atravessa tudo e acompanha a mira. */
	private static void sangue(ServerPlayer p, float poder) {
		Conjurador.sessao(p).ocupadoAte = Conjurador.sessao(p).relogio + 24;
		Rede.efeitoPerto(p.level(), p.position(), 128, new Rede.Efeito(Rede.Efeito.SANGUE, p.getId(), p.position(), p.position(), 0));
		Conjurador.som(p, p.position(), SoundEvents.TRIDENT_RIPTIDE_3.value(), 1.4f, 1.7f);
		Conjurador.som(p, p.position(), SoundEvents.WARDEN_SONIC_BOOM, 0.7f, 1.9f);
		Set<LivingEntity> furados = new HashSet<>();
		Conjurador.agendar(p, 0, t -> {
			if (!Conjurador.feiticeiro(p) || t > 20) return true;
			Vec3 dir = p.getLookAngle();
			Vec3 de = p.getEyePosition().add(0, -0.35, 0).add(dir.scale(0.8));
			Vec3 fim = Conjurador.bloqueio(p, de, de.add(dir.scale(Math.min(60, 12 + t * 12))));
			for (LivingEntity e : Conjurador.noCaminho(p, de, fim, 0.35)) {
				boolean novo = furados.add(e);
				if (!novo && t % 4 != 0) continue;
				Conjurador.ferir(p, e, (novo ? 17 : 4) * poder);
				lancar(e, dir.scale(0.25).add(0, 0.06, 0));
				if (novo) sangrar(p, e, poder);
			}
			if (t % 2 == 0) quebrar(p, fim.add(dir.scale(0.5)), 0.9, 6);
			return false;
		});
	}

	private static void sangrar(ServerPlayer p, LivingEntity e, float poder) {
		Conjurador.agendar(p, 20, t -> {
			if (!e.isAlive() || t > 80) return true;
			if (t % 20 == 0) {
				Conjurador.ferir(p, e, 1.6f * poder);
				Vec3 c = e.getBoundingBox().getCenter();
				p.level().sendParticles(net.minecraft.core.particles.ParticleTypes.DAMAGE_INDICATOR, c.x, c.y, c.z, 6, 0.2, 0.3, 0.2, 0.1);
			}
			return false;
		});
	}

	/** Golpe na Alma: acerta a fronteira entre a alma e o corpo. Pesa conforme a vida do alvo e o deixa sem forças. */
	private static void alma(ServerPlayer p, float poder) {
		LivingEntity e = perto(p, 5);
		if (!Anexos.tem(p, Anexos.VOANDO)) lancar(p, p.getLookAngle().multiply(0.8, 0.2, 0.8));
		if (e == null) {
			Conjurador.som(p, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, 0.6f);
			return;
		}
		Vec3 dir = p.getLookAngle();
		Rede.efeito(p, Rede.Efeito.ALMA, e.position(), new Vec3(dir.x, e.getId(), dir.z), (int) (e.getBbHeight() * 100));
		golpe(p, e, 8 * poder, 1);
		Conjurador.som(p, e.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.8f, 0.5f);
		e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 4, false, true), p);
		e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 2, false, true), p);
		Conjurador.agendar(p, 9, t -> {
			if (!e.isAlive()) return true;
			Conjurador.ferir(p, e, 12 * poder + Math.min(45 * poder, e.getMaxHealth() * 0.18f));
			Conjurador.som(p, e.position(), SoundEvents.WARDEN_SONIC_BOOM, 0.8f, 1.6f);
			lancar(e, dir.multiply(0.9, 0, 0.9).add(0, 0.3, 0));
			return true;
		});
	}

	/** Kokusen em Sequência: quatro Black Flashes seguidos, cada um mais forte. */
	private static void sequencia(ServerPlayer p, float poder) {
		LivingEntity[] alvo = {perto(p, 18)};
		if (alvo[0] == null) {
			lancar(p, p.getLookAngle().multiply(1.7, 0.4, 1.7).add(0, 0.1, 0));
			// Errou: a recarga volta quase toda
			Conjurador.sessao(p).recargas[Magia.SEQUENCIA.ordinal()] = Conjurador.sessao(p).relogio + 40;
			net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new Rede.Recarga(Magia.SEQUENCIA.ordinal(), 40));
			return;
		}
		int[] golpes = {0, 0}; // quantos já foram; tick em que o próximo pode sair
		Conjurador.agendar(p, 0, t -> {
			if (t > 130 || golpes[0] == 0 && t > 24 || !Conjurador.feiticeiro(p)) return true;
			if (!alvo[0].isAlive()) {
				// O alvo caiu no meio: a sequência segue no inimigo mais próximo
				alvo[0] = Conjurador.alvos(p, p.getBoundingBox().inflate(12)).stream().filter(o -> o instanceof net.minecraft.world.entity.monster.Enemy)
						.min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
				if (alvo[0] == null) return true;
			}
			LivingEntity e = alvo[0];
			Conjurador.sessao(p).ocupadoAte = Conjurador.sessao(p).relogio + 6;
			Vec3 rel = e.position().subtract(p.position());
			double d = rel.length();
			p.resetFallDistance();
			if (d > 2.7) {
				lancar(p, rel.scale(Math.min(2, d * 0.55) / d));
				return false;
			}
			lancar(p, Vec3.ZERO);
			if (t < golpes[1]) return false;
			int n = golpes[0]++;
			golpes[1] = t + 11;
			Vec3 dir = rel.lengthSqr() < 0.01 ? p.getLookAngle() : rel.normalize();
			Rede.transmitir(p, new Rede.Animar(p.getId(), n < 3 ? "soco_" + (n + 1) : "soco_final"));
			kokusen(p, e, (8 + n * 3) * poder);
			if (n < 3) {
				lancar(e, new Vec3(dir.x * 0.3, 0.16, dir.z * 0.3));
				return false;
			}
			lancar(e, dir.multiply(2.6, 0, 2.6).add(0, 0.6, 0));
			quebrar(p, e.getBoundingBox().getCenter().add(dir.scale(1.5)), 2.6, 12);
			return true;
		});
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
					case PLENILUNIO -> Mares.dominio(p, e, d.idade - abertura, d.poder);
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
