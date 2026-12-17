package de.levoraweb.cosmetics.cosmetic;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;

/**
 * Schnappschuss der Körperteil-Transformationen eines Spielers, aufgenommen am Ende von
 * PlayerModel#setupAnim. Das Zeichnen der Cosmetics passiert verzögert (Submit-Rendering), und das
 * Spielermodell wird für alle Spieler benutzt, daher lesen wir nicht direkt vom Modell.
 */
public final class LocalPose {
	private static ModelPart[] parts(PlayerModel model) {
		return new ModelPart[]{model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg};
	}

	/** Pro Körperteil (Index = Attach.ordinal()): x, y, z, xRot, yRot, zRot, yScale */
	public static void capture(PlayerModel model, float[][] out) {
		ModelPart[] ps = parts(model);
		for (int i = 0; i < ps.length; i++) copy(ps[i], out[i]);
	}

	/** Pose (z. B. eines Tanzes) zurück auf das Modell schreiben. */
	public static void write(PlayerModel model, float[][] in) {
		ModelPart[] ps = parts(model);
		for (int i = 0; i < ps.length; i++) {
			float[] v = in[i];
			ModelPart p = ps[i];
			p.x = v[0];
			p.y = v[1];
			p.z = v[2];
			p.xRot = v[3];
			p.yRot = v[4];
			p.zRot = v[5];
		}
	}

	private static void copy(ModelPart part, float[] out) {
		out[0] = part.x;
		out[1] = part.y;
		out[2] = part.z;
		out[3] = part.xRot;
		out[4] = part.yRot;
		out[5] = part.zRot;
		out[6] = part.yScale;
	}

	private LocalPose() {
	}
}
