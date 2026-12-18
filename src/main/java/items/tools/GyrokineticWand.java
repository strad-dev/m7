package items.tools;

import damage.Rarity;
import damage.ReforgeId;
import items.AbilityItem;
import items.Cast;
import items.ItemFactory;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import plugin.M7;
import plugin.Utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** LEFT-click ability; right-click isn't one, so interact cancel and entity-interact block are both off. */
public final class GyrokineticWand implements AbilityItem {
	public static final GyrokineticWand INSTANCE = new GyrokineticWand();

	private GyrokineticWand() {}

	@Override
	public String loreId() {
		return "skyblock/combat/gyro";
	}

	@Override
	public Material material() {
		return Material.BLAZE_ROD;
	}

	@Override
	public String baseName() {
		return "Gyrokinetic Wand";
	}

	@Override
	public Rarity baseRarity() {
		return Rarity.EPIC;
	}

	@Override
	public ReforgeId defaultReforge() {
		return ReforgeId.NONE;
	}

	@Override
	public ItemStack build(ReforgeId reforge) {
		return ItemFactory.item(material(), colouredName(reforge), loreId(), "GYROKINETIC_WAND");
	}

	@Override
	public boolean cancelsInteract() {
		return false;
	}

	@Override
	public boolean allowsEntityInteract() {
		return true;
	}

	@Override
	public boolean suppressesBlockBreak() {
		return true;
	}

	@Override
	public boolean hasLeftClick() {
		return true;
	}

	@Override
	public int cooldownTicks() {
		return 600; // 30s
	}

	@Override
	public boolean onLeftClick(Cast cast) {
		gyro(cast.player());
		return true;
	}

	public static void gyro(Player p) {
		RayTraceResult result = p.rayTraceBlocks(24);
		if(result == null) {
			return;
		}
		Location l = result.getHitBlock().getLocation();
		p.getWorld().spawnParticle(Particle.PORTAL, l, 128);
		l.setY(l.getY() + 1);
		new BukkitRunnable() {
			float pitch = 0.5f;

			@Override
			public void run() {
				if(pitch >= 2.0f) {
					cancel();
					return;
				}
				Utils.playLocalSound(p, Sound.ENTITY_ENDERMAN_TELEPORT, 2.0f, pitch);
				pitch += 0.025f;
			}
		}.runTaskTimer(M7.getInstance(), 0L, 1L);

		Material[] blockTypes = {Material.OBSIDIAN, Material.PURPLE_CONCRETE, Material.PURPLE_STAINED_GLASS};
		World world = Objects.requireNonNull(l.getWorld());
		List<BlockDisplay> blocks = new ArrayList<>();
		List<Vector> startPositions = new ArrayList<>();

		for(double angle = 0; angle < Math.PI * 2; angle += Math.PI / 32) {
			double x = l.getX() + Math.cos(angle) * 10;
			double z = l.getZ() + Math.sin(angle) * 10;
			Location blockLoc = new Location(world, x, airAbove(world, x, l.getY(), z), z);

			Material blockType = blockTypes[(int) (Math.random() * blockTypes.length)];
			blocks.add(world.spawn(blockLoc, BlockDisplay.class, d -> {
				d.setBlock(blockType.createBlockData());
				d.setTransformation(new Transformation(new Vector3f(-0.5f, 0, -0.5f), new AxisAngle4f(), new Vector3f(1, 1, 1), new AxisAngle4f()));
				d.setTeleportDuration(2);
				d.setPersistent(false);
			}));
			startPositions.add(blockLoc.toVector());
		}

		new BukkitRunnable() {
			int tick = 0;
			final double TOTAL_TICKS = 60.0; // 3 seconds
			final double CONVERGE_TICKS = 40.0; // 2 seconds to converge

			@Override
			public void run() {
				if(tick >= TOTAL_TICKS) {
					blocks.forEach(block -> {
						if(block.isValid()) {
							block.remove();
						}
					});
					cancel();
					return;
				}

				double progress = Math.min(tick / CONVERGE_TICKS, 1.0);

				for(int i = 0; i < blocks.size(); i++) {
					BlockDisplay block = blocks.get(i);
					if(!block.isValid()) continue;

					Vector startLoc = startPositions.get(i);

					Vector direction = l.toVector().subtract(startLoc);
					Vector currentPos = startLoc.clone().add(direction.multiply(progress));

					if(progress < 1.0) {
						Vector wobble = new Vector((Math.random() - 0.5) * 4, (Math.random() - 0.5) * 4, (Math.random() - 0.5) * 4);

						currentPos.add(wobble);
					} else {
						Vector wobble = new Vector((Math.random() - 0.5) * 2, (Math.random() - 0.5) * 2, (Math.random() - 0.5) * 2);
						currentPos = l.toVector().add(wobble);
					}

					currentPos.setY(Math.max(currentPos.getY(), airAbove(world, currentPos.getX(), l.getY(), currentPos.getZ())));

					Location now = block.getLocation();
					block.teleport(now.add(currentPos.subtract(now.toVector()).multiply(0.3)));
				}

				tick++;
			}
		}.runTaskTimer(M7.getInstance(), 0L, 1L);

		for(Entity e : Objects.requireNonNull(l.getWorld()).getNearbyEntities(l, 10, 10, 10)) {
			// Immune: the Watcher, villager NPCs (Mort/Wizard) and bosses (withers, ender dragons).
			if(e instanceof LivingEntity entity && !(entity instanceof Player) && !(entity instanceof Wither)
					&& !(entity instanceof EnderDragon)
					&& !(entity instanceof Villager)
					&& !entity.getScoreboardTags().contains("TASWatcher")) {
				new BukkitRunnable() {
					int tick = 0;

					@Override
					public void run() {
						if(tick >= 60) { // 3 seconds * 20 ticks
							cancel();
							return;
						}

						if(tick < 10) { // First 0.5 seconds - pull in
							Location entityLoc = entity.getLocation();
							double x = (l.getX() - entityLoc.getX()) / 5;
							double y = (l.getY() - entityLoc.getY()) / 5;
							double z = (l.getZ() - entityLoc.getZ()) / 5;
							entity.setVelocity(new Vector(x, y, z));
						} else { // Next 2.5 seconds - keep at rift
							entity.teleport(l);
						}

						tick++;
					}
				}.runTaskTimer(M7.getInstance(), 0L, 1L);
			}
		}
	}

	private static double airAbove(World world, double x, double fromY, double z) {
		int bx = Location.locToBlock(x);
		int bz = Location.locToBlock(z);
		double y = fromY;
		while(!world.getBlockAt(bx, Location.locToBlock(y), bz).getType().isAir() && y < world.getMaxHeight()) {
			y++;
		}
		return y + 0.05;
	}
}
