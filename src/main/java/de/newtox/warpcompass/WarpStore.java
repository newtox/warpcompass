package de.newtox.warpcompass;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

/** Keeps all teleport points and saves them to warps.yml after every change. */
final class WarpStore {

    // Point IDs come from player-chosen names and may contain dots, which Bukkit would otherwise
    // read as nested paths ("mobfarm_2.0" became mobfarm_2 -> 0).
    private static final char PATH_SEPARATOR = '\u0001';

    private final File file;
    private final Logger log;
    private final Map<String, Warp> warps = new LinkedHashMap<>();
    // Points whose world is not loaded are written back unchanged instead of being dropped on the next save.
    private final Map<String, Map<String, Object>> unloaded = new LinkedHashMap<>();

    WarpStore(File file, Logger log) {
        this.file = file;
        this.log = log;
        load();
    }

    Warp get(String id) {
        return warps.get(id);
    }

    /** @return All points, sorted by name. */
    List<Warp> all() {
        List<Warp> list = new ArrayList<>(warps.values());
        list.sort(Comparator.comparing(warp -> warp.name.toLowerCase()));
        return list;
    }

    long countOwnedBy(UUID owner) {
        return warps.values().stream().filter(warp -> warp.owner.equals(owner)).count();
    }

    void put(Warp warp) {
        warps.put(warp.id, warp);
        save();
    }

    void remove(String id) {
        warps.remove(id);
        save();
    }

    void save() {
        YamlConfiguration yaml = newYaml();
        unloaded.forEach(yaml::createSection);
        for (Warp warp : warps.values()) {
            ConfigurationSection section = yaml.createSection(warp.id);
            section.set("name", warp.name);
            section.set("owner", warp.owner.toString());
            section.set("owner-name", warp.ownerName);
            section.set("world", warp.location.getWorld().getName());
            section.set("x", warp.location.getX());
            section.set("y", warp.location.getY());
            section.set("z", warp.location.getZ());
            section.set("yaw", warp.location.getYaw());
            section.set("pitch", warp.location.getPitch());
            section.set("icon", warp.icon.name());
            section.set("description", warp.description);
            section.set("payout", warp.payout);
            ConfigurationSection cost = section.createSection("cost");
            warp.cost.forEach((material, amount) -> cost.set(material.name(), amount));
        }
        try {
            yaml.save(file);
        } catch (IOException e) {
            log.severe("Could not save " + file.getName() + ": " + e.getMessage());
        }
    }

    private void load() {
        YamlConfiguration yaml = newYaml();
        if (file.exists()) {
            try {
                yaml.load(file);
            } catch (IOException | InvalidConfigurationException e) {
                log.severe("Could not read " + file.getName() + ": " + e.getMessage());
                return;
            }
        }
        for (String id : yaml.getKeys(false)) {
            ConfigurationSection section = yaml.getConfigurationSection(id);
            if (section == null) {
                continue;
            }
            World world = Bukkit.getWorld(section.getString("world", ""));
            if (world == null) {
                log.warning("Skipping point '" + id + "': world " + section.getString("world") + " is not loaded");
                unloaded.put(id, toMap(section));
                continue;
            }
            Location location = new Location(world, section.getDouble("x"), section.getDouble("y"), section.getDouble("z"),
                (float) section.getDouble("yaw"), (float) section.getDouble("pitch"));
            Material icon = Material.matchMaterial(section.getString("icon", "ENDER_PEARL"));
            Map<Material, Integer> cost = new LinkedHashMap<>();
            ConfigurationSection costSection = section.getConfigurationSection("cost");
            if (costSection != null) {
                for (String key : costSection.getKeys(false)) {
                    Material material = Material.matchMaterial(key);
                    if (material != null) {
                        cost.put(material, costSection.getInt(key));
                    }
                }
            }
            Warp warp = new Warp(id, section.getString("name", id), UUID.fromString(section.getString("owner")),
                section.getString("owner-name", "?"), location, icon == null ? Material.ENDER_PEARL : icon,
                section.getString("description", ""), cost);
            warp.payout = section.getBoolean("payout", true);
            warps.put(id, warp);
        }
    }

    private static YamlConfiguration newYaml() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().pathSeparator(PATH_SEPARATOR);
        return yaml;
    }

    private static Map<String, Object> toMap(ConfigurationSection section) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (String key : section.getKeys(false)) {
            Object value = section.get(key);
            map.put(key, value instanceof ConfigurationSection child ? toMap(child) : value);
        }
        return map;
    }
}
