package com.kaloyandonev.serverfuser.helpers.presence;

import com.kaloyandonev.serverfuser.Constants;
import com.kaloyandonev.serverfuser.Messages.PresenceUpdate;
import com.kaloyandonev.serverfuser.Presence.Presence;
import com.kaloyandonev.serverfuser.Presence.PresenceCache;
import com.kaloyandonev.serverfuser.helpers.sync.SyncSend;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.CanContinueSleepingEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;

public class PresenceHelper {
    public static void report(ServerPlayer p, UnaryOperator<Presence> change) {
        Presence base = PresenceCache.byUUID(p.getUUID())
                .orElseGet(() -> Presence.skeleton(p.getUUID(), p.getGameProfile().getName()));
        SyncSend.send(new PresenceUpdate(change.apply(base)));
    }
}
