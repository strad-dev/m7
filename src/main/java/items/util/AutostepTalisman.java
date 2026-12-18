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
import plugin.Talismans.Autostep;
import plugin.Utils;

import java.util.ArrayList;
import java.util.List;

public final class AutostepTalisman implements Item {
	public static final AutostepTalisman INSTANCE = new AutostepTalisman();

	private static final String STATE_PREFIX = "Currently: ";

	private AutostepTalisman() {}

	@Override
	public Material material() {
		return Material.RABBIT_FOOT;
	}

	@Override
	public String baseName() {
		return "Autostep Talisman";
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
		ItemStack it = ItemFactory.item(material(), colouredName(reforge), loreId(), "AUTOSTEP_TALISMAN");
		ItemMeta m = it.getItemMeta();
		if(m == null) return it;
		List<Component> lore = m.lore() == null ? new ArrayList<>() : new ArrayList<>(m.lore());
		for(String line : List.of(
				"<gray>Right-click it in your hand, or in",
				"<gray>your inventory, to switch your step",
				"<gray>height between <green>" + Talismans.STEP_HEIGHT + "</green>, vanilla <green>0.6</green>",
				"<gray>while sneaking, and vanilla <green>0.6</green>.",
				"",
				"<gray>Each run starts on your Autostep",
				"<gray>Talisman dungeon setting.",
				"",
				stateLine(Autostep.OFF),
				"",
				"<" + effectiveRarity().colour() + "><bold>" + effectiveRarity().display() + " ACCESSORY")) {
			lore.add(Utils.mm(line));
		}
		m.lore(lore);
		it.setItemMeta(m);
		return it;
	}

	public boolean showState(ItemStack it, Autostep state) {
		if(!matches(it)) return false;
		ItemMeta m = it.getItemMeta();
		if(m == null) return false;
		List<Component> lore = m.lore() == null ? new ArrayList<>() : new ArrayList<>(m.lore());
		String want = Utils.plain(Utils.mm(stateLine(state)));
		boolean glint = state != Autostep.OFF;
		boolean changed = !m.hasEnchantmentGlintOverride() || m.getEnchantmentGlintOverride() != glint;
		for(int i = 0; i < lore.size(); i++) {
			if(Utils.plain(lore.get(i)).startsWith(STATE_PREFIX) && !Utils.plain(lore.get(i)).equals(want)) {
				lore.set(i, Utils.mm(stateLine(state)));
				changed = true;
			}
		}
		if(!changed) return false;
		m.setEnchantmentGlintOverride(glint);
		m.lore(lore);
		it.setItemMeta(m);
		return true;
	}

	private static String stateLine(Autostep state) {
		return "<gray>" + STATE_PREFIX + switch(state) {
			case ON -> "<green><bold>ON";
			case SNEAK -> "<yellow><bold>OFF WHEN SNEAKING";
			case OFF -> "<red><bold>OFF";
		};
	}
}
