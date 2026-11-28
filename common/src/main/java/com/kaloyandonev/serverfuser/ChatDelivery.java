package com.kaloyandonev.serverfuser;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class ChatDelivery {
    public static void deliver(MinecraftServer s, Component msg) {   // server thread only
        for (ServerPlayer p : s.getPlayerList().getPlayers()) p.sendSystemMessage(msg);
        Constants.LOG.info("[chat] {}", msg.getString());
    }
}
