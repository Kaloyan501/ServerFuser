package com.kaloyandonev.serverfuser.Presence;

import com.kaloyandonev.serverfuser.Messages.Presence;

import java.util.List;
import java.util.Optional;

public final class PresenceCache {
    private static volatile List<Presence> players = List.of();        // immutable snapshot, swapped whole

    public static void set(List<Presence> p) { players = p; }
    public static List<Presence> all() { return players; }
    public static Optional<Presence> byName(String name) {
        for (Presence p : players) if (p.playerName().equalsIgnoreCase(name)) return Optional.of(p);
        return Optional.empty();
    }
}
