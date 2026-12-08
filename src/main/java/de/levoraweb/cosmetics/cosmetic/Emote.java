package de.levoraweb.cosmetics.cosmetic;

import net.minecraft.client.model.player.PlayerModel;

/**
 * Tänze und Gesten. Jede Pose überschreibt pro Frame die Rotationen der Körperteile.
 * Winkel sind Radiant, t sind Sekunden seit Start. Rechter Arm/Bein: zRot positiv = nach außen.
 */
public enum Emote {
	WAVE("Winken", (m, t) -> {
		m.rightArm.xRot = -2.7f;
		m.rightArm.yRot = 0f;
		m.rightArm.zRot = (float) Math.sin(t * 9f) * 0.5f;
		m.head.yRot = (float) Math.sin(t * 2f) * 0.15f;
	}),

	DISCO("Disco", (m, t) -> {
		float sway = (float) Math.sin(t * 6f);
		m.rightArm.xRot = 0f;
		m.rightArm.yRot = 0f;
		m.rightArm.zRot = 2.4f + sway * 0.2f;
		m.leftArm.xRot = 0f;
		m.leftArm.yRot = 0f;
		m.leftArm.zRot = -0.25f;
		m.body.zRot = sway * 0.12f;
		m.head.zRot = -sway * 0.12f;
		m.rightLeg.zRot = 0.15f + Math.max(0f, sway) * 0.2f;
		m.leftLeg.zRot = -0.15f + Math.min(0f, sway) * 0.2f;
	}),

	ROBOT("Roboter", (m, t) -> {
		int step = (int) (t * 3f) & 3;
		float[] arm = {-1.57f, 0f, -3.0f, -1.57f};
		m.rightArm.xRot = arm[step];
		m.leftArm.xRot = arm[(step + 2) & 3];
		m.rightArm.yRot = 0f;
		m.leftArm.yRot = 0f;
		m.rightArm.zRot = 0f;
		m.leftArm.zRot = 0f;
		m.head.yRot = ((step & 1) == 0 ? 1f : -1f) * 0.5f;
		m.rightLeg.xRot = ((step & 1) == 0) ? 0.4f : -0.4f;
		m.leftLeg.xRot = -m.rightLeg.xRot;
	}),

	HIPS("Hüftschwung", (m, t) -> {
		float s = (float) Math.sin(t * 5f);
		m.body.yRot = s * 0.5f;
		m.head.yRot = -s * 0.3f;
		m.rightArm.xRot = -0.5f;
		m.leftArm.xRot = -0.5f;
		m.rightArm.yRot = -s * 0.6f;
		m.leftArm.yRot = -s * 0.6f;
		m.rightArm.zRot = 0.2f;
		m.leftArm.zRot = -0.2f;
		m.rightLeg.yRot = s * 0.3f;
		m.leftLeg.yRot = s * 0.3f;
	}),

	JACK("Hampelmann", (m, t) -> {
		float p = ((float) Math.sin(t * 8f) + 1f) / 2f;
		float armUp = 0.1f + p * 2.9f;
		float legOut = 0.05f + p * 0.4f;
		m.rightArm.xRot = 0f;
		m.leftArm.xRot = 0f;
		m.rightArm.yRot = 0f;
		m.leftArm.yRot = 0f;
		m.rightArm.zRot = armUp;
		m.leftArm.zRot = -armUp;
		m.rightLeg.zRot = legOut;
		m.leftLeg.zRot = -legOut;
	}),

	BOW("Verbeugung", (m, t) -> {
		float amt = (float) Math.sin(Math.PI * ((t % 3f) / 3f));
		m.body.xRot = amt * 1.0f;
		m.head.xRot = amt * 0.5f;
		m.rightArm.xRot = amt * 0.3f;
		m.leftArm.xRot = amt * 0.3f;
	}),

	DAB("Dab", (m, t) -> {
		float a = Math.min(1f, t * 6f);
		m.head.xRot = 0.6f * a;
		m.head.yRot = -0.5f * a;
		m.rightArm.xRot = -1.6f * a;
		m.rightArm.zRot = 0.5f * a;
		m.leftArm.xRot = -1.7f * a;
		m.leftArm.yRot = 0.9f * a;
		m.leftArm.zRot = 0f;
	}),

	FLOSS("Floss", (m, t) -> {
		float s = (float) Math.sin(t * 8f);
		m.rightArm.xRot = -0.2f;
		m.leftArm.xRot = -0.2f;
		m.rightArm.yRot = s * 0.9f;
		m.leftArm.yRot = s * 0.9f;
		m.rightArm.zRot = 0.3f;
		m.leftArm.zRot = -0.3f;
		m.body.yRot = -s * 0.5f;
		m.rightLeg.yRot = s * 0.4f;
		m.leftLeg.yRot = s * 0.4f;
		m.head.yRot = s * 0.2f;
	}),

	CLAP("Klatschen", (m, t) -> {
		float c = 0.5f + 0.5f * (float) Math.sin(t * 12f);
		m.rightArm.xRot = -1.4f;
		m.leftArm.xRot = -1.4f;
		m.rightArm.yRot = -0.15f - 0.55f * c;
		m.leftArm.yRot = 0.15f + 0.55f * c;
		m.rightArm.zRot = 0f;
		m.leftArm.zRot = 0f;
	}),

	SALUTE("Salutieren", (m, t) -> {
		float a = Math.min(1f, t * 5f);
		m.rightArm.xRot = -2.9f * a;
		m.rightArm.zRot = 0.35f * a;
		m.head.xRot = -0.1f * a;
	}),

	CHEER("Jubeln", (m, t) -> {
		float s = (float) Math.sin(t * 7f);
		m.rightArm.xRot = 0f;
		m.leftArm.xRot = 0f;
		m.rightArm.zRot = 2.7f + s * 0.3f;
		m.leftArm.zRot = -2.7f - s * 0.3f;
		m.head.xRot = -0.3f;
		m.rightLeg.zRot = 0.1f;
		m.leftLeg.zRot = -0.1f;
	}),

	WINGS("Flügel ausbreiten", (m, t) -> {
		float s = (float) Math.sin(t * 2.2f);
		m.rightArm.xRot = 0f;
		m.leftArm.xRot = 0f;
		m.rightArm.zRot = 1.4f + s * 0.25f;
		m.leftArm.zRot = -1.4f - s * 0.25f;
		m.head.xRot = -0.15f;
	}),

	FIGHT("Kampfpose", (m, t) -> {
		float s = (float) Math.sin(t * 3f) * 0.05f;
		m.body.yRot = 0.4f;
		m.head.yRot = -0.4f;
		m.rightArm.xRot = -1.3f + s;
		m.rightArm.yRot = -0.3f;
		m.leftArm.xRot = -1.0f - s;
		m.leftArm.yRot = 0.5f;
		m.rightLeg.xRot = 0.5f;
		m.leftLeg.xRot = -0.4f;
	});

	@FunctionalInterface
	public interface Pose {
		void apply(PlayerModel model, float t);
	}

	public final String label;
	public final Pose pose;

	Emote(String label, Pose pose) {
		this.label = label;
		this.pose = pose;
	}
}
