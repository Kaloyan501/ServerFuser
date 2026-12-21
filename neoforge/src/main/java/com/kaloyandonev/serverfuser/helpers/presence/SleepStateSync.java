package com.kaloyandonev.serverfuser.helpers.presence;

import com.kaloyandonev.serverfuser.Constants;
import com.kaloyandonev.serverfuser.Interconnect.InterconnectClient;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.*;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.DEDICATED_SERVER)
public final class SleepStateSync {
    private record Flags(boolean count, boolean deep, boolean sleeping) {}

    private static final int EVERY = 10;
    private static final int HEARTBEAT = 200;
    private static final Map<UUID, Flags> lastSent = new HashMap<>();
    private static int ticks;

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post e) {
        if (!InterconnectClient.isConnected()) { lastSent.clear(); ticks = 0; return; }
        int t = ticks++;
        if (t % EVERY != 0) return;
        boolean heartbeat = t % HEARTBEAT == 0;

        Set<UUID> seen = new HashSet<>();
        for (ServerPlayer p : e.getServer().getPlayerList().getPlayers()) {
            Flags now = new Flags(!p.isSpectator() && p.level().dimension() == Level.OVERWORLD,
                    p.isSleeping() && p.isSleepingLongEnough(), p.isSleeping());
            seen.add(p.getUUID());
            if (heartbeat || !now.equals(lastSent.get(p.getUUID()))) {
                PresenceHelper.report(p, b -> b.withSleep(now.count(), now.deep(), now.sleeping()));
                lastSent.put(p.getUUID(), now);
            }
        }
        lastSent.keySet().retainAll(seen);
    }
}