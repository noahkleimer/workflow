package de.levoraweb.cosmetics.cosmetic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Veränderliche Pose eines {@link Model}s: Animationen drehen und verschieben die Gelenke pro Frame. */
public final class Pose {
	/** Ein Gelenk: Verschiebung (Pixel), Drehung (Radiant), Skalierung; Kinder folgen automatisch. */
	public static final class B {
		public final Model.Bone def;
		public float x, y, z, rx, ry, rz, sx, sy, sz;
		public boolean hidden;
		final float[] m = Mat.identity();
		boolean off;

		B(Model.Bone def) {
			this.def = def;
			reset();
		}

		void reset() {
			x = y = z = 0f;
			rx = def.rx;
			ry = def.ry;
			rz = def.rz;
			sx = sy = sz = 1f;
			hidden = false;
		}

		public void size(float s) {
			sx = sy = sz = s;
		}
	}

	private static final Model.Bone NONE = new Model.Bone(0, -1, "", Attach.ROOT, new float[6]);

	public final Model model;
	final B[] b;
	private final Map<String, B> names = new HashMap<>();
	private final Map<String, B[]> groups = new HashMap<>();
	private final B dummy = new B(NONE);

	public Pose(Model model) {
		this.model = model;
		b = new B[model.bones.length];
		for (int i = 0; i < b.length; i++) {
			b[i] = new B(model.bones[i]);
			names.put(model.bones[i].name, b[i]);
		}
	}

	/** Gelenk nach Name; unbekannte Namen liefern einen wirkungslosen Platzhalter. */
	public B get(String name) {
		B r = names.get(name);
		return r != null ? r : dummy;
	}

	/** Alle Gelenke prefix0, prefix1, ... in dieser Reihenfolge. */
	public B[] all(String prefix) {
		return groups.computeIfAbsent(prefix, p -> {
			List<B> l = new ArrayList<>();
			for (int i = 0; names.containsKey(p + i); i++) l.add(names.get(p + i));
			return l.toArray(new B[0]);
		});
	}

	void reset() {
		for (B q : b) q.reset();
	}

	/**
	 * Matrizen aller Gelenke berechnen.
	 *
	 * @param parts Pose der Körperteile ({@link Attach#PARTS} x 7)
	 * @param fit   zusätzliche Anpassung im Raum des Körperteils (z. B. über Rüstung), oder null
	 */
	void compute(float[][] parts, float[] fit) {
		for (B q : b) {
			Model.Bone d = q.def;
			if (d.parent >= 0) {
				B p = b[d.parent];
				Mat.set(q.m, p.m);
				q.off = q.hidden || p.off;
			} else {
				float[] base = d.attach == Attach.ROOT ? Mat.identity() : Mat.part(parts[d.attach.ordinal()]);
				if (fit != null) Mat.mul(q.m, base, fit);
				else Mat.set(q.m, base);
				q.off = q.hidden;
			}
			Mat.translate(q.m, d.px + q.x, d.py + q.y, d.pz + q.z);
			Mat.rotate(q.m, q.rx, q.ry, q.rz);
			if (q.sx != 1f || q.sy != 1f || q.sz != 1f) Mat.scale(q.m, q.sx, q.sy, q.sz);
		}
	}
}
