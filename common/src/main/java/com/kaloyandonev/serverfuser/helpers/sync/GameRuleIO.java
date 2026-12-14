package com.kaloyandonev.serverfuser.helpers.sync;

import com.kaloyandonev.serverfuser.Messages.GameRuleData;
import com.mojang.serialization.Dynamic;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.GameRules;

import java.util.Map;
import java.util.TreeMap;

public class GameRuleIO {
    public static Map<String, String> readServerGamerules(MinecraftServer s){
        CompoundTag tag = s.getGameRules().createTag();
        Map<String, String> gameRules = new TreeMap<>();

        for (String k : tag.getAllKeys()) {
            gameRules.put(k, tag.getString(k));
        }

        return gameRules;
    }

    public static void writeServerGamerules(MinecraftServer s, Map<String, String> gameRules){
        CompoundTag tag = new CompoundTag();

        gameRules.forEach(tag::putString);
        GameRules g = new GameRules(new Dynamic<>(NbtOps.INSTANCE, tag));

        s.getGameRules().assignFrom(g, s);
    }

    public static void apply(MinecraftServer s, GameRuleData g){
        if (g.gameRules().equals(readServerGamerules(s))) return;
        writeServerGamerules(s, g.gameRules());
    }
}
