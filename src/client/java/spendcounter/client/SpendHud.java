package spendcounter.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import spendcounter.SpendConfig;
import spendcounter.client.duel.DuelTracker;
import spendcounter.client.duel.OpponentStats;

public final class SpendHud {
	public static final int WIDTH = 196;

	private SpendHud() {
	}

	public static void render(GuiGraphics graphics, DeltaTracker tickCounter) {
		Minecraft minecraft = Minecraft.getInstance();
		if (!SpendConfig.get().hudVisible || minecraft.player == null || minecraft.options.hideGui) {
			return;
		}
		if (minecraft.screen instanceof DuelMenuScreen) {
			return;
		}
		draw(graphics, minecraft, false);
	}

	public static void draw(GuiGraphics graphics, Minecraft minecraft, boolean editing) {
		int x = resolveX(minecraft);
		int y = resolveY(minecraft);
		int height = height();
		OpponentStats stats = DuelTracker.stats();

		graphics.fill(x, y, x + WIDTH, y + height, editing ? 0xCC101820 : 0x99000000);
		graphics.fill(x, y, x + WIDTH, y + 1, 0xFFE8C872);

		int textX = x + 6;
		int rowY = y + 5;
		graphics.drawString(minecraft.font, Component.translatable("spendcounter.hud.title"), textX, rowY, 0xFFE8C872, true);
		rowY += 11;

		if (!stats.active) {
			graphics.drawString(minecraft.font, Component.translatable("spendcounter.hud.wait_kit"), textX, rowY, 0xFFB0B8C4, true);
			if (!stats.lastResetReason.isBlank()) {
				rowY += 11;
				graphics.drawString(
						minecraft.font,
						Component.translatable("spendcounter.hud.reset." + stats.lastResetReason),
						textX,
						rowY,
						0xFF8A93A0,
						true
				);
			}
			return;
		}

		String opponent = stats.opponentName.isBlank()
				? Component.translatable("spendcounter.hud.no_opponent").getString()
				: stats.opponentName;
		graphics.drawString(minecraft.font, opponent, textX, rowY, 0xFFFFFFFF, true);
		rowY += 12;

		rowY = drawItem(graphics, minecraft, textX, rowY, Items.ENDER_PEARL, stats.spent(Items.ENDER_PEARL), stats.kit(Items.ENDER_PEARL));
		rowY = drawItem(graphics, minecraft, textX, rowY, Items.WIND_CHARGE, stats.spent(Items.WIND_CHARGE), stats.kit(Items.WIND_CHARGE));
		rowY = drawItem(graphics, minecraft, textX, rowY, Items.COBWEB, stats.spent(Items.COBWEB), stats.kit(Items.COBWEB));
		rowY = drawPotionLine(graphics, minecraft, textX, rowY, stats);
		if (stats.kit(Items.GOLDEN_APPLE) > 0 || stats.spent(Items.GOLDEN_APPLE) > 0) {
			rowY = drawItem(graphics, minecraft, textX, rowY, Items.GOLDEN_APPLE, stats.spent(Items.GOLDEN_APPLE), stats.kit(Items.GOLDEN_APPLE));
		}

		graphics.drawString(
				minecraft.font,
				Component.translatable("spendcounter.hud.durability", stats.durabilitySpent),
				textX,
				rowY,
				0xFFFFC48A,
				true
		);
		rowY += 11;

		for (Holder<MobEffect> effect : OpponentStats.trackedEffects()) {
			OpponentStats.PotionTrack track = stats.potions.get(effect);
			if (track == null || track.uptimeTicks <= 0) {
				continue;
			}
			String line = effect.value().getDisplayName().getString()
					+ " "
					+ DuelTracker.formatDuration(track.lastDuration)
					+ " ~"
					+ DuelTracker.formatPotionEstimate(track)
					+ " "
					+ Component.translatable("spendcounter.hud.pots").getString();
			graphics.drawString(minecraft.font, line, textX, rowY, 0xFFB8F2C8, true);
			rowY += 10;
		}
	}

	public static int height() {
		OpponentStats stats = DuelTracker.stats();
		if (!stats.active) {
			return stats.lastResetReason.isBlank() ? 36 : 48;
		}
		int rows = 8;
		if (stats.kit(Items.GOLDEN_APPLE) > 0 || stats.spent(Items.GOLDEN_APPLE) > 0) {
			rows++;
		}
		for (Holder<MobEffect> effect : OpponentStats.trackedEffects()) {
			OpponentStats.PotionTrack track = stats.potions.get(effect);
			if (track != null && track.uptimeTicks > 0) {
				rows++;
			}
		}
		return 16 + rows * 11;
	}

	public static int resolveX(Minecraft minecraft) {
		int configured = SpendConfig.get().hudX;
		if (configured < 0) {
			return minecraft.getWindow().getGuiScaledWidth() - WIDTH - 8;
		}
		return configured;
	}

	public static int resolveY(Minecraft minecraft) {
		return Math.max(4, SpendConfig.get().hudY);
	}

	public static boolean contains(Minecraft minecraft, double mouseX, double mouseY) {
		int x = resolveX(minecraft);
		int y = resolveY(minecraft);
		return mouseX >= x && mouseX <= x + WIDTH && mouseY >= y && mouseY <= y + height();
	}

	private static int drawPotionLine(GuiGraphics graphics, Minecraft minecraft, int x, int y, OpponentStats stats) {
		graphics.drawString(minecraft.font, Component.translatable("spendcounter.hud.potions"), x, y, 0xFFFFFFFF, true);
		String counts = stats.potionSpent() + " / ~" + stats.potionKit();
		int countsWidth = minecraft.font.width(counts);
		graphics.drawString(minecraft.font, counts, x + WIDTH - 14 - countsWidth, y, 0xFFB8F2C8, true);
		return y + 11;
	}

	private static int drawItem(GuiGraphics graphics, Minecraft minecraft, int x, int y, Item item, int spent, int kit) {
		Component name = new ItemStack(item).getHoverName();
		graphics.drawString(minecraft.font, name, x, y, 0xFFFFFFFF, true);
		String counts = spent + " / ~" + kit;
		int countsWidth = minecraft.font.width(counts);
		graphics.drawString(minecraft.font, counts, x + WIDTH - 14 - countsWidth, y, 0xFFB8F2C8, true);
		return y + 11;
	}
}
