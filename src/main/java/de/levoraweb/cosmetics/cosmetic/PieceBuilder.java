package de.levoraweb.cosmetics.cosmetic;

import java.util.ArrayList;
import java.util.List;

/**
 * Kleiner Baukasten für Cosmetic-Modelle aus Quadern.
 * Koordinaten sind Pixel im Modellraum des Spielers (y nach unten, -z = vorne, +z = hinten,
 * x negativ = rechte Körperseite des Spielers). Der Ursprung (0,0,0) ist der Drehpunkt des
 * Anker-Körperteils (Kopf: Hals, Körper: Schulterlinie).
 */
public final class PieceBuilder {
	private final List<Cosmetic.Piece> pieces = new ArrayList<>();
	private int rgb = 0xFFFFFF;
	private boolean rainbow = false;
	private boolean glow = false;
	private String textureName = null;
	private float[] uv = null;
	private Attach attach = null;

	/** Folgende Quader hängen an diesem Körperteil (null = Anker des Cosmetics). */
	public PieceBuilder attach(Attach a) {
		this.attach = a;
		return this;
	}

	/** UV zurücksetzen: folgende Quader nutzen den weißen Mittelpixel der Textur. */
	public PieceBuilder noUv() {
		this.uv = null;
		return this;
	}

	/** Alle Cosmetic-Quader nutzen diese Textur (statt Weiß). */
	public PieceBuilder texture(String name) {
		this.textureName = name;
		return this;
	}

	/** UV-Bereich für die folgenden Quader (nur die Rückseite wird bemalt). */
	public PieceBuilder uv(float u0, float v0, float u1, float v1) {
		this.uv = new float[]{u0, v0, u1, v1};
		return this;
	}

	String textureName() {
		return textureName;
	}

	public PieceBuilder color(int rgb) {
		this.rgb = rgb;
		this.rainbow = false;
		return this;
	}

	public PieceBuilder rainbow() {
		this.rainbow = true;
		return this;
	}

	public PieceBuilder glow(boolean glow) {
		this.glow = glow;
		return this;
	}

	/** Quader ohne eigenen Pivot. */
	public PieceBuilder box(String tag, float x, float y, float z, float w, float h, float d) {
		return boxRot(tag, 0, 0, 0, 0, 0, 0, x, y, z, w, h, d);
	}

	/** Quader mit Pivot (für Animationen, z.B. Flügel). Quader-Koordinaten relativ zum Pivot. */
	public PieceBuilder boxAt(String tag, float px, float py, float pz,
							  float x, float y, float z, float w, float h, float d) {
		return boxRot(tag, px, py, pz, 0, 0, 0, x, y, z, w, h, d);
	}

	public PieceBuilder boxRot(String tag, float px, float py, float pz, float rx, float ry, float rz,
							   float x, float y, float z, float w, float h, float d) {
		pieces.add(new Cosmetic.Piece(tag, rgb, rainbow, glow, px, py, pz, rx, ry, rz, x, y, z, w, h, d, uv, attach));
		return this;
	}

	/** Würfel um (cx,cy,cz), optional um die Z-Achse gedreht (z.B. 45° für Diamant-Optik). */
	public PieceBuilder cube(String tag, float cx, float cy, float cz, float size, float rollRad) {
		float h = size / 2f;
		return boxRot(tag, cx, cy, cz, 0, 0, rollRad, -h, -h, -h * 0.8f, size, size, size * 0.8f);
	}

	List<Cosmetic.Piece> build() {
		return List.copyOf(pieces);
	}
}
