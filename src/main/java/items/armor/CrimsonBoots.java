package items.armor;

import damage.Rarity;
import damage.ReforgeId;
import items.ItemFactory;
import items.Wearable;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/** Infernal Crimson Boots: what Necron's boots become under {@code plugin/KuudraArmor} CRIMSON. Never in the palette. */
public final class CrimsonBoots implements Wearable {
	public static final CrimsonBoots INSTANCE = new CrimsonBoots();

	private CrimsonBoots() {}

	@Override
	public Material material() {
		return Material.LEATHER_BOOTS;
	}

	@Override
	public String baseName() {
		return "Infernal Crimson Boots";
	}

	@Override
	public Rarity baseRarity() {
		return Rarity.LEGENDARY;
	}

	@Override
	public ReforgeId defaultReforge() {
		return ReforgeId.ANCIENT;
	}

	@Override
	public ItemStack build(ReforgeId reforge) {
		return ItemFactory.withId(ItemFactory.leather(material(), Color.fromRGB(230, 83, 0), colouredName(reforge)), "INFERNAL_CRIMSON_BOOTS");
	}

	@Override
	public EquipmentSlot slot() {
		return EquipmentSlot.FEET;
	}
}
