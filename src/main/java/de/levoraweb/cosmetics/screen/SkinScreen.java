package de.levoraweb.cosmetics.screen;

import de.levoraweb.cosmetics.Config;
import de.levoraweb.cosmetics.skin.SkinService;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Skin im Spiel wechseln: Spielername (Skin kopieren), PNG-URL oder lokaler Dateipfad. */
public class SkinScreen extends Screen {
	private final Screen parent;
	private EditBox field;
	private String status = "";
	private boolean busy;

	public SkinScreen(Screen parent) {
		super(Component.literal("Skin ändern"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		int cx = width / 2;
		field = new EditBox(font, cx - 150, 50, 300, 20, Component.literal("Quelle"));
		field.setMaxLength(512);
		field.setHint(Component.literal("Spielername, https://...png oder Dateipfad (64x64)"));
		addRenderableWidget(field);

		addRenderableWidget(Button.builder(Component.literal("Skin anwenden"), b -> apply(field.getValue()))
				.bounds(cx - 150, 76, 300, 20).build());

		Button variant = Button.builder(Component.empty(), b -> {
			Config.get().slimSkin = !Config.get().slimSkin;
			Config.save();
			rebuildWidgets();
		}).bounds(cx - 150, 100, 300, 20).build();
		variant.setMessage(Component.literal("Modell: " + (Config.get().slimSkin ? "Slim (Alex)" : "Classic (Steve)")));
		addRenderableWidget(variant);

		int y = 130;
		for (String src : Config.get().recentSkins) {
			String label = src.length() > 40 ? "..." + src.substring(src.length() - 37) : src;
			addRenderableWidget(Button.builder(Component.literal("Zuletzt: " + label), b -> apply(src))
					.bounds(cx - 150, y, 300, 20).build());
			y += 22;
		}
		addRenderableWidget(Button.builder(Component.literal("Zurück"), b -> onClose())
				.bounds(cx - 50, height - 28, 100, 20).build());
	}

	private void apply(String raw) {
		if (busy || raw == null || raw.isBlank()) return;
		busy = true;
		status = "Wird hochgeladen ...";
		SkinService.apply(raw, Config.get().slimSkin).whenComplete((msg, err) -> minecraft.execute(() -> {
			busy = false;
			status = err != null ? "Fehler: " + (err.getCause() != null ? err.getCause().getMessage() : err.getMessage()) : msg;
		}));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(g, mouseX, mouseY, partialTick);
		String title = "Skin ändern";
		g.text(font, title, width / 2 - font.width(title) / 2, 24, 0xFFFFFFFF, true);
		if (!status.isEmpty()) {
			g.text(font, status, width / 2 - font.width(status) / 2, height - 44, 0xFFFFFF55, true);
		}
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(parent);
	}
}
