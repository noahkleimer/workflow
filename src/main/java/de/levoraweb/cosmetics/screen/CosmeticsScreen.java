package de.levoraweb.cosmetics.screen;

import de.levoraweb.cosmetics.Config;
import de.levoraweb.cosmetics.Points;
import de.levoraweb.cosmetics.Preview;
import de.levoraweb.cosmetics.cosmetic.Cosmetic;
import de.levoraweb.cosmetics.cosmetic.Cosmetics;
import de.levoraweb.cosmetics.cosmetic.Slot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Levora Store: links drehbare Spieler-Vorschau, rechts Reiter, Packs (Kollektionen mit Paketpreis)
 * und Kartenraster mit Vorschaubildern.
 */
public class CosmeticsScreen extends Screen {
	private static final int BG = 0xF00B0B13, PANEL = 0xFF151520, LINE = 0xFF34344A, TXT = 0xFFFFFFFF, DIM = 0xFF9A9AB0,
			GOLD = 0xFFFFD84A, GREEN = 0xFF6EE07A, HOVER = 0x30FFFFFF;
	private static final String[] STATUS = {"ALLE", "GEKAUFT", "OFFEN"};
	private static final String[] TABS = {"ALLE", "HÜTE", "BRILLEN", "KETTEN", "AUREN", "CAPES", "FLÜGEL", "SCHUHE", "BEGLEITER", "SKIN"};

	private final Screen parent;
	private int tabIdx = 0;
	private int status = 0;
	private int pack = 0;               // 0 = alle
	private int page = 0;
	private boolean auto = true;
	private float manualYaw = 0f;
	private Cosmetic selected;

	private List<String> packs = new ArrayList<>();
	private int m = 14, lw = 200, rx0, gy0, gy1, gx1, cols = 2, cardW = 150, cardH = 62, perPage = 6;
	private final List<Object[]> cards = new ArrayList<>();
	private final List<Object[]> chips = new ArrayList<>();   // {label, x, y, w, idx}
	private final List<Object[]> tabs = new ArrayList<>();
	private int packBarY = 0;

	public CosmeticsScreen(Screen parent) {
		super(Component.literal("Levora Store"));
		this.parent = parent;
	}

	// ---------------------------------------------------------------- Daten
	static String collectionOf(Cosmetic c) {
		if (c.id.contains("curse")) return "Fluch";
		int i = c.name.indexOf(':');
		if (i > 0) return c.name.substring(0, i);
		return "Sakura";
	}

	private static int accent(String coll) {
		switch (coll) {
			case "Winter": return 0xFF7EC8F0;
			case "Piraten": return 0xFFE5B040;
			case "Ninja": return 0xFF9A5BFF;
			case "Samurai": return 0xFFE5484D;
			case "Drache": return 0xFFFF7A1A;
			case "Stern": return 0xFFFF7FC0;
			case "Cyber": return 0xFF39E6FF;
			case "Fluch": return 0xFF4F8CFF;
			case "Dämonenjäger": return 0xFFE53935;
			case "Abenteurer": return 0xFF7CC66B;
			case "Hunter x Hunter": return 0xFF5BD16A;
			case "Jujutsu Kaisen": return 0xFF7A5BFF;
			case "One Piece": return 0xFFFFB02E;
			default: return 0xFFF48FB1;
		}
	}

	private boolean vip() {
		return minecraft != null && minecraft.getUser() != null && "NoahKLM".equalsIgnoreCase(minecraft.getUser().getName());
	}

	private boolean owned(Cosmetic c) {
		return vip() || Cosmetics.priceOf(c) == 0 || Config.get().isOwned(c.id);
	}

	private void purgeTrials() {
		Config cfg = Config.get();
		cfg.equipped.values().removeIf(id -> {
			Cosmetic c = Cosmetics.get(id);
			return c != null && !owned(c);
		});
		Config.save();
	}

	private Slot tabSlot() {
		switch (tabIdx) {
			case 1: return Slot.HAT;
			case 2: return Slot.FACE;
			case 3: return Slot.CHAIN;
			case 4: return Slot.AURA;
			case 5: return Slot.BACK;
			case 6: return Slot.WINGS;
			case 7: return Slot.SHOES;
			case 8: return Slot.PET;
			default: return null;
		}
	}

