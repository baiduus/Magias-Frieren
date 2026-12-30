package br.magias.frieren.client;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Câmera de cena: gira em volta de quem conjura, com cortes e movimentos marcados no tempo. Só para o próprio jogador. */
public final class Cinematica {
	/** angulo: 0 = de frente para o rosto, 180 = pelas costas. Alturas em blocos a partir dos pés. */
	record Plano(float t, double angulo, double distancia, double altura, double alvo, double adiante, double lado) {
		Plano(float t, double angulo, double distancia, double altura, double alvo, double adiante) {
			this(t, angulo, distancia, altura, alvo, adiante, 0);
		}
	}

	public record Pose(Vec3 lugar, float yaw, float pitch) {
	}

	/** Os testes desligam a câmera de cena para filmar por fora. */
	public static boolean permitida = true;

	private static Plano[] planos;
	private static int idade;
	private static int travaAte;
	private static float yaw;
	private static float yawAntes;
	private static float pitch;
	private static CameraType antes;

	static final Plano[] SANTUARIO = {
			new Plano(0, 18, 3.4, 1.5, 1.35, 0), new Plano(30, 6, 1.9, 1.5, 1.45, 0), new Plano(58, 0, 1.35, 1.35, 1.35, 0),
			new Plano(58, 0, 1.0, 1.6, 1.6, 0), new Plano(63, 0, 2.6, 1.3, 1.3, 0), new Plano(84, -24, 4.6, 0.7, 1.4, 0), new Plano(111, -34, 6, 0.5, 1.6, 0),
			new Plano(111, 14, 5.5, 2.7, 2.6, -8), new Plano(165, -10, 8, 3.2, 5, -12), new Plano(212, -4, 11, 4.2, 6.5, -14),
			new Plano(212, 22, 2.0, 1.75, 1.5, 0), new Plano(235, 8, 1.5, 1.45, 1.5, 0),
			new Plano(235, 6, 6, 2.6, 2.8, -2), new Plano(262, 0, 13, 5, 6.5, -14)};
	static final Plano[] VAZIO = {
			new Plano(0, -30, 2.8, 1.5, 1.45, 0), new Plano(38, -6, 1.5, 1.6, 1.6, 0),
			new Plano(38, 40, 1.15, 1.62, 1.6, 0), new Plano(70, 14, 1.3, 1.6, 1.6, 0), new Plano(104, 0, 2.2, 1.35, 1.45, 0),
			new Plano(104, 0, 1.25, 1.5, 1.55, 0), new Plano(146, -5, 0.95, 1.5, 1.55, 0),
			new Plano(146, 180, 3, 1.6, 1.8, 3), new Plano(160, 172, 7.5, 2.2, 3.4, 6)};
	/** Mar de Plenilúnio: a lua entre as mãos, de baixo quando ela sobe, e por trás quando o mar se abre. */
	static final Plano[] PLENILUNIO = {
			new Plano(0, -26, 2.8, 1.35, 1.35, 0), new Plano(36, -8, 1.7, 1.5, 1.4, 0),
			new Plano(36, 16, 2.6, 0.5, 2.0, 0), new Plano(79, 2, 3.4, 0.35, 2.7, 0),
			new Plano(79, 176, 3.4, 1.7, 3.4, 8), new Plano(112, 168, 9.5, 3.0, 5.4, 10), new Plano(135, 166, 10, 3.2, 5.6, 10)};
	static final Plano[] JARDIM = {
			new Plano(0, 24, 3, 1.1, 1.2, 0), new Plano(9, 12, 2.2, 1.0, 1.2, 0), new Plano(44, -8, 1.5, 1.15, 1.25, 0),
			new Plano(44, -30, 1.2, 0.7, 1.35, 0), new Plano(60, -20, 1.5, 0.45, 1.35, 0),
			new Plano(60, -8, 4, 2.4, 1.8, 0), new Plano(88, 0, 12, 4, 3.4, 0)};
	/** Fuga: close no punho, o chicote de frente, as palmas de perto, o arqueiro de lado e a mira por cima do ombro. */
	static final Plano[] FUGA = {
			new Plano(0, 30, 1.75, 0.98, 0.84, 0.5, 0.26), new Plano(33, 22, 1.55, 0.92, 0.86, 0.5, 0.24),
			new Plano(33, -26, 3.3, 1.05, 1.2, 0, 0.1), new Plano(91, -10, 3.0, 1.0, 1.25, 0, 0.1),
			new Plano(91, 14, 1.5, 1.2, 1.06, 0.4, 0), new Plano(104, 10, 1.6, 1.16, 1.06, 0.4, 0), new Plano(143, -8, 2.0, 1.2, 1.12, 0.4, 0),
			new Plano(143, -76, 2.7, 1.35, 1.36, 1.0, 0), new Plano(172, -62, 3.1, 1.3, 1.36, 0.8, 0), new Plano(187, -56, 2.9, 1.3, 1.38, 0.7, 0),
			new Plano(187, 156, 3.4, 1.95, 1.75, 5, 0), new Plano(200, 166, 3.0, 1.9, 1.75, 6, 0)};
	/** Corte do Mundo: por trás e do alto, para ver o que sobrou. */
	static final Plano[] MUNDO = {
			new Plano(0, 172, 3.4, 1.9, 1.5, 12), new Plano(7, 170, 6, 3.4, 0.4, 22), new Plano(30, 166, 13, 10, -3, 34), new Plano(62, 163, 15, 12.5, -4, 36)};
	/** Vazio Roxo a 200%: de baixo, na hora em que a esfera encolhe, e de longe quando ela apaga tudo. */
	static final Plano[] ROXO_CEU = {
			new Plano(0, 28, 5.2, -0.6, 3.4, 0), new Plano(10, 12, 4.2, -1.0, 4.2, 0),
			new Plano(10, -24, 30, 2, 0, 0), new Plano(36, -36, 44, 9, -2, 0), new Plano(64, -42, 46, 11, -3, 0)};

