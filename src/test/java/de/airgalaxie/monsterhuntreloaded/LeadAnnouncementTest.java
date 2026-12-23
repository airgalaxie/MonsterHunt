package de.airgalaxie.monsterhuntreloaded;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

class LeadAnnouncementTest {
    private static final String ROOT = "hunt.lead-announcement.";
    private final UUID world = UUID.randomUUID();
    private final UUID leader = UUID.randomUUID();
    private final UUID rival = UUID.randomUUID();
    private final YamlConfiguration config = new YamlConfiguration();
    private final List<String> warnings = new ArrayList<>();
    private final List<String> chat = new ArrayList<>();
    private final Set<BossBar> visible = new HashSet<>();
    private final Audience audience = new Audience() {
        @Override public void sendMessage(Component message) { chat.add(plain(message)); }
        @Override public void showBossBar(BossBar bar) { visible.add(bar); }
        @Override public void hideBossBar(BossBar bar) { visible.remove(bar); }
    };

    private static String plain(Component value) {
        return PlainTextComponentSerializer.plainText().serialize(value);
    }

    private LeadAnnouncementService service(String type, Predicate<String> cmi) {
        config.set(ROOT + "type", type);
        config.set("messages.prefix", "Hunt: ");
        config.set("messages.lead", "<gold><player> <points></gold>");
        return new LeadAnnouncementService(LeadAnnouncementSettings.read(config, warnings::add),
                new Messages(config), () -> audience, cmi, warnings::add);
    }

    private void score(LeadAnnouncementService service, int previous, int total, int other) {
        service.scored(world, Map.of(leader, total, rival, other), leader, "Jens", previous, total);
    }

    @Test void oldConfigAnnouncesEveryHighScoreExceptTies() {
        var service = service(null, command -> fail());
        score(service, 0, 5, 0);
        score(service, 5, 8, 0);
        score(service, 8, 10, 10);
        score(service, 10, 11, 12);
        assertEquals(List.of("Hunt: Jens 5", "Hunt: Jens 8"), chat);
    }

    @Test void onlyChangesIncludesBreakingATie() {
        config.set(ROOT + "only-on-leader-change", true);
        var service = service("CHAT", command -> fail());
        score(service, 0, 5, 0);
        score(service, 5, 6, 1);
        score(service, 6, 7, 6);
        assertEquals(List.of("Hunt: Jens 5", "Hunt: Jens 7"), chat);
    }

    @Test void leaderUpdatesDoNotRestartTheCountdownAndTiesClearTheBar() {
        config.set(ROOT + "only-on-leader-change", true);
        var service = service("BOSSBAR", command -> fail());
        score(service, 0, 5, 0);
        service.tick();
        score(service, 5, 8, 0);
        var bar = visible.iterator().next();
        assertEquals("Jens 8", plain(bar.name()));
        assertTrue(bar.progress() < 1f);
        service.scored(world, Map.of(leader, 8, rival, 8), rival, "Kai", 0, 8);
        assertTrue(visible.isEmpty());
    }

    @Test void disabledSuppressesAllOutput() {
        config.set("hunt.announce-lead", false);
        score(service("CMI", command -> fail()), 0, 5, 0);
        assertTrue(chat.isEmpty() && visible.isEmpty());
    }

    @Test void nativeBarUpdatesInPlaceAndExpiresAfterLastUpdate() {
        config.set(ROOT + "bossbar.duration-seconds", 1);
        config.set(ROOT + "bossbar.color", "green");
        config.set(ROOT + "bossbar.overlay", "NOTCHED_6");
        config.set("messages.lead-bossbar", "<bold><player></bold>: <points>");
        var service = service("bossbar", command -> fail());
        score(service, 0, 3, 0);
        BossBar bar = visible.iterator().next();
        assertEquals(BossBar.Color.GREEN, bar.color());
        assertEquals(BossBar.Overlay.NOTCHED_6, bar.overlay());
        service.tick();
        assertTrue(bar.progress() < 1f);
        score(service, 3, 4, 0);
        assertEquals(Set.of(bar), visible);
        assertEquals("Jens: 4", plain(bar.name()));
        assertEquals(1f, bar.progress());
        for (int i = 0; i < 9; i++) service.tick();
        assertTrue(visible.contains(bar));
        service.tick();
        assertTrue(visible.isEmpty());
    }

