package de.levoraweb.cosmetics.cosmetic;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.function.Function;

/**
 * Kleiner Software-Renderer für Vorschaubilder im Store: rastert die Quader eines oder mehrerer
 * Cosmetics (mit Texturen, Glow und einfacher Schattierung) in ein BufferedImage.
 * Bewusst frei von Minecraft-Klassen.
 */
public final class ModelRaster {

	/** Affine 3x4-Matrix (Zeilen), multipliziert wie JOML: m = m * op. */
	private static final class M {
		final float[] a = {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0};

		M set(M o) {
			System.arraycopy(o.a, 0, a, 0, 12);
			return this;
		}

		M mul(float[] b) { // b ist ebenfalls 3x4 affin
			float[] r = new float[12];
			for (int i = 0; i < 3; i++) {
				for (int j = 0; j < 4; j++) {
					float v = a[i * 4] * b[j] + a[i * 4 + 1] * b[4 + j] + a[i * 4 + 2] * b[8 + j];
					if (j == 3) v += a[i * 4 + 3];
					r[i * 4 + j] = v;
				}
			}
			System.arraycopy(r, 0, a, 0, 12);
			return this;
		}

		M translate(float x, float y, float z) {
			return mul(new float[]{1, 0, 0, x, 0, 1, 0, y, 0, 0, 1, z});
		}

		M scale(float x, float y, float z) {
			return mul(new float[]{x, 0, 0, 0, 0, y, 0, 0, 0, 0, z, 0});
		}

		M rotX(float r) {
			float c = (float) Math.cos(r), s = (float) Math.sin(r);
			return mul(new float[]{1, 0, 0, 0, 0, c, -s, 0, 0, s, c, 0});
		}

		M rotY(float r) {
			float c = (float) Math.cos(r), s = (float) Math.sin(r);
			return mul(new float[]{c, 0, s, 0, 0, 1, 0, 0, -s, 0, c, 0});
		}

		M rotZ(float r) {
			float c = (float) Math.cos(r), s = (float) Math.sin(r);
			return mul(new float[]{c, -s, 0, 0, s, c, 0, 0, 0, 0, 1, 0});
		}

		/** Wie JOML rotateZYX(z, y, x). */
		M rotZYX(float z, float y, float x) {
			if (z != 0) rotZ(z);
			if (y != 0) rotY(y);
			if (x != 0) rotX(x);
			return this;
		}

		void apply(float x, float y, float z, float[] out, int o) {
			out[o] = a[0] * x + a[1] * y + a[2] * z + a[3];
			out[o + 1] = a[4] * x + a[5] * y + a[6] * z + a[7];
			out[o + 2] = a[8] * x + a[9] * y + a[10] * z + a[11];
		}

		void dir(float x, float y, float z, float[] out) {
			out[0] = a[0] * x + a[1] * y + a[2] * z;
			out[1] = a[4] * x + a[5] * y + a[6] * z;
			out[2] = a[8] * x + a[9] * y + a[10] * z;
		}
	}

	private static final float[][] NORMALS = {
			{0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}
	};
	private static final int[][] FACES = {
			{0b000, 0b100, 0b110, 0b010},
			{0b001, 0b011, 0b111, 0b101},
			{0b000, 0b010, 0b011, 0b001},
			{0b100, 0b101, 0b111, 0b110},
			{0b000, 0b001, 0b101, 0b100},
			{0b010, 0b110, 0b111, 0b011}
	};

	/** Gesammelte Dreiecke: je 3 Ecken (x,y,z,u,v) + Farbe + Textur. */
	private static final class Tri {
		final float[] v = new float[15];
		int argb;
		float shade;
		BufferedImage tex;
	}

	/** Graues Spielermodell (für Bundle-Vorschauen). */
	public static final Cosmetic MANNEQUIN = new Cosmetic("mannequin", "Mannequin", Slot.HAT, Attach.BODY, b -> {
		b.attach(Attach.HEAD).color(0xC9B8A6);
		b.box("mqH", -4, -8, -4, 8, 8, 8);
		b.color(0x4A3A30);
		b.box("mqH", -4.2f, -8.4f, -4.2f, 8.4f, 2.6f, 8.4f);
		b.color(0x2F2F3A);
		b.box("mqH", -2.6f, -4.6f, -4.15f, 1.2f, 1.2f, 0.2f);
		b.box("mqH", 1.4f, -4.6f, -4.15f, 1.2f, 1.2f, 0.2f);
		b.attach(Attach.BODY).color(0x5B7FA6);
		b.box("mqB", -4, 0, -2, 8, 12, 4);
		b.attach(Attach.RIGHT_ARM).color(0x5B7FA6);
		b.box("mqA", -3, -2, -2, 4, 5, 4);
		b.color(0xC9B8A6);
		b.box("mqA", -3, 3, -2, 4, 7, 4);
		b.attach(Attach.LEFT_ARM).color(0x5B7FA6);
		b.box("mqA", -1, -2, -2, 4, 5, 4);
		b.color(0xC9B8A6);
		b.box("mqA", -1, 3, -2, 4, 7, 4);
		b.attach(Attach.RIGHT_LEG).color(0x39405A);
		b.box("mqL", -2, 0, -2, 4, 12, 4);
		b.attach(Attach.LEFT_LEG).color(0x39405A);
		b.box("mqL", -2, 0, -2, 4, 12, 4);
	});

