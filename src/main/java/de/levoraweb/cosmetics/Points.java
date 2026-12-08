package de.levoraweb.cosmetics;

import net.minecraft.client.Minecraft;

/** Punkte fürs Spielen: alle 20 Sekunden in einer Welt gibt es 5 Punkte. */
public final class Points {
	public static final int TICKS_PER_AWARD = 400;
	public static final int AWARD = 5;
	private static int ticks;
	public static int sessionEarned;

	public static void tick(Minecraft client) {
		if (client.player == null || client.isPaused()) {
			return;
		}
		if (++ticks >= TICKS_PER_AWARD) {
			ticks = 0;
			Config.get().points += AWARD;
			sessionEarned += AWARD;
			Config.save();
		}
	}

	private Points() {
	}
}
