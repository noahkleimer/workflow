package de.levoraweb.cosmetics.cosmetic;

import java.util.List;
import java.util.function.Consumer;

/**
 * Definition eines Cosmetics. Das Modell besteht aus farbigen Quadern ("Pieces").
 * Diese Klasse ist bewusst frei von Minecraft-Klassen; gezeichnet wird in {@link CosmeticGeometry}.
 */
public final class Cosmetic {

	/** Animation pro Piece und Frame; m enthält Zeit, Laufen und die Physik des Spielers. */
	@FunctionalInterface
	public interface Anim {
		void apply(Piece piece, Motion m);
	}

	public static final class Piece {
		public final String tag;
		public final int rgb;
		public final boolean rainbow;
		public final boolean glow;
		/** Quader relativ zum Pivot, in Modell-Pixeln. */
		public final float x, y, z, w, h, d;
		public final float baseX, baseY, baseZ, baseRx, baseRy, baseRz;
		/** Aktueller Pivot und Rotation (Radiant); werden von Animationen überschrieben. */
		/** Optional: UV-Bereich u0,v0,u1,v1 (0..1) für texturierte Quader (Cape-Motive). */
		public final float[] uv;
		/** Körperteil dieses Quaders (null = Anker des Cosmetics). */
		public final Attach attach;
		public float px, py, pz, rx, ry, rz;
		/** Zusätzliche Drehung um die Hochachse VOR rx/ry/rz (z. B. ganzes Pet dreht sich). */
		public float preYaw;
		/** Von Animationen pro Frame setzbar: Quader wird nicht gezeichnet. */
		public boolean hidden;

		Piece(String tag, int rgb, boolean rainbow, boolean glow,
			  float px, float py, float pz, float rx, float ry, float rz,
			  float x, float y, float z, float w, float h, float d, float[] uv, Attach attach) {
			this.uv = uv;
			this.attach = attach;
			this.tag = tag;
			this.rgb = rgb;
			this.rainbow = rainbow;
			this.glow = glow;
			this.baseX = px;
			this.baseY = py;
			this.baseZ = pz;
			this.baseRx = rx;
			this.baseRy = ry;
			this.baseRz = rz;
			this.x = x;
			this.y = y;
			this.z = z;
			this.w = w;
			this.h = h;
			this.d = d;
			reset();
		}

		/** Unabhängige Kopie (für Vorschaubilder in einem Hintergrund-Thread). */
		public Piece copy() {
			return new Piece(tag, rgb, rainbow, glow, baseX, baseY, baseZ, baseRx, baseRy, baseRz, x, y, z, w, h, d, uv, attach);
		}

		public void reset() {
			px = baseX;
			py = baseY;
			pz = baseZ;
			rx = baseRx;
			ry = baseRy;
			rz = baseRz;
			preYaw = 0f;
			hidden = false;
		}
	}

	public final String id;
	public final String name;
	public final Slot slot;
	public final Attach attach;
	public final Anim anim;
	public final List<Piece> pieces;
	/** Name der Textur (assets/levoracosmetics/textures/NAME.png) oder null für einfarbig. */
	public final String texture;

	public Cosmetic(String id, String name, Slot slot, Attach attach, Consumer<PieceBuilder> design, Anim anim) {
		this.id = id;
		this.name = name;
		this.slot = slot;
		this.attach = attach;
		this.anim = anim;
		PieceBuilder b = new PieceBuilder();
		design.accept(b);
		this.pieces = b.build();
		this.texture = b.textureName();
	}

	public Cosmetic(String id, String name, Slot slot, Attach attach, Consumer<PieceBuilder> design) {
		this(id, name, slot, attach, design, null);
	}
}
