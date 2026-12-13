package com.ionxtech.push;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.util.concurrent.TimeUnit;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class EnrollmentClientTest {
    private static final String APP_ID = "com-example-testapp";
    private static final String PATH = "/v1/sdk/apps/" + APP_ID + "/installations";
    private static final String ENROLLMENT_KEY = "test-enrollment-key";
    private static final String INSTALLATION_KEY = "c85ca73a-3f93-476a-a9de-f038bb5d796c";
    private static final String FCM_TOKEN = "test-fcm-registration-token";
    private MockWebServer server;

    @Before
    public void startServer() throws IOException {
        server = new MockWebServer();
        server.start(InetAddress.getByName("127.0.0.1"), 0);
    }

    @After
    public void stopServer() throws IOException {
        server.shutdown();
    }

    @Test
    public void sendsTheEnrollmentContractToTheSelectedApp() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"success\":true,\"data\":{\"subscriberId\":\"dev_test\"}}"));

        assertEquals("dev_test", enroll());
        RecordedRequest request = server.takeRequest(1, TimeUnit.SECONDS);
        assertNotNull(request);
        assertEquals(PATH, request.getPath());
        assertEquals("PUT", request.getMethod());
        assertEquals("Bearer " + ENROLLMENT_KEY, request.getHeader("Authorization"));
        JsonObject payload = JsonParser.parseString(request.getBody().readUtf8()).getAsJsonObject();
        assertEquals(INSTALLATION_KEY, payload.get("installationKey").getAsString());
        assertEquals(FCM_TOKEN, payload.get("fcmToken").getAsString());
        assertEquals("sdk", payload.get("notificationRenderer").getAsString());
        assertEquals("Pixel test device", payload.get("deviceModel").getAsString());
        assertEquals("Android 16", payload.get("osVersion").getAsString());
    }

    @Test
    public void doesNotForwardCredentialsWhenTheServerRedirects() {
        server.enqueue(new MockResponse().setResponseCode(307).setHeader("Location", "/redirect"));
        server.enqueue(new MockResponse().setBody("{\"success\":true}"));

        EnrollmentClient.Rejected error = assertThrows(EnrollmentClient.Rejected.class, this::enroll);
        assertEquals(307, error.status());
        assertFalse(error.isRetryable());
        assertEquals(1, server.getRequestCount());
    }

    @Test
    public void recognizesRetryableProviderErrors() {
        server.enqueue(new MockResponse().setResponseCode(429));

        EnrollmentClient.Rejected error = assertThrows(EnrollmentClient.Rejected.class, this::enroll);
        assertEquals(429, error.status());
        assertTrue(error.isRetryable());
    }

    @Test
    public void requiresAnAcknowledgedInstallationId() {
        server.enqueue(new MockResponse().setBody("{\"success\":true,\"data\":{}}"));

        EnrollmentClient.Rejected error = assertThrows(EnrollmentClient.Rejected.class, this::enroll);
        assertEquals(200, error.status());
        assertFalse(error.isRetryable());
    }

    @Test
    public void allowsLocalHttpOnlyForDebuggableApps() {
        assertEquals(URI.create("https://api.example.com" + PATH),
                EnrollmentClient.endpoint("https://api.example.com", APP_ID, false));
        assertEquals(URI.create(baseUrl() + PATH), EnrollmentClient.endpoint(baseUrl(), APP_ID, true));
        assertThrows(IllegalArgumentException.class, () -> EnrollmentClient.endpoint(baseUrl(), APP_ID, false));
        assertThrows(IllegalArgumentException.class, () -> EnrollmentClient.endpoint("http://example.org", APP_ID, true));
        assertThrows(IllegalArgumentException.class,
                () -> EnrollmentClient.endpoint("https://api.example.com/v1", APP_ID, false));
        assertThrows(IllegalArgumentException.class,
                () -> EnrollmentClient.endpoint("https://api.example.com", "../other-app", false));
    }

    private String enroll() throws Exception {
        return EnrollmentClient.enroll(EnrollmentClient.endpoint(baseUrl(), APP_ID, true), ENROLLMENT_KEY,
                INSTALLATION_KEY, FCM_TOKEN, "Pixel test device", "Android 16", true);
    }

    private String baseUrl() {
        return "http://127.0.0.1:" + server.getPort();
    }
}
