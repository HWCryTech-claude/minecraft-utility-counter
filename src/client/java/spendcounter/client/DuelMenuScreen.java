package spendcounter.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EquipmentSlot;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import spendcounter.SpendConfig;
import spendcounter.client.duel.DuelTracker;
import spendcounter.client.duel.KitSnapshot;
import spendcounter.client.duel.OpponentStats;

public class DuelMenuScreen extends Screen {
	private static final int PANEL_WIDTH = 250;
	private static final EquipmentSlot[] ARMOR_SLOTS = {
			EquipmentSlot.HEAD,
			EquipmentSlot.CHEST,
			EquipmentSlot.LEGS,
			EquipmentSlot.FEET,
			EquipmentSlot.MAINHAND,
			EquipmentSlot.OFFHAND
	};

	private boolean draggingHud;
	private boolean draggingPanel;
	private int dragOffsetX;
	private int dragOffsetY;
	private int panelX = 16;
	private int panelY = 48;

	public DuelMenuScreen() {
		super(Component.translatable("spendcounter.menu.title"));
	}

	@Override
	protected void init() {
		int center = this.width / 2;
		this.addRenderableWidget(Button.builder(Component.translatable("spendcounter.menu.reset"), button -> {
			DuelTracker.reset("bind");
		}).bounds(center - 154, this.height - 36, 100, 20).build());
		this.addRenderableWidget(Button.builder(Component.translatable("spendcounter.menu.toggle"), button -> {
			SpendConfig.get().hudVisible = !SpendConfig.get().hudVisible;
			SpendConfig.save();
		}).bounds(center - 50, this.height - 36, 100, 20).build());
		this.addRenderableWidget(Button.builder(Component.translatable("spendcounter.menu.close"), button -> this.onClose())
				.bounds(center + 54, this.height - 36, 100, 20).build());
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);
		drawPanel(graphics);
		SpendHud.draw(graphics, this.minecraft, true);
	}

	private void drawPanel(GuiGraphics graphics) {
		OpponentStats stats = DuelTracker.stats();
		int height = panelHeight(stats);
		graphics.fill(this.panelX, this.panelY, this.panelX + PANEL_WIDTH, this.panelY + height, 0xDD101820);
		graphics.fill(this.panelX, this.panelY, this.panelX + PANEL_WIDTH, this.panelY + 1, 0xFFE8C872);

		int x = this.panelX + 8;
		int y = this.panelY + 6;
		graphics.drawString(this.font, this.title, x, y, 0xFFE8C872, true);
		y += 12;
		graphics.drawString(this.font, Component.translatable("spendcounter.menu.hint"), x, y, 0xFFB0B8C4, true);
		y += 14;

		if (!stats.active) {
			graphics.drawString(this.font, Component.translatable("spendcounter.hud.wait_kit"), x, y, 0xFFFFFFFF, true);
			y += 12;
			if (!stats.lastResetReason.isBlank()) {
				graphics.drawString(
						this.font,
						Component.translatable("spendcounter.hud.reset." + stats.lastResetReason),
						x,
						y,
						0xFF8A93A0,
						true
				);
			}
			return;
		}

		String opponent = stats.opponentName.isBlank()
				? Component.translatable("spendcounter.hud.no_opponent").getString()
				: stats.opponentName;
		graphics.drawString(this.font, Component.translatable("spendcounter.menu.opponent", opponent), x, y, 0xFFFFFFFF, true);
		y += 12;
		graphics.drawString(this.font, Component.translatable("spendcounter.menu.equal_kit"), x, y, 0xFFB0B8C4, true);
		y += 14;

		for (Item item : KitSnapshot.KIT_ITEMS) {
			if (stats.kit(item) <= 0 && stats.spent(item) <= 0) {
				continue;
			}
			Component name = new ItemStack(item).getHoverName();
			String line = name.getString() + ": " + stats.spent(item) + " / ~" + stats.kit(item)
					+ "  (" + Component.translatable("spendcounter.menu.left", stats.remainingEstimate(item)).getString() + ")";
			graphics.drawString(this.font, line, x, y, 0xFFFFFFFF, true);
			y += 11;
		}

		y += 4;
		graphics.drawString(
				this.font,
				Component.translatable("spendcounter.menu.durability", stats.durabilitySpent, DuelTracker.visibleRemainingDurability()),
				x,
				y,
				0xFFFFC48A,
				true
		);
		y += 12;
		for (EquipmentSlot slot : ARMOR_SLOTS) {
			OpponentStats.DurabilityTrack track = stats.durability.get(slot);
			if (track == null || !track.present || track.item == null) {
				continue;
			}
			int remaining = Math.max(0, track.maxDamage - track.lastDamage);
			String line = new ItemStack(track.item).getHoverName().getString() + ": " + remaining + " / " + track.maxDamage;
			graphics.drawString(this.font, line, x, y, 0xFFFFE0B8, true);
			y += 11;
		}

		y += 4;
		graphics.drawString(this.font, Component.translatable("spendcounter.menu.buffs"), x, y, 0xFFB8F2C8, true);
		y += 12;
		boolean anyBuff = false;
		for (Holder<MobEffect> effect : OpponentStats.trackedEffects()) {
			OpponentStats.PotionTrack track = stats.potions.get(effect);
			if (track == null || track.uptimeTicks <= 0) {
				continue;
			}
			anyBuff = true;
			String line = effect.value().getDisplayName().getString()
					+ " "
					+ DuelTracker.formatDuration(track.lastDuration)
					+ "  ~"
					+ DuelTracker.formatPotionEstimate(track)
					+ " "
					+ Component.translatable("spendcounter.hud.pots").getString()
					+ "  "
					+ Component.translatable("spendcounter.menu.base_potion").getString();
			graphics.drawString(this.font, line, x, y, 0xFFB8F2C8, true);
			y += 11;
		}
		if (!anyBuff) {
			graphics.drawString(this.font, Component.translatable("spendcounter.menu.no_buffs"), x, y, 0xFF8A93A0, true);
		}
	}

	private int panelHeight(OpponentStats stats) {
		if (!stats.active) {
			return 64;
		}
		int rows = 8;
		for (Item item : KitSnapshot.KIT_ITEMS) {
			if (stats.kit(item) > 0 || stats.spent(item) > 0) {
				rows++;
			}
		}
		for (EquipmentSlot slot : ARMOR_SLOTS) {
			OpponentStats.DurabilityTrack track = stats.durability.get(slot);
			if (track != null && track.present) {
				rows++;
			}
		}
		int buffs = 0;
		for (Holder<MobEffect> effect : OpponentStats.trackedEffects()) {
			OpponentStats.PotionTrack track = stats.potions.get(effect);
			if (track != null && track.uptimeTicks > 0) {
				buffs++;
			}
		}
		rows += Math.max(1, buffs) + 2;
		return 20 + rows * 12;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
		if (event.button() == 0 && SpendHud.contains(this.minecraft, event.x(), event.y())) {
			this.draggingHud = true;
			this.dragOffsetX = (int) event.x() - SpendHud.resolveX(this.minecraft);
			this.dragOffsetY = (int) event.y() - SpendHud.resolveY(this.minecraft);
			return true;
		}
		if (event.button() == 0 && containsPanel(event.x(), event.y())) {
			this.draggingPanel = true;
			this.dragOffsetX = (int) event.x() - this.panelX;
			this.dragOffsetY = (int) event.y() - this.panelY;
			return true;
		}
		return super.mouseClicked(event, doubled);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double offsetX, double offsetY) {
		if (this.draggingHud) {
			SpendConfig config = SpendConfig.get();
			config.hudX = clamp((int) event.x() - this.dragOffsetX, 0, this.width - SpendHud.WIDTH);
			config.hudY = clamp((int) event.y() - this.dragOffsetY, 0, this.height - SpendHud.height());
			return true;
		}
		if (this.draggingPanel) {
			this.panelX = clamp((int) event.x() - this.dragOffsetX, 0, this.width - PANEL_WIDTH);
			this.panelY = clamp((int) event.y() - this.dragOffsetY, 0, this.height - 40);
			return true;
		}
		return super.mouseDragged(event, offsetX, offsetY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (this.draggingHud) {
			this.draggingHud = false;
			SpendConfig.save();
			return true;
		}
		if (this.draggingPanel) {
			this.draggingPanel = false;
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == InputConstants.KEY_K) {
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private boolean containsPanel(double mouseX, double mouseY) {
		int height = panelHeight(DuelTracker.stats());
		return mouseX >= this.panelX && mouseX <= this.panelX + PANEL_WIDTH
				&& mouseY >= this.panelY && mouseY <= this.panelY + height;
	}

	private static int clamp(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}
}
