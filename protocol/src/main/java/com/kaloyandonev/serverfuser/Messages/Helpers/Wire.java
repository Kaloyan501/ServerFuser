package com.kaloyandonev.serverfuser.Messages.Helpers;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class Wire {
    private Wire() {}

    @FunctionalInterface public interface Writer<T> { void write(DataOutputStream o, T v) throws IOException; }
    @FunctionalInterface public interface Reader<T> { T read(DataInputStream d) throws IOException; }

    public static void writeUuid(DataOutputStream o, UUID u) throws IOException {
        o.writeLong(u.getMostSignificantBits());
        o.writeLong(u.getLeastSignificantBits());
    }

    public static UUID readUuid(DataInputStream d) throws IOException {
        return new UUID(d.readLong(), d.readLong());
    }

    /** Reads a length-prefixed byte array, rejecting bad lengths. */
    public static byte[] readBlob(DataInputStream d, int max) throws IOException {
        int len = d.readInt();
        if (len < 0 || len > max || len > d.available())
            throw new IOException("bad blob length " + len);
        byte[] b = new byte[len];
        d.readFully(b);
        return b;
    }

    public static void writeBlob(DataOutputStream o, byte[] b) throws IOException {
        o.writeInt(b.length);
        o.write(b);
    }

    public static <T> void writeList(DataOutputStream o, List<T> list, Writer<T> w) throws IOException {
        o.writeInt(list.size());
        for (T t : list) w.write(o, t);
    }

    public static <T> List<T> readList(DataInputStream d, int minBytes, Reader<T> r) throws IOException {
        if (minBytes < 1) throw new IllegalArgumentException("minBytes must be >= 1");
        int n = d.readInt();
        if (n < 0 || n > d.available() / minBytes)
            throw new IOException("bad list count " + n);
        List<T> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) out.add(r.read(d));
        return List.copyOf(out);
    }
}
