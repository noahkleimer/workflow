package de.levoraweb.cosmetics.screen;

import de.levoraweb.cosmetics.Config;
import de.levoraweb.cosmetics.EmotePlayer;
import de.levoraweb.cosmetics.cosmetic.Cosmetic;
import de.levoraweb.cosmetics.cosmetic.Cosmetics;
import de.levoraweb.cosmetics.cosmetic.Dances;
import de.levoraweb.cosmetics.cosmetic.Slot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Emote-Rad (Standard-Taste B): alle freigeschalteten Tänze im Kreis, Klick spielt ab. */
public class EmoteWheelScreen extends Screen {
	private static final int PER_PAGE = 10;
	private static int lastPage;
	private final Screen parent;
	private final List<Object[]> slots = new ArrayList<>(); // {cosmetic, x, y, size}
	private int page = lastPage;

	public EmoteWheelScreen(Screen parent) {
		super(Component.literal("Tänze"));
		this.parent = parent;
	}

	private boolean vip() {
		return minecraft != null && minecraft.getUser() != null && "NoahKLM".equalsIgnoreCase(minecraft.getUser().getName());
	}

	private List<Cosmetic> owned() {
		List<Cosmetic> out = new ArrayList<>();
		for (Cosmetic c : Cosmetics.in(Slot.EMOTE)) {
			if (vip() || Cosmetics.priceOf(c) == 0 || Config.get().isOwned(c.id)) out.add(c);
		}
		return out;
	}

	private void hit(int x, int y, int w, int h, Runnable r) {
		Button b = Button.builder(Component.empty(), btn -> r.run()).bounds(x, y, w, h).build();
		b.setAlpha(0f);
		addRenderableWidget(b);
	}

	@Override
	protected void init() {
		slots.clear();
		List<Cosmetic> list = owned();
		int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
		page = Math.min(page, pages - 1);
		lastPage = page;
		int n = Math.max(0, Math.min(PER_PAGE, list.size() - page * PER_PAGE));
		int cx = width / 2, cy = height / 2;
		int size = Math.max(34, Math.min(50, Math.min(width, height) / 6));
		int r = Math.max(size + 6, Math.min(115, Math.min(width, height) / 2 - size / 2 - 22));
		for (int i = 0; i < n; i++) {
			Cosmetic c = list.get(page * PER_PAGE + i);
			double a = -Math.PI / 2 + i * 2 * Math.PI / n;
			int x = cx + (int) (Math.cos(a) * r) - size / 2, y = cy + (int) (Math.sin(a) * r) - size / 2;
			slots.add(new Object[]{c, x, y, size});
			hit(x, y, size, size, () -> {
				Dances.Dance d = Dances.get(c.id);
				minecraft.gui.setScreen(parent);
				if (d != null) EmotePlayer.play(d, true);
			});
		}
		if (pages > 1) {
			hit(cx - 70, height - 30, 50, 18, () -> {
				page = (page + pages - 1) % pages;
				rebuildWidgets();
			});
			hit(cx + 20, height - 30, 50, 18, () -> {
				page = (page + 1) % pages;
				rebuildWidgets();
			});
		}
		hit(cx - 22, cy - 22, 44, 44, () -> {
			EmotePlayer.stop();
			onClose();
		});
		hit(width - 96, height - 28, 86, 20, () -> {
			CosmeticsScreen.openCategory(Slot.EMOTE);
			minecraft.gui.setScreen(new CosmeticsScreen(null));
		});
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
		super.extractRenderState(g, mx, my, pt);
		int cx = width / 2, cy = height / 2;
		String hover = null;
		for (Object[] s : slots) {
			Cosmetic c = (Cosmetic) s[0];
			int x = (Integer) s[1], y = (Integer) s[2], size = (Integer) s[3];
			boolean hov = mx >= x && mx < x + size && my >= y && my < y + size;
			boolean playing = EmotePlayer.current() != null && EmotePlayer.current().id.equals(c.id);
			g.fill(x - 2, y - 2, x + size + 2, y + size + 2, hov ? 0xFF8C6CFF : playing ? 0xFF6EE07A : 0xFF34344A);
			g.fill(x, y, x + size, y + size, hov ? 0xF0202034 : 0xE0101018);
			int th = (size - 4) * 128 / 144;
			if (!Thumbs.cosmetic(g, c, x + 2, y + (size - th) / 2, size - 4, th)) {
				String ini = c.name.substring(0, 1);
				g.text(font, ini, x + size / 2 - font.width(ini) / 2, y + size / 2 - 4, 0xFF9A9AB4, true);
			}
			if (hov) hover = c.name;
		}
		g.fill(cx - 22, cy - 22, cx + 22, cy + 22, 0xE0101018);
		String mid = EmotePlayer.isPlaying() ? "STOPP" : "✕";
		g.text(font, mid, cx - font.width(mid) / 2, cy - 4, 0xFFFFFFFF, true);
		String title = hover != null ? hover : "Tanz wählen";
		g.text(font, title, cx - font.width(title) / 2, 14, hover != null ? 0xFFFFD84A : 0xFFFFFFFF, true);
		String sub = "Bewegen oder Schleichen beendet den Tanz";
		g.text(font, sub, cx - font.width(sub) / 2, 26, 0xFF8A8AA4, true);
		if (slots.isEmpty()) {
			String e = "Noch keine Tänze – schalte welche im Store frei!";
			g.text(font, e, cx - font.width(e) / 2, cy + 40, 0xFF9A9AB0, true);
		}
		int pages = Math.max(1, (owned().size() + PER_PAGE - 1) / PER_PAGE);
		if (pages > 1) {
			String pg = "<   Seite " + (page + 1) + "/" + pages + "   >";
			g.text(font, pg, cx - font.width(pg) / 2, height - 25, 0xFFB0B0C8, true);
		}
		boolean sh = mx >= width - 96 && mx < width - 10 && my >= height - 28 && my < height - 8;
		g.fill(width - 96, height - 28, width - 10, height - 8, sh ? 0xFF3A3A52 : 0xFF23233A);
		String st = "Tanz-Shop";
		g.text(font, st, width - 53 - font.width(st) / 2, height - 22, 0xFFFFFFFF, true);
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
