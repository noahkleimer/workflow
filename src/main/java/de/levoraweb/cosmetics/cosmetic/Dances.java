package de.levoraweb.cosmetics.cosmetic;

import java.util.HashMap;
import java.util.Map;

/**
 * Tänze/Emotes: Körper-Posen als Funktionen über die Zeit. Im Store sind es Cosmetics im Slot EMOTE
 * (ohne Modell), damit Kaufen, Filter und Vorschaubilder wie bei allen anderen Teilen funktionieren.
 * Frei von Minecraft-Klassen (auch für die Vorschaubilder genutzt).
 * <p>
 * Winkel wie im Vanilla-Modell: Arm xRot negativ = nach vorne/oben, rechter Arm zRot positiv = zur Seite
 * nach außen, linker Arm zRot negativ = nach außen. Pose-Felder: x, y, z, xRot, yRot, zRot, yScale.
 */
public final class Dances {
	@FunctionalInterface
	public interface Pose {
		void apply(float[][] p, float t);
	}

	public static final class Dance {
		public final String id;
		/** Länge in Sekunden (bei loop: ein Durchlauf). */
		public final float length;
		public final boolean loop;
		/** Vorschaubild-Zeitpunkt. */
		public final float thumb;
		public final Pose pose;

		Dance(String id, float length, boolean loop, float thumb, Pose pose) {
			this.id = id;
			this.length = length;
			this.loop = loop;
			this.thumb = thumb;
			this.pose = pose;
		}
	}

	private static final Map<String, Dance> BY_ID = new HashMap<>();
	private static final float PI = (float) Math.PI;
	private static final int H = 0, B = 1, RA = 2, LA = 3, RL = 4, LL = 5;

	public static Dance get(String id) {
		return BY_ID.get(id);
	}

	private static void dance(String id, String name, String theme, int price, float length, boolean loop,
							  float thumb, Pose pose) {
		BY_ID.put(id, new Dance(id, length, loop, thumb, pose));
		Cosmetics.add(new Cosmetic(id, name, Slot.EMOTE, null, null, null, 0xFFD84A), price, theme);
	}

	/** Pose für das Vorschaubild. */
	public static float[][] thumbPose(String id) {
		Dance d = BY_ID.get(id);
		if (d == null) return null;
		float[][] p = Attach.restPose();
		d.pose.apply(p, d.thumb);
		return p;
	}

	/**
	 * Tanz-Pose berechnen und über Ein-/Ausblendzeit mit der aktuellen Pose mischen. parts wird überschrieben.
	 * Der Kopf darf weiter umherschauen.
	 */
	public static void apply(Dance d, float[][] parts, float t) {
		float lt = d.loop ? t % d.length : Math.min(t, d.length);
		float[][] target = Attach.restPose();
		target[H][3] = parts[H][3] * 0.4f;
		target[H][4] = parts[H][4];
		d.pose.apply(target, lt);
		float w = Math.min(1f, t / 0.2f);
		if (!d.loop) w = Math.min(w, Math.max(0f, (d.length - t) / 0.2f));
		w = w * w * (3f - 2f * w);
		for (int i = 0; i < parts.length; i++) {
			for (int k = 0; k < 7; k++) parts[i][k] += (target[i][k] - parts[i][k]) * w;
		}
	}

	// ------------------------------------------------------------------ Pose-Helfer
	private static void rot(float[][] p, int i, float x, float y, float z) {
		p[i][3] = x;
		p[i][4] = y;
		p[i][5] = z;
	}

	private static void shift(float[][] p, float dx, float dy, float dz) {
		for (float[] q : p) {
			q[0] += dx;
			q[1] += dy;
			q[2] += dz;
		}
	}

	/** Oberkörper um die Hüfte nach vorne neigen (a > 0); Kopf und Arme folgen. */
	private static void lean(float[][] p, float a) {
		float c = (float) Math.cos(a), s = (float) Math.sin(a);
		float ny = 12f - 12f * c, nz = -12f * s;
		p[B][1] += ny;
		p[B][2] += nz;
		p[B][3] += a;
		p[H][1] += ny;
		p[H][2] += nz;
		p[H][3] += a * 0.6f;
		for (int i = RA; i <= LA; i++) {
			p[i][1] = ny + 2f * c;
			p[i][2] = nz + 2f * s;
			p[i][3] += a;
		}
	}

	/** Ganzen Oberkörper (Körper, Kopf, Arme) um die Hochachse drehen. */
	private static void twist(float[][] p, float a) {
		p[B][4] += a;
		p[H][4] += a;
		float c = (float) Math.cos(a), s = (float) Math.sin(a);
		for (int i = RA; i <= LA; i++) {
			float x = p[i][0], z = p[i][2];
			p[i][0] = x * c + z * s;
			p[i][2] = -x * s + z * c;
			p[i][4] += a;
		}
	}

	/** Breitbeinig in die Hocke: Beine spreizen, Körper so weit absenken, dass die Füße am Boden bleiben. */
	private static void squat(float[][] p, float k) {
		float a = 0.6f * k;
		float d = 12f * (1f - (float) Math.cos(a));
		shift(p, 0f, d, 0f);
		p[RL][5] += a;
		p[LL][5] -= a;
	}

