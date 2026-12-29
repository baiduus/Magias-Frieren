package br.magias.frieren.client;

import java.util.Optional;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;

import br.magias.frieren.MagiasFrieren;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;

/** Materiais próprios: respeitam a profundidade do mundo, mas não a escrevem, para as luzes se somarem sem buracos. */
final class Tintas {
	static final RenderType LUZ = tipo("luz", BlendFunction.LIGHTNING);
	static final RenderType SOMBRA = tipo("sombra", BlendFunction.TRANSLUCENT);

	private Tintas() {
	}

	private static RenderType tipo(String nome, BlendFunction mistura) {
		RenderPipeline p = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
				.withLocation(MagiasFrieren.id("pipeline/" + nome))
				.withBindGroupLayout(BindGroupLayouts.PROJECTION)
				.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
				.withVertexShader("core/position_color")
				.withFragmentShader("core/position_color")
				.withCull(false)
				.withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
				.withPrimitiveTopology(PrimitiveTopology.QUADS)
				.withColorTargetState(new ColorTargetState(mistura))
				.withDepthStencilState(Optional.of(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)))
				.build();
		return RenderType.create("magiasfrieren_" + nome, RenderSetup.nonOitBuilder(p).createRenderSetup());
	}
}
