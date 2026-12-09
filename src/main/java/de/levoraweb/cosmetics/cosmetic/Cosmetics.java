package de.levoraweb.cosmetics.cosmetic;

import de.levoraweb.cosmetics.Config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Der Store: genau drei Bundles (One Piece, Jujutsu Kaisen, Hunter x Hunter) mit je fünf Teilen. */
public final class Cosmetics {
	public static final List<Cosmetic> ALL = new ArrayList<>();
	public static final List<Bundle> BUNDLES = new ArrayList<>();
	private static final Map<String, Cosmetic> BY_ID = new HashMap<>();
	private static final Map<String, Bundle> BUNDLE_OF_ITEM = new HashMap<>();

	private static final float PI = (float) Math.PI;

	public static Cosmetic get(String id) {
		return BY_ID.get(id);
	}

	public static Cosmetic equipped(Slot slot) {
		String id = Config.get().equipped.get(slot.name());
		return id == null ? null : BY_ID.get(id);
	}

	public static Bundle bundleOf(Cosmetic c) {
		return BUNDLE_OF_ITEM.get(c.id);
	}

	/** Trägt alle fünf Teile eines Bundles (Anprobe bzw. Ausrüsten). */
	public static void equip(Bundle b) {
		Config cfg = Config.get();
		for (Cosmetic c : b.items) cfg.equipped.put(c.slot.name(), c.id);
		Config.save();
	}

	public static void unequipAll() {
		Config.get().equipped.clear();
		Config.save();
	}

	public static boolean isEquipped(Bundle b) {
		Config cfg = Config.get();
		for (Cosmetic c : b.items) {
			if (!c.id.equals(cfg.equipped.get(c.slot.name()))) return false;
		}
		return true;
	}

	private static void reg(Cosmetic c) {
		ALL.add(c);
		BY_ID.put(c.id, c);
	}

	private static void bundle(String id, String name, int price, int accent, String... itemIds) {
		List<Cosmetic> items = new ArrayList<>();
		for (String i : itemIds) items.add(BY_ID.get(i));
		Bundle b = new Bundle(id, name, price, accent, items);
		BUNDLES.add(b);
		for (Cosmetic c : items) BUNDLE_OF_ITEM.put(c.id, b);
	}

	// ------------------------------------------------ Bausteine

	/** Cape aus zwei Teilen (oben/unten), die Textur zeigt das Motiv auf dem Rücken. */
	private static void texturedCape(PieceBuilder b, String tex) {
		b.texture(tex).color(0xFFFFFF).glow(true);
		b.uv(0, 0, 1, 0.5f);
		b.boxAt("cA", 0, 0.3f, 2.1f, -5, 0, 0, 10, 8, 0.6f);
		b.uv(0, 0.5f, 1, 1);
		b.boxAt("cB", 0, 8.3f, 2.1f, -5, 0, 0, 10, 8.1f, 0.6f);
	}

	private static void sprite(PieceBuilder b, String tag, float px, float py, float pz, float rz,
							   float w, float h, float u0, float v0, float u1, float v1, float atlas) {
		b.uv(u0 / atlas, v0 / atlas, u1 / atlas, v1 / atlas);
		b.boxRot(tag, px, py, pz, 0, 0, rz, -w / 2f, 0f, -0.03f, w, h, 0.06f);
	}

	/** Pixel-Art-Flügel: je eine texturierte Fläche (Atlas 128x128, Bereich 96x64 links oben, rechts gespiegelt). */
	private static void pixelWings(PieceBuilder b, String atlas) {
		b.texture(atlas).color(0xFFFFFF).glow(true);
		for (int side = -1; side <= 1; side += 2) {
			final String tag = side < 0 ? "wr" : "wl";
			if (side < 0) b.uv(0f, 0f, 96f / 128f, 64f / 128f);
			else b.uv(96f / 128f, 0f, 0f, 64f / 128f);
			b.boxRot(tag, side * 1.2f, 1f, 2.8f, 0, 0, 0, side < 0 ? -30f : 0f, -14f, -0.2f, 30f, 20f, 0.4f);
		}
	}

