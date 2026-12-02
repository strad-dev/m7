package wardrobe;

import damage.Difficulty;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;
import pets.PetType;
import pets.Pets;
import plugin.Catalog;
import plugin.M7;
import plugin.Menus;
import plugin.Utils;
import wardrobe.Wardrobes.Outfit;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class Wardrobe implements CommandExecutor, Listener {
	private static final int SIZE = 54, COLUMNS = 9, PET_ROW = 4;
	private static final int PREV_SLOT = 45, CLOSE_SLOT = 49, NEXT_SLOT = 53;
	private static final int BACK_SLOT = 48, REMOVE_SLOT = 50;
	private static final String[] PIECE_NAMES = {"Helmet", "Chestplate", "Leggings", "Boots", "Pet"};
	private static final int[] OPTION_SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25,
			28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43};

	@Override
	public boolean onCommand(@NonNull CommandSender sender, @NonNull Command command, @NonNull String label, String @NonNull [] args) {
		if(!(sender instanceof Player p)) {
			sender.sendMessage(Utils.msg("<red>Only players can open the wardrobe"));
			return true;
		}
		open(p, 0);
		return true;
	}


	private static void open(Player p, int page) {
		List<Outfit> sets = Wardrobes.load(p.getUniqueId());
		while(page > 0 && !canOpen(sets, page)) page--;
		MainHolder holder = new MainHolder(page, sets);
		holder.inv = Bukkit.createInventory(holder, SIZE,
				Utils.msg("<dark_gray>Wardrobe (Page " + (page + 1) + ")"));
		draw(p, holder);
		p.openInventory(holder.inv);
	}

	private static void draw(Player p, MainHolder holder) {
		Inventory gui = holder.inv;
		for(int col = 0; col < COLUMNS; col++) {
			int index = holder.page * COLUMNS + col;
			Outfit o = Wardrobes.at(holder.sets, index);
			boolean worn = isWorn(p, o);
			for(int piece = 0; piece < Wardrobes.PIECES; piece++) {
				ItemStack it = o.armor[piece];
				gui.setItem(piece * COLUMNS + col, it == null ? emptyPiece(index, piece) : withActions(it.clone(), index, worn));
			}
			gui.setItem(PET_ROW * COLUMNS + col, o.pet == null ? emptyPiece(index, PET_ROW) : petIcon(p, o.pet, index, worn));
		}
		for(int g = PREV_SLOT; g < SIZE; g++) gui.setItem(g, filler());
		if(holder.page > 0) gui.setItem(PREV_SLOT, button(Material.ARROW, "<green>Previous Page"));
		if(canOpen(holder.sets, holder.page + 1)) gui.setItem(NEXT_SLOT, button(Material.ARROW, "<green>Next Page"));
		gui.setItem(CLOSE_SLOT, button(Material.BARRIER, "<red>Close"));
	}

	private static boolean canOpen(List<Outfit> sets, int page) {
		if(page <= 0) return true;
		for(int i = page * COLUMNS; i < sets.size(); i++) if(!sets.get(i).isEmpty()) return true;
		for(int i = 0; i < page * COLUMNS; i++) if(i >= sets.size() || sets.get(i).isEmpty()) return false;
		return true;
	}

	private static boolean isWorn(Player p, Outfit o) {
		if(o.isEmpty()) return false;
		PlayerInventory inv = p.getInventory();
		ItemStack[] on = {inv.getHelmet(), inv.getChestplate(), inv.getLeggings(), inv.getBoots()};
		for(int k = 0; k < Wardrobes.PIECES; k++) if(!Objects.equals(Wardrobes.key(o.armor[k]), Wardrobes.key(on[k]))) return false;
		return o.pet == null || !Difficulty.manualPets() || Pets.equipped(p) == o.pet;
	}

	@EventHandler
	public void onClick(InventoryClickEvent e) {
		InventoryHolder top = e.getView().getTopInventory().getHolder();
		if(top instanceof MainHolder holder) {
			if(Menus.ignoreDoubleClick(e)) return;
			e.setCancelled(true);
			if(e.getWhoClicked() instanceof Player p) clickMain(p, holder, e);
		} else if(top instanceof PickerHolder holder) {
			if(Menus.ignoreDoubleClick(e)) return;
			e.setCancelled(true);
			if(e.getWhoClicked() instanceof Player p) clickPicker(p, holder, e);
		}
	}

	private static void clickMain(Player p, MainHolder holder, InventoryClickEvent e) {
		if(e.getClick() == ClickType.NUMBER_KEY) {
			int button = e.getHotbarButton();
			if(button >= 0 && button < COLUMNS) equip(p, holder, holder.page * COLUMNS + button);
			return;
		}
		int raw = e.getRawSlot();
		if(raw < 0 || raw >= SIZE) return;
		if(raw == CLOSE_SLOT) {
			p.closeInventory();
			return;
		}
		if(raw == PREV_SLOT && holder.page > 0) {
			later(() -> open(p, holder.page - 1));
			return;
		}
		if(raw == NEXT_SLOT && canOpen(holder.sets, holder.page + 1)) {
			later(() -> open(p, holder.page + 1));
			return;
		}
		if(raw >= PREV_SLOT || !isPlainClick(e.getClick())) return;
		int index = holder.page * COLUMNS + raw % COLUMNS;
		int piece = raw / COLUMNS;
		later(() -> openPicker(p, holder.page, index, piece));
	}

	private static boolean isPlainClick(ClickType c) {
		return c == ClickType.LEFT || c == ClickType.RIGHT || c == ClickType.SHIFT_LEFT || c == ClickType.SHIFT_RIGHT;
	}

	private static void equip(Player p, MainHolder holder, int index) {
		Outfit o = Wardrobes.at(holder.sets, index);
		if(o.isEmpty()) {
			p.sendMessage(Utils.msg("<red>Wardrobe slot " + (index + 1) + " is empty"));
			return;
		}
		if(Utils.isSpectator(p)) {
			p.sendMessage(Utils.msg("<red>You can't equip a set while spectating"));
			return;
		}
		PlayerInventory inv = p.getInventory();
		inv.setHelmet(copy(o.armor[0]));
		inv.setChestplate(copy(o.armor[1]));
		inv.setLeggings(copy(o.armor[2]));
		inv.setBoots(copy(o.armor[3]));
		if(o.pet != null && Difficulty.manualPets()) Pets.equip(p, o.pet, null);
		damage.Stats.invalidate(p);
		p.updateInventory();
		p.sendMessage(Utils.msg("<green>Equipped wardrobe slot " + (index + 1)));
		draw(p, holder);
	}


	private static void openPicker(Player p, int page, int index, int piece) {
		Outfit o = Wardrobes.at(Wardrobes.load(p.getUniqueId()), index);
		PickerHolder holder = new PickerHolder(page, index, piece);
		holder.inv = Bukkit.createInventory(holder, SIZE,
				Utils.msg("<dark_gray>Slot " + (index + 1) + ": " + PIECE_NAMES[piece]));
		for(int g = 0; g < SIZE; g++) holder.inv.setItem(g, filler());

		if(piece == PET_ROW) {
			for(PetType pet : PetType.values()) holder.pets.add(pet);
			for(int i = 0; i < holder.pets.size() && i < OPTION_SLOTS.length; i++) {
				PetType pet = holder.pets.get(i);
				holder.inv.setItem(OPTION_SLOTS[i], withSelect(stripAction(pet.icon(pet == o.pet, false)), pet == o.pet));
			}
		} else {
			String current = Wardrobes.key(o.armor[piece]);
			holder.armor.addAll(Catalog.wardrobeOptions(Catalog.WARDROBE_SLOTS.get(piece)));
			for(int i = 0; i < holder.armor.size() && i < OPTION_SLOTS.length; i++) {
				ItemStack it = holder.armor.get(i);
				holder.inv.setItem(OPTION_SLOTS[i], withSelect(it.clone(), Objects.equals(Wardrobes.key(it), current)));
			}
		}
		holder.inv.setItem(BACK_SLOT, button(Material.ARROW, "<green>Go Back"));
		holder.inv.setItem(CLOSE_SLOT, button(Material.BARRIER, "<red>Close"));
		holder.inv.setItem(REMOVE_SLOT, button(Material.LAVA_BUCKET, "<red>Empty this slot"));
		p.openInventory(holder.inv);
	}

	private static void clickPicker(Player p, PickerHolder holder, InventoryClickEvent e) {
		int raw = e.getRawSlot();
		if(raw < 0 || raw >= SIZE || !isPlainClick(e.getClick())) return;
		if(raw == CLOSE_SLOT) {
			p.closeInventory();
			return;
		}
		if(raw == BACK_SLOT) {
			later(() -> open(p, holder.page));
			return;
		}
		if(raw == REMOVE_SLOT) {
			set(p, holder, null, null);
			return;
		}
		for(int i = 0; i < OPTION_SLOTS.length; i++) {
			if(OPTION_SLOTS[i] != raw) continue;
			if(holder.piece == PET_ROW) {
				if(i < holder.pets.size()) set(p, holder, null, holder.pets.get(i));
			} else if(i < holder.armor.size()) {
				set(p, holder, holder.armor.get(i).clone(), null);
			}
			return;
		}
	}

	private static void set(Player p, PickerHolder holder, ItemStack armor, PetType pet) {
		List<Outfit> sets = Wardrobes.load(p.getUniqueId());
		Outfit o = Wardrobes.at(sets, holder.index);
		if(holder.piece == PET_ROW) o.pet = pet;
		else o.armor[holder.piece] = armor;
		Wardrobes.save(p.getUniqueId(), sets);
		later(() -> open(p, holder.page));
	}


	@EventHandler
	public void onDrag(InventoryDragEvent e) {
		InventoryHolder top = e.getView().getTopInventory().getHolder();
		if(top instanceof MainHolder || top instanceof PickerHolder) e.setCancelled(true);
	}

	@EventHandler
	public void onClose(InventoryCloseEvent e) {
		InventoryHolder top = e.getView().getTopInventory().getHolder();
		if((top instanceof MainHolder || top instanceof PickerHolder) && e.getPlayer() instanceof Player p) {
			later(() -> {
				InventoryHolder now = p.getOpenInventory().getTopInventory().getHolder();
				if(p.isOnline() && !(now instanceof MainHolder || now instanceof PickerHolder)) warnDuplicates(p);
			});
		}
	}

	private static void warnDuplicates(Player p) {
		List<Outfit> sets = Wardrobes.load(p.getUniqueId());
		boolean[] seen = new boolean[sets.size()];
		for(int i = 0; i < sets.size(); i++) {
			if(seen[i] || sets.get(i).isEmpty()) continue;
			List<String> same = new ArrayList<>();
			for(int j = i + 1; j < sets.size(); j++) {
				if(!seen[j] && sets.get(j).sameAs(sets.get(i))) {
					seen[j] = true;
					same.add(String.valueOf(j + 1));
				}
			}
			if(!same.isEmpty()) {
				p.sendMessage(Utils.msg("<yellow>Wardrobe slots " + (i + 1) + ", " + String.join(", ", same) + " hold the same set"));
			}
		}
	}

	public static void closeAll() {
		for(Player p : Bukkit.getOnlinePlayers()) {
			InventoryHolder top = p.getOpenInventory().getTopInventory().getHolder();
			if(top instanceof MainHolder || top instanceof PickerHolder) {
				p.closeInventory();
			}
		}
	}

	private static void later(Runnable r) {
		Bukkit.getScheduler().runTask(M7.getInstance(), r);
	}


	private static ItemStack copy(ItemStack it) {
		return it == null ? null : it.clone();
	}

	private static ItemStack emptyPiece(int index, int piece) {
		ItemStack it = button(Material.GRAY_STAINED_GLASS_PANE, "<gray>Slot " + (index + 1) + ": " + PIECE_NAMES[piece]);
		return addLore(it, actionLines(index, false, "<yellow>Click to choose a " + PIECE_NAMES[piece].toLowerCase()));
	}

	private static ItemStack withActions(ItemStack it, int index, boolean worn) {
		return addLore(it, actionLines(index, worn, "<yellow>Click to change"));
	}

	private static ItemStack petIcon(Player p, PetType pet, int index, boolean worn) {
		boolean out = Difficulty.manualPets() && Pets.equipped(p) == pet;
		return addLore(stripAction(pet.icon(out, false)), actionLines(index, worn, "<yellow>Click to change"));
	}

	private static List<String> actionLines(int index, boolean worn, String click) {
		List<String> out = new ArrayList<>();
		out.add("");
		if(worn) out.add("<green><bold>EQUIPPED");
		out.add(click);
		out.add("<yellow>Press <key:key.hotbar." + (index % COLUMNS + 1) + "> to equip slot " + (index + 1));
		return out;
	}

	private static ItemStack withSelect(ItemStack it, boolean selected) {
		return addLore(it, List.of("", selected ? "<green><bold>SELECTED" : "<yellow>Click to select"));
	}

	private static ItemStack stripAction(ItemStack it) {
		ItemMeta m = it.getItemMeta();
		if(m == null || m.lore() == null) return it;
		List<Component> lore = new ArrayList<>(Objects.requireNonNull(m.lore()));
		if(!lore.isEmpty()) lore.removeLast();
		if(!lore.isEmpty()) lore.removeLast();		m.lore(lore);
		it.setItemMeta(m);
		return it;
	}

	private static ItemStack addLore(ItemStack it, List<String> lines) {
		ItemMeta m = it.getItemMeta();
		if(m == null) return it;
		List<Component> lore = m.lore() == null ? new ArrayList<>() : new ArrayList<>(Objects.requireNonNull(m.lore()));
		for(String line : lines) lore.add(Utils.mm(line));
		m.lore(lore);
		it.setItemMeta(m);
		return it;
	}

	private static ItemStack filler() {
		return button(Material.BLACK_STAINED_GLASS_PANE, " ");
	}

	private static ItemStack button(Material mat, String name) {
		ItemStack it = new ItemStack(mat);
		ItemMeta m = it.getItemMeta();
		if(m != null) {
			m.displayName(Utils.mm(name));
			it.setItemMeta(m);
		}
		return it;
	}


	private static final class MainHolder implements InventoryHolder {
		final int page;
		final List<Outfit> sets;
		Inventory inv;

		MainHolder(int page, List<Outfit> sets) {
			this.page = page;
			this.sets = sets;
		}

		@Override
		public @NotNull Inventory getInventory() {
			return inv;
		}
	}

	private static final class PickerHolder implements InventoryHolder {
		final int page, index, piece;
		final List<ItemStack> armor = new ArrayList<>();
		final List<PetType> pets = new ArrayList<>();
		Inventory inv;

		PickerHolder(int page, int index, int piece) {
			this.page = page;
			this.index = index;
			this.piece = piece;
		}

		@Override
		public @NotNull Inventory getInventory() {
			return inv;
		}
	}
}
