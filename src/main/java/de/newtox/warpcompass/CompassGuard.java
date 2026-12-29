package de.newtox.warpcompass;

import org.bukkit.Material;
import org.bukkit.entity.Allay;
import org.bukkit.entity.Hanging;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Keeps the teleport compass bound to its player. It can't be dropped, stored, crafted with or lost on death,
 * so /warpmenu compass can't be used to farm free compasses.
 */
final class CompassGuard implements Listener {

    private final Predicate<ItemStack> isCompass;
    private final Function<Player, ItemStack> newCompass;
    private final Set<UUID> diedWithCompass = new HashSet<>();

    CompassGuard(Predicate<ItemStack> isCompass, Function<Player, ItemStack> newCompass) {
        this.isCompass = isCompass;
        this.newCompass = newCompass;
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (isCompass.test(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        ItemStack hotbar = event.getHotbarButton() >= 0 ? event.getWhoClicked().getInventory().getItem(event.getHotbarButton()) : null;
        // The swap key moves the item from the off hand, without a hotbar button.
        ItemStack offHand = event.getClick() == ClickType.SWAP_OFFHAND ? event.getWhoClicked().getInventory().getItemInOffHand() : null;
        boolean involvesCompass = isCompass.test(event.getCursor()) || isCompass.test(event.getCurrentItem()) || isCompass.test(hotbar) || isCompass.test(offHand);
        if (!involvesCompass) {
            return;
        }
        // The player's own inventory view has the type CRAFTING; every other view has a container on top.
        if (event.getView().getTopInventory().getType() != InventoryType.CRAFTING) {
            event.setCancelled(true);
            return;
        }
        if (isBundle(event.getCursor()) || isBundle(event.getCurrentItem())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (isCompass.test(event.getOldCursor()) && event.getView().getTopInventory().getType() != InventoryType.CRAFTING) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onCraft(PrepareItemCraftEvent event) {
        for (ItemStack item : event.getInventory().getMatrix()) {
            if (isCompass.test(item)) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }

    @EventHandler
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        ItemStack held = event.getPlayer().getInventory().getItem(event.getHand());
        if (isCompass.test(held) && (event.getRightClicked() instanceof Hanging || event.getRightClicked() instanceof Allay)) {
            event.setCancelled(true);
        }
    }

    // Runs first, so grave plugins never put the compass into a grave.
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeath(PlayerDeathEvent event) {
        if (event.getKeepInventory()) {
            return;
        }
        if (event.getDrops().removeIf(isCompass)) {
            diedWithCompass.add(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        if (diedWithCompass.remove(event.getPlayer().getUniqueId())) {
            event.getPlayer().getInventory().addItem(newCompass.apply(event.getPlayer()));
        }
    }

    private static boolean isBundle(ItemStack item) {
        return item != null && item.getType().name().endsWith("BUNDLE") && item.getType() != Material.AIR;
    }
}
