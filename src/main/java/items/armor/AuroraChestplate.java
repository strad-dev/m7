package items.armor;

import damage.Rarity;
import damage.ReforgeId;
import items.ItemFactory;
import items.Wearable;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/** Infernal Aurora Chestplate: what Storm's chestplate becomes under {@code plugin/KuudraArmor}. Never in the palette. */
public final class AuroraChestplate implements Wearable {
	public static final AuroraChestplate INSTANCE = new AuroraChestplate();

	private AuroraChestplate() {}

	@Override
	public Material material() {
		return Material.LEATHER_CHESTPLATE;
	}

	@Override
	public String baseName() {
		return "Infernal Aurora Chestplate";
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
	public List<ReforgeId> reforges() {
		return List.of(ReforgeId.ANCIENT, ReforgeId.LOVING);
	}

	@Override
	public ItemStack build(ReforgeId reforge) {
		return ItemFactory.withId(ItemFactory.leather(material(), Color.fromRGB(40, 65, 241), colouredName(reforge)), "INFERNAL_AURORA_CHESTPLATE");
	}

	@Override
	public EquipmentSlot slot() {
		return EquipmentSlot.CHEST;
	}
}
