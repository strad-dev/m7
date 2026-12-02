package items.armor;

import damage.Rarity;
import damage.ReforgeId;
import items.ItemFactory;
import items.Wearable;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * Renowned Thermodynamic piece. No stats; 4/4 is a RATE bonus: the Terminator's 5-tick cooldown becomes 4. The old
 * 97.5% damage penalty is deleted.
 */
public final class ThermodynamicChestplate implements Wearable {
	public static final ThermodynamicChestplate INSTANCE = new ThermodynamicChestplate();

	private ThermodynamicChestplate() {}

	@Override
	public Material material() {
		return Material.LEATHER_CHESTPLATE;
	}

	@Override
	public String baseName() {
		return "Thermodynamic Chestplate";
	}

	@Override
	public Rarity baseRarity() {
		return Rarity.LEGENDARY;
	}

	@Override
	public ReforgeId defaultReforge() {
		return ReforgeId.RENOWNED;
	}

	@Override
	public ItemStack build(ReforgeId reforge) {
		return ItemFactory.withId(ItemFactory.leather(material(), Color.fromRGB(255, 112, 10), colouredName(reforge)), "THERMODYNAMIC_CHESTPLATE");
	}

	@Override
	public EquipmentSlot slot() {
		return EquipmentSlot.CHEST;
	}

	@Override
	public String setId() {
		return ThermodynamicHelmet.THERMODYNAMIC;
	}
}
