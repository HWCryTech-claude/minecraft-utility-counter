package spendcounter.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import spendcounter.SpendConfig;
import spendcounter.stats.PlayerSpendRecord;
import spendcounter.stats.SpendStatsSavedData;
import spendcounter.stats.SpendTracker;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class SpendCommands {
	private SpendCommands() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext registryAccess, Commands.CommandSelection environment) {
		dispatcher.register(Commands.literal("spent")
				.executes(SpendCommands::showSelf)
				.then(Commands.literal("session").executes(SpendCommands::showSelf))
				.then(Commands.literal("all").executes(SpendCommands::showSelfAll))
				.then(Commands.literal("reset")
						.executes(SpendCommands::resetSession)
						.then(Commands.literal("session").executes(SpendCommands::resetSession))
						.then(Commands.literal("total")
								.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
								.executes(SpendCommands::resetTotal)))
				.then(Commands.literal("top")
						.executes(context -> showTop(context, "minecraft:ender_pearl"))
						.then(Commands.argument("item", StringArgumentType.greedyString())
								.suggests((context, builder) -> {
									SpendConfig.get().knownItemIds().forEach(builder::suggest);
									builder.suggest("minecraft:wind_charge");
									builder.suggest("minecraft:cobweb");
									builder.suggest("minecraft:ender_pearl");
									return builder.buildFuture();
								})
								.executes(context -> showTop(context, StringArgumentType.getString(context, "item")))))
				.then(Commands.argument("player", EntityArgument.player())
						.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
						.executes(SpendCommands::showOther)
						.then(Commands.literal("all").executes(SpendCommands::showOtherAll))));

		dispatcher.register(Commands.literal("rashod").redirect(dispatcher.getRoot().getChild("spent")));
	}

	private static int showSelf(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		sendStats(context.getSource(), player, false, true);
		return 1;
	}

	private static int showSelfAll(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		sendStats(context.getSource(), player, true, true);
		return 1;
	}

	private static int showOther(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer target = EntityArgument.getPlayer(context, "player");
		sendStats(context.getSource(), target, false, false);
		return 1;
	}

	private static int showOtherAll(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer target = EntityArgument.getPlayer(context, "player");
		sendStats(context.getSource(), target, true, false);
		return 1;
	}

	private static int resetSession(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		SpendTracker.resetSession(player);
		context.getSource().sendSuccess(() -> Component.translatable("spendcounter.command.reset.session"), false);
		return 1;
	}

	private static int resetTotal(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		SpendTracker.resetTotals(player);
		context.getSource().sendSuccess(() -> Component.translatable("spendcounter.command.reset.total"), true);
		return 1;
	}

	private static int showTop(CommandContext<CommandSourceStack> context, String rawItem) {
		Identifier id = Identifier.tryParse(rawItem.contains(":") ? rawItem : "minecraft:" + rawItem);
		if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
			context.getSource().sendFailure(Component.translatable("spendcounter.command.unknown_item", rawItem));
			return 0;
		}

		String itemId = id.toString();
		SpendStatsSavedData data = SpendStatsSavedData.get(context.getSource().getServer());
		List<Map.Entry<UUID, PlayerSpendRecord>> ranked = new ArrayList<>(data.players().entrySet());
		ranked.removeIf(entry -> entry.getValue().get(itemId) <= 0);
		ranked.sort(Comparator.comparingInt((Map.Entry<UUID, PlayerSpendRecord> entry) -> entry.getValue().get(itemId)).reversed());

		if (ranked.isEmpty()) {
			context.getSource().sendSuccess(() -> Component.translatable("spendcounter.command.top.empty"), false);
			return 1;
		}

		context.getSource().sendSuccess(() -> Component.translatable("spendcounter.command.top.header", itemName(id)), false);
		int limit = Math.min(10, ranked.size());
		for (int i = 0; i < limit; i++) {
			PlayerSpendRecord record = ranked.get(i).getValue();
			String name = record.name().isBlank() ? ranked.get(i).getKey().toString() : record.name();
			int place = i + 1;
			int count = record.get(itemId);
			context.getSource().sendSuccess(() -> Component.translatable("spendcounter.command.top.line", place, name, count), false);
		}
		return 1;
	}

	private static void sendStats(CommandSourceStack source, ServerPlayer target, boolean allItems, boolean self) {
		Map<String, Integer> session = SpendTracker.sessionOf(target.getUUID());
		Map<String, Integer> totals = SpendTracker.totalsOf(target);
		Set<String> ids = new LinkedHashSet<>();
		if (allItems) {
			ids.addAll(totals.keySet());
			ids.addAll(session.keySet());
		} else {
			for (Identifier featured : SpendConfig.get().featuredIds()) {
				ids.add(featured.toString());
			}
		}

		if (self) {
			source.sendSuccess(() -> Component.translatable("spendcounter.command.header.self"), false);
		} else {
			source.sendSuccess(() -> Component.translatable("spendcounter.command.header.other", target.getGameProfile().name()), false);
		}

		boolean any = false;
		for (String itemId : ids) {
			int sessionCount = session.getOrDefault(itemId, 0);
			int totalCount = totals.getOrDefault(itemId, 0);
			if (allItems && sessionCount == 0 && totalCount == 0) {
				continue;
			}
			any = true;
			Identifier id = Identifier.tryParse(itemId);
			Component name = id == null ? Component.literal(itemId) : itemName(id);
			source.sendSuccess(() -> Component.translatable("spendcounter.command.line", name, sessionCount, totalCount), false);
		}

		if (!any) {
			source.sendSuccess(() -> Component.translatable("spendcounter.command.empty"), false);
		}
	}

	private static Component itemName(Identifier id) {
		Item item = BuiltInRegistries.ITEM.getValue(id);
		if (item == null) {
			return Component.literal(id.toString());
		}
		return new ItemStack(item).getHoverName();
	}
}
