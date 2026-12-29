package de.newtox.warpcompass;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

public final class WarpCompass extends JavaPlugin implements Listener {

    private static final List<String> SUBCOMMANDS = List.of("compass", "dismiss", "collect", "set", "rename", "delete", "cost", "icon", "describe", "payout", "reload", "help");

    private NamespacedKey compassKey;
    private WarpStore store;
    private TillStore tills;
    private Messages messages;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        compassKey = new NamespacedKey(this, "compass");
        loadMessages();
        store = new WarpStore(new File(getDataFolder(), "warps.yml"), getLogger());
        tills = new TillStore(new File(getDataFolder(), "tills.yml"), getLogger());
        Bukkit.getPluginManager().registerEvents(this, this);
        Bukkit.getPluginManager().registerEvents(new CompassGuard(this::isCompass, this::compass), this);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!player.hasPlayedBefore() && getConfig().getBoolean("give-on-first-join")) {
            player.getInventory().addItem(compass(player));
        }
        if (!tills.isEmpty(player.getUniqueId())) {
            messages.send(player, "till-waiting");
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        if (!isCompass(event.getItem())) {
            return;
        }
        // Stops the click from also using the block, e.g. binding the compass to a lodestone.
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (player.hasPermission("warpcompass.use") && !inDisabledWorld(player)) {
            openMenu(player, 0);
        }
    }

    @EventHandler
    public void onMenuClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof WarpMenu menu)) {
            return;
        }
        // Cancelled for both inventories, so shift-clicks can't move items into the menu.
        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory() || !(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getSlot() == WarpMenu.PREVIOUS_SLOT && event.getCurrentItem() != null && menu.warpAt(event.getSlot()) == null) {
            openMenu(player, menu.page - 1);
            return;
        }
        if (event.getSlot() == WarpMenu.NEXT_SLOT && event.getCurrentItem() != null && menu.warpAt(event.getSlot()) == null) {
            openMenu(player, menu.page + 1);
            return;
        }
        Warp warp = menu.warpAt(event.getSlot());
        if (warp != null) {
            player.closeInventory();
            teleport(player, warp);
        }
    }

    @EventHandler
    public void onMenuDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof WarpMenu) {
            event.setCancelled(true);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "players-only");
            return true;
        }
        if (args.length == 0 && inDisabledWorld(player)) {
            return true;
        }
        if (args.length == 0) {
            // Admins can always open it, e.g. to check points without a compass.
            if (getConfig().getBoolean("command-opens-menu") || player.hasPermission("warpcompass.admin")) {
                openMenu(player, 0);
            } else {
                messages.send(player, "use-compass");
            }
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "compass" -> giveCompass(player);
            case "dismiss" -> dismissCompass(player);
            case "collect" -> collect(player);
            case "payout" -> editWarp(player, args, 3, warp -> setPayout(player, warp, args[2]));
            case "set" -> setWarp(player, args);
            case "delete" -> editWarp(player, args, 2, warp -> {
                store.remove(warp.id);
                messages.send(player, "deleted", Messages.text("name", warp.name));
            });
            case "rename" -> editWarp(player, args, 3, warp -> renameWarp(player, warp, args[2]));
            case "cost" -> editWarp(player, args, 3, warp -> setCost(player, warp, args));
            case "icon" -> editWarp(player, args, 2, warp -> setIcon(player, warp, args.length > 2 ? args[2] : null));
            case "describe" -> editWarp(player, args, 2, warp -> {
                warp.description = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
                store.save();
                messages.send(player, "described", Messages.text("name", warp.name));
            });
            case "reload" -> reload(player);
            case "help" -> help(player, args.length > 1 ? args[1] : "");
            default -> {
                messages.send(player, "usage");
                if (player.hasPermission("warpcompass.admin")) {
                    messages.send(player, "usage-admin");
                }
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1) {
            return startingWith(SUBCOMMANDS, args[0]);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2 && sub.equals("help")) {
            return startingWith(sender.hasPermission("warpcompass.admin") ? List.of("points", "commands", "admin") : List.of("points", "commands"), args[1]);
        }
        if (args.length == 3 && sub.equals("payout")) {
            return startingWith(List.of("on", "off"), args[2]);
        }
        if (args.length == 2 && List.of("rename", "delete", "cost", "icon", "describe", "payout").contains(sub)) {
            List<String> names = new ArrayList<>();
            for (Warp warp : store.all()) {
                if (canEdit(sender, warp)) {
                    names.add(warp.name);
                }
            }
            return startingWith(names, args[1]);
        }
        boolean itemPosition = (sub.equals("cost") || sub.equals("icon")) && args.length == 3
            || sub.equals("set") && args.length >= 3 && !isNumber(args[args.length - 1]) && (args.length - (args.length > 5 && isNumber(args[2]) ? 5 : 2)) % 2 == 1;
        if (itemPosition) {
            List<String> items = new ArrayList<>();
            for (Material material : Material.values()) {
                if (material.isItem() && !material.isLegacy()) {
                    items.add(material.getKey().getKey());
                }
            }
            if (!sub.equals("icon")) {
                items.add("free");
            }
            return startingWith(items, args[args.length - 1]);
        }
        return List.of();
    }

    private void openMenu(Player player, int page) {
        if (store.all().isEmpty()) {
            messages.send(player, "no-points");
            return;
        }
        player.openInventory(new WarpMenu(player, store.all(), page, messages, getConfig().getBoolean("pay-creator")).getInventory());
    }

    /**
     * Takes the cost from the player's inventory and teleports them, or tells them what is missing.
     * The creator travels to their own points for free; everyone else's payment goes to the creator's till.
     */
    private void teleport(Player player, Warp warp) {
        Map<Material, Integer> cost = warp.isOwner(player.getUniqueId()) ? Map.of() : Map.copyOf(warp.cost);
        List<Component> missing = new ArrayList<>();
        for (Map.Entry<Material, Integer> entry : cost.entrySet()) {
            // Only plain items count, so a renamed or enchanted item is never used up by accident.
            if (!player.getInventory().containsAtLeast(new ItemStack(entry.getKey()), entry.getValue())) {
                missing.add(Component.text(entry.getValue() + "× ").append(Component.translatable(entry.getKey().translationKey())));
            }
        }
        if (!missing.isEmpty()) {
            messages.send(player, "missing-cost", Messages.component("items", Component.join(JoinConfiguration.commas(true), missing)));
            return;
        }
        cost.forEach((material, amount) -> player.getInventory().removeItem(new ItemStack(material, amount)));
        player.teleportAsync(warp.location).thenAccept(success -> {
            if (success) {
                messages.send(player, "teleported", Messages.text("name", warp.displayName()));
                if (!cost.isEmpty() && warp.payout && getConfig().getBoolean("pay-creator")) {
                    tills.add(warp.owner, cost);
                    Player owner = Bukkit.getPlayer(warp.owner);
                    if (owner != null) {
                        messages.send(owner, "till-paid", Messages.text("player", player.getName()), Messages.text("name", warp.displayName()));
                    }
                }
            } else {
                // Gives the cost back if another plugin blocked the teleport.
                cost.forEach((material, amount) -> player.getInventory().addItem(new ItemStack(material, amount)));
                messages.send(player, "teleport-failed");
            }
        });
    }

    private void giveCompass(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (isCompass(item)) {
                messages.send(player, "has-compass");
                return;
            }
        }
        if (!player.getInventory().addItem(compass(player)).isEmpty()) {
            messages.send(player, "inventory-full");
            return;
        }
        messages.send(player, "got-compass");
    }

    /** Gives the player what fits of their till. The rest stays in the till. */
    private void collect(Player player) {
        Map<Material, Integer> till = tills.get(player.getUniqueId());
        if (till.isEmpty()) {
            messages.send(player, "till-empty");
            return;
        }
        for (Material material : List.copyOf(till.keySet())) {
            int left = till.get(material);
            while (left > 0) {
                int stack = Math.min(left, material.getMaxStackSize());
                int notGiven = player.getInventory().addItem(new ItemStack(material, stack)).values().stream().mapToInt(ItemStack::getAmount).sum();
                left -= stack - notGiven;
                if (notGiven > 0) {
                    break;
                }
            }
            if (left > 0) {
                till.put(material, left);
            } else {
                till.remove(material);
            }
        }
        tills.save();
        messages.send(player, till.isEmpty() ? "till-collected" : "till-full");
    }

    private void setPayout(Player player, Warp warp, String value) {
        if (!value.equalsIgnoreCase("on") && !value.equalsIgnoreCase("off")) {
            messages.send(player, "usage");
            return;
        }
        warp.payout = value.equalsIgnoreCase("on");
        store.save();
        messages.send(player, warp.payout ? "payout-on" : "payout-off", Messages.text("name", warp.name), Messages.text("owner", warp.ownerName));
    }

    private void dismissCompass(Player player) {
        boolean removed = false;
        ItemStack[] contents = player.getInventory().getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            if (isCompass(contents[slot])) {
                player.getInventory().setItem(slot, null);
                removed = true;
            }
        }
        messages.send(player, removed ? "dismissed-compass" : "no-compass");
    }

    /**
     * Handles /warpmenu set <name> [x y z] [free | <item> <amount> ...].
     * Without coordinates the point is placed where the player stands.
     * Without a cost a new point is free and an existing one keeps its cost.
     */
    private void setWarp(Player player, String[] args) {
        if (!player.hasPermission("warpcompass.create")) {
            messages.send(player, "no-permission");
            return;
        }
        if (args.length < 2) {
            messages.send(player, "usage");
            return;
        }
        if (inDisabledWorld(player)) {
            return;
        }
        String name = args[1];
        String id = name.toLowerCase(Locale.ROOT);
        Warp existing = store.get(id);
        if (existing != null && !canEdit(player, existing)) {
            messages.send(player, "name-taken", Messages.text("name", existing.name));
            return;
        }
        int limit = limit(player);
        if (existing == null && !player.hasPermission("warpcompass.admin") && store.countOwnedBy(player.getUniqueId()) >= limit) {
            messages.send(player, "limit-reached", Messages.text("limit", String.valueOf(limit)));
            return;
        }

        Location location = player.getLocation();
        int next = 2;
        if (args.length >= 5 && isNumber(args[2]) && isNumber(args[3]) && isNumber(args[4])) {
            // Whole block coordinates point at the block's corner; +0.5 puts the player in its middle.
            location = new Location(player.getWorld(), centre(args[2]), Double.parseDouble(args[3]), centre(args[4]), location.getYaw(), 0);
            next = 5;
        }
        Map<Material, Integer> cost = parseCost(Arrays.copyOfRange(args, next, args.length));
        if (cost == null) {
            messages.send(player, "usage");
            return;
        }

        if (existing != null) {
            existing.location = location;
            existing.name = name;
            if (next < args.length) {
                existing.cost.clear();
                existing.cost.putAll(cost);
            }
            store.save();
            messages.send(player, "moved", Messages.text("name", name));
            return;
        }
        store.put(new Warp(id, name, player.getUniqueId(), player.getName(), location, Material.ENDER_PEARL, "", cost));
        messages.send(player, cost.isEmpty() ? "created-free" : "created", Messages.text("name", name));
    }

    /**
     * Reads a cost like "diamond 2 iron_ingot 5", or "free" for no cost.
     *
     * @return The items and amounts, empty for no cost, or null if the input is invalid.
     */
    private static Map<Material, Integer> parseCost(String[] tokens) {
        Map<Material, Integer> cost = new LinkedHashMap<>();
        if (tokens.length == 1 && tokens[0].equalsIgnoreCase("free")) {
            return cost;
        }
        if (tokens.length % 2 != 0) {
            return null;
        }
        for (int i = 0; i < tokens.length; i += 2) {
            Material material = Material.matchMaterial(tokens[i]);
            if (material == null || !material.isItem() || material.isAir() || !isNumber(tokens[i + 1])) {
                return null;
            }
            int amount = (int) Double.parseDouble(tokens[i + 1]);
            if (amount < 1 || amount > 64 * 36) {
                return null;
            }
            cost.merge(material, amount, Integer::sum);
        }
        return cost;
    }

    /**
     * Runs an edit on the point named in args[1], if the sender may change it.
     *
     * @param minArgs The number of arguments the subcommand needs, including the subcommand itself.
     */
    private void editWarp(Player player, String[] args, int minArgs, Consumer<Warp> edit) {
        if (args.length < minArgs) {
            messages.send(player, "usage");
            return;
        }
        Warp warp = store.get(args[1].toLowerCase(Locale.ROOT));
        if (warp == null) {
            messages.send(player, "unknown-point", Messages.text("name", args[1]));
            return;
        }
        if (!canEdit(player, warp)) {
            messages.send(player, "not-yours", Messages.text("name", warp.name));
            return;
        }
        edit.accept(warp);
    }

    /** Handles /warpmenu cost <name> <item> <amount>, where 0 removes the item, and /warpmenu cost <name> free. */
    private void setCost(Player player, Warp warp, String[] args) {
        if (args.length == 3 && args[2].equalsIgnoreCase("free")) {
            warp.cost.clear();
        } else {
            Material material = args.length == 4 ? Material.matchMaterial(args[2]) : null;
            int amount = args.length == 4 && isNumber(args[3]) ? (int) Double.parseDouble(args[3]) : -1;
            if (material == null || !material.isItem() || material.isAir() || amount < 0 || amount > 64 * 36) {
                messages.send(player, "usage");
                return;
            }
            if (amount == 0) {
                warp.cost.remove(material);
            } else {
                warp.cost.put(material, amount);
            }
        }
        store.save();
        messages.send(player, "cost-set", Messages.text("name", warp.name));
    }

    /** Gives a point a new name and keeps its creator, place, cost, payout, icon and description. */
    private void renameWarp(Player player, Warp warp, String newName) {
        String newId = newName.toLowerCase(Locale.ROOT);
        Warp taken = store.get(newId);
        if (taken != null && taken != warp) {
            messages.send(player, "name-taken", Messages.text("name", taken.name));
            return;
        }
        String oldName = warp.name;
        Warp renamed = new Warp(newId, newName, warp.owner, warp.ownerName, warp.location, warp.icon, warp.description, warp.cost);
        renamed.payout = warp.payout;
        store.remove(warp.id);
        store.put(renamed);
        messages.send(player, "renamed", Messages.text("old", oldName), Messages.text("name", newName));
    }

    /** Sets the icon to the named item, or to the item in the player's main hand if none is named. */
    private void setIcon(Player player, Warp warp, String itemName) {
        Material icon = itemName == null ? player.getInventory().getItemInMainHand().getType() : Material.matchMaterial(itemName);
        if (icon == null || !icon.isItem() || icon.isAir()) {
            messages.send(player, itemName == null ? "hold-icon" : "usage");
            return;
        }
        warp.icon = icon;
        store.save();
        messages.send(player, "icon-set", Messages.text("name", warp.name));
    }

    /**
     * Loads the texts: the ones in the jar, with the server owner's changes from messages.yml on top.
     * The jar's texts are also written to messages-default.yml, so owners can see what they can change.
     */
    private void loadMessages() {
        YamlConfiguration defaults = new YamlConfiguration();
        try (Reader reader = new InputStreamReader(getResource("messages.yml"), StandardCharsets.UTF_8)) {
            defaults.load(reader);
            Files.copy(getResource("messages.yml"), getDataFolder().toPath().resolve("messages-default.yml"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | InvalidConfigurationException e) {
            getLogger().severe("Could not load the texts: " + e.getMessage());
        }
        messages = new Messages(YamlConfiguration.loadConfiguration(new File(getDataFolder(), "messages.yml")), defaults);
        if (getConfig().isConfigurationSection("messages")) {
            // Version 1.1.0 and older kept the texts in config.yml; they would hide every text update.
            getLogger().info("The messages section in config.yml is no longer used. Texts are in messages-default.yml now; changes go into messages.yml.");
        }
    }

    /** Shows a guide page. Without a page it shows the start page with links to the others. */
    private void help(Player player, String page) {
        boolean admin = player.hasPermission("warpcompass.admin");
        switch (page.toLowerCase(Locale.ROOT)) {
            case "points" -> messages.send(player, "help-points");
            case "commands" -> {
                messages.send(player, "usage");
                if (admin) {
                    messages.send(player, "usage-admin");
                }
            }
            case "admin" -> messages.send(player, admin ? "help-admin" : "no-permission");
            default -> {
                messages.send(player, "help");
                if (admin) {
                    messages.send(player, "help-admin-link");
                }
            }
        }
    }

    private void reload(Player player) {
        if (!player.hasPermission("warpcompass.admin")) {
            messages.send(player, "no-permission");
            return;
        }
        reloadConfig();
        loadMessages();
        messages.send(player, "reloaded");
    }

    /** @return The highest warpcompass.limit.<number> permission of the player, or the limit from the config. */
    private int limit(Player player) {
        int limit = getConfig().getInt("max-points-per-player");
        for (PermissionAttachmentInfo permission : player.getEffectivePermissions()) {
            String name = permission.getPermission();
            if (permission.getValue() && name.startsWith("warpcompass.limit.")) {
                try {
                    limit = Math.max(limit, Integer.parseInt(name.substring("warpcompass.limit.".length())));
                } catch (NumberFormatException ignored) {
                    // Not a number, e.g. a wildcard; the other limits still count.
                }
            }
        }
        return limit;
    }

    /** Tells the player and returns true if teleport points are switched off in their world. */
    private boolean inDisabledWorld(Player player) {
        if (!getConfig().getStringList("disabled-worlds").contains(player.getWorld().getName())) {
            return false;
        }
        messages.send(player, "disabled-world");
        return true;
    }

    private boolean canEdit(CommandSender sender, Warp warp) {
        return sender.hasPermission("warpcompass.admin") || sender instanceof Player player && player.getUniqueId().equals(warp.owner);
    }

    private ItemStack compass(Player player) {
        ItemStack item = new ItemStack(Material.COMPASS);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(messages.get(player, "compass-name"));
        meta.lore(List.of(messages.get(player, "compass-lore")));
        meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer().set(compassKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    private boolean isCompass(ItemStack item) {
        return item != null && item.getType() == Material.COMPASS && item.hasItemMeta()
            && item.getItemMeta().getPersistentDataContainer().has(compassKey);
    }

    private static double centre(String typed) {
        double value = Double.parseDouble(typed);
        return typed.contains(".") ? value : value + 0.5;
    }

    private static boolean isNumber(String text) {
        try {
            // parseDouble also accepts NaN and Infinity, which are no places to teleport to.
            return Double.isFinite(Double.parseDouble(text));
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static List<String> startingWith(List<String> options, String typed) {
        String prefix = typed.toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
    }
}
