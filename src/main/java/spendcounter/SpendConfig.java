package spendcounter;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class SpendConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final List<String> DEFAULT_FEATURED = List.of(
			"minecraft:wind_charge",
			"minecraft:cobweb",
			"minecraft:ender_pearl"
	);

	private static SpendConfig instance = defaults();

	public boolean trackAllItems = true;
	public List<String> featuredItems = new ArrayList<>(DEFAULT_FEATURED);
	public List<String> extraTrackedItems = new ArrayList<>();
	public int hudX = -1;
	public int hudY = 8;
	public boolean hudVisible = true;

	private SpendConfig() {
	}

	public static SpendConfig get() {
		return instance;
	}

	public static void load() {
		Path path = configPath();
		if (!Files.exists(path)) {
			instance = defaults();
			save();
			return;
		}

		try (Reader reader = Files.newBufferedReader(path)) {
			SpendConfig loaded = GSON.fromJson(reader, SpendConfig.class);
			instance = loaded == null ? defaults() : loaded.normalized();
		} catch (IOException | JsonSyntaxException exception) {
			SpendCounterMod.LOGGER.warn("Could not read {}, using defaults", path, exception);
			instance = defaults();
		}
	}

	public static void save() {
		Path path = configPath();
		try {
			Files.createDirectories(path.getParent());
			try (Writer writer = Files.newBufferedWriter(path)) {
				GSON.toJson(instance, writer);
			}
		} catch (IOException exception) {
			SpendCounterMod.LOGGER.warn("Could not write {}", path, exception);
		}
	}

	public boolean shouldTrack(Item item) {
		if (item == Items.AIR) {
			return false;
		}
		if (trackAllItems) {
			return true;
		}
		Identifier id = BuiltInRegistries.ITEM.getKey(item);
		return featuredItems.contains(id.toString()) || extraTrackedItems.contains(id.toString());
	}

	public List<Identifier> featuredIds() {
		List<Identifier> ids = new ArrayList<>();
		for (String raw : featuredItems) {
			Identifier id = Identifier.tryParse(raw);
			if (id != null) {
				ids.add(id);
			}
		}
		return ids;
	}

	public Set<String> knownItemIds() {
		Set<String> ids = new LinkedHashSet<>(featuredItems);
		ids.addAll(extraTrackedItems);
		return ids;
	}

	private SpendConfig normalized() {
		if (featuredItems == null || featuredItems.isEmpty()) {
			featuredItems = new ArrayList<>(DEFAULT_FEATURED);
		}
		if (extraTrackedItems == null) {
			extraTrackedItems = new ArrayList<>();
		}
		if (hudY < 0) {
			hudY = 8;
		}
		return this;
	}

	private static SpendConfig defaults() {
		return new SpendConfig();
	}

	private static Path configPath() {
		return FabricLoader.getInstance().getConfigDir().resolve("spendcounter.json");
	}
}
