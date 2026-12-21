package com.kaloyandonev.serverfuser.Messages;

import com.kaloyandonev.serverfuser.MessageTypes;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

public record GameRuleData(Map<String, String> gameRules) implements Packet {
    /**
     * Implementation of the GameRules ServerFuser packet type.
     * Sends the keys and states of ALL registered gamerules if gamerule sync is enabled.
     * See JavaDoc on Packets for more info about how to read/write a packet.
     * @param gameRules - Map object with 2 string keys, 1. Game Rule Key (String), 2. Game Rule Value (String)
     */
    public GameRuleData {
        gameRules = Collections.unmodifiableSortedMap(new TreeMap<>(gameRules));
    }

    public byte id(){return MessageTypes.GAME_RULES; }

    public void write(DataOutputStream o) throws IOException {
        o.writeInt(gameRules.size());
        for (var e: gameRules.entrySet()) {
            o.writeUTF(e.getKey());
            o.writeUTF(e.getValue());
        }
    }

    public static GameRuleData read (DataInputStream d) throws IOException {
        int n = d.readInt();
        if (n < 0 || n > d.available() / 4) {
            throw new IOException("bad rule count " + n);
        }
        Map<String, String> m = new TreeMap<>();
        for (int i = 0; i < n; i++) {
            m.put(d.readUTF(), d.readUTF());
        }
        return new GameRuleData(m);
    }
}