	/** Nur der Kopf (für Hüte und Gesichts-Cosmetics). */
	public static final Cosmetic MANNEQUIN_HEAD = new Cosmetic("mannequin_head", "Kopf", Slot.HAT, Attach.HEAD, b -> {
		b.color(0xC9B8A6);
		b.box("mqH", -4, -8, -4, 8, 8, 8);
		b.color(0x4A3A30);
		b.box("mqH", -4.2f, -8.4f, -4.2f, 8.4f, 2.6f, 8.4f);
		b.color(0x2F2F3A);
		b.box("mqH", -2.6f, -4.6f, -4.15f, 1.2f, 1.2f, 0.2f);
		b.box("mqH", 1.4f, -4.6f, -4.15f, 1.2f, 1.2f, 0.2f);
	});

	/** Kopf + Oberkörper (für Ketten). */
	public static final Cosmetic MANNEQUIN_BUST = new Cosmetic("mannequin_bust", "Büste", Slot.HAT, Attach.BODY, b -> {
		b.attach(Attach.HEAD).color(0xC9B8A6);
		b.box("mqH", -4, -8, -4, 8, 8, 8);
		b.color(0x4A3A30);
		b.box("mqH", -4.2f, -8.4f, -4.2f, 8.4f, 2.6f, 8.4f);
		b.color(0x2F2F3A);
		b.box("mqH", -2.6f, -4.6f, -4.15f, 1.2f, 1.2f, 0.2f);
		b.box("mqH", 1.4f, -4.6f, -4.15f, 1.2f, 1.2f, 0.2f);
		b.attach(Attach.BODY).color(0x5B7FA6);
		b.box("mqB", -4, 0, -2, 8, 9, 4);
		b.attach(Attach.RIGHT_ARM);
		b.box("mqA", -3, -2, -2, 4, 7, 4);
		b.attach(Attach.LEFT_ARM);
		b.box("mqA", -1, -2, -2, 4, 7, 4);
	});

	/** Passende Vorschau-Ebenen für ein Cosmetic. */
	public static List<Cosmetic> layersFor(Cosmetic c) {
		return switch (c.slot) {
			case HAT -> List.of(MANNEQUIN_HEAD, c);
			case CHAIN -> List.of(MANNEQUIN_BUST, c);
			case EMOTE -> List.of(MANNEQUIN);
			default -> List.of(c);
		};
	}

	/** Blickwinkel (Yaw) für ein Cosmetic: Rückenteile von hinten, sonst schräg von vorne. */
	public static float yawFor(Cosmetic c) {
		if (c.id.equals("hat_foxmask")) return -1.0f;
		if (c.slot == Slot.BACK) return (float) Math.PI * 0.9f;
		if (c.slot == Slot.WINGS) return (float) Math.PI * 0.94f;
		if (c.slot == Slot.PET) return 0.65f;
		if (c.slot == Slot.CHAIN) return 0.3f;
		if (c.slot == Slot.EMOTE) return c.id.equals("emote_twerk") ? 0.5f : 0.45f;
		return 0.55f;
	}

	/** Bundle: Mannequin mit allen Teilen. */
	public static List<Cosmetic> layersFor(Bundle b) {
		java.util.ArrayList<Cosmetic> l = new java.util.ArrayList<>();
		l.add(MANNEQUIN);
		l.addAll(b.cosmetics());
		return l;
	}

	public static float yawFor(Bundle b) {
		return 2.45f;
	}

	/** Gefiltertes Vorschaubild (2x2-Supersampling gegen Treppenkanten). */
	public static BufferedImage renderSmooth(List<Cosmetic> layers, float yaw, float pitch, int w, int h,
											 Function<String, BufferedImage> textures) {
		return renderSmooth(layers, null, yaw, pitch, w, h, textures);
	}

