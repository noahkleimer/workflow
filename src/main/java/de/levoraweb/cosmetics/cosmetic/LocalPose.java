package de.levoraweb.cosmetics.cosmetic;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;

/**
 * Schnappschuss der Körperteil-Transformationen eines Spielers, aufgenommen am Ende von
 * PlayerModel#setupAnim. Das Zeichnen der Cosmetics passiert verzögert (Submit-Rendering), und das
 * Spielermodell wird für alle Spieler benutzt, daher lesen wir nicht direkt vom Modell.
 */
public final class LocalPose {
	/** Pro Körperteil (Index = Attach.ordinal()): x, y, z, xRot, yRot, zRot, yScale */
	public static void capture(PlayerModel model, float[][] out) {
		ModelPart[] ps = {model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg};
		for (int i = 0; i < ps.length; i++) copy(ps[i], out[i]);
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
