package de.airgalaxie.monsterhuntreloaded;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

import static de.airgalaxie.monsterhuntreloaded.Messages.text;
import static de.airgalaxie.monsterhuntreloaded.ResultAnnouncementSettings.Offline;

final class ResultAnnouncementService {
    private final ResultAnnouncementSettings settings;
    private final Messages messages;
    private final Function<UUID, String> storedName;

    ResultAnnouncementService(ResultAnnouncementSettings settings, Messages messages, Function<UUID, String> storedName) {
        this.settings = settings;
        this.messages = messages;
        this.storedName = storedName;
    }

    void announce(World world, Set<UUID> participants, List<RewardService.Result> results,
                  Map<UUID, String> names, Set<UUID> offline) {
        if (!settings.enabled()) return;
        var lines = render(world.getName(), results, names, offline);
        if (lines.isEmpty()) return;
        for (var player : Bukkit.getOnlinePlayers()) {
            if (settings.includes(participants.contains(player.getUniqueId()), world.equals(player.getWorld()))) {
                lines.forEach(player::sendMessage);
            }
        }
        if (settings.console()) lines.forEach(Bukkit.getConsoleSender()::sendMessage);
    }

    private record Row(RewardService.Result result, String name, boolean offline) {}

    List<Component> render(String world, List<RewardService.Result> results,
                           Map<UUID, String> names, Set<UUID> offline) {
        if (!settings.enabled() || (results.isEmpty() && !settings.showEmpty())) return List.of();
        var rows = new ArrayList<Row>();
        for (var result : results) {
            if (settings.maxPlaces() > 0 && result.place() > settings.maxPlaces()) continue;
            UUID id = result.playerId();
            boolean absent = offline.contains(id);
            if (absent && settings.offline() == Offline.HIDE) continue;
            String name = names.get(id);
            if (absent && settings.offline() == Offline.PLACEHOLDER) {
                name = "";
            } else if (unknown(id, name)) {
                name = storedName.apply(id);
                if (unknown(id, name)) name = "";
            }
            rows.add(new Row(result, name, absent));
        }
        // Filtered winners are not the same as a hunt with no qualifying scores.
        if (rows.isEmpty() && !results.isEmpty()) return List.of();
        rows.sort(Comparator.comparingInt((Row r) -> r.result().place())
                .thenComparing(Row::name, String.CASE_INSENSITIVE_ORDER).thenComparing(r -> r.result().playerId()));
        var lines = new ArrayList<Component>();
        var worldTag = text("world", world);
        if (settings.header()) lines.add(messages.format("results-header", worldTag));
        if (settings.world()) lines.add(messages.format("results-world", worldTag));
        if (rows.isEmpty()) lines.add(messages.format("results-empty", worldTag));
        for (Row row : rows) {
            int place = row.result().place();
            Component player = row.offline() && settings.offline() == Offline.PLACEHOLDER
                    ? messages.format("results-offline-placeholder")
                    : row.name().isEmpty() ? messages.format("results-unknown-player") : Component.text(row.name());
            Component status = row.offline() && settings.offline() == Offline.NAME_WITH_STATUS
                    ? messages.format("results-offline-status") : Component.empty();
            if (settings.alignNames()) {
                // Match Geistnet's 16-character column without counting MiniMessage markup.
                var plain = PlainTextComponentSerializer.plainText();
                String label = plain.serialize(player) + plain.serialize(status);
                int padding = 16 - label.codePointCount(0, label.length());
                if (padding > 0) {
                    Component spaces = Component.text(" ".repeat(padding));
                    if (status.equals(Component.empty())) player = player.append(spaces);
                    else status = status.append(spaces);
                }
            }
            String key = switch (place) {
                case 1 -> "results-first";
                case 2 -> "results-second";
                case 3 -> "results-third";
                default -> "results-entry";
            };
            lines.add(messages.formatOr(key, "results-entry", worldTag, text("place", place),
                    text("points", row.result().score()), Placeholder.component("player", player),
                    Placeholder.component("status", status)));
        }
        if (settings.footer()) lines.add(messages.format("results-footer", worldTag));
        return lines;
    }

    private static boolean unknown(UUID id, String name) {
        return name == null || name.isBlank() || id.toString().equalsIgnoreCase(name);
    }
}
