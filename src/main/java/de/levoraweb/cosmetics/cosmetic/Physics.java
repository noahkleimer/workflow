package de.levoraweb.cosmetics.cosmetic;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Physik für Cosmetics, pro Spieler: Geschwindigkeit und Beschleunigung aus der Position, daraus
 * Feder-Dämpfer-Systeme für Cape-Segmente, Pendel (Anhänger), nachziehende Pets, Bänder und Flügel.
 * Feste Teilschritte (1/120 s), damit es bei jeder FPS gleich aussieht. Frei von Minecraft-Klassen.
 */
public final class Physics {
	private static final float STEP = 1f / 120f;
	private static final Map<Object, Body> BODIES = new HashMap<>();
	private static long lastCleanup;

	/** Zustand eines Spielers zwischen den Frames. */
	static final class Body {
		final Motion m = new Motion();
		boolean init;
		long lastNanos, seen;
		double px, py, pz;
		float lastYaw;
		// geglättete Werte (Körper-Raum)
		float vf, vs, vy, turn, af, as;
		// Federn: Cape-Segmente
		final float[] cv = new float[Motion.CAPE_SEGS];
		float capeSideV;
		// Pendel
		float swXV, swZV;
		// Pets
		float lagXV, lagYV, lagZV, orbitV, yawV;
		// Bänder
		float trailV;
		// Flügel
		float ampV, foldV, glideV;
		float acc;
	}

	/**
	 * Einen Spieler aktualisieren und seinen Bewegungszustand liefern.
	 *
	 * @param key     z. B. die UUID
	 * @param x,y,z   Weltposition (Blöcke, interpoliert)
	 * @param yawDeg  Körper-Drehung (Grad, wie Minecraft: 0 = Süden)
	 * @param ground  steht auf dem Boden
	 * @param sneak   schleicht
	 * @param limb    Laufintensität 0..1
	 * @param nanos   System.nanoTime()
	 */
	public static synchronized Motion update(Object key, double x, double y, double z, float yawDeg,
											 boolean ground, boolean sneak, float limb, long nanos) {
		Body b = BODIES.computeIfAbsent(key, k -> new Body());
		Motion m = b.m;
		m.t = (System.currentTimeMillis() % 3_600_000L) / 1000f;
		m.limb = limb;
		m.sneak = sneak;
		m.ground = ground;
		b.seen = nanos;

		if (!b.init) {
			b.init = true;
			b.px = x;
			b.py = y;
			b.pz = z;
			b.lastYaw = yawDeg;
			b.lastNanos = nanos;
			settle(b);
			return m.copy();
		}
		float dt = (nanos - b.lastNanos) / 1e9f;
		// Zweiter Aufruf im selben Frame (z. B. Inventar-Vorschau): nichts weiterrechnen
		if (dt < 0.002f) return m.copy();
		b.lastNanos = nanos;
		if (dt > 0.25f) { // Pause, Teleport, Lag: neu ansetzen statt durchzuschwingen
			b.px = x;
			b.py = y;
			b.pz = z;
			b.lastYaw = yawDeg;
			return m.copy();
		}

		double dx = x - b.px, dy = y - b.py, dz = z - b.pz;
		b.px = x;
		b.py = y;
		b.pz = z;
		if (dx * dx + dy * dy + dz * dz > 16.0) { // Teleport
			dx = dy = dz = 0;
		}
		float yaw = (float) Math.toRadians(yawDeg);
		// vorwärts = (-sin, cos), links = (cos, sin) in Welt-x/z
		float wx = (float) (dx / dt), wy = (float) (dy / dt), wz = (float) (dz / dt);
		float fwd = -(float) Math.sin(yaw) * wx + (float) Math.cos(yaw) * wz;
		float side = (float) Math.cos(yaw) * wx + (float) Math.sin(yaw) * wz;
		float dYaw = wrapDeg(yawDeg - b.lastYaw);
		// Sprung um viele Grad in einem Frame (z. B. Inventar-Vorschau dreht das Modell): keine Drehung
		if (Math.abs(dYaw) > 45f) dYaw = 0f;
		b.lastYaw = yawDeg;
		float turn = (float) Math.toRadians(dYaw) / dt;

		// Glätten (Position springt pro Tick), Beschleunigung aus der geglätteten Geschwindigkeit
		float k = 1f - (float) Math.exp(-dt / 0.09f);
		float nf = b.vf + (fwd - b.vf) * k, ns = b.vs + (side - b.vs) * k;
		b.af += ((nf - b.vf) / dt - b.af) * k;
		b.as += ((ns - b.vs) / dt - b.as) * k;
		b.vf = nf;
		b.vs = ns;
		b.vy += (wy - b.vy) * k;
		b.turn += (clamp(turn, -12f, 12f) - b.turn) * (1f - (float) Math.exp(-dt / 0.06f));
		m.fwd = b.vf;
		m.side = b.vs;
		m.vy = b.vy;
		m.turn = b.turn;

		b.acc += dt;
		int n = 0;
		while (b.acc >= STEP && n < 30) {
			step(b, STEP);
			b.acc -= STEP;
			n++;
		}
		if (n == 30) b.acc = 0;

		if (nanos - lastCleanup > 10_000_000_000L) {
			lastCleanup = nanos;
			for (Iterator<Body> it = BODIES.values().iterator(); it.hasNext(); ) {
				if (nanos - it.next().seen > 30_000_000_000L) it.remove();
			}
		}
		return m.copy();
	}

