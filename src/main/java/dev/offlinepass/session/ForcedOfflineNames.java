package dev.offlinepass.session;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class ForcedOfflineNames {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Set<String> NAMES = ConcurrentHashMap.newKeySet();
    private static final Path PATH = FMLPaths.CONFIGDIR.get().resolve("offlinepass").resolve("forced-offline-names.txt");

    private ForcedOfflineNames() {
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
            LOGGER.warn("OfflinePass could not load forced offline names from {}", PATH, e);
        }
    }

    public static boolean contains(String username) {
        return NAMES.contains(normalize(username));
    }

    public static boolean add(String username) {
        String normalized = normalize(username);
        if (normalized.isBlank() || !NAMES.add(normalized)) {
            return false;
        }
        save();
        return true;
    }

    public static boolean remove(String username) {
        String normalized = normalize(username);
        if (normalized.isBlank() || !NAMES.remove(normalized)) {
            return false;
        }
        save();
        return true;
    }

    public static List<String> list() {
        return NAMES.stream().sorted(Comparator.naturalOrder()).toList();
    }

    private static void save() {
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, String.join(System.lineSeparator(), list()) + System.lineSeparator(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            LOGGER.warn("OfflinePass could not persist forced offline names", e);
        }
    }

    private static String normalize(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }
}
