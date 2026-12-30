package items.armor;

import damage.Rarity;
import damage.ReforgeId;
import items.ItemFactory;
import items.Wearable;
import org.bukkit.Material;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/** Infernal Aurora Helmet: what Storm's helmet (Ancient) and Wither Goggles (Necrotic) become under {@code plugin/KuudraArmor}. Never in the palette. */
public final class AuroraHelmet implements Wearable {
	public static final AuroraHelmet INSTANCE = new AuroraHelmet();

	private AuroraHelmet() {}

	@Override
	public Material material() {
		return Material.PLAYER_HEAD;
	}

	@Override
	public String baseName() {
		return "Infernal Aurora Helmet";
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
		return ItemFactory.withId(ItemFactory.head(colouredName(reforge), "auroraHelmet",
				"ewogICJ0aW1lc3RhbXAiIDogMTY0NTUwNDQ1MDU0MCwKICAicHJvZmlsZUlkIiA6ICJjNTZlMjI0MmNiZWY0MWE2ODdlMzI2MGRjMGNmOTM2MSIsCiAgInByb2ZpbGVOYW1lIiA6ICJMSlI3MzEwMCIsCiAgInNpZ25hdHVyZVJlcXVpcmVkIiA6IHRydWUsCiAgInRleHR1cmVzIiA6IHsKICAgICJTS0lOIiA6IHsKICAgICAgInVybCIgOiAiaHR0cDovL3RleHR1cmVzLm1pbmVjcmFmdC5uZXQvdGV4dHVyZS8yY2MzZWE1MzQ1YzI4OGMyNGYxYWE3ZGQ4ZmM2MzI5NTU5N2QzZmIzNzRlMzE0ZjYwNTY0MGI4ZGVhMDZmZTNmIgogICAgfQogIH0KfQ==",
				"s4918cz/R4hVKBUvG2og/yofB3nKt9jumV+F5raQS/TCYxas37J5d2ES8fkJLJEskKBVVoYZD20ZlXhl3r+lpRWxFQ786MD4mIJb3Een23FStxz1luY00EcftpiwqaxqsO4ht8ykBoCDkBwiQruFWhZnTw3c+hRa0I+Kkr9YRkKORFG0+t6jFelDWdeFGu7VWFQGXTn7SnlnLjHVkImR0PlLxlO47/ZqFhn6BLmFtk9aNayD8Cg5ZllP1kmXRVErr/d1wqwFmV4+dx4dCQe2KmOUiOidZe4PQmLLWq0MDRfoZ+75w1L1OL/HEiufz+tqKECqF7TM3UwL5G+4IdpmQb6xBoTTQ9RsB4svt6XGryZ6tXx6g20mJxsw78Eizc75NV4M7RnD4G6UloucwRRyGwbuR99ZoBUbWfzkea6Wfrm+poPmdkfg3RWvaycs5wSsq8ufrJnUNMORO811lIiJyyeFPW5JSZ0F52DhDjfkvlDcjrwhBeuvSHf0gUU0EkQSk56Gbxltsh79JnVqbe97Vzhcx4acSFcoCirMXPMm+tt/bCF6zchpgxr98ibcO6097d7zBcvFlbpoKYgztvlhcaCvObszPHiYOAtYvCGcOuvFJ+nt7UyweAftKxT7W4rb6fCZa9jmw+0ZfYANGzkHwOwfXrmSz6kNzOObSeWXIww="), "INFERNAL_AURORA_HELMET");
	}

	@Override
	public EquipmentSlot slot() {
		return EquipmentSlot.HEAD;
	}
}
