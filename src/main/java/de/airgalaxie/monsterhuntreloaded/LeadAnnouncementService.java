package de.airgalaxie.monsterhuntreloaded;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Server;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static de.airgalaxie.monsterhuntreloaded.LeadAnnouncementSettings.Mode;
import static de.airgalaxie.monsterhuntreloaded.Messages.text;

final class LeadAnnouncementService {
    static final int PERIOD = 2;
    private final LeadAnnouncementSettings settings;
    private final Messages messages;
    private final Supplier<Audience> players;
    private final Predicate<String> cmi;
    private final Consumer<String> warn;
    private final Map<UUID, Display> active = new HashMap<>();
    private boolean warned;

    private record Display(UUID leader, BossBar bar, int remaining) {}

    static LeadAnnouncementService create(MonsterHuntPlugin plugin) {
        Server server = plugin.getServer();
        var settings = LeadAnnouncementSettings.read(plugin.getConfig(), plugin.getLogger()::warning);
        var service = new LeadAnnouncementService(settings, plugin.messages(),
                () -> Audience.audience(server.getOnlinePlayers()), command -> {
                    var cmi = server.getPluginCommand("cmi");
                    return cmi != null && cmi.getPlugin().isEnabled()
                            && cmi.getPlugin().getName().equalsIgnoreCase("CMI")
                            && server.dispatchCommand(server.getConsoleSender(), command);
                }, plugin.getLogger()::warning);
        if (settings.enabled() && settings.type() != Mode.CHAT) {
            server.getScheduler().runTaskTimer(plugin, service::tick, PERIOD, PERIOD);
        }
        return service;
    }

    LeadAnnouncementService(LeadAnnouncementSettings settings, Messages messages, Supplier<Audience> players,
                            Predicate<String> cmi, Consumer<String> warn) {
        this.settings = settings;
        this.messages = messages;
        this.players = players;
        this.cmi = cmi;
        this.warn = warn;
    }

    // Called after scoring. A tied player can take the sole lead again.
    void scored(UUID world, Map<UUID, Integer> scores, UUID player, String name, int previous, int total) {
        if (!settings.enabled()) return;
        int other = scores.entrySet().stream().filter(e -> !e.getKey().equals(player))
                .mapToInt(Map.Entry::getValue).max().orElse(0);
        if (total <= other) {
            if (total == other) clear(world);
            return;
        }
        if (settings.changesOnly() && previous > other) {
            // Refresh the score without restarting the current announcement.
            Display current = active.get(world);
            if (current != null && current.leader().equals(player)) {
                current.bar().name(messages.bossBar(text("player", name), text("points", total)));
            }
            return;
        }
        var mode = settings.type();
        var who = text("player", name);
        var points = text("points", total);
        if (mode == Mode.CHAT) {
            messages.send(players.get(), "lead", who, points);
            return;
        }
        Component title = messages.bossBar(who, points);
        if (mode == Mode.CMI) {
            if (sendCmi(world, title)) {
                clear(world);
                return;
            }
            if (settings.fallback() == Mode.CHAT) {
                messages.send(players.get(), "lead", who, points);
                return;
            }
        }
        Display current = active.get(world);
        BossBar bar = current == null ? BossBar.bossBar(title, 1f, settings.color(), settings.overlay())
                : current.bar().name(title).progress(1f);
        active.put(world, new Display(player, bar, settings.seconds() * 20));
        players.get().showBossBar(bar);
    }

    private boolean sendCmi(UUID world, Component title) {
        String plain = PlainTextComponentSerializer.plainText().serialize(title);
        // Keep user text out of CMI's command options.
        String safe = plain.replaceAll("[\\r\\n]+", " ").replaceAll("(?<!\\S)-", "–");
        String seconds = BigDecimal.valueOf(settings.cmiSeconds()).stripTrailingZeros().toPlainString();
        String command = "cmi bossbarmsg all -n:mh_" + world + " -t:" + seconds
                + " -c:" + settings.cmiColor().name().toLowerCase(Locale.ROOT) + " " + safe;
        try {
            if (cmi.test(command)) return true;
        } catch (RuntimeException ex) {
            if (!warned) warn.accept("CMI command failed: " + ex.getMessage());
        }
        if (!warned) warn.accept("CMI bossbar unavailable. Using " + settings.fallback());
        warned = true;
        return false;
    }

    void tick() {
        if (active.isEmpty()) return;
        var iterator = active.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            Display display = entry.getValue();
            int left = display.remaining() - PERIOD;
            if (left <= 0) {
                players.get().hideBossBar(display.bar());
                iterator.remove();
            } else {
                if (settings.countdown()) display.bar().progress(left / (settings.seconds() * 20f));
                entry.setValue(new Display(display.leader(), display.bar(), left));
            }
        }
    }

    void invalidate(UUID world, UUID player) {
        Display current = active.get(world);
        if (current != null && current.leader().equals(player)) clear(world);
    }

    void clear(UUID world) {
        Display display = active.remove(world);
        if (display != null) players.get().hideBossBar(display.bar());
    }

    void clearAll() {
        active.values().forEach(display -> players.get().hideBossBar(display.bar()));
        active.clear();
    }
}
