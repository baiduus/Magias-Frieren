package br.magias.frieren.client;

import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zigythebird.bendable_cuboids.impl.compatibility.PlayerBendHelper;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Mãos com dedos na ponta dos braços, com a pele do próprio jogador, enquanto uma técnica ou a guarda está no corpo. */
public final class Maos {
	/** Recebe cada face da mão. dedo 0 é a palma, 1 a 4 os dedos (4 também o polegar), 5 as unhas. */
	interface Face {
		void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, Vec3 n, int dedo, int parte);
	}

	private static final class Estado {
		String nome = "";
		int t;
		float peso, pesoAntes;
		float[] d = Dedos.em("", true, 0), e = Dedos.em("", false, 0), dAntes = d, eAntes = e;
	}

	private static final Map<Integer, Estado> ESTADOS = new HashMap<>();
	private static final float[] SEGURA = {0.85f, 0.8f, 0.8f, 0.82f, 0.85f, 0, 0, 0, 0};

	private Maos() {
	}

	/** Uma animação nova começou. */
	static void tocar(int id, String nome) {
		Estado m = ESTADOS.computeIfAbsent(id, k -> new Estado());
		m.nome = nome;
		m.t = 0;
	}

	/** Chamado a cada tick. nome vazio: as mãos relaxam e somem no braço. */
	static void passo(Player p, boolean ativa, String guarda) {
		Estado m = ESTADOS.get(p.getId());
		if (m == null) {
			if (guarda.isEmpty()) return;
			m = ESTADOS.computeIfAbsent(p.getId(), k -> new Estado());
		}
		m.t++;
		boolean mostra = ativa || !guarda.isEmpty();
		m.pesoAntes = m.peso;
		m.peso = Math.clamp(m.peso + (mostra ? 0.4f : -0.2f), 0f, 1f);
		m.dAntes = m.d;
		m.eAntes = m.e;
		if (mostra) {
			String n = ativa ? m.nome : guarda;
			m.d = aproximar(m.d, p.getItemInHand(mao(p, HumanoidArm.RIGHT)).isEmpty() ? Dedos.em(n, true, m.t) : SEGURA);
			m.e = aproximar(m.e, p.getItemInHand(mao(p, HumanoidArm.LEFT)).isEmpty() ? Dedos.em(n, false, m.t) : SEGURA);
		}
	}

	private static net.minecraft.world.InteractionHand mao(Player p, HumanoidArm braco) {
		return p.getMainArm() == braco ? net.minecraft.world.InteractionHand.MAIN_HAND : net.minecraft.world.InteractionHand.OFF_HAND;
	}

	private static float[] aproximar(float[] a, float[] b) {
		float[] o = new float[a.length];
		for (int i = 0; i < o.length; i++) o[i] = a[i] + (b[i] - a[i]) * 0.7f;
		return o;
	}

	static void limpar() {
		ESTADOS.clear();
	}

	/** Chamado logo depois de o modelo receber a pose, nas duas câmeras. */
	public static void desenhar(AvatarRenderState s, HumanoidModel<?> modelo, Identifier pele, PoseStack ps, SubmitNodeCollector c) {
		Estado m = ESTADOS.get(s.id);
		if (m == null || s.isInvisible) return;
		float pt = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float w = m.pesoAntes + (m.peso - m.pesoAntes) * pt;
		if (w <= 0.02f) return;
		w = w * w * (3 - 2 * w);
		double fino = "SLIM".equalsIgnoreCase(String.valueOf(s.skin.model())) ? 0.5 : 0;
		int luz = s.lightCoords, tinta = LivingEntityRenderer.getOverlayCoords(s, 0);
		for (int lado = 1; lado >= -1; lado -= 2) {
			ModelPart braco = lado > 0 ? modelo.rightArm : modelo.leftArm;
			if (!braco.visible) continue;
			float[] a = lado > 0 ? m.dAntes : m.eAntes, b = lado > 0 ? m.d : m.e, o = new float[Dedos.NUMEROS];
			for (int i = 0; i < o.length; i++) o[i] = a[i] + (b[i] - a[i]) * pt;
			ps.pushPose();
			braco.translateAndRotate(ps);
			PlayerBendHelper.applyBendToMatrix(ps, braco);
			ps.translate(-lado * (1 - fino) / 16, 10.0 / 16, 0);
			float e = w / 16;
			ps.scale(e * (fino > 0 ? 0.88f : 1), e, e);
			// Base da mão na textura do jogador: a face de baixo de cada braço
			int qual = lado, u0 = lado > 0 ? 48 : 40, v0 = lado > 0 ? 16 : 48, larg = fino > 0 ? 3 : 4, u1 = fino > 0 ? u0 - 1 : u0;
			c.submitCustomGeometry(ps, RenderTypes.entityCutout(pele), (pose, vc) -> Dedos.montar(o, qual, (p0, p1, p2, p3, n, dedo, parte) -> {
				int coluna = dedo == 0 ? 1 : dedo == 5 ? 1 : (dedo - 1) % larg;
				float u = (u1 + coluna + 0.5f) / 64, v = (v0 + (dedo == 0 ? 1 : 1 + parte % 2) + 0.5f) / 64;
				// Um tom por falange, para os dedos se lerem de longe; as unhas são mais claras
				int k = dedo == 5 ? 255 : dedo == 0 ? 246 - parte * 6 : 250 - parte * 9 - (dedo % 2) * 9, cor = 0xFF000000 | k << 16 | k << 8 | k;
				Vec3[] q = {p0, p1, p2, p3};
				for (Vec3 x : q) vc.addVertex(pose, (float) x.x, (float) x.y, (float) x.z).setColor(cor).setUv(u, v).setOverlay(tinta).setLight(luz).setNormal(pose, (float) n.x, (float) n.y, (float) n.z);
			}));
			ps.popPose();
		}
	}
}
