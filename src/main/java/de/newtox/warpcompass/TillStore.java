package de.newtox.warpcompass;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Keeps the items other players paid for teleports, per creator, until the creator collects them.
 * Saved in tills.yml, so nothing is lost when a point is deleted or the server restarts.
 */
final class TillStore {

    private final File file;
    private final Logger log;
    private final Map<UUID, Map<Material, Integer>> tills = new HashMap<>();

    TillStore(File file, Logger log) {
        this.file = file;
        this.log = log;
        load();
    }

    void add(UUID owner, Map<Material, Integer> items) {
        Map<Material, Integer> till = tills.computeIfAbsent(owner, key -> new LinkedHashMap<>());
        items.forEach((material, amount) -> till.merge(material, amount, Integer::sum));
        save();
    }

    boolean isEmpty(UUID owner) {
        return tills.getOrDefault(owner, Map.of()).isEmpty();
    }

    /** @return The items in the till of the owner. Changes to the map are kept after the next save. */
    Map<Material, Integer> get(UUID owner) {
        return tills.computeIfAbsent(owner, key -> new LinkedHashMap<>());
    }

    void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        tills.forEach((owner, items) -> {
            if (!items.isEmpty()) {
                ConfigurationSection section = yaml.createSection(owner.toString());
                items.forEach((material, amount) -> section.set(material.name(), amount));
            }
        });
        try {
            yaml.save(file);
        } catch (IOException e) {
            log.severe("Could not save " + file.getName() + ": " + e.getMessage());
        }
    }

    private void load() {
        YamlConfiguration yaml = new YamlConfiguration();
        if (file.exists()) {
            try {
                yaml.load(file);
            } catch (IOException | InvalidConfigurationException e) {
                BrokenFile.keep(file, log, e);
                return;
            }
        }
        for (String key : yaml.getKeys(false)) {
            Map<Material, Integer> items = new LinkedHashMap<>();
            ConfigurationSection section = yaml.getConfigurationSection(key);
            for (String name : section.getKeys(false)) {
                Material material = Material.matchMaterial(name);
                if (material != null) {
                    items.put(material, section.getInt(name));
                }
            }
            tills.put(UUID.fromString(key), items);
        }
    }
}
