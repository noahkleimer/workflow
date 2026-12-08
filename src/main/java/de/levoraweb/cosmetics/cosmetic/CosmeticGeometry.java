package de.levoraweb.cosmetics.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Zeichnet die Quader eines Cosmetics selbst in einen VertexConsumer.
 * Jede Fläche wird in beiden Windungsrichtungen ausgegeben, damit Backface-Culling egal ist.
 * Als Textur dient eine weiße Fläche; die Farbe kommt über die Vertex-Farbe.
 */
public final class CosmeticGeometry {
	private static final int FULL_BRIGHT = 0xF000F0;

	/** Flächen: Normale, dann 4 Ecken als Indizes in (x0/x1, y0/y1, z0/z1)-Bits (x=4, y=2, z=1). */
	private static final float[][] NORMALS = {
			{0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}
	};
	private static final int[][] FACES = {
			{0b000, 0b100, 0b110, 0b010}, // -Z
			{0b001, 0b011, 0b111, 0b101}, // +Z
			{0b000, 0b010, 0b011, 0b001}, // -X
			{0b100, 0b101, 0b111, 0b110}, // +X
			{0b000, 0b001, 0b101, 0b100}, // -Y
			{0b010, 0b110, 0b111, 0b011}  // +Y
	};

	private static final Vector3f TMP = new Vector3f();
	private static final Vector3f NRM = new Vector3f();

	public static void draw(Cosmetic c, PoseStack.Pose pose, VertexConsumer vc, int light,
							float t, float limb, boolean sneaking) {
		if (!LocalPose.valid) return;

		Matrix4f base = new Matrix4f(pose.pose());
		float[] a = c.attach == Attach.HEAD ? LocalPose.head : LocalPose.body;
		base.translate(a[0] / 16f, a[1] / 16f, a[2] / 16f);
		if (a[3] != 0f || a[4] != 0f || a[5] != 0f) {
			base.rotateZYX(a[5], a[4], a[3]);
		}

		Matrix4f m = new Matrix4f();
		Matrix3f n = new Matrix3f();
		int index = 0;
		for (Cosmetic.Piece p : c.pieces) {
			p.reset();
			if (c.anim != null) {
				c.anim.apply(p, t, limb, sneaking);
			}
			m.set(base).translate(p.px / 16f, p.py / 16f, p.pz / 16f);
			if (p.rx != 0f || p.ry != 0f || p.rz != 0f) {
				m.rotateZYX(p.rz, p.ry, p.rx);
			}
			m.normal(n);

			int rgb = p.rainbow ? hsv(((t * 0.25f) + index * 0.06f) % 1f, 0.75f, 1f) : p.rgb;
			int argb = 0xFF000000 | (rgb & 0xFFFFFF);
			box(vc, m, n, p, argb, p.glow ? FULL_BRIGHT : light);
			index++;
		}
	}

	private static void box(VertexConsumer vc, Matrix4f m, Matrix3f n, Cosmetic.Piece p, int argb, int light) {
		float[] xs = {p.x / 16f, (p.x + p.w) / 16f};
		float[] ys = {p.y / 16f, (p.y + p.h) / 16f};
		float[] zs = {p.z / 16f, (p.z + p.d) / 16f};

		for (int f = 0; f < 6; f++) {
			float[] nv = NORMALS[f];
			// vorwärts
			NRM.set(nv[0], nv[1], nv[2]);
			n.transform(NRM).normalize();
			for (int k = 0; k < 4; k++) {
				vertex(vc, m, xs, ys, zs, FACES[f][k], argb, light, NRM.x, NRM.y, NRM.z, p, f);
			}
			// rückwärts (andere Windung, invertierte Normale)
			for (int k = 3; k >= 0; k--) {
				vertex(vc, m, xs, ys, zs, FACES[f][k], argb, light, -NRM.x, -NRM.y, -NRM.z, p, f);
			}
		}
	}

	private static void vertex(VertexConsumer vc, Matrix4f m, float[] xs, float[] ys, float[] zs, int corner,
							   int argb, int light, float nx, float ny, float nz,
							   Cosmetic.Piece p, int face) {
		float x = xs[(corner >> 2) & 1];
		float y = ys[(corner >> 1) & 1];
		float z = zs[corner & 1];
		m.transformPosition(x, y, z, TMP);
		float u = 0.5f, v = 0.5f;
		if (p.uv != null) {
			if (face == 1) { // +Z = Rückseite des Spielers; von hinten gesehen ist x gespiegelt
				u = ((corner >> 2) & 1) == 1 ? p.uv[0] : p.uv[2];
				v = ((corner >> 1) & 1) == 1 ? p.uv[3] : p.uv[1];
			} else if (face == 0) { // -Z = Vorderseite (zum Körper): nicht gespiegelt
				u = ((corner >> 2) & 1) == 1 ? p.uv[2] : p.uv[0];
				v = ((corner >> 1) & 1) == 1 ? p.uv[3] : p.uv[1];
			} else {
				u = p.uv[0] + 0.01f;
				v = p.uv[1] + 0.01f;
			}
		}
		vc.addVertex(TMP.x, TMP.y, TMP.z, argb, u, v, OverlayTexture.NO_OVERLAY, light, nx, ny, nz);
	}

	/** HSV (alle 0..1) nach 0xRRGGBB. */
	private static int hsv(float h, float s, float v) {
		float r, g, b;
		float h6 = h * 6f;
		int i = (int) Math.floor(h6) % 6;
		float f = h6 - (float) Math.floor(h6);
		float p = v * (1f - s);
		float q = v * (1f - f * s);
		float tt = v * (1f - (1f - f) * s);
		switch (i) {
			case 0 -> { r = v; g = tt; b = p; }
			case 1 -> { r = q; g = v; b = p; }
			case 2 -> { r = p; g = v; b = tt; }
			case 3 -> { r = p; g = q; b = v; }
			case 4 -> { r = tt; g = p; b = v; }
			default -> { r = v; g = p; b = q; }
		}
		return ((int) (r * 255f) << 16) | ((int) (g * 255f) << 8) | (int) (b * 255f);
	}

	private CosmeticGeometry() {
	}
}