    @Test void separateWorldsAndCleanup() {
        config.set(ROOT + "bossbar.countdown", false);
        var service = service("BOSSBAR", command -> fail());
        score(service, 0, 1, 0);
        service.scored(UUID.randomUUID(), Map.of(leader, 5), leader, "Kai", 0, 5);
        service.tick();
        service.invalidate(world, rival);
        assertEquals(2, visible.size());
        service.invalidate(world, leader);
        assertEquals(1, visible.size());
        assertEquals(1f, visible.iterator().next().progress());
        service.clearAll();
        assertTrue(visible.isEmpty());
    }

    @Test void cmiUsesNamedBarAndPlainText() {
        var commands = new ArrayList<String>();
        config.set(ROOT + "cmi.duration-seconds", 4);
        config.set(ROOT + "cmi.color", "RED");
        var service = service("CMI", commands::add);
        score(service, 0, 5, 0);
        assertEquals(List.of("cmi bossbarmsg all -n:mh_" + world + " -t:4 -c:red Jens 5"), commands);
        assertTrue(visible.isEmpty() && chat.isEmpty());
    }

    @Test void cmiFallbackWarnsOnceAndRecovers() {
        var service = service("CMI", command -> command.endsWith(" 7"));
        score(service, 0, 5, 0);
        score(service, 5, 6, 0);
        assertEquals(1, warnings.size());
        assertEquals(1, visible.size());
        score(service, 6, 7, 0);
        assertTrue(visible.isEmpty());
    }

    @Test void commandExceptionFallsBackToChat() {
        config.set(ROOT + "fallback", "CHAT");
        var service = service("CMI", command -> { throw new IllegalStateException(); });
        score(service, 0, 5, 0);
        assertEquals(List.of("Hunt: Jens 5"), chat);
    }

    @Test void malformedOptionsUseSafeDefaults() {
        config.set(ROOT + "type", "unknown");
        config.set(ROOT + "fallback", "CMI");
        config.set(ROOT + "bossbar.duration-seconds", -2);
        config.set(ROOT + "cmi.duration-seconds", 0.01);
        config.set(ROOT + "bossbar.color", "invalid");
        var settings = LeadAnnouncementSettings.read(config, warnings::add);
        assertEquals(LeadAnnouncementSettings.Mode.CHAT, settings.type());
        assertEquals(LeadAnnouncementSettings.Mode.BOSSBAR, settings.fallback());
        assertEquals(5, settings.seconds());
        assertEquals(5, settings.cmiSeconds());
        assertEquals(BossBar.Color.YELLOW, settings.color());
        assertEquals(5, warnings.size());
    }

    @Test void geistnetExampleSendsOriginalFractionalDuration() throws Exception {
        try (var reader = new java.io.InputStreamReader(getClass().getResourceAsStream("/config-geistnet-example.yml"),
                java.nio.charset.StandardCharsets.UTF_8)) {
            config.load(reader);
        }
        var commands = new ArrayList<String>();
        var service = new LeadAnnouncementService(LeadAnnouncementSettings.read(config, warnings::add),
                new Messages(config), () -> audience, commands::add, warnings::add);
        score(service, 0, 5, 0);
        assertEquals(List.of("cmi bossbarmsg all -n:mh_" + world
                + " -t:0.2 -c:yellow Jens führt jetzt mit: 5 Punkten!"), commands);
        assertTrue(warnings.isEmpty());
    }

    @Test void invalidCmiTimesFallBackAndNativeTimeStillRequiresIntegers() {
        for (double invalid : new double[]{0, -1, 300.1, Double.NaN, Double.POSITIVE_INFINITY}) {
            config.set(ROOT + "cmi.duration-seconds", invalid);
            assertEquals(5.0, LeadAnnouncementSettings.read(config, warnings::add).cmiSeconds());
        }
        config.set(ROOT + "bossbar.duration-seconds", 0.2);
        config.set(ROOT + "cmi.duration-seconds", 0.05);
        var settings = LeadAnnouncementSettings.read(config, warnings::add);
        assertEquals(0.05, settings.cmiSeconds());
        assertEquals(5, settings.seconds());
        assertEquals(6, warnings.size());
    }
}
