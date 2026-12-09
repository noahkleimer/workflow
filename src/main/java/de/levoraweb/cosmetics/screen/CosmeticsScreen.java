package de.levoraweb.cosmetics.screen;

import de.levoraweb.cosmetics.Config;
import de.levoraweb.cosmetics.Points;
import de.levoraweb.cosmetics.cosmetic.Bundle;
import de.levoraweb.cosmetics.cosmetic.Cosmetic;
import de.levoraweb.cosmetics.cosmetic.Cosmetics;
import de.levoraweb.cosmetics.cosmetic.Emote;
import de.levoraweb.cosmetics.cosmetic.EmoteManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Levora Store: oben Filter und Punkte, links die Tabs, in der Mitte die Bundle-Karten
 * (mit Vorschau der fünf Teile), rechts die Live-Anprobe des ausgewählten Bundles.
 */
public class CosmeticsScreen extends Screen {
	private static final int BG = 0xE60C0C12, PANEL = 0xFF16161F, LINE = 0xFF3A3A4A, TXT = 0xFFFFFFFF, DIM = 0xFF9A9AAE,
			GOLD = 0xFFFFD84A, GREEN = 0xFF6EE07A, HOVER = 0x33FFFFFF;

	private static final String[] STATUS = {"ALLE", "GEKAUFT", "OFFEN"};
	private static final String[] TABS = {"BUNDLES", "EMOTES", "SKIN"};
	/** Buchstaben für die Teile-Vorschau, in der Reihenfolge von Slot: CAPE, WINGS, CHAIN, HAT, FEET. */
	private static final String[] SLOT_LETTER = {"C", "F", "K", "H", "S"};

	private final Screen parent;
	private int tab = 0;
	private int status = 0;
	private int page = 0;
	private Bundle selected;

	private int m = 20, barH = 30, sideW = 118, prevW = 180;
	private int gx0, gx1, gy0, gy1, px0;
	private int cols = 2, cardW = 130, cardH = 96, perPage = 4;
	private final List<Object[]> cards = new ArrayList<>(); // {Bundle|Emote, x, y}

	public CosmeticsScreen(Screen parent) {
		super(Component.literal("Levora Store"));
		this.parent = parent;
	}

	// ---------------------------------------------------------------- Daten
	private boolean vip() {
		return minecraft != null && minecraft.getUser() != null && "NoahKLM".equalsIgnoreCase(minecraft.getUser().getName());
	}

	private boolean owned(Bundle b) {
		return vip() || Config.get().isOwned(b.id);
	}

	private void purgeTrials() {
		Config cfg = Config.get();
		cfg.equipped.values().removeIf(id -> {
			Cosmetic c = Cosmetics.get(id);
			if (c == null) return true;
			Bundle b = Cosmetics.bundleOf(c);
			return b != null && !owned(b);
		});
		Config.save();
	}

	private List<Bundle> visibleBundles() {
		List<Bundle> out = new ArrayList<>();
		for (Bundle b : Cosmetics.BUNDLES) {
			boolean o = owned(b);
			if (status == 1 && !o) continue;
			if (status == 2 && o) continue;
			out.add(b);
		}
		return out;
	}

	private static String cut(String s, int n) {
		return s.length() > n ? s.substring(0, n - 1) + "." : s;
	}

