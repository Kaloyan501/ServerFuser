package com.kaloyandonev.serverfuser.helpers.transfer;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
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

    /** Server thread only. Flushes vanilla's advancements/<uuid>.json and returns it verbatim (incl. DataVersion). */
    public static String getPlayerAdvancements(ServerPlayer player) throws IOException {
        player.getAdvancements().save();
        return Files.readString(player.server.getWorldPath(LevelResource.PLAYER_ADVANCEMENTS_DIR)
                .resolve(player.getStringUUID() + ".json"), StandardCharsets.UTF_8);
    }

    /** Server thread only. Flushes vanilla's stats/<uuid>.json and returns it verbatim (incl. DataVersion). */
    public static String getPlayerStats(ServerPlayer player) throws IOException {
        player.getStats().save();
        return Files.readString(player.server.getWorldPath(LevelResource.PLAYER_STATS_DIR)
                .resolve(player.getStringUUID() + ".json"), StandardCharsets.UTF_8);
    }
}