	private static void settle(Body b) {
		for (int i = 0; i < 240; i++) step(b, STEP);
	}

	/** Ein fester Teilschritt aller Federn. */
	private static void step(Body b, float dt) {
		Motion m = b.m;
		float t = m.t;
		float fwd = b.vf, side = b.vs, vy = b.vy;
		float speed = (float) Math.sqrt(fwd * fwd + side * side);

		// ---------------------------------------------------------------- Cape
		// Fahrtwind von vorne und von unten (Fallen) hebt das Cape an, Rückwärtslaufen drückt es an den Körper
		float wind = Math.max(0f, fwd) * 0.24f + Math.max(0f, -vy) * 0.20f + speed * 0.04f;
		float lift = (float) Math.atan(wind);
		float body = m.sneak ? 0.50f : 0f; // Körper ist beim Schleichen nach vorne geneigt
		float back = Math.max(0f, -fwd) * 0.10f;
		for (int i = 0; i < Motion.CAPE_SEGS; i++) {
			float u = i / (float) (Motion.CAPE_SEGS - 1);
			float target = 0.06f + body + lift * (0.55f + 0.75f * u) - back + u * 0.06f
					+ (float) Math.sin(t * (2.2f + speed * 1.3f) - i * 0.85f) * (0.015f + wind * 0.12f) * (0.3f + u * 1.2f);
			float prev = i == 0 ? target : m.cape[i - 1];
			float ks = 140f - 95f * u;            // innen steif, außen locker
			float a = ks * (target - m.cape[i]) + 55f * (prev - m.cape[i]) - (9f - 3f * u) * b.cv[i];
			// Beschleunigen nach vorne schleudert das Cape nach hinten, Bremsen nach vorne
			a += b.af * 0.35f * (0.5f + u);
			b.cv[i] += a * dt;
			m.cape[i] += b.cv[i] * dt;
			// Körper ist im Weg: das Cape kann nicht in den Rücken bzw. die Beine
			float min = body - 0.02f;
			if (m.cape[i] < min) {
				m.cape[i] = min;
				if (b.cv[i] < 0) b.cv[i] *= -0.25f;
			}
			if (m.cape[i] > 1.45f) {
				m.cape[i] = 1.45f;
				if (b.cv[i] > 0) b.cv[i] = 0;
			}
		}
		float sideT = clamp(side * 0.18f - b.turn * 0.07f, -0.55f, 0.55f);
		b.capeSideV += (60f * (sideT - m.capeSide) - 8f * b.capeSideV) * dt;
		m.capeSide += b.capeSideV * dt;

		// ---------------------------------------------------------------- Pendel (Anhänger)
		// Kleines Pendel: ω² ≈ g/L; Beschleunigung nach vorne lässt es nach hinten ausschlagen.
		float w2 = 90f;
		float eqX = m.sneak ? -0.48f : 0f;
		float bob = m.ground ? (float) Math.sin(t * 9f) * m.limb * 3.5f : 0f;
		float ax = -w2 * (m.swingX - eqX) - 2.2f * b.swXV + b.af * 1.6f + bob;
		b.swXV += ax * dt;
		m.swingX += b.swXV * dt;
		if (m.swingX > 0.18f) { // liegt an der Brust an
			m.swingX = 0.18f;
			if (b.swXV > 0) b.swXV *= -0.3f;
		}
		m.swingX = Math.max(-1.2f, m.swingX);
		float az = -w2 * m.swingZ - 2.2f * b.swZV + b.as * 1.6f - b.turn * speed * 0.9f
				+ (float) Math.cos(t * 4.5f) * m.limb * 2.0f;
		b.swZV += az * dt;
		m.swingZ = clamp(m.swingZ + b.swZV * dt, -1.0f, 1.0f);

		// ---------------------------------------------------------------- Bänder, Haare, Schwänze
		float trailT = 0.18f + (float) Math.atan(Math.max(0f, fwd) * 0.45f + Math.max(0f, -vy) * 0.3f) * 1.1f
				+ (m.sneak ? 0.3f : 0f);
		b.trailV += (45f * (trailT - m.trail) - 7f * b.trailV) * dt;
		m.trail += b.trailV * dt;
		m.flutter = (float) Math.sin(t * (5f + speed * 2.5f)) * (0.05f + speed * 0.035f)
				+ (float) Math.sin(t * 13.7f) * speed * 0.012f;

		// ---------------------------------------------------------------- Pets
		// Pets bleiben durch ihre Trägheit hinter der Bewegung zurück und laufen hinterher.
		float lagT = clamp(-side * 16f * 0.30f, -12f, 12f);      // +x = links
		float lagTz = clamp(fwd * 16f * 0.34f, -10f, 16f);        // vorwärts -> nach hinten (+z)
		float lagTy = clamp(vy * 16f * 0.12f, -6f, 6f);           // beim Fallen etwas oben
		float kp = 16f, cp = 6.5f;
		b.lagXV += (kp * (lagT - m.lagX) - cp * b.lagXV) * dt;
		b.lagZV += (kp * (lagTz - m.lagZ) - cp * b.lagZV) * dt;
		b.lagYV += (kp * (lagTy - m.lagY) - cp * b.lagYV) * dt;
		m.lagX += b.lagXV * dt;
		m.lagZ += b.lagZV * dt;
		m.lagY += b.lagYV * dt;
		float orbitT = clamp(-b.turn * 0.16f, -0.9f, 0.9f);
		b.orbitV += (20f * (orbitT - m.orbit) - 7f * b.orbitV) * dt;
		m.orbit += b.orbitV * dt;
		float yawT = 0f;
		if (speed > 0.6f) yawT = (float) Math.atan2(-side, fwd) * Math.min(1f, (speed - 0.6f) * 1.5f);
		float dyaw = wrapRad(yawT - m.petYaw);
		b.yawV += (14f * dyaw - 6f * b.yawV) * dt;
		m.petYaw = wrapRad(m.petYaw + b.yawV * dt);

		// ---------------------------------------------------------------- Flügel
		float ampT;
		float glideT = 0f;
		if (!m.ground && vy < -1.0f) { // Fallen: Flügel ausbreiten und gleiten
			glideT = 1f;
			ampT = 0.05f;
		} else if (!m.ground && vy > 0.4f) { // Sprung: kräftige Schläge
			ampT = 0.55f;
		} else {
			ampT = 0.06f + m.limb * 0.08f + speed * 0.01f;
		}
		b.ampV += (18f * (ampT - m.flapAmp) - 7f * b.ampV) * dt;
		m.flapAmp = Math.max(0f, m.flapAmp + b.ampV * dt);
		b.glideV += (22f * (glideT - m.glide) - 8f * b.glideV) * dt;
		m.glide = clamp(m.glide + b.glideV * dt, 0f, 1.1f);
		float foldT = m.sneak ? 1f : 0f;
		b.foldV += (30f * (foldT - m.fold) - 9f * b.foldV) * dt;
		m.fold = clamp(m.fold + b.foldV * dt, -0.1f, 1.1f);
		m.flapPhase += dt * (2.0f + m.flapAmp * 13f);
		if (m.flapPhase > 1000f) m.flapPhase -= (float) (Math.PI * 2 * 150);
	}

	static float clamp(float v, float lo, float hi) {
		return v < lo ? lo : v > hi ? hi : v;
	}

	private static float wrapDeg(float d) {
		d %= 360f;
		if (d > 180f) d -= 360f;
		if (d < -180f) d += 360f;
		return d;
	}

	private static float wrapRad(float a) {
		float tp = (float) (Math.PI * 2);
		a %= tp;
		if (a > Math.PI) a -= tp;
		if (a < -Math.PI) a += tp;
		return a;
	}

	private Physics() {
	}
}
