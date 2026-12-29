package br.magias.frieren;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class Criaturas {
	public static final EntityType<Shikigami> LOBO = registrar("lobo_de_sombra", Shikigami.Tipo.LOBO, 0.9f, 1.1f);
	public static final EntityType<Shikigami> AVE = registrar("ave_do_trovao", Shikigami.Tipo.AVE, 1.2f, 1.2f);
	public static final EntityType<Shikigami> COLOSSO = registrar("colosso_de_sombra", Shikigami.Tipo.COLOSSO, 1.7f, 4.2f);

	private Criaturas() {
	}

	private static EntityType<Shikigami> registrar(String nome, Shikigami.Tipo tipo, float largura, float altura) {
		ResourceKey<EntityType<?>> chave = ResourceKey.create(Registries.ENTITY_TYPE, MagiasFrieren.id(nome));
		EntityType<Shikigami> t = Registry.register(BuiltInRegistries.ENTITY_TYPE, chave,
				EntityType.Builder.<Shikigami>of((e, n) -> new Shikigami(e, n, tipo), MobCategory.MISC).sized(largura, altura).clientTrackingRange(10).noSave().fireImmune().build(chave));
		FabricDefaultAttributeRegistry.register(t, Shikigami.atributos(tipo));
		return t;
	}

	static void iniciar() {
	}
}
