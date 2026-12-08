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
		pieces.add(new Cosmetic.Piece(tag, rgb, rainbow, glow, px, py, pz, rx, ry, rz, x, y, z, w, h, d));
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
