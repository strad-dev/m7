package items.util;

import damage.Rarity;
import damage.ReforgeId;
import items.Item;
import items.ItemFactory;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import plugin.Talismans;
import plugin.Utils;

import java.util.ArrayList;
import java.util.List;

public final class GravityTalisman implements Item {
	public static final GravityTalisman INSTANCE = new GravityTalisman();

	private static final String STATE_PREFIX = "Currently: ";

	private GravityTalisman() {}

	@Override
	public Material material() {
		return Material.HEAVY_CORE;
	}

	@Override
	public String baseName() {
		return "Gravity Talisman";
	}

	@Override
	public Rarity baseRarity() {
		return Rarity.UNCOMMON;
	}

	@Override
	public ReforgeId defaultReforge() {
		return ReforgeId.NONE;
	}

	@Override
	public ItemStack build(ReforgeId reforge) {
		ItemStack it = ItemFactory.item(material(), colouredName(reforge), loreId(), "GRAVITY_TALISMAN");
		ItemMeta m = it.getItemMeta();
		if(m == null) return it;
		List<Component> lore = m.lore() == null ? new ArrayList<>() : new ArrayList<>(m.lore());
		for(String line : List.of("",
				"<gray>Right-click it in your hand, or in",
				"<gray>your inventory, to switch your gravity",
				"<gray>between <green>" + Talismans.GRAVITY + "</green> and vanilla <green>0.08</green>.",
				"",
				"<gray>Each run starts on your Gravity",
				"<gray>Talisman dungeon setting.",
				"",
				stateLine(false),
				"",
				"<light_purple>Experimental",
				"",
				"<" + effectiveRarity().colour() + "><bold>" + effectiveRarity().display() + " ACCESSORY")) {
			lore.add(Utils.mm(line));
		}
		m.lore(lore);
		it.setItemMeta(m);
		return it;
	}

	public boolean showState(ItemStack it, boolean on) {
		if(!matches(it)) return false;
		ItemMeta m = it.getItemMeta();
		if(m == null) return false;
		if(m.hasEnchantmentGlintOverride() && m.getEnchantmentGlintOverride() == on) return false;
		m.setEnchantmentGlintOverride(on);
		List<Component> lore = m.lore() == null ? new ArrayList<>() : new ArrayList<>(m.lore());
		for(int i = 0; i < lore.size(); i++) {
			if(Utils.plain(lore.get(i)).startsWith(STATE_PREFIX)) lore.set(i, Utils.mm(stateLine(on)));
		}
		m.lore(lore);
		it.setItemMeta(m);
		return true;
	}

	private static String stateLine(boolean on) {
		return "<gray>" + STATE_PREFIX + (on ? "<green><bold>ON" : "<red><bold>OFF");
	}
}
