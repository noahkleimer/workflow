package de.levoraweb.cosmetics.screen;

import de.levoraweb.cosmetics.Config;
import de.levoraweb.cosmetics.Points;
import de.levoraweb.cosmetics.Preview;
import de.levoraweb.cosmetics.cosmetic.Bundle;
import de.levoraweb.cosmetics.cosmetic.Cosmetic;
import de.levoraweb.cosmetics.cosmetic.Cosmetics;
import de.levoraweb.cosmetics.cosmetic.Dances;
import de.levoraweb.cosmetics.EmotePlayer;
import de.levoraweb.cosmetics.cosmetic.Slot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Levora Store. Links die Kategorien (Bundles, Capes, Hüte, Flügel, Pets, Ketten), in der Mitte ein
 * scrollbares Kartenraster mit 3D-Vorschaubildern (als Textur gecacht, daher flüssig), rechts die
 * Live-Vorschau des eigenen Spielers mit Kaufen/Anlegen.
 */
public class CosmeticsScreen extends Screen {
	private static final int BG = 0xF20C0C14, PANEL = 0xFF13131D, CARD = 0xFF1A1A27, CARD_HI = 0xFF232334,
			LINE = 0xFF2E2E42, TXT = 0xFFFFFFFF, DIM = 0xFF9A9AB4, GOLD = 0xFFFFD84A, GREEN = 0xFF6EE07A,
			ACCENT = 0xFF8C6CFF;
	private static final String[] RARITY = {"Gratis", "Gewöhnlich", "Selten", "Episch", "Legendär", "Mythisch"};
	private static final int[] RARITY_COL = {0xFF6EE07A, 0xFFB0B0C0, 0xFF4FA8FF, 0xFFB06AFF, 0xFFFFB02E, 0xFFFF4E6E};
	private static final String[] FILTER = {"Alle", "Gekauft", "Offen"};

	private static final String[] CATS = {"Bundles", "Capes", "Hüte", "Flügel", "Pets", "Ketten", "Tänze"};
	/** null = Bundles */
	private static final Slot[] CAT_SLOT = {null, Slot.BACK, Slot.HAT, Slot.WINGS, Slot.PET, Slot.CHAIN, Slot.EMOTE};

	private static int lastCat = 0;

	/** Beim nächsten Öffnen diese Kategorie zeigen. */
	public static void openCategory(Slot slot) {
		for (int i = 0; i < CAT_SLOT.length; i++) if (CAT_SLOT[i] == slot) lastCat = i;
	}

	private final Screen parent;
	private final Map<String, String> before;
	private int cat = lastCat;
	private int filter = 0;
	private int scroll = 0;
	private float yaw = 0f;
	private boolean spin = true;
	/** Cosmetic oder Bundle */
	private Object selected;
	/** Ein Tanz läuft nur als Vorschau im Store (wird beim Schließen gestoppt). */
	private boolean dancePreview;

	// Layout
	private int m, sideX, sideW, gridX0, gridX1, gridY0, gridY1, rightX, rightW, cardW, cardH, cols, thumbH;
	private int actionY, actionX, actionW;
	private final List<Object[]> cards = new ArrayList<>(); // {obj, x, y}

	public CosmeticsScreen(Screen parent) {
		super(Component.literal("Levora Store"));
		this.parent = parent;
		this.before = new HashMap<>(Config.get().equipped);
	}

	// ---------------------------------------------------------------- Daten
	private boolean vip() {
		return minecraft != null && minecraft.getUser() != null && "NoahKLM".equalsIgnoreCase(minecraft.getUser().getName());
	}

	private boolean owned(Cosmetic c) {
		return c != null && (vip() || Cosmetics.priceOf(c) == 0 || Config.get().isOwned(c.id));
	}

	private boolean owned(Bundle b) {
		for (Cosmetic c : b.cosmetics()) if (!owned(c)) return false;
		return true;
	}

	private boolean owned(Object o) {
		return o instanceof Bundle b ? owned(b) : owned((Cosmetic) o);
	}

