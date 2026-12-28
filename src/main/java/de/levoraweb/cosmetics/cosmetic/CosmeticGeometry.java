package de.levoraweb.cosmetics.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.IdentityHashMap;
import java.util.Map;

/** Schreibt die Flächen aus dem {@link Emitter} in einen VertexConsumer (nur Render-Thread). */
public final class CosmeticGeometry {
	private static final int FULL_BRIGHT = 0xF000F0;
	private static final Map<Model, Pose> POSES = new IdentityHashMap<>();

	static void model(Cosmetic c, PoseStack.Pose pose, VertexConsumer vc, int light, Motion m, float[][] parts) {
		Emitter.model(c, POSES.computeIfAbsent(c.model, Pose::new), m, parts, sink(pose, vc, light));
	}

	static void cloth(Cosmetic c, PoseStack.Pose pose, VertexConsumer vc, int light, Motion m, float[][] parts) {
		c.cloth.emit(m, parts, sink(pose, vc, light));
	}

	private static Emitter.Sink sink(PoseStack.Pose pose, VertexConsumer vc, int light) {
		Matrix4f m = new Matrix4f(pose.pose());
		Matrix3f n = m.normal(new Matrix3f());
		// Leuchtende Flächen bekommen die Normale nach oben: volle Helligkeit ohne Schattenseite
		Vector3f up = n.transform(new Vector3f(0f, -1f, 0f)).normalize();
		Vector3f q = new Vector3f(), o = new Vector3f();
		return (v, nr, glow) -> {
			for (int k = 0; k < 4; k++) {
				if (glow) o.set(up);
				else n.transform(o.set(nr[k * 3], nr[k * 3 + 1], nr[k * 3 + 2])).normalize();
				m.transformPosition(v[k * 5] / 16f, v[k * 5 + 1] / 16f, v[k * 5 + 2] / 16f, q);
				vc.addVertex(q.x, q.y, q.z, 0xFFFFFFFF, v[k * 5 + 3], v[k * 5 + 4], OverlayTexture.NO_OVERLAY,
						glow ? FULL_BRIGHT : light, o.x, o.y, o.z);
			}
		};
	}

	private CosmeticGeometry() {
	}
}
