package br.magias.frieren;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.player.Player;

public final class Anexos {
	public static final int VOANDO = 1;
	public static final int ESCUDO = 2;
	public static final int INFINITO = 4;
	/** Preso na própria cena: não anda e não recebe dano. */
	public static final int CENA = 8;
	/** Voo do Ilimitado, sem cajado: tem pose e rastro próprios. */
	public static final int VOO_ILIMITADO = 16;
	/** Ganhando altura sozinho, durante o Vazio Roxo a 200%. */
	public static final int SUBINDO = 32;

	public static final AttachmentType<DadosMago> DADOS = AttachmentRegistry.create(MagiasFrieren.id("dados_mago"),
			b -> b.persistent(DadosMago.CODEC).copyOnDeath().syncWith(DadosMago.REDE, AttachmentSyncPredicate.targetOnly()));

	/** Estado visível para todos: voo e escudo. */
	public static final AttachmentType<Integer> ESTADO = AttachmentRegistry.create(MagiasFrieren.id("estado"),
			b -> b.syncWith(ByteBufCodecs.INT, AttachmentSyncPredicate.all()));

	private Anexos() {
	}

	static void iniciar() {
	}

	public static DadosMago dados(Player p) {
		return p.getAttachedOrElse(DADOS, DadosMago.INICIAL);
	}

	public static void salvar(Player p, DadosMago d) {
		if (!d.equals(p.getAttached(DADOS))) p.setAttached(DADOS, d);
	}

	public static boolean tem(Player p, int bit) {
		return (p.getAttachedOrElse(ESTADO, 0) & bit) != 0;
	}

	/** Técnica despertada, visível para todos: cada um corre do seu jeito. */
	public static int estilo(Player p) {
		return p.getAttachedOrElse(ESTADO, 0) >> 8 & 15;
	}

	static void marcarEstilo(Player p, int estilo) {
		int atual = p.getAttachedOrElse(ESTADO, 0), novo = atual & 0xFF | estilo << 8;
		if (novo != atual) p.setAttached(ESTADO, novo);
	}

	public static void marcar(Player p, int bit, boolean ligado) {
		int atual = p.getAttachedOrElse(ESTADO, 0);
		int novo = ligado ? atual | bit : atual & ~bit;
		if (novo != atual) p.setAttached(ESTADO, novo);
	}
}
