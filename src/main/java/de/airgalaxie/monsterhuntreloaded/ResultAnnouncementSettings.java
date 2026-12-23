package de.airgalaxie.monsterhuntreloaded;

import org.bukkit.configuration.ConfigurationSection;

import java.util.Locale;
import java.util.function.Consumer;

record ResultAnnouncementSettings(boolean enabled, Recipients audience, boolean console, boolean header,
                                  boolean world, boolean footer, boolean showEmpty, int maxPlaces,
                                  Offline offline, boolean alignNames) {
    enum Recipients { ALL, PARTICIPANTS, WORLD }
    enum Offline { NAME, NAME_WITH_STATUS, PLACEHOLDER, HIDE }

    static ResultAnnouncementSettings read(ConfigurationSection config, Consumer<String> warn) {
        int limit = config.getInt("results.max-places", 0);
        if (limit < 0 || (config.contains("results.max-places") && !config.isInt("results.max-places"))) {
            warn.accept("Invalid results.max-places. Showing all rewarded places.");
            limit = 0;
        }
        boolean header = config.getBoolean("results.show-header", true);
        boolean world = config.isSet("results.show-world") ? config.getBoolean("results.show-world") : header;
        try {
            return new ResultAnnouncementSettings(config.getBoolean("results.enabled", false),
                    Recipients.valueOf(option(config, "results.audience", "ALL")),
                    config.getBoolean("results.send-to-console", true),
                    header, world,
                    config.getBoolean("results.show-footer", true),
                    config.getBoolean("results.show-empty", true), limit,
                    Offline.valueOf(option(config, "results.offline.display", "NAME_WITH_STATUS")),
                    config.getBoolean("results.align-names", false));
        } catch (IllegalArgumentException ex) {
            warn.accept("Result announcements disabled. Check results.audience and results.offline.display: " + ex.getMessage());
            return new ResultAnnouncementSettings(false, Recipients.ALL, false, false, false, false, false, 0, Offline.HIDE, false);
        }
    }

    private static String option(ConfigurationSection config, String path, String fallback) {
        return config.getString(path, fallback).trim().toUpperCase(Locale.ROOT);
    }

    boolean includes(boolean participant, boolean sameWorld) {
        return switch (audience) {
            case ALL -> true;
            case PARTICIPANTS -> participant;
            case WORLD -> sameWorld;
        };
    }
}
