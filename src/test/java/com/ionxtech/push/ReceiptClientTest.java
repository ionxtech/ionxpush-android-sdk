package com.ionxtech.push;

import org.junit.Test;
import static org.junit.Assert.*;
import okhttp3.mockwebserver.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
public class ReceiptClientTest {
    @Test public void sendsReceiptToEnrollmentScopedEndpoint() throws Exception {
        try(MockWebServer s=new MockWebServer()) {
            s.enqueue(new MockResponse().setBody("{\"success\":true,\"data\":{\"recorded\":true}}"));
            URI uri=s.url("/v1/sdk/apps/demo/installations").uri().resolve("receipts");
            ReceiptClient.Reply reply=ReceiptClient.send(uri,"demo",ReceiptClient.payload(new ReceiptStore.Event(1,"receipt","received",null)).toString().getBytes(StandardCharsets.UTF_8));
            assertEquals(200,reply.status);
            RecordedRequest r=s.takeRequest();
            assertEquals("POST",r.getMethod());
            assertEquals("/v1/sdk/apps/demo/receipts",r.getPath());
            assertEquals("Bearer demo",r.getHeader("Authorization"));
            assertFalse(r.getBody().readUtf8().contains("actionId"));
        }
    }
}
