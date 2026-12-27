package spendcounter.stats;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SpendStatsSavedData extends SavedData {
	private static final Codec<SpendStatsSavedData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.unboundedMap(Codec.STRING, PlayerSpendRecord.CODEC)
					.optionalFieldOf("players", Map.of())
					.forGetter(SpendStatsSavedData::serializedPlayers)
	).apply(instance, SpendStatsSavedData::fromSerialized));

	public static final SavedDataType<SpendStatsSavedData> TYPE = new SavedDataType<>(
			"spendcounter_stats",
			SpendStatsSavedData::new,
			CODEC,
			DataFixTypes.SAVED_DATA_COMMAND_STORAGE
	);

	private final Map<UUID, PlayerSpendRecord> players = new HashMap<>();

	public SpendStatsSavedData() {
	}

	public static SpendStatsSavedData get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(TYPE);
	}

	public PlayerSpendRecord recordFor(UUID uuid, String name) {
		PlayerSpendRecord record = players.computeIfAbsent(uuid, ignored -> new PlayerSpendRecord());
		if (name != null && !name.isBlank()) {
			record.setName(name);
		}
		return record;
	}

	public PlayerSpendRecord find(UUID uuid) {
		return players.get(uuid);
	}

	public Map<UUID, PlayerSpendRecord> players() {
		return players;
	}

	private Map<String, PlayerSpendRecord> serializedPlayers() {
		Map<String, PlayerSpendRecord> serialized = new HashMap<>();
		players.forEach((uuid, record) -> serialized.put(uuid.toString(), record));
		return serialized;
	}

	private static SpendStatsSavedData fromSerialized(Map<String, PlayerSpendRecord> serialized) {
		SpendStatsSavedData data = new SpendStatsSavedData();
		serialized.forEach((key, record) -> {
			try {
				data.players.put(UUID.fromString(key), record);
			} catch (IllegalArgumentException ignored) {
			}
		});
		return data;
	}
}
