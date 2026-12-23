package de.airgalaxie.monsterhuntreloaded;

import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.configuration.ConfigurationSection;

import java.util.Locale;
import java.util.function.Consumer;

record LeadAnnouncementSettings(boolean enabled, Mode type, Mode fallback, boolean changesOnly,
                                int seconds, BossBar.Color color, BossBar.Overlay overlay, boolean countdown,
                                double cmiSeconds, BossBar.Color cmiColor) {
    enum Mode { CHAT, BOSSBAR, CMI }

    private static final String ROOT = "hunt.lead-announcement.";

    static LeadAnnouncementSettings read(ConfigurationSection config, Consumer<String> warn) {
        Mode fallback = choice(config, "fallback", Mode.BOSSBAR, warn);
        if (fallback == Mode.CMI) {
            warn.accept("CMI cannot be its own fallback. Using BOSSBAR.");
            fallback = Mode.BOSSBAR;
        }
        return new LeadAnnouncementSettings(config.getBoolean("hunt.announce-lead", true),
                choice(config, "type", Mode.CHAT, warn), fallback,
                config.getBoolean(ROOT + "only-on-leader-change", false),
                nativeDuration(config, warn),
                choice(config, "bossbar.color", BossBar.Color.YELLOW, warn),
                choice(config, "bossbar.overlay", BossBar.Overlay.PROGRESS, warn),
                config.getBoolean(ROOT + "bossbar.countdown", true),
                cmiDuration(config, warn), choice(config, "cmi.color", BossBar.Color.YELLOW, warn));
    }

    private static double cmiDuration(ConfigurationSection config, Consumer<String> warn) {
        String path = ROOT + "cmi.duration-seconds";
        if (!config.contains(path)) return 5;
        double value = config.getDouble(path);
        if (value >= 0.05 && value <= 300) return value;
        warn.accept("Expected 0.05–300 seconds at " + path + ". Using 5.");
        return 5;
    }

    private static int nativeDuration(ConfigurationSection config, Consumer<String> warn) {
        String path = ROOT + "bossbar.duration-seconds";
        if (!config.contains(path)) return 5;
        int value = config.getInt(path);
        if (config.isInt(path) && value >= 1 && value <= 300) return value;
        warn.accept("Expected 1–300 whole seconds at " + path + ". Using 5.");
        return 5;
    }

    private static <T extends Enum<T>> T choice(ConfigurationSection config, String key, T def, Consumer<String> warn) {
        String value = config.getString(ROOT + key, def.name());
        try {
            return Enum.valueOf(def.getDeclaringClass(), value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            warn.accept("Invalid " + ROOT + key + ". Using " + def);
            return def;
        }
    }
}
