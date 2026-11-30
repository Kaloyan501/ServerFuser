package com.kaloyandonev.serverfuser;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/** Transfers this shard applied, so a source with a lost ack can ask. TTL must exceed the source's query deadline. */
public final class AppliedTx {
    private record Key(UUID sender, long txId) {}
    private record Entry(byte status, long expiresAtNs) {}

    private static final long TTL_NS = TimeUnit.MINUTES.toNanos(15);
    private static final Map<Key, Entry> APPLIED = new ConcurrentHashMap<>();

    public static void record(UUID sender, long txId, byte status) {
        long now = System.nanoTime();
        APPLIED.values().removeIf(e -> e.expiresAtNs() - now < 0);
        APPLIED.put(new Key(sender, txId), new Entry(status, now + TTL_NS));
    }

    public static byte lookup(UUID sender, long txId) {
        Entry e = APPLIED.get(new Key(sender, txId));
        return (e == null || e.expiresAtNs() - System.nanoTime() < 0) ? MessageTypes.STATUS_NOT_APPLIED : e.status();
    }
}