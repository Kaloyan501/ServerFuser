package com.kaloyandonev.serverfuser.helpers.presence;

import com.kaloyandonev.serverfuser.Messages.PresenceUpdate;
import com.kaloyandonev.serverfuser.Presence.Presence;
import com.kaloyandonev.serverfuser.Presence.PresenceCache;
import com.kaloyandonev.serverfuser.helpers.sync.SyncSend;
import net.minecraft.server.level.ServerPlayer;
import java.util.function.UnaryOperator;

public class PresenceHelper {
    public static void report(ServerPlayer p, UnaryOperator<Presence> change) {
        Presence base = PresenceCache.byUUID(p.getUUID())
                .orElseGet(() -> Presence.skeleton(p.getUUID(), p.getGameProfile().getName()));
        SyncSend.send(new PresenceUpdate(change.apply(base)));
    }
}
