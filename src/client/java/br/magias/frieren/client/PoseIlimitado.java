package br.magias.frieren.client;

/**
 * Voo do Ilimitado: ele flutua sem esforço, com uma mão no bolso e o resto do corpo solto. O tronco começa cada
 * movimento e os membros chegam depois, cada um no seu tempo. Ao parar, as pernas ainda passam da conta e voltam.
 * Só contas, sem nada do jogo, para o visualizador rodar exatamente a mesma pose.
 */
final class PoseIlimitado {
	final Mola inclina = new Mola(), rola = new Mola(), torce = new Mola(), altura = new Mola(), tronco = new Mola(), cabeca = new Mola();
	final Mola bracoD = new Mola(), abreD = new Mola(), cotD = new Mola(), bracoE = new Mola(), abreE = new Mola(), cotE = new Mola();
	final Mola pernaD = new Mola(), pernaE = new Mola(), joelhoD = new Mola(), joelhoE = new Mola(), quadril = new Mola();

	private static float seno(float v) {
		return (float) Math.sin(v);
	}

	private static float onda(float t, float a, float b, float fase) {
		return seno(t * a + fase) * 0.65f + seno(t * b + fase * 2.3f) * 0.35f;
	}

	private static float faixa(float v, float de, float ate) {
		float t = Math.clamp((v - de) / (ate - de), 0f, 1f);
		return t * t * (3 - 2 * t);
	}

	private static float entre(float k, float a, float b) {
		return a + (b - a) * k;
	}

	private static float limite(float v, float m) {
		return Math.clamp(v, -m, m);
	}

	/** Sai do chão: o peito sobe primeiro e as pernas vêm penduradas. */
	void decolar() {
		tronco.empurrar(-170);
		joelhoD.empurrar(260);
		joelhoE.empurrar(380);
		pernaD.empurrar(130);
		abreD.empurrar(190);
	}

	/** Velocidades em blocos por tick, no eixo do corpo; giro em graus por tick. */
	void passo(float t, float frente, float lado, float sobe, float acelera, float aceleraLado, float puxaY, float giro) {
		float total = (float) Math.sqrt(frente * frente + lado * lado + sobe * sobe);
		float k = faixa(total, 0.4f, 1.0f) * faixa(Math.max(frente, Math.abs(sobe)), 0.2f, 0.7f);
		float elevacao = total < 0.05f ? 0 : (float) Math.toDegrees(Math.asin(Math.clamp(sobe / total, -1f, 1f)));
		float arrasto = Math.clamp(frente * 36 + acelera * 290, -52f, 46f);

		// Tronco: respira, balança e puxa o resto
		inclina.passo(entre(k, -5 + limite(frente * 34, 20) + onda(t, 0.061f, 0.037f, 0) * 3.4f, 46 - elevacao * 0.6f + onda(t, 0.105f, 0.063f, 1) * 4) + limite(acelera * 230, 34), 5.4f, 0.52f);
		rola.passo(limite(giro * (1.6f + 2.5f * k) + lado * 30 + aceleraLado * 180, 38) + onda(t, 0.047f, 0.031f, 1) * 4.5f, 4.8f, 0.5f);
		torce.passo(onda(t, 0.038f, 0.024f, 3) * entre(k, 10, 6) + limite(giro * 1.6f, 22), 4.2f, 0.55f);
		altura.passo(onda(t, 0.058f, 0.035f, 2) * entre(k, 2.7f, 1.2f), 3.8f, 0.8f);
		tronco.passo(entre(k, -4 + onda(t, 0.061f, 0.037f, -0.9f) * 7, -13 + onda(t, 0.105f, 0.063f, 0) * 8) + limite(puxaY * 90 - acelera * 200, 28), 6.2f, 0.42f);
		cabeca.passo(onda(t, 0.033f, 0.052f, 5) * 3.5f - rola.x * 0.35f, 5, 0.6f);

		// Braço solto: fica para trás no arranque, passa da frente na freada
		bracoD.passo(entre(k, -7 + arrasto + onda(t, 0.067f, 0.041f, 3) * 9, 30 + limite(acelera * 260, 60) + onda(t, 0.17f, 0.11f, 0) * 9), 4.1f, 0.38f);
		abreD.passo(entre(k, 16, 17) + Math.clamp(-sobe * 46, -12f, 44f) + Math.max(0, giro) * 3.2f + Math.max(0, -acelera) * 230 + onda(t, 0.052f, 0.083f, 1) * 6, 4.3f, 0.4f);
		cotD.passo(entre(k, 28, 24) + onda(t, 0.063f, 0.039f, 1.9f) * 12 + Math.max(0, -acelera) * 240, 4.6f, 0.45f);
		// Mão no bolso: o ombro acompanha o tronco
		bracoE.passo(16 - tronco.x * 0.35f + onda(t, 0.061f, 0.037f, -1.4f) * 3.5f, 6, 0.6f);
		abreE.passo(-18 - Math.max(0, -giro) * 1.2f + onda(t, 0.049f, 0.03f, 2) * 2.5f, 6, 0.6f);
		cotE.passo(51 + tronco.x * 0.4f, 6, 0.6f);

		// De tempos em tempos ele troca a perna que fica dobrada
		float troca = faixa(seno(t * 0.034f), -0.45f, 0.45f), bate = t * 0.24f;
		pernaD.passo(entre(k, entre(troca, 6, -27) + arrasto * 0.6f + onda(t, 0.055f, 0.036f, 2) * 6, 10 + seno(bate) * 8 + arrasto * 0.15f), 3.9f, 0.36f);
		pernaE.passo(entre(k, entre(troca, -27, 6) + arrasto * 0.75f + onda(t, 0.05f, 0.033f, 4) * 6, -7 + seno(bate + 2.4f) * 8 + arrasto * 0.15f), 3.6f, 0.36f);
		// O joelho responde depois da coxa: a onda desce pela perna
		float solta = Math.clamp(-sobe * 40, -26f, 30f) + Math.max(0, frente) * 20 * (1 - k);
		joelhoD.passo(Math.max(3, entre(k, entre(troca, 9, 55) + onda(t, 0.055f, 0.036f, 0.8f) * 8 + solta, 24 + seno(bate - 1.2f) * 13)), 4.3f, 0.38f);
		joelhoE.passo(Math.max(3, entre(k, entre(troca, 55, 9) + onda(t, 0.05f, 0.033f, 2.8f) * 8 + solta, 42 + seno(bate + 1.2f) * 14)), 4, 0.38f);
		// Nas curvas as pernas escapam para fora
		quadril.passo(limite(-giro * 2.6f - aceleraLado * 190 - lado * 16, 26) + onda(t, 0.041f, 0.027f, 0) * 3.5f, 3.4f, 0.34f);
	}
}
