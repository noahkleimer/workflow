package de.levoraweb.cosmetics.screen;

import de.levoraweb.cosmetics.Config;
import de.levoraweb.cosmetics.Points;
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
 * Levora Store: oben Filterleiste und Punkte, links Kategorien, in der Mitte das Kartenraster,
 * rechts Live-Vorschau des eigenen Spielers mit Kaufen/Ausrüsten.
 */
public class CosmeticsScreen extends Screen {
        private static final int BG = 0xE60C0C12, PANEL = 0xFF16161F, LINE = 0xFF3A3A4A, TXT = 0xFFFFFFFF, DIM = 0xFF9A9AAE,
                        GOLD = 0xFFFFD84A, GREEN = 0xFF6EE07A, HOVER = 0x33FFFFFF;

        private static final String[] STATUS = {"ALLE", "GEKAUFT", "OFFEN"};

        private final Screen parent;
        private Slot tab = null;          // null = Übersicht
        private int status = 0;
        private int collIdx = 0;          // 0 = alle Kollektionen
        private int page = 0;
        private Cosmetic selected;

        private List<String> collections = new ArrayList<>();
        private int m = 20, barH = 30, sideW = 118, prevW = 180;
        private int gx0, gx1, gy0, gy1, px0;
        private int cols = 3, cardW = 100, cardH = 70, perPage = 6;
        private final List<Object[]> cards = new ArrayList<>(); // {Entry-Objekt, x, y}
        private final List<int[]> rects = new ArrayList<>();

        public CosmeticsScreen(Screen parent) {
                super(Component.literal("Levora Store"));
                this.parent = parent;
        }

