package de.levoraweb.cosmetics.screen;

import de.levoraweb.cosmetics.cosmetic.Emote;
import de.levoraweb.cosmetics.cosmetic.EmoteManager;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Kreisförmige Auswahl der Emotes. */
public class EmoteWheelScreen extends Screen {
	public EmoteWheelScreen() {
		super(Component.literal("Emotes"));
	}

	@Override
	protected void init() {
		Emote[] all = Emote.values();
		int cx = width / 2, cy = height / 2;
		for (int i = 0; i < all.length; i++) {
			Emote e = all[i];
			double a = -Math.PI / 2 + 2 * Math.PI * i / all.length;
			int x = cx + (int) (Math.cos(a) * 90) - 45, y = cy + (int) (Math.sin(a) * 70) - 10;
			addRenderableWidget(Button.builder(Component.literal(e.label), b -> {
				EmoteManager.play(e);
				onClose();
			}).bounds(x, y, 90, 20).build());
		}
		addRenderableWidget(Button.builder(Component.literal("Stop"), b -> {
			EmoteManager.stop();
			onClose();
		}).bounds(cx - 25, cy - 10, 50, 20).build());
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(null);
	}
}
