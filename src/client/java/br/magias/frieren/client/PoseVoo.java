package br.magias.frieren.client;

import com.zigythebird.playeranimcore.animation.AnimationData;
import com.zigythebird.playeranimcore.animation.layered.IAnimation;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;

import br.magias.frieren.Anexos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Pose de voo calculada, sem animação em loop. Cada parte do corpo é puxada por uma mola na direção
 * que a física do voo pede (velocidade, aceleração, curva, subida), então nada recomeça nem dá tranco.
 */
final class PoseVoo implements IAnimation {
	/** Mola amortecida: segue o alvo com peso e um pouco de sobra. */
	static final class Mola {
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

	private final Player p;
	private final Mola inclina = new Mola(), rola = new Mola(), altura = new Mola(), torce = new Mola();
	private final Mola bracoD = new Mola(), bracoE = new Mola(), abreD = new Mola(), abreE = new Mola(), cotD = new Mola(), cotE = new Mola();
	private final Mola pernaD = new Mola(), pernaE = new Mola(), joelhoD = new Mola(), joelhoE = new Mola(), cajado = new Mola(), tronco = new Mola();
	private float peso, pesoAntes, parcial, yawAntes, giro;
	private Vec3 velocidade = Vec3.ZERO;
	private Vec3 aceleracao = Vec3.ZERO;
	/** 0 = voo da maga, 1 = voo do Ilimitado. Troca só com o corpo no chão. */
	private boolean ilimitado;
	private boolean voava;
	private int idade;

	PoseVoo(Player p) {
		this.p = p;
	}

	private static float onda(float t, float a, float b, float fase) {
		// Duas ondas de períodos que não combinam: a respiração nunca se repete igual
		return Mth.sin(t * a + fase) * 0.65f + Mth.sin(t * b + fase * 2.3f) * 0.35f;
	}

	private static float faixa(float v, float de, float ate) {
		float t = Math.clamp((v - de) / (ate - de), 0f, 1f);
		return t * t * (3 - 2 * t);
	}

