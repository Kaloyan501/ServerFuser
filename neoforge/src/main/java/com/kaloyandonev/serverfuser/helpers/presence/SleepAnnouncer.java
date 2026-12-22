package com.kaloyandonev.serverfuser.helpers.presence;

import com.kaloyandonev.serverfuser.Presence.Presence;
import com.kaloyandonev.serverfuser.Presence.PresenceCache;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;

public final class SleepAnnouncer {
    private static int lastSleeping, lastNeeded;

    /** Server thread. Mirrors vanilla: announce only on a change that involves sleepers. */
    public static void update(MinecraftServer s) {
        int pct = s.getGameRules().getInt(GameRules.RULE_PLAYERS_SLEEPING_PERCENTAGE);
        var roster = PresenceCache.all();
        int sleeping = 0;
        for (Presence p : roster)
            if (p.countToSleep() && p.sleeping() && !p.shardUUID().equals(Presence.NO_SHARD)) sleeping++;
        int needed = SleepPolicy.neededToSkip(pct, roster);

        boolean changed = sleeping != lastSleeping || needed != lastNeeded;
        boolean relevant = sleeping > 0 || lastSleeping > 0;
        lastSleeping = sleeping; lastNeeded = needed;
        if (!changed || !relevant) return;

        Component msg = sleeping >= needed
                ? Component.translatable("sleep.skipping_night")
                : Component.translatable("sleep.players_sleeping", sleeping, needed);
        for (ServerPlayer p : s.overworld().players()) p.displayClientMessage(msg, true);
    }
}
