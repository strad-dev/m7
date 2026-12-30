package items.armor;

import damage.Rarity;
import damage.ReforgeId;
import items.ItemFactory;
import items.Wearable;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/** Infernal Terror Chestplate: what Necron's chestplate becomes under {@code plugin/KuudraArmor} TERROR. Never in the palette. */
public final class TerrorChestplate implements Wearable {
	public static final TerrorChestplate INSTANCE = new TerrorChestplate();

	private TerrorChestplate() {}

	@Override
	public Material material() {
		return Material.LEATHER_CHESTPLATE;
	}

	@Override
	public String baseName() {
		return "Infernal Terror Chestplate";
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
		return ItemFactory.withId(ItemFactory.leather(material(), Color.fromRGB(62, 5, 175), colouredName(reforge)), "INFERNAL_TERROR_CHESTPLATE");
	}

	@Override
	public EquipmentSlot slot() {
		return EquipmentSlot.CHEST;
	}
}
