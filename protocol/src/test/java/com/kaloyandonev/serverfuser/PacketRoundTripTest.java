package com.kaloyandonev.serverfuser;

import com.kaloyandonev.serverfuser.Messages.*;
import com.kaloyandonev.serverfuser.Messages.Helpers.Packets;
import com.kaloyandonev.serverfuser.Presence.Presence;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class PacketRoundTripTest {
    static final UUID A = UUID.fromString("05872346-6c55-46d7-b1d4-9de64da1ae96");
    static final UUID B = UUID.fromString("9f3c0e1a-0000-4000-8000-000000000002");
    static final UUID C = UUID.fromString("9f3c0e1a-0000-4000-8000-000000000003");

    static byte[] bytes(int n, int seed) { byte[] b = new byte[n]; new Random(seed).nextBytes(b); return b; }

    /** ~130 KB: well past writeUTF's 64 KiB limit, like a real stats file. */
    static String bigJson() {
        StringBuilder sb = new StringBuilder("{");
        for (int i = 0; i < 5000; i++) sb.append("\"minecraft:stat_").append(i).append("\":").append(i).append(',');
        return sb.append("\"DataVersion\":3955}").toString();
    }

    /** One or more samples per packet type, including edge cases. Add one here for every new packet. */
    static Stream<Packet> samples() {
        byte[] nbt = bytes(100_000, 4);
        String big = bigJson();
        return Stream.of(
                new Handshake(A, MessageTypes.PROTOCOL_VER, 3955, bytes(32, 1)),
                new HandshakeResponse(MessageTypes.HS_OK, true, false),
                new HandshakeResponse("", false, true),
                new Chat(A, "Kaloyan", "minecraft:chat", "{\"text\":\"здравей ✓ 𝄞\"}"),   // Cyrillic + surrogate pair
                new Chat(new UUID(0, 0), "Server", "serverfuser:system", ""),
                new EntityData(A, B, Long.MIN_VALUE, C, "minecraft:the_nether", bytes(32, 2), 0, new byte[0]),
                new EntityData(A, B, 42, C, "mymod:dim", bytes(32, 3), nbt.length, nbt),
                new PlayerData(A, B, -1, C, 3, "{}", "{}", bytes(32, 5), 5, bytes(5, 6)),
                new PlayerData(A, B, 7, C, 0, big, big, bytes(32, 7), nbt.length, nbt),
                new TransferAck(A, 123, MessageTypes.STATUS_OK),
                new TransferAck(A, 0, (byte) -1),
                new Ping(),
                new TransferQuery(A, B, 99),
                new Time(11111111, 2300),
                new Weather(false, false, 50, 200, 300),
                new GameRuleData(Map.of("doDaylightCycle", "true", "randomTickSpeed", "3")),
                new PresenceSync(List.of()),
                new PresenceSync(List.of(new Presence(A, B, "uuid", "shard1", false, false), new Presence(C, Presence.NO_SHARD, "uuid1", "", false, false))),
                new SkipNight(),
                new PresenceUpdate(new Presence(A, B, "someone", "somewhere", false, false))
        );
    }

    static DataInputStream in(byte[] b) { return new DataInputStream(new ByteArrayInputStream(b)); }

    @ParameterizedTest
    @MethodSource("samples")
    void roundTrip(Packet p) throws IOException {
        byte[] wire = Packets.encode(p);
        assertEquals(p.id(), wire[0], "first byte must be the packet id");

        DataInputStream d = in(wire);
        Packet back = Packets.read(d);
        assertEquals(0, d.available(), "read() left trailing bytes: write()/read() field mismatch");
        assertSame(p.getClass(), back.getClass());
        assertArrayEquals(wire, Packets.encode(back), "re-encoding differs: write()/read() field mismatch");
    }

    @ParameterizedTest
    @MethodSource("samples")
    void truncatedFrameThrowsIOException(Packet p) throws IOException {
        byte[] wire = Packets.encode(p);
        int step = Math.max(1, wire.length / 512);           // keep big samples fast
        for (int cut = 0; cut < wire.length; cut += step) {
            byte[] t = Arrays.copyOf(wire, cut);
            int at = cut;
            assertThrows(IOException.class, () -> Packets.read(in(t)), "truncated at byte " + at);
        }
    }

    @Test
    void unknownIdThrowsIOException() {
        assertThrows(IOException.class, () -> Packets.read(in(new byte[]{99})));
    }

    @Test
    void everyPacketTypeHasASample() {
        Set<Class<?>> permitted = Set.of(Packet.class.getPermittedSubclasses());
        Set<Class<?>> sampled = samples().map(Object::getClass).collect(Collectors.toSet());
        assertEquals(permitted, sampled, "add a sample for every new Packet record");
    }

    @Test
    void packetIdsAreUnique() {
        Map<Byte, Set<Class<?>>> byId = samples().collect(Collectors.groupingBy(Packet::id,
                Collectors.mapping(Object::getClass, Collectors.toSet())));
        byId.forEach((id, classes) -> assertEquals(1, classes.size(), "id " + id + " shared by " + classes));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, Integer.MAX_VALUE})
    void corruptNbtLengthThrowsIOException(int badLen) throws IOException {
        // EntityData layout: id(1) sender(16) receiver(16) txId(8) entity(16) dimId(2+1) sha(32) nbtLen(4) nbt
        byte[] wire = Packets.encode(new EntityData(A, B, 1, C, "x", bytes(32, 9), 0, new byte[0]));
        ByteBuffer.wrap(wire).putInt(1 + 16 + 16 + 8 + 16 + 3 + 32, badLen);
        assertThrows(IOException.class, () -> Packets.read(in(wire)));
    }

    @Test
    void pingIsOneByte() throws IOException {
        assertArrayEquals(new byte[]{ new Ping().id() }, Packets.encode(new Ping()));
    }
}
