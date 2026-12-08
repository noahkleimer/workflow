package de.levoraweb.cosmetics;

import com.mojang.blaze3d.platform.InputConstants;
import de.levoraweb.cosmetics.cosmetic.EmoteManager;
import de.levoraweb.cosmetics.screen.CosmeticsScreen;
import de.levoraweb.cosmetics.screen.EmoteWheelScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class LevoraCosmeticsClient implements ClientModInitializer {
	public static final String MOD_ID = "levoracosmetics";

	@Override
	public void onInitializeClient() {
		Config.load();

		Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, "main");
		KeyMapping.Category category;
		try {
			category = KeyMapping.Category.register(id);
		} catch (IllegalArgumentException e) {
			category = new KeyMapping.Category(id);
		}
		KeyMapping menuKey = KeyBindingHelper.registerKeyBinding(
				new KeyMapping("key.levoracosmetics.menu", InputConstants.KEY_K, category));
		KeyMapping emoteKey = KeyBindingHelper.registerKeyBinding(
				new KeyMapping("key.levoracosmetics.emotes", InputConstants.KEY_B, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (menuKey.consumeClick()) {
				client.setScreen(new CosmeticsScreen(null));
			}
			while (emoteKey.consumeClick()) {
				if (client.player != null) client.setScreen(new EmoteWheelScreen());
			}
			EmoteManager.tick(client);
			Points.tick(client);
		});
	}
}
