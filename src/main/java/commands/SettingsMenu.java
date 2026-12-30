package commands;

import damage.Difficulty;
import damage.Mayor;
import plugin.BadBonzo;
import plugin.BatBug;
import plugin.ChimeraBows;
import plugin.DungeonbreakerBug;
import plugin.KuudraArmor;
import plugin.WatcherFix;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.jspecify.annotations.NonNull;
import plugin.Menus;
import plugin.Utils;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * One-row <b>M7 Settings</b> menu behind bare {@code /dungeonsettings}: difficulty, mayor, the two talismans, and an
 * Experimental Options submenu (Fix Watcher Bug, Bat Bug, Chimera Bows, Dungeonbreaker Bug, Dungeonized Kuudra Armor, Bad
 * Bonzo). One button each; lore lists every value with the active one bold, each click steps to the next.
 *
 * <p><b>Standalone only.</b> On the network these are party settings (they ride the practice request so a
 * party can't be mixed-mode) and the lobby has its own copy of this menu. This one flips server-wide globals,
 * which on a shared instance would change what someone else's run is scored under, so {@link #suppressed()}
 * refuses to open it when the network plugin is installed and {@code /dungeonsettings} falls back to text. The
 * text form works either way; the network gates it to admins (see {@code M7Bridge}).
 */
public final class SettingsMenu implements Listener {
	private static final int DIFFICULTY_SLOT = 0, MAYOR_SLOT = 1, AUTOSTEP_SLOT = 2, GRAVITY_SLOT = 3, EXPERIMENTAL_SLOT = 8;
	/** Experimental Options submenu. */
	private static final int WATCHER_FIX_SLOT = 0, BAT_BUG_SLOT = 1, CHIMERA_BOWS_SLOT = 2, DUNGEONBREAKER_BUG_SLOT = 3,
			KUUDRA_ARMOR_SLOT = 4, BAD_BONZO_SLOT = 5, BACK_SLOT = 8;
	/** Dungeonized Kuudra Armor button's dye. */
	private static final Color KUUDRA_ARMOR_COLOUR = Color.fromRGB(0x3E05AF);

	/** On every button so right-click isn't a secret. */
	private static final String CYCLE_HINT = "<yellow>Click to change <dark_gray>(right-click to go back)";

	/** Megakloon head from Hypixel's mayor menu: profile id + texture value + signature. */
	private static final UUID MAYOR_HEAD_ID = UUID.fromString("ff8b48bd-20ef-33c2-9a57-0df4860ebdc6");
	private static final String MAYOR_HEAD_VALUE = "ewogICJ0aW1lc3RhbXAiIDogMTU5Nzc4MDk0OTYzOCwKICAicHJvZmlsZUlkIiA6ICI0MWQzYWJjMmQ3NDk0MDBjOTA5MGQ1NDM0ZDAzODMxYiIsCiAgInByb2ZpbGVOYW1lIiA6ICJNZWdha2xvb24iLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMWI1OWM0M2Q4ZGJjY2ZkN2VjNmU2Mzk0YjYzMDRiNzBkNGVkMzE1YWRkMDQ5NGVlNzdjNzMzZjQxODE4YzczYSIKICAgIH0KICB9Cn0=";
	private static final String MAYOR_HEAD_SIGNATURE = "UeEf0Ir81BLTBE0PfVeEtU/6mHUw3xSP7XGcQYN18qlYS6J7qd+bQskaSJQbEHXr+axq2+5aPm/AfGrjNnl9zQn1EucBIwhdRBHnjuJeRY6x9VKEHAtX2gnpnNelU/oP6MKPZ1dUad4iAHQg8BmJR/oQpedvOJDuqdUZowe8WTVFC5qctJQWRIZCX0BWYK1O1xxJx4FZ9LzF++7qWZsVqO+qmOR8R7Xr4jFkF8cdNIRyezgcfhmw3BCqiDDheOzuJzo0l7y9kHR82reHus/JBLGyTy/iqMqlZFgNePEoaOGRgIvROw9oIS4R/19+UABIe0MDD6CSGgsE7VfgWeyCVw3qxmCSAZDHnYuYyH0zpnGQRsmQrx9aTjFXHf6g551MEpx7KGGTMaOm9b7ygOGuVGB/52UXR2W9UU+YtBZoUzDPMeVcM1NQno/fY3rLoSf5PfuaaEpZMlczYpH0DBvApEQ6FBm/XTOPeS5w3a+7UXh/wrjXu5b62rXG4SNZaBZRT76eseX3wZoCGiLYEh+IXfAJxXSKOqmlHmRmv6FGRzMcZpHzr63GqD0jJwpLuUZ54uuMgUtjx/liEZG1pesdUuf0ObRVf+xDxk/iLAiNKRvd6BoP7wVm0CkebDlyPObdKW0Ss+tAhB0y1o4das+n+UjpHUuPM2D/eLZFA01umyw=";

	/**
	 * True when the network plugin is installed: settings belong to the party and the lobby menu owns them.
	 * Presence check only, M7 has no compile-time dependency on it.
	 */
	public static boolean suppressed() {
		return Bukkit.getPluginManager().getPlugin("StradNetworkPlugin") != null;
	}

	public void open(Player p) {
		Holder h = new Holder(false);
		Inventory inv = Bukkit.createInventory(h, 9, Utils.msg("<dark_gray>M7 Settings"));
		h.inv = inv;

		List<String> diffLore = new ArrayList<>();
		// Difficulty.displayName(), not a label() switch here: one fewer place to go stale on a rename.
		for(Difficulty d : Difficulty.values()) diffLore.add(option(d == Difficulty.current(), colour(d), d.displayName()));
		diffLore.add("");
		diffLore.add(CYCLE_HINT);
		inv.setItem(DIFFICULTY_SLOT, button(Material.WITHER_SKELETON_SKULL, "<gold>Difficulty", diffLore));

		List<String> mayorLore = new ArrayList<>();
		for(Mayor m : Mayor.values()) mayorLore.add(option(m == Mayor.current(), colour(m), label(m)));
		mayorLore.add("");
		mayorLore.add(CYCLE_HINT);
		inv.setItem(MAYOR_SLOT, mayorHead(mayorLore));

		inv.setItem(AUTOSTEP_SLOT, autostepButton(plugin.Talismans.autostep(p)));
		inv.setItem(GRAVITY_SLOT, gravityButton(plugin.Talismans.gravity(p)));

		inv.setItem(EXPERIMENTAL_SLOT, button(Material.TEST_INSTANCE_BLOCK, "<light_purple>Experimental Options",
				List.of("<gray>Miscellaneous settings that may", "<gray>drastically change the run.", "", "<yellow>Click to open")));

		p.openInventory(inv);
	}

	/** The Experimental Options submenu, Back to {@link #open}. */
	public void openExperimental(Player p) {
		Holder h = new Holder(true);
		Inventory inv = Bukkit.createInventory(h, 9, Utils.msg("<dark_gray>Experimental Options"));
		h.inv = inv;

		List<String> fixLore = new ArrayList<>();
		for(WatcherFix w : WatcherFix.values()) fixLore.add(option(w == WatcherFix.current(), onOffColour(w == WatcherFix.ON), label(w)));
		fixLore.add("");
		fixLore.add("<gray>Watcher continues spawning mobs 3s");
		fixLore.add("<gray>after returning to the center,");
		fixLore.add("<gray>rather than waiting until tick 420");
		fixLore.add("");
		fixLore.add(CYCLE_HINT);
		inv.setItem(WATCHER_FIX_SLOT, button(Material.SMITHING_TABLE, "<gold>Fix Watcher Bug", fixLore));

		List<String> batLore = new ArrayList<>();
		for(BatBug b : BatBug.values()) batLore.add(option(b == BatBug.current(), onOffColour(b == BatBug.ON), label(b)));
		batLore.add("");
		batLore.add(BatBug.enabled() ? "<gray>First bat killed by each player" : "<gray>First bat killed by any player");
		batLore.add("<gray>grants +1 score");
		batLore.add("<light_purple>Experimental");
		batLore.add("");
		batLore.add(CYCLE_HINT);
		inv.setItem(BAT_BUG_SLOT, button(Material.BAT_SPAWN_EGG, "<gold>Bat Bug", batLore));

		List<String> chimeraLore = new ArrayList<>();
		for(ChimeraBows c : ChimeraBows.values()) chimeraLore.add(option(c == ChimeraBows.current(), onOffColour(c == ChimeraBows.ON), label(c)));
		chimeraLore.add("");
		chimeraLore.add("<gray>Apply Chimera V as the Ultimate");
		chimeraLore.add("<gray>Enchant to all of your Bows!");
		chimeraLore.add("<light_purple>Experimental");
		chimeraLore.add("");
		chimeraLore.add(CYCLE_HINT);
		ItemStack chimera = button(Material.BOOK, "<gold>Chimera Bows", chimeraLore);
		ItemMeta chimeraMeta = chimera.getItemMeta();
		chimeraMeta.setEnchantmentGlintOverride(true);
		chimera.setItemMeta(chimeraMeta);
		inv.setItem(CHIMERA_BOWS_SLOT, chimera);

		List<String> breakerLore = new ArrayList<>();
		for(DungeonbreakerBug d : DungeonbreakerBug.values()) breakerLore.add(option(d == DungeonbreakerBug.current(), onOffColour(d == DungeonbreakerBug.ON), label(d)));
		breakerLore.add("");
		breakerLore.add("<gray>Make Dungeonbreaker behave more");
		breakerLore.add("<gray>similar to Hypixel");
		breakerLore.add("<light_purple>Experimental");
		breakerLore.add("");
		breakerLore.add(CYCLE_HINT);
		inv.setItem(DUNGEONBREAKER_BUG_SLOT, hideAttributes(button(Material.DIAMOND_PICKAXE, "<gold>Dungeonbreaker Bug", breakerLore)));

		List<String> kuudraLore = new ArrayList<>();
		for(KuudraArmor k : KuudraArmor.values()) kuudraLore.add(option(k == KuudraArmor.current(), k == KuudraArmor.OFF ? "<gray>" : k == KuudraArmor.TERROR ? "<gold>" : "<red>", label(k)));
		kuudraLore.add("");
		kuudraLore.add("<gray>Replaces Necron Armor with Terror or");
		kuudraLore.add("<gray>Crimson, and Storm Armor with Aurora");
		kuudraLore.add("<light_purple>Experimental");
		kuudraLore.add("");
		kuudraLore.add(CYCLE_HINT);
		ItemStack kuudra = button(Material.LEATHER_CHESTPLATE, "<gold>Dungeonized Kuudra Armor", kuudraLore);
		if(kuudra.getItemMeta() instanceof LeatherArmorMeta lm) {
			lm.setColor(KUUDRA_ARMOR_COLOUR);
			kuudra.setItemMeta(lm);
		}
		inv.setItem(KUUDRA_ARMOR_SLOT, hideAttributes(kuudra));

		List<String> bonzoLore = new ArrayList<>();
		for(BadBonzo b : BadBonzo.values()) bonzoLore.add(option(b == BadBonzo.current(), onOffColour(b == BadBonzo.ON), label(b)));
		bonzoLore.add("");
		bonzoLore.add("<gray>This should make Bonzo Staff behave closer");
		bonzoLore.add("<gray>to actual Hypixel, but I think Hypixel's");
		bonzoLore.add("<gray>implementation is bullshit.");
		bonzoLore.add("<light_purple>Experimental");
		bonzoLore.add("");
		bonzoLore.add(CYCLE_HINT);
		inv.setItem(BAD_BONZO_SLOT, button(Material.BREEZE_ROD, "<gold>Bad Bonzo", bonzoLore));

		inv.setItem(BACK_SLOT, button(Material.ARROW, "<green>Go Back", List.of()));

		p.openInventory(inv);
	}

	/** Drops the tool/armour attribute and dye lines a vanilla icon would add under the lore. */
	private static ItemStack hideAttributes(ItemStack it) {
		it.setData(io.papermc.paper.datacomponent.DataComponentTypes.TOOLTIP_DISPLAY,
				io.papermc.paper.datacomponent.item.TooltipDisplay.tooltipDisplay()
						.addHiddenComponents(io.papermc.paper.datacomponent.DataComponentTypes.ATTRIBUTE_MODIFIERS,
								io.papermc.paper.datacomponent.DataComponentTypes.DYED_COLOR));
		return it;
	}

	public static ItemStack autostepButton(plugin.Talismans.Autostep autostep) {
		List<String> autostepLore = new ArrayList<>();
		for(plugin.Talismans.Autostep a : plugin.Talismans.Autostep.values()) {
			autostepLore.add(option(a == autostep, colour(a), a.displayName));
		}
		autostepLore.add("");
		autostepLore.add("<gray>Step height " + plugin.Talismans.STEP_HEIGHT + " <dark_gray>(vanilla 0.6)");
		autostepLore.add("<gray>This setting only affects you!");
		autostepLore.add("<gray>Use the Autostep Talisman to change this mid-run");
		autostepLore.add("");
		autostepLore.add(CYCLE_HINT);
		return button(Material.RABBIT_FOOT, "<gold>Autostep Talisman", autostepLore);
	}

	private static String colour(plugin.Talismans.Autostep a) {
		return switch(a) {
			case ON -> "<gold>";
			case SNEAK -> "<yellow>";
			case OFF -> "<gray>";
		};
	}

	public static ItemStack gravityButton(boolean gravity) {
		List<String> gravityLore = new ArrayList<>();
		gravityLore.add(option(!gravity, "<gray>", "Off"));
		gravityLore.add(option(gravity, "<gold>", "On"));
		gravityLore.add("");
		gravityLore.add("<gray>Gravity " + plugin.Talismans.GRAVITY + " <dark_gray>(vanilla 0.08)</dark_gray>");
		gravityLore.add("<gray>This setting only affects you!");
		gravityLore.add("<gray>Use the Gravity Talisman to toggle this mid-run");
		gravityLore.add("");
		gravityLore.add(CYCLE_HINT);
		return button(Material.HEAVY_CORE, "<gold>Gravity Talisman", gravityLore);
	}

	@EventHandler
	public void onClick(InventoryClickEvent e) {
		if(!(e.getView().getTopInventory().getHolder() instanceof Holder h)) return;
		if(Menus.ignoreDoubleClick(e)) return;
		e.setCancelled(true); // read-only row: nothing here is ever picked up
		if(!(e.getWhoClicked() instanceof Player p)) return;
		if(e.getClickedInventory() != e.getView().getTopInventory()) return;

		// Broadcasts like the text command: server-wide, so everyone online needs to know. Right-click steps back,
		// so any of three values is one click away.
		boolean back = e.isRightClick();
		int slot = e.getRawSlot();
		if(h.experimental) {
			if(slot == WATCHER_FIX_SLOT) {
				DungeonSettings.applyWatcherFix(back ? WatcherFix.toggleBack() : WatcherFix.toggle(), p);
			} else if(slot == BAT_BUG_SLOT) {
				DungeonSettings.applyBatBug(back ? BatBug.toggleBack() : BatBug.toggle(), p);
			} else if(slot == CHIMERA_BOWS_SLOT) {
				DungeonSettings.applyChimeraBows(back ? ChimeraBows.toggleBack() : ChimeraBows.toggle(), p);
			} else if(slot == DUNGEONBREAKER_BUG_SLOT) {
				DungeonSettings.applyDungeonbreakerBug(back ? DungeonbreakerBug.toggleBack() : DungeonbreakerBug.toggle(), p);
			} else if(slot == KUUDRA_ARMOR_SLOT) {
				DungeonSettings.applyKuudraArmor(back ? KuudraArmor.toggleBack() : KuudraArmor.toggle(), p);
			} else if(slot == BAD_BONZO_SLOT) {
				DungeonSettings.applyBadBonzo(back ? BadBonzo.toggleBack() : BadBonzo.toggle(), p);
			} else if(slot == BACK_SLOT) {
				open(p);
				return;
			} else {
				return;
			}
			openExperimental(p); // re-render in place, so the new value is under the cursor
			return;
		}
		if(slot == DIFFICULTY_SLOT) {
			DungeonSettings.applyDifficulty(back ? Difficulty.toggleBack() : Difficulty.toggle(), p);
		} else if(slot == MAYOR_SLOT) {
			DungeonSettings.applyMayor(back ? Mayor.toggleBack() : Mayor.toggle(), p);
		} else if(slot == AUTOSTEP_SLOT) {
			plugin.Talismans.Autostep now = plugin.Talismans.autostep(p);
			DungeonSettings.applyAutostep(p, back ? now.previous() : now.next(), false);
		} else if(slot == GRAVITY_SLOT) {
			DungeonSettings.applyGravity(p, !plugin.Talismans.gravity(p), false);
		} else if(slot == EXPERIMENTAL_SLOT) {
			openExperimental(p);
			return;
		} else {
			return;
		}
		open(p); // re-render in place, so the new value is under the cursor
	}

	@EventHandler
	public void onDrag(InventoryDragEvent e) {
		if(e.getView().getTopInventory().getHolder() instanceof Holder) e.setCancelled(true);
	}

	// ===== helpers =====
	/** One option line: active value is bold and keeps its colour. */
	private static String option(boolean selected, String colour, String displayName) {
		return selected ? colour + "<bold>" + displayName : "<dark_gray>" + displayName;
	}

	/** Presentation only, so a switch here rather than a field on {@link Difficulty}. */
	private static String colour(Difficulty d) {
		return switch(d) {
			case CLASSIC -> "<aqua>";
			case PERFECT_RNG -> "<light_purple>";
			case REALISTIC -> "<red>";
		};
	}

	private static String colour(Mayor m) {
		return switch(m) {
			case JERRY_PAUL -> "<gold>";
			case PAUL -> "<green>";
			case JERRY -> "<yellow>";
			case OTHER -> "<gray>";
			case DERPY -> "<light_purple>";
		};
	}

	/** Every on/off setting: off grey, on gold. */
	private static String onOffColour(boolean on) {
		return on ? "<gold>" : "<gray>";
	}

	static String label(KuudraArmor k) {
		return switch(k) {
			case OFF -> "Off";
			case TERROR -> "On (Necron → Terror)";
			case CRIMSON -> "On (Necron → Crimson)";
		};
	}

	static String label(DungeonbreakerBug d) {
		return switch(d) {
			case OFF -> "Off";
			case ON -> "On";
		};
	}

	static String label(ChimeraBows c) {
		return switch(c) {
			case OFF -> "Off";
			case ON -> "On";
		};
	}

	static String label(BatBug b) {
		return switch(b) {
			case OFF -> "Off";
			case ON -> "On";
		};
	}

	static String label(BadBonzo b) {
		return switch(b) {
			case OFF -> "Off";
			case ON -> "On";
		};
	}

	static String label(WatcherFix w) {
		return switch(w) {
			case OFF -> "Off";
			case ON -> "On";
		};
	}

	static String label(Mayor m) {
		return switch(m) {
			case JERRY_PAUL -> "Jerry-Paul";
			case PAUL -> "Paul";
			case JERRY -> "Jerry";
			case OTHER -> "Other";
			case DERPY -> "Derpy";
		};
	}

	private static ItemStack mayorHead(List<String> lore) {
		ItemStack it = button(Material.PLAYER_HEAD, "<gold>Mayor", lore);
		if(it.getItemMeta() instanceof SkullMeta sm) {
			com.destroystokyo.paper.profile.PlayerProfile profile = Bukkit.createProfile(MAYOR_HEAD_ID, "Megakloon");
			profile.setProperty(new com.destroystokyo.paper.profile.ProfileProperty(
					"textures", MAYOR_HEAD_VALUE, MAYOR_HEAD_SIGNATURE));
			sm.setPlayerProfile(profile);
			it.setItemMeta(sm);
		}
		return it;
	}

	private static ItemStack button(Material mat, String name, List<String> lore) {
		ItemStack it = new ItemStack(mat);
		ItemMeta m = it.getItemMeta();
		if(m != null) {
			m.displayName(Utils.msg(name).decoration(TextDecoration.ITALIC, false));
			List<Component> rendered = new ArrayList<>();
			for(String line : lore) rendered.add(Utils.msg(line).decoration(TextDecoration.ITALIC, false));
			m.lore(rendered);
			it.setItemMeta(m);
		}
		return it;
	}

	/** Marker holder; which of the two menus. Every value is a server-wide global. */
	private static final class Holder implements InventoryHolder {
		final boolean experimental;
		Inventory inv;

		Holder(boolean experimental) {
			this.experimental = experimental;
		}

		@Override
		public @NonNull Inventory getInventory() {
			return inv;
		}
	}
}
