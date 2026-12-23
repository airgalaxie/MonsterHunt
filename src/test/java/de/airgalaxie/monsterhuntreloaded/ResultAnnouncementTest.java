package de.airgalaxie.monsterhuntreloaded;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ResultAnnouncementTest {
    private final UUID first = UUID.randomUUID();
    private final UUID second = UUID.randomUUID();
    private final UUID tied = UUID.randomUUID();
    private final List<RewardService.Result> winners = List.of(
            new RewardService.Result(1, first, 20),
            new RewardService.Result(2, second, 10),
            new RewardService.Result(2, tied, 10));
    private final Map<UUID, String> names = Map.of(first, "Kai", second, "Tom", tied, "Anna");
    private final List<String> warnings = new ArrayList<>();
    private YamlConfiguration config;

    @BeforeEach void defaults() throws Exception {
        try (var reader = new InputStreamReader(getClass().getResourceAsStream("/config.yml"), StandardCharsets.UTF_8)) {
            config = YamlConfiguration.loadConfiguration(reader);
        }
        config.set("results.enabled", true);
        config.set("results.show-header", false);
        config.set("results.show-footer", false);
    }

    private ResultAnnouncementSettings settings() {
        return ResultAnnouncementSettings.read(config, warnings::add);
    }

    private List<String> render(List<RewardService.Result> results, Map<UUID, String> known, Set<UUID> offline) {
        var service = new ResultAnnouncementService(settings(), new Messages(config), id -> id.equals(first) ? "Saved" : null);
        return service.render("Nether", results, known, offline).stream()
                .map(PlainTextComponentSerializer.plainText()::serialize).toList();
    }

    @Test void existingConfigsAreOptIn() {
        config = new YamlConfiguration();
        assertTrue(render(winners, names, Set.of()).isEmpty());
        assertFalse(config.getBoolean("rewards.offline.notify-on-login", false));
    }

    @Test void tiesKeepTheirRanksAndSortAlphabetically() {
        config.set("results.max-places", 2);
        assertEquals(List.of("1. Kai – 20 Punkte", "2. Anna – 10 Punkte", "2. Tom – 10 Punkte"),
                render(winners, names, Set.of()));
    }

    @Test void limitDoesNotChangeOriginalStandings() {
        config.set("results.max-places", 1);
        assertEquals(List.of("1. Kai – 20 Punkte"), render(winners, names, Set.of()));
        assertEquals(3, winners.size());
    }

    @Test void multipleOfflineWinners() {
        assertEquals(List.of("1. Kai (Offline) – 20 Punkte", "2. Anna – 10 Punkte", "2. Tom (Offline) – 10 Punkte"),
                render(winners, names, Set.of(first, second)));
    }

    @Test void storedNamesAndUnknownFallbackNeverExposeIds() {
        assertEquals(List.of("1. Saved (Offline) – 20 Punkte", "2. Unbekannter Spieler (Offline) – 10 Punkte"),
                render(winners.subList(0, 2), Map.of(second, second.toString()), Set.of(first, second)));
    }

    @Test void nameModeOmitsStatus() {
        config.set("results.offline.display", "name");
        assertEquals(render(winners, names, Set.of()), render(winners, names, Set.of(first)));
    }

    @Test void placeholderOmitsName() {
        config.set("results.offline.display", "PLACEHOLDER");
        assertEquals("1. Spieler offline – 20 Punkte", render(winners, names, Set.of(first)).getFirst());
    }

    @Test void hiddenWinnersDoNotRenumberRemainingPlaces() {
        config.set("results.offline.display", "HIDE");
        assertEquals("2. Anna – 10 Punkte", render(winners, names, Set.of(first)).getFirst());
        assertTrue(render(winners, names, names.keySet()).isEmpty());
    }

    @Test void emptyResultsCanBeSilenced() {
        assertEquals(1, render(List.of(), names, Set.of()).size());
        config.set("results.show-empty", false);
        assertTrue(render(List.of(), names, Set.of()).isEmpty());
    }

    @Test void worldHeaderFooterAndCustomFirstPlace() {
        config.set("results.show-header", true);
        config.set("results.show-footer", true);
        config.set("messages.results-first", "<world> <player>");
        var lines = render(winners, names, Set.of());
        assertEquals(6, lines.size());
        assertEquals("Welt: Nether", lines.get(1));
        assertEquals("Nether Kai", lines.get(2));
    }

    @Test void audienceAndConsoleAreIndependent() {
        assertTrue(settings().includes(false, false));
        config.set("results.audience", "PARTICIPANTS");
        config.set("results.send-to-console", false);
        assertFalse(settings().console());
        assertTrue(settings().includes(true, false));
        assertFalse(settings().includes(false, true));
        config.set("results.audience", "WORLD");
        assertTrue(settings().includes(false, true));
        assertFalse(settings().includes(true, false));
    }

    @Test void invalidVisibilityDoesNotBroadcast() {
        config.set("results.offline.display", "HIDDEN");
        assertFalse(settings().enabled());
        assertEquals(1, warnings.size());
    }

    @Test void worldAndHeaderCanBeSelectedIndependently() {
        config.set("results.show-world", true);
        assertEquals("Welt: Nether", render(winners, names, Set.of()).getFirst());
        config.set("results.show-header", true);
        config.set("results.show-world", false);
        var lines = render(winners, names, Set.of());
        assertEquals(4, lines.size());
        assertFalse(lines.stream().anyMatch(line -> line.contains("Nether")));
    }

    @Test void alignmentCountsVisibleStatusAndKeepsLongNames() {
        config.set("results.align-names", true);
        var lines = render(winners, names, Set.of(first));
        assertEquals("1. Kai (Offline)    – 20 Punkte", lines.getFirst());
        assertEquals(lines.getFirst().indexOf("–"), lines.get(1).indexOf("–"));
        String longName = "LongPlayerName42";
        assertEquals("1. LongPlayerName42 (Offline) – 20 Punkte",
                render(winners, Map.of(first, longName), Set.of(first)).getFirst());
    }

    @Test void geistnetExampleRendersLegacyNamesAndHidesWorld() throws Exception {
        try (var reader = new InputStreamReader(getClass().getResourceAsStream("/config-geistnet-example.yml"),
                StandardCharsets.UTF_8)) {
            var example = new YamlConfiguration();
            example.load(reader);
            example.setDefaults(config);
            config = example;
        }
        var lines = render(winners, names, Set.of(second));
        assertEquals(List.of("=== Monsterhunt final result ===", "1. Kai              20 Punkte",
                "2. player offline   10 Punkte", "2. Anna             10 Punkte"), lines);
        assertTrue(warnings.isEmpty());
        assertEquals(3, config.getInt("rewards.winners"));
    }
}
