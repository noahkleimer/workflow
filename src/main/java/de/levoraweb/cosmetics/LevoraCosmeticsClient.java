package de.levoraweb.cosmetics;

import com.mojang.blaze3d.platform.InputConstants;
import de.levoraweb.cosmetics.cosmetic.EmoteManager;
import de.levoraweb.cosmetics.screen.CosmeticsScreen;
import de.levoraweb.cosmetics.screen.EmoteWheelScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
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
		KeyMapping menuKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.levoracosmetics.menu", InputConstants.Type.KEYSYM, InputConstants.KEY_K, category));
		KeyMapping emoteKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping("key.levoracosmetics.emotes", InputConstants.Type.KEYSYM, InputConstants.KEY_B, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (menuKey.consumeClick()) {
				client.gui.setScreen(new CosmeticsScreen(null));
			}
			while (emoteKey.consumeClick()) {
				if (client.player != null) client.gui.setScreen(new EmoteWheelScreen());
			}
			EmoteManager.tick(client);
		});
	}
}
