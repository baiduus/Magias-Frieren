package br.magias.frieren;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;

public class MagiasFrieren implements ModInitializer {
	public static final String ID = "magiasfrieren";
	public static final Logger LOG = LoggerFactory.getLogger(ID);

	public static Identifier id(String caminho) {
		return Identifier.fromNamespaceAndPath(ID, caminho);
	}

	@Override
	public void onInitialize() {
		Anexos.iniciar();
		Regras.iniciar();
		Criaturas.iniciar();
		Itens.iniciar();
		Rede.iniciar();
		Conjurador.iniciar();
		Comandos.iniciar();
	}
}
