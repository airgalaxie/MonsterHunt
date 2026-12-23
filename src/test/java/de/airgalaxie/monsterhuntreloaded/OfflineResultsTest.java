package de.airgalaxie.monsterhuntreloaded;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class OfflineResultsTest {
    @Test void hidingOfflineWinnersPreservesNamesScoresAndPendingRewards() throws Exception {
        try (Connection db = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            var constructor = DatabaseStorage.class.getDeclaredConstructor(
                    MonsterHuntPlugin.class, Connection.class, Path.class, boolean.class);
            constructor.setAccessible(true);
            var storage = constructor.newInstance(null, db, null, false);
            var schema = DatabaseStorage.class.getDeclaredMethod("createSchema");
            schema.setAccessible(true);
            schema.invoke(storage);
            UUID id = UUID.randomUUID();
            try (var stmt = db.createStatement()) {
                stmt.execute("INSERT INTO hunts(hunt_id,world_uuid,started_at,start_type,completion_state) VALUES " +
                        "(1,'world','a','MANUAL','RUNNING'), (2,'world','b','MANUAL','RUNNING')");
            }
            storage.completeHunt(1, Map.of(id, 1), Set.of(), Map.of(), Map.of(id, "Kai"), Map.of(), Map.of(), true);
            storage.completeHunt(2, Map.of(id, 20), Set.of(), Map.of(id, 1), Map.of(), Map.of(id, 1), Map.of(), true);
            var config = new YamlConfiguration();
            config.set("results.enabled", true);
            config.set("results.offline.display", "HIDE");
            var service = new ResultAnnouncementService(ResultAnnouncementSettings.read(config, message -> fail(message)),
                    new Messages(config), storage::lastName);
            assertTrue(service.render("world", List.of(new RewardService.Result(1, id, 20)), Map.of(), Set.of(id)).isEmpty());
            assertEquals("Kai", storage.lastName(id));
            assertEquals(20, storage.highScore(id));
            assertEquals(1, storage.pendingActions(id).size());
            var action = storage.pendingActions(id).getFirst();
            assertEquals("PLACE_REWARD", action.type());
            assertEquals(1, action.rewardPlace());
            try (var stmt = db.createStatement();
                 var rows = stmt.executeQuery("SELECT placement FROM hunt_results WHERE hunt_id=2")) {
                assertTrue(rows.next());
                assertEquals(1, rows.getInt(1));
            }
            var grants = new java.util.ArrayList<Integer>();
            assertThrows(IllegalStateException.class, () -> ReconnectStore.deliverReward(storage, action,
                    grants::add, place -> {
                        assertEquals(1, place);
                        assertTrue(storage.pendingActions(id).isEmpty());
                        throw new IllegalStateException("Simulated chat failure");
                    }));
            assertEquals(List.of(1), grants);
            assertTrue(storage.pendingActions(id).isEmpty());
        }
    }
}
