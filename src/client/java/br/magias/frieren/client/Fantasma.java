package br.magias.frieren.client;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;

import com.mojang.blaze3d.vertex.PoseStack;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * A imagem de uma criatura ou jogador, congelada na pose em que estava. Usa o próprio modelo do jogo, então serve
 * para qualquer mob, até de outros mods: um coletor falso recebe o desenho e o repinta translúcido e aceso.
 */
@SuppressWarnings({"rawtypes", "unchecked"})
final class Fantasma {
	private static final int ACESO = 0xF000F0;
	private final EntityRenderer desenhista;
	private final EntityRenderState estado;

	private Fantasma(EntityRenderer desenhista, EntityRenderState estado) {
		this.desenhista = desenhista;
		this.estado = estado;
	}

	/** Fotografa a entidade agora. Devolve null se ela não existir mais ou não puder ser desenhada. */
	static Fantasma de(int id) {
		Minecraft mc = Minecraft.getInstance();
		Entity e = mc.level == null ? null : mc.level.getEntity(id);
		if (e == null) return null;
		try {
			EntityRenderer r = mc.getEntityRenderDispatcher().getRenderer(e);
			EntityRenderState s = r.createRenderState(e, 1);
			s.nameTag = null;
			s.scoreText = null;
			s.leashStates = null;
			s.displayFireAnimation = false;
			s.isInvisible = false;
			s.outlineColor = EntityRenderState.NO_OUTLINE;
			s.lightCoords = ACESO;
			if (s instanceof LivingEntityRenderState v) {
				v.hasRedOverlay = false;
				v.deathTime = 0;
			}
			return new Fantasma(r, s);
		} catch (RuntimeException falha) {
			return null;
		}
	}

	/** Desenha a imagem com os pés em pos, tombada em graus na direção dada. A cor tinge a textura. */
	void desenhar(LevelSubmitContext ctx, Vec3 pos, Vec3 dir, double tombo, float escala, int cor, float alfa) {
		if (alfa <= 0.02f) return;
		Vec3 cam = ctx.levelState().cameraRenderState.pos;
		PoseStack ps = ctx.poseStack();
		ps.pushPose();
		ps.translate(pos.x - cam.x, pos.y - cam.y, pos.z - cam.z);
		if (tombo != 0) ps.mulPose(new org.joml.Quaternionf().rotationAxis((float) Math.toRadians(tombo), (float) dir.z, 0, (float) -dir.x));
		ps.scale(escala, escala, escala);
		try {
			desenhista.submit(estado, ps, coletor(ctx.submitNodeCollector(), cor, alfa), ctx.levelState().cameraRenderState);
		} catch (RuntimeException falha) {
			// Um modelo estranho de outro mod não pode derrubar o jogo: a alma só não aparece
		} finally {
			ps.popPose();
		}
	}

	private Identifier textura() {
		return desenhista instanceof LivingEntityRenderer l && estado instanceof LivingEntityRenderState s ? l.getTextureLocation(s) : null;
	}

	private SubmitNodeCollector coletor(SubmitNodeCollector real, int cor, float alfa) {
		Identifier textura = textura();
		boolean[] corpo = {false};
		InvocationHandler h = (proxy, metodo, a) -> {
			String n = metodo.getName();
			if (n.equals("order")) return proxy;
			if (metodo.isDefault()) return InvocationHandler.invokeDefault(proxy, metodo, a);
			if (n.equals("submitModel")) {
				boolean primeiro = !corpo[0];
				corpo[0] = true;
				if (primeiro && textura != null) pintar(real.order(1), a, RenderTypes.entityTranslucentEmissive(textura), Pincel.cor(cor, alfa));
				// Brilho por cima: o contorno inteiro acende. Armadura e outras camadas entram só com ele
				pintar(real.order(2), a, Tintas.LUZ, Pincel.cor(cor, alfa * (primeiro ? 0.16f : 0.1f)));
				return null;
			}
			// hashCode, equals e toString do próprio proxy; o resto (sombra, nome, itens) fica de fora
			return switch (n) {
				case "hashCode" -> System.identityHashCode(proxy);
				case "equals" -> proxy == a[0];
				case "toString" -> "Fantasma";
				default -> null;
			};
		};
		return (SubmitNodeCollector) Proxy.newProxyInstance(Fantasma.class.getClassLoader(), new Class<?>[] {SubmitNodeCollector.class}, h);
	}

	private static void pintar(OrderedSubmitNodeCollector real, Object[] a, RenderType tipo, int argb) {
		real.submitModel((Model) a[0], a[1], (PoseStack) a[2], tipo, ACESO, OverlayTexture.NO_OVERLAY, argb, (UvMapping) a[7], 0);
	}
}