	public static BufferedImage renderSmooth(List<Cosmetic> layers, float[][] pose, float yaw, float pitch, int w, int h,
											 Function<String, BufferedImage> textures) {
		BufferedImage big = render(layers, pose, yaw, pitch, w * 2, h * 2, 0.4f, textures);
		BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				int a = 0, r = 0, g = 0, bl = 0;
				for (int k = 0; k < 4; k++) {
					int c = big.getRGB(x * 2 + (k & 1), y * 2 + (k >> 1));
					int ca = c >>> 24;
					a += ca;
					r += ((c >> 16) & 255) * ca;
					g += ((c >> 8) & 255) * ca;
					bl += (c & 255) * ca;
				}
				if (a == 0) continue;
				out.setRGB(x, y, ((a / 4) << 24) | ((r / a) << 16) | ((g / a) << 8) | (bl / a));
			}
		}
		return out;
	}

	/**
	 * @param layers   Cosmetics, die gezeichnet werden (z. B. Mannequin + Cosmetic)
	 * @param pose     Körperteil-Pose (Attach.PARTS x 7) oder null für Ruhepose
	 * @param yaw      Drehung um die Hochachse (Radiant, 0 = Blick von vorne)
	 * @param pitch    Neigung (positiv = von oben)
	 * @param textures lädt Texturen nach Name (ohne .png)
	 */
	public static BufferedImage render(List<Cosmetic> layers, float[][] pose, float yaw, float pitch,
									   int w, int h, float t, Function<String, BufferedImage> textures) {
		return render(layers, pose, yaw, pitch, w, h, Motion.rest(t), textures);
	}

	public static BufferedImage render(List<Cosmetic> layers, float[][] pose, float yaw, float pitch,
									   int w, int h, Motion motion, Function<String, BufferedImage> textures) {
		float t = motion.t;
		if (pose == null) pose = Attach.restPose();
		java.util.ArrayList<Tri> tris = new java.util.ArrayList<>();
		M view = new M().rotX(pitch).rotY(yaw);
		float[] nrm = new float[3];
		float[] tmp = new float[3];
		float[] cx = new float[24];
		for (Cosmetic c : layers) {
			BufferedImage tex = null;
			if (c.texture != null) {
				String name = c.texture;
				if (name.endsWith("_#")) name = name.substring(0, name.length() - 1) + "0";
				tex = textures.apply(name);
			}
			int index = 0;
			for (Cosmetic.Piece orig : c.pieces) {
				Cosmetic.Piece p = orig.copy();
				if (c.anim != null) c.anim.apply(p, motion);
				if (p.hidden) continue;
				Attach at = p.attach != null ? p.attach : c.attach;
				M m = new M().set(view);
				if (at != Attach.ROOT) {
					float[] a = pose[at.ordinal()];
					m.translate(a[0], a[1], a[2]).rotZYX(a[5], a[4], a[3]);
					if (p.tag.startsWith("mq") && a[6] != 1f) m.scale(1f, a[6], 1f);
				}
				m.translate(p.px, p.py, p.pz);
				if (p.preYaw != 0f) m.rotY(p.preYaw);
				m.rotZYX(p.rz, p.ry, p.rx);
				for (int k = 0; k < 8; k++) {
					m.apply((k & 4) != 0 ? p.x + p.w : p.x, (k & 2) != 0 ? p.y + p.h : p.y,
							(k & 1) != 0 ? p.z + p.d : p.z, cx, k * 3);
				}
				int rgb = p.rainbow ? Colors.hsv((index * 0.06f) % 1f, 0.75f, 1f) : p.rgb;
				for (int f = 0; f < 6; f++) {
					m.dir(NORMALS[f][0], NORMALS[f][1], NORMALS[f][2], nrm);
					float len = (float) Math.sqrt(nrm[0] * nrm[0] + nrm[1] * nrm[1] + nrm[2] * nrm[2]);
					// Licht von vorne-oben-links (Betrachter bei -z, oben = -y)
					float dot = len == 0 ? 0 : Math.abs(-0.35f * nrm[0] - 0.55f * nrm[1] - 0.75f * nrm[2]) / len;
					float shade = p.glow ? 1f : 0.5f + 0.5f * dot;
					int[] cs = FACES[f];
					float[] uvs = new float[8];
					for (int k = 0; k < 4; k++) {
						int corner = cs[k];
						float u = 0.5f, v = 0.5f;
						if (p.uv != null) {
							if (f == 1) {
								u = ((corner >> 2) & 1) == 1 ? p.uv[0] : p.uv[2];
								v = ((corner >> 1) & 1) == 1 ? p.uv[3] : p.uv[1];
							} else if (f == 0) {
								u = ((corner >> 2) & 1) == 1 ? p.uv[2] : p.uv[0];
								v = ((corner >> 1) & 1) == 1 ? p.uv[3] : p.uv[1];
							} else {
								u = p.uv[0] + 0.01f;
								v = p.uv[1] + 0.01f;
							}
						}
						uvs[k * 2] = u;
						uvs[k * 2 + 1] = v;
					}
					for (int tri = 0; tri < 2; tri++) {
						int[] ids = tri == 0 ? new int[]{0, 1, 2} : new int[]{0, 2, 3};
						Tri tr = new Tri();
						for (int q = 0; q < 3; q++) {
							int corner = cs[ids[q]];
							tr.v[q * 5] = cx[corner * 3];
							tr.v[q * 5 + 1] = cx[corner * 3 + 1];
							tr.v[q * 5 + 2] = cx[corner * 3 + 2];
							tr.v[q * 5 + 3] = uvs[ids[q] * 2];
							tr.v[q * 5 + 4] = uvs[ids[q] * 2 + 1];
						}
						tr.argb = rgb;
						tr.shade = shade;
						tr.tex = tex;
						tris.add(tr);
					}
				}
				index++;
			}
		}
		BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		if (tris.isEmpty()) return img;
		float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
		for (Tri tr : tris) {
			for (int q = 0; q < 3; q++) {
				minX = Math.min(minX, tr.v[q * 5]);
				maxX = Math.max(maxX, tr.v[q * 5]);
				minY = Math.min(minY, tr.v[q * 5 + 1]);
				maxY = Math.max(maxY, tr.v[q * 5 + 1]);
			}
		}
		float sc = Math.min((w - 2) / Math.max(0.01f, maxX - minX), (h - 2) / Math.max(0.01f, maxY - minY));
		float ox = w / 2f - (minX + maxX) / 2f * sc, oy = h / 2f - (minY + maxY) / 2f * sc;
		float[] zb = new float[w * h];
		java.util.Arrays.fill(zb, Float.MAX_VALUE);
		int[] px = new int[w * h];
		for (Tri tr : tris) raster(tr, sc, ox, oy, w, h, zb, px);
		img.setRGB(0, 0, w, h, px, 0, w);
		return img;
	}

	private static void raster(Tri tr, float sc, float ox, float oy, int w, int h, float[] zb, int[] out) {
		float x0 = tr.v[0] * sc + ox, y0 = tr.v[1] * sc + oy;
		float x1 = tr.v[5] * sc + ox, y1 = tr.v[6] * sc + oy;
		float x2 = tr.v[10] * sc + ox, y2 = tr.v[11] * sc + oy;
		float area = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0);
		if (Math.abs(area) < 1e-6f) return;
		int bx0 = Math.max(0, (int) Math.floor(Math.min(x0, Math.min(x1, x2))));
		int bx1 = Math.min(w - 1, (int) Math.ceil(Math.max(x0, Math.max(x1, x2))));
		int by0 = Math.max(0, (int) Math.floor(Math.min(y0, Math.min(y1, y2))));
		int by1 = Math.min(h - 1, (int) Math.ceil(Math.max(y0, Math.max(y1, y2))));
		for (int y = by0; y <= by1; y++) {
			float py = y + 0.5f;
			for (int x = bx0; x <= bx1; x++) {
				float pxx = x + 0.5f;
				float w0 = ((x1 - pxx) * (y2 - py) - (x2 - pxx) * (y1 - py)) / area;
				float w1 = ((x2 - pxx) * (y0 - py) - (x0 - pxx) * (y2 - py)) / area;
				float w2 = 1f - w0 - w1;
				if (w0 < -1e-4f || w1 < -1e-4f || w2 < -1e-4f) continue;
				float z = w0 * tr.v[2] + w1 * tr.v[7] + w2 * tr.v[12];
				int i = y * w + x;
				if (z >= zb[i]) continue;
				int col = tr.argb;
				if (tr.tex != null) {
					float u = w0 * tr.v[3] + w1 * tr.v[8] + w2 * tr.v[13];
					float v = w0 * tr.v[4] + w1 * tr.v[9] + w2 * tr.v[14];
					int tw = tr.tex.getWidth(), th = tr.tex.getHeight();
					int tx = Math.min(tw - 1, Math.max(0, (int) (u * tw)));
					int ty = Math.min(th - 1, Math.max(0, (int) (v * th)));
					int tc = tr.tex.getRGB(tx, ty);
					if ((tc >>> 24) < 26) continue;
					col = mulRgb(tc, col);
				}
				zb[i] = z;
				out[i] = 0xFF000000 | scale(col, tr.shade);
			}
		}
	}

	private static int mulRgb(int a, int b) {
		int r = ((a >> 16) & 255) * ((b >> 16) & 255) / 255;
		int g = ((a >> 8) & 255) * ((b >> 8) & 255) / 255;
		int bl = (a & 255) * (b & 255) / 255;
		return (r << 16) | (g << 8) | bl;
	}

	private static int scale(int c, float k) {
		int r = Math.min(255, (int) (((c >> 16) & 255) * k));
		int g = Math.min(255, (int) (((c >> 8) & 255) * k));
		int b = Math.min(255, (int) ((c & 255) * k));
		return (r << 16) | (g << 8) | b;
	}

	private ModelRaster() {
	}
}
