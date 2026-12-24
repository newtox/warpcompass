package de.newtox.warpcompass;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

/** Picks the text for each player in the language their game is set to. */
final class Messages {

    private static final String FALLBACK = "en";

    private final ConfigurationSection custom;
    private final ConfigurationSection defaults;

    /**
     * @param custom Texts the server owner changed. They win over the defaults.
     * @param defaults The texts shipped with the plugin.
     */
    Messages(ConfigurationSection custom, ConfigurationSection defaults) {
        this.custom = custom;
        this.defaults = defaults;
    }

    /**
     * Builds a text in the receiver's language. Placeholders like <name> are filled with the given components,
     * so names that players typed can't inject formatting.
     */
    Component get(CommandSender receiver, String key, TagResolver... placeholders) {
        String language = language(receiver);
        String text = custom.getString(language + "." + key, defaults.getString(language + "." + key));
        if (text == null) {
            text = custom.getString(FALLBACK + "." + key, defaults.getString(FALLBACK + "." + key, key));
        }
        // Item names and lore are italic by default; the menu texts shouldn't be.
        return MiniMessage.miniMessage().deserialize(text, placeholders).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    void send(CommandSender receiver, String key, TagResolver... placeholders) {
        receiver.sendMessage(get(receiver, key, placeholders));
    }

    static TagResolver text(String key, String value) {
        return Placeholder.unparsed(key, value);
    }

    static TagResolver component(String key, Component value) {
        return Placeholder.component(key, value);
    }

    private static String language(CommandSender receiver) {
        // The console has no game language, so it gets the fallback.
        return receiver instanceof Player player ? player.locale().getLanguage() : FALLBACK;
    }
}
