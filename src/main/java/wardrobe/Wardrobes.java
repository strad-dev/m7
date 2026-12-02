package wardrobe;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import loadout.ItemRefresh;
import org.bukkit.inventory.ItemStack;
import pets.PetType;
import plugin.Catalog;
import plugin.ItemSerial;
import plugin.M7;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class Wardrobes {
	private Wardrobes() {}

	public static final int PIECES = 4;

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	public static final class Outfit {
		final ItemStack[] armor = new ItemStack[PIECES];
		PetType pet;

		boolean isEmpty() {
			if(pet != null) return false;
			for(ItemStack it : armor) if(key(it) != null) return false;
			return true;
		}

		boolean sameAs(Outfit o) {
			if(pet != o.pet) return false;
			for(int k = 0; k < PIECES; k++) if(!Objects.equals(key(armor[k]), key(o.armor[k]))) return false;
			return true;
		}
	}

	static String key(ItemStack it) {
		return it == null || it.getType().isAir() ? null : Catalog.paletteKey(it);
	}

	static Outfit at(List<Outfit> sets, int index) {
		while(sets.size() <= index) sets.add(new Outfit());
		return sets.get(index);
	}

	private static Path file(UUID uuid) throws Exception {
		return Catalog.dataDir().resolve("wardrobe/" + uuid + ".json");
	}

	static List<Outfit> load(UUID uuid) {
		List<Outfit> out = new ArrayList<>();
		WardrobeFile f = null;
		try {
			Path p = file(uuid);
			if(Files.exists(p)) {
				try(Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
					f = GSON.fromJson(r, WardrobeFile.class);
				}
			}
		} catch(Exception e) {
			M7.getInstance().getLogger().warning("Failed to read wardrobe for " + uuid + ": " + e);
		}
		if(f == null || f.sets == null) return out;

		Map<String, ItemStack> templates = ItemRefresh.templates();
		boolean changed = false;
		for(Entry e : f.sets) {
			Outfit o = new Outfit();
			out.add(o);
			if(e == null) continue;
			o.pet = PetType.parse(e.pet);
			if(e.armor == null) continue;
			for(int k = 0; k < PIECES && k < e.armor.size(); k++) {
				ItemStack it = ItemSerial.fromB64(e.armor.get(k));
				if(ItemRefresh.isRemoved(it)) {
					it = null;
					changed = true;
				} else if(it != null) {
					ItemStack fresh = ItemRefresh.refresh(it, templates);
					if(fresh != null) {
						it = fresh;
						changed = true;
					}
				}
				o.armor[k] = it;
			}
		}
		if(changed) save(uuid, out);
		return out;
	}

	static void save(UUID uuid, List<Outfit> sets) {
		int end = sets.size();
		while(end > 0 && sets.get(end - 1).isEmpty()) end--;
		WardrobeFile f = new WardrobeFile();
		f.sets = new ArrayList<>(end);
		for(Outfit o : sets.subList(0, end)) {
			Entry e = new Entry();
			e.armor = new ArrayList<>(PIECES);
			for(ItemStack it : o.armor) e.armor.add(ItemSerial.toB64(it));
			e.pet = o.pet == null ? null : o.pet.name();
			f.sets.add(e);
		}
		try {
			Path file = file(uuid);
			Path parent = file.getParent();
			if(parent != null) Files.createDirectories(parent);
			Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
			try(Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
				GSON.toJson(f, w);
			}
			try {
				Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
			} catch(AtomicMoveNotSupportedException ex) {
				Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch(Exception e) {
			M7.getInstance().getLogger().warning("Failed to save wardrobe for " + uuid + ": " + e);
		}
	}

	private static final class WardrobeFile {
		List<Entry> sets;
	}

	private static final class Entry {
		List<String> armor;
		String pet;
	}
}
