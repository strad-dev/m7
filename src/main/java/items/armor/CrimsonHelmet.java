package items.armor;

import damage.Rarity;
import damage.ReforgeId;
import items.ItemFactory;
import items.Wearable;
import org.bukkit.Material;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/** Infernal Crimson Helmet: what the Diamond Necron Head becomes under {@code plugin/KuudraArmor} CRIMSON. Never in the palette. */
public final class CrimsonHelmet implements Wearable {
	public static final CrimsonHelmet INSTANCE = new CrimsonHelmet();

	private CrimsonHelmet() {}

	@Override
	public Material material() {
		return Material.PLAYER_HEAD;
	}

	@Override
	public String baseName() {
		return "Infernal Crimson Helmet";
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
		return ItemFactory.withId(ItemFactory.head(colouredName(reforge), "crimsonHelmet",
				"ewogICJ0aW1lc3RhbXAiIDogMTY0NTUwNDM1MTEzMSwKICAicHJvZmlsZUlkIiA6ICI4ODBiZWMwYTE0MmM0YzRlYTJlZjliMTFiMTBkNWNiNyIsCiAgInByb2ZpbGVOYW1lIiA6ICJmZ2FiIiwKICAic2lnbmF0dXJlUmVxdWlyZWQiIDogdHJ1ZSwKICAidGV4dHVyZXMiIDogewogICAgIlNLSU4iIDogewogICAgICAidXJsIiA6ICJodHRwOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlLzUwN2Q2YmY3NjExMTkwZWQ5YzU4MGQ4Yzg3YzI5NjA1OTIxNjIzMGM5NTAxZWVjNjM1OWUwZDYwZWM4NDc1OGUiCiAgICB9CiAgfQp9",
				"n6vmERgORv0ij8m7OHB6c6SGWPNOl+XBFJBDZ8q8dLE129PHrbjuJp9wIBU88bYWYBpEqwXtYIyGJWUxUVfYuyFwFq8OO3/DdstGdcqy9k79kVRT+irCEQ3EHKJQOwe1VFpTjitzlNqUZLPhp4rNc/FTU8HTqD12nTSSqB/PPkZNyIxlunxKp8P40r4cV+1NcMoR6pWro5B4w3E0uVRnYvEFzjXNBm+p7K0icrBe47GsWOtgsWc8GCd3nOsdN9+A2t4nm6yvP8I/F9LFs2Cu/9n+Dk4oCRm+d1B2Nppc7B/WY/tFDlx1+MDIaOyJ0jaEAEIqkZ4YVAT7N3GUwCZg0qbPj1nZePx+Xznrv96rF80YDn2h6I8oZKKtqgQXFMEA8ZtXUTz90k99p0sJckran7xxZmYO/oS2XfITbXo+yd06kyFsjEHbbVOPyZSB5eS0VMp5Gm/PoUoktqPlMpos8kU2VDiub7AT6aI3xU3sHdn4CCmcwXdj2cvORV8B28/z1e/iAfb7EGm8+oIqJvSUu334uAbVUt3zFmQXxLbF3R5ixPEMCg9kw/r9GEH3wJk1TTbHp/9zt1fHorRt2kHich11nFzZ7s6VzvnrvT/Pc8ntal61/U40PgU036DpWdgYVWC1TZw6DXWR7FR1G8zGeb3sA9e9O17ieNx+zroAZfA="), "INFERNAL_CRIMSON_HELMET");
	}

	@Override
	public EquipmentSlot slot() {
		return EquipmentSlot.HEAD;
	}
}
