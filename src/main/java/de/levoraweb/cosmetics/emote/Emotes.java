package de.levoraweb.cosmetics.emote;

import de.levoraweb.cosmetics.cosmetic.AnimeItems;
import de.levoraweb.cosmetics.cosmetic.Attach;
import de.levoraweb.cosmetics.cosmetic.Cosmetic;
import de.levoraweb.cosmetics.cosmetic.PieceBuilder;
import de.levoraweb.cosmetics.cosmetic.Slot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Alle Emotes: Posen als Funktionen über die Zeit, Effekte als Quader-Modelle.
 * Winkel wie im Vanilla-Modell: Arm xRot negativ = nach vorne/oben, rechter Arm zRot positiv = zur Seite.
 */
public final class Emotes {
	public static final List<Emote> ALL = new ArrayList<>();
	private static final Map<String, Emote> BY_ID = new HashMap<>();

	/** Laufzeit des aktuellen Emotes (für Effekt-Animationen). */
	public static float time;
	/** Aktuelle Streckung des rechten Arms (Gum-Gum). */
	public static float stretch = 1f;

	private static final float PI = (float) Math.PI;
	private static final int H = 0, B = 1, RA = 2, LA = 3, RL = 4, LL = 5;

	public static Emote get(String id) {
		return BY_ID.get(id);
	}

	private static void reg(Emote e) {
		ALL.add(e);
		BY_ID.put(e.id, e);
	}

	/** Sammlung = Teil vor dem Doppelpunkt (wie bei Cosmetics). */
	public static String collectionOf(Emote e) {
		int i = e.name.indexOf(':');
		return i > 0 ? e.name.substring(0, i) : "Basis";
	}

	/** Zeitpunkt (Sekunden), der im Vorschaubild gezeigt wird. */
	public static float thumbTime(Emote e) {
		return switch (e.id) {
			case "emote_jjk_purple" -> 2.2f;
			case "emote_db_kamehameha" -> 2.3f;
			case "emote_op_gomu" -> 1.05f;
			case "emote_hxh_jajanken" -> 1.7f;
			case "emote_slayer_water" -> 0.45f;
			case "emote_bow" -> 1.2f;
			default -> e.loop ? e.length * 0.3f : e.length * 0.5f;
		};
	}

	// ------------------------------------------------------------------ Pose-Mathematik
	/**
	 * Berechnet die Emote-Pose und mischt sie über die Ein-/Ausblendzeit mit der aktuellen (Vanilla-)Pose.
	 * parts wird überschrieben.
	 */
	public static void apply(Emote e, float[][] parts, float t) {
		float lt = e.loop ? t % e.length : Math.min(t, e.length);
		time = lt;
		stretch = 1f;
		float[][] target = Attach.restPose();
		// Kopfblick übernehmen (der Spieler kann weiter umherschauen)
		target[H][3] = parts[H][3] * 0.5f;
		target[H][4] = parts[H][4];
		e.pose.apply(target, lt);
		float w = Math.min(1f, t / 0.18f);
		if (!e.loop) w = Math.min(w, Math.max(0f, (e.length - t) / 0.18f));
		w = w * w * (3f - 2f * w);
		for (int i = 0; i < parts.length; i++) {
			for (int k = 0; k < 7; k++) parts[i][k] += (target[i][k] - parts[i][k]) * w;
		}
	}

	private static void rot(float[][] p, int i, float x, float y, float z) {
		p[i][3] = x;
		p[i][4] = y;
		p[i][5] = z;
	}

	/** Ganzen Körper verschieben (z. B. Hüpfen). */
	private static void shift(float[][] p, float dx, float dy, float dz) {
		for (float[] q : p) {
			q[0] += dx;
			q[1] += dy;
			q[2] += dz;
		}
	}

