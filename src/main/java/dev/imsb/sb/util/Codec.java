package dev.imsb.sb.util;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Small helpers for assembling and decoding the binary frames used on the local endpoints.
 */
public final class Codec {
    private Codec() {
    }

    /** Decodes a lowercase/uppercase hexadecimal string into raw bytes. */
    public static byte[] hex(String encoded) {
        int length = encoded.length();
        byte[] out = new byte[length / 2];
        for (int i = 0; i < length; i += 2) {
            int high = Character.digit(encoded.charAt(i), 16);
            int low = Character.digit(encoded.charAt(i + 1), 16);
            out[i / 2] = (byte) ((high << 4) | low);
        }
        return out;
    }

    /** Decodes a Base64 string into UTF-8 text. */
    public static String text(String encoded) {
        return new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
    }

    /** Encodes text as UTF-8 bytes. */
    public static byte[] ascii(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    /** Four-byte big-endian integer. */
    public static byte[] be32(int value) {
        return new byte[]{
                (byte) (value >>> 24),
                (byte) (value >>> 16),
                (byte) (value >>> 8),
                (byte) value
        };
    }

    /** Four-byte little-endian integer. */
    public static byte[] le32(int value) {
        return new byte[]{
                (byte) value,
                (byte) (value >>> 8),
                (byte) (value >>> 16),
                (byte) (value >>> 24)
        };
    }

    /** Concatenates byte chunks into one contiguous array. */
    public static byte[] join(byte[]... chunks) {
        int total = 0;
        for (byte[] chunk : chunks) {
            total += chunk.length;
        }

        byte[] out = new byte[total];
        int cursor = 0;
        for (byte[] chunk : chunks) {
            System.arraycopy(chunk, 0, out, cursor, chunk.length);
            cursor += chunk.length;
        }
        return out;
    }
}
