package plugin;

import java.util.Locale;

/**
 * <b>Dungeonbreaker Bug</b>: an experimental dungeon setting. On, Dungeonbreaker regens 2 charges per 10 ticks
 * instead of 1, like Hypixel (read by {@code items/tools/Dungeonbreaker.start}). Leaderboards still take the run.
 */
public enum DungeonbreakerBug {
	/** 1 charge per 10 ticks. Default. */
	OFF,
	/** 2 charges per 10 ticks. */
	ON;

	private static DungeonbreakerBug current = OFF;

	public static DungeonbreakerBug current() {
		return current;
	}

	public static void set(DungeonbreakerBug d) {
		if(d != null) current = d;
	}

	public static boolean enabled() {
		return current == ON;
	}

	/** Next value, wrapping. */
	public static DungeonbreakerBug toggle() {
		DungeonbreakerBug[] all = values();
		set(all[(current.ordinal() + 1) % all.length]);
		return current;
	}

	/** Previous value, wrapping: a right-click on the menu button. */
	public static DungeonbreakerBug toggleBack() {
		DungeonbreakerBug[] all = values();
		set(all[(current.ordinal() + all.length - 1) % all.length]);
		return current;
	}

	/** Parse any case, or null. Accepts {@link #id()} (the network's ids) and hand-typed spellings. */
	public static DungeonbreakerBug parse(String s) {
		if(s == null) return null;
		return switch(s.toLowerCase(Locale.ROOT)) {
			case "on", "true", "enabled", "yes" -> ON;
			case "off", "false", "disabled", "no" -> OFF;
			default -> null;
		};
	}

	/** Lower-case id for the network's stored setting. Must match the network's. */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
