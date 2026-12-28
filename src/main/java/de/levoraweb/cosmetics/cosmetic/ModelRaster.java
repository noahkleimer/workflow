package de.levoraweb.cosmetics.cosmetic;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/** Software-Renderer für die Vorschaubilder im Store; nutzt denselben {@link Emitter} wie das Spiel. */
public final class ModelRaster {
	private static final int SS = 3;
	private static final float FOCAL = 150f;

	public static final Cosmetic MANNEQUIN = new Cosmetic("mannequin", "Mannequin", Slot.HAT,
			Model.load("mannequin"), null, null, 0);
	/** Nur der Kopf (für Hüte). */
	public static final Cosmetic MANNEQUIN_HEAD = new Cosmetic("mannequin", "Kopf", Slot.HAT, MANNEQUIN.model, null,
			(p, m) -> {
				for (String s : new String[]{"body", "ra", "la", "rl", "ll"}) p.get(s).hidden = true;
			}, 0);

	public static List<Cosmetic> layersFor(Cosmetic c) {
		return switch (c.slot) {
			case HAT -> List.of(MANNEQUIN_HEAD, c);
			case PET -> List.of(c);
			case EMOTE -> List.of(MANNEQUIN);
			default -> List.of(MANNEQUIN, c);
		};
	}

	/** Blickwinkel: Rückenteile von hinten, sonst schräg von vorne. */
	public static float yawFor(Cosmetic c) {
		return switch (c.slot) {
			case BACK -> (float) Math.PI * 0.88f;
			case WINGS -> (float) Math.PI * 0.94f;
			case PET -> 0.65f;
			case CHAIN -> 0.3f;
			case EMOTE -> 0.45f;
			default -> 0.55f;
		};
	}

	public static List<Cosmetic> layersFor(Bundle b) {
		List<Cosmetic> l = new ArrayList<>();
		l.add(MANNEQUIN);
		l.addAll(b.cosmetics());
		return l;
	}

	public static float yawFor(Bundle b) {
		return 2.45f;
	}

	public static BufferedImage renderSmooth(List<Cosmetic> layers, float yaw, float pitch, int w, int h,
											 Function<String, BufferedImage> textures) {
		return render(layers, null, yaw, pitch, w, h, Motion.rest(0.4f), textures);
	}

	public static BufferedImage renderSmooth(List<Cosmetic> layers, float[][] pose, float yaw, float pitch, int w, int h,
											 Function<String, BufferedImage> textures) {
		return render(layers, pose, yaw, pitch, w, h, Motion.rest(0.4f), textures);
	}

	/** Eine Textur als Zahlenfeld. */
	private record Tex(int[] px, int w, int h) {
	}

	/** Flächen im Bildraum: je Ecke x, y, z, u, v, Helligkeit. */
	private record Face(float[] v, Tex tex) {
	}