	private int price(Object o) {
		return o instanceof Bundle b ? b.price(id -> owned(Cosmetics.get(id))) : Cosmetics.priceOf((Cosmetic) o);
	}

	private boolean equipped(Cosmetic c) {
		if (c.slot == Slot.EMOTE) return false;
		return c.id.equals(Config.get().equipped.get(c.slot.name()));
	}

	private boolean equipped(Object o) {
		if (o instanceof Bundle b) {
			for (Cosmetic c : b.cosmetics()) if (!equipped(c)) return false;
			return true;
		}
		return equipped((Cosmetic) o);
	}

	static int rarity(int price) {
		if (price <= 0) return 0;
		if (price <= 350) return 1;
		if (price <= 650) return 2;
		if (price <= 1000) return 3;
		if (price <= 1500) return 4;
		return 5;
	}

	private int rarityOf(Object o) {
		if (o instanceof Bundle) return 5;
		return rarity(Cosmetics.priceOf((Cosmetic) o));
	}

	private String nameOf(Object o) {
		return o instanceof Bundle b ? b.name : ((Cosmetic) o).name;
	}

	private String themeOf(Object o) {
		return o instanceof Bundle b ? b.theme : Cosmetics.themeOf((Cosmetic) o);
	}

	private List<Object> items() {
		List<Object> out = new ArrayList<>();
		if (CAT_SLOT[cat] == null) {
			for (Bundle b : Cosmetics.BUNDLES) if (passes(b)) out.add(b);
		} else {
			for (Cosmetic c : Cosmetics.in(CAT_SLOT[cat])) if (passes(c)) out.add(c);
		}
		return out;
	}

	private boolean passes(Object o) {
		if (filter == 0) return true;
		boolean ow = owned(o);
		return filter == 1 ? ow : !ow;
	}

	// ---------------------------------------------------------------- Aktionen
	private static void equipAll(Object o) {
		Config cfg = Config.get();
		if (o instanceof Bundle b) {
			for (Cosmetic c : b.cosmetics()) cfg.equipped.put(c.slot.name(), c.id);
		} else if (o instanceof Cosmetic c && c.slot != Slot.EMOTE) {
			cfg.equipped.put(c.slot.name(), c.id);
		}
	}

	/** Anprobe: legt das Item (oder alle Teile eines Bundles) vorübergehend an. */
	private void select(Object o) {
		selected = o;
		if (o instanceof Cosmetic c && c.slot == Slot.EMOTE) {
			Dances.Dance d = Dances.get(c.id);
			if (d != null) {
				EmotePlayer.play(d, false);
				dancePreview = true;
			}
		}
		equipAll(o);
		rebuildWidgets();
	}

	private void action() {
		Object o = selected;
		if (o == null) return;
		Config cfg = Config.get();
		if (!owned(o)) {
			int p = price(o);
			if (!vip() && cfg.points < p) return;
			if (!vip()) cfg.points -= p;
			if (o instanceof Bundle b) {
				for (Cosmetic c : b.cosmetics()) cfg.own(c.id);
			} else {
				cfg.own(((Cosmetic) o).id);
			}
			equipAll(o);
		} else if (o instanceof Cosmetic c && c.slot == Slot.EMOTE) {
			Dances.Dance d = Dances.get(c.id);
			restoreTrials();
			dancePreview = false;
			minecraft.gui.setScreen(null);
			if (d != null) EmotePlayer.play(d, true);
			return;
		} else if (equipped(o)) {
			if (o instanceof Bundle b) {
				for (Cosmetic c : b.cosmetics()) cfg.equipped.remove(c.slot.name());
			} else {
				cfg.equipped.remove(((Cosmetic) o).slot.name());
			}
		} else {
			equipAll(o);
		}
		before.clear();
		before.putAll(cfg.equipped);
		Config.save();
		rebuildWidgets();
	}