	/** Silberne Kette aus Ring-Sprites; tint färbt die Glieder, coin != 0 hängt einen Anhänger dran (Alpha != 0 = leuchtet). */
	private static void bindingChains(PieceBuilder b, int tint, int coin) {
		b.texture("chains_curse").color(0xFFFFFF);
		if (coin != 0) {
			b.color(coin & 0xFFFFFF).glow((coin >>> 24) != 0);
			b.cube("coin", 0f, 4.9f, -2.8f, 1.7f, PI / 4f);
			b.glow(false);
		}
		b.color(tint);
		final int links = 17;
		for (int i = 0; i < links; i++) {
			float u = (i / (links - 1f)) * 2f - 1f;
			float cx = u * 3.5f;
			float cy = 4.0f - 4.4f * u * u;
			float slope = -8.8f * u / 3.5f;
			float roll = (float) Math.atan2(slope, 1f) - PI / 2f;
			float ax = -(float) Math.sin(roll), ay = (float) Math.cos(roll);
			float h = 1.5f;
			float px = cx - h / 2f * ax, py = cy - h / 2f * ay;
			boolean face = i % 2 == 0;
			sprite(b, "k", px, py, -2.5f, roll, face ? 0.8f : 0.3f, h, face ? 0 : 13, 0, face ? 12 : 18, 20, 64);
		}
	}

	/**
	 * Hut: breite Krempe, Hutband und Krone. Bei Kopf-Anbindung liegt der Scheitel bei y = -8.
	 */
	private static void hat(PieceBuilder b, float brimW, int brim, int crown, int band, float crownH) {
		b.color(brim);
		b.box("hat", -brimW / 2f, -8.4f, -brimW / 2f, brimW, 0.8f, brimW);
		b.color(band);
		b.box("hat", -4.5f, -9.4f, -4.5f, 9.0f, 1.0f, 9.0f);
		b.color(crown);
		b.box("hat", -4.4f, -9.4f - crownH, -4.4f, 8.8f, crownH, 8.8f);
	}

	/** Schuhe: je ein Stiefel an jedem Bein. Pivot = Hüfte, daher schwingen sie mit dem Bein mit. */
	private static void boots(PieceBuilder b, int upper, int sole, int trim) {
		for (int s = -1; s <= 1; s += 2) {
			String tag = s > 0 ? "shoeL" : "shoeR";
			float px = s * 1.9f;
			b.color(upper);
			b.boxRot(tag, px, 12f, 0f, 0, 0, 0, -2.2f, 8.6f, -2.8f, 4.4f, 3.4f, 5.6f);
			b.color(trim);
			b.boxRot(tag, px, 12f, 0f, 0, 0, 0, -2.25f, 9.6f, -2.9f, 4.5f, 0.5f, 0.4f);
			b.color(sole);
			b.boxRot(tag, px, 12f, 0f, 0, 0, 0, -2.3f, 11.8f, -3.0f, 4.6f, 0.6f, 6.0f);
		}
	}

	/** Animation: Capes wehen, Flügel schlagen, Schuhe folgen den Beinen. */
	private static void animate(Cosmetic.Piece p, float t, float limb, boolean sneak) {
		String tag = p.tag;
		if (tag.equals("cA") || tag.equals("cB")) {
			float th1 = (float) Math.toRadians(6f + limb * 45f + Math.sin(t * 1.7f) * 1.5f + (sneak ? 25f : 0f));
			float th2 = th1 + (float) Math.toRadians(4f + limb * 20f + Math.sin(t * 2.3f + 1f) * 3f);
			if (tag.equals("cA")) {
				p.rx = th1;
			} else {
				p.rx = th2;
				p.py = 0.3f + 8f * (float) Math.cos(th1);
				p.pz = 2.1f + 8f * (float) Math.sin(th1);
			}
		} else if (tag.startsWith("wr") || tag.startsWith("wl")) {
			float speed = 2.2f + limb * 3.2f;
			float ph = (float) Math.sin(t * speed);
			float a = 0.50f + 0.32f * ph + limb * 0.2f + (sneak ? 0.3f : 0f);
			boolean right = tag.startsWith("wr");
			p.ry = right ? a : -a;
			float lift = 0.10f * (float) Math.sin(t * speed + 0.7f);
			p.rz = p.baseRz + (right ? lift : -lift);
		} else if (tag.equals("shoeL")) {
			p.rx = LocalPose.legL[3];
		} else if (tag.equals("shoeR")) {
			p.rx = LocalPose.legR[3];
		}
	}

