package de.levoraweb.cosmetics.emote;

import de.levoraweb.cosmetics.Config;
import de.levoraweb.cosmetics.cosmetic.Cosmetic;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Spielt Emotes für den lokalen Spieler ab (Pose wird in LocalPose auf das Modell geschrieben). */
public final class EmotePlayer {
	private static Emote current;
	private static long start;
	private static double sx, sy, sz;
	private static boolean camChanged;
	private static CameraType prevCam;

	public static boolean isPlaying() {
		return current != null;
	}

	public static Emote current() {
		return current;
	}

	/** Effekt-Modell des laufenden Emotes oder null. */
	public static Cosmetic effect() {
		return current == null ? null : current.effect;
	}

	public static float time() {
		return (System.currentTimeMillis() - start) / 1000f;
	}

	/** @param camera auf Third-Person (vorne) umschalten, solange das Emote läuft */
	public static void play(Emote e, boolean camera) {
		Minecraft mc = Minecraft.getInstance();
		if (current != null) stop();
		current = e;
		start = System.currentTimeMillis();
		LocalPlayer pl = mc.player;
		if (pl != null) {
			sx = pl.getX();
			sy = pl.getY();
			sz = pl.getZ();
		}
		if (camera && Config.get().emoteCamera && mc.options.getCameraType() == CameraType.FIRST_PERSON) {
			prevCam = mc.options.getCameraType();
			mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
			camChanged = true;
		}
	}

	public static void stop() {
		current = null;
		if (camChanged) {
			camChanged = false;
			Minecraft mc = Minecraft.getInstance();
			if (mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT && prevCam != null) {
				mc.options.setCameraType(prevCam);
			}
		}
	}

	/** Pose des laufenden Emotes in die Körperteil-Daten schreiben. */
	public static void pose(float[][] parts) {
		Emote e = current;
		if (e != null) Emotes.apply(e, parts, time());
	}

	public static void tick(Minecraft mc) {
		Emote e = current;
		if (e == null) return;
		LocalPlayer pl = mc.player;
		if (pl == null) {
			stop();
			return;
		}
		if (!e.loop && time() > e.length) {
			stop();
			return;
		}
		if (mc.screen != null) return; // im Store (Vorschau) nicht abbrechen
		boolean moved = Math.abs(pl.getX() - sx) > 0.2 || Math.abs(pl.getZ() - sz) > 0.2 || Math.abs(pl.getY() - sy) > 0.6;
		if (pl.isCrouching() || pl.isPassenger() || (!e.allowMove && moved) || pl.swinging) {
			stop();
		}
	}

	private EmotePlayer() {
	}
}
