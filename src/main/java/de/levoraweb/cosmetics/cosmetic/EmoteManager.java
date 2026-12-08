package de.levoraweb.cosmetics.cosmetic;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/** Verwaltet den aktuell laufenden Emote des lokalen Spielers (nur lokal sichtbar). */
public final class EmoteManager {
	private static Emote current;
	private static long startMs;
	private static Vec3 startPos = Vec3.ZERO;

	public static void play(Emote emote) {
		LocalPlayer p = Minecraft.getInstance().player;
		if (p == null) return;
		current = emote;
		startMs = System.currentTimeMillis();
		startPos = p.position();
	}

	public static void stop() {
		current = null;
	}

	public static Emote current() {
		return current;
	}

	/** Pro Client-Tick: Emote beenden, sobald sich der Spieler bewegt oder schleicht. */
	public static void tick(Minecraft mc) {
		if (current == null) return;
		LocalPlayer p = mc.player;
		if (p == null) {
			stop();
			return;
		}
		if (p.isShiftKeyDown() || p.position().distanceToSqr(startPos) > 0.0009) {
			stop();
		}
	}

	/** Wird aus PlayerModel#setupAnim aufgerufen (nur für den lokalen Spieler). */
	public static void apply(PlayerModel model) {
		if (current == null) return;
		float t = (System.currentTimeMillis() - startMs) / 1000f;
		current.pose.apply(model, t);
		// Overlay-Teile (Hut, Jacke, Ärmel, Hosen) müssen der neuen Pose folgen.
		copy(model.head, model.hat);
		copy(model.body, model.jacket);
		copy(model.leftArm, model.leftSleeve);
		copy(model.rightArm, model.rightSleeve);
		copy(model.leftLeg, model.leftPants);
		copy(model.rightLeg, model.rightPants);
	}

	private static void copy(ModelPart from, ModelPart to) {
		to.x = from.x;
		to.y = from.y;
		to.z = from.z;
		to.xRot = from.xRot;
		to.yRot = from.yRot;
		to.zRot = from.zRot;
	}

	private EmoteManager() {
	}
}
