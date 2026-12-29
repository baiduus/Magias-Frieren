package br.magias.frieren;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/** Progresso do jogador. Fica salvo e sobrevive à morte. Mana é do mago; energia é do feiticeiro. */
public record DadosMago(float mana, int nivel, float xp, int magia, float energia, int estilo, int tecnica) {
	public static final int NIVEL_MAXIMO = 50;
	public static final DadosMago INICIAL = new DadosMago(100, 1, 0, 0, 100, 0, 0);

	public static final Codec<DadosMago> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.FLOAT.fieldOf("mana").forGetter(DadosMago::mana),
			Codec.INT.fieldOf("nivel").forGetter(DadosMago::nivel),
			Codec.FLOAT.fieldOf("xp").forGetter(DadosMago::xp),
			Codec.INT.fieldOf("magia").forGetter(DadosMago::magia),
			Codec.FLOAT.optionalFieldOf("energia", 100f).forGetter(DadosMago::energia),
			Codec.INT.optionalFieldOf("estilo", 0).forGetter(DadosMago::estilo),
			Codec.INT.optionalFieldOf("tecnica", 0).forGetter(DadosMago::tecnica)
	).apply(i, DadosMago::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, DadosMago> REDE = StreamCodec.of(
			(buf, d) -> {
				buf.writeFloat(d.mana);
				buf.writeVarInt(d.nivel);
				buf.writeFloat(d.xp);
				buf.writeVarInt(d.magia);
				buf.writeFloat(d.energia);
				buf.writeVarInt(d.estilo);
				buf.writeVarInt(d.tecnica);
			},
			buf -> new DadosMago(buf.readFloat(), buf.readVarInt(), buf.readFloat(), buf.readVarInt(), buf.readFloat(), buf.readVarInt(), buf.readVarInt()));

	public float manaMaxima() {
		return 100 + (nivel - 1) * 12;
	}

	public float xpNecessaria() {
		return 40 + nivel * 30;
	}

	/** Dano: igual ao antigo no nível 1, perto de 3 vezes no 25 e de 6 vezes no 50. */
	public float poder() {
		int n = nivel - 1;
		return 1 + n * 0.05f + n * n * 0.0012f;
	}

	/** Quanto do caminho até o nível máximo já foi andado, de 0 a 1. */
	public float progresso() {
		return (nivel - 1) / (float) (NIVEL_MAXIMO - 1);
	}

	/** Multiplica o raio do estrago nos blocos: 0.8 no nível 1 e 2.5 no 50. */
	public double destruicao() {
		return 0.8 + 1.7 * progresso();
	}

	/** Reserva em uso: energia para o feiticeiro, mana para o mago. */
	public float reserva(boolean feiticeiro) {
		return feiticeiro ? energia : mana;
	}

	public DadosMago comReserva(boolean feiticeiro, float valor) {
		float v = Math.clamp(valor, 0, manaMaxima());
		return feiticeiro ? new DadosMago(mana, nivel, xp, magia, v, estilo, tecnica) : new DadosMago(v, nivel, xp, magia, energia, estilo, tecnica);
	}

	public DadosMago comMana(float valor) {
		return comReserva(false, valor);
	}

	/** A magia ou técnica escolhida agora. */
	public Magia escolhida(boolean feiticeiro) {
		Magia m = Magia.de(feiticeiro ? tecnica : magia);
		int e = feiticeiro ? estilo : 0;
		return m.estilo == e || feiticeiro && m.estilo == Magia.CORPO ? m : Magia.primeira(e);
	}

	public DadosMago escolher(Magia m) {
		if (m.estilo == 0) return new DadosMago(mana, nivel, xp, m.ordinal(), energia, estilo, tecnica);
		if (estilo == 0 || m.estilo != estilo && m.estilo != Magia.CORPO) return this;
		return new DadosMago(mana, nivel, xp, magia, energia, estilo, m.ordinal());
	}

	public DadosMago comEstilo(int novo) {
		return new DadosMago(mana, nivel, xp, magia, manaMaxima(), novo, novo == 0 ? 0 : Magia.primeira(novo).ordinal());
	}

	public DadosMago comNivel(int valor) {
		DadosMago n = new DadosMago(mana, Math.clamp(valor, 1, NIVEL_MAXIMO), 0, magia, energia, estilo, tecnica);
		return n.cheio();
	}

	public DadosMago cheio() {
		return new DadosMago(manaMaxima(), nivel, xp, magia, manaMaxima(), estilo, tecnica);
	}

	public DadosMago comXp(float ganho) {
		if (nivel >= NIVEL_MAXIMO) return this;
		int n = nivel;
		float x = xp + ganho;
		while (n < NIVEL_MAXIMO && x >= 40 + n * 30) x -= 40 + n++ * 30;
		return new DadosMago(mana, n, x, magia, energia, estilo, tecnica);
	}
}
