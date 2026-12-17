package de.levoraweb.cosmetics;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/**
 * Levora-Icon (eigenes Schriftzeichen aus assets/levoracosmetics/font/icons.json) vor dem Spielernamen.
 * Ohne Backend kennt die Mod nur den eigenen Spieler; andere Spieler bekommen das Icon erst, wenn ihre
 * Daten geteilt werden.
 */
public final class NameIcon {
	private static final Style STYLE = Style.EMPTY
			.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath("levoracosmetics", "icons")))
			.withColor(0xFFFFFF)
			.withBold(false)
			.withItalic(false);

	public static MutableComponent icon() {
		return Component.literal("\uE000").withStyle(STYLE);
	}

	/** Icon + Leerzeichen + Name. */
	public static Component withIcon(Component name) {
		return Component.empty().append(icon()).append(Component.literal(" ")).append(name);
	}

	public static boolean enabled() {
		return Config.get().nameIcon;
	}

	private NameIcon() {
	}
}
