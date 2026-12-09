package de.levoraweb.cosmetics.cosmetic;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;

/**
 * Snapshot der Körper-, Kopf- und Beinhaltung des lokalen Spielers, aufgenommen am Ende von
 * PlayerModel#setupAnim. Das Zeichnen der Cosmetics passiert verzögert (Submit-Rendering), und das
 * Spielermodell wird dann auch für andere Spieler benutzt, daher lesen wir nicht direkt vom Modell.
 */
public final class LocalPose {
	/** x, y, z, xRot, yRot, zRot */
	public static final float[] head = new float[6];
	public static final float[] body = new float[6];
	public static final float[] legL = new float[6];
	public static final float[] legR = new float[6];
	public static volatile boolean valid = false;

	public static void capture(PlayerModel model) {
		copy(model.head, head);
		copy(model.body, body);
		copy(model.leftLeg, legL);
		copy(model.rightLeg, legR);
		valid = true;
	}

	private static void copy(ModelPart part, float[] out) {
		out[0] = part.x;
		out[1] = part.y;
		out[2] = part.z;
		out[3] = part.xRot;
		out[4] = part.yRot;
		out[5] = part.zRot;
	}

	private LocalPose() {
	}
}
