package de.levoraweb.cosmetics;

import com.mojang.blaze3d.platform.InputConstants;
import de.levoraweb.cosmetics.screen.CosmeticsScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class LevoraCosmeticsClient implements ClientModInitializer {
        public static final String MOD_ID = "levoracosmetics";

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
                KeyMapping menuKey = KeyMappingHelper.registerKeyMapping(
                                new KeyMapping("key.levoracosmetics.menu", InputConstants.KEY_K, category));

                ClientTickEvents.END_CLIENT_TICK.register(client -> {
                        try {
                                tick(client, menuKey);
                        } catch (Throwable e) {
                                if (!tickFailed) {
                                        tickFailed = true;
                                        System.err.println("[LevoraCosmetics] Fehler im Tick: " + e);
                                        e.printStackTrace();
                                }
                        }
                });
        }

        private static boolean tickFailed;

        private static void tick(net.minecraft.client.Minecraft client, KeyMapping menuKey) {
                while (menuKey.consumeClick()) {
                        client.gui.setScreen(new CosmeticsScreen(null));
                }
                Points.tick(client);
        }
}
