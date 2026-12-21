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

public class PresenceHelper {
    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        Player player = e.getEntity();

        PresenceCache.byUUID(player.getUUID()).ifPresentOrElse(existing -> {
            boolean countToSleep = !player.isSpectator() && player.level().dimension() == Level.OVERWORLD;

            boolean sleepLongEnough = player.isSleeping() && player.isSleepingLongEnough();

            Presence updated = new Presence(
                    existing.playerUUID(),
                    existing.shardUUID(),
                    existing.playerName(),
                    existing.shardName(),
                    countToSleep,
                    sleepLongEnough
            );

            SyncSend.send(new PresenceUpdate(updated));
        }, () -> Constants.LOG.warn("[Presence] No Presence entry yet for {}", player.getGameProfile().getName()));
    }

    @SubscribeEvent
    public void hasDeepSleep(CanContinueSleepingEvent e) {
        if (e.getEntity() instanceof ServerPlayer player) {
            if (player.isSleepingLongEnough()) {
                PresenceCache.byUUID(player.getUUID()).ifPresentOrElse(existing -> {
                    Presence updated = new Presence(
                            existing.playerUUID(),
                            existing.shardUUID(),
                            existing.playerName(),
                            existing.shardName(),
                            existing.countToSleep(),
                            true
                    );

                    SyncSend.send(new PresenceUpdate(updated));
                }, () -> Constants.LOG.warn("[Presence] No Presence entry yet for {}", player.getGameProfile().getName()));
            }
        }
    }

    @SubscribeEvent
    public void wakeUpDuringSleep(PlayerWakeUpEvent e){
        if (e.getEntity() instanceof ServerPlayer player) {
            PresenceCache.byUUID(player.getUUID()).ifPresentOrElse(existing -> {
                Presence updated = new Presence(
                        existing.playerUUID(),
                        existing.shardUUID(),
                        existing.playerName(),
                        existing.shardName(),
                        existing.countToSleep(),
                        false
                );

                SyncSend.send(new PresenceUpdate(updated));
            }, () -> Constants.LOG.warn("[Presence] No Presence entry yet for {}", player.getGameProfile().getName()));
        }
    }

    @SubscribeEvent
    public void checkIfSleepEligible(PlayerEvent.PlayerChangeGameModeEvent e) {
        Player player = e.getEntity();

        if (e.getNewGameMode() == GameType.SPECTATOR) {
            PresenceCache.byUUID(player.getUUID()).ifPresentOrElse(existing -> {
                Presence updated = new Presence(
                        existing.playerUUID(),
                        existing.shardUUID(),
                        existing.playerName(),
                        existing.shardName(),
                        false,
                        false
                );

                SyncSend.send(new PresenceUpdate(updated));
            }, () -> Constants.LOG.warn("[Presence] No Presence entry yet for {}", player.getGameProfile().getName()));
        } else {
            PresenceCache.byUUID(player.getUUID()).ifPresentOrElse(existing -> {
                Presence updated = new Presence(
                        existing.playerUUID(),
                        existing.shardUUID(),
                        existing.playerName(),
                        existing.shardName(),
                        true,
                        false
                );

                SyncSend.send(new PresenceUpdate(updated));
            }, () -> Constants.LOG.warn("[Presence] No Presence entry yet for {}", player.getGameProfile().getName()));
        }
    }
}
