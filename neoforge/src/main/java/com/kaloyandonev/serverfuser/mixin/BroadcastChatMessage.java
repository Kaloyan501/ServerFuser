package com.kaloyandonev.serverfuser.mixin;

import com.kaloyandonev.serverfuser.ChatDelivery;
import com.kaloyandonev.serverfuser.Constants;
import com.kaloyandonev.serverfuser.Interconnect.InterconnectClient;
import com.kaloyandonev.serverfuser.Messages.Chat;
import com.kaloyandonev.serverfuser.Messages.Helpers.Packets;
import com.kaloyandonev.serverfuser.TransferState;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;
import java.io.IOException;
import java.util.UUID;
import java.util.function.Predicate;

//import com.kaloyandonev.serverfuser.MessageTypes;


@Mixin(PlayerList.class)
public abstract class BroadcastChatMessage {

    @Shadow
    @Final
    private MinecraftServer server;

    @Inject(
            method = "broadcastChatMessage(Lnet/minecraft/network/chat/PlayerChatMessage;Ljava/util/function/Predicate;Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/network/chat/ChatType$Bound;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void serverfuser$replaceChat(PlayerChatMessage message,
                                         Predicate<ServerPlayer> shouldFilterMessageTo,
                                         @Nullable ServerPlayer sender,
                                         ChatType.Bound boundChatType,
                                         CallbackInfo ci) {

        UUID uuid = sender != null ? sender.getUUID() : new UUID(0L, 0L);
        String name = sender != null ? sender.getGameProfile().getName() : "Server";
        String chatTypeKey = boundChatType.chatType().unwrapKey()
                .map(k -> k.location().toString())
                .orElse("minecraft:chat");

        Component full = boundChatType.decorate(message.decoratedContent());
        ChatDelivery.deliver(this.server, full);
        try {
            InterconnectClient.send(Packets.encode(new Chat(uuid, name, chatTypeKey,
                    Component.Serializer.toJson(full, this.server.registryAccess()))));
        } catch (IOException e) {
            Constants.LOG.error(e.toString());
        }
        ci.cancel();
    }

    @Inject(method = "broadcastSystemMessage(Lnet/minecraft/network/chat/Component;Z)V", at = @At("HEAD"))
    private void serverfuser$relaySystem(Component message, boolean bypassHiddenChat, CallbackInfo ci) {
        try {
            InterconnectClient.send(Packets.encode(new Chat(new UUID(0, 0), "Server", "serverfuser:system",
                    Component.Serializer.toJson(message, this.server.registryAccess()))));
        } catch (IOException e) {
            Constants.LOG.error(e.toString());
        }
    }

    @WrapWithCondition(method = "placeNewPlayer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/players/PlayerList;broadcastSystemMessage(Lnet/minecraft/network/chat/Component;Z)V"))
    private boolean serverfuser$skipJoin(PlayerList self, Component msg, boolean bypass,
                                         @Local(argsOnly = true) ServerPlayer player) {
        return !TransferState.consumeArriving(player.getUUID());
    }
}

