package com.ionxtech.push;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;

final class EnrollmentClient {
    private EnrollmentClient() {}

    static URI endpoint(String baseUrl, String appId, boolean debuggable) {
        if (appId == null || !appId.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("Use the ionXpush app ID from the Control Center.");
        }

        URI base;
        try {
            base = URI.create(baseUrl);
        } catch (IllegalArgumentException | NullPointerException error) {
            throw new IllegalArgumentException("Use an ionXpush API base URL.");
        }

        String host = base.getHost();
        boolean localDebug = debuggable && "http".equalsIgnoreCase(base.getScheme()) && isLocalHost(host);
        String path = base.getPath();
        if (host == null || base.getUserInfo() != null || base.getQuery() != null || base.getFragment() != null
                || (path != null && !path.isEmpty() && !"/".equals(path))
                || (!"https".equalsIgnoreCase(base.getScheme()) && !localDebug)) {
            throw new IllegalArgumentException("Use the HTTPS API origin or a local Android debug origin.");
        }
        return base.resolve("/v1/sdk/apps/" + appId + "/installations");
    }

    static String enroll(
            URI endpoint,
            String enrollmentKey,
            String installationKey,
            String fcmToken,
            String deviceModel,
            String osVersion,
            boolean sdkRenderer
    ) throws IOException, Rejected {
        JsonObject payload = new JsonObject();
        payload.addProperty("installationKey", installationKey);
        payload.addProperty("fcmToken", fcmToken);
        payload.addProperty("notificationRenderer", sdkRenderer ? "sdk" : "system");
        if (deviceModel != null && !deviceModel.trim().isEmpty()) {
            payload.addProperty("deviceModel", limit(deviceModel.trim(), 120));
        }
        if (osVersion != null && !osVersion.trim().isEmpty()) {
            payload.addProperty("osVersion", limit(osVersion.trim(), 80));
        }
        byte[] body = payload.toString().getBytes(StandardCharsets.UTF_8);

        URL url = endpoint.toURL();
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        try {
            connection.setRequestMethod("PUT");
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(10_000);
            connection.setReadTimeout(10_000);
            connection.setDoOutput(true);
            connection.setRequestProperty("Authorization", "Bearer " + enrollmentKey);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setRequestProperty("Accept", "application/json");
            connection.setFixedLengthStreamingMode(body.length);
            try (OutputStream output = connection.getOutputStream()) {
                output.write(body);
            }

            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) {
                throw new Rejected(status);
            }

            try (InputStreamReader input = new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)) {
                JsonObject result = JsonParser.parseReader(input).getAsJsonObject();
                JsonElement success = result.get("success");
                if (success != null && success.isJsonPrimitive() && success.getAsJsonPrimitive().isBoolean()
                        && success.getAsBoolean()) {
                    JsonElement data = result.get("data");
                    if (data != null && data.isJsonObject()) {
                        JsonElement id = data.getAsJsonObject().get("subscriberId");
                        if (id != null && id.isJsonPrimitive() && id.getAsJsonPrimitive().isString()
                                && !id.getAsString().trim().isEmpty()) {
                            return id.getAsString();
                        }
                    }
                }
            } catch (JsonParseException | IllegalStateException error) {
                throw new Rejected(status);
            }
            throw new Rejected(status);
        } finally {
            connection.disconnect();
        }
    }

    private static boolean isLocalHost(String host) {
        return "localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host)
                || "10.0.2.2".equals(host) || "[::1]".equals(host);
    }

    private static String limit(String text, int maxLength) {
        return text.length() <= maxLength ? text : text.substring(0, maxLength);
    }

    static final class Rejected extends Exception {
        private final int status;

        Rejected(int status) {
            super("ionXpush enrollment failed with HTTP " + status + ".");
            this.status = status;
        }

        int status() {
            return status;
        }

        boolean isRetryable() {
            return status == 408 || status == 429 || status >= 500;
        }
    }
}
