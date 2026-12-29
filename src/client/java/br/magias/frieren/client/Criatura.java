package br.magias.frieren.client;

import java.util.function.Function;

import br.magias.frieren.Criaturas;
import br.magias.frieren.MagiasFrieren;
import br.magias.frieren.Shikigami;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** Modelos originais das criaturas de sombra, com movimento calculado. */
final class Criatura {
	static final class Estado extends LivingEntityRenderState {
		float ataque;
		int variante;
	}

	private static final ModelLayerLocation LOBO = camada("lobo_de_sombra");
	private static final ModelLayerLocation AVE = camada("ave_do_trovao");
	private static final ModelLayerLocation COLOSSO = camada("colosso_de_sombra");

	private Criatura() {
	}

	private static ModelLayerLocation camada(String n) {
		return new ModelLayerLocation(MagiasFrieren.id(n), "main");
	}

	static void iniciar() {
		ModelLayerRegistry.registerModelLayer(LOBO, Lobo::malha);
		ModelLayerRegistry.registerModelLayer(AVE, Ave::malha);
		ModelLayerRegistry.registerModelLayer(COLOSSO, Colosso::malha);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, Criaturas.LOBO, c -> new Desenhista(c, new Lobo(c.bakeLayer(LOBO)), 0.6f, e -> e.variante == 0 ? "lobo_claro" : "lobo_escuro"));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, Criaturas.AVE, c -> new Desenhista(c, new Ave(c.bakeLayer(AVE)), 0.7f, e -> "ave_do_trovao"));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, Criaturas.COLOSSO, c -> new Desenhista(c, new Colosso(c.bakeLayer(COLOSSO)), 1.4f, e -> "colosso_de_sombra"));
	}

	private static final class Desenhista extends MobRenderer<Shikigami, Estado, EntityModel<Estado>> {
		private final Function<Estado, String> textura;

		Desenhista(EntityRendererProvider.Context c, EntityModel<Estado> modelo, float sombra, Function<Estado, String> textura) {
			super(c, modelo, sombra);
			this.textura = textura;
		}

		@Override
		public Estado createRenderState() {
			return new Estado();
		}

		@Override
		public void extractRenderState(Shikigami e, Estado s, float pt) {
			super.extractRenderState(e, s, pt);
			s.ataque = Mth.lerp(pt, e.ataqueAntes, e.ataque) / 10f;
			s.variante = e.variante();
		}

		@Override
		public Identifier getTextureLocation(Estado s) {
			return MagiasFrieren.id("textures/entity/" + textura.apply(s) + ".png");
		}
	}

	private static CubeListBuilder cubo(int u, int v) {
		return CubeListBuilder.create().texOffs(u, v);
	}

	/** Lobo esguio, de focinho longo e pelo em pontas. */
	private static final class Lobo extends EntityModel<Estado> {
		private final ModelPart corpo, cabeca, boca, rabo, rabo2;
		private final ModelPart[] pernas = new ModelPart[4];
		private final ModelPart[] patas = new ModelPart[4];

		Lobo(ModelPart r) {
			super(r);
			corpo = r.getChild("corpo");
			cabeca = corpo.getChild("cabeca");
			boca = cabeca.getChild("boca");
			rabo = corpo.getChild("rabo");
			rabo2 = rabo.getChild("rabo2");
			for (int i = 0; i < 4; i++) {
				pernas[i] = corpo.getChild("perna" + i);
				patas[i] = pernas[i].getChild("pata");
			}
		}

		static LayerDefinition malha() {
			MeshDefinition m = new MeshDefinition();
			PartDefinition corpo = m.getRoot().addOrReplaceChild("corpo", cubo(0, 0).addBox(-4, -4.5f, -9, 8, 9, 9).texOffs(0, 20).addBox(-3, -3.5f, 0, 6, 7, 10)
					.texOffs(36, 0).addBox(-1, -7, -8, 2, 3, 7).texOffs(36, 12).addBox(-0.5f, -5.5f, 0, 1, 3, 8)
					.texOffs(0, 74).addBox(-5, -5.5f, -8, 10, 9, 5).texOffs(32, 74).addBox(-3, 3, -8, 6, 3, 5), PartPose.offset(0, 10, 0));
			PartDefinition cab = corpo.addOrReplaceChild("cabeca", cubo(60, 0).addBox(-3.5f, -4, -6, 7, 7, 6).texOffs(60, 16).addBox(-1.5f, -1, -12, 3, 2.5f, 6)
					.texOffs(88, 0).addBox(-3.5f, -8, -3, 2, 5, 1).texOffs(88, 8).addBox(1.5f, -8, -3, 2, 5, 1)
					.texOffs(120, 120).addBox(-3, -2, -6.1f, 1.6f, 0.9f, 0.2f).texOffs(120, 120).addBox(1.4f, -2, -6.1f, 1.6f, 0.9f, 0.2f), PartPose.offset(0, -3, -8));
			cab.addOrReplaceChild("boca", cubo(60, 28).addBox(-1.3f, 0, -5.5f, 2.6f, 1.2f, 5.5f), PartPose.offset(0, 1.6f, -6));
			PartDefinition rabo = corpo.addOrReplaceChild("rabo", cubo(0, 40).addBox(-1.5f, -1.5f, 0, 3, 3, 8), PartPose.offset(0, -2, 9.5f));
			rabo.addOrReplaceChild("rabo2", cubo(24, 40).addBox(-1, -1, 0, 2, 2, 8), PartPose.offset(0, 0, 7.5f));
			for (int i = 0; i < 4; i++) {
				boolean tras = i > 1;
				float x = i % 2 == 0 ? -2.6f : 2.6f;
				PartDefinition p = corpo.addOrReplaceChild("perna" + i, cubo(0, 54).addBox(-1.5f, -1, -1.5f, 3, 8, 3.5f), PartPose.offset(x, 1.5f, tras ? 7.5f : -6));
				p.addOrReplaceChild("pata", cubo(16, 54).addBox(-1, 0, -1.2f, 2, 6, 2).texOffs(28, 54).addBox(-1.3f, 5, -2.4f, 2.6f, 1.5f, 3), PartPose.offset(0, 6.5f, 0.3f));
			}
			return LayerDefinition.create(m, 128, 128);
		}

		@Override
		public void setupAnim(Estado s) {
			super.setupAnim(s);
			float t = s.ageInTicks, v = Math.min(1, s.walkAnimationSpeed), a = s.walkAnimationPos * 0.62f;
			float galope = Math.clamp((v - 0.4f) * 2, 0f, 1f);
			for (int i = 0; i < 4; i++) {
				float fase = Mth.lerp(galope, i == 0 || i == 3 ? 0 : Mth.PI, i > 1 ? Mth.PI * 0.8f + (i - 2) * 0.35f : i * 0.45f);
				float o = Mth.cos(a + fase);
				pernas[i].xRot = o * 1.05f * v + (i > 1 ? 0.18f : 0.05f);
				patas[i].xRot = (i > 1 ? -0.35f : 0.1f) + Math.max(0, Mth.sin(a + fase)) * 1.15f * v;
			}
			corpo.xRot = Mth.sin(a) * 0.16f * galope;
			corpo.y = 10 + Mth.cos(a * 2) * 0.7f * v - galope * Math.abs(Mth.sin(a)) * 1.6f + Mth.sin(t * 0.09f) * 0.2f;
			cabeca.xRot = s.xRot * Mth.DEG_TO_RAD - corpo.xRot * 0.7f + Mth.sin(t * 0.07f) * 0.04f;
			cabeca.yRot = Math.clamp(s.yRot, -60f, 60f) * Mth.DEG_TO_RAD;
			rabo.xRot = -0.55f + galope * 0.45f + Mth.sin(a * 2) * 0.12f * v;
			rabo.yRot = Mth.sin(t * 0.13f) * 0.22f;
			rabo2.xRot = 0.3f + Mth.sin(a * 2 - 0.8f) * 0.2f * v;
			rabo2.yRot = Mth.sin(t * 0.13f - 0.9f) * 0.3f;
			float at = Mth.sin(s.ataque * Mth.PI);
			boca.xRot = 0.08f + at * 0.75f + Math.max(0, Mth.sin(t * 0.11f)) * 0.06f;
			cabeca.z = -8 - at * 3;
			corpo.xRot -= at * 0.25f;
		}
	}

	/** Ave de quatro segmentos por asa, que batem em onda. */
	private static final class Ave extends EntityModel<Estado> {
		private final ModelPart corpo, cabeca, cauda, pes;
		private final ModelPart[][] asas = new ModelPart[2][3];

		Ave(ModelPart r) {
			super(r);
			corpo = r.getChild("corpo");
			cabeca = corpo.getChild("cabeca");
			cauda = corpo.getChild("cauda");
			pes = corpo.getChild("pes");
			for (int l = 0; l < 2; l++) {
				asas[l][0] = corpo.getChild("asa" + l);
				asas[l][1] = asas[l][0].getChild("b");
				asas[l][2] = asas[l][1].getChild("c");
			}
		}

		static LayerDefinition malha() {
			MeshDefinition m = new MeshDefinition();
			PartDefinition corpo = m.getRoot().addOrReplaceChild("corpo", cubo(0, 0).addBox(-4, -4, -7, 8, 8, 13).texOffs(0, 24).addBox(-2.5f, 2, -5, 5, 3, 7), PartPose.offset(0, 14, 0));
			corpo.addOrReplaceChild("cabeca", cubo(44, 0).addBox(-3, -5, -5, 6, 6, 6).texOffs(44, 14).addBox(-1, -2.5f, -9.5f, 2, 2.2f, 5).texOffs(70, 0).addBox(-0.5f, -9, -3, 1, 5, 6)
					.texOffs(120, 120).addBox(-3.1f, -3.6f, -3.8f, 0.2f, 1.4f, 1.4f).texOffs(120, 120).addBox(2.9f, -3.6f, -3.8f, 0.2f, 1.4f, 1.4f), PartPose.offset(0, -2, -6));
			corpo.addOrReplaceChild("cauda", cubo(0, 36).addBox(-3.5f, -0.5f, 0, 7, 1, 11).texOffs(38, 36).addBox(-1, -1, 6, 2, 1, 9), PartPose.offset(0, -1, 5));
			corpo.addOrReplaceChild("pes", cubo(70, 14).addBox(-2.6f, 0, -1, 1.4f, 5, 1.4f).texOffs(70, 14).addBox(1.2f, 0, -1, 1.4f, 5, 1.4f).texOffs(78, 14).addBox(-3.2f, 4.5f, -3.5f, 2.6f, 1, 4).texOffs(78, 14).addBox(0.6f, 4.5f, -3.5f, 2.6f, 1, 4), PartPose.offset(0, 4, 1));
			for (int l = 0; l < 2; l++) {
				float d = l == 0 ? -1 : 1;
				PartDefinition a = corpo.addOrReplaceChild("asa" + l, cubo(0, 52).addBox(l == 0 ? -11 : 0, -0.8f, -4, 11, 1.6f, 10), PartPose.offset(d * 3.6f, -2.5f, -2));
				PartDefinition b = a.addOrReplaceChild("b", cubo(44, 52).addBox(l == 0 ? -11 : 0, -0.5f, -3.5f, 11, 1, 10.5f), PartPose.offset(d * 10.8f, 0, 0));
				b.addOrReplaceChild("c", cubo(0, 68).addBox(l == 0 ? -10 : 0, -0.4f, -2.5f, 10, 0.8f, 7.5f).texOffs(40, 68).addBox(l == 0 ? -14 : 9.5f, -0.3f, -1.5f, 4.5f, 0.6f, 4), PartPose.offset(d * 10.8f, 0, 0));
			}
			return LayerDefinition.create(m, 128, 128);
		}

		@Override
		public void setupAnim(Estado s) {
			super.setupAnim(s);
			float t = s.ageInTicks * 0.42f;
			float at = Mth.sin(s.ataque * Mth.PI);
			for (int l = 0; l < 2; l++) {
				float d = l == 0 ? 1 : -1;
				// Cada segmento atrasa um pouco em relação ao anterior
				asas[l][0].zRot = d * (Mth.sin(t) * 0.62f + 0.08f + at * 0.7f);
				asas[l][1].zRot = d * (Mth.sin(t - 0.75f) * 0.55f - 0.12f);
				asas[l][2].zRot = d * (Mth.sin(t - 1.5f) * 0.6f - 0.1f);
				asas[l][0].xRot = Mth.cos(t) * 0.16f;
				asas[l][1].yRot = d * -0.12f;
			}
			corpo.y = 14 - Mth.sin(t - 0.5f) * 1.7f;
			corpo.xRot = 0.08f + at * 0.45f;
			cabeca.xRot = s.xRot * Mth.DEG_TO_RAD - corpo.xRot;
			cabeca.yRot = Math.clamp(s.yRot, -70f, 70f) * Mth.DEG_TO_RAD;
			cauda.xRot = 0.12f + Mth.sin(t - 1) * 0.1f;
			pes.xRot = 0.55f - at * 1.3f;
		}
	}

	/** Gigante de ombros largos, sem rosto, com placas e uma lâmina no braço. */
	private static final class Colosso extends EntityModel<Estado> {
		private final ModelPart quadril, tronco, cabeca, bd, be, abd, abe, pd, pe, cd, ce;

		Colosso(ModelPart r) {
			super(r);
			quadril = r.getChild("quadril");
			tronco = quadril.getChild("tronco");
			cabeca = tronco.getChild("cabeca");
			bd = tronco.getChild("bd");
			be = tronco.getChild("be");
			abd = bd.getChild("ante");
			abe = be.getChild("ante");
			pd = quadril.getChild("pd");
			pe = quadril.getChild("pe");
			cd = pd.getChild("canela");
			ce = pe.getChild("canela");
		}

		static LayerDefinition malha() {
			MeshDefinition m = new MeshDefinition();
			PartDefinition q = m.getRoot().addOrReplaceChild("quadril", cubo(0, 0).addBox(-7, -4, -5, 14, 8, 10), PartPose.offset(0, -9, 0));
			PartDefinition t = q.addOrReplaceChild("tronco", cubo(0, 20).addBox(-11, -21, -7, 22, 15, 13).texOffs(0, 50).addBox(-8, -7, -5.5f, 16, 6, 11)
					.texOffs(72, 20).addBox(-3, -19, -7.6f, 6, 10, 1), PartPose.offset(0, -3, 0));
			t.addOrReplaceChild("cabeca", cubo(50, 0).addBox(-4, -8, -5, 8, 9, 8).texOffs(84, 0).addBox(-6, -12, -2, 2, 7, 2).texOffs(84, 0).addBox(4, -12, -2, 2, 7, 2)
					.texOffs(94, 0).addBox(-0.8f, -14, -3, 1.6f, 7, 3).texOffs(120, 120).addBox(-3, -4.5f, -5.15f, 6, 0.8f, 0.2f), PartPose.offset(0, -20, -1));
			for (int l = 0; l < 2; l++) {
				float d = l == 0 ? -1 : 1;
				PartDefinition b = t.addOrReplaceChild(l == 0 ? "bd" : "be", cubo(56, 50).addBox(-4, -3, -4, 8, 15, 8).texOffs(72, 34).addBox(-5, -5, -5, 10, 6, 10), PartPose.offset(d * 14, -17, 0));
				PartDefinition ante = b.addOrReplaceChild("ante", cubo(88, 50).addBox(-3.5f, 0, -3.5f, 7, 15, 7).texOffs(56, 74).addBox(-3, 14, -3, 6, 5, 6), PartPose.offset(0, 12, 0));
				if (l == 0) ante.addOrReplaceChild("lamina", cubo(0, 90).addBox(-0.8f, 4, -9, 1.6f, 22, 6), PartPose.offset(-3.6f, 0, 0));
				PartDefinition p = q.addOrReplaceChild(l == 0 ? "pd" : "pe", cubo(0, 68).addBox(-4, 0, -4, 8, 15, 8), PartPose.offset(d * 4.6f, 2, 0));
				p.addOrReplaceChild("canela", cubo(32, 68).addBox(-3.5f, 0, -3.5f, 7, 16, 7).texOffs(28, 92).addBox(-4, 13, -6, 8, 3, 10), PartPose.offset(0, 15, 0));
			}
			return LayerDefinition.create(m, 128, 128);
		}

		@Override
		public void setupAnim(Estado s) {
			super.setupAnim(s);
			float t = s.ageInTicks, v = Math.min(1, s.walkAnimationSpeed * 1.3f), a = s.walkAnimationPos * 0.36f;
			float o = Mth.sin(a);
			pd.xRot = o * 0.62f * v - 0.08f;
			pe.xRot = -o * 0.62f * v - 0.08f;
			cd.xRot = 0.14f + Math.max(0, Mth.cos(a)) * 0.8f * v;
			ce.xRot = 0.14f + Math.max(0, -Mth.cos(a)) * 0.8f * v;
			quadril.y = -9 + Math.abs(Mth.cos(a)) * -1.6f * v + Mth.sin(t * 0.05f) * 0.3f + 0.6f;
			quadril.yRot = o * 0.12f * v;
			tronco.yRot = -o * 0.24f * v;
			tronco.xRot = 0.1f + Mth.sin(t * 0.05f) * 0.025f;
			bd.zRot = 0.14f + Mth.sin(t * 0.045f) * 0.03f;
			be.zRot = -bd.zRot;
			bd.xRot = -o * 0.42f * v;
			be.xRot = o * 0.42f * v;
			abd.xRot = -0.35f - Math.max(0, o) * 0.3f * v;
			abe.xRot = -0.35f - Math.max(0, -o) * 0.3f * v;
			// Golpe: recolhe, desce com o corpo todo e volta
			float at = 1 - s.ataque;
			if (s.ataque > 0) {
				float sobe = Mth.sin(Math.min(1, at * 3.2f) * Mth.HALF_PI);
				float desce = Pincel.suave((at - 0.28f) * 3);
				float volta = Math.clamp((at - 0.62f) / 0.38f, 0f, 1f);
				float g = (-2.7f * sobe + 3.3f * desce) * (1 - volta);
				bd.xRot = g;
				abd.xRot = -0.9f * sobe * (1 - desce) - 0.2f;
				tronco.xRot += (-0.28f * sobe + 0.78f * desce) * (1 - volta);
				tronco.yRot += (0.35f * sobe - 0.7f * desce) * (1 - volta);
			}
			cabeca.xRot = s.xRot * Mth.DEG_TO_RAD - tronco.xRot * 0.6f;
			cabeca.yRot = Math.clamp(s.yRot, -55f, 55f) * Mth.DEG_TO_RAD;
		}
	}
}
