package spendcounter.client.duel;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.BreezeWindCharge;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.WindCharge;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import spendcounter.SpendConfig;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class DuelTracker {
	private static final EquipmentSlot[] TRACKED_SLOTS = {
			EquipmentSlot.HEAD,
			EquipmentSlot.CHEST,
			EquipmentSlot.LEGS,
			EquipmentSlot.FEET,
			EquipmentSlot.MAINHAND,
			EquipmentSlot.OFFHAND
	};

	private static final OpponentStats STATS = new OpponentStats();
	private static final Set<Integer> SEEN_PROJECTILES = new HashSet<>();
	private static final Set<BlockPos> SEEN_WEBS = new HashSet<>();

	private static boolean hadKit;
	private static boolean localWasDead;
	private static boolean opponentSnapshotted;
	private static ItemStack lastMain = ItemStack.EMPTY;
	private static ItemStack lastOff = ItemStack.EMPTY;
	private static boolean opponentWasUsingPotion;
	private static boolean opponentWasEatingGapple;
	private static UUID lockedOpponent;

	private DuelTracker() {
	}

	public static OpponentStats stats() {
		return STATS;
	}

	public static void tick(Minecraft minecraft) {
		LocalPlayer local = minecraft.player;
		ClientLevel level = minecraft.level;
		if (local == null || level == null) {
			return;
		}

		boolean localDead = local.isDeadOrDying() || local.getHealth() <= 0.0F;
		if (localDead) {
			if (!localWasDead) {
				reset("death");
			}
			localWasDead = true;
			return;
		}
		localWasDead = false;

		boolean hasKit = KitSnapshot.hasDuelKit(local);
		if (hasKit && !hadKit) {
			startDuel(local, level);
		}
		hadKit = hasKit;

		if (!STATS.active) {
			return;
		}

		Player opponent = findOpponent(local, level);
		if (opponent == null) {
			return;
		}

		STATS.opponentId = opponent.getUUID();
		STATS.opponentName = opponent.getGameProfile().name();

		if (!opponentSnapshotted) {
			snapshotOpponent(opponent, level);
		}

		if (opponent.isDeadOrDying() || opponent.getHealth() <= 0.0F) {
			reset("kill");
			return;
		}

		trackProjectiles(level, opponent);
		trackHands(opponent);
		trackConsumables(opponent);
		trackCobwebs(level, opponent);
		trackPotions(opponent);
		trackDurability(opponent);
	}

	public static void onAttack(Entity target) {
		if (target instanceof Player player && STATS.active) {
			lockedOpponent = player.getUUID();
			STATS.opponentId = lockedOpponent;
			STATS.opponentName = player.getGameProfile().name();
		}
	}

	public static void reset(String reason) {
		STATS.reset(reason);
		SEEN_PROJECTILES.clear();
		SEEN_WEBS.clear();
		lastMain = ItemStack.EMPTY;
		lastOff = ItemStack.EMPTY;
		opponentWasUsingPotion = false;
		opponentWasEatingGapple = false;
		lockedOpponent = null;
		opponentSnapshotted = false;
		hadKit = false;
	}

	public static void clearWorld() {
		reset("disconnect");
		localWasDead = false;
	}

	private static void startDuel(LocalPlayer local, ClientLevel level) {
		reset("kit");
		STATS.kitStart.putAll(KitSnapshot.capture(local));
		STATS.active = true;
		STATS.lastResetReason = "";
		hadKit = true;
		Player opponent = findNearest(local, level);
		if (opponent != null) {
			lockedOpponent = opponent.getUUID();
			STATS.opponentId = lockedOpponent;
			STATS.opponentName = opponent.getGameProfile().name();
			snapshotOpponent(opponent, level);
		}
		SpendConfig.get().hudVisible = true;
	}

	private static void snapshotOpponent(Player opponent, ClientLevel level) {
		lastMain = opponent.getMainHandItem().copy();
		lastOff = opponent.getOffhandItem().copy();
		snapshotDurability(opponent);
		snapshotExistingProjectiles(level);
		snapshotExistingWebs(level, opponent);
		snapshotExistingEffects(opponent);
		opponentSnapshotted = true;
	}

	private static Player findOpponent(LocalPlayer local, ClientLevel level) {
		if (lockedOpponent != null) {
			for (Player player : level.players()) {
				if (player.getUUID().equals(lockedOpponent) && player != local) {
					return player;
				}
			}
		}
		Player nearest = findNearest(local, level);
		if (nearest != null) {
			lockedOpponent = nearest.getUUID();
		}
		return nearest;
	}

	private static Player findNearest(LocalPlayer local, ClientLevel level) {
		Player nearest = null;
		double best = 48.0 * 48.0;
		for (Player player : level.players()) {
			if (player == local || player.isSpectator()) {
				continue;
			}
			double distance = local.distanceToSqr(player);
			if (distance < best) {
				best = distance;
				nearest = player;
			}
		}
		return nearest;
	}

	private static void trackProjectiles(ClientLevel level, Player opponent) {
		for (Entity entity : level.entitiesForRendering()) {
			if (!(entity instanceof Projectile projectile) || !SEEN_PROJECTILES.add(entity.getId())) {
				continue;
			}
			Entity owner = projectile.getOwner();
			if (owner != opponent) {
				continue;
			}
			if (projectile instanceof ThrownEnderpearl) {
				STATS.addSpent(Items.ENDER_PEARL, 1);
			} else if (projectile instanceof WindCharge && !(projectile instanceof BreezeWindCharge)) {
				STATS.addSpent(Items.WIND_CHARGE, 1);
			} else if (projectile instanceof AbstractThrownPotion thrownPotion) {
				ItemStack stack = thrownPotion.getItem();
				STATS.addSpent(stack.isEmpty() ? Items.SPLASH_POTION : stack.getItem(), 1);
			}
		}
	}

	private static void snapshotExistingProjectiles(ClientLevel level) {
		for (Entity entity : level.entitiesForRendering()) {
			if (entity instanceof Projectile) {
				SEEN_PROJECTILES.add(entity.getId());
			}
		}
	}

	private static void trackHands(Player opponent) {
		countHandDrop(lastMain, opponent.getMainHandItem());
		countHandDrop(lastOff, opponent.getOffhandItem());
		lastMain = opponent.getMainHandItem().copy();
		lastOff = opponent.getOffhandItem().copy();
	}

	private static void countHandDrop(ItemStack previous, ItemStack current) {
		if (previous.isEmpty()) {
			return;
		}
		Item item = previous.getItem();
		if (!isCountedHandItem(item) || countedByWorld(item)) {
			return;
		}
		if (current.is(item)) {
			int dropped = previous.getCount() - current.getCount();
			if (dropped > 0) {
				STATS.addSpent(item, dropped);
			}
		}
	}

	private static boolean isCountedHandItem(Item item) {
		return item == Items.COBWEB
				|| item == Items.GOLDEN_APPLE
				|| item == Items.ENCHANTED_GOLDEN_APPLE
				|| item == Items.TOTEM_OF_UNDYING
				|| item == Items.POTION
				|| item == Items.ENDER_PEARL
				|| item == Items.WIND_CHARGE;
	}

	private static boolean countedByWorld(Item item) {
		return item == Items.ENDER_PEARL
				|| item == Items.WIND_CHARGE
				|| item == Items.COBWEB
				|| item == Items.POTION
				|| item == Items.GOLDEN_APPLE
				|| item == Items.ENCHANTED_GOLDEN_APPLE;
	}

	private static void trackConsumables(Player opponent) {
		boolean usingPotion = opponent.isUsingItem()
				&& opponent.getUseItem().is(Items.POTION);
		if (opponentWasUsingPotion && !usingPotion) {
			STATS.addSpent(Items.POTION, 1);
		}
		opponentWasUsingPotion = usingPotion;

		boolean eatingGapple = opponent.isUsingItem() && isGapple(opponent.getUseItem());
		if (opponentWasEatingGapple && !eatingGapple) {
			ItemStack used = lastMain.isEmpty() ? lastOff : lastMain;
			if (isGapple(used)) {
				STATS.addSpent(used.getItem(), 1);
			} else if (isGapple(opponent.getMainHandItem())) {
				STATS.addSpent(opponent.getMainHandItem().getItem(), 1);
			} else if (isGapple(opponent.getOffhandItem())) {
				STATS.addSpent(opponent.getOffhandItem().getItem(), 1);
			} else {
				STATS.addSpent(Items.GOLDEN_APPLE, 1);
			}
		}
		opponentWasEatingGapple = eatingGapple;
	}

	private static boolean isGapple(ItemStack stack) {
		return stack.is(Items.GOLDEN_APPLE) || stack.is(Items.ENCHANTED_GOLDEN_APPLE);
	}

	private static void trackCobwebs(ClientLevel level, Player opponent) {
		boolean holdingWeb = opponent.getMainHandItem().is(Items.COBWEB)
				|| opponent.getOffhandItem().is(Items.COBWEB)
				|| lastMain.is(Items.COBWEB)
				|| lastOff.is(Items.COBWEB);
		BlockPos center = opponent.blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-6, -3, -6), center.offset(6, 3, 6))) {
			if (!level.getBlockState(pos).is(Blocks.COBWEB)) {
				continue;
			}
			BlockPos immutable = pos.immutable();
			if (SEEN_WEBS.add(immutable) && holdingWeb) {
				STATS.addSpent(Items.COBWEB, 1);
			}
		}
	}

	private static void snapshotExistingWebs(ClientLevel level, Player opponent) {
		BlockPos center = opponent.blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-10, -5, -10), center.offset(10, 5, 10))) {
			if (level.getBlockState(pos).is(Blocks.COBWEB)) {
				SEEN_WEBS.add(pos.immutable());
			}
		}
	}

	private static void snapshotExistingEffects(Player opponent) {
		for (Holder<MobEffect> effect : OpponentStats.trackedEffects()) {
			OpponentStats.PotionTrack track = STATS.potions.computeIfAbsent(effect, ignored -> new OpponentStats.PotionTrack());
			MobEffectInstance instance = opponent.getEffect(effect);
			if (instance == null) {
				continue;
			}
			track.active = true;
			track.seenAtStart = true;
			track.lastDuration = instance.getDuration();
			track.lastAmplifier = instance.getAmplifier();
		}
	}

	private static void trackPotions(Player opponent) {
		for (Holder<MobEffect> effect : OpponentStats.trackedEffects()) {
			OpponentStats.PotionTrack track = STATS.potions.computeIfAbsent(effect, ignored -> new OpponentStats.PotionTrack());
			MobEffectInstance instance = opponent.getEffect(effect);
			if (instance == null) {
				track.active = false;
				track.lastDuration = 0;
				continue;
			}

			int duration = instance.getDuration();
			if (!track.active || duration > track.lastDuration + 20) {
				track.drinks++;
			}
			track.active = true;
			track.lastDuration = duration;
			track.lastAmplifier = instance.getAmplifier();
			track.uptimeTicks++;
		}
	}

	private static void snapshotDurability(Player opponent) {
		for (EquipmentSlot slot : TRACKED_SLOTS) {
			updateDurabilitySlot(opponent.getItemBySlot(slot), slot, true);
		}
	}

	private static void trackDurability(Player opponent) {
		for (EquipmentSlot slot : TRACKED_SLOTS) {
			updateDurabilitySlot(opponent.getItemBySlot(slot), slot, false);
		}
	}

	private static void updateDurabilitySlot(ItemStack stack, EquipmentSlot slot, boolean snapshotOnly) {
		OpponentStats.DurabilityTrack track = STATS.durability.computeIfAbsent(slot, ignored -> new OpponentStats.DurabilityTrack());
		if (stack.isEmpty() || !stack.isDamageableItem()) {
			track.present = false;
			track.item = null;
			track.lastDamage = 0;
			track.maxDamage = 0;
			return;
		}

		int damage = stack.getDamageValue();
		if (!snapshotOnly && track.present && track.item == stack.getItem() && damage > track.lastDamage) {
			STATS.durabilitySpent += damage - track.lastDamage;
		}

		track.present = true;
		track.item = stack.getItem();
		track.lastDamage = damage;
		track.maxDamage = stack.getMaxDamage();
	}

	public static String formatPotionEstimate(OpponentStats.PotionTrack track) {
		double byTime = track.uptimeTicks / (double) OpponentStats.BASE_POTION_TICKS;
		double estimate = byTime > 0.0D ? byTime : track.drinks;
		return String.format("%.1f", estimate);
	}

	public static String formatDuration(int ticks) {
		int totalSeconds = Math.max(0, ticks / 20);
		int minutes = totalSeconds / 60;
		int seconds = totalSeconds % 60;
		return minutes + ":" + (seconds < 10 ? "0" : "") + seconds;
	}

	public static int remainingDurability(Player opponent, EquipmentSlot slot) {
		ItemStack stack = opponent.getItemBySlot(slot);
		if (stack.isEmpty() || !stack.isDamageableItem()) {
			return 0;
		}
		return Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
	}

	public static int visibleRemainingDurability() {
		int total = 0;
		for (OpponentStats.DurabilityTrack track : STATS.durability.values()) {
			if (track.present && track.maxDamage > 0) {
				total += Math.max(0, track.maxDamage - track.lastDamage);
			}
		}
		return total;
	}
}