	private List<Cosmetic> visible() {
		List<Cosmetic> out = new ArrayList<>();
		String pk = pack == 0 ? null : packs.get(pack);
		Slot sl = tabSlot();
		for (Cosmetic c : Cosmetics.ALL) {
			if (sl != null && c.slot != sl) continue;
			if (pk != null && !collectionOf(c).equals(pk)) continue;
			boolean o = owned(c);
			if (status == 1 && !o) continue;
			if (status == 2 && o) continue;
			out.add(c);
		}
		return out;
	}

	private List<Cosmetic> packUnowned() {
		List<Cosmetic> out = new ArrayList<>();
		if (pack == 0) return out;
		for (Cosmetic c : Cosmetics.ALL)
			if (collectionOf(c).equals(packs.get(pack)) && !owned(c)) out.add(c);
		return out;
	}

	private int packPrice() {
		int sum = 0;
		for (Cosmetic c : packUnowned()) sum += Cosmetics.priceOf(c);
		return Math.round(sum * 0.75f);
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
		chips.clear();
		tabs.clear();
		Set<String> set = new LinkedHashSet<>();
		for (Cosmetic c : Cosmetics.ALL) set.add(collectionOf(c));
		packs = new ArrayList<>();
		packs.add("ALLE PACKS");
		packs.addAll(set);
		if (pack >= packs.size()) pack = 0;

		lw = Math.max(170, Math.min(220, width / 3));
		rx0 = m + lw + 10;
		gx1 = width - m - 8;
		int y = m + 8;
		// Reiter (Zeilenumbruch)
		int x = rx0 + 8;
		for (int i = 0; i < TABS.length; i++) {
			int w = font.width(TABS[i]) + 14;
			if (x + w > gx1) {
				x = rx0 + 8;
				y += 22;
			}
			final int idx = i;
			tabs.add(new Object[]{TABS[i], x, y, w, i});
			hit(x, y, w, 18, () -> {
				if (idx == 9) {
					minecraft.gui.setScreen(new SkinScreen(this));
					return;
				}
				tabIdx = idx;
				page = 0;
				selected = null;
				rebuildWidgets();
			});
			x += w + 4;
		}
		y += 28;
		// Packs (Chips)
		x = rx0 + 8;
		for (int i = 0; i < packs.size(); i++) {
			int w = font.width(packs.get(i)) + 12;
			if (x + w > gx1) {
				x = rx0 + 8;
				y += 20;
			}
			final int idx = i;
			chips.add(new Object[]{packs.get(i), x, y, w, i});
			hit(x, y, w, 16, () -> {
				pack = idx;
				page = 0;
				rebuildWidgets();
			});
			x += w + 4;
		}
		y += 24;
		packBarY = y;
		// Packleiste (Paket kaufen + Statusfilter)
		hit(gx1 - 70, y, 70, 18, () -> {
			status = (status + 1) % 3;
			page = 0;
			rebuildWidgets();
		});
		if (pack != 0 && !packUnowned().isEmpty()) {
			int price = packPrice();
			hit(gx1 - 70 - 150, y, 146, 18, () -> {
				Config cfg = Config.get();
				if (cfg.points >= price) {
					cfg.points -= price;
					for (Cosmetic c : packUnowned()) cfg.own(c.id);
					Config.save();
					rebuildWidgets();
				}
			});
		}
		y += 26;
		gy0 = y;
		gy1 = height - m - 6;

		cardW = Math.max(120, Math.min(190, (gx1 - rx0 - 8) / 2 - 6));
		cols = Math.max(1, (gx1 - rx0 - 8 + 6) / (cardW + 6));
		cardH = 62;
		int rows = Math.max(1, (gy1 - gy0 - 18) / (cardH + 6));
		perPage = cols * rows;

		{
			List<Cosmetic> list = visible();
			int pages = Math.max(1, (list.size() + perPage - 1) / perPage);
			page = Math.min(page, pages - 1);
			for (int k = 0; k < perPage && page * perPage + k < list.size(); k++) {
				Cosmetic c = list.get(page * perPage + k);
				int cx = rx0 + 8 + (k % cols) * (cardW + 6), cy = gy0 + (k / cols) * (cardH + 6);
				cards.add(new Object[]{c, cx, cy});
				hit(cx, cy, cardW, cardH, () -> {
					selected = c;
					Config.get().equipped.put(c.slot.name(), c.id); // Anprobe
					Config.save();
					rebuildWidgets();
				});
			}
			pager(pages);
		}

		// Linke Spalte: Drehen + Aktion
		int ly = height - m - 30;
		if (selected != null) {
			Cosmetic c = selected;
			hit(m + 8, ly, lw - 16, 22, () -> {
				Config cfg = Config.get();
				boolean on = c.id.equals(cfg.equipped.get(c.slot.name()));
				int price = Cosmetics.priceOf(c);
				if (owned(c)) {
					if (on) cfg.equipped.remove(c.slot.name());
					else cfg.equipped.put(c.slot.name(), c.id);
				} else if (cfg.points >= price) {
					cfg.points -= price;
					cfg.own(c.id);
					cfg.equipped.put(c.slot.name(), c.id);
				}
				Config.save();
				rebuildWidgets();
			});
		}
		hit(m + 8, ly - 26, (lw - 24) / 2, 20, () -> {
			Config.get().equipped.clear();
			Config.save();
			selected = null;
			rebuildWidgets();
		});
		hit(m + 16 + (lw - 24) / 2, ly - 26, (lw - 24) / 2, 20, this::onClose);
		int ry = height - m - 112 - 22;
		hit(m + 8, ry, 30, 18, () -> manualYaw -= 30f);
		hit(m + 42, ry, lw - 84, 18, () -> auto = !auto);
		hit(m + lw - 38, ry, 30, 18, () -> manualYaw += 30f);
	}

