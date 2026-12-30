package items.combat;

import damage.Rarity;
import damage.ReforgeId;
import io.papermc.paper.event.player.PlayerInventorySlotChangeEvent;
import items.*;
import net.minecraft.server.MinecraftServer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.inventory.ItemStack;
import plugin.Utils;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * <b>3s wind-up</b> (three lever clicks), then the buff. The axe must stay in the main hand the whole time; that's
 * the cost. Cooldown is NOT refunded on a dropped wind-up: spent at cast time, as on Hypixel.
 * <p>
 * Base name has a Greek omicron (U+03BF), on purpose, so it stops colliding with a client mod. Wrong spelling drops
 * it to the palette tail and freezes saved copies. {@code damage/Items}, {@code Stats.ragnarockStrength},
 * {@code Catalog.PALETTE_ORDER} and both {@code ItemRefresh.RENAMED} tables use it. Grep it, never type it.
 */
public final class RagnarockAxe implements Weapon, AbilityItem {
	public static final RagnarockAxe INSTANCE = new RagnarockAxe();

	private RagnarockAxe() {}

	@Override
	public String loreId() {
		return "skyblock/combat/rag";
	}

	@Override
	public Material material() {
		return Material.GOLDEN_AXE;
	}

	@Override
	public String baseName() {
		return "Ragnarοck Axe";
	}

	@Override
	public Rarity baseRarity() {
		return Rarity.RARE;
	}

	@Override
	public ReforgeId defaultReforge() {
		return ReforgeId.WITHERED;
	}

	@Override
	public ItemStack build(ReforgeId reforge) {
		return ItemFactory.item(material(), colouredName(reforge), loreId(), "RAGNAROCK_AXE");
	}

	@Override
	public boolean mageBeams() {
		return true;
	}

	@Override
	public boolean hasRightClick() {
		return true;
	}

	@Override
	public int cooldownTicks() {
		return 400; // 20s
	}

	/** The action-bar timer counts these down, so never write either figure out a second time. */
	public static final int WINDUP_TICKS = 60;
	public static final int BUFF_TICKS = 200;

	@Override
	public boolean onRightClick(Cast cast) {
		rag(cast.player());
		return true;
	}

	// Tick the buff expires, per player. Lands at +60, lasts 200 (10s); a re-cast pushes it out so the earlier
	// cast's removal no-ops.
	private static final Map<UUID, Integer> ragBuffExpiry = new ConcurrentHashMap<>();

	// Tick the in-flight cast started, per player. Also the chain's identity: a re-cast overwrites it, so an older
	// chain stops; swapOff removes it.
	private static final Map<UUID, Integer> ragCastStart = new ConcurrentHashMap<>();

	/** Lever clicks at +0/+20/+40, buff at +60. The axe leaving the main hand ({@link SwapOff}) drops the cast. */
	public static void rag(Player p) {
		Utils.playLocalSound(p, Sound.BLOCK_LEVER_CLICK, 1.0F, 2.0F);
		int castStart = MinecraftServer.currentTick;
		ragCastStart.put(p.getUniqueId(), castStart);
		for(int click = 20; click < WINDUP_TICKS; click += 20) {
			Utils.scheduleTask(() -> {
				if(live(p, castStart)) Utils.playLocalSound(p, Sound.BLOCK_LEVER_CLICK, 1.0F, 2.0F);
			}, click);
		}
		Utils.scheduleTask(() -> applyBuff(p, castStart), WINDUP_TICKS);
	}

	/** Superseded, cancelled or reset: the chain is dead. */
	private static boolean live(Player p, int castStart) {
		return p.isOnline() && ragCastStart.getOrDefault(p.getUniqueId(), Integer.MIN_VALUE) == castStart;
	}

