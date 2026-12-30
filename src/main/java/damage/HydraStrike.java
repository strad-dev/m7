package damage;

import items.Item;
import items.ItemRegistry;
import items.armor.TerrorBoots;
import items.armor.TerrorChestplate;
import items.armor.TerrorHelmet;
import items.armor.TerrorLeggings;
import net.minecraft.server.MinecraftServer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Infernal Terror's tiered bonus, 2+ pieces (wiki): an arrow hit gains a stack, at most every {@link #GAIN_COOLDOWN_TICKS},
 * {@link #MAX_STACKS} max. Per stack +5/10/15% additive arrow damage at 2/3/4 pieces ({@link #damagePercent}, read at
 * the hit like every additive) and +3% arrow speed ({@link #speedMultiplier}, read at the shot). At max stacks each shot
 * fires two side arrows at 60% ({@code items/Bow.fireBonusArrows}), and a hit at max stacks plays a piston to the shooter
 * (once per gain window, so one volley isn't five sounds). A stack is lost after 4/7/10s without a gain, the clock
 * restarting per stack lost.
 * <p>
 * Main-thread only. Cleared at run start by {@link #reset()}.
 */
public final class HydraStrike {
	private HydraStrike() {}

	public static final int MAX_STACKS = 10;
	/** 0.2s. */
	private static final int GAIN_COOLDOWN_TICKS = 4;
	private static final double DAMAGE_PER_STACK_PER_PIECE_STEP = 5;
	private static final double SPEED_PER_STACK = 0.03;
	/** Each side arrow's share of a normal arrow. */
	public static final double SIDE_ARROW_SHARE = 0.6;
	/** Yaw of each side arrow off the shot. Measured on Hypixel (packet log, 2026-12-20): 8.00 either side of the middle arrow. */
	public static final double SIDE_ARROW_YAW = 8.0;

	private static final Set<Item> PIECES = Set.of(TerrorHelmet.INSTANCE, TerrorChestplate.INSTANCE,
			TerrorLeggings.INSTANCE, TerrorBoots.INSTANCE);

	private static final Map<UUID, Integer> stacks = new HashMap<>();
	/** Tick of the last gain, for the cooldown. */
	private static final Map<UUID, Integer> lastGain = new HashMap<>();
	/** Tick the decay clock last restarted: a gain or a lost stack. */
	private static final Map<UUID, Integer> lastChange = new HashMap<>();

	/** Terror pieces worn. */
	public static int pieces(Player p) {
		int n = 0;
		for(ItemStack it : p.getInventory().getArmorContents()) {
			// Null = empty slot or not ours, and Set.of's contains(null) throws.
			Item item = ItemRegistry.of(it);
			if(item != null && PIECES.contains(item)) n++;
		}
		return n;
	}

	/** Live stacks, after decay; 0 without 2+ pieces. */
	public static int stacks(Player p) {
		int pieces = pieces(p);
		if(pieces < 2) return 0;
		UUID id = p.getUniqueId();
		int n = stacks.getOrDefault(id, 0);
		if(n == 0) return 0;
		int decayTicks = decaySeconds(pieces) * 20;
		int now = MinecraftServer.currentTick;
		int since = lastChange.getOrDefault(id, now);
		int lost = Math.min(n, (now - since) / decayTicks);
		if(lost > 0) {
			n -= lost;
			stacks.put(id, n);
			lastChange.put(id, since + lost * decayTicks);
		}
		return n;
	}

	/** From {@code Arrows.hit}: an arrow landed. */
	public static void onArrowHit(Player p) {
		if(p == null || pieces(p) < 2) return;
		UUID id = p.getUniqueId();
		int now = MinecraftServer.currentTick;
		Integer last = lastGain.get(id);
		if(last != null && now - last < GAIN_COOLDOWN_TICKS) return;
		int before = stacks(p);
		if(before >= MAX_STACKS) plugin.Utils.playLocalSound(p, org.bukkit.Sound.BLOCK_PISTON_CONTRACT, 1.0f, 1.0f);
		int n = Math.min(MAX_STACKS, before + 1);
		stacks.put(id, n);
		lastGain.put(id, now);
		lastChange.put(id, now);
	}

	/** Additive percent on an arrow hit. */
	public static double damagePercent(Player p) {
		int pieces = pieces(p);
		if(pieces < 2) return 0;
		return stacks(p) * DAMAGE_PER_STACK_PER_PIECE_STEP * (pieces - 1);
	}

	/** Launch speed multiplier for this player's next shot. */
	public static double speedMultiplier(Player p) {
		return 1.0 + stacks(p) * SPEED_PER_STACK;
	}

	public static boolean maxed(Player p) {
		return stacks(p) >= MAX_STACKS;
	}

	private static int decaySeconds(int pieces) {
		return switch(pieces) {
			case 2 -> 4;
			case 3 -> 7;
			default -> 10;
		};
	}

	/**
	 * Hypixel's action-bar stack count, {@code §6<n>⁑}, bold at max (format per SkyblockAddons' and SkyHanni's
	 * parsers). Empty at 0 stacks. Led by {@code Utils.sendActionBar}.
	 */
	public static String actionBarIndicator(Player p) {
		int n = stacks(p);
		if(n <= 0) return "";
		return n >= MAX_STACKS ? "<gold><bold>" + n + "⁑</bold>" : "<gold>" + n + "⁑";
	}

	public static void reset() {
		stacks.clear();
		lastGain.clear();
		lastChange.clear();
	}
}