	// ---------------------------------------------------------------- Aufbau
	private void hit(int x, int y, int w, int h, Runnable r) {
		Button b = Button.builder(Component.empty(), btn -> r.run()).bounds(x, y, w, h).build();
		b.setAlpha(0f);
		addRenderableWidget(b);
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
		cards.clear();
		prevW = Math.max(150, Math.min(200, width / 4));
		gx0 = m + sideW + 8;
		px0 = width - m - prevW;
		gx1 = px0 - 8;
		gy0 = m + barH + 10;
		gy1 = height - m - 8;

		// Filter
		hit(m + 6, m + 5, 110, barH - 10, () -> {
			status = (status + 1) % 3;
			page = 0;
			rebuildWidgets();
		});

		// Tabs
		int sy = m + barH + 8;
		for (int i = 0; i < TABS.length; i++) {
			final int idx = i;
			hit(m + 2, sy + i * 24, sideW - 4, 22, () -> {
				if (idx == 2) {
					minecraft.gui.setScreen(new SkinScreen(this));
					return;
				}
				tab = idx;
				page = 0;
				selected = null;
				rebuildWidgets();
			});
		}

		// Raster
		cardW = Math.max(120, Math.min(170, (gx1 - gx0 + 8) / 2 - 8));
		cols = Math.max(1, (gx1 - gx0 + 8) / (cardW + 8));
		cardH = 96;
		int rowH = cardH + 22;
		int rows = Math.max(1, (gy1 - gy0 - 22) / rowH);
		perPage = cols * rows;

		if (tab == 1) {
			Emote[] all = Emote.values();
			int pages = Math.max(1, (all.length + perPage - 1) / perPage);
			page = Math.min(page, pages - 1);
			for (int k = 0; k < perPage && page * perPage + k < all.length; k++) {
				Emote e = all[page * perPage + k];
				int x = gx0 + (k % cols) * (cardW + 8), y = gy0 + (k / cols) * rowH;
				cards.add(new Object[]{e, x, y});
				hit(x, y + 12, cardW, cardH, () -> {
					if (minecraft.player != null) {
						purgeTrials();
						EmoteManager.play(e);
						minecraft.gui.setScreen(null);
					}
				});
			}
			pagerButtons(pages);
		} else {
			List<Bundle> list = visibleBundles();
			int pages = Math.max(1, (list.size() + perPage - 1) / perPage);
			page = Math.min(page, pages - 1);
			for (int k = 0; k < perPage && page * perPage + k < list.size(); k++) {
				Bundle b = list.get(page * perPage + k);
				int x = gx0 + (k % cols) * (cardW + 8), y = gy0 + (k / cols) * rowH;
				cards.add(new Object[]{b, x, y});
				hit(x, y + 12, cardW, cardH, () -> {
					selected = b;
					Cosmetics.equip(b); // Anprobe
					rebuildWidgets();
				});
			}
			pagerButtons(pages);
		}

		// Vorschau-Aktionen
		int ay = height - m - 34;
		if (selected != null && tab == 0) {
			Bundle b = selected;
			hit(px0 + 8, ay, prevW - 16, 24, () -> {
				Config cfg = Config.get();
				if (owned(b)) {
					if (Cosmetics.isEquipped(b)) Cosmetics.unequipAll();
					else Cosmetics.equip(b);
				} else if (cfg.points >= b.price) {
					cfg.points -= b.price;
					cfg.own(b.id);
					Cosmetics.equip(b);
				}
				Config.save();
				rebuildWidgets();
			});
		}
		hit(px0 + 8, height - m - 62, prevW - 16, 22, () -> {
			Cosmetics.unequipAll();
			selected = null;
			rebuildWidgets();
		});
		hit(width - m - 70, m + 5, 64, barH - 10, this::onClose);
	}

	private void pagerButtons(int pages) {
		int by = gy1 - 14;
		if (page > 0) hit(gx0, by, 30, 14, () -> {
			page--;
			rebuildWidgets();
		});
		if (page < pages - 1) hit(gx0 + 40, by, 30, 14, () -> {
			page++;
			rebuildWidgets();
		});
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		if (sy != 0 && mx < px0) {
			int d = sy > 0 ? -1 : 1;
			page = Math.max(0, page + d);
			rebuildWidgets();
			return true;
		}
		return super.mouseScrolled(mx, my, sx, sy);
	}

	// ---------------------------------------------------------------- Zeichnen
	private void rect(GuiGraphicsExtractor g, int x, int y, int w, int h, int col) {
		g.fill(x, y, x + w, y + h, col);
	}

	private void frame(GuiGraphicsExtractor g, int x, int y, int w, int h, int col) {
		rect(g, x, y, w, 1, col);
		rect(g, x, y + h - 1, w, 1, col);
		rect(g, x, y, 1, h, col);
		rect(g, x + w - 1, y, 1, h, col);
	}

	private void text(GuiGraphicsExtractor g, String s, int x, int y, int col) {
		g.text(font, s, x, y, col, true);
	}

	private boolean inside(int mx, int my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partialTick) {
		super.extractRenderState(g, mx, my, partialTick);
		try {
			draw(g, mx, my);
		} catch (Throwable e) {
			System.err.println("[LevoraCosmetics] Zeichenfehler: " + e);
		}
	}

