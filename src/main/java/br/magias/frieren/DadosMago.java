package br.magias.frieren;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/** Progresso do mago. Fica salvo no jogador e sobrevive à morte. */
public record DadosMago(float mana, int nivel, float xp, int magia) {
	public static final int NIVEL_MAXIMO = 50;
	public static final DadosMago INICIAL = new DadosMago(100, 1, 0, 0);

	public static final Codec<DadosMago> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.FLOAT.fieldOf("mana").forGetter(DadosMago::mana),
			Codec.INT.fieldOf("nivel").forGetter(DadosMago::nivel),
			Codec.FLOAT.fieldOf("xp").forGetter(DadosMago::xp),
			Codec.INT.fieldOf("magia").forGetter(DadosMago::magia)
	).apply(i, DadosMago::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, DadosMago> REDE = StreamCodec.of(
			(buf, d) -> {
				buf.writeFloat(d.mana);
				buf.writeVarInt(d.nivel);
				buf.writeFloat(d.xp);
				buf.writeVarInt(d.magia);
			},
			buf -> new DadosMago(buf.readFloat(), buf.readVarInt(), buf.readFloat(), buf.readVarInt()));

	public float manaMaxima() {
		return 100 + (nivel - 1) * 12;
	}

	public float xpNecessaria() {
		return 40 + nivel * 30;
	}

	public float poder() {
		return 1 + (nivel - 1) * 0.05f;
	}

	public DadosMago comMana(float valor) {
		return new DadosMago(Math.clamp(valor, 0, manaMaxima()), nivel, xp, magia);
	}

	public DadosMago comMagia(int valor) {
		return new DadosMago(mana, nivel, xp, valor);
	}

	public DadosMago comNivel(int valor) {
		DadosMago novo = new DadosMago(mana, Math.clamp(valor, 1, NIVEL_MAXIMO), 0, magia);
		return novo.comMana(novo.manaMaxima());
	}

	public DadosMago comXp(float ganho) {
		if (nivel >= NIVEL_MAXIMO) return this;
		DadosMago d = new DadosMago(mana, nivel, xp + ganho, magia);
		while (d.nivel < NIVEL_MAXIMO && d.xp >= d.xpNecessaria()) {
			d = new DadosMago(d.mana, d.nivel + 1, d.xp - d.xpNecessaria(), d.magia);
		}
		return d;
	}
}
