package com.kaloyandonev.serverfuser.helpers.sync;

import com.kaloyandonev.serverfuser.Constants;
import com.kaloyandonev.serverfuser.Interconnect.InterconnectClient;
import com.mojang.serialization.Dynamic;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.GameRules;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Map;
import java.util.TreeMap;

import static com.kaloyandonev.serverfuser.helpers.sync.GameRuleIO.readServerGamerules;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.DEDICATED_SERVER)
public final class GameRulesSync {
    private static final int CHECK_EVERY = 100;
    private static final int HEARTBEAT_EVERY = 600;

    private static int ticks;
    private static Map<String, String> lastSent;

    //TODO: Find a better way to not get non-authoritative shards out of sync instead of sending all gamerules every 60s.
    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post e) {
        if (!InterconnectClient.isAuthority() || !InterconnectClient.isConnected()) {
            lastSent = null;
            ticks = 0;
            return;
        }

        boolean due = ticks % CHECK_EVERY == 0;
        boolean hearthbeat = ticks % HEARTBEAT_EVERY == 0;
        ticks++;
        if (!due) return;

        Map<String, String> now = readServerGamerules(e.getServer());
        if (hearthbeat || !now.equals(lastSent)) {
            SyncSend.send(new com.kaloyandonev.serverfuser.Messages.GameRules(now));
            lastSent = now;
        }

    }
}
