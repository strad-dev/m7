package items.armor;

import damage.Rarity;
import damage.ReforgeId;
import items.ItemFactory;
import items.Wearable;
import org.bukkit.Material;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/** Infernal Terror Helmet: what the Diamond Necron Head becomes under {@code plugin/KuudraArmor} TERROR. Never in the palette. */
public final class TerrorHelmet implements Wearable {
	public static final TerrorHelmet INSTANCE = new TerrorHelmet();

	private TerrorHelmet() {}

	@Override
	public Material material() {
		return Material.PLAYER_HEAD;
	}

	@Override
	public String baseName() {
		return "Infernal Terror Helmet";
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
		return ItemFactory.withId(ItemFactory.head(colouredName(reforge), "terrorHelmet",
				"ewogICJ0aW1lc3RhbXAiIDogMTY0NTUwNDA2Njk0OCwKICAicHJvZmlsZUlkIiA6ICJkYmQ4MDQ2M2EwMzY0Y2FjYjI3OGNhODBhMDBkZGIxMyIsCiAgInByb2ZpbGVOYW1lIiA6ICJ4bG9nMjEiLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNGVhZGYyOTU0ZjE2MjlkNzkzZDdmNDY3MTgxYzQ0OWUxOGQ4OWFhNDk0MWJlYzNlYTUyMTFlNTkwOWJiNTY3IgogICAgfQogIH0KfQ==",
				"tgx0BCqEqcEz06DMCNGZSQGhm7TI0dX4aYS+gZGJogPQ9HhVglu8ia4a6zqp2UtfjGYk0PsW6tx9nSFXeGV5BBG3y+r0ODM4wyxQBIiiYGu5c4Wgsu1iHzCwA0ITOD2vtobd4fjz+7//bAy6iwCRDpBJmXvl+P9Vi/W7SfQNm6xSBXP/2pZLgUtJpPRVghHAiNgdQwbX4bOCQrDYf3fv3IXOYVhoodATBRC17bRD3t4Je1bgcuOPyyFf45jl1znHiCwNm3/F0Wd/7tnQ3Q5cxpJ+YEl7aDYdtL4MHVhit5eg+lL7VaSqm87LQCXIwuR0I7xIiyH38YSnkq6oYeaCEYER+Lw0IPrN8/bd5h+HVrPOOWaItdvx8oKMtrbI4jbNWzuDAxUO+0HL+O366QQRvJMRzIiDjE3SEb6WwdYuuIPKhS+kX2xwihp7QQBmykjH6RTj8+LZTBe0PynQFctz24dZXaPxzykLkELETI8OQ7o4omGLZEfGblbJBt6naiAK6FAH4+LCSi4qrpA7Mt+5u0SSVBYdKKrl4piM2BkMSsinkQ/t87Srs9ERHTZAnNT2YBwmF5tjx+/TF56JFcAX+fm1en/ZS398lw3iXcewLz5GyhCVjngViH3dhJbLDqSRRugUWUdeXbi3hTdmn7sSjgymAixlj2ATlkjBXx65tcQ="), "INFERNAL_TERROR_HELMET");
	}

	@Override
	public EquipmentSlot slot() {
		return EquipmentSlot.HEAD;
	}
}
