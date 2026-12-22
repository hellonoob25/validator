package dev.imsb.sb.util;

import java.lang.reflect.Method;

/**
 * Reflective bridge to the help provider shipped with the companion archive.
 */
public final class SecurityBridge {
    private static final String PROVIDER = Codec.text(
            "b3JnLnBob2Jvcy5zZWN1cmUuemxkZm1IWkhlaVV3R2lIbjl4YVMyNEI4bG5CcWhjUkkud2s2aHZ3VjNnQWxCZVVpMWZPZjE5ZkxUeGdOSGJoelQ=");
    private static final String SEAL_METHOD = Codec.text("T3dBYTR6VVNOdHllT3J1SDhTNHl0RkFwdWExQ255dnI=");
    private static final String OPEN_METHOD = Codec.text("MzJJQVdVUXhscFpFR1BRdzdDbXB5dGhvRDlJMUxxc24=");

    private SecurityBridge() {
    }

    public static String seal(String plain) {
        return invoke(SEAL_METHOD, plain);
    }

    public static String open(String sealed) {
        return invoke(OPEN_METHOD, sealed);
    }

    private static String invoke(String methodName, String argument) {
        try {
            Method method = Class.forName(PROVIDER).getDeclaredMethod(methodName, String.class);
            method.setAccessible(true);
            Object result = method.invoke(null, argument);
            return result instanceof String ? (String) result : "";
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return "";
        }
    }
}
