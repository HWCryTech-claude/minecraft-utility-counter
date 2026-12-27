package spendcounter.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import spendcounter.SpendCounterMod;
import spendcounter.network.StatsSyncPayload;

public class SpendCounterClient implements ClientModInitializer {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(SpendCounterMod.id("main"));
	private static KeyMapping toggleHud;

	@Override
	public void onInitializeClient() {
		toggleHud = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.spendcounter.toggle_hud",
				InputConstants.Type.KEYSYM,
				InputConstants.KEY_H,
				CATEGORY
		));

		ClientPlayNetworking.registerGlobalReceiver(StatsSyncPayload.TYPE, (payload, context) ->
				ClientSpendStats.update(payload.session(), payload.totals()));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientSpendStats.clear());

		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, SpendCounterMod.id("hud"), SpendHud::render);

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (toggleHud.consumeClick()) {
				ClientSpendStats.toggleHud();
			}
		});
	}
}