	private void draw(GuiGraphicsExtractor g, int mx, int my) {
		Config cfg = Config.get();
		rect(g, m, m, width - 2 * m, height - 2 * m, BG);
		frame(g, m, m, width - 2 * m, height - 2 * m, LINE);
		rect(g, m, m + barH, width - 2 * m, 1, LINE);
		rect(g, m + sideW, m + barH, 1, height - 2 * m - barH, LINE);
		rect(g, px0 - 4, m + barH, 1, height - 2 * m - barH, LINE);

		// Filterleiste
		frame(g, m + 6, m + 5, 110, barH - 10, LINE);
		text(g, "FILTER: " + STATUS[status], m + 12, m + 11, TXT);
		String bal = vip() ? "PUNKTE: UNENDLICH" : "PUNKTE: " + cfg.points;
		text(g, bal, width - m - 70 - 12 - font.width(bal), m + 11, GOLD);
		frame(g, width - m - 70, m + 5, 64, barH - 10, LINE);
		text(g, "FERTIG", width - m - 64, m + 11, TXT);

		// Tabs
		int sy = m + barH + 8;
		for (int i = 0; i < TABS.length; i++) {
			boolean sel = i == tab;
			int y = sy + i * 24;
			if (sel) {
				rect(g, m + 2, y, sideW - 4, 22, 0x33FFFFFF);
				rect(g, m + 2, y, 3, 22, TXT);
			} else if (inside(mx, my, m + 2, y, sideW - 4, 22)) {
				rect(g, m + 2, y, sideW - 4, 22, HOVER);
			}
			text(g, TABS[i], m + 12, y + 7, sel ? TXT : DIM);
		}
		text(g, "+" + Points.AWARD + " Punkte / " + (Points.TICKS_PER_AWARD / 20) + " s", m + 8, height - m - 22, DIM);
		text(g, "im Spiel", m + 8, height - m - 12, DIM);

		// Karten
		for (Object[] cd : cards) {
			int x = (Integer) cd[1], y = (Integer) cd[2];
			if (cd[0] instanceof Emote e) {
				drawEmote(g, e, x, y, mx, my);
			} else if (cd[0] instanceof Bundle b) {
				drawBundle(g, b, x, y, mx, my);
			}
		}
		if (page > 0) text(g, "<", gx0 + 10, gy1 - 11, TXT);
		text(g, "Seite " + (page + 1), gx0 + 20, gy1 - 11, DIM);
		text(g, ">", gx0 + 54, gy1 - 11, TXT);
		if (cards.isEmpty()) text(g, "Keine Treffer für diesen Filter.", gx0 + 10, gy0 + 10, DIM);

		// Vorschau rechts
		int pyTop = m + barH + 6, pyBot = height - m - 176;
		rect(g, px0, pyTop, prevW, pyBot - pyTop, 0xFF101018);
		frame(g, px0, pyTop, prevW, pyBot - pyTop, LINE);
		preview(g, px0 + 2, pyTop + 2, px0 + prevW - 2, pyBot - 2, mx, my);
		int iy = pyBot + 6;
		int ay = height - m - 34;
		if (selected != null && tab == 0) {
			Bundle b = selected;
			boolean own = owned(b);
			boolean on = Cosmetics.isEquipped(b);
			text(g, cut(b.name, 24), px0 + 8, iy, TXT);
			if (own) {
				text(g, "Gekauft – gehört dir", px0 + 8, iy + 11, GREEN);
			} else {
				text(g, "Preis: " + b.price + " Punkte", px0 + 8, iy + 11, GOLD);
				if (cfg.points < b.price) text(g, "Es fehlen " + (b.price - cfg.points), px0 + 8, iy + 21, DIM);
			}
			int ly = iy + 32;
			for (Cosmetic it : b.items) {
				text(g, it.slot.label + ": " + cut(it.name, 18), px0 + 8, ly, DIM);
				ly += 10;
			}
			boolean can = own || cfg.points >= b.price;
			String label = own ? (on ? "ABLEGEN" : "AUSRÜSTEN") : (can ? "KAUFEN (" + b.price + ")" : "ZU WENIG PUNKTE");
			rect(g, px0 + 8, ay, prevW - 16, 24, can ? 0xFF2D5A3A : 0xFF3A2A2A);
			frame(g, px0 + 8, ay, prevW - 16, 24, can ? GREEN : LINE);
			text(g, label, px0 + prevW / 2 - font.width(label) / 2, ay + 8, TXT);
			if (inside(mx, my, px0 + 8, ay, prevW - 16, 24)) rect(g, px0 + 8, ay, prevW - 16, 24, HOVER);
		} else {
			text(g, "Klick auf ein Bundle =", px0 + 8, iy, DIM);
			text(g, "Anprobe der ganzen Ausrüstung.", px0 + 8, iy + 11, DIM);
			text(g, "Nicht gekauftes wird beim", px0 + 8, iy + 22, DIM);
			text(g, "Schließen abgelegt.", px0 + 8, iy + 33, DIM);
		}
		int ay2 = height - m - 62;
		rect(g, px0 + 8, ay2, prevW - 16, 22, 0xFF22222E);
		frame(g, px0 + 8, ay2, prevW - 16, 22, LINE);
		text(g, "ALLES ABLEGEN", px0 + prevW / 2 - font.width("ALLES ABLEGEN") / 2, ay2 + 7, TXT);
		if (inside(mx, my, px0 + 8, ay2, prevW - 16, 22)) rect(g, px0 + 8, ay2, prevW - 16, 22, HOVER);
	}

