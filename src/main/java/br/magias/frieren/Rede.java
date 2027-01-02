package br.magias.frieren;

import java.util.function.BiConsumer;
import java.util.function.Function;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class Rede {
	public static final int SELECIONAR = 0;
	public static final int ESCUDO = 1;
	public static final int VOO = 2;
	public static final int CONJURAR = 3;
	public static final int INFINITO = 4;
	/** A tecla da técnica foi solta. */
	public static final int SOLTAR = 5;
	/** Pulo de longa distância (0) ou passo no ar (1). */
	public static final int SALTO = 6;
	/** O botão direito continua apertado com o cajado na mão. */
	public static final int SEGURAR = 7;

	/** Cliente -> servidor. */
	public record Acao(int acao, int valor) implements CustomPacketPayload {
		public static final Type<Acao> TYPE = new Type<>(MagiasFrieren.id("acao"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Acao> CODEC = codec((b, a) -> {
			b.writeVarInt(a.acao);
			b.writeVarInt(a.valor);
		}, b -> new Acao(b.readVarInt(), b.readVarInt()));

		@Override
		public Type<Acao> type() {
			return TYPE;
		}
	}

	/** Servidor -> cliente: toca uma animação no jogador. */
	public record Animar(int entidade, String nome) implements CustomPacketPayload {
		public static final Type<Animar> TYPE = new Type<>(MagiasFrieren.id("animar"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Animar> CODEC = codec((b, a) -> {
			b.writeVarInt(a.entidade);
			b.writeUtf(a.nome);
		}, b -> new Animar(b.readVarInt(), b.readUtf()));

		@Override
		public Type<Animar> type() {
			return TYPE;
		}
	}

	/** Servidor -> cliente: recarga de uma magia. */
	public record Recarga(int magia, int ticks) implements CustomPacketPayload {
		public static final Type<Recarga> TYPE = new Type<>(MagiasFrieren.id("recarga"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Recarga> CODEC = codec((b, a) -> {
			b.writeVarInt(a.magia);
			b.writeVarInt(a.ticks);
		}, b -> new Recarga(b.readVarInt(), b.readVarInt()));

		@Override
		public Type<Recarga> type() {
			return TYPE;
		}
	}

	/** Servidor -> cliente: efeito visual. */
	public record Efeito(int tipo, int entidade, Vec3 de, Vec3 ate, int extra) implements CustomPacketPayload {
		public static final int CIRCULO = 0, FEIXE = 1, SALVA = 2, RAIO = 3, CHAMAS = 4, CORTE = 5, PASSO = 6, FLORES = 7,
				ESCUDO_IMPACTO = 8, ESCUDO_QUEBRA = 9, NIVEL = 10, DECOLAGEM = 11,
				AZUL = 12, VERMELHO = 13, EXPLOSAO = 14, ROXO = 15, DESMANTELAR = 16, CLIVAR = 17, FUGA = 18, DOMINIO = 19, DOMINIO_FIM = 20,
				KOKUSEN = 21, SOCO = 22, SOMBRA = 23, INFINITO = 24, PREPARO = 25, ESPINHO = 26, DESPERTAR = 27, FUGA_IMPACTO = 28,
				SEGURAR = 29, SEGURAR_FIM = 30, AZUL_MOVE = 31, AZUL_FIM = 32, VERMELHO_ONDA = 33, GRADE = 34, TEIA = 35, MUNDO = 36, CORTE_ACERTO = 37, ROXO_CEU = 38,
				RAJADA = 39, CHUTE = 40, SANGUE = 41, ALMA = 42, PULO = 43,
				TELEPORTE = 44, ORBITAL = 45, PRESSAO = 46, RELANCE = 47, ATRACAO = 48,
				FASE = 49, ONDA_PRATA = 50, REFLUXO = 51, ESPELHO = 52, ESPELHO_BATE = 53, CORRENTE = 54, PLENA = 55, ECLIPSE = 56, LUA_CAI = 57, PILAR_AGUA = 58, ESPELHO_QUEBRA = 59, DISSIPA = 60,
				ESTRELAS = 61, ESTRELA = 62, ESTRELA_BATE = 63, GEADA = 64, CRISTAL = 65, CRISTAL_QUEBRA = 66;
		public static final Type<Efeito> TYPE = new Type<>(MagiasFrieren.id("efeito"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Efeito> CODEC = codec((b, e) -> {
			b.writeVarInt(e.tipo);
			b.writeVarInt(e.entidade);
			escrever(b, e.de);
			escrever(b, e.ate);
			b.writeInt(e.extra);
		}, b -> new Efeito(b.readVarInt(), b.readVarInt(), ler(b), ler(b), b.readInt()));

		@Override
		public Type<Efeito> type() {
			return TYPE;
		}
	}

	private Rede() {
	}

	private static <T> StreamCodec<RegistryFriendlyByteBuf, T> codec(BiConsumer<RegistryFriendlyByteBuf, T> escrever, Function<RegistryFriendlyByteBuf, T> ler) {
		return StreamCodec.of(escrever::accept, ler::apply);
	}

	private static void escrever(RegistryFriendlyByteBuf b, Vec3 v) {
		b.writeDouble(v.x);
		b.writeDouble(v.y);
		b.writeDouble(v.z);
	}

	private static Vec3 ler(RegistryFriendlyByteBuf b) {
		return new Vec3(b.readDouble(), b.readDouble(), b.readDouble());
	}

	static void iniciar() {
		PayloadTypeRegistry.serverboundPlay().register(Acao.TYPE, Acao.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Animar.TYPE, Animar.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Recarga.TYPE, Recarga.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Efeito.TYPE, Efeito.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(Acao.TYPE, (a, ctx) -> {
			ServerPlayer p = ctx.player();
			switch (a.acao) {
				case SELECIONAR -> Anexos.salvar(p, Anexos.dados(p).escolher(Magia.de(a.valor)));
				case ESCUDO -> Conjurador.escudo(p, a.valor != 0);
				case VOO -> Conjurador.voo(p, a.valor != 0);
				case CONJURAR -> {
					if (Itens.cajadoNaMao(p) == null) {
						// O aviso de "soltei" pode chegar antes de o preparo acabar
						if (Conjurador.podeConjurar(p)) Conjurador.sessao(p).segurando = true;
						Conjurador.conjurar(p, null);
					}
				}
				case SOLTAR -> Conjurador.sessao(p).segurando = false;
				case SEGURAR -> {
					if (Itens.cajadoNaMao(p) != null) Conjurador.sessao(p).segurando = true;
				}
				case INFINITO -> {
					if (Conjurador.feiticeiro(p) && Anexos.dados(p).estilo() == Magia.ILIMITADO) Jujutsu.infinito(p);
				}
				case SALTO -> Corpo.salto(p, a.valor != 0);
				default -> { }
			}
		});
	}

	/** Envia para o próprio jogador e para todos que o veem. */
	static void transmitir(ServerPlayer p, CustomPacketPayload payload) {
		ServerPlayNetworking.send(p, payload);
		for (ServerPlayer outro : PlayerLookup.tracking(p)) {
			if (outro != p) ServerPlayNetworking.send(outro, payload);
		}
	}

	/** Para efeitos grandes, que precisam ser vistos de longe. */
	static void efeitoPerto(ServerLevel nivel, Vec3 c, double alcance, CustomPacketPayload payload) {
		for (ServerPlayer p : nivel.players()) if (p.distanceToSqr(c) < alcance * alcance) ServerPlayNetworking.send(p, payload);
	}

	static void efeito(ServerPlayer p, int tipo, Vec3 de, Vec3 ate, int extra) {
		transmitir(p, new Efeito(tipo, p.getId(), de, ate, extra));
	}
}
