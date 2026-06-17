package dev.offlinepass.session;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;

public final class MojangProfileLookup {
    private static final String URL_PREFIX = "https://api.mojang.com/users/profiles/minecraft/";

    private MojangProfileLookup() {
    }

    public static PremiumStatus lookup(String username) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) URI.create(URL_PREFIX + username).toURL().openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(3000);
        connection.setReadTimeout(3000);

        int response = connection.getResponseCode();
        connection.disconnect();

        if (response == HttpURLConnection.HTTP_OK) {
            return PremiumStatus.PREMIUM;
        }
        if (response == HttpURLConnection.HTTP_NO_CONTENT || response == HttpURLConnection.HTTP_NOT_FOUND) {
            return PremiumStatus.OFFLINE;
        }

        return PremiumStatus.UNKNOWN;
    }
}