	private void drawBundle(GuiGraphicsExtractor g, Bundle b, int x, int y, int mx, int my) {
		int ac = b.accent;
		boolean on = Cosmetics.isEquipped(b);
		boolean own = owned(b);
		text(g, cut(b.name, 18), x, y + 2, TXT);
		int cy = y + 12;
		rect(g, x, cy, cardW, cardH, PANEL);
		for (int i = 0; i < cardH - 4; i += 2) {
			int a = 0x70 - (int) (0x58 * (i / (float) cardH));
			rect(g, x + 2, cy + 2 + i, cardW - 4, 2, (a << 24) | (ac & 0xFFFFFF));
		}
		frame(g, x, cy, cardW, cardH, selected == b ? TXT : ac);

		// Vorschau: ein Kästchen pro Teil (C = Cape, F = Flügel, K = Kette, H = Hut, S = Schuhe)
		int n = b.items.size();
		int chip = (cardW - 12 - (n - 1) * 3) / n;
		int chipY = cy + cardH - 40;
		for (int i = 0; i < n; i++) {
			Cosmetic it = b.items.get(i);
			int cx = x + 6 + i * (chip + 3);
			rect(g, cx, chipY, chip, 16, 0xCC0C0C12);
			frame(g, cx, chipY, chip, 16, ac);
			String l = SLOT_LETTER[it.slot.ordinal()];
			text(g, l, cx + chip / 2 - font.width(l) / 2, chipY + 4, TXT);
		}

		String pt = on ? "✔ AN" : own ? "GEKAUFT" : String.valueOf(b.price);
		int pw = font.width(pt) + 10;
		rect(g, x + 4, cy + cardH - 17, pw, 13, 0xFF1E1E28);
		frame(g, x + 4, cy + cardH - 17, pw, 13, on || own ? GREEN : GOLD);
		text(g, pt, x + 9, cy + cardH - 14, on || own ? GREEN : GOLD);
		if (inside(mx, my, x, cy, cardW, cardH)) rect(g, x, cy, cardW, cardH, HOVER);
	}

	private void drawEmote(GuiGraphicsExtractor g, Emote e, int x, int y, int mx, int my) {
		text(g, e.label, x, y + 2, TXT);
		rect(g, x, y + 12, cardW, cardH, PANEL);
		frame(g, x, y + 12, cardW, cardH, 0xFF8A7AFF);
		text(g, "▶ ABSPIELEN", x + 6, y + 12 + cardH / 2 - 4, DIM);
		rect(g, x + 4, y + 12 + cardH - 16, 52, 12, 0xFF2A2A38);
		text(g, "GRATIS", x + 8, y + 12 + cardH - 14, GREEN);
		if (inside(mx, my, x, y + 12, cardW, cardH)) rect(g, x, y + 12, cardW, cardH, HOVER);
	}

	/** Live-Vorschau des eigenen Spielers (mit angelegten Teilen). */
	private void preview(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int mx, int my) {
		if (minecraft == null || minecraft.player == null) return;
		InventoryScreen.extractEntityInInventoryFollowsMouse(g, x1, y1, x2, y2, Math.max(30, (y2 - y1) / 3), 0.0625f,
				mx, my, minecraft.player);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		purgeTrials();
		minecraft.gui.setScreen(parent);
	}
}
