package items.armor;

import damage.Rarity;
import damage.ReforgeId;
import items.ItemFactory;
import items.Wearable;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/** Infernal Crimson Leggings: what Necron's leggings become under {@code plugin/KuudraArmor} CRIMSON. Never in the palette. */
public final class CrimsonLeggings implements Wearable {
	public static final CrimsonLeggings INSTANCE = new CrimsonLeggings();

	private CrimsonLeggings() {}

	@Override
	public Material material() {
		return Material.LEATHER_LEGGINGS;
	}

	@Override
	public String baseName() {
		return "Infernal Crimson Leggings";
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
		return ItemFactory.withId(ItemFactory.leather(material(), Color.fromRGB(230, 97, 5), colouredName(reforge)), "INFERNAL_CRIMSON_LEGGINGS");
	}

	@Override
	public EquipmentSlot slot() {
		return EquipmentSlot.LEGS;
	}
}