	/** Beim Schließen: nicht gekaufte Anproben entfernen und vorher getragene Items zurücklegen. */
	private void restoreTrials() {
		if (dancePreview) {
			dancePreview = false;
			EmotePlayer.stop();
		}
		Config cfg = Config.get();
		for (Slot s : Slot.WEARABLE) {
			String id = cfg.equipped.get(s.name());
			Cosmetic c = id == null ? null : Cosmetics.get(id);
			if (c != null && !owned(c)) {
				String old = before.get(s.name());
				if (old != null && owned(Cosmetics.get(old))) cfg.equipped.put(s.name(), old);
				else cfg.equipped.remove(s.name());
			}
		}
		Config.save();
	}

	// ---------------------------------------------------------------- Aufbau
	private void hit(int x, int y, int w, int h, Runnable r) {
		if (w <= 0 || h <= 0) return;
		Button b = Button.builder(Component.empty(), btn -> r.run()).bounds(x, y, w, h).build();
		b.setAlpha(0f);
		addRenderableWidget(b);
	}

	@Override
	protected void init() {
		try {
			layout();
			build();
		} catch (Throwable e) {
			System.err.println("[LevoraCosmetics] Store-Fehler: " + e);
			e.printStackTrace();
		}
	}

	private void layout() {
		m = width < 420 ? 4 : 10;
		sideX = m + 6;
		sideW = Math.max(74, Math.min(100, width / 7));
		rightW = Math.max(120, Math.min(190, (int) (width * 0.27f)));
		rightX = width - m - 6 - rightW;
		gridX0 = sideX + sideW + 10;
		gridX1 = rightX - 10;
		gridY0 = m + 32;
		gridY1 = height - m - 8;
		boolean bundles = CAT_SLOT[cat] == null;
		int avail = gridX1 - gridX0;
		cardW = bundles ? Math.min(170, Math.max(100, (avail - 6) / 2)) : 80;
		thumbH = (cardW - 8) * Thumbs.TH / Thumbs.TW;
		cardH = thumbH + 30;
		cols = Math.max(1, (avail + 6) / (cardW + 6));
		int rows = (items().size() + cols - 1) / cols;
		int maxScroll = Math.max(0, rows * (cardH + 6) - 6 - (gridY1 - gridY0));
		scroll = Math.max(0, Math.min(scroll, maxScroll));
		actionW = rightW - 16;
		actionX = rightX + 8;
		actionY = gridY1 - 24;
	}

