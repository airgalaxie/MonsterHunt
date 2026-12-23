package de.airgalaxie.monsterhuntreloaded;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.file.FileConfiguration;

public final class Messages {
    private final FileConfiguration config;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public Messages(FileConfiguration config) {
        this.config = config;
    }

    public void send(Audience audience, String key, TagResolver... placeholders) {
        String prefix = config.getString("messages.prefix", "");
        String message = config.getString("messages." + key, "<red>Missing message: " + key + "</red>");
        audience.sendMessage(miniMessage.deserialize(prefix + message, placeholders));
    }

    Component format(String key, TagResolver... placeholders) {
        return formatOr(key, key, placeholders);
    }

    Component formatOr(String key, String fallback, TagResolver... placeholders) {
        String template = config.getString("messages." + key, config.getString("messages." + fallback, ""));
        return miniMessage.deserialize(template, placeholders);
    }

    Component bossBar(TagResolver... placeholders) {
        String template = config.getString("messages.lead-bossbar", config.getString("messages.lead", "<player> <points>"));
        return miniMessage.deserialize(template, placeholders);
    }

    public static TagResolver text(String key, Object value) {
        return Placeholder.unparsed(key, String.valueOf(value));
    }
}
