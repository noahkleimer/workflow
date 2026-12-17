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
		Cosmetics.add(new Cosmetic(id, name, Slot.EMOTE, Attach.BODY, b -> {
		}), price, theme);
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
			rot(p, RA, -0.2f, 0f, 2.55f + sin(t * 11f) * 0.35f);
		});
		dance("emote_bow", "Verbeugen", "Basis", 0, 2.4f, false, 1.2f, (p, t) -> {
			float k = ease(t / 0.6f) * ease((2.4f - t) / 0.6f);
			lean(p, 0.85f * k);
			p[RA][5] = 0.08f;
			p[LA][5] = -0.08f;
		});
		dance("emote_clap", "Klatschen", "Basis", 0, 0.5f, true, 0.12f, (p, t) -> {
			float k = Math.abs(sin(t * 2f * PI));
			rot(p, RA, -1.25f, -0.25f - 0.35f * k, 0f);
			rot(p, LA, -1.25f, 0.25f + 0.35f * k, 0f);
		});

		// =========================================================== Tänze
		dance("emote_griddy", "Griddy", "Tänze", 900, 0.8f, true, 0.2f, (p, t) -> {
			// vorgebeugt, abwechselnd Ferse nach vorne tippen, Arme schwingen gegengleich
			float w = t / 0.8f * 2f * PI;
			lean(p, 0.35f);
			float s = sin(w);
			rot(p, RL, -0.55f * Math.max(0f, s), 0f, 0.05f);
			rot(p, LL, -0.55f * Math.max(0f, -s), 0f, -0.05f);
			p[RL][2] = -1.5f * Math.max(0f, s);
			p[LL][2] = -1.5f * Math.max(0f, -s);
			rot(p, RA, p[RA][3] + 0.6f * s, 0f, 0.35f);
			rot(p, LA, p[LA][3] - 0.6f * s, 0f, -0.35f);
			shift(p, 0f, -Math.abs(cos(w)) * 0.8f, 0f);
			p[H][4] = s * 0.2f;
		});
		dance("emote_ldance", "L-Tanz", "Tänze", 800, 1.0f, true, 0.25f, (p, t) -> {
			// Hand als L an die Stirn, Beine kicken abwechselnd zur Seite
			float w = t / 1.0f * 2f * PI;
			float s = sin(w);
			rot(p, RA, -2.6f, -0.4f, 0.55f);
			rot(p, LA, 0.2f + 0.2f * s, 0f, -0.5f - 0.25f * Math.abs(s));
			rot(p, RL, 0f, 0f, 0.6f * Math.max(0f, s));
			rot(p, LL, 0f, 0f, -0.6f * Math.max(0f, -s));
			shift(p, s * 0.6f, -Math.abs(s) * 1.2f, 0f);
			p[H][5] = s * 0.12f;
			p[B][5] = -s * 0.06f;
		});
		dance("emote_twerk", "Twerk", "Tänze", 1000, 0.5f, true, 0.12f, (p, t) -> {
			// Rücken zur Kamera, tief in die Knie, Hüfte wippt schnell
			float w = t / 0.5f * 2f * PI;
			float b = sin(w);
			lean(p, 0.8f + b * 0.1f);
			rot(p, RA, p[RA][3] - 0.35f, -0.3f, 0.1f);
			rot(p, LA, p[LA][3] - 0.35f, 0.3f, -0.1f);
			p[RA][2] -= 0.5f;
			p[LA][2] -= 0.5f;
			squat(p, 1f);
			p[RL][3] = b * 0.08f;
			p[LL][3] = b * 0.08f;
			shift(p, 0f, b * 0.6f, 0f);
			turn(p, PI);
		});
		dance("emote_floss", "Floss", "Tänze", 900, 0.7f, true, 0.18f, (p, t) -> {
			// Arme gestreckt hinter und vor dem Körper hin und her, Hüfte gegengleich
			float w = t / 0.7f * 2f * PI;
			float s = sin(w), front = sin(w * 2f) > 0 ? 1f : -1f;
			float side = s * 0.55f;
			rot(p, RA, 0.35f * front, 0f, 0.25f - side);
			rot(p, LA, 0.35f * front, 0f, -0.25f - side);
			p[B][5] = s * 0.1f;
			shift(p, -s * 1.2f, 0f, 0f);
			p[RL][0] += s * 1.2f;
			p[LL][0] += s * 1.2f;
			p[RL][5] = s * 0.12f;
			p[LL][5] = s * 0.12f;
		});
		dance("emote_dab", "Dab", "Tänze", 500, 1.6f, false, 0.8f, (p, t) -> {
			float k = ease(t / 0.25f);
			rot(p, RA, -0.9f * k, 0f, 2.0f * k);
			rot(p, LA, -1.75f * k, 1.15f * k, 0f);
			p[H][3] = 0.6f * k;
			p[H][4] = 0.55f * k;
			lean(p, 0.15f * k);
		});
		dance("emote_robot", "Roboter", "Tänze", 700, 2.0f, true, 0.6f, (p, t) -> {
			// abgehackte Bewegungen in festen Schritten
			int step = (int) (t / 0.25f) % 8;
			float[][] arms = {{-1.57f, 0f}, {-1.57f, -1.57f}, {0f, -1.57f}, {-1.57f, -1.57f},
					{-1.57f, 0f}, {-0.8f, -1.57f}, {0f, 0f}, {-1.57f, -0.8f}};
			rot(p, RA, arms[step][0], 0f, 0f);
			rot(p, LA, arms[step][1], 0f, 0f);
			p[RA][4] = step % 2 == 0 ? 0f : 0.4f;
			p[H][4] = (step % 4 - 1.5f) * 0.3f;
			twist(p, step % 3 == 0 ? 0.25f : step % 3 == 1 ? -0.25f : 0f);
		});
		dance("emote_jumpingjack", "Hampelmann", "Tänze", 400, 0.8f, true, 0.2f, (p, t) -> {
			float k = Math.abs(sin(t / 0.8f * PI));
			rot(p, RA, 0f, 0f, 2.8f * k + 0.1f);
			rot(p, LA, 0f, 0f, -2.8f * k - 0.1f);
			rot(p, RL, 0f, 0f, 0.35f * k);
			rot(p, LL, 0f, 0f, -0.35f * k);
			shift(p, 0f, -2.2f * sin(t / 0.8f * 2f * PI) * (sin(t / 0.8f * 2f * PI) > 0 ? 1f : 0f), 0f);
		});
		dance("emote_disco", "Disco", "Tänze", 800, 1.2f, true, 0.3f, (p, t) -> {
			// abwechselnd mit dem Finger nach oben rechts und unten links zeigen
			float w = t / 1.2f * 2f * PI;
			float up = sin(w) > 0 ? 1f : 0f;
			float k = ease(Math.abs(sin(w)) * 1.6f);
			rot(p, RA, -2.6f * up * k - 0.4f * (1 - up) * k, 0f, 0.7f * up * k + 0.2f);
			rot(p, LA, 0.5f * k * (1 - up), 0f, -0.6f * (1 - up) * k - 0.15f);
			twist(p, (up > 0 ? -0.25f : 0.25f) * k);
			p[RL][5] = 0.15f;
			p[LL][3] = -0.25f * k;
			shift(p, 0f, -0.6f * k, 0f);
		});
		dance("emote_headbang", "Headbang", "Tänze", 500, 0.45f, true, 0.1f, (p, t) -> {
			float s = sin(t / 0.45f * 2f * PI);
			p[H][3] = 0.35f + s * 0.55f;
			lean(p, 0.15f + s * 0.08f);
			rot(p, RA, -0.9f, 0f, 0.4f);
			rot(p, LA, -0.9f, 0f, -0.4f);
			p[RA][3] += s * 0.2f;
			p[LA][3] += s * 0.2f;
		});
		dance("emote_shimmy", "Schulter-Shimmy", "Tänze", 600, 0.4f, true, 0.1f, (p, t) -> {
			float s = sin(t / 0.4f * 2f * PI);
			rot(p, RA, -0.4f + s * 0.25f, 0f, 0.35f);
			rot(p, LA, -0.4f - s * 0.25f, 0f, -0.35f);
			twist(p, s * 0.2f);
			p[RA][1] += s * 0.6f;
			p[LA][1] -= s * 0.6f;
			squat(p, 0.25f);
		});
		dance("emote_handjive", "Hand-Tanz", "Tänze", 700, 4.0f, true, 1.3f, (p, t) -> {
			// Arme nacheinander: nach vorne, umdrehen, an die Schultern, an den Kopf, an die Hüfte
			int step = (int) (t / 0.5f) % 8;
			float hip = sin(t / 0.5f * PI) * 0.12f;
			boolean r = step % 2 == 0;
			float[][] seq = {{-1.5f, 0f}, {-1.5f, 0f}, {-1.5f, 0.0f}, {-1.5f, 0f},
					{-2.2f, -0.9f}, {-2.2f, -0.9f}, {-0.6f, -0.9f}, {-0.6f, -0.9f}};
			float[] a = seq[step];
			float[] prev = seq[(step + 7) % 8];
			rot(p, RA, r ? a[0] : prev[0], r ? a[1] : prev[1], 0.1f);
			rot(p, LA, r ? prev[0] : a[0], r ? -prev[1] : -a[1], -0.1f);
			p[B][4] = hip;
			p[RL][5] = hip;
			p[LL][5] = hip;
			shift(p, hip * 6f, 0f, 0f);
		});
		dance("emote_kazotsky", "Kosaken-Kick", "Tänze", 1100, 0.8f, true, 0.2f, (p, t) -> {
			// tief in der Hocke, Arme verschränkt, Beine kicken abwechselnd nach vorne
			float w = t / 0.8f * 2f * PI;
			float s = sin(w);
			squat(p, 0.85f);
			rot(p, RA, -1.45f, -0.8f, 0f);
			rot(p, LA, -1.35f, 0.8f, 0f);
			p[RA][2] -= 1f;
			p[LA][2] -= 1f;
			rot(p, RL, -1.3f * Math.max(0f, s), 0f, 0.15f);
			rot(p, LL, -1.3f * Math.max(0f, -s), 0f, -0.15f);
			shift(p, 0f, -Math.abs(cos(w)) * 0.8f, 0f);
		});
		dance("emote_moonwalk", "Moonwalk", "Tänze", 1200, 1.2f, true, 0.3f, (p, t) -> {
			// Füße gleiten abwechselnd nach hinten, Fersen heben sich
			float w = t / 1.2f * 2f * PI;
			float s = sin(w);
			float ph = frac(t / 1.2f);
			float half = (ph * 2f) % 1f;
			// ein Fuß gleitet flach nach hinten, der andere steht mit angehobener Ferse
			float glide = 3f - 6f * half;
			p[RL][2] = s > 0 ? -glide : 0f;
			p[LL][2] = s > 0 ? 0f : -glide;
			rot(p, RL, s > 0 ? 0f : 0.3f, 0f, 0f);
			rot(p, LL, s > 0 ? 0.3f : 0f, 0f, 0f);
			rot(p, RA, 0.3f * s, 0f, 0.15f);
			rot(p, LA, -0.3f * s, 0f, -0.15f);
			lean(p, 0.08f);
			p[H][4] = 0.35f;
		});
		dance("emote_spin", "Pirouette", "Tänze", 600, 1.0f, true, 0.35f, (p, t) -> {
			float a = t / 1.0f * 2f * PI;
			rot(p, RA, -2.9f, 0f, 0.3f);
			rot(p, LA, -2.9f, 0f, -0.3f);
			rot(p, RL, -0.5f, 0f, -0.25f);
			p[RL][1] -= 1.5f;
			shift(p, 0f, -1f, 0f);
			turn(p, a);
		});
	}

	private Dances() {
	}
}