	private void build() {
		cards.clear();
		for (int i = 0; i < CATS.length; i++) {
			final int idx = i;
			hit(sideX, gridY0 + i * 24, sideW, 20, () -> {
				cat = idx;
				lastCat = idx;
				scroll = 0;
				rebuildWidgets();
			});
		}
		hit(sideX, gridY1 - 20, sideW, 20, () -> {
			filter = (filter + 1) % FILTER.length;
			scroll = 0;
			rebuildWidgets();
		});
		hit(width - m - 46, m + 5, 20, 18, () -> minecraft.gui.setScreen(new SettingsScreen(this)));
		hit(width - m - 24, m + 5, 18, 18, this::onClose);
		hit(rightX + rightW - 16, gridY0, 14, 12, () -> spin = !spin);

		List<Object> list = items();
		int used = cols * (cardW + 6) - 6;
		int x0 = gridX0 + Math.max(0, (gridX1 - gridX0 - used) / 2);
		for (int i = 0; i < list.size(); i++) {
			Object o = list.get(i);
			int x = x0 + (i % cols) * (cardW + 6);
			int y = gridY0 + (i / cols) * (cardH + 6) - scroll;
			cards.add(new Object[]{o, x, y});
			if (o instanceof Cosmetic c) Thumbs.prefetch(c);
			int top = Math.max(y, gridY0), bot = Math.min(y + cardH, gridY1);
			if (bot > top) hit(x, top, cardW, bot - top, () -> select(o));
		}
		if (selected != null) hit(actionX, actionY, actionW, 20, this::action);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		if (sy != 0) {
			if (mx >= rightX) {
				yaw += sy > 0 ? 20f : -20f;
				spin = false;
			} else {
				scroll -= (int) Math.signum(sy) * Math.max(20, (cardH + 6) / 2);
				rebuildWidgets();
			}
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

	private void center(GuiGraphicsExtractor g, String s, int cx, int y, int col) {
		g.text(font, s, cx - font.width(s) / 2, y, col, true);
	}

	private static boolean inside(int mx, int my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private String cut(String s, int maxW) {
		if (font.width(s) <= maxW) return s;
		while (s.length() > 1 && font.width(s + "..") > maxW) s = s.substring(0, s.length() - 1);
		return s + "..";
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
		float t = (System.currentTimeMillis() % 3_600_000L) / 1000f;
		rect(g, m, m, width - 2 * m, height - 2 * m, BG);
		frame(g, m, m, width - 2 * m, height - 2 * m, LINE);

		// ---- Kopfzeile
		rect(g, m + 1, m + 1, width - 2 * m - 2, 26, PANEL);
		rect(g, m + 1, m + 27, width - 2 * m - 2, 1, LINE);
		text(g, "✦ LEVORA STORE", m + 10, m + 10, TXT);
		String bal = vip() ? "∞ ✦ VIP" : cfg.points + " ✦";
		int bw = font.width(bal);
		int bx = width - m - 58 - bw;
		rect(g, bx - 7, m + 5, bw + 14, 18, 0xFF221E10);
		frame(g, bx - 7, m + 5, bw + 14, 18, 0xFF6A5A20);
		text(g, bal, bx, m + 10, GOLD);
		String hint = "+" + Points.AWARD + " ✦ alle " + (Points.TICKS_PER_AWARD / 20) + " s im Spiel";
		if (bx - 16 - font.width(hint) > m + 110) text(g, hint, bx - 16 - font.width(hint), m + 10, 0xFF6A6A84);
		smallButton(g, width - m - 46, m + 5, 20, 18, "⚙", mx, my);
		smallButton(g, width - m - 24, m + 5, 18, 18, "✕", mx, my);

		// ---- Kategorien
		for (int i = 0; i < CATS.length; i++) {
			int y = gridY0 + i * 24;
			boolean on = i == cat, hov = inside(mx, my, sideX, y, sideW, 20);
			rect(g, sideX, y, sideW, 20, on ? 0xFF2A2440 : hov ? CARD_HI : CARD);
			if (on) rect(g, sideX, y, 2, 20, ACCENT);
			text(g, CATS[i], sideX + 8, y + 6, on ? TXT : DIM);
			int n = CAT_SLOT[i] == null ? Cosmetics.BUNDLES.size() : Cosmetics.in(CAT_SLOT[i]).size();
			String cnt = String.valueOf(n);
			text(g, cnt, sideX + sideW - 6 - font.width(cnt), y + 6, 0xFF5A5A74);
		}
		smallButton(g, sideX, gridY1 - 20, sideW, 20, "Zeige: " + FILTER[filter], mx, my);

		// ---- Karten
		rect(g, gridX0 - 5, gridY0 - 4, gridX1 - gridX0 + 10, gridY1 - gridY0 + 8, 0xFF0F0F17);
		g.enableScissor(gridX0 - 4, gridY0, gridX1 + 4, gridY1);
		for (Object[] cd : cards) {
			int x = (Integer) cd[1], y = (Integer) cd[2];
			if (y + cardH < gridY0 || y > gridY1) continue;
			boolean hov = inside(mx, my, x, y, cardW, cardH) && my >= gridY0 && my < gridY1;
			card(g, cd[0], x, y, hov, t);
		}
		g.disableScissor();
		if (cards.isEmpty()) center(g, filter == 1 ? "Noch nichts gekauft" : "Alles gekauft!", (gridX0 + gridX1) / 2, gridY0 + 30, DIM);
		// Scrollbalken
		int rows = (cards.size() + cols - 1) / cols;
		int total = rows * (cardH + 6) - 6, view = gridY1 - gridY0;
		if (total > view) {
			int bh = Math.max(16, view * view / total);
			int by = gridY0 + (view - bh) * scroll / Math.max(1, total - view);
			rect(g, gridX1 + 3, gridY0, 2, view, 0xFF1E1E2C);
			rect(g, gridX1 + 3, by, 2, bh, 0xFF5A5A7A);
		}

		rightPanel(g, mx, my, t);
	}

	private void smallButton(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, int mx, int my) {
		boolean hov = inside(mx, my, x, y, w, h);
		rect(g, x, y, w, h, hov ? CARD_HI : CARD);
		frame(g, x, y, w, h, LINE);
		center(g, label, x + w / 2, y + (h - 8) / 2, hov ? TXT : DIM);
	}

	private void card(GuiGraphicsExtractor g, Object o, int x, int y, boolean hov, float t) {
		boolean sel = o == selected;
		int rc = RARITY_COL[rarityOf(o)];
		rect(g, x, y, cardW, cardH, hov || sel ? CARD_HI : CARD);
		g.fillGradient(x + 1, y + thumbH - 22, x + cardW - 1, y + thumbH + 4, rc & 0x00FFFFFF, (rc & 0x00FFFFFF) | 0x48000000);
		int tw = cardW - 8;
		boolean drawn = o instanceof Bundle b ? Thumbs.bundle(g, b, x + 4, y + 4, tw, thumbH)
				: Thumbs.cosmetic(g, (Cosmetic) o, x + 4, y + 4, tw, thumbH);
		if (!drawn) center(g, ".".repeat(1 + (int) (t * 3) % 3), x + cardW / 2, y + 4 + thumbH / 2 - 4, DIM);
		frame(g, x, y, cardW, cardH, sel ? rc : hov ? (rc & 0x00FFFFFF) | 0xA0000000 : LINE);
		if (sel) frame(g, x + 1, y + 1, cardW - 2, cardH - 2, (rc & 0x00FFFFFF) | 0x60000000);

		text(g, cut(nameOf(o), cardW - 8), x + 4, y + thumbH + 7, TXT);
		boolean own = owned(o), on = equipped(o);
		if (!own && (o instanceof Cosmetic c ? Cosmetics.isNew(c.id) : Cosmetics.isNew(((Bundle) o).id))) {
			String nt = "NEU";
			rect(g, x + 6, y + 6, font.width(nt) + 6, 11, 0xFF2BD66A);
			text(g, nt, x + 9, y + 8, 0xFF0A1A10);
		}
		String st;
		int sc;
		if (own && on) {
			st = "✔ Angelegt";
			sc = GREEN;
		} else if (own) {
			st = o instanceof Cosmetic c && Cosmetics.priceOf(c) == 0 ? "Gratis" : "Gekauft";
			if (o instanceof Cosmetic c && c.slot == Slot.EMOTE && Cosmetics.priceOf(c) > 0) st = "Freigeschaltet";
			sc = 0xFF8AD0A0;
		} else {
			st = price(o) + " ✦";
			sc = GOLD;
		}
		text(g, st, x + 4, y + thumbH + 18, sc);
		if (o instanceof Bundle b && !own && b.fullPrice() > 0) {
			String full = String.valueOf(b.fullPrice());
			int fx = x + 4 + font.width(st) + 6;
			text(g, full, fx, y + thumbH + 18, 0xFF6A6A84);
			rect(g, fx - 1, y + thumbH + 21, font.width(full) + 2, 1, 0xFF9A9AB4);
			String tag = "-30%";
			rect(g, x + cardW - font.width(tag) - 10, y + 6, font.width(tag) + 6, 11, 0xFFE53950);
			text(g, tag, x + cardW - font.width(tag) - 7, y + 8, TXT);
		}
	}

	private void rightPanel(GuiGraphicsExtractor g, int mx, int my, float t) {
		int x = rightX, w = rightW;
		rect(g, x, gridY0 - 4, w, gridY1 - gridY0 + 8, PANEL);
		frame(g, x, gridY0 - 4, w, gridY1 - gridY0 + 8, LINE);
		int infoH = selected instanceof Bundle ? 100 : 50;
		int pvTop = gridY0, pvBot = actionY - 16 - infoH;
		if (selected != null) {
			int rc = RARITY_COL[rarityOf(selected)];
			g.fillGradient(x + 1, pvBot - 40, x + w - 1, pvBot, rc & 0x00FFFFFF, (rc & 0x00FFFFFF) | 0x40000000);
		}
		preview(g, x + 4, pvTop, x + w - 4, pvBot, t);
		text(g, "⟲", x + w - 13, pvTop + 2, spin ? DIM : 0xFF4A4A64);

		int y = pvBot + 6;
		if (selected == null) {
			center(g, "Klicke ein Item an,", x + w / 2, y + 6, DIM);
			center(g, "um es anzuprobieren", x + w / 2, y + 18, DIM);
			return;
		}
		Object o = selected;
		int rc = RARITY_COL[rarityOf(o)];
		text(g, cut(nameOf(o), w - 16), x + 8, y, TXT);
		y += 11;
		String kind = o instanceof Bundle ? "Bundle" : ((Cosmetic) o).slot.label;
		text(g, cut(themeOf(o) + " · " + kind, w - 16), x + 8, y, DIM);
		y += 11;
		text(g, o instanceof Bundle bb ? bb.items.size() + " Teile · " + (bb.fullPrice() == 0 ? "Gratis" : "30 % Rabatt")
				: RARITY[rarityOf(o)], x + 8, y, rc);
		y += 13;
		if (o instanceof Bundle b) {
			for (Cosmetic c : b.cosmetics()) {
				boolean ow = owned(c);
				text(g, (ow ? "✔ " : "· ") + cut(c.name, w - 30), x + 10, y, ow ? 0xFF8AD0A0 : 0xFFC8C8DA);
				y += 10;
			}
		}
		boolean own = owned(o), on = equipped(o);
		int p = price(o);
		boolean can = vip() || Config.get().points >= p;
		String label;
		int col, fg = TXT;
		if (!own) {
			label = can ? "Kaufen · " + p + " ✦" : "Zu wenig ✦ (" + p + ")";
			col = can ? 0xFF2F7A44 : 0xFF4A2A30;
			if (!can) fg = 0xFFFF9AA8;
		} else if (o instanceof Cosmetic c && c.slot == Slot.EMOTE) {
			label = "▶ Abspielen";
			col = 0xFF3A5AA8;
		} else if (on) {
			label = "Ablegen";
			col = 0xFF3A3A52;
		} else {
			label = "Anlegen";
			col = 0xFF3A5AA8;
		}
		boolean hov = inside(mx, my, actionX, actionY, actionW, 20);
		rect(g, actionX, actionY, actionW, 20, col);
		if (hov) rect(g, actionX, actionY, actionW, 20, 0x30FFFFFF);
		frame(g, actionX, actionY, actionW, 20, 0x40FFFFFF);
		center(g, cut(label, actionW - 6), actionX + actionW / 2, actionY + 6, fg);
		if (o instanceof Cosmetic c && c.slot == Slot.EMOTE)
			center(g, cut(own ? "Emote-Rad: Taste B" : "Vorschau läuft", w - 8), x + w / 2, actionY - 11, 0xFF6A6A84);
		else if (!own) center(g, cut("Anprobe (nur Vorschau)", w - 8), x + w / 2, actionY - 11, 0xFF6A6A84);
	}

	/** Drehbare Live-Vorschau des eigenen Spielers (mit angelegten Cosmetics). */
	private void preview(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, float t) {
		if (minecraft == null || minecraft.player == null || y2 - y1 < 40) return;
		Preview.yaw = yaw + (spin ? (t * 35f) % 360f : 0f);
		Preview.active = true;
		try {
			int size = Math.max(20, Math.min((y2 - y1) * 10 / 30, (x2 - x1) * 10 / 28));
			int cx = (x1 + x2) / 2;
			InventoryScreen.extractEntityInInventoryFollowsMouse(g, x1, y1, x2, y2, size, 0.0625f,
					cx, (y1 + y2) / 2, minecraft.player);
		} finally {
			Preview.active = false;
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		restoreTrials();
		minecraft.gui.setScreen(parent);
	}
}
