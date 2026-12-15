package de.levoraweb.cosmetics.screen;

import de.levoraweb.cosmetics.Config;
import de.levoraweb.cosmetics.Points;
import de.levoraweb.cosmetics.Preview;
import de.levoraweb.cosmetics.cosmetic.Cosmetic;
import de.levoraweb.cosmetics.cosmetic.Cosmetics;
import de.levoraweb.cosmetics.cosmetic.Slot;
import de.levoraweb.cosmetics.emote.Emote;
import de.levoraweb.cosmetics.emote.EmotePlayer;
import de.levoraweb.cosmetics.emote.Emotes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Levora Store: links drehbare Spieler-Vorschau, rechts Reiter, Anime-Packs, Suche, Tagesangebot und
 * Kartenraster mit 3D-Vorschaubildern, Seltenheiten und "NEU"-Badges. Auch Emotes werden hier gekauft.
 */
public class CosmeticsScreen extends Screen {
	private static final int BG = 0xF00B0B13, PANEL = 0xFF151520, LINE = 0xFF34344A, TXT = 0xFFFFFFFF, DIM = 0xFF9A9AB0,
			GOLD = 0xFFFFD84A, GREEN = 0xFF6EE07A, HOVER = 0x30FFFFFF, RED = 0xFFFF4E6E;
	private static final String[] STATUS = {"ALLE", "GEKAUFT", "OFFEN"};
	private static final String[] TABS = {"ALLE", "HÜTE", "GESICHT", "KETTEN", "AUREN", "CAPES", "FLÜGEL", "SCHUHE",
			"WAFFEN", "BEGLEITER", "EMOTES", "SKIN", "⚙"};
	private static final int TAB_EMOTES = 10, TAB_SKIN = 11, TAB_SETTINGS = 12;
	private static final String[] ANIME_ORDER = {"One Piece", "Naruto", "Dragon Ball", "Jujutsu Kaisen",
			"Hunter x Hunter", "Dämonenjäger", "Sakura x Ninja"};

	private final Screen parent;
	private int tabIdx = 0;
	private int status = 0;
	private int pack = 0;               // 0 = alle
	private int page = 0;
	private boolean auto = true;
	private float manualYaw = 0f;
	/** Cosmetic oder Emote */
	private Object selected;
	private String search = "";
	private boolean searchFocused;
	private Emote playAfterClose;
	private EditBox searchBox;

	private List<String> packs = new ArrayList<>();
	private int m = 14, lw = 200, rx0, gy0, gy1, gx1, cols = 2, cardW = 150, cardH = 64, perPage = 6;
	private final List<Object[]> cards = new ArrayList<>();
	private final List<Object[]> chips = new ArrayList<>();   // {label, x, y, w, idx}
	private final List<Object[]> tabs = new ArrayList<>();
	private int barY = 0, dealX = -1, dealW = 0;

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

	private static String collectionOf(Object o) {
		return o instanceof Emote e ? Emotes.collectionOf(e) : collectionOf((Cosmetic) o);
	}

	private static String nameOf(Object o) {
		return o instanceof Emote e ? e.name : ((Cosmetic) o).name;
	}

	private static String idOf(Object o) {
		return o instanceof Emote e ? e.id : ((Cosmetic) o).id;
	}

	private static String shortName(Object o) {
		String n = nameOf(o);
		return n.contains(":") ? n.substring(n.indexOf(':') + 2) : n;
	}

