package br.magias.frieren;

import java.util.function.Function;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

public final class Itens {
	public static final CajadoItem CAJADO_APRENDIZ = cajado("cajado_aprendiz", 1.0f, 1.0f, Rarity.COMMON);
	public static final CajadoItem CAJADO_VIAJANTE = cajado("cajado_viajante", 1.25f, 0.9f, Rarity.RARE);
	public static final CajadoItem CAJADO_ESTELAR = cajado("cajado_estelar", 1.6f, 0.8f, Rarity.EPIC);

	public static final PergaminhoItem PERGAMINHO_ILIMITADO = pergaminho("pergaminho_ilimitado", Magia.ILIMITADO);
	public static final PergaminhoItem PERGAMINHO_SANTUARIO = pergaminho("pergaminho_santuario", Magia.SANTUARIO_ESTILO);
	public static final PergaminhoItem PERGAMINHO_SOMBRAS = pergaminho("pergaminho_sombras", Magia.SOMBRAS);
	public static final PergaminhoItem PERGAMINHO_ITADORI = pergaminho("pergaminho_itadori", Magia.ITADORI);
	public static final PergaminhoItem PERGAMINHO_NAIARA = pergaminho("pergaminho_naiara", Magia.NAIARA);

	private Itens() {
	}

	private static PergaminhoItem pergaminho(String nome, int estilo) {
		return registrar(nome, p -> new PergaminhoItem(p, estilo), new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
	}

	private static CajadoItem cajado(String nome, float poder, float custo, Rarity raridade) {
		return registrar(nome, p -> new CajadoItem(p, poder, custo), new Item.Properties().stacksTo(1).rarity(raridade));
	}

	private static <T extends Item> T registrar(String nome, Function<Item.Properties, T> fabrica, Item.Properties props) {
		ResourceKey<Item> chave = ResourceKey.create(Registries.ITEM, MagiasFrieren.id(nome));
		return Registry.register(BuiltInRegistries.ITEM, chave, fabrica.apply(props.setId(chave)));
	}

	static void iniciar() {
		// Cada tema tem a sua aba: o que for de magia entra numa, o que for de jujutsu entra na outra
		aba("magias", CAJADO_VIAJANTE, CAJADO_APRENDIZ, CAJADO_VIAJANTE, CAJADO_ESTELAR);
		aba("jujutsu", PERGAMINHO_ILIMITADO, PERGAMINHO_ILIMITADO, PERGAMINHO_SANTUARIO, PERGAMINHO_SOMBRAS, PERGAMINHO_ITADORI, PERGAMINHO_NAIARA);
	}

	private static void aba(String nome, Item icone, Item... itens) {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, MagiasFrieren.id(nome), FabricCreativeModeTab.builder()
				.icon(() -> new ItemStack(icone))
				.title(Component.translatable("creativeTab.magiasfrieren." + nome))
				.displayItems((params, saida) -> {
					for (Item i : itens) saida.accept(i);
				})
				.build());
	}

	/** O cajado na mão do jogador, ou null. */
	public static CajadoItem cajadoNaMao(Player p) {
		if (p.getMainHandItem().getItem() instanceof CajadoItem c) return c;
		return p.getOffhandItem().getItem() instanceof CajadoItem c ? c : null;
	}
}