	/** Chamado uma vez por tick do cliente. */
	void passo() {
		idade++;
		boolean voando = Anexos.tem(p, Anexos.VOANDO);
		pesoAntes = peso;
		peso = Math.clamp(peso + (voando ? 0.14f : -0.09f), 0f, 1f);
		Vec3 agora = new Vec3(p.getX() - p.xo, p.getY() - p.yo, p.getZ() - p.zo);
		Vec3 suave = velocidade.lerp(agora, 0.45);
		aceleracao = aceleracao.lerp(suave.subtract(velocidade), 0.4);
		velocidade = suave;
		float volta = Mth.wrapDegrees(p.getYRot() - yawAntes);
		yawAntes = p.getYRot();
		giro += (Math.clamp(volta, -25f, 25f) - giro) * 0.3f;
		if (voando && !voava) ilimitado = Anexos.tem(p, Anexos.VOO_ILIMITADO);
		if (voando && !voava && ilimitado) {
			// Sobe reto, sem esforço: só as pernas ficam para trás por um instante
			joelhoE.empurrar(210);
			pernaD.empurrar(90);
			tronco.empurrar(-60);
		} else if (voando && !voava) {
			// Decolagem: encolhe e estica
			inclina.empurrar(-160);
			joelhoD.empurrar(520);
			joelhoE.empurrar(430);
			abreD.empurrar(260);
			abreE.empurrar(-260);
		} else if (!voando && voava) {
			joelhoD.empurrar(380);
			joelhoE.empurrar(340);
			tronco.empurrar(150);
		}
		voava = voando;
		if (peso <= 0 && !voando) return;
		// No voo o corpo segue a mira de perto; no chão o jogo deixa ele atrasar até 50 graus
		if (voando) p.yBodyRot = Mth.rotLerp(0.55f, p.yBodyRotO, p.getYRot());

		double y = Math.toRadians(p.getYRot());
		Vec3 frenteV = new Vec3(-Math.sin(y), 0, Math.cos(y));
		Vec3 ladoV = new Vec3(-Math.cos(y), 0, -Math.sin(y));
		float frente = (float) velocidade.dot(frenteV);
		float lado = (float) velocidade.dot(ladoV);
		float sobe = (float) velocidade.y;
		float total = (float) velocidade.length();
		float acelera = (float) aceleracao.dot(frenteV);
		float aceleraLado = (float) aceleracao.dot(ladoV);
		float puxaY = (float) aceleracao.y;
		// 0 = pairando, 1 = deitado no voo rápido. Contínuo, sem trocar de estado
		float k = faixa(total, 0.42f, 1.05f) * faixa(Math.max(frente, Math.abs(sobe)), 0.2f, 0.7f);
		float t = idade;

		if (ilimitado) {
			passoIlimitado(t, frente, lado, sobe, total, acelera, aceleraLado, puxaY);
			return;
		}
		float elevacao = total < 0.05f ? 0 : (float) Math.toDegrees(Math.asin(Math.clamp(sobe / total, -1f, 1f)));
		float devagar = 3 + Math.clamp(frente * 62, -20f, 34f) + acelera * 210 + onda(t, 0.061f, 0.037f, 0) * 1.6f;
		float deitado = 78 - elevacao * 0.92f + acelera * 60;
		float lean = Mth.lerp(k, devagar, Math.clamp(deitado, -4f, 150f));
		inclina.passo(lean, 6.5f, 0.82f);
		rola.passo(Math.clamp(giro * (2.2f + 3.4f * k) + lado * 34 + aceleraLado * 160, -58f, 58f) + onda(t, 0.043f, 0.071f, 1) * (1 - k) * 1.5f, 5.5f, 0.75f);
		torce.passo(Math.clamp(giro * 1.5f, -20f, 20f) * (1 - k), 6f, 0.8f);
		altura.passo(onda(t, 0.074f, 0.047f, 2) * (1 - k) * 0.7f + 2 * k, 5f, 0.9f);
		tronco.passo(Math.clamp(-acelera * 130 + puxaY * 60, -22f, 22f) + (1 - k) * 2, 7f, 0.6f);

		// Os braços ficam para trás do movimento, como se tivessem peso; na freada vão para a frente
		float arrasto = Math.clamp(frente * 34 + acelera * 260, -46f, 40f);
		float cai = Math.clamp(-sobe * 55, -30f, 60f);
		bracoD.passo(Mth.lerp(k, -9 + arrasto + onda(t, 0.067f, 0.041f, 3) * 5, 17 + onda(t, 0.31f, 0.19f, 0) * 2.2f), 5.2f, 0.55f);
		bracoE.passo(Mth.lerp(k, -5 + arrasto * 1.1f + onda(t, 0.059f, 0.045f, 5) * 6, 21 + onda(t, 0.29f, 0.21f, 2) * 2.6f), 4.7f, 0.52f);
		abreD.passo(Mth.lerp(k, 13 + cai + onda(t, 0.052f, 0.083f, 1) * 3 + Math.max(0, -acelera) * 220, 9 + Math.max(0, giro) * 2.4f), 5.4f, 0.6f);
		abreE.passo(-Mth.lerp(k, 17 + cai + onda(t, 0.048f, 0.079f, 4) * 3.5f + Math.max(0, -acelera) * 240, 11 + Math.max(0, -giro) * 2.4f), 5f, 0.58f);
		cotD.passo(Mth.lerp(k, 24 + onda(t, 0.063f, 0.039f, 2) * 6 + Math.max(0, -acelera) * 260, 12), 6f, 0.6f);
		cotE.passo(Mth.lerp(k, 34 + onda(t, 0.057f, 0.044f, 0) * 7 + Math.max(0, -acelera) * 280, 16), 5.6f, 0.58f);

		// Pernas: uma mais recolhida que a outra ao pairar; juntas e soltas no voo rápido
		float bate = onda(t, 0.36f, 0.23f, 0);
		pernaD.passo(Mth.lerp(k, -20 + arrasto * 0.55f + onda(t, 0.055f, 0.036f, 2) * 3.5f, 5 + bate * 4.5f), 4.8f, 0.55f);
		pernaE.passo(Mth.lerp(k, 4 + arrasto * 0.75f + onda(t, 0.05f, 0.033f, 4) * 4, 3 - bate * 4.5f), 4.4f, 0.52f);
		joelhoD.passo(Mth.lerp(k, 46 + onda(t, 0.049f, 0.068f, 1) * 5 - Math.max(0, sobe) * 40, 9 + Math.max(0, bate) * 9), 5.6f, 0.55f);
		joelhoE.passo(Mth.lerp(k, 17 + onda(t, 0.053f, 0.031f, 3) * 5 + Math.max(0, frente) * 26, 7 + Math.max(0, -bate) * 9), 5.2f, 0.55f);
		cajado.passo(Mth.lerp(k, 8, -52), 6f, 0.8f);
	}

