package com.kaloyandonev.serverfuser;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class TransferState {
    private static final long TTL_MS = 30_000;
    private static final Map<UUID, Long> DEPARTING = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> ARRIVING  = new ConcurrentHashMap<>();

    public static void addArriving(UUID playerUUID){
        ARRIVING.put(playerUUID, System.currentTimeMillis() + TTL_MS);
    }

    public static void addDeparting(UUID playerUUID){
        DEPARTING.put(playerUUID, System.currentTimeMillis() + TTL_MS);
    }

    public static boolean consumeArriving(UUID playerUUID)  {
        return live(ARRIVING.remove(playerUUID));
    }

    public static boolean consumeDeparting(UUID playerUUID) {
        return live(DEPARTING.remove(playerUUID));
    }

    private static boolean live(Long expiresAt) {
        return expiresAt != null && expiresAt > System.currentTimeMillis();
    }
}