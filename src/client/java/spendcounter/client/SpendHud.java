package spendcounter.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import spendcounter.SpendConfig;

public final class SpendHud {
	private SpendHud() {
	}

	public static void render(GuiGraphics graphics, DeltaTracker tickCounter) {
		Minecraft minecraft = Minecraft.getInstance();
		if (!ClientSpendStats.hudVisible() || minecraft.player == null || minecraft.options.hideGui) {
			return;
		}

		int x = 8;
		int y = 8;
		int lineHeight = 12;
		int width = 148;
		int rows = SpendConfig.get().featuredIds().size();
		int height = 16 + rows * lineHeight;

		graphics.fill(x - 4, y - 4, x + width, y + height, 0x88000000);
		graphics.drawString(minecraft.font, Component.translatable("spendcounter.hud.title"), x, y, 0xFFE8C872, true);

		int rowY = y + 14;
		for (Identifier id : SpendConfig.get().featuredIds()) {
			Item item = BuiltInRegistries.ITEM.getValue(id);
			Component name = item == null ? Component.literal(id.getPath()) : new ItemStack(item).getHoverName();
			int session = ClientSpendStats.session(id.toString());
			int total = ClientSpendStats.total(id.toString());
			graphics.drawString(minecraft.font, name, x, rowY, 0xFFFFFFFF, true);
			String counts = session + " / " + total;
			int countsWidth = minecraft.font.width(counts);
			graphics.drawString(minecraft.font, counts, x + width - 8 - countsWidth, rowY, 0xFFB8F2C8, true);
			rowY += lineHeight;
		}
	}
}
