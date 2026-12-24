package de.newtox.warpcompass;

import org.bukkit.Location;
import org.bukkit.Material;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** One teleport point in the menu. */
final class Warp {

    final String id;
    String name;
    final UUID owner;
    String ownerName;
    Location location;
    Material icon;
    String description;
    final Map<Material, Integer> cost;
    // Off for points whose cost should just disappear, e.g. server points.
    boolean payout = true;

    Warp(String id, String name, UUID owner, String ownerName, Location location, Material icon, String description, Map<Material, Integer> cost) {
        this.id = id;
        this.name = name;
        this.owner = owner;
        this.ownerName = ownerName;
        this.location = location;
        this.icon = icon;
        this.description = description;
        this.cost = new LinkedHashMap<>(cost);
    }

    /** Commands take one word per name, so players write spaces as underscores. */
    String displayName() {
        return name.replace('_', ' ');
    }

    boolean isOwner(UUID player) {
        return owner.equals(player);
    }

    boolean isFree() {
        return cost.isEmpty();
    }
}
