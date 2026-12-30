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

/** Infernal Aurora Leggings: what Storm's leggings become under {@code plugin/KuudraArmor}. Never in the palette. */
public final class AuroraLeggings implements Wearable {
	public static final AuroraLeggings INSTANCE = new AuroraLeggings();

	private AuroraLeggings() {}

	@Override
	public Material material() {
		return Material.LEATHER_LEGGINGS;
	}

	@Override
	public String baseName() {
		return "Infernal Aurora Leggings";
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
		return List.of(ReforgeId.ANCIENT, ReforgeId.NECROTIC);
	}

	@Override
	public ItemStack build(ReforgeId reforge) {
		return ItemFactory.withId(ItemFactory.leather(material(), Color.fromRGB(63, 86, 251), colouredName(reforge)), "INFERNAL_AURORA_LEGGINGS");
	}

	@Override
	public EquipmentSlot slot() {
		return EquipmentSlot.LEGS;
	}
}
