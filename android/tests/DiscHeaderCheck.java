package dev.appleforever11.orre.androidport;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

final class DiscHeaderCheck {
    private static final long FULL = 1459978240L;

    public static void main(String[] args) throws IOException {
        byte[] colo = disc("GC6E01");
        byte[] xd = disc("GXXE01");
        DiscHeader.check(new ByteArrayInputStream(colo), FULL, "GC6E01");
        DiscHeader.check(new ByteArrayInputStream(xd), FULL, "GXXE01");
        rejects(xd, FULL, "GC6E01", "North American");
        rejects(disc("GC6P01"), FULL, "GC6E01", "North American");
        rejects(colo, FULL - 1, "GC6E01", "full-size");
        rejects(colo, -1, "GC6E01", "size can be checked");
        rejects(new byte[32], FULL, "GC6E01", "uncompressed");
        rejects(new byte[5], FULL, "GC6E01", "incomplete");
        colo[7] = 1;
        rejects(colo, FULL, "GC6E01", "revision 0");
        System.out.println("DiscHeader: 9 synthetic cases passed");
    }

    private static byte[] disc(String id) {
        byte[] bytes = new byte[32];
        System.arraycopy(id.getBytes(StandardCharsets.US_ASCII), 0, bytes, 0, 6);
        bytes[28] = (byte) 0xc2;
        bytes[29] = 0x33;
        bytes[30] = (byte) 0x9f;
        bytes[31] = 0x3d;
        return bytes;
    }

    private static void rejects(byte[] bytes, long size, String id, String message) throws IOException {
        try {
            DiscHeader.check(new ByteArrayInputStream(bytes), size, id);
        } catch (IOException expected) {
            if (!expected.getMessage().contains(message)) {
                throw expected;
            }
            return;
        }
        throw new AssertionError("Expected rejection: " + message);
    }
}