	private void pager(int pages) {
		int by = gy1 - 14;
		if (page > 0) hit(rx0 + 8, by, 30, 14, () -> {
			page--;
			rebuildWidgets();
		});
		if (page < pages - 1) hit(rx0 + 48, by, 30, 14, () -> {
			page++;
			rebuildWidgets();
		});
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		if (sy != 0) {
			if (mx < rx0) {
				manualYaw += sy > 0 ? 20f : -20f;
			} else {
				page = Math.max(0, page + (sy > 0 ? -1 : 1));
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

	private boolean inside(int mx, int my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private String cut(String s, int maxW) {
		if (font.width(s) <= maxW) return s;
		while (s.length() > 1 && font.width(s + ".") > maxW) s = s.substring(0, s.length() - 1);
		return s + ".";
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
		rect(g, rx0 - 5, m + 4, 1, height - 2 * m - 8, LINE);

		// ---- Linke Spalte
		text(g, "LEVORA STORE", m + 10, m + 8, TXT);
		String bal = vip() ? "∞ Punkte (VIP)" : cfg.points + " Punkte";
		text(g, bal, m + 10, m + 21, GOLD);
		text(g, "+" + Points.AWARD + " alle " + (Points.TICKS_PER_AWARD / 20) + " s im Spiel", m + 10, m + 32, DIM);
		int pyTop = m + 46, pyBot = height - m - 112 - 28;
		rect(g, m + 8, pyTop, lw - 16, pyBot - pyTop, 0xFF0F0F18);
		frame(g, m + 8, pyTop, lw - 16, pyBot - pyTop, LINE);
		preview(g, m + 10, pyTop + 2, m + lw - 10, pyBot - 2, t);
		int ry = pyBot + 4;
		rect(g, m + 8, ry, 30, 18, 0xFF22222E);
		frame(g, m + 8, ry, 30, 18, LINE);
		text(g, "<", m + 20, ry + 5, TXT);
		rect(g, m + 42, ry, lw - 84, 18, auto ? 0xFF2D4A6A : 0xFF22222E);
		frame(g, m + 42, ry, lw - 84, 18, LINE);
		String ar = auto ? "DREHT SICH" : "DREHEN";
		text(g, ar, m + 42 + (lw - 84) / 2 - font.width(ar) / 2, ry + 5, TXT);
		rect(g, m + lw - 38, ry, 30, 18, 0xFF22222E);
		frame(g, m + lw - 38, ry, 30, 18, LINE);
		text(g, ">", m + lw - 26, ry + 5, TXT);
		int iy = ry + 24;
		if (selected != null) {
			Cosmetic c = selected;
			text(g, cut(c.name, lw - 20), m + 10, iy, TXT);
			text(g, cut(c.slot.label + " · " + collectionOf(c), lw - 20), m + 10, iy + 11, DIM);
			int price = Cosmetics.priceOf(c);
			boolean own = owned(c);
			boolean on = c.id.equals(cfg.equipped.get(c.slot.name()));
			if (own) text(g, price == 0 ? "Gratis" : "Gehört dir", m + 10, iy + 22, GREEN);
			else text(g, price + " Punkte" + (cfg.points < price ? "  (fehlen " + (price - cfg.points) + ")" : ""), m + 10, iy + 22, GOLD);
			int ay = height - m - 30;
			boolean can = own || cfg.points >= price;
			String label = own ? (on ? "ABLEGEN" : "AUSRÜSTEN") : (can ? "KAUFEN (" + price + ")" : "ZU WENIG PUNKTE");
			rect(g, m + 8, ay, lw - 16, 22, can ? 0xFF2D5A3A : 0xFF3A2A2A);
			frame(g, m + 8, ay, lw - 16, 22, can ? GREEN : LINE);
			text(g, label, m + lw / 2 - font.width(label) / 2, ay + 7, TXT);
			if (inside(mx, my, m + 8, ay, lw - 16, 22)) rect(g, m + 8, ay, lw - 16, 22, HOVER);
		} else {
			text(g, "Klick auf ein Cosmetic", m + 10, iy, DIM);
			text(g, "= Anprobe. Ungekauftes wird", m + 10, iy + 11, DIM);
			text(g, "beim Schließen abgelegt.", m + 10, iy + 22, DIM);
		}
		int by = height - m - 56;
		int hw = (lw - 24) / 2;
		rect(g, m + 8, by, hw, 20, 0xFF22222E);
		frame(g, m + 8, by, hw, 20, LINE);
		text(g, "ABLEGEN", m + 8 + hw / 2 - font.width("ABLEGEN") / 2, by + 6, TXT);
		rect(g, m + 16 + hw, by, hw, 20, 0xFF22222E);
		frame(g, m + 16 + hw, by, hw, 20, LINE);
		text(g, "FERTIG", m + 16 + hw + hw / 2 - font.width("FERTIG") / 2, by + 6, TXT);

		// ---- Reiter
		for (Object[] tb : tabs) {
			String lb = (String) tb[0];
			int x = (Integer) tb[1], y = (Integer) tb[2], w = (Integer) tb[3], idx = (Integer) tb[4];
			boolean sel = idx == tabIdx;
			rect(g, x, y, w, 18, sel ? 0xFF2D3A5A : 0xFF1C1C28);
			frame(g, x, y, w, 18, sel ? 0xFF6F8CFF : LINE);
			text(g, lb, x + 7, y + 5, sel ? TXT : DIM);
			if (inside(mx, my, x, y, w, 18)) rect(g, x, y, w, 18, HOVER);
		}
		// ---- Packs
		if (!chips.isEmpty()) {
			int cyl = (Integer) chips.get(0)[2];
			text(g, "PACKS", rx0 + 8, cyl - 11 >= m + 4 ? cyl - 11 : cyl, DIM);
		}
		for (Object[] ch : chips) {
			String lb = (String) ch[0];
			int x = (Integer) ch[1], y = (Integer) ch[2], w = (Integer) ch[3], idx = (Integer) ch[4];
			int ac = idx == 0 ? 0xFF8A8AA0 : accent(lb);
			boolean sel = idx == pack;
			rect(g, x, y, w, 16, sel ? (0x55000000 | (ac & 0xFFFFFF)) : 0xFF1C1C28);
			frame(g, x, y, w, 16, sel ? ac : LINE);
			rect(g, x, y, 3, 16, ac);
			text(g, lb, x + 8, y + 4, sel ? TXT : DIM);
			if (inside(mx, my, x, y, w, 16)) rect(g, x, y, w, 16, HOVER);
		}
		// Packleiste
		int pb = packBarY;
		String stat = STATUS[status];
		rect(g, gx1 - 70, pb, 70, 18, 0xFF22222E);
		frame(g, gx1 - 70, pb, 70, 18, LINE);
		text(g, stat, gx1 - 35 - font.width(stat) / 2, pb + 5, TXT);
		if (pack != 0) {
			String pk = packs.get(pack);
			int n = 0;
			for (Cosmetic c : Cosmetics.ALL) if (collectionOf(c).equals(pk)) n++;
			text(g, pk + "-Pack · " + n + " Items", rx0 + 8, pb + 5, accent(pk));
			if (!packUnowned().isEmpty()) {
				int price = packPrice();
				boolean can = cfg.points >= price;
				String lb = "PACK KAUFEN (" + price + ", -25%)";
				rect(g, gx1 - 70 - 150, pb, 146, 18, can ? 0xFF2D5A3A : 0xFF3A2A2A);
				frame(g, gx1 - 70 - 150, pb, 146, 18, can ? GREEN : LINE);
				text(g, lb, gx1 - 70 - 150 + 73 - font.width(lb) / 2, pb + 5, TXT);
				if (inside(mx, my, gx1 - 70 - 150, pb, 146, 18)) rect(g, gx1 - 70 - 150, pb, 146, 18, HOVER);
			} else if (vip()) {
				text(g, "VIP: alles frei", gx1 - 70 - 100, pb + 5, GREEN);
			} else {
				text(g, "Pack komplett ✔", gx1 - 70 - 100, pb + 5, GREEN);
			}
		} else {
			text(g, "Alle Cosmetics", rx0 + 8, pb + 5, DIM);
		}

		// ---- Karten
		for (Object[] cd : cards) {
			int x = (Integer) cd[1], y = (Integer) cd[2];
			rect(g, x, y, cardW, cardH, PANEL);
			Cosmetic c = (Cosmetic) cd[0];
			String coll = collectionOf(c);
			int ac = accent(coll);
			boolean on = c.id.equals(cfg.equipped.get(c.slot.name()));
			boolean own = owned(c);
			// Vorschaubild links
			int tw = c.slot == Slot.WINGS ? 66 : 36, th = c.slot == Slot.WINGS ? 44 : 56;
			int tx = x + 4, ty = y + (cardH - th) / 2;
			rect(g, tx - 1, ty - 1, tw + 2, th + 2, 0xFF0A0A10);
			if (!Thumbs.draw(g, c, tx, ty, tw, th, t)) {
				for (int i = 0; i < th; i += 2)
					rect(g, tx, ty + i, tw, 2, ((0x80 - (int) (0x60 * (i / (float) th))) << 24) | (ac & 0xFFFFFF));
				String sl = c.slot.label;
				text(g, sl.length() > 5 ? sl.substring(0, 5) : sl, tx + 2, ty + th / 2 - 4, TXT);
			}
			int xt = tx + tw + 8, wt = cardW - (xt - x) - 6;
			text(g, cut(c.name.contains(":") ? c.name.substring(c.name.indexOf(':') + 2) : c.name, wt), xt, y + 7, TXT);
			text(g, cut(coll, wt), xt, y + 19, ac);
			int price = Cosmetics.priceOf(c);
			String pt = on ? "✔ AN" : own ? (price == 0 ? "GRATIS" : "GEKAUFT") : String.valueOf(price);
			int pw = font.width(pt) + 10;
			rect(g, xt, y + cardH - 18, pw, 13, 0xFF1E1E28);
			frame(g, xt, y + cardH - 18, pw, 13, on || own ? GREEN : GOLD);
			text(g, pt, xt + 5, y + cardH - 15, on || own ? GREEN : GOLD);
			frame(g, x, y, cardW, cardH, c == selected ? TXT : LINE);
			if (c == selected) frame(g, x + 1, y + 1, cardW - 2, cardH - 2, ac);
			if (inside(mx, my, x, y, cardW, cardH)) rect(g, x, y, cardW, cardH, HOVER);
		}
		if (cards.isEmpty()) text(g, "Keine Treffer für diese Filter.", rx0 + 8, gy0 + 6, DIM);
		text(g, page > 0 ? "<" : " ", rx0 + 20, gy1 - 11, TXT);
		text(g, "Seite " + (page + 1), rx0 + 30, gy1 - 11, DIM);
		text(g, ">", rx0 + 62, gy1 - 11, TXT);
	}

	/** Drehbare Live-Vorschau des eigenen Spielers (mit angelegten Cosmetics). */
	private void preview(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, float t) {
		if (minecraft == null || minecraft.player == null) return;
		Preview.yaw = manualYaw + (auto ? (t * 40f) % 360f : 0f);
		Preview.active = true;
		try {
			int cx = (x1 + x2) / 2;
			InventoryScreen.extractEntityInInventoryFollowsMouse(g, x1, y1, x2, y2, Math.max(30, (y2 - y1) / 3), 0.0625f,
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
		purgeTrials();
		minecraft.gui.setScreen(parent);
	}
}
