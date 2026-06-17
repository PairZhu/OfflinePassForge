package dev.offlinepass.config;

import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class OfflinePassConfig {
    private static volatile boolean enabled = true;
    private static volatile boolean logAllowedPlayers = true;
    private static final Set<String> blacklist = ConcurrentHashMap.newKeySet();
    private static final Set<String> whitelist = ConcurrentHashMap.newKeySet();

    private OfflinePassConfig() {
    }

    public static void load() {
        enabled = Boolean.parseBoolean(System.getProperty("offlinepass.enabled", "true"));
        logAllowedPlayers = Boolean.parseBoolean(System.getProperty("offlinepass.logAllowedPlayers", "true"));
        loadCsv(System.getProperty("offlinepass.blacklist", ""), blacklist);
        loadCsv(System.getProperty("offlinepass.whitelist", ""), whitelist);
    }

    public static boolean shouldPass(String username) {
        if (!enabled || username == null || username.isBlank()) {
            return false;
        }

        String normalized = normalize(username);
        if (blacklist.contains(normalized)) {
            return false;
        }

        return whitelist.isEmpty() || whitelist.contains(normalized);
    }

    public static boolean logAllowedPlayers() {
        return logAllowedPlayers;
    }

    private static void loadCsv(String raw, Set<String> target) {
        target.clear();
        for (String value : raw.split(",")) {
            String normalized = normalize(value);
            if (!normalized.isBlank()) {
                target.add(normalized);
            }
        }
    }

    private static String normalize(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }
}