	/**
	 * @param pose     Körperteil-Pose oder null für die Ruhepose
	 * @param yaw      Drehung um die Hochachse (0 = von vorne)
	 * @param pitch    Neigung (positiv = von oben)
	 * @param textures lädt Texturen nach Name (relativ zu textures/, ohne .png)
	 */
	public static BufferedImage render(List<Cosmetic> layers, float[][] pose, float yaw, float pitch, int w, int h,
									   Motion m, Function<String, BufferedImage> textures) {
		float[][] parts = pose == null ? Attach.restPose() : pose;
		float[] view = Mat.identity();
		Mat.rotate(view, pitch, 0f, 0f);
		Mat.rotate(view, 0f, yaw, 0f);
		List<Face> faces = new ArrayList<>();
		for (Cosmetic c : layers) {
			if (c.cloth != null) {
				Tex t = tex(textures.apply("cosmetic/" + c.cloth.texture(m.t)));
				if (t != null) c.cloth.emit(m, parts, (v, n, g) -> faces.add(project(view, v, n, g, t)));
			}
			if (c.model != null && c.model.quads > 0) {
				Tex t = tex(textures.apply("cosmetic/" + c.model.texture(m.t)));
				if (t != null) Emitter.model(c, new Pose(c.model), m, parts, (v, n, g) -> faces.add(project(view, v, n, g, t)));
			}
		}
		BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		if (faces.isEmpty()) return out;
		float x0 = Float.MAX_VALUE, y0 = x0, x1 = -x0, y1 = -x0;
		for (Face f : faces) {
			for (int k = 0; k < 24; k += 6) {
				x0 = Math.min(x0, f.v[k]);
				x1 = Math.max(x1, f.v[k]);
				y0 = Math.min(y0, f.v[k + 1]);
				y1 = Math.max(y1, f.v[k + 1]);
			}
		}
		int bw = w * SS, bh = h * SS;
		float sc = Math.min((bw - 4) / Math.max(0.01f, x1 - x0), (bh - 4) / Math.max(0.01f, y1 - y0));
		float ox = bw / 2f - (x0 + x1) / 2f * sc, oy = bh / 2f - (y0 + y1) / 2f * sc;
		float[] zb = new float[bw * bh];
		Arrays.fill(zb, Float.MAX_VALUE);
		int[] px = new int[bw * bh];
		for (Face f : faces) {
			raster(f, 0, 1, 2, sc, ox, oy, bw, bh, zb, px);
			raster(f, 0, 2, 3, sc, ox, oy, bw, bh, zb, px);
		}
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				int n = 0, r = 0, g = 0, b = 0;
				for (int k = 0; k < SS * SS; k++) {
					int c = px[(y * SS + k / SS) * bw + x * SS + k % SS];
					if (c == 0) continue;
					n++;
					r += (c >> 16) & 255;
					g += (c >> 8) & 255;
					b += c & 255;
				}
				if (n > 0) out.setRGB(x, y, (n * 255 / (SS * SS)) << 24 | (r / n) << 16 | (g / n) << 8 | (b / n));
			}
		}
		return out;
	}

	private static Tex tex(BufferedImage i) {
		return i == null ? null : new Tex(i.getRGB(0, 0, i.getWidth(), i.getHeight(), null, 0, i.getWidth()), i.getWidth(), i.getHeight());
	}

	private static Face project(float[] a, float[] v, float[] n, boolean glow, Tex t) {
		float[] o = new float[24];
		for (int k = 0; k < 4; k++) {
			float x = v[k * 5], y = v[k * 5 + 1] - 8f, z = v[k * 5 + 2];
			float px = a[0] * x + a[1] * y + a[2] * z, py = a[4] * x + a[5] * y + a[6] * z, pz = a[8] * x + a[9] * y + a[10] * z;
			float s = FOCAL / (FOCAL + pz);
			o[k * 6] = px * s;
			o[k * 6 + 1] = py * s;
			o[k * 6 + 2] = pz;
			o[k * 6 + 3] = v[k * 5 + 3];
			o[k * 6 + 4] = v[k * 5 + 4];
			float nx = n[k * 3], ny = n[k * 3 + 1], nz = n[k * 3 + 2];
			float qx = a[0] * nx + a[1] * ny + a[2] * nz, qy = a[4] * nx + a[5] * ny + a[6] * nz, qz = a[8] * nx + a[9] * ny + a[10] * nz;
			float d0 = Math.max(0f, -0.304f * qx - 0.695f * qy - 0.652f * qz), d1 = Math.max(0f, 0.598f * qx - 0.717f * qy - 0.359f * qz);
			o[k * 6 + 5] = glow ? 1f : Math.min(1f, 0.46f + 0.5f * d0 + 0.25f * d1);
		}
		return new Face(o, t);
	}

	private static void raster(Face f, int a, int b, int c, float sc, float ox, float oy, int w, int h, float[] zb, int[] out) {
		float[] v = f.v;
		a *= 6;
		b *= 6;
		c *= 6;
		float x0 = v[a] * sc + ox, y0 = v[a + 1] * sc + oy, x1 = v[b] * sc + ox, y1 = v[b + 1] * sc + oy;
		float x2 = v[c] * sc + ox, y2 = v[c + 1] * sc + oy;
		float area = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0);
		if (area > -1e-6f) return; // Rückseite, wie das Culling im Spiel
		int bx0 = Math.max(0, (int) Math.min(x0, Math.min(x1, x2))), bx1 = Math.min(w - 1, (int) Math.max(x0, Math.max(x1, x2)) + 1);
		int by0 = Math.max(0, (int) Math.min(y0, Math.min(y1, y2))), by1 = Math.min(h - 1, (int) Math.max(y0, Math.max(y1, y2)) + 1);
		Tex t = f.tex;
		for (int y = by0; y <= by1; y++) {
			for (int x = bx0; x <= bx1; x++) {
				float px = x + 0.5f, py = y + 0.5f;
				float w0 = ((x1 - px) * (y2 - py) - (x2 - px) * (y1 - py)) / area;
				float w1 = ((x2 - px) * (y0 - py) - (x0 - px) * (y2 - py)) / area;
				float w2 = 1f - w0 - w1;
				if (w0 < -1e-4f || w1 < -1e-4f || w2 < -1e-4f) continue;
				float z = w0 * v[a + 2] + w1 * v[b + 2] + w2 * v[c + 2];
				int i = y * w + x;
				if (z >= zb[i]) continue;
				int tx = Math.max(0, Math.min(t.w - 1, (int) ((w0 * v[a + 3] + w1 * v[b + 3] + w2 * v[c + 3]) * t.w)));
				int ty = Math.max(0, Math.min(t.h - 1, (int) ((w0 * v[a + 4] + w1 * v[b + 4] + w2 * v[c + 4]) * t.h)));
				int col = t.px[ty * t.w + tx];
				if ((col >>> 24) < 26) continue;
				float k = w0 * v[a + 5] + w1 * v[b + 5] + w2 * v[c + 5];
				zb[i] = z;
				out[i] = 0xFF000000 | (int) (((col >> 16) & 255) * k) << 16 | (int) (((col >> 8) & 255) * k) << 8 | (int) ((col & 255) * k);
			}
		}
	}

	private ModelRaster() {
	}
}
