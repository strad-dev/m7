package plugin;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import items.util.AutostepTalisman;
import items.util.GravityTalisman;
import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class Talismans {
	private Talismans() {}

	public static final double STEP_HEIGHT = 1.2, GRAVITY = 0.2;

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Map<UUID, Prefs> CACHE = new HashMap<>();
	private static final Map<UUID, Boolean> GRAVITY_ON = new HashMap<>();
	private static final Map<UUID, Autostep> AUTOSTEP_ON = new HashMap<>();
	private static final Map<UUID, Integer> LAST_TOGGLE = new HashMap<>();
	private static BukkitTask task;

	/** Autostep Talisman setting, in cycle order. {@link #id} is what the file stores; the network mirrors it. */
	public enum Autostep {
		ON("on", "On"),
		SNEAK("sneak", "Off When Sneaking"),
		OFF("off", "Off");

		public final String id;
		public final String displayName;

		Autostep(String id, String displayName) {
			this.id = id;
			this.displayName = displayName;
		}

		/** Null if unknown. {@code true}/{@code false} are the old boolean files. */
		public static Autostep parse(String s) {
			if(s == null) return null;
			return switch(s.toLowerCase(Locale.ROOT)) {
				case "on", "true", "enabled", "yes" -> ON;
				case "sneak", "offwhensneaking", "off_when_sneaking", "sneaking" -> SNEAK;
				case "off", "false", "disabled", "no" -> OFF;
				default -> null;
			};
		}

		public Autostep next() {
			return values()[(ordinal() + 1) % values().length];
		}

		public Autostep previous() {
			return values()[(ordinal() + values().length - 1) % values().length];
		}

		/** Step height 1.2 right now. */
		public boolean steps(boolean sneaking) {
			return this == ON || (this == SNEAK && !sneaking);
		}
	}

	/** {@code autostep} is a string ({@link Autostep#id}); Gson reads an old boolean file's {@code true}/{@code false} into it. */
	private static final class Prefs {
		String autostep;
		boolean gravity;

		Autostep autostep() {
			Autostep a = Autostep.parse(autostep);
			return a == null ? Autostep.OFF : a;
		}
	}

	public static final Listener LISTENER = new Listener() {
		@EventHandler
		public void onQuit(PlayerQuitEvent e) {
			UUID id = e.getPlayer().getUniqueId();
			CACHE.remove(id);
			GRAVITY_ON.remove(id);
			AUTOSTEP_ON.remove(id);
			LAST_TOGGLE.remove(id);
		}

		@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
		public void onSneak(PlayerToggleSneakEvent e) {
			apply(e.getPlayer(), e.isSneaking());
		}

		@EventHandler(priority = EventPriority.LOWEST)
		public void onInteract(PlayerInteractEvent e) {
			if(e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
			if(GravityTalisman.INSTANCE.matches(e.getItem())) {
				e.setCancelled(true);
				toggleGravity(e.getPlayer());
			} else if(AutostepTalisman.INSTANCE.matches(e.getItem())) {
				e.setCancelled(true);
				cycleAutostep(e.getPlayer());
			}
		}

		@EventHandler(priority = EventPriority.LOWEST)
		public void onInventoryClick(InventoryClickEvent e) {
			if(e.getClick() != ClickType.RIGHT || e.getView().getTopInventory().getType() != InventoryType.CRAFTING) return;
			if(!(e.getWhoClicked() instanceof Player p)) return;
			ItemStack cursor = e.getCursor();
			if(cursor != null && !cursor.getType().isAir()) return;
			if(GravityTalisman.INSTANCE.matches(e.getCurrentItem())) {
				e.setCancelled(true);
				toggleGravity(p);
			} else if(AutostepTalisman.INSTANCE.matches(e.getCurrentItem())) {
				e.setCancelled(true);
				cycleAutostep(p);
			}
		}
	};

	public static Autostep autostep(Player p) {
		return prefs(p.getUniqueId()).autostep();
	}

	public static Autostep autostepOn(Player p) {
		return AUTOSTEP_ON.computeIfAbsent(p.getUniqueId(), id -> prefs(id).autostep());
	}

	public static boolean gravity(Player p) {
		return prefs(p.getUniqueId()).gravity;
	}

	public static boolean gravityOn(Player p) {
		return GRAVITY_ON.computeIfAbsent(p.getUniqueId(), id -> prefs(id).gravity);
	}

	public static void setAutostep(Player p, Autostep a) {
		Prefs prefs = prefs(p.getUniqueId());
		prefs.autostep = a.id;
		save(p.getUniqueId(), prefs);
		AUTOSTEP_ON.put(p.getUniqueId(), a);
		apply(p);
	}

	public static void setGravity(Player p, boolean on) {
		Prefs prefs = prefs(p.getUniqueId());
		prefs.gravity = on;
		save(p.getUniqueId(), prefs);
		GRAVITY_ON.put(p.getUniqueId(), on);
		apply(p);
	}

	public static void resetToSettings() {
		for(Player p : Bukkit.getOnlinePlayers()) {
			Prefs prefs = prefs(p.getUniqueId());
			GRAVITY_ON.put(p.getUniqueId(), prefs.gravity);
			AUTOSTEP_ON.put(p.getUniqueId(), prefs.autostep());
		}
	}

	private static boolean sameTick(Player p) {
		int tick = Bukkit.getCurrentTick();
		Integer last = LAST_TOGGLE.put(p.getUniqueId(), tick);
		return last != null && last == tick;
	}

	private static void cycleAutostep(Player p) {
		if(sameTick(p)) return;
		Autostep a = autostepOn(p).next();
		AUTOSTEP_ON.put(p.getUniqueId(), a);
		apply(p);
		p.sendMessage(Utils.msg(switch(a) {
			case ON -> "<green>Autostep Talisman: ON <dark_gray>(step height " + STEP_HEIGHT + ")";
			case SNEAK -> "<yellow>Autostep Talisman: OFF WHEN SNEAKING";
			case OFF -> "<red>Autostep Talisman: OFF <dark_gray>(vanilla step height)";
		}));
	}

	private static void toggleGravity(Player p) {
		if(sameTick(p)) return;
		boolean on = !gravityOn(p);
		GRAVITY_ON.put(p.getUniqueId(), on);
		apply(p);
		p.sendMessage(Utils.msg(on ? "<green>Gravity Talisman: ON <dark_gray>(gravity " + GRAVITY + ")"
				: "<red>Gravity Talisman: OFF <dark_gray>(vanilla gravity)"));
	}

	public static void start() {
		if(task != null) return;
		task = Bukkit.getScheduler().runTaskTimer(M7.getInstance(), () -> {
			for(Player p : Bukkit.getOnlinePlayers()) apply(p);
		}, 1L, 1L);
	}

	public static void stop() {
		if(task != null) task.cancel();
		task = null;
		for(Player p : Bukkit.getOnlinePlayers()) {
			setBase(p, Attribute.STEP_HEIGHT, null);
			setBase(p, Attribute.GRAVITY, null);
		}
		CACHE.clear();
		GRAVITY_ON.clear();
		AUTOSTEP_ON.clear();
		LAST_TOGGLE.clear();
	}

	private static void apply(Player p) {
		apply(p, p.isSneaking());
	}

	/** {@code sneaking} from the sneak event, which fires before {@link Player#isSneaking()} changes. */
	private static void apply(Player p, boolean sneaking) {
		boolean gravity = gravityOn(p);
		Autostep autostep = autostepOn(p);
		setBase(p, Attribute.STEP_HEIGHT, autostep.steps(sneaking) ? STEP_HEIGHT : null);
		setBase(p, Attribute.GRAVITY, gravity ? GRAVITY : null);
		org.bukkit.inventory.PlayerInventory inv = p.getInventory();
		for(int i = 0; i < inv.getSize(); i++) {
			ItemStack it = inv.getItem(i);
			if(showState(it, gravity, autostep)) inv.setItem(i, it);
		}
		ItemStack cursor = p.getItemOnCursor();
		if(showState(cursor, gravity, autostep)) p.setItemOnCursor(cursor);
	}

	private static boolean showState(ItemStack it, boolean gravity, Autostep autostep) {
		if(it == null) return false;
		if(it.getType() == GravityTalisman.INSTANCE.material()) return GravityTalisman.INSTANCE.showState(it, gravity);
		if(it.getType() == AutostepTalisman.INSTANCE.material()) return AutostepTalisman.INSTANCE.showState(it, autostep);
		return false;
	}

	private static void setBase(Player p, Attribute attribute, Double value) {
		AttributeInstance inst = p.getAttribute(attribute);
		if(inst == null) return;
		double target = value == null ? inst.getDefaultValue() : value;
		if(inst.getBaseValue() != target) inst.setBaseValue(target);
	}

	private static Prefs prefs(UUID uuid) {
		return CACHE.computeIfAbsent(uuid, Talismans::read);
	}

	private static Path file(UUID uuid) throws Exception {
		return Catalog.dataDir().resolve("talismans/" + uuid + ".json");
	}

	private static Prefs read(UUID uuid) {
		try {
			Path p = file(uuid);
			if(Files.exists(p)) {
				try(Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
					Prefs prefs = GSON.fromJson(r, Prefs.class);
					if(prefs != null) return prefs;
				}
			}
		} catch(Exception e) {
			M7.getInstance().getLogger().warning("Failed to read talismans for " + uuid + ": " + e);
		}
		return new Prefs();
	}

	private static void save(UUID uuid, Prefs prefs) {
		try {
			Path file = file(uuid);
			Path parent = file.getParent();
			if(parent != null) Files.createDirectories(parent);
			Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
			try(Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
				GSON.toJson(prefs, w);
			}
			try {
				Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
			} catch(AtomicMoveNotSupportedException ex) {
				Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch(Exception e) {
			M7.getInstance().getLogger().warning("Failed to save talismans for " + uuid + ": " + e);
		}
	}
}