	/** Oberkörper um die Hüfte nach vorne neigen (a > 0) – Kopf und Arme folgen. */
	private static void lean(float[][] p, float a) {
		float c = (float) Math.cos(a), s = (float) Math.sin(a);
		float ny = 12f - 12f * c, nz = -12f * s;
		p[B][1] = ny;
		p[B][2] = nz;
		p[B][3] += a;
		p[H][1] = ny;
		p[H][2] = nz;
		p[H][3] += a * 0.6f;
		for (int i = RA; i <= LA; i++) {
			float sx = i == RA ? -5f : 5f;
			p[i][0] = sx;
			p[i][1] = ny + 2f * c;
			p[i][2] = nz + 2f * s;
			p[i][3] += a;
		}
	}

	private static float ease(float x) {
		x = Math.max(0f, Math.min(1f, x));
		return x * x * (3f - 2f * x);
	}

	private static float lerp(float a, float b, float k) {
		return a + (b - a) * k;
	}

	private static float sin(float v) {
		return (float) Math.sin(v);
	}

	private static float frac(float v) {
		return v - (float) Math.floor(v);
	}

	// ------------------------------------------------------------------ Effekte
	private static Cosmetic fx(String id, Consumer<PieceBuilder> d) {
		return new Cosmetic("emote_fx_" + id, id, Slot.AURA, Attach.BODY, d, Emotes::fxAnim);
	}

	/** Effekt-Animationen (nutzen die Emote-Zeit) + die allgemeinen Effekt-Tags aus AnimeItems. */
	private static void fxAnim(Cosmetic.Piece p, float t, float limb, boolean sneak) {
		String tag = p.tag;
		float et = time;
		switch (tag.charAt(0)) {
			case 'O' -> { // Orbit um den Pivot (Index = 2. Zeichen)
				int i = tag.charAt(1) - '0';
				float a = t * 3.2f + i * 2f * PI / 8f;
				p.px = p.baseX + (float) Math.cos(a) * 6.5f;
				p.pz = p.baseZ + (float) Math.sin(a) * 6.5f;
				p.py = p.baseY + sin(t * 4f + i) * 1.2f;
				p.rx = t * 2f;
				p.ry = t * 3f;
			}
			case 'G' -> { // Gum-Gum-Aufprall an der gestreckten Faust
				float k = Math.max(0f, sin(PI * (et - 0.6f) / 0.9f));
				p.py = p.baseY * Math.max(1f, stretch);
				p.hidden = et < 0.6f || et > 1.5f || k < 0.55f;
				p.rz = p.baseRz + t * 6f;
			}
			case 'S' -> { // schnelle Rotation (Rasengan)
				p.rx = p.baseRx + t * 9f;
				p.ry = p.baseRy + t * 7f;
			}
			case 'R' -> { // Rasengan-Ring
				int i = tag.charAt(1) - '0';
				float a = t * 12f + i * 2f * PI / 6f;
				p.px = p.baseX + (float) Math.cos(a) * 2.6f;
				p.pz = p.baseZ + (float) Math.sin(a) * 2.6f;
				p.py = p.baseY + sin(a * 2f) * 0.8f;
			}
			case 'P' -> { // Hollow Purple: Blau/Rot kreisen, dann verschmelzen
				float ph = et;
				boolean merged = ph > 1.7f;
				char c = tag.charAt(1);
				if (c == 'b' || c == 'r') {
					float a = t * 5f + (c == 'b' ? 0f : PI);
					float r = merged ? 0f : 4.2f * (1f - ease((ph - 0.9f) / 0.8f));
					p.px = p.baseX + (float) Math.cos(a) * r;
					p.pz = p.baseZ + (float) Math.sin(a) * r * 0.5f;
					p.py = p.baseY + (float) Math.sin(a) * r * 0.6f;
					p.hidden = merged;
					p.rx = t * 4f;
					p.ry = t * 3f;
				} else {
					p.hidden = !merged;
					p.rx = p.baseRx + t * 5f;
					p.ry = p.baseRy + t * 4f;
				}
			}
			case 'K' -> { // Kamehameha
				char c = tag.charAt(1);
				if (c == 'c') { // Ladekugel an der Hüfte
					p.hidden = et > 1.9f;
					p.rx = t * 6f;
					p.ry = t * 5f;
				} else if (c == 'b') { // Strahl
					p.hidden = et < 1.9f;
					p.rz = p.baseRz + t * 3f;
				} else if (c == 'f') { // Kugel vor den Händen
					p.hidden = et < 1.9f;
					p.rx = t * 7f;
					p.ry = t * 6f;
				}
			}
			case 'J' -> { // Jajanken: Faust lädt sich auf
				int stage = tag.charAt(1) - '0';
				p.hidden = et < 0.3f + stage * 0.45f;
				p.rx = p.baseRx + t * 4f * (stage % 2 == 0 ? 1 : -1);
				p.ry = p.baseRy + t * 3f;
			}
			case 'Q' -> { // Schockwelle am Boden (Haki)
				int i = tag.charAt(1) - 'a';
				float ph = frac(et / 1.2f);
				float a = i * 2f * PI / 16f;
				float r = 2f + ph * 15f;
				p.px = (float) Math.cos(a) * r;
				p.pz = (float) Math.sin(a) * r;
				p.ry = -a;
				p.hidden = ph > 0.85f;
			}
			case 'D' -> { // Gebietserweiterung: Ring aus Leere-Splittern
				int i = tag.charAt(1) - 'a';
				float a = i * 2f * PI / 18f + t * 0.6f;
				float r = 9f + sin(t * 2f + i) * 0.8f;
				p.px = (float) Math.cos(a) * r;
				p.pz = (float) Math.sin(a) * r;
				p.py = 4f + (i % 3) * 7f + sin(t * 1.4f + i * 0.7f) * 2f;
				p.ry = -a;
				p.rx = t * (0.6f + (i % 4) * 0.2f);
			}
			case 'W' -> p.hidden = false; // Schwert in der Hand
			default -> AnimeItems.fx(p, t, limb, sneak);
		}
	}

