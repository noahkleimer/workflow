package de.levoraweb.cosmetics.cosmetic;

import de.levoraweb.cosmetics.emote.EmotePlayer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;

/**
 * Snapshot der Körperteil-Transformationen des lokalen Spielers, aufgenommen am Ende von
 * PlayerModel#setupAnim. Das Zeichnen der Cosmetics passiert verzögert (Submit-Rendering), und das
 * Spielermodell wird dann auch für andere Spieler benutzt, daher lesen wir nicht direkt vom Modell.
 * Hier wird auch die Pose eines laufenden Emotes auf das Modell geschrieben.
 */
public final class LocalPose {
	/** Pro Körperteil (Index = Attach.ordinal()): x, y, z, xRot, yRot, zRot, yScale */
	public static final float[][] parts = new float[Attach.PARTS][7];
	public static final float[] head = parts[Attach.HEAD.ordinal()];
	public static final float[] body = parts[Attach.BODY.ordinal()];
	public static volatile boolean valid = false;

	public static void capture(PlayerModel model) {
		ModelPart[] ps = {model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg};
		for (int i = 0; i < ps.length; i++) copy(ps[i], parts[i]);
		if (EmotePlayer.isPlaying()) {
			EmotePlayer.pose(parts);
			for (int i = 0; i < ps.length; i++) write(parts[i], ps[i]);
		}
		valid = true;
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

	private static void write(float[] in, ModelPart part) {
		part.x = in[0];
		part.y = in[1];
		part.z = in[2];
		part.xRot = in[3];
		part.yRot = in[4];
		part.zRot = in[5];
		part.yScale = in[6];
	}

	private LocalPose() {
	}
}
