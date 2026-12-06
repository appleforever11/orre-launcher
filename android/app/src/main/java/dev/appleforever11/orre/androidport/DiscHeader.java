package dev.appleforever11.orre.androidport;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

final class DiscHeader {
    private static final long FULL_DISC_BYTES = 1_459_978_240L;

    private DiscHeader() {}

    static void check(InputStream input, long size, String expectedId) throws IOException {
        byte[] header = new byte[32];
        int offset = 0;
        while (offset < header.length) {
            int count = input.read(header, offset, header.length - offset);
            if (count < 0) {
                throw new IOException("The disc header is incomplete. Copy the full disc image and choose it again.");
            }
            offset += count;
        }

        if ((header[28] & 0xff) != 0xc2 || header[29] != 0x33 ||
                (header[30] & 0xff) != 0x9f || header[31] != 0x3d) {
            throw new IOException("Choose an uncompressed GameCube ISO or GCM. Convert compressed images to ISO first.");
        }

        String discId = new String(header, 0, 6, StandardCharsets.US_ASCII);
        if (!expectedId.equals(discId) || header[6] != 0 || header[7] != 0) {
            throw new IOException("Choose the original North American release (" + expectedId + ", revision 0).");
        }
        if (size < 0) {
            throw new IOException("Copy the ISO to device storage and choose it from Files so its size can be checked.");
        }
        if (size != FULL_DISC_BYTES) {
            throw new IOException("Choose a full-size disc image. Re-copy the original disc if this file is trimmed or incomplete.");
        }
    }
}
