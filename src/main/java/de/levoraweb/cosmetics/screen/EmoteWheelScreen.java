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
		int cols = 4, bw = 100, bh = 20, gap = 4;
		int rows = (all.length + cols - 1) / cols;
		int left = cx - (cols * bw + (cols - 1) * gap) / 2, top = cy - (rows * (bh + gap)) / 2 - 12;
		for (int i = 0; i < all.length; i++) {
			Emote e = all[i];
			int x = left + (i % cols) * (bw + gap), y = top + (i / cols) * (bh + gap);
			addRenderableWidget(Button.builder(Component.literal(e.label), b -> {
				EmoteManager.play(e);
				onClose();
			}).bounds(x, y, bw, bh).build());
		}
		addRenderableWidget(Button.builder(Component.literal("Stop"), b -> {
			EmoteManager.stop();
			onClose();
		}).bounds(cx - 25, top + rows * (bh + gap) + 6, 50, 20).build());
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
