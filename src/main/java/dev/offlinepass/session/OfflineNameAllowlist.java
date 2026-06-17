package dev.offlinepass.session;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class OfflineNameAllowlist {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Set<String> NAMES = ConcurrentHashMap.newKeySet();
    private static final Path PATH = FMLPaths.CONFIGDIR.get().resolve("offlinepass").resolve("offline-name-allowlist.txt");

    private OfflineNameAllowlist() {
    }

    public static void load() {
        NAMES.clear();
        if (!Files.exists(PATH)) {
            return;
        }

        try {
            for (String line : Files.readAllLines(PATH, StandardCharsets.UTF_8)) {
                String normalized = normalize(line);
                if (!normalized.isBlank()) {
                    NAMES.add(normalized);
                }
            }
        } catch (IOException e) {
            LOGGER.warn("OfflinePass could not load offline name allowlist from {}", PATH, e);
        }
    }

    public static boolean contains(String username) {
        return NAMES.contains(normalize(username));
    }

    public static void add(String username) {
        String normalized = normalize(username);
        if (normalized.isBlank() || !NAMES.add(normalized)) {
            return;
        }

        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, normalized + System.lineSeparator(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            LOGGER.warn("OfflinePass could not persist offline name allowlist entry {}", username, e);
        }
    }

    private static String normalize(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }
}
