package com.kaloyandonev.serverfuser.Presence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class PresenceCache {
    private static volatile List<Presence> players = List.of();        // immutable snapshot, swapped whole
    private static volatile Runnable onChange = () -> {};

    public static void onChange(Runnable r) { onChange = r; }
    public static void set(List<Presence> p) { players = p; onChange.run(); }
    public static List<Presence> all() { return players; }

    public static Optional<Presence> byName(String name) {
        for (Presence p : players) if (p.playerName().equalsIgnoreCase(name)) return Optional.of(p);
        return Optional.empty();
    }

    public static Optional<Presence> byUUID(UUID uuid) {
        for (Presence p : players) {
            if (p.playerUUID().equals(uuid)) {
                return Optional.of(p);
            }
        }
        return Optional.empty();
    }
}
