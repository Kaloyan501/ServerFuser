package com.kaloyandonev.serverfuser.helpers.transfer;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.OptionalInt;
import java.util.UUID;

public class GetPlayerParameters {
    public static OptionalInt getPlayerGameMode(UUID playerUUID) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();

        if (server == null) return OptionalInt.empty();

        ServerPlayer player = server.getPlayerList().getPlayer(playerUUID);

        if (player == null) return OptionalInt.empty();

        return OptionalInt.of(
                player.gameMode.getGameModeForPlayer().getId()
        );
    }

    public static String getPlayerAchievements(UUID playerUUID) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return null;

        ServerPlayer player = server.getPlayerList().getPlayer(playerUUID);
        if (player == null) return null;

        JsonObject result = new JsonObject();

        for (AdvancementHolder advancement :
                server.getAdvancements().getAllAdvancements()) {

            AdvancementProgress progress =
                    player.getAdvancements().getOrStartProgress(advancement);

            if (!progress.hasProgress()) continue;

            JsonElement encoded = AdvancementProgress.CODEC
                    .encodeStart(JsonOps.INSTANCE, progress)
                    .getOrThrow();

            result.add(advancement.id().toString(), encoded);
        }

        return new Gson().toJson(result);
    }

    public static String getPlayerStats(UUID playerUUID) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();

        if (server == null) return null;

        ServerPlayer player = server.getPlayerList().getPlayer(playerUUID);

        if (player == null) return null;

        return player.getStats().toJson();
    }
}
