package spendcounter.client.duel;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.LinkedHashMap;
import java.util.Map;

public final class KitSnapshot {
	public static final Item[] KIT_ITEMS = {
			Items.ENDER_PEARL,
			Items.WIND_CHARGE,
			Items.COBWEB,
			Items.POTION,
			Items.SPLASH_POTION,
			Items.LINGERING_POTION,
			Items.GOLDEN_APPLE,
			Items.ENCHANTED_GOLDEN_APPLE,
			Items.TOTEM_OF_UNDYING
	};

	private KitSnapshot() {
	}

	public static boolean hasDuelKit(Player player) {
		return count(player, Items.ENDER_PEARL) > 0
				|| count(player, Items.WIND_CHARGE) > 0
				|| count(player, Items.COBWEB) > 0;
	}

	public static Map<Item, Integer> capture(Player player) {
		Map<Item, Integer> counts = new LinkedHashMap<>();
		for (Item item : KIT_ITEMS) {
			counts.put(item, count(player, item));
		}
		return counts;
	}

	public static int count(Player player, Item item) {
		Inventory inventory = player.getInventory();
		int total = 0;
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (stack.is(item)) {
				total += stack.getCount();
			}
		}
		return total;
	}
}
