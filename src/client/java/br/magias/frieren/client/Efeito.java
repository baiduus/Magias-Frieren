package br.magias.frieren.client;

import net.minecraft.client.multiplayer.ClientLevel;

/** Um efeito visual temporário no mundo. */
abstract class Efeito {
	int idade;
	final int vida;

	Efeito(int vida) {
		this.vida = vida;
	}

	void tick(ClientLevel nivel) {
	}

	/** Camada que soma luz. */
	abstract void luz(Pincel p, float t, float pt);

	/** Camada translúcida comum, para tons escuros. */
	void sombra(Pincel p, float t, float pt) {
	}

	/** Escuro desenhado por cima da luz. */
	void sombraDepois(Pincel p, float t, float pt) {
	}

	/** Para desenhar modelos do jogo, como a imagem de uma criatura. */
	void modelo(net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext ctx, float t, float pt) {
	}

	/** Hora de sair da lista. */
	boolean acabou() {
		return idade >= vida;
	}

	static float some(float t, float inicio, float fim) {
		return 1 - Math.clamp((t - inicio) / (fim - inicio), 0f, 1f);
	}
}
