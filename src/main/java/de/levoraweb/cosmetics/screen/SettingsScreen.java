package de.levoraweb.cosmetics.screen;

import de.levoraweb.cosmetics.Config;
import de.levoraweb.cosmetics.LevoraCosmeticsClient;
import de.levoraweb.cosmetics.Sync;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Mod-Menü / Einstellungen: wie der Store erreichbar ist (Taste, Pause-Menü, Inventar, Chat-Befehl),
 * Anzeige und Skin-Wechsel. Erreichbar über den Store (⚙), /levora oder den Pause-Menü-Button.
 */
public class SettingsScreen extends Screen {
	private final Screen parent;
	private final List<Object[]> labels = new ArrayList<>(); // {text, x, y, color}
	private int statusX, statusY = -1, statusW;

	public SettingsScreen(Screen parent) {
		super(Component.literal("Levora Einstellungen"));
		this.parent = parent;
	}

	private static String onOff(boolean b) {
		return b ? "§aAN" : "§cAUS";
	}

	private void toggle(int x, int y, int w, String label, Supplier<Boolean> get, Consumer<Boolean> set) {
		Button b = Button.builder(Component.literal(label + ": " + onOff(get.get())), btn -> {
			set.accept(!get.get());
			Config.save();
			rebuildWidgets();
		}).bounds(x, y, w, 20).build();
		addRenderableWidget(b);
	}

	@Override
	protected void init() {
		labels.clear();
		Config c = Config.get();
		int w = Math.min(300, width - 40), x = width / 2 - w / 2;
		int y = 40;
		labels.add(new Object[]{"STORE ÖFFNEN MIT …", x, y, 0xFFFFD84A});
		y += 12;
		String key = LevoraCosmeticsClient.menuKey != null ? LevoraCosmeticsClient.menuKey.getTranslatedKeyMessage().getString() : "K";
		String ek = LevoraCosmeticsClient.emoteKey != null ? LevoraCosmeticsClient.emoteKey.getTranslatedKeyMessage().getString() : "B";
		labels.add(new Object[]{"Store [" + key + "] · Tänze [" + ek + "]  (ändern: Optionen → Steuerung)", x, y, 0xFFB0B0C8});
		y += 12;
		toggle(x, y, w, "Button im Pause-Menü", () -> c.pauseButton, v -> c.pauseButton = v);
		y += 22;
		int hw = (w - 4) / 2;
		toggle(x, y, hw, "Button im Inventar", () -> c.inventoryButton, v -> c.inventoryButton = v);
		addRenderableWidget(Button.builder(Component.literal("Position: " + (c.inventoryButtonSide == 0 ? "Links" : "Rechts")), b -> {
			c.inventoryButtonSide = 1 - c.inventoryButtonSide;
			Config.save();
			rebuildWidgets();
		}).bounds(x + hw + 4, y, hw, 20).build());
		y += 22;
		toggle(x, y, w, "Chat-Befehle /cosmetics, /levora, /tanz", () -> c.chatCommand, v -> c.chatCommand = v);
		y += 30;
		labels.add(new Object[]{"ANZEIGE", x, y, 0xFF7EC8F0});
		y += 12;
		toggle(x, y, hw, "Cosmetics ausblenden", () -> c.hideCosmetics, v -> c.hideCosmetics = v);
		toggle(x + hw + 4, y, hw, "Tanz-Kamera", () -> c.emoteCamera, v -> c.emoteCamera = v);
		y += 22;
		toggle(x, y, hw, "Levora-Icon am Namen", () -> c.nameIcon, v -> c.nameIcon = v);
		toggle(x + hw + 4, y, hw, "Eigener Name (F5)", () -> c.ownNameTag, v -> c.ownNameTag = v);
		y += 30;
		labels.add(new Object[]{"ONLINE – ANDERE SEHEN DEINE COSMETICS", x, y, 0xFF7CF0A0});
		y += 12;
		EditBox url = new EditBox(font, x, y, w, 18, Component.literal("Levora-Server"));
		url.setMaxLength(200);
		url.setValue(c.backendUrl == null ? "" : c.backendUrl);
		url.setHint(Component.literal("Standard: " + Sync.DEFAULT_URL));
		url.setResponder(v -> {
			c.backendUrl = v.trim();
			Config.save();
		});
		addRenderableWidget(url);
		y += 22;
		toggle(x, y, hw, "Meine teilen", () -> c.shareCosmetics, v -> c.shareCosmetics = v);
		toggle(x + hw + 4, y, hw, "Andere anzeigen", () -> c.showOthers, v -> c.showOthers = v);
		y += 23;
		statusX = x;
		statusY = y;
		statusW = w;
		y += 18;
		addRenderableWidget(Button.builder(Component.literal("Store öffnen"), b -> minecraft.gui.setScreen(new CosmeticsScreen(null)))
				.bounds(x, Math.min(y, height - 52), hw, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Skin ändern"), b -> minecraft.gui.setScreen(new SkinScreen(this)))
				.bounds(x + hw + 4, Math.min(y, height - 52), hw, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Fertig"), b -> onClose())
				.bounds(width / 2 - 50, height - 28, 100, 20).build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(g, mouseX, mouseY, partialTick);
		String title = "Levora Cosmetics – Einstellungen";
		g.text(font, title, width / 2 - font.width(title) / 2, 18, 0xFFFFFFFF, true);
		for (Object[] l : labels) {
			g.text(font, (String) l[0], (Integer) l[1], (Integer) l[2], (Integer) l[3], true);
		}
		if (statusY >= 0) {
			String st = Sync.status();
			if (font.width(st) > statusW) st = font.plainSubstrByWidth(st, statusW - 8) + "…";
			g.text(font, st, statusX, statusY, st.startsWith("Verbunden") ? 0xFF7CF0A0 : 0xFFB0B0C8, true);
		}
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(parent);
	}
}
