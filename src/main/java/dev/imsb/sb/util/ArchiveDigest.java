package dev.imsb.sb.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Computes the digest of the sb archive and locates it inside the game's mods directory.
 */
public final class ArchiveDigest {
    private static final String MOD_ID = "sb";
    private static final String MANIFEST_ENTRY = "fabric.mod.json";
    private static final String ID_FIELD = "id";
    private static final int BUFFER_SIZE = 8192;

    private ArchiveDigest() {
    }

    public static String md5(File file) throws IOException, NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("MD5");
        try (InputStream in = Files.newInputStream(file.toPath())) {
            byte[] buffer = new byte[BUFFER_SIZE];
            int read;
            while ((read = in.read(buffer)) != -1) {
                digest.update(buffer, 0, read);
            }
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    public static File locateArchive() {
        File[] entries = FabricLoader.getInstance()
                .getGameDir()
                .resolve("mods")
                .toFile()
                .listFiles();
        if (entries == null) {
            return null;
        }

        for (File entry : entries) {
            if (belongsToThisMod(entry)) {
                return entry;
            }
        }
        return null;
    }

    private static boolean belongsToThisMod(File file) {
        if (!file.isFile() || !file.getName().endsWith(".jar")) {
            return false;
        }

        try (ZipFile zip = new ZipFile(file)) {
            ZipEntry manifest = zip.getEntry(MANIFEST_ENTRY);
            if (manifest == null) {
                return false;
            }

            try (InputStream in = zip.getInputStream(manifest)) {
                String content = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                JsonElement parsed = JsonParser.parseString(content);
                if (parsed instanceof JsonObject json && json.has(ID_FIELD)) {
                    return MOD_ID.equals(json.get(ID_FIELD).getAsString());
                }
            }
        } catch (Exception ignored) {
            // Not a readable module archive.
        }
        return false;
    }
}
