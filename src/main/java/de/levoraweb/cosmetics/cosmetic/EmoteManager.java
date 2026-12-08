package de.levoraweb.cosmetics.cosmetic;

import net.minecraft.client.Minecraft;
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
		model.hat.copyFrom(model.head);
		model.jacket.copyFrom(model.body);
		model.leftSleeve.copyFrom(model.leftArm);
		model.rightSleeve.copyFrom(model.rightArm);
		model.leftPants.copyFrom(model.leftLeg);
		model.rightPants.copyFrom(model.rightLeg);
	}

	private EmoteManager() {
	}
}
