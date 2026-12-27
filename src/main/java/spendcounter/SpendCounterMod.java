package spendcounter;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import spendcounter.command.SpendCommands;
import spendcounter.network.StatsSyncPayload;
import spendcounter.stats.SpendTracker;

public class SpendCounterMod implements ModInitializer {
	public static final String MOD_ID = "spendcounter";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		SpendConfig.load();
		PayloadTypeRegistry.playS2C().register(StatsSyncPayload.TYPE, StatsSyncPayload.CODEC);
		CommandRegistrationCallback.EVENT.register(SpendCommands::register);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayer player = handler.getPlayer();
			SpendTracker.startSession(player);
			SpendTracker.sync(player);
		});
		LOGGER.info("Spend Counter is ready");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
