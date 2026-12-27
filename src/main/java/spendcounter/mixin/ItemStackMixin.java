package spendcounter.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import spendcounter.stats.SpendTracker;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
	@Unique
	private static final ThreadLocal<Snapshot> SPENDCOUNTER_SNAPSHOT = new ThreadLocal<>();

	@Inject(method = "consume", at = @At("HEAD"))
	private void spendcounter$beforeConsume(int amount, LivingEntity entity, CallbackInfo ci) {
		ItemStack self = (ItemStack) (Object) this;
		SPENDCOUNTER_SNAPSHOT.set(new Snapshot(self.getItem(), self.getCount(), entity));
	}

	@Inject(method = "consume", at = @At("RETURN"))
	private void spendcounter$afterConsume(int amount, LivingEntity entity, CallbackInfo ci) {
		Snapshot snapshot = SPENDCOUNTER_SNAPSHOT.get();
		SPENDCOUNTER_SNAPSHOT.remove();
		if (snapshot == null || !(snapshot.entity instanceof ServerPlayer player)) {
			return;
		}
		if (player.level().isClientSide()) {
			return;
		}

		ItemStack self = (ItemStack) (Object) this;
		int spent = snapshot.count - self.getCount();
		if (spent > 0) {
			SpendTracker.record(player, snapshot.item, spent);
		}
	}

	private record Snapshot(Item item, int count, LivingEntity entity) {
	}
}