	// ------------------------------------------------ Bundle

	private static void registerOnePiece() {
		reg(new Cosmetic("op_cape", "Piraten-Flagge", Slot.CAPE, Attach.BODY,
				b -> texturedCape(b, "op_cape"), Cosmetics::animate));
		reg(new Cosmetic("op_wings", "Ozean-Flügel", Slot.WINGS, Attach.BODY,
				b -> pixelWings(b, "op_wings"), Cosmetics::animate));
		reg(new Cosmetic("op_chain", "Goldkette", Slot.CHAIN, Attach.BODY,
				b -> bindingChains(b, 0xFFD34A, 0x01E8B83A)));
		reg(new Cosmetic("op_hat", "Strohhut", Slot.HAT, Attach.HEAD,
				b -> hat(b, 16f, 0xE9C46A, 0xE9C46A, 0xD62828, 2.4f)));
		reg(new Cosmetic("op_shoes", "Piratenstiefel", Slot.FEET, Attach.BODY,
				b -> boots(b, 0x5D3A1A, 0x2B1A0C, 0xFFD34A), Cosmetics::animate));
		bundle("onepiece", "One Piece", 900, 0xFFE5B040,
				"op_cape", "op_wings", "op_chain", "op_hat", "op_shoes");
	}

	private static void registerJujutsu() {
		reg(new Cosmetic("jjk_cape", "Fluch-Siegel", Slot.CAPE, Attach.BODY,
				b -> texturedCape(b, "jjk_cape"), Cosmetics::animate));
		reg(new Cosmetic("jjk_wings", "Verfluchte Schwingen", Slot.WINGS, Attach.BODY,
				b -> pixelWings(b, "jjk_wings"), Cosmetics::animate));
		reg(new Cosmetic("jjk_chain", "Talisman-Kette", Slot.CHAIN, Attach.BODY,
				b -> bindingChains(b, 0xC7CED9, 0x01B388FF)));
		reg(new Cosmetic("jjk_hat", "Schul-Kappe", Slot.HAT, Attach.HEAD,
				b -> hat(b, 9.6f, 0x1E1E26, 0x1E1E26, 0xFFFFFF, 2.6f)));
		reg(new Cosmetic("jjk_shoes", "Schwarze Sneaker", Slot.FEET, Attach.BODY,
				b -> boots(b, 0x15151C, 0xF2F2F2, 0x7B5CFF), Cosmetics::animate));
		bundle("jujutsu", "Jujutsu Kaisen", 900, 0xFF7B5CFF,
				"jjk_cape", "jjk_wings", "jjk_chain", "jjk_hat", "jjk_shoes");
	}

	private static void registerHunter() {
		reg(new Cosmetic("hxh_cape", "Jäger-Umhang", Slot.CAPE, Attach.BODY,
				b -> texturedCape(b, "hxh_cape"), Cosmetics::animate));
		reg(new Cosmetic("hxh_wings", "Nen-Flügel", Slot.WINGS, Attach.BODY,
				b -> pixelWings(b, "hxh_wings"), Cosmetics::animate));
		reg(new Cosmetic("hxh_chain", "Kompass-Kette", Slot.CHAIN, Attach.BODY,
				b -> bindingChains(b, 0xE0C068, 0x01F2D16B)));
		reg(new Cosmetic("hxh_hat", "Jägerhut", Slot.HAT, Attach.HEAD,
				b -> hat(b, 14f, 0x2E7D32, 0x2E7D32, 0xFFD54F, 2.0f)));
		reg(new Cosmetic("hxh_shoes", "Wanderstiefel", Slot.FEET, Attach.BODY,
				b -> boots(b, 0x3E2A1B, 0x1B1B1B, 0x3BCB6A), Cosmetics::animate));
		bundle("hunter", "Hunter x Hunter", 900, 0xFF3BCB6A,
				"hxh_cape", "hxh_wings", "hxh_chain", "hxh_hat", "hxh_shoes");
	}

	static {
		registerOnePiece();
		registerJujutsu();
		registerHunter();
	}

	private Cosmetics() {
	}
}
