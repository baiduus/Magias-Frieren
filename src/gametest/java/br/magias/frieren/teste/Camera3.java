package br.magias.frieren.teste;

/** Câmera livre dos testes: gira em volta do jogador sem girar o corpo dele. */
public final class Camera3 {
	public static boolean ligada;
	public static float angulo;
	public static float distancia = 4;
	public static float altura = 1;
	/** Quando definido, a câmera gira em volta desta criatura. */
	public static net.minecraft.world.entity.EntityType<?> foco;

	private Camera3() {
	}
}
