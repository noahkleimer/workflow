package de.levoraweb.cosmetics;

import com.mojang.blaze3d.platform.InputConstants;
import de.levoraweb.cosmetics.screen.CosmeticsScreen;
import de.levoraweb.cosmetics.screen.SettingsScreen;
import de.levoraweb.cosmetics.screen.EmoteWheelScreen;
import net.fabricmc.api.ClientModInitializer;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import de.levoraweb.cosmetics.mixin.ScreenInvoker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class LevoraCosmeticsClient implements ClientModInitializer {
	public static final String MOD_ID = "levoracosmetics";
	public static KeyMapping menuKey;
	public static KeyMapping emoteKey;
	/** Screen, der im nächsten Tick geöffnet wird (z. B. aus einem Chat-Befehl). */
	private static Screen pending;

	@Override
	public void onInitializeClient() {
		try {
			Config.load();
		} catch (Throwable e) {
			System.err.println("[LevoraCosmetics] Config-Fehler: " + e);
		}

		Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, "main");
		KeyMapping.Category category;
		try {
			category = KeyMapping.Category.register(id);
		} catch (IllegalArgumentException e) {
			category = new KeyMapping.Category(id);
		}
		menuKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.levoracosmetics.menu", InputConstants.KEY_K, category));
		emoteKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.levoracosmetics.emotes", InputConstants.KEY_B, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			try {
				tick(client);
			} catch (Throwable e) {
				if (!tickFailed) {
					tickFailed = true;
					System.err.println("[LevoraCosmetics] Fehler im Tick: " + e);
					e.printStackTrace();
				}
			}
		});

		try {
			registerCommands();
		} catch (Throwable e) {
			System.err.println("[LevoraCosmetics] Befehle nicht verfügbar: " + e);
		}
		try {
			registerScreenButtons();
		} catch (Throwable e) {
			System.err.println("[LevoraCosmetics] Menü-Buttons nicht verfügbar: " + e);
		}
	}

	private static boolean tickFailed;

	private static void tick(Minecraft client) {
		if (pending != null) {
			Screen s = pending;
			pending = null;
			client.gui.setScreen(s);
		}
		while (menuKey.consumeClick()) {
			client.gui.setScreen(new CosmeticsScreen(null));
		}
		while (emoteKey.consumeClick()) {
			if (client.player != null) client.gui.setScreen(new EmoteWheelScreen(null));
		}
		EmotePlayer.tick(client);
		Points.tick(client);
		Sync.tick(client);
	}

	private static void registerCommands() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
			dispatcher.register(lit("cosmetics", () -> new CosmeticsScreen(null)));
			dispatcher.register(lit("levora", () -> new SettingsScreen(null)));
			dispatcher.register(lit("tanz", () -> new EmoteWheelScreen(null)));
			dispatcher.register(lit("emote", () -> new EmoteWheelScreen(null)));
		});
	}

	private static <S> LiteralArgumentBuilder<S> lit(String name, java.util.function.Supplier<Screen> s) {
		return LiteralArgumentBuilder.<S>literal(name).executes(ctx -> open(s.get()));
	}

	private static int open(Screen s) {
		if (!Config.get().chatCommand) return 0;
		pending = s;
		return 1;
	}

	/** Zugangs-Buttons im Pause-Menü und im Inventar (in den Einstellungen abschaltbar). */
	private static void registerScreenButtons() {
		ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
			try {
				Config c = Config.get();
				if (screen instanceof PauseScreen && c.pauseButton) {
					((ScreenInvoker) screen).levora$add(Button.builder(Component.literal("✦ Cosmetics"),
							b -> client.gui.setScreen(new CosmeticsScreen(screen))).bounds(6, 6, 90, 20).build());
					((ScreenInvoker) screen).levora$add(Button.builder(Component.literal("⚙"),
							b -> client.gui.setScreen(new SettingsScreen(screen))).bounds(98, 6, 20, 20).build());
				} else if (screen instanceof InventoryScreen && c.inventoryButton) {
					int left = (w - 176) / 2, top = (h - 166) / 2;
					int x = c.inventoryButtonSide == 0 ? left : left + 176 - 80;
					((ScreenInvoker) screen).levora$add(Button.builder(Component.literal("✦ Cosmetics"),
							b -> client.gui.setScreen(new CosmeticsScreen(screen))).bounds(x, Math.max(2, top - 22), 80, 18).build());
				}
			} catch (Throwable e) {
				System.err.println("[LevoraCosmetics] Button-Fehler: " + e);
			}
		});
	}
}
