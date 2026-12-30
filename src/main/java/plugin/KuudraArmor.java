package plugin;

import damage.ReforgeId;
import items.Item;
import items.ItemRegistry;
import items.armor.*;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * <b>Dungeonized Kuudra Armor</b>: an experimental dungeon setting. {@link #TERROR} or {@link #CRIMSON} replaces the
 * Necron set (head included) with that Infernal set, and Infernal Aurora replaces Storm's (and Wither Goggles) either way, same reforge;
 * {@link #OFF} swaps them back. The swap rewrites live
 * inventories only ({@link #apply}), never a saved loadout or wardrobe: on a change, at every run's setup
 * ({@code RunSettings.apply}) and on a wardrobe equip. Carried on {@link RunResult#kuudraArmor}: the network posts the
 * run to no leaderboard.
 */
public enum KuudraArmor {
	OFF,
	/** Necron -> Terror. */
	TERROR,
	/** Necron -> Crimson. */
	CRIMSON;

	private static KuudraArmor current = OFF;

	public static KuudraArmor current() {
		return current;
	}

	public static void set(KuudraArmor t) {
		if(t == null || t == current) return;
		current = t;
		applyAll();
	}

	private static final Map<Item, Item> STORM_TO_AURORA = Map.of(
			StormHelmet.INSTANCE, AuroraHelmet.INSTANCE,
			StormChestplate.INSTANCE, AuroraChestplate.INSTANCE,
			StormLeggings.INSTANCE, AuroraLeggings.INSTANCE,
			StormBoots.INSTANCE, AuroraBoots.INSTANCE);
	private static final Map<Item, Item> NECRON_TO_TERROR = Map.of(
			NecronHead.INSTANCE, TerrorHelmet.INSTANCE,
			NecronChestplate.INSTANCE, TerrorChestplate.INSTANCE,
			NecronLeggings.INSTANCE, TerrorLeggings.INSTANCE,
			NecronBoots.INSTANCE, TerrorBoots.INSTANCE);
	private static final Map<Item, Item> NECRON_TO_CRIMSON = Map.of(
			NecronHead.INSTANCE, CrimsonHelmet.INSTANCE,
			NecronChestplate.INSTANCE, CrimsonChestplate.INSTANCE,
			NecronLeggings.INSTANCE, CrimsonLeggings.INSTANCE,
			NecronBoots.INSTANCE, CrimsonBoots.INSTANCE);
	/** Any Kuudra piece -> the Necron/Storm piece it replaced. */
	private static final Map<Item, Item> ORIGINAL = new HashMap<>();

	static {
		for(Map<Item, Item> m : java.util.List.of(STORM_TO_AURORA, NECRON_TO_TERROR, NECRON_TO_CRIMSON)) {
			m.forEach((from, to) -> ORIGINAL.put(to, from));
		}
	}

	/** The Aurora Helmet stands in for two helmets: Necrotic was Wither Goggles, Ancient was Storm's. */
	private static Item original(Item item, ReforgeId reforge) {
		if(item == AuroraHelmet.INSTANCE && reforge == ReforgeId.NECROTIC) return WitherGoggles.INSTANCE;
		return ORIGINAL.getOrDefault(item, item);
	}

	/** What a Necron/Storm piece or Wither Goggles becomes under this value; itself under OFF. */
	private Item target(Item original) {
		if(this == OFF) return original;
		if(original == WitherGoggles.INSTANCE) return AuroraHelmet.INSTANCE;
		Item aurora = STORM_TO_AURORA.get(original);
		if(aurora != null) return aurora;
		return (this == TERROR ? NECRON_TO_TERROR : NECRON_TO_CRIMSON).getOrDefault(original, original);
	}

	/** Every online player. */
	public static void applyAll() {
		for(Player p : Bukkit.getOnlinePlayers()) apply(p);
	}

	/**
	 * Swaps every piece the player carries (storage, armour, offhand) to match the setting. Skipped while the loadout
	 * editor is open: its slots ARE the kit, and {@code LoadoutEditor.finish} would save the swapped pieces.
	 */
	public static void apply(Player p) {
		if(p.getOpenInventory().getTopInventory().getHolder() instanceof loadout.LoadoutEditor.EditorHolder) return;
		PlayerInventory inv = p.getInventory();
		boolean changed = false;
		for(int slot = 0; slot < inv.getSize(); slot++) {
			ItemStack swapped = swapped(inv.getItem(slot));
			if(swapped == null) continue;
			inv.setItem(slot, swapped);
			changed = true;
		}
		if(changed) damage.Stats.invalidate(p);
	}

	/** The setting's fresh piece in the same reforge, or null if {@code it} needs no swap. */
	private static ItemStack swapped(ItemStack it) {
		Item item = ItemRegistry.of(it);
		if(item == null) return null;
		ReforgeId reforge = ItemRegistry.reforgeOf(Utils.plain(it.getItemMeta().displayName()));
		Item target = current.target(original(item, reforge));
		if(target == item) return null;
		if(reforge == null || !target.reforges().contains(reforge)) reforge = target.defaultReforge();
		ItemStack fresh = target.build(reforge);
		fresh.setAmount(it.getAmount());
		return fresh;
	}

	/** Either Kuudra set. */
	public static boolean enabled() {
		return current != OFF;
	}

	/** Next value, wrapping. */
	public static KuudraArmor toggle() {
		KuudraArmor[] all = values();
		set(all[(current.ordinal() + 1) % all.length]);
		return current;
	}

	/** Previous value, wrapping: a right-click on the menu button. */
	public static KuudraArmor toggleBack() {
		KuudraArmor[] all = values();
		set(all[(current.ordinal() + all.length - 1) % all.length]);
		return current;
	}

	/** Parse any case, or null. Accepts {@link #id()} (the network's ids) and hand-typed spellings. */
	public static KuudraArmor parse(String s) {
		if(s == null) return null;
		return switch(s.toLowerCase(Locale.ROOT)) {
			case "terror", "on", "true", "enabled", "yes" -> TERROR;
			case "crimson" -> CRIMSON;
			case "off", "false", "disabled", "no" -> OFF;
			default -> null;
		};
	}

	/** Lower-case id for the run payload and the network's stored setting. Must match the network's. */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