	// ------------------------------------------------------------------ Registrierung
	static {
		// =========================================================== Basis (gratis)
		reg(new Emote("emote_wave", "Winken", 2.6f, false, false, 0, 0xFF7EC8F0, (p, t) -> {
			rot(p, RA, -0.2f, 0f, 2.55f + sin(t * 11f) * 0.35f);
			rot(p, H, p[H][3], p[H][4], sin(t * 2f) * 0.08f);
		}, null));
		reg(new Emote("emote_bow", "Verbeugen", 2.4f, false, false, 0, 0xFFB0B0C8, (p, t) -> {
			float k = ease(t / 0.6f) * ease((2.4f - t) / 0.6f);
			lean(p, 0.85f * k);
			p[RA][5] = 0.08f;
			p[LA][5] = -0.08f;
		}, null));
		reg(new Emote("emote_clap", "Klatschen", 0.5f, true, false, 0, 0xFFFFD84A, (p, t) -> {
			float k = Math.abs(sin(t * 2f * PI));
			rot(p, RA, -1.25f, -0.25f - 0.35f * k, 0f);
			rot(p, LA, -1.25f, 0.25f + 0.35f * k, 0f);
		}, null));

		// =========================================================== One Piece
		reg(new Emote("emote_op_gear5", "One Piece: Gear-5-Tanz", 1.2f, true, false, 900, 0xFFFFFFFF, (p, t) -> {
			float w = t / 1.2f * 2f * PI;
			shift(p, 0f, -Math.abs(sin(w)) * 2.2f, 0f);
			rot(p, RA, sin(w) * 0.3f, 0f, 2.5f + sin(w * 2f) * 0.45f);
			rot(p, LA, -sin(w) * 0.3f, 0f, -2.5f + sin(w * 2f + PI) * 0.45f);
			rot(p, RL, sin(w) * 0.5f, 0f, 0.22f + sin(w * 2f) * 0.12f);
			rot(p, LL, -sin(w) * 0.5f, 0f, -0.22f - sin(w * 2f) * 0.12f);
			rot(p, H, -0.35f, sin(w) * 0.25f, sin(w * 0.5f) * 0.3f);
		}, fx("gear5", b -> {
			b.attach(Attach.HEAD).glow(true);
			for (int i = 0; i < 8; i++) {
				b.color(i % 2 == 0 ? 0xFFFFFF : 0xEDEDF2);
				float s = i % 2 == 0 ? 2.2f : 1.6f;
				b.boxRot("O" + i, 0f, -5f, 0f, 0, 0, 0, -s / 2f, -s / 2f, -s / 2f, s, s, s);
			}
			b.glow(false);
		})));
		reg(new Emote("emote_op_gomu", "One Piece: Gum-Gum-Pistole", 2.0f, false, false, 700, 0xFFE4342E, (p, t) -> {
			float back = ease(t / 0.5f) * (1f - ease((t - 0.55f) / 0.12f));
			float punch = ease((t - 0.55f) / 0.12f) * (1f - ease((t - 1.55f) / 0.3f));
			float k = Math.max(0f, sin(PI * (t - 0.6f) / 0.9f));
			stretch = 1f + 3.2f * (t > 0.6f && t < 1.5f ? k : 0f);
			rot(p, RA, lerp(0.9f * back, -PI / 2f, punch), 0f, 0.05f);
			p[RA][6] = stretch;
			rot(p, LA, -0.4f * back - 0.2f * punch, 0f, -0.15f);
			p[B][4] = -0.25f * back + 0.15f * punch;
			rot(p, RL, -0.3f * punch, 0f, 0.05f);
			rot(p, LL, 0.35f * punch, 0f, -0.05f);
		}, fx("gomu", b -> {
			b.attach(Attach.RIGHT_ARM).glow(true).color(0xFFF2B0);
			b.boxRot("G", -1f, 11.5f, 0f, 0, 0, PI / 4f, -1.6f, -0.3f, -1.6f, 3.2f, 0.6f, 3.2f);
			b.color(0xFFFFFF);
			b.boxRot("G", -1f, 11.5f, 0f, 0, 0, 0f, -2.6f, -0.2f, -0.4f, 5.2f, 0.4f, 0.8f);
			b.boxRot("G", -1f, 11.5f, 0f, 0, 0, 0f, -0.4f, -0.2f, -2.6f, 0.8f, 0.4f, 5.2f);
			b.color(0xFF8A3A);
			b.boxRot("G", -1f, 11.5f, 0f, 0, 0, PI / 4f, -0.9f, -0.5f, -0.9f, 1.8f, 1.0f, 1.8f);
			b.glow(false);
		})));
		reg(new Emote("emote_op_haki", "One Piece: Königshaki", 2.4f, true, false, 1200, 0xFFFF1A2A, (p, t) -> {
			rot(p, RA, 0.1f, 0f, 0.35f);
			rot(p, LA, 0.1f, 0f, -0.35f);
			rot(p, RL, 0f, 0f, 0.12f);
			rot(p, LL, 0f, 0f, -0.12f);
			p[H][3] = 0.2f;
			shift(p, sin(t * 47f) * 0.12f, 0f, 0f);
		}, fx("haki", b -> {
			AnimeItems.hakiBolts(b, 0x120808, 0xFF1A2A);
			b.attach(Attach.ROOT).color(0xFF1A2A).glow(true);
			for (int i = 0; i < 16; i++)
				b.boxRot("Q" + (char) ('a' + i), 0, 23.6f, 0, 0, 0, 0, -0.8f, -0.3f, -0.4f, 1.6f, 0.6f, 0.8f);
			b.glow(false);
		})));

		// =========================================================== Naruto
		reg(new Emote("emote_naruto_run", "Naruto: Ninja-Lauf", 0.5f, true, true, 600, 0xFFF07A1E, (p, t) -> {
			float w = t / 0.5f * 2f * PI;
			lean(p, 0.4f);
			p[RA][3] += 1.25f;
			p[LA][3] += 1.25f;
			p[RA][5] = 0.12f;
			p[LA][5] = -0.12f;
			rot(p, RL, sin(w) * 1.0f, 0f, 0f);
			rot(p, LL, -sin(w) * 1.0f, 0f, 0f);
			p[H][3] = 0.05f;
			shift(p, 0f, -Math.abs(sin(w)) * 0.6f, 0f);
		}, null));
		reg(new Emote("emote_naruto_rasengan", "Naruto: Spiralkugel", 2f, true, false, 1100, 0xFF4FA8FF, (p, t) -> {
			lean(p, 0.12f);
			p[RA][3] += -1.4f;
			p[RA][4] = -0.2f;
			p[LA][3] += -1.15f;
			p[LA][4] = 0.6f;
			p[LA][5] = -0.2f;
			rot(p, RL, -0.35f, 0f, 0.1f);
			rot(p, LL, 0.3f, 0f, -0.1f);
		}, fx("rasengan", b -> {
			b.attach(Attach.RIGHT_ARM).glow(true);
			b.color(0xEAF6FF);
			b.boxRot("S", -1f, 13.2f, 0f, 0, 0, 0, -1f, -1f, -1f, 2f, 2f, 2f);
			b.color(0x4FA8FF);
			b.boxRot("S", -1f, 13.2f, 0f, PI / 4f, PI / 4f, 0, -1.7f, -1.7f, -1.7f, 3.4f, 3.4f, 3.4f);
			b.color(0x7EC8FF);
			b.boxRot("S", -1f, 13.2f, 0f, 0, PI / 4f, PI / 4f, -1.5f, -1.5f, -1.5f, 3f, 3f, 3f);
			for (int i = 0; i < 6; i++) {
				b.color(i % 2 == 0 ? 0xFFFFFF : 0x9FE6FF);
				b.boxRot("R" + i, -1f, 13.2f, 0f, 0, 0, 0, -0.35f, -0.35f, -0.35f, 0.7f, 0.7f, 0.7f);
			}
			b.glow(false);
		})));
		reg(new Emote("emote_naruto_signs", "Naruto: Fingerzeichen", 2.1f, true, false, 500, 0xFF3E8A2E, (p, t) -> {
			int s = (int) (t / 0.35f) % 6;
			float[][] v = {{-1.0f, 0.62f, 0f}, {-1.3f, 0.5f, 0.2f}, {-0.9f, 0.7f, -0.15f},
					{-1.45f, 0.45f, 0.1f}, {-1.1f, 0.55f, 0.3f}, {-1.25f, 0.65f, 0f}};
			rot(p, RA, v[s][0], -v[s][1], v[s][2]);
			rot(p, LA, v[s][0], v[s][1], -v[s][2]);
			p[H][3] = 0.25f;
		}, fx("leaves", b -> AnimeItems.waterRing(b, 0x3E8A2E, 0x8FD36A))));

		// =========================================================== Jujutsu Kaisen
		reg(new Emote("emote_jjk_purple", "Jujutsu Kaisen: Hollow Purple", 3f, true, false, 1400, 0xFF9B5CF0, (p, t) -> {
			rot(p, RA, -PI / 2f + 0.05f, -0.1f, 0f);
			rot(p, LA, -0.5f, 0.4f, -0.25f);
			p[H][3] = 0.05f;
			rot(p, RL, -0.25f, 0f, 0.08f);
			rot(p, LL, 0.2f, 0f, -0.08f);
		}, fx("purple", b -> {
			b.attach(Attach.RIGHT_ARM).glow(true);
			b.color(0x2E6ED8);
			b.boxRot("Pb", -1f, 15f, 0f, 0, 0, 0, -1.2f, -1.2f, -1.2f, 2.4f, 2.4f, 2.4f);
			b.color(0x9FD0FF);
			b.boxRot("Pb", -1f, 15f, 0f, 0, 0, 0, -0.6f, -0.6f, -0.6f, 1.2f, 1.2f, 1.2f);
			b.color(0xC8102E);
			b.boxRot("Pr", -1f, 15f, 0f, 0, 0, 0, -1.2f, -1.2f, -1.2f, 2.4f, 2.4f, 2.4f);
			b.color(0xFF8AA0);
			b.boxRot("Pr", -1f, 15f, 0f, 0, 0, 0, -0.6f, -0.6f, -0.6f, 1.2f, 1.2f, 1.2f);
			b.color(0x6A31D9);
			b.boxRot("Pp", -1f, 16f, 0f, 0, 0, 0, -2.6f, -2.6f, -2.6f, 5.2f, 5.2f, 5.2f);
			b.color(0x8B4FE0);
			b.boxRot("Pp", -1f, 16f, 0f, PI / 4f, PI / 4f, 0, -2.5f, -2.5f, -2.5f, 5f, 5f, 5f);
			b.color(0xF2E8FF);
			b.boxRot("Pp", -1f, 16f, 0f, 0, 0, 0, -1.2f, -1.2f, -1.2f, 2.4f, 2.4f, 2.4f);
			b.glow(false);
		})));
		reg(new Emote("emote_jjk_domain", "Jujutsu Kaisen: Gebietserweiterung", 3f, true, false, 1500, 0xFF3A1E6A, (p, t) -> {
			rot(p, RA, -2.05f, -0.55f, 0.35f);
			rot(p, LA, 0.05f, 0f, -0.08f);
			p[H][3] = -0.05f;
		}, fx("domain", b -> {
			b.attach(Attach.ROOT);
			for (int i = 0; i < 18; i++) {
				b.color(i % 3 == 0 ? 0x9B5CF0 : (i % 3 == 1 ? 0x0E0A1A : 0xF2E8FF)).glow(i % 3 != 1);
				float s = i % 3 == 1 ? 2.2f : 1.0f;
				b.boxRot("D" + (char) ('a' + i), 0, 0, 0, 0, 0, 0, -s / 2f, -s / 2f, -s / 2f, s, s * 1.4f, s);
			}
			b.glow(false);
		})));

		// =========================================================== Dragon Ball
		reg(new Emote("emote_db_kamehameha", "Dragon Ball: Kamehameha", 3.6f, false, false, 1600, 0xFF39C8FF, (p, t) -> {
			float fire = ease((t - 1.8f) / 0.15f);
			float charge = 1f - fire;
			rot(p, RA, lerp(0.55f, -PI / 2f, fire), lerp(0.35f, -0.2f, fire), lerp(0.05f, 0f, fire));
			rot(p, LA, lerp(0.45f, -PI / 2f, fire), lerp(0.75f, 0.2f, fire), lerp(-0.55f, 0f, fire));
			rot(p, RL, -0.4f * charge - 0.25f * fire, 0f, 0.12f);
			rot(p, LL, 0.35f, 0f, -0.12f);
			p[B][4] = 0.35f * charge;
			p[H][4] = 0.3f * charge;
			shift(p, 0f, 0f, -0.6f * fire);
		}, fx("kamehameha", b -> {
			b.attach(Attach.BODY).glow(true);
			b.color(0x39C8FF);
			b.boxRot("Kc", -5.4f, 10.5f, -2.5f, 0, 0, 0, -1.3f, -1.3f, -1.3f, 2.6f, 2.6f, 2.6f);
			b.color(0xEAFBFF);
			b.boxRot("Kc", -5.4f, 10.5f, -2.5f, 0, 0, 0, -0.7f, -0.7f, -0.7f, 1.4f, 1.4f, 1.4f);
			b.color(0x39C8FF);
			b.boxRot("Kf", 0f, 5.5f, -13f, 0, 0, 0, -2.6f, -2.6f, -2.6f, 5.2f, 5.2f, 5.2f);
			b.color(0xEAFBFF);
			b.boxRot("Kf", 0f, 5.5f, -13f, 0, 0, 0, -1.6f, -1.6f, -1.6f, 3.2f, 3.2f, 3.2f);
			b.color(0x39C8FF);
			b.boxRot("Kb", 0f, 5.5f, -14f, 0, 0, 0, -2f, -2f, -60f, 4f, 4f, 60f);
			b.color(0x7EE8FF);
			b.boxRot("Kb", 0f, 5.5f, -14f, 0, 0, PI / 4f, -1.8f, -1.8f, -60f, 3.6f, 3.6f, 60f);
			b.color(0xFFFFFF);
			b.boxRot("Kb", 0f, 5.5f, -14f, 0, 0, 0, -1f, -1f, -60f, 2f, 2f, 60f);
			b.glow(false);
		})));
		reg(new Emote("emote_db_powerup", "Dragon Ball: Power-Up", 1f, true, false, 1300, 0xFFFFD23F, (p, t) -> {
			rot(p, RA, 0.2f, 0f, 0.5f);
			rot(p, LA, 0.2f, 0f, -0.5f);
			rot(p, RL, 0f, 0f, 0.28f);
			rot(p, LL, 0f, 0f, -0.28f);
			p[H][3] = -0.3f;
			shift(p, sin(t * 60f) * 0.2f, 0.6f + sin(t * 43f) * 0.15f, 0f);
		}, fx("powerup", b -> AnimeItems.flameAura(b, 0xFFD23F, 0xFFF4B0, 0xFFB020, 0x7EE8FF))));

		// =========================================================== Hunter x Hunter
		reg(new Emote("emote_hxh_jajanken", "Hunter x Hunter: Jajanken", 2.8f, false, false, 1200, 0xFFFFB02E, (p, t) -> {
			float punch = ease((t - 1.8f) / 0.12f);
			rot(p, RA, lerp(-2.85f, -PI / 2f, punch), 0f, lerp(0.3f, 0f, punch));
			rot(p, LA, lerp(-0.7f, 0.5f, punch), 0.2f, -0.1f);
			rot(p, RL, -0.35f, 0f, 0.3f);
			rot(p, LL, 0.3f, 0f, -0.3f);
			shift(p, 0f, 1.2f, 0f);
			p[H][3] = lerp(-0.2f, 0.05f, punch);
		}, fx("jajanken", b -> {
			b.attach(Attach.RIGHT_ARM).glow(true);
			int[] cols = {0xFFFCE8, 0xFFD858, 0xFF9A2E, 0xFFB84A};
			for (int s = 0; s < 4; s++) {
				b.color(cols[s]);
				float r = 1.2f + s * 0.55f;
				b.boxRot("J" + s, -1f, 11.5f, 0f, PI / 4f * (s % 2), PI / 4f * ((s + 1) % 2), 0, -r, -r, -r, 2 * r, 2 * r, 2 * r);
			}
			b.glow(false);
		})));

		// =========================================================== Dämonenjäger
		reg(new Emote("emote_slayer_water", "Dämonenjäger: Wasseratmung", 1.6f, true, false, 1100, 0xFF3E9AF0, (p, t) -> {
			float k = ease(frac(t / 1.6f) * 1.6f / 0.9f);
			rot(p, RA, lerp(-2.7f, -0.35f, k), lerp(0.6f, -0.7f, k), lerp(0.2f, 0.1f, k));
			rot(p, LA, -0.6f, 0.3f, -0.15f);
			rot(p, RL, -0.45f, 0f, 0.15f);
			rot(p, LL, 0.4f, 0f, -0.15f);
			p[B][4] = lerp(0.3f, -0.3f, k);
		}, fx("water", b -> {
			b.attach(Attach.RIGHT_ARM);
			b.color(0x2E4A9A);
			b.boxRot("W", -1f, 10.4f, 0f, 0, 0, 0, -0.45f, -0.45f, -1.2f, 0.9f, 0.9f, 3.8f);
			b.color(0xFF5A1A);
			b.boxRot("W", -1f, 10.4f, 0f, 0, 0, 0, -1.0f, -1.0f, -1.6f, 2.0f, 2.0f, 0.4f);
			b.color(0x2E6AD8).glow(true);
			b.boxRot("W", -1f, 10.4f, 0f, 0, 0, 0, -0.2f, -0.55f, -13.6f, 0.4f, 1.1f, 12f);
			b.color(0xBFE6FF);
			b.boxRot("W", -1f, 10.4f, 0f, 0, 0, 0, -0.25f, 0.2f, -13.2f, 0.5f, 0.35f, 11.6f);
			b.glow(false);
			AnimeItems.waterRing(b, 0x3E9AF0, 0xEAF6FF);
		})));
	}

	private Emotes() {
	}
}
