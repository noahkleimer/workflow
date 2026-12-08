package de.levoraweb.cosmetics.screen;

import de.levoraweb.cosmetics.Config;
import de.levoraweb.cosmetics.Points;
import de.levoraweb.cosmetics.cosmetic.Cosmetic;
import de.levoraweb.cosmetics.cosmetic.Cosmetics;
import de.levoraweb.cosmetics.cosmetic.Emote;
import de.levoraweb.cosmetics.cosmetic.EmoteManager;
import de.levoraweb.cosmetics.cosmetic.Slot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Levora Store: Kategorien links, Liste in der Mitte, Details + Kaufen/Ausrüsten rechts.
 * Punkte gibt es fürs Spielen. Nicht gekaufte Cosmetics lassen sich nur anprobieren.
 */
public class CosmeticsScreen extends Screen {
	private static final int GOLD = 0xFFFFD84A, GREEN = 0xFF6EE07A, GRAY = 0xFFAAAAAA, WHITE = 0xFFFFFFFF;

	private final Screen parent;
	private Slot tab = Slot.HAT;
	private boolean emoteTab = false;
	private int page = 0;
	private Cosmetic selected;
	private int detailX, detailY;

	public CosmeticsScreen(Screen parent) {
		super(Component.literal("Levora Store"));
		this.parent = parent;
	}

	/** NoahKLM: alles freigeschaltet, unendlich Punkte. */
	private boolean vip() {
		return minecraft != null && minecraft.getUser() != null && "NoahKLM".equalsIgnoreCase(minecraft.getUser().getName());
	}

	private boolean owned(Cosmetic c) {
		return vip() || Cosmetics.priceOf(c) == 0 || Config.get().isOwned(c.id);
	}

	/** Alles, was getragen wird, aber nicht gekauft ist (Anprobe), wieder ablegen. */
	private void purgeTrials() {
		Config cfg = Config.get();
		cfg.equipped.values().removeIf(id -> {
			Cosmetic c = Cosmetics.get(id);
			return c != null && !owned(c);
		});
		Config.save();
	}

	@Override
	protected void init() {
		try {
			build();
		} catch (Throwable e) {
			System.err.println("[LevoraCosmetics] Store-Fehler: " + e);
			e.printStackTrace();
		}
	}