	/**
	 * Voo do Ilimitado. Parado, fica em pé no ar com uma mão no bolso e um joelho solto. Em velocidade, estende
	 * a mão direita e é puxado por ela, com o corpo inclinado e nunca deitado.
	 */
	private void passoIlimitado(float t, float frente, float lado, float sobe, float total, float acelera, float aceleraLado, float puxaY) {
		float k = faixa(total, 0.4f, 1.0f) * faixa(Math.max(frente, Math.abs(sobe)), 0.2f, 0.7f);
		float elevacao = total < 0.05f ? 0 : (float) Math.toDegrees(Math.asin(Math.clamp(sobe / total, -1f, 1f)));
		float devagar = -5 + Math.clamp(frente * 30, -12f, 16f) + acelera * 90 + onda(t, 0.047f, 0.029f, 0) * 1.8f;
		float lean = Mth.lerp(k, devagar, Math.clamp(46 - elevacao * 0.55f + acelera * 40, 2f, 88f));
		inclina.passo(lean, 5.2f, 0.9f);
		rola.passo(Math.clamp(giro * (1.1f + 2.4f * k) + lado * 20 + aceleraLado * 80, -34f, 34f) + onda(t, 0.033f, 0.057f, 1) * (1 - k) * 2, 4.6f, 0.85f);
		torce.passo(Mth.lerp(k, -9 + Math.clamp(giro, -12f, 12f), -14), 5f, 0.9f);
		altura.passo(onda(t, 0.055f, 0.034f, 2) * (1 - k) * 1.7f + k, 4f, 0.95f);
		tronco.passo(Mth.lerp(k, -5 + onda(t, 0.041f, 0.026f, 4) * 1.5f, 4) + Math.clamp(-acelera * 60 + puxaY * 30, -10f, 10f), 5.5f, 0.75f);

		// Mão direita: solta ao lado do corpo, ou esticada para onde ele vai
		bracoD.passo(Mth.lerp(k, -11 + frente * 14 + onda(t, 0.05f, 0.031f, 3) * 5, -(94 + inclina.x) + onda(t, 0.21f, 0.13f, 0) * 1.4f), 6.5f, 0.75f);
		abreD.passo(Mth.lerp(k, 17 + Math.clamp(-sobe * 24, -8f, 26f) + onda(t, 0.044f, 0.027f, 1) * 3, 4), 5.4f, 0.75f);
		cotD.passo(Mth.lerp(k, 27 + onda(t, 0.039f, 0.053f, 2) * 6, 5), 6f, 0.75f);
		// Mão esquerda no bolso o tempo todo
		bracoE.passo(Mth.lerp(k, 15, 21) + onda(t, 0.055f, 0.034f, 2) * 1.2f, 6f, 0.9f);
		abreE.passo(-17, 6f, 0.9f);
		cotE.passo(Mth.lerp(k, 50, 58), 6f, 0.9f);

		float bate = onda(t, 0.17f, 0.11f, 0);
		pernaD.passo(Mth.lerp(k, 5 + frente * 16 + onda(t, 0.043f, 0.028f, 2) * 3, 13 + bate * 3), 4.4f, 0.7f);
		joelhoD.passo(Mth.lerp(k, 9 + onda(t, 0.037f, 0.051f, 1) * 4, 17 + bate * 4), 5f, 0.7f);
		pernaE.passo(Mth.lerp(k, -25 + frente * 10 + onda(t, 0.04f, 0.026f, 4) * 4, -13 - bate * 3), 4.2f, 0.7f);
		joelhoE.passo(Mth.lerp(k, 54 + onda(t, 0.045f, 0.03f, 3) * 5, 62), 4.8f, 0.7f);
		cajado.passo(0, 6f, 0.9f);
	}

	@Override
	public void setupAnim(AnimationData dados) {
		parcial = dados.getPartialTick();
	}

	@Override
	public boolean isActive() {
		return peso > 0 || pesoAntes > 0;
	}

	@Override
	public void get3DTransform(PlayerAnimBone osso) {
		float w = Mth.lerp(parcial, pesoAntes, peso);
		w = w * w * (3 - 2 * w);
		if (w <= 0) return;
		PlayerAnimBone q = new PlayerAnimBone(osso);
		float g = Mth.DEG_TO_RAD;
		float lean = inclina.em(parcial);
		switch (osso.getName()) {
			case "body" -> {
				q.rotation.set(lean * g, -torce.em(parcial) * g, -rola.em(parcial) * g);
				// torce e rola já vêm suavizados pelas molas
				q.position.set(0, altura.em(parcial), 0);
			}
			case "torso" -> {
				q.rotation.set(tronco.em(parcial) * 0.35f * g, 0, 0);
				q.bend = tronco.em(parcial) * 0.7f * g;
			}
			case "head" -> {
				// A cabeça continua olhando para onde o jogador olha
				float olhar = p.getViewXRot(parcial);
				q.rotation.x = Math.clamp(olhar - lean, -84f, 70f) * g;
				q.rotation.z = rola.em(parcial) * 0.35f * g;
			}
			case "right_arm" -> {
				q.rotation.set(bracoD.em(parcial) * g, (ilimitado ? -7 : -3) * g, abreD.em(parcial) * g);
				q.position.set(0, 0, 0);
				q.bend = COTOVELO * cotD.em(parcial) * g;
			}
			case "left_arm" -> {
				q.rotation.set(bracoE.em(parcial) * g, (ilimitado ? 34 : 3) * g, abreE.em(parcial) * g);
				q.position.set(0, 0, 0);
				q.bend = COTOVELO * cotE.em(parcial) * g;
			}
			case "right_leg" -> {
				q.rotation.set(pernaD.em(parcial) * g, 0, 3 * g);
				q.position.set(0, 0, 0);
				q.bend = JOELHO * joelhoD.em(parcial) * g;
			}
			case "left_leg" -> {
				q.rotation.set(pernaE.em(parcial) * g, 0, -3 * g);
				q.position.set(0, 0, 0);
				q.bend = JOELHO * joelhoE.em(parcial) * g;
			}
			case "right_item" -> q.rotation.x += cajado.em(parcial) * g;
			default -> {
				return;
			}
		}
		osso.scale(1 - w).add(q.scale(w));
	}

	/** Sentido natural de dobra na Bendable Cuboids. */
	static final float COTOVELO = -1;
	static final float JOELHO = 1;
}
