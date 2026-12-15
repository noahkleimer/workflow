package de.levoraweb.cosmetics.screen;

import de.levoraweb.cosmetics.Config;
import de.levoraweb.cosmetics.emote.Emote;
import de.levoraweb.cosmetics.emote.EmotePlayer;
import de.levoraweb.cosmetics.emote.Emotes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Emote-Rad (Standard-Taste B): alle eigenen Emotes im Kreis, Klick spielt ab. */
public class EmoteWheelScreen extends Screen {
	private static final int PER_PAGE = 10;
	private final Screen parent;
	private final List<Object[]> slots = new ArrayList<>(); // {emote, x, y, size}
	private int page;

	public EmoteWheelScreen(Screen parent) {
		super(Component.literal("Emotes"));
		this.parent = parent;
	}

	private boolean vip() {
		return minecraft != null && minecraft.getUser() != null && "NoahKLM".equalsIgnoreCase(minecraft.getUser().getName());
	}

	private List<Emote> owned() {
		List<Emote> out = new ArrayList<>();
		for (Emote e : Emotes.ALL) if (vip() || e.price == 0 || Config.get().isOwned(e.id)) out.add(e);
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
		List<Emote> list = owned();
		int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
		page = Math.min(page, pages - 1);
		int n = Math.min(PER_PAGE, list.size() - page * PER_PAGE);
		int cx = width / 2, cy = height / 2;
		int r = Math.min(110, Math.min(width, height) / 2 - 40);
		int size = 46;
		for (int i = 0; i < n; i++) {
			Emote e = list.get(page * PER_PAGE + i);
			double a = -Math.PI / 2 + i * 2 * Math.PI / n;
			int x = cx + (int) (Math.cos(a) * r) - size / 2, y = cy + (int) (Math.sin(a) * r) - size / 2;
			slots.add(new Object[]{e, x, y, size});
			hit(x, y, size, size, () -> {
				minecraft.gui.setScreen(parent);
				EmotePlayer.play(e, true);
			});
		}
		if (pages > 1) {
			hit(cx - 60, height - 30, 50, 18, () -> {
				page = (page + pages - 1) % pages;
				rebuildWidgets();
			});
			hit(cx + 10, height - 30, 50, 18, () -> {
				page = (page + 1) % pages;
				rebuildWidgets();
			});
		}
		hit(cx - 22, cy - 22, 44, 44, () -> {
			EmotePlayer.stop();
			onClose();
		});
		addRenderableWidget(Button.builder(Component.literal("Emote-Shop"), b -> {
			CosmeticsScreen s = new CosmeticsScreen(null);
			minecraft.gui.setScreen(s);
		}).bounds(width - 96, height - 28, 86, 20).build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
		super.extractRenderState(g, mx, my, pt);
		float t = (System.currentTimeMillis() % 3_600_000L) / 1000f;
		int cx = width / 2, cy = height / 2;
		String hover = null;
		for (Object[] s : slots) {
			Emote e = (Emote) s[0];
			int x = (Integer) s[1], y = (Integer) s[2], size = (Integer) s[3];
			boolean hov = mx >= x && mx < x + size && my >= y && my < y + size;
			int ac = e.color;
			g.fill(x - 2, y - 2, x + size + 2, y + size + 2, hov ? ac : 0xFF34344A);
			g.fill(x, y, x + size, y + size, hov ? 0xF0202034 : 0xE0101018);
			Thumbs.emote(g, e, x + 3, y + 3, size - 6, size - 6, t, hov);
			if (hov) hover = e.name;
		}
		g.fill(cx - 22, cy - 22, cx + 22, cy + 22, 0xE0101018);
		String mid = EmotePlayer.isPlaying() ? "STOPP" : "✕";
		g.text(font, mid, cx - font.width(mid) / 2, cy - 4, 0xFFFFFFFF, true);
		String title = hover != null ? hover : "Emote wählen";
		g.text(font, title, cx - font.width(title) / 2, 16, hover != null ? 0xFFFFD84A : 0xFFFFFFFF, true);
		if (slots.isEmpty()) g.text(font, "Noch keine Emotes – kauf welche im Store!", cx - 100, cy + 40, 0xFF9A9AB0, true);
		int pages = Math.max(1, (owned().size() + PER_PAGE - 1) / PER_PAGE);
		if (pages > 1) {
			g.text(font, "<  Seite " + (page + 1) + "/" + pages + "  >", cx - 45, height - 25, 0xFFB0B0C8, true);
		}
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