	static int accent(String coll) {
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
			case "Naruto": return 0xFFF07A1E;
			case "Dragon Ball": return 0xFFFFD23F;
			case "Basis": return 0xFF8A8AA0;
			default: return 0xFFF48FB1;
		}
	}

	private boolean vip() {
		return minecraft != null && minecraft.getUser() != null && "NoahKLM".equalsIgnoreCase(minecraft.getUser().getName());
	}

	private int price(Object o) {
		return o instanceof Emote e ? e.price : Shop.price((Cosmetic) o);
	}

	private int basePrice(Object o) {
		return o instanceof Emote e ? e.price : Cosmetics.priceOf((Cosmetic) o);
	}

	private boolean owned(Object o) {
		return vip() || basePrice(o) == 0 || Config.get().isOwned(idOf(o));
	}

	private boolean isNew(Object o) {
		return o instanceof Emote || Cosmetics.isNew(idOf(o));
	}

	private boolean equipped(Object o) {
		if (o instanceof Emote e) return EmotePlayer.current() == e;
		Cosmetic c = (Cosmetic) o;
		return c.id.equals(Config.get().equipped.get(c.slot.name()));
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
		return tabIdx >= 1 && tabIdx <= 9 ? Slot.values()[tabIdx - 1] : null;
	}

	private boolean matches(Object o, String pk) {
		if (pk != null && !collectionOf(o).equals(pk)) return false;
		boolean ow = owned(o);
		if (status == 1 && !ow) return false;
		if (status == 2 && ow) return false;
		if (!search.isBlank()) {
			String q = search.toLowerCase(Locale.ROOT).trim();
			return nameOf(o).toLowerCase(Locale.ROOT).contains(q) || idOf(o).contains(q);
		}
		return true;
	}

	private List<Object> visible() {
		List<Object> out = new ArrayList<>();
		String pk = pack == 0 ? null : packs.get(pack);
		Slot sl = tabSlot();
		if (tabIdx != TAB_EMOTES) {
			for (Cosmetic c : Cosmetics.ALL) {
				if (sl != null && c.slot != sl) continue;
				if (matches(c, pk)) out.add(c);
			}
		}
		if (tabIdx == 0 || tabIdx == TAB_EMOTES) {
			for (Emote e : Emotes.ALL) if (matches(e, pk)) out.add(e);
		}
		if (tabIdx == 0 && pack == 0 && search.isBlank()) { // Neues zuerst
			List<Object> fresh = new ArrayList<>(), rest = new ArrayList<>();
			for (Object o : out) (isNew(o) ? fresh : rest).add(o);
			fresh.addAll(rest);
			out = fresh;
		}
		return out;
	}

	private List<Object> packUnowned() {
		List<Object> out = new ArrayList<>();
		if (pack == 0) return out;
		String pk = packs.get(pack);
		for (Cosmetic c : Cosmetics.ALL) if (collectionOf(c).equals(pk) && !owned(c)) out.add(c);
		for (Emote e : Emotes.ALL) if (Emotes.collectionOf(e).equals(pk) && !owned(e)) out.add(e);
		return out;
	}

	private int packPrice() {
		int sum = 0;
		for (Object o : packUnowned()) sum += basePrice(o);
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

	private void select(Object o) {
		selected = o;
		if (o instanceof Cosmetic c) {
			Config.get().equipped.put(c.slot.name(), c.id); // Anprobe
			Config.save();
		} else if (o instanceof Emote e) {
			EmotePlayer.play(e, false); // Vorschau
		}
		rebuildWidgets();
	}

	private void build() {
		cards.clear();
		chips.clear();
		tabs.clear();
		Set<String> set = new LinkedHashSet<>();
		Set<String> all = new LinkedHashSet<>();
		for (Cosmetic c : Cosmetics.ALL) all.add(collectionOf(c));
		for (Emote e : Emotes.ALL) all.add(Emotes.collectionOf(e));
		for (String a : ANIME_ORDER) if (all.contains(a)) set.add(a);
		set.addAll(all);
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
				if (idx == TAB_SKIN) {
					minecraft.gui.setScreen(new SkinScreen(this));
					return;
				}
				if (idx == TAB_SETTINGS) {
					minecraft.gui.setScreen(new SettingsScreen(this));
					return;
				}
				tabIdx = idx;
				page = 0;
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
		barY = y;
		// Werkzeugleiste: Suche, Tagesangebot / Pack kaufen, Statusfilter
		int sw = Math.min(130, (gx1 - rx0) / 3);
		EditBox box = new EditBox(font, rx0 + 8, y, sw, 18, Component.literal("Suche"));
		box.setMaxLength(40);
		box.setHint(Component.literal("Suchen ..."));
		box.setValue(search);
		box.setResponder(s -> {
			if (s.equals(search)) return;
			search = s;
			page = 0;
			searchFocused = true;
			rebuildWidgets();
		});
		addRenderableWidget(box);
		searchBox = box;
		if (searchFocused) {
			setFocused(box);
			box.setFocused(true);
		}
		hit(gx1 - 70, y, 70, 18, () -> {
			status = (status + 1) % 3;
			page = 0;
			rebuildWidgets();
		});
		dealX = -1;
		int midX = rx0 + 8 + sw + 6, midW = gx1 - 70 - 6 - midX;
		if (pack != 0 && !packUnowned().isEmpty()) {
			int price = packPrice();
			hit(midX, y, midW, 18, () -> {
				Config cfg = Config.get();
				if (cfg.points >= price) {
					cfg.points -= price;
					for (Object o : packUnowned()) cfg.own(idOf(o));
					Config.save();
					rebuildWidgets();
				}
			});
		} else if (pack == 0 && midW > 90) {
			Cosmetic deal = Shop.dailyDeal();
			if (deal != null) {
				dealX = midX;
				dealW = midW;
				hit(midX, y, midW, 18, () -> {
					tabIdx = 0;
					search = "";
					select(deal);
				});
			}
		}
		y += 24;
		gy0 = y;
		gy1 = height - m - 6;

		cardW = Math.max(130, Math.min(200, (gx1 - rx0 - 8) / 2 - 6));
		cols = Math.max(1, (gx1 - rx0 - 8 + 6) / (cardW + 6));
		cardH = 64;
		int rows = Math.max(1, (gy1 - gy0 - 18) / (cardH + 6));
		perPage = cols * rows;

		List<Object> list = visible();
		int pages = Math.max(1, (list.size() + perPage - 1) / perPage);
		page = Math.min(page, pages - 1);
		for (int k = 0; k < perPage && page * perPage + k < list.size(); k++) {
			Object o = list.get(page * perPage + k);
			int cx = rx0 + 8 + (k % cols) * (cardW + 6), cy = gy0 + (k / cols) * (cardH + 6);
			cards.add(new Object[]{o, cx, cy});
			hit(cx, cy, cardW, cardH, () -> {
				searchFocused = false;
				select(o);
			});
		}
		pager(pages);

		// Linke Spalte: Drehen + Aktion
		int ly = height - m - 30;
		if (selected != null) {
			Object o = selected;
			hit(m + 8, ly, lw - 16, 22, () -> action(o));
		}
		hit(m + 8, ly - 26, (lw - 24) / 2, 20, () -> {
			Config.get().equipped.clear();
			Config.save();
			EmotePlayer.stop();
			selected = null;
			rebuildWidgets();
		});
		hit(m + 16 + (lw - 24) / 2, ly - 26, (lw - 24) / 2, 20, this::onClose);
		int ry = height - m - 112 - 22;
		hit(m + 8, ry, 30, 18, () -> manualYaw -= 30f);
		hit(m + 42, ry, lw - 84, 18, () -> auto = !auto);
		hit(m + lw - 38, ry, 30, 18, () -> manualYaw += 30f);
	}

	private void action(Object o) {
		Config cfg = Config.get();
		int price = price(o);
		if (o instanceof Emote e) {
			if (owned(e)) {
				playAfterClose = e;
				onClose();
				return;
			}
			if (cfg.points >= price) {
				cfg.points -= price;
				cfg.own(e.id);
			}
		} else {
			Cosmetic c = (Cosmetic) o;
			boolean on = c.id.equals(cfg.equipped.get(c.slot.name()));
			if (owned(c)) {
				if (on) cfg.equipped.remove(c.slot.name());
				else cfg.equipped.put(c.slot.name(), c.id);
			} else if (cfg.points >= price) {
				cfg.points -= price;
				cfg.own(c.id);
				cfg.equipped.put(c.slot.name(), c.id);
			}
		}
		Config.save();
		rebuildWidgets();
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
			if (searchBox != null) searchBox.extractRenderState(g, mx, my, partialTick);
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
		if (selected != null) {
			int ac = accent(collectionOf(selected));
			for (int i = 0; i < 24; i++)
				rect(g, m + 9, pyBot - 25 + i, lw - 18, 1, ((i * 3) << 24) | (ac & 0xFFFFFF));
		}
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
			Object o = selected;
			int price = price(o), base = basePrice(o);
			int rar = Shop.rarity(base);
			boolean own = owned(o);
			boolean on = equipped(o);
			text(g, cut(nameOf(o), lw - 20), m + 10, iy, TXT);
			String kind = o instanceof Emote ? "Emote" : ((Cosmetic) o).slot.label;
			text(g, cut(kind + " · " + Shop.RARITY[rar], lw - 20), m + 10, iy + 11, Shop.RARITY_COL[rar]);
			if (own) text(g, base == 0 ? "Gratis" : "Gehört dir", m + 10, iy + 22, GREEN);
			else {
				String pt = price + " Punkte";
				text(g, pt, m + 10, iy + 22, GOLD);
				int px = m + 10 + font.width(pt) + 4;
				if (price != base) {
					String old = String.valueOf(base);
					text(g, old, px, iy + 22, DIM);
					rect(g, px - 1, iy + 26, font.width(old) + 2, 1, RED);
					px += font.width(old) + 4;
				}
				if (cfg.points < price) text(g, cut("(fehlen " + (price - cfg.points) + ")", m + lw - 10 - px), px, iy + 22, DIM);
			}
			int ay = height - m - 30;
			boolean can = own || cfg.points >= price;
			String label;
			if (o instanceof Emote) label = own ? "▶ ABSPIELEN" : (can ? "KAUFEN (" + price + ")" : "ZU WENIG PUNKTE");
			else label = own ? (on ? "ABLEGEN" : "AUSRÜSTEN") : (can ? "KAUFEN (" + price + ")" : "ZU WENIG PUNKTE");
			rect(g, m + 8, ay, lw - 16, 22, can ? 0xFF2D5A3A : 0xFF3A2A2A);
			frame(g, m + 8, ay, lw - 16, 22, can ? GREEN : LINE);
			text(g, label, m + lw / 2 - font.width(label) / 2, ay + 7, TXT);
			if (inside(mx, my, m + 8, ay, lw - 16, 22)) rect(g, m + 8, ay, lw - 16, 22, HOVER);
		} else {
			text(g, "Klick auf ein Item", m + 10, iy, DIM);
			text(g, "= Anprobe. Ungekauftes wird", m + 10, iy + 11, DIM);
			text(g, "beim Schließen abgelegt.", m + 10, iy + 22, DIM);
		}
		int by = height - m - 56;
		int hw = (lw - 24) / 2;
		button(g, m + 8, by, hw, 20, "ABLEGEN", mx, my);
		button(g, m + 16 + hw, by, hw, 20, "FERTIG", mx, my);

		// ---- Reiter
		for (Object[] tb : tabs) {
			String lb = (String) tb[0];
			int x = (Integer) tb[1], y = (Integer) tb[2], w = (Integer) tb[3], idx = (Integer) tb[4];
			boolean sel = idx == tabIdx;
			int hl = idx == TAB_EMOTES ? 0xFFFF7FC0 : 0xFF6F8CFF;
			rect(g, x, y, w, 18, sel ? 0xFF2D3A5A : 0xFF1C1C28);
			frame(g, x, y, w, 18, sel ? hl : LINE);
			text(g, lb, x + 7, y + 5, sel ? TXT : (idx == TAB_EMOTES ? 0xFFFFB0D8 : DIM));
			if (inside(mx, my, x, y, w, 18)) rect(g, x, y, w, 18, HOVER);
		}
		// ---- Packs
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
		// ---- Werkzeugleiste
		int pb = barY;
		String stat = STATUS[status];
		button(g, gx1 - 70, pb, 70, 18, stat, mx, my);
		int sw = Math.min(130, (gx1 - rx0) / 3);
		int midX = rx0 + 8 + sw + 6, midW = gx1 - 70 - 6 - midX;
		if (pack != 0) {
			String pk = packs.get(pack);
			if (!packUnowned().isEmpty()) {
				int price = packPrice();
				boolean can = cfg.points >= price;
				String lb = cut(pk + "-PACK KAUFEN (" + price + ", -25%)", midW - 8);
				rect(g, midX, pb, midW, 18, can ? 0xFF2D5A3A : 0xFF3A2A2A);
				frame(g, midX, pb, midW, 18, can ? GREEN : LINE);
				text(g, lb, midX + midW / 2 - font.width(lb) / 2, pb + 5, TXT);
				if (inside(mx, my, midX, pb, midW, 18)) rect(g, midX, pb, midW, 18, HOVER);
			} else {
				text(g, cut(vip() ? "VIP: alles frei" : pk + "-Pack komplett ✔", midW), midX + 4, pb + 5, GREEN);
			}
		} else if (dealX >= 0) {
			Cosmetic deal = Shop.dailyDeal();
			int pulse = (int) (40 + 30 * Math.sin(t * 4f));
			rect(g, dealX, pb, dealW, 18, 0xFF3A2A10);
			rect(g, dealX, pb, dealW, 18, (pulse << 24) | 0xFFB02E);
			frame(g, dealX, pb, dealW, 18, GOLD);
			String lb = cut("★ TAGESANGEBOT: " + shortName(deal) + " -" + Math.round(Shop.DEAL_DISCOUNT * 100) + "%", dealW - 8);
			text(g, lb, dealX + 4, pb + 5, GOLD);
			if (inside(mx, my, dealX, pb, dealW, 18)) rect(g, dealX, pb, dealW, 18, HOVER);
		}

		// ---- Karten
		Cosmetic deal = Shop.dailyDeal();
		for (Object[] cd : cards) {
			int x = (Integer) cd[1], y = (Integer) cd[2];
			Object o = cd[0];
			boolean hov = inside(mx, my, x, y, cardW, cardH);
			String coll = collectionOf(o);
			int ac = accent(coll);
			int base = basePrice(o), price = price(o);
			int rar = Shop.rarity(base);
			int rc = Shop.RARITY_COL[rar];
			rect(g, x, y, cardW, cardH, PANEL);
			for (int i = 0; i < 10; i++) rect(g, x + 1, y + cardH - 11 + i, cardW - 2, 1, ((i * 4) << 24) | (rc & 0xFFFFFF));
			boolean on = equipped(o);
			boolean own = owned(o);
			// Vorschaubild links
			int tw = 52, th = cardH - 8;
			int tx = x + 4, ty = y + 4;
			if (o instanceof Cosmetic c && c.slot == Slot.WINGS) {
				tw = 64;
				th = 44;
				ty = y + (cardH - th) / 2;
			}
			rect(g, tx - 1, ty - 1, tw + 2, th + 2, 0xFF0A0A10);
			for (int i = 0; i < th; i += 2)
				rect(g, tx, ty + i, tw, 2, ((0x30 - (int) (0x30 * (i / (float) th))) << 24) | (ac & 0xFFFFFF));
			if (o instanceof Emote e) Thumbs.emote(g, e, tx, ty, tw, th, t, hov || o == selected);
			else Thumbs.cosmetic(g, (Cosmetic) o, tx, ty, tw, th, t, hov || o == selected);
			int xt = tx + tw + 7, wt = cardW - (xt - x) - 6;
			text(g, cut(shortName(o), wt), xt, y + 6, TXT);
			text(g, cut(coll, wt), xt, y + 17, ac);
			text(g, cut(Shop.RARITY[rar], wt), xt, y + 28, rc);
			String pt = on ? (o instanceof Emote ? "▶ LÄUFT" : "✔ AN") : own ? (base == 0 ? "GRATIS" : "GEKAUFT") : String.valueOf(price);
			int pw = font.width(pt) + 10;
			rect(g, xt, y + cardH - 18, pw, 13, 0xFF1E1E28);
			frame(g, xt, y + cardH - 18, pw, 13, on || own ? GREEN : GOLD);
			text(g, pt, xt + 5, y + cardH - 15, on || own ? GREEN : GOLD);
			if (!own && o == deal) {
				String dl = "-" + Math.round(Shop.DEAL_DISCOUNT * 100) + "%";
				rect(g, xt + pw + 3, y + cardH - 18, font.width(dl) + 6, 13, 0xFFC8102E);
				text(g, dl, xt + pw + 6, y + cardH - 15, TXT);
			}
			if (isNew(o)) {
				int nw = font.width("NEU") + 6;
				rect(g, x + cardW - nw - 2, y + 2, nw, 11, 0xFFFF3B6B);
				text(g, "NEU", x + cardW - nw + 1, y + 4, TXT);
			}
			frame(g, x, y, cardW, cardH, o == selected ? TXT : (rar >= 4 ? rc : LINE));
			if (o == selected) frame(g, x + 1, y + 1, cardW - 2, cardH - 2, ac);
			if (hov) rect(g, x, y, cardW, cardH, HOVER);
		}
		if (cards.isEmpty()) text(g, "Keine Treffer für diese Filter.", rx0 + 8, gy0 + 6, DIM);
		text(g, page > 0 ? "<" : " ", rx0 + 20, gy1 - 11, TXT);
		text(g, "Seite " + (page + 1), rx0 + 30, gy1 - 11, DIM);
		text(g, ">", rx0 + 62, gy1 - 11, TXT);
	}

	private void button(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, int mx, int my) {
		rect(g, x, y, w, h, 0xFF22222E);
		frame(g, x, y, w, h, LINE);
		text(g, label, x + w / 2 - font.width(label) / 2, y + (h - 8) / 2, TXT);
		if (inside(mx, my, x, y, w, h)) rect(g, x, y, w, h, HOVER);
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
		EmotePlayer.stop();
		minecraft.gui.setScreen(parent);
		if (playAfterClose != null && parent == null) EmotePlayer.play(playAfterClose, true);
		playAfterClose = null;
	}
}
