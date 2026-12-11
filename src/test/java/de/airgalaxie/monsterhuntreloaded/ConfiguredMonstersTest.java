package de.airgalaxie.monsterhuntreloaded;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Giant;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfiguredMonstersTest {
    @Test
    void defaultPointsContainEveryActiveEnemyType() throws IOException {
        Set<String> expected = new TreeSet<>();
        Arrays.stream(EntityType.values())
                .filter(type -> type.getEntityClass() != null)
                .filter(type -> Enemy.class.isAssignableFrom(type.getEntityClass()))
                .filter(type -> !Giant.class.isAssignableFrom(type.getEntityClass()))
                .map(type -> type.getKey().getKey())
                .forEach(expected::add);

        ConfigurationSection points = configuredEntityPoints();
        assertEquals(expected, points.getKeys(false),
                "Default points must match all Paper Enemy types with active vanilla combat AI");
        for (String entity : expected) {
            assertTrue(points.isInt(entity), () -> "Expected integer base points for " + entity);
        }
    }

    @Test
    void frostbiteAwardsTwelveBasePointsByDefault() throws IOException {
        assertEquals(12, configuredEntityPoints().getInt("frostbite"));
    }

    private ConfigurationSection configuredEntityPoints() throws IOException {
        try (InputStream stream = getClass().getResourceAsStream("/config.yml")) {
            assertNotNull(stream, "config.yml test resource");
            YamlConfiguration config = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(stream, StandardCharsets.UTF_8));
            ConfigurationSection points = config.getConfigurationSection("points.entities");
            assertNotNull(points, "points.entities in config.yml");
            return points;
        }
    }
}
