package dev.offlinepass.session;

import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class LoginRegistry {
    private static final ConcurrentMap<UUID, LoginKind> KINDS_BY_UUID = new ConcurrentHashMap<>();
    private static final ConcurrentMap<String, UUID> UUID_BY_NAME = new ConcurrentHashMap<>();

    private LoginRegistry() {
    }

    public static void mark(String username, UUID uuid, LoginKind kind) {
        if (username == null || uuid == null || kind == null) {
            return;
        }

        KINDS_BY_UUID.put(uuid, kind);
        UUID_BY_NAME.put(normalize(username), uuid);
    }

    public static LoginKind get(UUID uuid) {
        return KINDS_BY_UUID.get(uuid);
    }

    public static LoginKind get(String username) {
        UUID uuid = UUID_BY_NAME.get(normalize(username));
        return uuid == null ? null : KINDS_BY_UUID.get(uuid);
    }

    public static void remove(String username, UUID uuid) {
        if (uuid != null) {
            KINDS_BY_UUID.remove(uuid);
        }
        if (username != null) {
            UUID_BY_NAME.remove(normalize(username), uuid);
        }
    }

    private static String normalize(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }
}