	/** Ganzen Körper inklusive Beine um die Hochachse drehen. */
	private static void turn(float[][] p, float a) {
		float c = (float) Math.cos(a), s = (float) Math.sin(a);
		for (float[] q : p) {
			float x = q[0], z = q[2];
			q[0] = x * c + z * s;
			q[2] = -x * s + z * c;
			q[4] += a;
			q[5] *= c; // Rz·Ry·Rx: eine Drehung um Y kehrt die Seitenneigung um
		}
	}

	private static float sin(float v) {
		return (float) Math.sin(v);
	}

	private static float cos(float v) {
		return (float) Math.cos(v);
	}

	private static float ease(float x) {
		x = Math.max(0f, Math.min(1f, x));
		return x * x * (3f - 2f * x);
	}

	private static float frac(float v) {
		return v - (float) Math.floor(v);
	}

	static void register() {
		// =========================================================== Basis (gratis)
		dance("emote_wave", "Winken", "Basis", 0, 2.6f, false, 1.0f, (p, t) -> {
			// Arm hoch zur Seite, Hand winkt, Körper wiegt leicht mit, Kopf neigt sich freundlich
			float k = ease(t / 0.35f);
			float w = sin(t * 11f);
			rot(p, RA, -0.25f * k, 0f, (2.55f + w * 0.32f) * k);
			rot(p, LA, 0f, 0f, -0.08f * k);
			p[B][5] = w * 0.025f * k;
			p[H][5] = -0.14f * k + w * 0.03f;
			p[H][3] += -0.05f * k;
		});

		// =========================================================== Tänze
		dance("emote_griddy", "Griddy", "Tänze", 900, 0.8f, true, 0.2f, (p, t) -> {
			// vorgebeugt, abwechselnd Ferse nach vorne tippen und hüpfen, Arme schwingen gegengleich
			float w = t / 0.8f * 2f * PI;
			float s = sin(w);
			lean(p, 0.38f + Math.abs(s) * 0.05f);
			rot(p, RL, -0.6f * Math.max(0f, s), 0f, 0.05f);
			rot(p, LL, -0.6f * Math.max(0f, -s), 0f, -0.05f);
			p[RL][2] = -1.6f * Math.max(0f, s);
			p[LL][2] = -1.6f * Math.max(0f, -s);
			rot(p, RA, p[RA][3] + 0.7f * s, 0f, 0.38f);
			rot(p, LA, p[LA][3] - 0.7f * s, 0f, -0.38f);
			shift(p, s * 0.35f, -Math.abs(cos(w)) * 1.0f, 0f);
			p[H][4] = s * 0.22f;
			p[H][3] += Math.abs(cos(w)) * 0.12f;
			p[B][5] = -s * 0.05f;
		});
		dance("emote_ldance", "L-Tanz", "Tänze", 800, 1.0f, true, 0.25f, (p, t) -> {
			// Hand als L an die Stirn, Beine kicken abwechselnd zur Seite, Körper federt
			float w = t / 1.0f * 2f * PI;
			float s = sin(w), b = Math.abs(s);
			rot(p, RA, -2.6f, -0.4f, 0.55f);
			rot(p, LA, 0.2f + 0.25f * s, 0f, -0.5f - 0.3f * b);
			rot(p, RL, 0f, 0f, 0.65f * Math.max(0f, s));
			rot(p, LL, 0f, 0f, -0.65f * Math.max(0f, -s));
			shift(p, s * 0.7f, -b * 1.3f, 0f);
			p[H][5] = s * 0.14f;
			p[H][3] += -0.1f + b * 0.08f;
			p[B][5] = -s * 0.07f;
		});
		dance("emote_twerk", "Twerk", "Tänze", 1000, 0.5f, true, 0.12f, (p, t) -> {
			// Rücken zur Kamera, tief in die Knie, Hände auf den Knien, Hüfte wippt schnell
			float w = t / 0.5f * 2f * PI;
			float b = sin(w);
			lean(p, 0.8f + b * 0.12f);
			rot(p, RA, p[RA][3] - 0.55f, -0.25f, 0.18f);
			rot(p, LA, p[LA][3] - 0.55f, 0.25f, -0.18f);
			p[RA][2] -= 0.6f;
			p[LA][2] -= 0.6f;
			squat(p, 1f);
			p[RL][3] = b * 0.09f;
			p[LL][3] = b * 0.09f;
			shift(p, 0f, b * 0.7f, 0f);
			p[H][4] += sin(w * 0.5f) * 0.15f;
			turn(p, PI);
		});
		dance("emote_floss", "Floss", "Tänze", 900, 0.7f, true, 0.18f, (p, t) -> {
			// Arme gestreckt hinter und vor dem Körper hin und her, Hüfte gegengleich
			float w = t / 0.7f * 2f * PI;
			float s = sin(w), front = sin(w * 2f);
			float f = Math.max(-1f, Math.min(1f, front * 4f)); // schneller Wechsel vorne/hinten
			float side = s * 0.58f;
			rot(p, RA, 0.38f * f, 0f, 0.25f - side);
			rot(p, LA, 0.38f * f, 0f, -0.25f - side);
			p[B][5] = s * 0.1f;
			shift(p, -s * 1.3f, -Math.abs(front) * 0.3f, 0f);
			p[RL][0] += s * 1.3f;
			p[LL][0] += s * 1.3f;
			p[RL][5] = s * 0.13f;
			p[LL][5] = s * 0.13f;
			p[H][5] = -s * 0.08f;
		});
	}

	private Dances() {
	}
}
