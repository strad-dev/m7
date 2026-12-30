package damage;

import items.Item;
import items.ItemRegistry;
import items.armor.CrimsonBoots;
import items.armor.CrimsonChestplate;
import items.armor.CrimsonHelmet;
import items.armor.CrimsonLeggings;
import net.minecraft.server.MinecraftServer;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.ComplexEntityPart;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wither;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import plugin.M7;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Infernal Crimson's tiered bonus, 2+ pieces (wiki): a melee hit gains a stack, at most every 1.5/1/0.5s at 2/3/4
 * pieces, {@link #MAX_STACKS} max, lost one at a time after 4/7/10s without a gain. Per stack +10% additive melee
 * damage ({@link #damagePercent}) and +0.1 swing range ({@link #swingRange}; reach only, via {@link #start}'s modifier,
 * not Cleave). Ferocity not modelled.
 * <p>
 * At max stacks each gain also swipes at the enemy under the crosshair (else the nearest), hitting every enemy in its
 * path: the last melee hit with its additive factor taken out, times 1/2/3 at 2/3/4 pieces, x2 on that first enemy. Wiki: additive damage LOWERS the
 * swipe. Fits the owner's Basic measurements (4/4 223k hit, 57k swipe; 2/4 194k, 16.6k) at one additive of ~1070%.
 * The swipe's shape isn't published: here a 90° arc out to the player's reach, centred on the first enemy.
 * <p>
 * Main-thread only. Cleared at run start by {@link #reset()}.
 */
public final class Dominus {
	private Dominus() {}

	public static final int MAX_STACKS = 10;
	private static final double DAMAGE_PER_STACK = 10;
	private static final double RANGE_PER_STACK = 0.1;
	private static final double SWIPE_HALF_ANGLE = 45;
	private static final double FIRST_ENEMY_FACTOR = 2.0;

	private static final Set<Item> PIECES = Set.of(CrimsonHelmet.INSTANCE, CrimsonChestplate.INSTANCE,
			CrimsonLeggings.INSTANCE, CrimsonBoots.INSTANCE);

	private static final Map<UUID, Integer> stacks = new HashMap<>();
	private static final Map<UUID, Integer> lastGain = new HashMap<>();
	private static final Map<UUID, Integer> lastChange = new HashMap<>();

	public static int pieces(Player p) {
		int n = 0;
		for(ItemStack it : p.getInventory().getArmorContents()) {
			// Null = empty slot or not ours, and Set.of's contains(null) throws.
			Item item = ItemRegistry.of(it);
			if(item != null && PIECES.contains(item)) n++;
		}
		return n;
	}

	/** Live stacks, after decay; 0 without 2+ pieces. */
	public static int stacks(Player p) {
		int pieces = pieces(p);
		if(pieces < 2) return 0;
		UUID id = p.getUniqueId();
		int n = stacks.getOrDefault(id, 0);
		if(n == 0) return 0;
		int decayTicks = decaySeconds(pieces) * 20;
		int now = MinecraftServer.currentTick;
		int since = lastChange.getOrDefault(id, now);
		int lost = Math.min(n, (now - since) / decayTicks);
		if(lost > 0) {
			n -= lost;
			stacks.put(id, n);
			lastChange.put(id, since + lost * decayTicks);
		}
		return n;
	}

	/** Additive percent on a melee hit. */
	public static double damagePercent(Player p) {
		return stacks(p) * DAMAGE_PER_STACK;
	}

	public static double swingRange(Player p) {
		return stacks(p) * RANGE_PER_STACK;
	}

	/**
	 * From {@code CustomItems.meleeAttack} after the hit is dealt. {@code sbDamage} is that hit; the swipe divides out
	 * the additive {@code Damage.finish} recorded for it.
	 */
	public static void onMeleeHit(Player p, double sbDamage) {
		if(p == null) return;
		int pieces = pieces(p);
		if(pieces < 2) return;
		UUID id = p.getUniqueId();
		int now = MinecraftServer.currentTick;
		Integer last = lastGain.get(id);
		if(last != null && now - last < cooldownTicks(pieces)) return;
		int n = Math.min(MAX_STACKS, stacks(p) + 1);
		stacks.put(id, n);
		lastGain.put(id, now);
		lastChange.put(id, now);
		if(n >= MAX_STACKS && sbDamage > 0) {
			swipe(p, sbDamage / (1 + Damage.lastMeleeAdditive(p) / 100.0) * (pieces - 1));
		}
	}

	private static void swipe(Player p, double each) {
		AttributeInstance range = p.getAttribute(Attribute.ENTITY_INTERACTION_RANGE);
		double reach = range == null ? 3.0 : range.getValue();
		Vector from = p.getLocation().toVector();
		List<LivingEntity> inReach = new ArrayList<>();
		for(Entity e : p.getNearbyEntities(reach + 2, reach + 2, reach + 2)) {
			if(swipeable(e) && horizontal(from, (LivingEntity) e).length() - e.getWidth() / 2 <= reach) inReach.add((LivingEntity) e);
		}
		LivingEntity first = crosshairTarget(p, reach);
		if(first == null) {
			first = inReach.stream().min(Comparator.comparingDouble(m -> m.getLocation().distanceSquared(p.getLocation()))).orElse(null);
		}
		if(first == null) return;
		Vector dir = horizontal(from, first);
		Damage.dealSecondary(first, each * FIRST_ENEMY_FACTOR, DamageKind.CLEAVE, p);
		for(LivingEntity mob : inReach) {
			if(mob.equals(first)) continue;
			Vector to = horizontal(from, mob);
			if(dir.lengthSquared() > 1e-6 && to.lengthSquared() > 1e-6 && Math.toDegrees(to.angle(dir)) > SWIPE_HALF_ANGLE) continue;
			Damage.dealSecondary(mob, each, DamageKind.CLEAVE, p);
		}
	}

	/** The living enemy the crosshair is on within reach, a dragon part read as its dragon; null if none. */
	private static LivingEntity crosshairTarget(Player p, double reach) {
		Location eye = p.getEyeLocation();
		RayTraceResult r = p.getWorld().rayTrace(eye, eye.getDirection(), reach, FluidCollisionMode.NEVER, true, 0.0,
				e -> e != p && (e instanceof ComplexEntityPart || swipeable(e)));
		if(r == null || r.getHitEntity() == null) return null;
		Entity e = r.getHitEntity();
		if(e instanceof ComplexEntityPart part) e = part.getParent();
		return swipeable(e) ? (LivingEntity) e : null;
	}

	private static boolean swipeable(Entity e) {
		if(!(e instanceof LivingEntity mob) || mob instanceof Player) return false;
		if(mob.isDead() || mob.getHealth() <= 0) return false;
		return !(mob instanceof Wither w && w.getInvulnerableTicks() != 0);
	}

	private static Vector horizontal(Vector from, LivingEntity mob) {
		return mob.getLocation().toVector().subtract(from).setY(0);
	}

	private static int cooldownTicks(int pieces) {
		return switch(pieces) {
			case 2 -> 30;
			case 3 -> 20;
			default -> 10;
		};
	}

	private static int decaySeconds(int pieces) {
		return switch(pieces) {
			case 2 -> 4;
			case 3 -> 7;
			default -> 10;
		};
	}

	private static NamespacedKey rangeKey() {
		return new NamespacedKey(M7.getInstance(), "dominus_range");
	}

	/** Keeps each player's reach modifier at their live swing range, decay included. Started from {@code M7}. */
	public static void start() {
		Bukkit.getScheduler().runTaskTimer(M7.getInstance(), () -> {
			for(Player p : Bukkit.getOnlinePlayers()) applyRange(p);
		}, 5L, 5L);
	}

	private static void applyRange(Player p) {
		AttributeInstance attr = p.getAttribute(Attribute.ENTITY_INTERACTION_RANGE);
		if(attr == null) return;
		double want = swingRange(p);
		AttributeModifier current = attr.getModifier(rangeKey());
		double have = current == null ? 0 : current.getAmount();
		if(have == want) return;
		if(current != null) attr.removeModifier(current);
		if(want > 0) {
			attr.addModifier(new AttributeModifier(rangeKey(), want, AttributeModifier.Operation.ADD_NUMBER,
					EquipmentSlotGroup.ANY));
		}
	}

	/**
	 * Hypixel's action-bar stack count, {@code §6<n>ᝐ}, bold at max (format per SkyblockAddons' and SkyHanni's
	 * parsers). Empty at 0 stacks. Led by {@code Utils.sendActionBar}.
	 */
	public static String actionBarIndicator(Player p) {
		int n = stacks(p);
		if(n <= 0) return "";
		return n >= MAX_STACKS ? "<gold><bold>" + n + "ᝐ</bold>" : "<gold>" + n + "ᝐ";
	}

	public static void reset() {
		stacks.clear();
		lastGain.clear();
		lastChange.clear();
	}
}
