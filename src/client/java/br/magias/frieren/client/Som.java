package br.magias.frieren.client;

import br.magias.frieren.MagiasFrieren;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Trilhas das cenas longas. Se existir um pacote pessoal com o mesmo nome de som
 * (espaço de nomes magiasfrieren_pessoal), ele toca no lugar do som do mod.
 */
final class Som extends AbstractTickableSoundInstance {
	private static final String PESSOAL = "magiasfrieren_pessoal";
	private final Vec3 onde;
	private final double alcance;
	private float forca = 1;
	private boolean parando;
	private static long ultimoCorte;

	private Som(SoundEvent som, Vec3 onde, double alcance) {
		super(som, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
		this.onde = onde;
		this.alcance = alcance;
		this.attenuation = SoundInstance.Attenuation.NONE;
		this.relative = true;
		this.volume = ganho();
		this.pitch = 1;
	}

	static Som tocar(String nome, Vec3 onde, double alcance) {
		var mc = Minecraft.getInstance();
		if (mc.player == null || mc.player.position().distanceTo(onde) > alcance) return null;
		Identifier pessoal = Identifier.fromNamespaceAndPath(PESSOAL, nome);
		Identifier id = mc.getSoundManager().getSoundEvent(pessoal) != null ? pessoal : MagiasFrieren.id(nome);
		Som s = new Som(SoundEvent.createVariableRangeEvent(id), onde, alcance);
		mc.getSoundManager().play(s);
		return s;
	}

	/** Som de corte. Muitos cortes juntos dividem o mesmo som, para não virar chiado. */
	static void corte(Vec3 onde, float forca, float tom) {
		var mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null || mc.player.position().distanceTo(onde) > 52) return;
		long agora = mc.level.getGameTime();
		if (forca < 1 && agora - ultimoCorte < 3 && agora >= ultimoCorte) return;
		ultimoCorte = agora;
		Identifier pessoal = Identifier.fromNamespaceAndPath(PESSOAL, "corte.fio");
		Identifier id = mc.getSoundManager().getSoundEvent(pessoal) != null ? pessoal : MagiasFrieren.id("corte.fio");
		Som s = new Som(SoundEvent.createVariableRangeEvent(id), onde, 52);
		s.forca = Math.min(1, forca);
		s.volume = s.ganho();
		s.pitch = tom * (0.95f + mc.player.getRandom().nextFloat() * 0.1f);
		mc.getSoundManager().play(s);
	}

	private float ganho() {
		var p = Minecraft.getInstance().player;
		if (p == null) return 0;
		double longe = p.position().distanceTo(onde) / alcance;
		return (float) (forca * Math.clamp(1.25 - longe * 1.25, 0, 1));
	}

	/** Some aos poucos, sem corte seco. */
	void parar() {
		parando = true;
	}

	@Override
	public void tick() {
		if (parando) forca -= 0.07f;
		volume = ganho();
		if (forca <= 0) stop();
	}

	@Override
	public boolean canStartSilent() {
		return true;
	}
}
