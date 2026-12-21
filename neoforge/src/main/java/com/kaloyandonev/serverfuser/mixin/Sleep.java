package com.kaloyandonev.serverfuser.mixin;

import com.kaloyandonev.serverfuser.Constants;
import com.kaloyandonev.serverfuser.Interconnect.InterconnectClient;
import com.kaloyandonev.serverfuser.Messages.SkipNight;
import com.kaloyandonev.serverfuser.helpers.sleep.SleepSkip;
import com.kaloyandonev.serverfuser.helpers.sync.SyncSend;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.SleepStatus;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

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

        if (self.isDay()) {
            SleepSkip.clear();
            SleepSkip.requested = false;
            Constants.LOG.debug("[Sleep] It is day, skipping.");
        }

        if (!InterconnectClient.isAuthority()) {
            if (!InterconnectClient.isConnected()) SleepSkip.requested = false;
            else if (!self.isDay() && !SleepSkip.requested
                    && original.call(status, pct) && status.areEnoughDeepSleeping(pct, self.players())) {
                Constants.LOG.debug("[Sleep] Sending SkipNight Packet...");
                SyncSend.send(new SkipNight());
                SleepSkip.requested = true;
            }
            return false;
        }
        return original.call(status, pct) || (SleepSkip.isForced() && !self.isDay());
    }

    @ModifyExpressionValue(method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/SleepStatus;areEnoughDeepSleeping(ILjava/util/List;)Z"))
    private boolean sf$deepSleep(boolean original) {
        ServerLevel self = (ServerLevel) (Object) this;
        return original || (self.dimension() == Level.OVERWORLD && SleepSkip.isForced() && !self.isDay());
    }
}
