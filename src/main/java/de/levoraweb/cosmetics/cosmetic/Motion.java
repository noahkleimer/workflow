package de.levoraweb.cosmetics.cosmetic;

/**
 * Bewegungs- und Physikzustand eines Spielers für einen Frame. Wird von {@link Physics} pro Spieler
 * berechnet und an die Animationen der Cosmetics weitergereicht. Frei von Minecraft-Klassen.
 * <p>
 * Modell-Koordinaten wie im Spielermodell: -z = vorne, +x = linke Körperseite, +y = unten.
 */
public final class Motion {
	public static final int CAPE_SEGS = 8;

	/** Zeit in Sekunden, Laufintensität 0..1. */
	public float t, limb;
	public boolean sneak, ground = true;

	/** Geschwindigkeit im Körper-Raum (Blöcke/s): vorwärts, nach links, nach oben; Drehrate (rad/s). */
	public float fwd, side, vy, turn;

	/** Cape: absolute Winkel der Segmente (rad, 0 = senkrecht nach unten, + = nach hinten weg). */
	public final float[] cape = new float[CAPE_SEGS];
	/** Cape seitlich (rz, rad). */
	public float capeSide;

	/** Pendel (Anhänger, Quasten): Drehung um x (+ = nach hinten) und um z (wie rz im Modell). */
	public float swingX, swingZ;

	/** Nachzieh-Winkel für Bänder, Haare und Schwänze (rad, + = nach hinten wehend), plus Flattern. */
	public float trail, flutter;

	/** Pets: Versatz durch Trägheit (Modell-Pixel), Drehung um den Spieler, Blickrichtung (rad). */
	public float lagX, lagY, lagZ, orbit, petYaw;

	/** Flügel: Phase (rad, läuft durch), Amplitude, eingeklappt (Schleichen) 0..1, Gleiten 0..1. */
	public float flapPhase, flapAmp, fold, glide;

	/** Getragene Ausrüstung: Hüte und Capes machen Platz bzw. werden bei Elytren ausgeblendet. */
	public boolean helmet, chest, elytra;

	public Motion() {
		for (int i = 0; i < CAPE_SEGS; i++) cape[i] = 0.08f + i * 0.012f;
		flapAmp = 0.1f;
	}

	/** Ruhezustand (für Vorschaubilder). */
	public static Motion rest(float t) {
		Motion m = new Motion();
		m.t = t;
		m.flapPhase = t * 2.2f;
		m.flutter = (float) Math.sin(t * 3.1f) * 0.05f;
		m.trail = 0.25f;
		return m;
	}

	public Motion copy() {
		Motion m = new Motion();
		m.t = t;
		m.limb = limb;
		m.sneak = sneak;
		m.ground = ground;
		m.fwd = fwd;
		m.side = side;
		m.vy = vy;
		m.turn = turn;
		System.arraycopy(cape, 0, m.cape, 0, CAPE_SEGS);
		m.capeSide = capeSide;
		m.swingX = swingX;
		m.swingZ = swingZ;
		m.trail = trail;
		m.flutter = flutter;
		m.lagX = lagX;
		m.lagY = lagY;
		m.lagZ = lagZ;
		m.orbit = orbit;
		m.petYaw = petYaw;
		m.flapPhase = flapPhase;
		m.flapAmp = flapAmp;
		m.fold = fold;
		m.glide = glide;
		m.helmet = helmet;
		m.chest = chest;
		m.elytra = elytra;
		return m;
	}
}