	private static void applyBuff(Player p, int castStart) {
		if(!live(p, castStart)) return;
		UUID uid = p.getUniqueId();
		ragCastStart.remove(uid);
		Utils.playLocalSound(p, Sound.ENTITY_WOLF_WHINE, 1.0F, 1.5F);
		p.addScoreboardTag(damage.RagnarockBuff.TAG);
		// 200 ticks after THIS application; a later cast overwrites it.
		ragBuffExpiry.put(uid, MinecraftServer.currentTick + BUFF_TICKS);
		// +150% of the AXE'S Strength as a bonus stat (MAP.md §1.7), not the old Strength potion or flat
		// 220->250 swap. The stat layer reads the tag; damage/Stats.ragnarockStrength derives it from the axe's
		// terms, so it tracks a retune.
		damage.Stats.invalidate(p);
		Utils.debug(Utils.DebugType.SERVER, p, "Rag Buff applied to " + p.getName());
		// Only at the latest expiry: after a re-cast this earlier removal no-ops and the later one clears it.
		Utils.scheduleTask(() -> {
			if(MinecraftServer.currentTick >= ragBuffExpiry.getOrDefault(uid, 0)) {
				p.removeScoreboardTag(damage.RagnarockBuff.TAG);
				ragBuffExpiry.remove(uid);
				damage.Stats.invalidate(p);
				Utils.debug(Utils.DebugType.SERVER, p, "Rag Buff expired for " + p.getName());
			}
		}, BUFF_TICKS);
	}

	private static void swapOff(Player p) {
		if(ragCastStart.remove(p.getUniqueId()) == null) return;
		p.showTitle(net.kyori.adventure.title.Title.title(Utils.mm("<red><bold>RAG AXE CANCELLED"), net.kyori.adventure.text.Component.empty(),
				net.kyori.adventure.title.Title.Times.times(java.time.Duration.ZERO, java.time.Duration.ofMillis(2000), java.time.Duration.ZERO)));
		Utils.playLocalSound(p, Sound.BLOCK_NOTE_BLOCK_PLING, 1.0F, 1.0F);
		Utils.debug(Utils.DebugType.SERVER, p, "Rag cast cancelled (axe left the hand) for " + p.getName());
	}

	public static final class SwapOff implements Listener {
		@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
		public void onHeld(PlayerItemHeldEvent e) {
			if(!ragCastStart.containsKey(e.getPlayer().getUniqueId())) return;
			if(!isRag(e.getPlayer().getInventory().getItem(e.getNewSlot()))) swapOff(e.getPlayer());
		}

		@EventHandler(priority = EventPriority.MONITOR)
		public void onSlot(PlayerInventorySlotChangeEvent e) {
			Player p = e.getPlayer();
			if(!ragCastStart.containsKey(p.getUniqueId())) return;
			// Not e.getSlot(): Paper converts it through the OPEN view, so with a menu open (/stats armor swap) an armor
			// slot can read as the held hotbar slot. Ask the hand itself; the event fires after the change.
			if(!isRag(p.getInventory().getItemInMainHand())) swapOff(p);
		}

		private static boolean isRag(ItemStack it) {
			return it != null && ItemUtils.getID(it).equals("skyblock/combat/rag");
		}
	}

	/**
	 * Ticks left on the live window: <b>wind-up</b>, then <b>buff</b>, 0 if neither. One number since the wind-up
	 * runs straight into the buff (60, then 200).
	 * <p>
	 * Same maps and clock the ability steers by, so it can't disagree with the axe. Both maps clear as their window
	 * ends, so an absent key means not running.
	 */
	public static int ticksLeft(Player p) {
		if(p == null) return 0;
		UUID uid = p.getUniqueId();
		Integer castStart = ragCastStart.get(uid);
		if(castStart != null) return Math.max(0, WINDUP_TICKS - (MinecraftServer.currentTick - castStart));
		Integer expiry = ragBuffExpiry.get(uid);
		if(expiry != null) return Math.max(0, expiry - MinecraftServer.currentTick);
		return 0;
	}

	/**
	 * {@code " | <red>Rag Axe <white>Nt"}, or "" when nothing is running. Appended by {@code Utils.sendActionBar},
	 * so every HUD gets it; {@code death/Deaths}' fallback draws it where no boss HUD owns the bar.
	 */
	public static String actionBarSegment(Player p) {
		int left = ticksLeft(p);
		return left <= 0 ? "" : Utils.ACTION_BAR_SEPARATOR + "<red>Rag Axe <white>" + left + "t";
	}

	/** Run reset. Clearing the cast stamp is what kills a live wind-up chain. The tag goes too: cancelAllScheduled
	 *  kills its expiry task, which left the buff on for good. */
	public static void reset() {
		for(Player p : Bukkit.getOnlinePlayers()) {
			if(p.removeScoreboardTag(damage.RagnarockBuff.TAG)) damage.Stats.invalidate(p);
		}
		ragBuffExpiry.clear();
		ragCastStart.clear();
	}

}
