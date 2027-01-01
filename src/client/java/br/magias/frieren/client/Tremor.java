package br.magias.frieren.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;

/**
 * Tremor de câmera por acúmulo de impacto, e clarões de tela. Um golpe mexe no máximo 1,5 grau e por 6 ticks; as opções do jogo
 * "Efeitos de distorção" e "Ocultar clarões de raios" também valem aqui.
 */
public final class Tremor {
	private static float trauma;
	private static float clarao;
	private static int claraoCor;
	private static float quadro;
	private static float raiz;
	private static float vinheta;
	private static int vinhetaCor;

	private Tremor() {
	}

	private static boolean calmo() {
		return Minecraft.getInstance().options.hideLightningFlash().get();
	}

	/** Força de 0 a 1, que diminui com a distância até o impacto. */
	static void bater(Vec3 onde, double forca, double alcance) {
		var p = Minecraft.getInstance().player;
		if (p == null) return;
		double perto = Math.max(0, 1 - onde.distanceTo(p.getEyePosition()) / alcance);
		trauma = (float) Math.min(1, trauma + forca * perto);
	}

	static void clarear(Vec3 onde, int cor, float forca, double alcance) {
		var p = Minecraft.getInstance().player;
		if (p == null) return;
		if (calmo()) forca *= 0.25f;
		float f = (float) (forca * Math.max(0, 1 - onde.distanceTo(p.getEyePosition()) / alcance));
		if (f > clarao) {
			clarao = f;
			claraoCor = cor;
		}
	}

	/** Quadro de impacto preto e branco, usado no Kokusen. */
	static void impacto(Vec3 onde) {
		impacto(onde, 14);
	}

	static void impacto(Vec3 onde, double alcance) {
		var p = Minecraft.getInstance().player;
		if (p != null && !calmo() && onde.distanceTo(p.getEyePosition()) < alcance && quadro <= 0) {
			quadro = 1.05f;
			raiz = p.getRandom().nextFloat() * 360;
		}
	}

	static void vinheta(int cor, float forca) {
		vinhetaCor = cor;
		vinheta = Math.max(vinheta, forca);
	}

	static void tick() {
		trauma = Math.max(0, trauma - 0.17f);
		clarao = Math.max(0, clarao - 0.09f);
		quadro = Math.max(0, quadro - 0.28f);
		vinheta = Math.max(0, vinheta - 0.05f);
	}

	static float clarao() {
		return clarao;
	}

	static int corClarao() {
		return claraoCor;
	}

	static float quadro() {
		return quadro;
	}

	static float giroQuadro() {
		return raiz;
	}

	static float vinheta() {
		return vinheta;
	}

	static int corVinheta() {
		return vinhetaCor;
	}

	/** Deslocamento em graus: eixo 0 = horizontal, 1 = vertical. */
	public static float angulo(int eixo) {
		if (trauma <= 0) return 0;
		float t = (Util.getMillis() % 100000) / 1000f;
		float s = trauma * (eixo == 0 ? 1.5f : 1.2f) * Minecraft.getInstance().options.screenEffectScale().get().floatValue();
		return s * (Mth.sin(t * 41 + eixo * 17) * 0.6f + Mth.sin(t * 67 + eixo * 5) * 0.4f);
	}
}
