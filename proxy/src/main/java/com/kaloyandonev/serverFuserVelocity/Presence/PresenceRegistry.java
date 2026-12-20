package com.kaloyandonev.serverFuserVelocity.Presence;

import com.kaloyandonev.serverfuser.Presence.Presence;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PresenceRegistry {
    private static final ConcurrentHashMap<UUID, Presence> BY_UUID = new ConcurrentHashMap<>();

    /** Adds or replaces the player's entry; a transfer replaces the old shard. */
    public static void put(Presence p) { BY_UUID.put(p.playerUUID(), p); }

    public static void remove(UUID playerUUID) { BY_UUID.remove(playerUUID); }

    public static @Nullable Presence byUuid(UUID id) { return BY_UUID.get(id); }

    public static @Nullable Presence byName(String name) {
        for (Presence p : BY_UUID.values())
            if (p.playerName().equalsIgnoreCase(name)) return p;
        return null;
    }

    /** Immutable copy for PresenceSync. */
    public static List<Presence> snapshot() { return List.copyOf(BY_UUID.values()); }
}
