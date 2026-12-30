package plugin;

import items.Bow;
import items.ItemFactory;
import items.ItemRegistry;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import net.minecraft.server.level.ServerPlayer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Slot 8's menu star is an arrow while a drawn bow is in hand, as on Hypixel, so the client draws on its own click
 * instead of a round trip later. Never for a shortbow: with an arrow the client would draw and slow on every click.
 * MAP.md "Quiver arrow".
 */
public final class QuiverArrow implements Listener {
	private static final int SLOT = 8;
	/** Marks our pings. Not StradDevHub's probe tag. */
	private static final int PING_TAG = 0x4D370000;
	private static ItemStack template;
	private static int pings;
	/** The ping sent right behind the arrow; its pong proves the client has it. */
	private static final Map<UUID, Integer> AWAITED = new ConcurrentHashMap<>();
	private static final Set<UUID> CLIENT_HAS = ConcurrentHashMap.newKeySet();

	public static void start() {
		Bukkit.getPluginManager().registerEvents(new QuiverArrow(), M7.getInstance());
		// Raw, not Utils.scheduleTask: a run reset must not stop it.
		Bukkit.getScheduler().runTaskTimer(M7.getInstance(), () -> {
			for(Player p : Bukkit.getOnlinePlayers()) update(p, p.getInventory().getItemInMainHand());
		}, 1L, 1L);
	}

	public static boolean is(ItemStack item) {
		return item != null && item.getType() == Material.ARROW && item.isSimilar(template());
	}

	private static ItemStack template() {
		if(template == null) template = ItemFactory.item(Material.ARROW, "<white>Quiver Arrow", "", "QUIVER_ARROW");
		return template;
	}

	/** Swaps the star and the arrow for what's in hand. Anything else in the slot (crystal, relic) is left alone. */
	public static void update(Player p, ItemStack held) {
		PlayerInventory inv = p.getInventory();
		ItemStack slot = inv.getItem(SLOT);
		boolean arrow = is(slot);
		boolean want = ItemRegistry.of(held) instanceof Bow bow && bow.holdToDraw();
		if(want && !arrow && ClassKits.isSkyblockMenu(slot)) {
			inv.setItem(SLOT, template().clone());
			ServerPlayer sp = ((CraftPlayer) p).getHandle();
			sp.containerMenu.broadcastChanges();
			int id = PING_TAG | (++pings & 0xFFFF);
			CLIENT_HAS.remove(p.getUniqueId());
			AWAITED.put(p.getUniqueId(), id);
			sp.connection.send(new ClientboundPingPacket(id));
		} else if(!want || !arrow) {
			forget(p.getUniqueId());
			if(arrow) inv.setItem(SLOT, items.util.SkyblockMenu.INSTANCE.build());
		}
	}

	private static void forget(UUID id) {
		AWAITED.remove(id);
		CLIENT_HAS.remove(id);
	}

	/** Netty thread. */
	public static void onPong(UUID player, int id) {
		if((id & 0xFFFF0000) == PING_TAG && AWAITED.remove(player, id)) CLIENT_HAS.add(player);
	}

	/** Any thread. Does the client provably have the arrow, so its click starts the draw by itself? */
	public static boolean clientHas(UUID player) {
		return CLIENT_HAS.contains(player);
	}

	/** On the switch itself, not a tick later: a click can follow in the same tick. */
	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onHeld(PlayerItemHeldEvent e) {
		update(e.getPlayer(), e.getPlayer().getInventory().getItem(e.getNewSlot()));
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent e) {
		forget(e.getPlayer().getUniqueId());
	}
}
