package de.levoraweb.cosmetics;

import de.levoraweb.cosmetics.cosmetic.Dances;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Spielt Tänze für den lokalen Spieler ab. Die Pose wird in PlayerModelMixin auf das Modell geschrieben. */
public final class EmotePlayer {
	private static volatile Dances.Dance current;
	private static long start;
	private static double sx, sy, sz;
	private static boolean camChanged;
	private static CameraType prevCam;

	public static boolean isPlaying() {
		return current != null;
	}

	public static Dances.Dance current() {
		return current;
	}

	/** Startzeit (System.currentTimeMillis) des laufenden Tanzes. */
	public static long startedAt() {
		return start;
	}

	public static float time() {
		return (System.currentTimeMillis() - start) / 1000f;
	}

	/** @param camera auf Third-Person (vorne) umschalten, solange der Tanz läuft */
	public static void play(Dances.Dance d, boolean camera) {
		Minecraft mc = Minecraft.getInstance();
		if (current != null) stop();
		start = System.currentTimeMillis();
		current = d;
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

	/** Pose des laufenden Tanzes in die Körperteil-Daten mischen. */
	public static boolean pose(float[][] parts) {
		Dances.Dance d = current;
		if (d == null) return false;
		Dances.apply(d, parts, time());
		return true;
	}

	public static void tick(Minecraft mc) {
		Dances.Dance d = current;
		if (d == null) return;
		LocalPlayer pl = mc.player;
		if (pl == null) {
			stop();
			return;
		}
		if (!d.loop && time() > d.length) {
			stop();
			return;
		}
		boolean moved = Math.abs(pl.getX() - sx) > 0.25 || Math.abs(pl.getZ() - sz) > 0.25 || Math.abs(pl.getY() - sy) > 0.8;
		if (pl.isCrouching() || pl.isPassenger() || moved) stop();
	}

	private EmotePlayer() {
	}
}
