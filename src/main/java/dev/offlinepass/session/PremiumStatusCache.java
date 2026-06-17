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
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class PremiumStatusCache {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<String, PremiumStatus> STATUS_BY_NAME = new ConcurrentHashMap<>();
    private static final Path PATH = FMLPaths.CONFIGDIR.get().resolve("offlinepass").resolve("premium-cache.tsv");

    private PremiumStatusCache() {
    }

    public static void load() {
        STATUS_BY_NAME.clear();
        if (!Files.exists(PATH)) {
            return;
        }

        try {
            for (String line : Files.readAllLines(PATH, StandardCharsets.UTF_8)) {
                String[] parts = line.split("\\t", 2);
                if (parts.length == 2) {
                    STATUS_BY_NAME.put(normalize(parts[0]), PremiumStatus.valueOf(parts[1]));
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            LOGGER.warn("OfflinePass could not load premium status cache from {}", PATH, e);
        }
    }

    public static PremiumStatus get(String username) {
        return STATUS_BY_NAME.getOrDefault(normalize(username), PremiumStatus.UNKNOWN);
    }

    public static void set(String username, PremiumStatus status) {
        String normalized = normalize(username);
        if (normalized.isBlank() || status == null || STATUS_BY_NAME.put(normalized, status) == status) {
            return;
        }

        save();
    }

    private static void save() {
        try {
            Files.createDirectories(PATH.getParent());
            StringBuilder builder = new StringBuilder();
            STATUS_BY_NAME.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .forEach(entry -> builder.append(entry.getKey()).append('\t').append(entry.getValue().name()).append(System.lineSeparator()));
            Files.writeString(PATH, builder.toString(), StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            LOGGER.warn("OfflinePass could not persist premium status cache", e);
        }
    }

    private static String normalize(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }
}
