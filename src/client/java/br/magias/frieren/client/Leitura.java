package br.magias.frieren.client;

import br.magias.frieren.Anexos;
import br.magias.frieren.Magia;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

/**
 * Leitura da Maré, passiva da Naiara, vista só por ela: uma foice sobre cada inimigo, que gira mais depressa quanto mais
 * perto ele está, e a rota dos projéteis que vêm na direção dela.
 */
final class Leitura extends Efeito {
	private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);

	Leitura() {
		super(1);
	}

	@Override
	boolean acabou() {
		var p = Minecraft.getInstance().player;
		return p == null || Anexos.dados(p).estilo() != Magia.NAIARA;
	}

	private void marcas(Pincel p, float t, float pt, boolean cheio) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null || Visual.dominioPerto(mc.player.position()) != null) return;
		Vec3 eu = mc.player.getPosition(pt).add(0, 1, 0);
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e == mc.player || !e.isAlive()) continue;
			double d = e.distanceTo(mc.player);
			if (e instanceof Enemy && d < 24 && !e.isInvisible()) {
				float a = (float) Math.clamp((24 - d) / 6, 0, 1) * 0.9f;
				double g = t * (0.05 + 0.25 * Math.max(0, 1 - d / 10)), r = 0.24;
				Vec3 o = e.getPosition(pt).add(0, e.getBbHeight() + 0.45, 0), u = X.scale(Math.cos(g)).add(Z.scale(Math.sin(g))), v = Z.scale(Math.cos(g)).subtract(X.scale(Math.sin(g)));
				Naiara.foice(p, o, u, v, r, 0.12, a, cheio);
				// Pontos fracos de posição: quem está de costas para ela ganha uma centelha
				Vec3 para = eu.subtract(e.position()).multiply(1, 0, 1);
				if (!cheio && para.lengthSqr() > 0.01 && e.getViewVector(pt).dot(para.normalize()) < -0.2) Naiara.centelha(p, o, 0.3 + 0.05 * Math.sin(t * 0.3), 0xFFF0C0, a);
			} else if (!cheio && e instanceof Projectile && d < 32) {
				Vec3 v = new Vec3(e.getX() - e.xo, e.getY() - e.yo, e.getZ() - e.zo);
				if (v.lengthSqr() < 0.04 || v.dot(eu.subtract(e.position())) <= 0) continue;
				Vec3 q = e.getPosition(pt);
				for (int i = 0; i < 16; i++) {
					Vec3 z = q.add(v);
					p.fita(q, z, 0.05, 0.05, 0x9FE4FF, 0.7f * (1 - i / 16f), 0.7f * (1 - (i + 1) / 16f));
					q = z;
					v = v.scale(0.99).add(0, -0.05, 0);
				}
			}
		}
	}

	@Override
	void luz(Pincel p, float t, float pt) {
		marcas(p, t, pt, false);
	}

	@Override
	void sombraDepois(Pincel p, float t, float pt) {
		marcas(p, t, pt, true);
	}
}
