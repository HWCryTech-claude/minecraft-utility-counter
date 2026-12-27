package spendcounter.stats;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import spendcounter.SpendConfig;
import spendcounter.network.StatsSyncPayload;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class SpendTracker {
	private static final Map<UUID, Map<String, Integer>> SESSIONS = new ConcurrentHashMap<>();

	private SpendTracker() {
	}

	public static void startSession(ServerPlayer player) {
		SESSIONS.put(player.getUUID(), new ConcurrentHashMap<>());
		SpendStatsSavedData.get(player.level().getServer()).recordFor(player.getUUID(), player.getGameProfile().name());
		SpendStatsSavedData.get(player.level().getServer()).setDirty();
	}

	public static void record(ServerPlayer player, Item item, int amount) {
		if (amount <= 0 || player.hasInfiniteMaterials() || player.isSpectator()) {
			return;
		}
		if (!SpendConfig.get().shouldTrack(item)) {
			return;
		}

		Identifier id = BuiltInRegistries.ITEM.getKey(item);
		String itemId = id.toString();
		sessionOf(player.getUUID()).merge(itemId, amount, Integer::sum);

		SpendStatsSavedData data = SpendStatsSavedData.get(player.level().getServer());
		PlayerSpendRecord record = data.recordFor(player.getUUID(), player.getGameProfile().name());
		record.add(itemId, amount);
		data.setDirty();
		sync(player);
	}

	public static Map<String, Integer> sessionOf(UUID uuid) {
		return SESSIONS.computeIfAbsent(uuid, ignored -> new ConcurrentHashMap<>());
	}

	public static Map<String, Integer> totalsOf(ServerPlayer player) {
		PlayerSpendRecord record = SpendStatsSavedData.get(player.level().getServer()).find(player.getUUID());
		return record == null ? Map.of() : Map.copyOf(record.counts());
	}

	public static void resetSession(ServerPlayer player) {
		SESSIONS.put(player.getUUID(), new ConcurrentHashMap<>());
		sync(player);
	}

	public static void resetTotals(ServerPlayer player) {
		SpendStatsSavedData data = SpendStatsSavedData.get(player.level().getServer());
		PlayerSpendRecord record = data.recordFor(player.getUUID(), player.getGameProfile().name());
		record.clear();
		data.setDirty();
		sync(player);
	}

	public static void sync(ServerPlayer player) {
		if (!ServerPlayNetworking.canSend(player, StatsSyncPayload.TYPE)) {
			return;
		}
		ServerPlayNetworking.send(player, new StatsSyncPayload(
				new HashMap<>(sessionOf(player.getUUID())),
				new HashMap<>(totalsOf(player))
		));
	}
}
