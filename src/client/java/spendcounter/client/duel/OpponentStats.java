package spendcounter.client.duel;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class OpponentStats {
	public static final int BASE_POTION_TICKS = 3600;

	public UUID opponentId;
	public String opponentName = "";
	public final Map<Item, Integer> kitStart = new LinkedHashMap<>();
	public final Map<Item, Integer> spent = new LinkedHashMap<>();
	public final Map<Holder<MobEffect>, PotionTrack> potions = new LinkedHashMap<>();
	public final EnumMap<EquipmentSlot, DurabilityTrack> durability = new EnumMap<>(EquipmentSlot.class);
	public int durabilitySpent;
	public boolean active;
	public String lastResetReason = "";

	public int spent(Item item) {
		return spent.getOrDefault(item, 0);
	}

	public int kit(Item item) {
		return kitStart.getOrDefault(item, 0);
	}

	public int remainingEstimate(Item item) {
		return Math.max(0, kit(item) - spent(item));
	}

	public int potionSpent() {
		return spent(Items.POTION) + spent(Items.SPLASH_POTION) + spent(Items.LINGERING_POTION);
	}

	public int potionKit() {
		return kit(Items.POTION) + kit(Items.SPLASH_POTION) + kit(Items.LINGERING_POTION);
	}

	public void addSpent(Item item, int amount) {
		if (amount <= 0) {
			return;
		}
		spent.merge(item, amount, Integer::sum);
	}

	public void reset(String reason) {
		opponentId = null;
		opponentName = "";
		kitStart.clear();
		spent.clear();
		potions.clear();
		durability.clear();
		durabilitySpent = 0;
		active = false;
		lastResetReason = reason;
	}

	public static final class PotionTrack {
		public int drinks;
		public int uptimeTicks;
		public int lastDuration;
		public int lastAmplifier;
		public boolean active;
		public boolean seenAtStart;
	}

	public static final class DurabilityTrack {
		public Item item;
		public int lastDamage;
		public int maxDamage;
		public boolean present;
	}

	public static List<Holder<MobEffect>> trackedEffects() {
		return List.of(
				MobEffects.STRENGTH,
				MobEffects.SPEED,
				MobEffects.FIRE_RESISTANCE,
				MobEffects.REGENERATION,
				MobEffects.RESISTANCE
		);
	}

	public static boolean isPotionItem(ItemStack stack) {
		return stack.is(Items.POTION)
				|| stack.is(Items.SPLASH_POTION)
				|| stack.is(Items.LINGERING_POTION);
	}
}