        // ---------------------------------------------------------------- Daten
        private static String collectionOf(Cosmetic c) {
                int i = c.name.indexOf(':');
                if (i > 0) return c.name.substring(0, i);
                return c.id.startsWith("cape_curse") || c.id.startsWith("wings_curse") || c.id.startsWith("aura_curse") || c.id.equals("curse_chains") ? "Fluch" : "Sakura";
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
                        case "Hunter x Hunter": return 0xFF6EDB3A;
                        case "Jujutsu Kaisen": return 0xFF9B5CF0;
                        case "One Piece": return 0xFFFF4E3E;
                        case "Sakura x Ninja": return 0xFFF79DBE;
                        default: return 0xFFF48FB1;
                }
        }

        private static boolean isNew(Cosmetic c) {
                String k = collectionOf(c);
                return k.equals("Winter") || k.equals("Samurai") || k.equals("Drache") || k.equals("Stern") || k.equals("Cyber")
                                || k.equals("Hunter x Hunter") || k.equals("Jujutsu Kaisen") || k.equals("One Piece") || k.equals("Sakura x Ninja");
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

        private List<Cosmetic> visible() {
                List<Cosmetic> out = new ArrayList<>();
                String coll = collIdx == 0 ? null : collections.get(collIdx);
                for (Cosmetic c : Cosmetics.ALL) {
                        if (tab != null && c.slot != tab) continue;
                        if (coll != null && !collectionOf(c).equals(coll)) continue;
                        boolean o = owned(c);
                        if (status == 1 && !o) continue;
                        if (status == 2 && o) continue;
                        out.add(c);
                }
                return out;
        }

        // ---------------------------------------------------------------- Aufbau
        private void hit(int x, int y, int w, int h, Runnable r) {
                Button b = Button.builder(Component.empty(), btn -> r.run()).bounds(x, y, w, h).build();
                b.setAlpha(0f);
                addRenderableWidget(b);
                rects.add(new int[]{x, y, w, h});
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
                rects.clear();
                cards.clear();
                Set<String> set = new LinkedHashSet<>();
                for (Cosmetic c : Cosmetics.ALL) set.add(collectionOf(c));
                collections = new ArrayList<>();
                collections.add("ALLE");
                collections.addAll(set);
                if (collIdx >= collections.size()) collIdx = 0;

                prevW = Math.max(150, Math.min(200, width / 4));
                gx0 = m + sideW + 8;
                px0 = width - m - prevW;
                gx1 = px0 - 8;
                gy0 = m + barH + 10;
                gy1 = height - m - 8;

                // Filterleiste
                hit(m + 6, m + 5, 110, barH - 10, () -> {
                        collIdx = (collIdx + 1) % collections.size();
                        page = 0;
                        rebuildWidgets();
                });
                hit(m + 122, m + 5, 90, barH - 10, () -> {
                        status = (status + 1) % 3;
                        page = 0;
                        rebuildWidgets();
                });

                // Seitenleiste
                String[] names = {"ÜBERSICHT", "HÜTE", "BRILLEN", "KETTEN", "AUREN", "CAPES & FLÜGEL", "SCHUHE", "BEGLEITER", "SKIN"};
                int sy = m + barH + 8;
                for (int i = 0; i < names.length; i++) {
                        final int idx = i;
                        hit(m + 2, sy + i * 24, sideW - 4, 22, () -> {
                                if (idx == 8) {
                                        minecraft.gui.setScreen(new SkinScreen(this));
                                        return;
                                }
                                tab = idx == 0 ? null : Slot.values()[idx - 1];
                                page = 0;
                                selected = null;
                                rebuildWidgets();
                        });
                }

                // Raster
                cardW = Math.max(96, Math.min(150, (gx1 - gx0 + 8) / 3 - 8));
                cols = Math.max(1, (gx1 - gx0 + 8) / (cardW + 8));
                cardH = 66;
                int rowH = cardH + 22;
                int rows = Math.max(1, (gy1 - gy0 - 22) / rowH);
                perPage = cols * rows;

                List<Cosmetic> list = visible();
                int pages = Math.max(1, (list.size() + perPage - 1) / perPage);
                page = Math.min(page, pages - 1);
                for (int k = 0; k < perPage && page * perPage + k < list.size(); k++) {
                        Cosmetic c = list.get(page * perPage + k);
                        int x = gx0 + (k % cols) * (cardW + 8), y = gy0 + (k / cols) * rowH;
                        cards.add(new Object[]{c, x, y});
                        hit(x, y + 12, cardW, cardH, () -> {
                                selected = c;
                                tryOn(c);
                                rebuildWidgets();
                        });
                }
                pagerButtons(pages);

                // Vorschau-Aktionen
                int ay = height - m - 34;
                if (selected != null) {
                        Cosmetic c = selected;
                        hit(px0 + 8, ay, prevW - 16, 24, () -> {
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
                hit(px0 + 8, ay - 28, prevW - 16, 22, () -> {
                        Config.get().equipped.clear();
                        Config.save();
                        selected = null;
                        rebuildWidgets();
                });
                hit(width - m - 70, m + 5, 64, barH - 10, this::onClose);
        }

        private void tryOn(Cosmetic c) {
                Config cfg = Config.get();
                cfg.equipped.put(c.slot.name(), c.id); // Anprobe; nicht Gekauftes wird beim Schließen abgelegt
                Config.save();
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
                // Rahmen und Flächen
                rect(g, m, m, width - 2 * m, height - 2 * m, BG);
                frame(g, m, m, width - 2 * m, height - 2 * m, LINE);
                rect(g, m, m + barH, width - 2 * m, 1, LINE);
                rect(g, m + sideW, m + barH, 1, height - 2 * m - barH, LINE);
                rect(g, px0 - 4, m + barH, 1, height - 2 * m - barH, LINE);

                // Filterleiste
                String coll = collections.get(collIdx);
                frame(g, m + 6, m + 5, 110, barH - 10, LINE);
                text(g, (collIdx == 0 ? "KOLLEKTION: ALLE" : coll.toUpperCase()), m + 12, m + 11, TXT);
                frame(g, m + 122, m + 5, 90, barH - 10, LINE);
                text(g, STATUS[status], m + 128, m + 11, TXT);
                String bal = vip() ? "PUNKTE: UNENDLICH" : "PUNKTE: " + cfg.points;
                text(g, bal, width - m - 70 - 12 - font.width(bal), m + 11, GOLD);
                frame(g, width - m - 70, m + 5, 64, barH - 10, LINE);
                text(g, "FERTIG", width - m - 64, m + 11, TXT);

                // Seitenleiste
                String[] names = {"ÜBERSICHT", "HÜTE", "BRILLEN", "KETTEN", "AUREN", "CAPES & FLÜGEL", "SCHUHE", "BEGLEITER", "SKIN"};
                int sy = m + barH + 8;
                for (int i = 0; i < names.length; i++) {
                        boolean sel = tab == null ? i == 0 : i == tab.ordinal() + 1;
                        int y = sy + i * 24;
                        if (sel) {
                                rect(g, m + 2, y, sideW - 4, 22, 0x33FFFFFF);
                                rect(g, m + 2, y, 3, 22, TXT);
                        } else if (inside(mx, my, m + 2, y, sideW - 4, 22)) {
                                rect(g, m + 2, y, sideW - 4, 22, HOVER);
                        }
                        text(g, names[i], m + 12, y + 7, sel ? TXT : DIM);
                }
                text(g, "+" + Points.AWARD + " Punkte / " + (Points.TICKS_PER_AWARD / 20) + " s", m + 8, height - m - 22, DIM);
                text(g, "im Spiel", m + 8, height - m - 12, DIM);

                // Karten
                for (Object[] cd : cards) {
                        int x = (Integer) cd[1], y = (Integer) cd[2];
                        Cosmetic c = (Cosmetic) cd[0];
                        int ac = accent(collectionOf(c));
                        boolean on = c.id.equals(cfg.equipped.get(c.slot.name()));
                        boolean own = owned(c);
                        text(g, c.name.length() > 26 ? c.name.substring(0, 25) + "." : c.name, x, y + 2, TXT);
                        int cy = y + 12;
                        rect(g, x, cy, cardW, cardH, PANEL);
                        // Farbverlauf in Streifen
                        for (int i = 0; i < cardH - 4; i += 2) {
                                int a = 0x70 - (int) (0x58 * (i / (float) cardH));
                                rect(g, x + 2, cy + 2 + i, cardW - 4, 2, (a << 24) | (ac & 0xFFFFFF));
                        }
                        frame(g, x, cy, cardW, cardH, c == selected ? TXT : ac);
                        if (c == selected) frame(g, x + 1, cy + 1, cardW - 2, cardH - 2, ac);
                        String slotName = c.slot.label.toUpperCase();
                        text(g, slotName, x + cardW / 2 - font.width(slotName) / 2, cy + cardH / 2 - 8, TXT);
                        String cl = collectionOf(c).toUpperCase();
                        text(g, cl, x + cardW / 2 - font.width(cl) / 2, cy + cardH / 2 + 3, 0xFFD0D0E0);
                        if (isNew(c)) text(g, "NEU", x + 5, cy + 4, GOLD);
                        // Preisschild
                        int price = Cosmetics.priceOf(c);
                        String pt = on ? "✔ AN" : own ? (price == 0 ? "GRATIS" : "GEKAUFT") : String.valueOf(price);
                        int pw = font.width(pt) + 10;
                        rect(g, x + 4, cy + cardH - 17, pw, 13, 0xFF1E1E28);
                        frame(g, x + 4, cy + cardH - 17, pw, 13, on || own ? GREEN : GOLD);
                        text(g, pt, x + 9, cy + cardH - 14, on || own ? GREEN : GOLD);
                        if (inside(mx, my, x, cy, cardW, cardH)) rect(g, x, cy, cardW, cardH, HOVER);
                }
                if (page > 0) text(g, "<", gx0 + 10, gy1 - 11, TXT);
                text(g, "Seite " + (page + 1), gx0 + 20, gy1 - 11, DIM);
                text(g, ">", gx0 + 54, gy1 - 11, TXT);
                if (cards.isEmpty()) text(g, "Keine Treffer für diese Filter.", gx0 + 10, gy0 + 10, DIM);

                // Vorschau rechts
                int pyTop = m + barH + 6, pyBot = height - m - 112;
                rect(g, px0, pyTop, prevW, pyBot - pyTop, 0xFF101018);
                frame(g, px0, pyTop, prevW, pyBot - pyTop, LINE);
                preview(g, px0 + 2, pyTop + 2, px0 + prevW - 2, pyBot - 2, mx, my);
                int iy = pyBot + 6;
                if (selected != null) {
                        Cosmetic c = selected;
                        text(g, c.name.length() > 24 ? c.name.substring(0, 23) + "." : c.name, px0 + 8, iy, TXT);
                        text(g, c.slot.label + " · " + collectionOf(c), px0 + 8, iy + 11, DIM);
                        int price = Cosmetics.priceOf(c);
                        boolean own = owned(c);
                        boolean on = c.id.equals(cfg.equipped.get(c.slot.name()));
                        if (own) text(g, price == 0 ? "Gratis – gehört dir" : "Gekauft", px0 + 8, iy + 24, GREEN);
                        else {
                                text(g, "Preis: " + price + " Punkte", px0 + 8, iy + 24, GOLD);
                                if (cfg.points < price) text(g, "Es fehlen " + (price - cfg.points), px0 + 8, iy + 35, DIM);
                        }
                        int ay = height - m - 34;
                        boolean can = own || cfg.points >= price;
                        String label = own ? (on ? "ABLEGEN" : "AUSRÜSTEN") : (can ? "KAUFEN (" + price + ")" : "ZU WENIG PUNKTE");
                        rect(g, px0 + 8, ay, prevW - 16, 24, can ? 0xFF2D5A3A : 0xFF3A2A2A);
                        frame(g, px0 + 8, ay, prevW - 16, 24, can ? GREEN : LINE);
                        text(g, label, px0 + prevW / 2 - font.width(label) / 2, ay + 8, TXT);
                        if (inside(mx, my, px0 + 8, ay, prevW - 16, 24)) rect(g, px0 + 8, ay, prevW - 16, 24, HOVER);
                } else {
                        text(g, "Klick auf ein Cosmetic =", px0 + 8, iy, DIM);
                        text(g, "Anprobe. Nicht gekauftes", px0 + 8, iy + 11, DIM);
                        text(g, "wird beim Schließen abgelegt.", px0 + 8, iy + 22, DIM);
                }
                int ay2 = height - m - 62;
                rect(g, px0 + 8, ay2, prevW - 16, 22, 0xFF22222E);
                frame(g, px0 + 8, ay2, prevW - 16, 22, LINE);
                text(g, "ALLES ABLEGEN", px0 + prevW / 2 - font.width("ALLES ABLEGEN") / 2, ay2 + 7, TXT);
                if (inside(mx, my, px0 + 8, ay2, prevW - 16, 22)) rect(g, px0 + 8, ay2, prevW - 16, 22, HOVER);
        }

        /** Live-Vorschau des eigenen Spielers (mit angelegten Cosmetics). */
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
