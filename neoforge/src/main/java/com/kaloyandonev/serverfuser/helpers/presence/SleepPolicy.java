package com.kaloyandonev.serverfuser.helpers.presence;

import com.kaloyandonev.serverfuser.Presence.Presence;

import java.util.Collection;

public final class SleepPolicy {
    private SleepPolicy() {}

    public static boolean enough(int pct, Collection<Presence> roster) {
        int active = 0, deep = 0;
        for (Presence p : roster) {
            if (!p.countToSleep() || p.shardUUID().equals(Presence.NO_SHARD)) continue;
            active++;
            if (p.sleepLongEnough()) deep++;
        }
        int needed = Math.max(1, (int) (((long) active * pct + 99) / 100));
        return deep >= needed;
    }

    public static int neededToSkip(int pct, Collection<Presence> roster) {
        int active = 0;
        for (Presence p : roster) {
            if (!p.countToSleep() || p.shardUUID().equals(Presence.NO_SHARD)) continue;
            active++;
        }
        return Math.max(1, (int) (((long) active * pct + 99) / 100));
    }
}
