package de.airgalaxie.monsterhuntreloaded;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.UUID;
import java.util.function.IntConsumer;

public final class ReconnectStore {
    private final MonsterHuntPlugin plugin;
    private final DatabaseStorage storage;

    public ReconnectStore(MonsterHuntPlugin plugin, DatabaseStorage storage) {
        this.plugin = plugin;
        this.storage = storage;
    }

    public void queueReturn(UUID playerId, Location location) { storage.queueReturn(playerId, location); }
    public void queueReward(UUID playerId, int place) { storage.queueReward(playerId, place); }

    public void consume(Player player, RewardService rewards) {
        for (DatabaseStorage.PendingAction action : storage.pendingActions(player.getUniqueId())) {
            if ("PLACE_REWARD".equals(action.type()) && action.rewardPlace() > 0) {
                deliverReward(storage, action, place -> rewards.givePlace(player, place), place -> {
                    if (plugin.getConfig().getBoolean("rewards.offline.notify-on-login", false)) {
                        try {
                            plugin.messages().send(player, "offline-reward", Messages.text("place", place));
                        } catch (RuntimeException ex) {
                            plugin.getLogger().log(java.util.logging.Level.WARNING, "Could not send offline reward notice", ex);
                        }
                    }
                });
            } else if ("RETURN_TELEPORT".equals(action.type()) && action.worldId() != null) {
                World world = plugin.getServer().getWorld(action.worldId());
                if (world != null) {
                    player.teleportAsync(new Location(world, action.x(), action.y(), action.z(), action.yaw(), action.pitch()))
                            .thenAccept(success -> { if (success) storage.completeAction(action.id()); });
                }
            }
        }
    }

    static void deliverReward(DatabaseStorage storage, DatabaseStorage.PendingAction action,
                              IntConsumer grant, IntConsumer notifyPlayer) {
        grant.accept(action.rewardPlace());
        // A failed chat message must never make this reward pending again.
        storage.completeAction(action.id());
        notifyPlayer.accept(action.rewardPlace());
    }
}
