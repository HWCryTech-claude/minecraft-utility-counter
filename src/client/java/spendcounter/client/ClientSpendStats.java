package spendcounter.client;

import java.util.HashMap;
import java.util.Map;

public final class ClientSpendStats {
	private static Map<String, Integer> session = Map.of();
	private static Map<String, Integer> totals = Map.of();
	private static boolean hudVisible = true;

	private ClientSpendStats() {
	}

	public static void update(Map<String, Integer> newSession, Map<String, Integer> newTotals) {
		session = new HashMap<>(newSession);
		totals = new HashMap<>(newTotals);
	}

	public static void clear() {
		session = Map.of();
		totals = Map.of();
	}

	public static void toggleHud() {
		hudVisible = !hudVisible;
	}

	public static boolean hudVisible() {
		return hudVisible;
	}

	public static int session(String itemId) {
		return session.getOrDefault(itemId, 0);
	}

	public static int total(String itemId) {
		return totals.getOrDefault(itemId, 0);
	}
}
