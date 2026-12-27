package spendcounter.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.InteractionResult;
import spendcounter.SpendConfig;
import spendcounter.SpendCounterMod;
import spendcounter.client.duel.DuelTracker;
import spendcounter.network.StatsSyncPayload;

public class SpendCounterClient implements ClientModInitializer {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(SpendCounterMod.id("main"));
	private static KeyMapping toggleHud;
	private static KeyMapping resetTracker;
	private static KeyMapping openMenu;

	@Override
	public void onInitializeClient() {
		toggleHud = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.spendcounter.toggle_hud",
				InputConstants.Type.KEYSYM,
				InputConstants.KEY_H,
				CATEGORY
		));
		resetTracker = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.spendcounter.reset",
				InputConstants.Type.KEYSYM,
				InputConstants.KEY_J,
				CATEGORY
		));
		openMenu = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.spendcounter.menu",
				InputConstants.Type.KEYSYM,
				InputConstants.KEY_K,
				CATEGORY
		));

		ClientPlayNetworking.registerGlobalReceiver(StatsSyncPayload.TYPE, (payload, context) ->
				ClientSpendStats.update(payload.session(), payload.totals()));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			ClientSpendStats.clear();
			DuelTracker.clearWorld();
		});
		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, SpendCounterMod.id("hud"), SpendHud::render);

		AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
			if (world.isClientSide()) {
				DuelTracker.onAttack(entity);
			}
			return InteractionResult.PASS;
		});

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (toggleHud.consumeClick()) {
				SpendConfig config = SpendConfig.get();
				config.hudVisible = !config.hudVisible;
				SpendConfig.save();
			}
			while (resetTracker.consumeClick()) {
				DuelTracker.reset("bind");
			}
			while (openMenu.consumeClick()) {
				if (client.screen instanceof DuelMenuScreen) {
					client.setScreen(null);
				} else if (client.screen == null) {
					client.setScreen(new DuelMenuScreen());
				}
			}
			DuelTracker.tick(client);
		});
	}
}
