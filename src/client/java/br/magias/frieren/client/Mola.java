package br.magias.frieren.client;

/** Mola amortecida: segue o alvo com peso e um pouco de sobra. */
final class Mola {
	float x;
	float antes;
	private float v;

	void passo(float alvo, float freq, float amortecimento) {
		antes = x;
		for (int i = 0; i < 2; i++) {
			v += ((alvo - x) * freq * freq - 2 * amortecimento * freq * v) * 0.025f;
			x += v * 0.025f;
		}
	}

	void empurrar(float impulso) {
		v += impulso;
	}

	float em(float pt) {
		return antes + (x - antes) * pt;
	}
}
