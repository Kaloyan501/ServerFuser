package com.kaloyandonev.serverfuser.mixin;

import com.kaloyandonev.serverfuser.Interconnect.InterconnectClient;
import com.kaloyandonev.serverfuser.Presence.Presence;
import com.kaloyandonev.serverfuser.Presence.PresenceCache;
import com.kaloyandonev.serverfuser.helpers.presence.SleepPolicy;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.SleepStatus;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
    @Shadow
    private SleepStatus sleepStatus;
    @Shadow private List<ServerPlayer> players;
    @Shadow protected abstract void wakeUpAllPlayers();
    @Shadow protected abstract void resetWeatherCycle();

    @WrapOperation(method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/SleepStatus;areEnoughSleeping(I)Z"))
    private boolean sf$sleepBlock(SleepStatus status, int pct, Operation<Boolean> original) {
        ServerLevel self = (ServerLevel) (Object) this;
        if (self.dimension() != Level.OVERWORLD) return original.call(status, pct);

        if (!InterconnectClient.isAuthority()) return false;
        return !self.isDay() && SleepPolicy.enough(pct, PresenceCache.all());
    }

    @ModifyExpressionValue(method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/SleepStatus;areEnoughDeepSleeping(ILjava/util/List;)Z"))
    private boolean sf$deepSleep(boolean original) {
        ServerLevel self = (ServerLevel) (Object) this;
        return self.dimension() == Level.OVERWORLD || original;
    }

    @Inject(
            method = "announceSleepStatus",
            at = @At("HEAD"),
            cancellable = true
    )
    private void sf$announceSleepStatus(CallbackInfo ci) {
        ServerLevel self = (ServerLevel) (Object) this;

        if (self.dimension() != Level.OVERWORLD) return;

        int pct = self.getGameRules()
                .getInt(GameRules.RULE_PLAYERS_SLEEPING_PERCENTAGE);

        var roster = PresenceCache.all();

        int sleeping = 0;

        for (Presence p : PresenceCache.all()) {
            if (!p.countToSleep()) continue;
            if (p.shardUUID().equals(Presence.NO_SHARD)) continue;
            if (p.sleeping()) sleeping++;
        }

        int needed = SleepPolicy.neededToSkip(pct, PresenceCache.all());

        Component component = Component.literal(sleeping + "/" + needed + " players sleeping");

        for (ServerPlayer player : players) {
            player.displayClientMessage(component, true);
        }

        ci.cancel();
    }
}