	private Cinematica() {
	}

	static void comecar(int dono, Plano[] lista, int trava) {
		LocalPlayer p = Minecraft.getInstance().player;
		if (p == null || p.getId() != dono || !permitida) return;
		if (antes == null) antes = Minecraft.getInstance().options.getCameraType();
		planos = lista;
		idade = 0;
		travaAte = trava;
		yaw = yawAntes = p.getYRot();
		pitch = lista == FUGA ? p.getXRot() : 0;
		Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK);
	}

	static void parar() {
		if (planos == null) return;
		planos = null;
		if (antes != null) Minecraft.getInstance().options.setCameraType(antes);
		antes = null;
	}

	static void tick(Minecraft mc) {
		if (planos == null) return;
		LocalPlayer p = mc.player;
		if (p == null || !p.isAlive() || mc.options.keyShift.isDown() || ++idade >= planos[planos.length - 1].t) {
			parar();
			return;
		}
		// O corpo não gira no meio da pose
		yawAntes = yaw;
		if (idade < travaAte) {
			p.setYRot(yaw);
			p.setXRot(pitch);
			p.yRotO = yaw;
			p.xRotO = pitch;
			p.yHeadRot = p.yHeadRotO = yaw;
		} else {
			yaw = p.getYRot();
		}
		p.yBodyRotO = yawAntes;
		p.yBodyRot = yaw;
	}

	/** Durante a pose o mouse não mexe no corpo. */
	public static boolean travada() {
		return planos != null && idade < travaAte;
	}

	public static boolean ativa() {
		return planos != null;
	}

	/** Faixas pretas de cinema, de 0 a 1. */
	static float faixas(float pt) {
		if (planos == null) return 0;
		float t = idade + pt;
		return Math.min(Pincel.suave(t / 10), Efeito.some(t, planos[planos.length - 1].t - 8, planos[planos.length - 1].t));
	}

	private static double valor(double a, double b, double f) {
		return a + (b - a) * f;
	}

	public static Pose pose(float pt) {
		LocalPlayer p = Minecraft.getInstance().player;
		float t = idade + pt;
		int i = 0;
		while (i < planos.length - 2 && t >= planos[i + 1].t) i++;
		Plano a = planos[i], b = planos[i + 1];
		double f = b.t - a.t < 0.01 ? 1 : Math.clamp((t - a.t) / (b.t - a.t), 0, 1);
		f = f * f * (3 - 2 * f);
		double giro = yawAntes + net.minecraft.util.Mth.wrapDegrees(yaw - yawAntes) * pt;
		double ang = Math.toRadians(giro + valor(a.angulo, b.angulo, f));
		double y = Math.toRadians(giro);
		Vec3 pes = p.getPosition(pt);
		Vec3 frente = new Vec3(-Math.sin(y), 0, Math.cos(y));
		Vec3 lado = new Vec3(-frente.z, 0, frente.x).scale(valor(a.lado, b.lado, f));
		Vec3 alvo = pes.add(lado).add(frente.scale(valor(a.adiante, b.adiante, f))).add(0, valor(a.alvo, b.alvo, f), 0);
		Vec3 lugar = pes.add(lado).add(new Vec3(-Math.sin(ang), 0, Math.cos(ang)).scale(valor(a.distancia, b.distancia, f))).add(0, valor(a.altura, b.altura, f), 0);
		Vec3 peito = pes.add(0, 1.4, 0);
		HitResult r = p.level().clip(new ClipContext(peito, lugar, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p));
		if (r.getType() != HitResult.Type.MISS) lugar = peito.lerp(r.getLocation(), 0.9);
		Vec3 d = alvo.subtract(lugar);
		return new Pose(lugar, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
	}
}
