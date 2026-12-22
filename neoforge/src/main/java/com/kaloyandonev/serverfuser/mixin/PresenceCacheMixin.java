package com.kaloyandonev.serverfuser.mixin;

import com.kaloyandonev.serverfuser.Presence.Presence;
import com.kaloyandonev.serverfuser.Presence.PresenceCache;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(PresenceCache.class)
abstract class PresenceCacheMixin {

    @Inject(method = "set", at = @At("TAIL"))
    private static void sf$refreshAnnouncement(
            List<Presence> players,
            CallbackInfo ci
    ) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;

        server.execute(() -> {
            ((ServerLevelInvoker) (Object) server.overworld())
                    .serverfuser$announceSleepStatus();
        });
    }
}