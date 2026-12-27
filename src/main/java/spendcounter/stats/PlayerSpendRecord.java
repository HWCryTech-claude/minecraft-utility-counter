package spendcounter.stats;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.HashMap;
import java.util.Map;

public final class PlayerSpendRecord {
	public static final Codec<PlayerSpendRecord> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.STRING.optionalFieldOf("name", "").forGetter(record -> record.name),
			Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("counts", Map.of()).forGetter(record -> record.counts)
	).apply(instance, PlayerSpendRecord::new));

	private String name;
	private final Map<String, Integer> counts;

	public PlayerSpendRecord() {
		this("", Map.of());
	}

	public PlayerSpendRecord(String name, Map<String, Integer> counts) {
		this.name = name == null ? "" : name;
		this.counts = new HashMap<>(counts);
	}

	public String name() {
		return name;
	}

	public void setName(String name) {
		this.name = name == null ? "" : name;
	}

	public Map<String, Integer> counts() {
		return counts;
	}

	public int get(String itemId) {
		return counts.getOrDefault(itemId, 0);
	}

	public void add(String itemId, int amount) {
		if (amount <= 0) {
			return;
		}
		counts.merge(itemId, amount, Integer::sum);
	}

	public void clear() {
		counts.clear();
	}

	public boolean isEmpty() {
		return counts.isEmpty();
	}
}
