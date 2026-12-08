package de.levoraweb.cosmetics.screen;

import de.levoraweb.cosmetics.Config;
import de.levoraweb.cosmetics.cosmetic.Cosmetic;
import de.levoraweb.cosmetics.cosmetic.Cosmetics;
import de.levoraweb.cosmetics.cosmetic.Emote;
import de.levoraweb.cosmetics.cosmetic.EmoteManager;
import de.levoraweb.cosmetics.cosmetic.Slot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Hauptmenü: Tabs für Slots, Emotes und Skin. Klick auf ein Cosmetic rüstet es aus / legt es ab. */
public class CosmeticsScreen extends Screen {
	private final Screen parent;
	private Slot tab = Slot.HAT;
	private boolean emoteTab = false;
	private int page = 0;

	public CosmeticsScreen(Screen parent) {
		super(Component.literal("Cosmetics"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		int cx = width / 2, gap = 4, tabs = Slot.values().length + 2;
		int tabW = Math.min(96, (width - 20 - gap * (tabs - 1)) / tabs);
		int x = cx - (tabs * tabW + (tabs - 1) * gap) / 2, i = 0;

		for (Slot s : Slot.values()) {
			Button b = Button.builder(Component.literal(s.label), btn -> {
				tab = s;
				emoteTab = false;
				page = 0;
				rebuildWidgets();
			}).bounds(x + i++ * (tabW + gap), 24, tabW, 20).build();
			b.active = emoteTab || tab != s;
			addRenderableWidget(b);
		}
		Button emotes = Button.builder(Component.literal("Emotes"), btn -> {
			emoteTab = true;
			page = 0;
			rebuildWidgets();
		}).bounds(x + i++ * (tabW + gap), 24, tabW, 20).build();
		emotes.active = !emoteTab;
		addRenderableWidget(emotes);
		addRenderableWidget(Button.builder(Component.literal("Skin"),
				btn -> minecraft.gui.setScreen(new SkinScreen(this)))
				.bounds(x + i * (tabW + gap), 24, tabW, 20).build());

		// Einträge
		List<Button> entries = new ArrayList<>();
		if (emoteTab) {
			for (Emote e : Emote.values()) {
				Button b = Button.builder(Component.literal(e.label), btn -> {
					EmoteManager.play(e);
					minecraft.gui.setScreen(null);
				}).bounds(0, 0, 10, 20).build();
				b.active = minecraft.player != null;
				entries.add(b);
			}
		} else {
			String equipped = Config.get().equipped.get(tab.name());
			for (Cosmetic c : Cosmetics.in(tab)) {
				boolean on = c.id.equals(equipped);
				entries.add(Button.builder(Component.literal((on ? "✔ " : "") + c.name), btn -> {
					if (on) Config.get().equipped.remove(tab.name());
					else Config.get().equipped.put(tab.name(), c.id);
					Config.save();
					rebuildWidgets();
				}).bounds(0, 0, 10, 20).build());
			}
		}

		int cols = 3, cellW = Math.min(150, (width - 40) / cols), cellH = 24;
		int left = cx - (cols * cellW + (cols - 1) * gap) / 2, top = 56;
		int rows = Math.max(1, (height - top - 40) / cellH), perPage = cols * rows;
		int pages = Math.max(1, (entries.size() + perPage - 1) / perPage);
		page = Math.min(page, pages - 1);
		for (int k = 0; k < perPage && page * perPage + k < entries.size(); k++) {
			Button b = entries.get(page * perPage + k);
			b.setX(left + (k % cols) * (cellW + gap));
			b.setY(top + (k / cols) * cellH);
			b.setWidth(cellW);
			addRenderableWidget(b);
		}

		int by = height - 28;
		Button prev = Button.builder(Component.literal("<"), btn -> {
			page--;
			rebuildWidgets();
		}).bounds(cx - 110, by, 24, 20).build();
		prev.active = page > 0;
		Button next = Button.builder(Component.literal(">"), btn -> {
			page++;
			rebuildWidgets();
		}).bounds(cx - 82, by, 24, 20).build();
		next.active = page < pages - 1;
		addRenderableWidget(prev);
		addRenderableWidget(next);
		addRenderableWidget(Button.builder(Component.literal("Alles ablegen"), btn -> {
			Config.get().equipped.clear();
			Config.save();
			rebuildWidgets();
		}).bounds(cx - 52, by, 100, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Fertig"), btn -> onClose())
				.bounds(cx + 54, by, 56, 20).build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(g, mouseX, mouseY, partialTick);
		String title = "Levora Cosmetics";
		g.text(font, title, width / 2 - font.width(title) / 2, 8, 0xFFFFFFFF, true);
		String hint = "Vorschau: Inventar (E) oder F5. Emote-Rad: B. Nur für dich sichtbar.";
		g.text(font, hint, width / 2 - font.width(hint) / 2, height - 42, 0xFFAAAAAA, true);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(parent);
	}
}