	private void build() {
		Config cfg = Config.get();
		int top = 44, gap = 4;
		// Seitenleiste
		int sx = 16, sw = 98, i = 0;
		for (Slot s : Slot.values()) {
			Button b = Button.builder(Component.literal(s.label), btn -> {
				tab = s;
				emoteTab = false;
				page = 0;
				selected = null;
				rebuildWidgets();
			}).bounds(sx, top + i++ * 24, sw, 20).build();
			b.active = emoteTab || tab != s;
			addRenderableWidget(b);
		}
		Button emotes = Button.builder(Component.literal("Emotes"), btn -> {
			emoteTab = true;
			page = 0;
			selected = null;
			rebuildWidgets();
		}).bounds(sx, top + i++ * 24, sw, 20).build();
		emotes.active = !emoteTab;
		addRenderableWidget(emotes);
		addRenderableWidget(Button.builder(Component.literal("Skin ändern"),
				btn -> minecraft.setScreen(new SkinScreen(this)))
				.bounds(sx, top + i * 24, sw, 20).build());

		// Liste
		int detailW = 170;
		int listX = sx + sw + 10;
		int listW = Math.max(140, width - listX - detailW - 26);
		detailX = listX + listW + 10;
		detailY = top;
		int rowH = 24;
		int perPage = Math.max(1, (height - top - 40) / rowH);

		List<Button> entries = new ArrayList<>();
		if (emoteTab) {
			for (Emote e : Emote.values()) {
				Button b = Button.builder(Component.literal("▶ " + e.label + "   (kostenlos)"), btn -> {
					purgeTrials();
					EmoteManager.play(e);
					minecraft.setScreen(null);
				}).bounds(0, 0, 10, 20).build();
				b.active = minecraft.player != null;
				entries.add(b);
			}
		} else {
			for (Cosmetic c : Cosmetics.in(tab)) {
				boolean on = c.id.equals(cfg.equipped.get(c.slot.name()));
				String label = (c == selected ? "> " : "") + (on ? "✔ " : "") + c.name
						+ (owned(c) ? "" : "   [" + Cosmetics.priceOf(c) + "]");
				entries.add(Button.builder(Component.literal(label), btn -> {
					selected = c;
					rebuildWidgets();
				}).bounds(0, 0, 10, 20).build());
			}
		}
		int pages = Math.max(1, (entries.size() + perPage - 1) / perPage);
		page = Math.min(page, pages - 1);
		for (int k = 0; k < perPage && page * perPage + k < entries.size(); k++) {
			Button b = entries.get(page * perPage + k);
			b.setX(listX);
			b.setY(top + k * rowH);
			b.setWidth(listW);
			addRenderableWidget(b);
		}
		int by = height - 28;
		Button prev = Button.builder(Component.literal("<"), btn -> {
			page--;
			rebuildWidgets();
		}).bounds(listX, by, 24, 20).build();
		prev.active = page > 0;
		Button next = Button.builder(Component.literal(">"), btn -> {
			page++;
			rebuildWidgets();
		}).bounds(listX + 28, by, 24, 20).build();
		next.active = page < pages - 1;
		addRenderableWidget(prev);
		addRenderableWidget(next);

		// Details / Aktionen
		if (selected != null && !emoteTab) {
			Cosmetic c = selected;
			int price = Cosmetics.priceOf(c);
			boolean own = owned(c);
			boolean on = c.id.equals(cfg.equipped.get(c.slot.name()));
			int ay = detailY + 62;
			if (own) {
				addRenderableWidget(Button.builder(Component.literal(on ? "Ablegen" : "Ausrüsten"), btn -> {
					if (on) cfg.equipped.remove(c.slot.name());
					else cfg.equipped.put(c.slot.name(), c.id);
					Config.save();
					rebuildWidgets();
				}).bounds(detailX, ay, detailW, 20).build());
			} else {
				Button buy = Button.builder(Component.literal(cfg.points >= price
						? "Kaufen (" + price + " Punkte)" : "Zu wenig Punkte"), btn -> {
					if (cfg.points >= price) {
						cfg.points -= price;
						cfg.own(c.id);
						cfg.equipped.put(c.slot.name(), c.id);
						Config.save();
						rebuildWidgets();
					}
				}).bounds(detailX, ay, detailW, 20).build();
				buy.active = cfg.points >= price;
				addRenderableWidget(buy);
				addRenderableWidget(Button.builder(Component.literal(on ? "Anprobe beenden" : "Anprobieren"), btn -> {
					if (on) cfg.equipped.remove(c.slot.name());
					else cfg.equipped.put(c.slot.name(), c.id);
					Config.save();
					rebuildWidgets();
				}).bounds(detailX, ay + 24, detailW, 20).build());
			}
		}
		addRenderableWidget(Button.builder(Component.literal("Alles ablegen"), btn -> {
			cfg.equipped.clear();
			Config.save();
			rebuildWidgets();
		}).bounds(detailX, by - 24, detailW, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Fertig"), btn -> onClose())
				.bounds(detailX, by, detailW, 20).build());
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		super.render(g, mouseX, mouseY, partialTick);
		Config cfg = Config.get();
		g.drawString(font, "Levora Store", 16, 14, WHITE, true);
		String bal = vip() ? "Punkte: unendlich" : "Punkte: " + cfg.points;
		g.drawString(font, bal, width - 16 - font.width(bal), 14, GOLD, true);
		String earn = "+" + Points.AWARD + " Punkte alle " + (Points.TICKS_PER_AWARD / 20) + " s im Spiel"
				+ (Points.sessionEarned > 0 ? "  (heute: +" + Points.sessionEarned + ")" : "");
		g.drawString(font, earn, width - 16 - font.width(earn), 26, GRAY, true);
		if (emoteTab) {
			g.drawString(font, "Emotes sind kostenlos. Auch per Taste B.", detailX, detailY, GRAY, true);
		} else if (selected == null) {
			g.drawString(font, "Wähle links ein Cosmetic.", detailX, detailY, GRAY, true);
			g.drawString(font, "Anprobieren geht auch ohne", detailX, detailY + 14, GRAY, true);
			g.drawString(font, "Kauf, nur für dich sichtbar.", detailX, detailY + 26, GRAY, true);
		} else {
			Cosmetic c = selected;
			g.drawString(font, c.name, detailX, detailY, WHITE, true);
			g.drawString(font, c.slot.label, detailX, detailY + 14, GRAY, true);
			int price = Cosmetics.priceOf(c);
			if (owned(c)) g.drawString(font, price == 0 ? "Kostenlos – gehört dir" : "Gekauft", detailX, detailY + 30, GREEN, true);
			else g.drawString(font, "Preis: " + price + " Punkte", detailX, detailY + 30, GOLD, true);
			if (!owned(c) && cfg.points < price)
				g.drawString(font, "Dir fehlen " + (price - cfg.points) + " Punkte", detailX, detailY + 44, GRAY, true);
		}
		String hint = "Vorschau: F5. Menü: K, Emote-Rad: B.";
		g.drawString(font, hint, 16, height - 14, GRAY, true);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		purgeTrials();
		minecraft.setScreen(parent);
	}
}
