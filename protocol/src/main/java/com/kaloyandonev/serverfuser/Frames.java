package com.kaloyandonev.serverfuser;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/** Wire framing: [int len][body], body = [byte id][payload]. */
public final class Frames {
    public static final int MAX_FRAME = 1_048_576;

    private Frames() {}

    public static byte[] read(DataInputStream in) throws IOException {
        int len = in.readInt();
        if (len < 1 || len > MAX_FRAME) throw new IOException("bad frame length " + len);
        byte[] body = new byte[len];
        in.readFully(body);
        return body;
    }

    public static void write(DataOutputStream out, byte[] body) throws IOException {
        if (body.length > MAX_FRAME) throw new IOException("frame too large: " + body.length);
        out.writeInt(body.length);
        out.write(body);
        out.flush();
    }
}