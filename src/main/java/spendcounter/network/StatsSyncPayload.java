package spendcounter.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import spendcounter.SpendCounterMod;

import java.util.HashMap;
import java.util.Map;

public record StatsSyncPayload(Map<String, Integer> session, Map<String, Integer> totals) implements CustomPacketPayload {
	public static final Type<StatsSyncPayload> TYPE = new Type<>(SpendCounterMod.id("stats_sync"));
	private static final StreamCodec<RegistryFriendlyByteBuf, Map<String, Integer>> COUNTS_CODEC =
			ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT);

	public static final StreamCodec<RegistryFriendlyByteBuf, StatsSyncPayload> CODEC = StreamCodec.composite(
			COUNTS_CODEC,
			StatsSyncPayload::session,
			COUNTS_CODEC,
			StatsSyncPayload::totals,
			StatsSyncPayload::new
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
