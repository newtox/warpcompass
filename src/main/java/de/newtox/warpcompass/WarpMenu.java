package de.newtox.warpcompass;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The chest menu that lists the teleport points. */
final class WarpMenu implements InventoryHolder {

    static final int PAGE_SIZE = 45;
    static final int PREVIOUS_SLOT = 45;
    static final int NEXT_SLOT = 53;

    private final Inventory inventory;
    private final List<Warp> shown;
    final int page;

    WarpMenu(Player player, List<Warp> warps, int page, Messages messages, boolean payCreator) {
        int pages = Math.max(1, (warps.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        this.page = Math.clamp(page, 0, pages - 1);
        this.shown = warps.subList(this.page * PAGE_SIZE, Math.min(warps.size(), (this.page + 1) * PAGE_SIZE));

        // One row more than needed for the points, so the page arrows always have room when there are several pages.
        int rows = pages > 1 ? 6 : Math.max(1, (shown.size() + 8) / 9);
        this.inventory = Bukkit.createInventory(this, rows * 9, messages.get(player, "menu-title"));

        for (int slot = 0; slot < shown.size(); slot++) {
            inventory.setItem(slot, icon(player, shown.get(slot), messages, payCreator));
        }
        if (this.page > 0) {
            inventory.setItem(PREVIOUS_SLOT, button(Material.ARROW, messages.get(player, "menu-previous")));
        }
        if (this.page < pages - 1) {
            inventory.setItem(NEXT_SLOT, button(Material.ARROW, messages.get(player, "menu-next")));
        }
    }

    /** @return The point in the clicked slot, or null if the slot holds no point. */
    Warp warpAt(int slot) {
        return slot >= 0 && slot < shown.size() ? shown.get(slot) : null;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    private static ItemStack icon(Player player, Warp warp, Messages messages, boolean payCreator) {
        ItemStack item = new ItemStack(warp.icon);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(messages.get(player, "menu-point", Messages.text("name", warp.displayName())));

        List<Component> lore = new ArrayList<>();
        if (!warp.description.isBlank()) {
            lore.add(messages.get(player, "menu-description", Messages.text("text", warp.description)));
        }
        lore.add(messages.get(player, "menu-owner", Messages.text("owner", warp.ownerName)));
        lore.add(Component.empty());
        if (warp.isFree()) {
            lore.add(messages.get(player, "menu-free"));
        } else if (warp.isOwner(player.getUniqueId())) {
            lore.add(messages.get(player, "menu-free-own"));
        } else {
            lore.add(messages.get(player, "menu-cost"));
            for (Map.Entry<Material, Integer> entry : warp.cost.entrySet()) {
                // Translatable, so every player reads the item name in their own game language.
                lore.add(messages.get(player, "menu-cost-line",
                    Messages.text("amount", String.valueOf(entry.getValue())),
                    Messages.component("item", Component.translatable(entry.getKey().translationKey()))));
            }
            if (payCreator && warp.payout) {
                lore.add(messages.get(player, "menu-paid-to", Messages.text("owner", warp.ownerName)));
            }
        }
        lore.add(Component.empty());
        lore.add(messages.get(player, "menu-click"));
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack button(Material material, Component name) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name);
        item.setItemMeta(meta);
        return item;
    }
}
