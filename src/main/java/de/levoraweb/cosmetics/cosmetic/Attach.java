package de.levoraweb.cosmetics.cosmetic;

/**
 * An welchem Körperteil ein Quader hängt (bewegt sich mit dessen Position und Rotation).
 * Die Ruhe-Pivots entsprechen dem Vanilla-Spielermodell (für Vorschaubilder und Emote-Posen).
 */
public enum Attach {
	HEAD(0, 0, 0),
	BODY(0, 0, 0),
	RIGHT_ARM(-5, 2, 0),
	LEFT_ARM(5, 2, 0),
	RIGHT_LEG(-1.9f, 12, 0),
	LEFT_LEG(1.9f, 12, 0),
	/** Modell-Ursprung ohne Körperteil-Rotation (z. B. Begleiter am Boden). */
	ROOT(0, 0, 0);

	public final float restX, restY, restZ;

	Attach(float x, float y, float z) {
		this.restX = x;
		this.restY = y;
		this.restZ = z;
	}

	/** Anzahl der Körperteile mit eigener Pose (ohne ROOT). */
	public static final int PARTS = 6;

	/** Ruhepose aller Körperteile: x, y, z, xRot, yRot, zRot, yScale. */
	public static float[][] restPose() {
		float[][] p = new float[PARTS][7];
		for (Attach a : values()) {
			if (a == ROOT) continue;
			p[a.ordinal()][0] = a.restX;
			p[a.ordinal()][1] = a.restY;
			p[a.ordinal()][2] = a.restZ;
			p[a.ordinal()][6] = 1f;
		}
		return p;
	}
}
