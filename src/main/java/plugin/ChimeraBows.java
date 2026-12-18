package plugin;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Locale;

/**
 * <b>Chimera Bows</b>: an experimental dungeon setting. On, every bow runs Chimera V as its ultimate instead of Duplex
 * V or Swarm V (read by {@code damage/ItemDef}). Carried on {@link RunResult#chimeraBows}: the network posts the run to
 * no leaderboard.
 */
public enum ChimeraBows {
	OFF,
	ON;

	private static ChimeraBows current = OFF;

	public static ChimeraBows current() {
		return current;
	}

	/** A change moves Chimera's pet copy on or off every bow, so stats and bow lore are redone. */
	public static void set(ChimeraBows c) {
		if(c == null || c == current) return;
		current = c;
		damage.Stats.invalidateAll();
		for(Player p : Bukkit.getOnlinePlayers()) damage.StatLore.refreshBowLore(p);
	}

	public static boolean enabled() {
		return current == ON;
	}

	/** Next value, wrapping. */
	public static ChimeraBows toggle() {
		ChimeraBows[] all = values();
		set(all[(current.ordinal() + 1) % all.length]);
		return current;
	}

	/** Previous value, wrapping: a right-click on the menu button. */
	public static ChimeraBows toggleBack() {
		ChimeraBows[] all = values();
		set(all[(current.ordinal() + all.length - 1) % all.length]);
		return current;
	}

	/** Parse any case, or null. Accepts {@link #id()} (the network's ids) and hand-typed spellings. */
	public static ChimeraBows parse(String s) {
		if(s == null) return null;
		return switch(s.toLowerCase(Locale.ROOT)) {
			case "on", "true", "enabled", "yes" -> ON;
			case "off", "false", "disabled", "no" -> OFF;
			default -> null;
		};
	}

	/** Lower-case id for the run payload and the network's stored setting. Must match the network's. */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
