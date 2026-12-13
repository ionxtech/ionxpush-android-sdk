package com.ionxtech.push;

import android.app.*;
import android.content.*;
import android.service.notification.StatusBarNotification;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.*;
import static org.junit.Assert.*;
import java.io.*;
import java.util.*;
import com.google.gson.*;
import okhttp3.mockwebserver.*;

/** On-device fixtures. The HTTP test binds a loopback mock and never uses a registered app. */
public class DeviceFixtureTest {
    private final Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
    private final NotificationManager manager=c.getSystemService(NotificationManager.class);
    private void shell(String command) throws Exception {
        try(android.os.ParcelFileDescriptor fd=InstrumentationRegistry.getInstrumentation().getUiAutomation().executeShellCommand(command);
            InputStream in=new android.os.ParcelFileDescriptor.AutoCloseInputStream(fd)) {
            byte[] buffer=new byte[256];
            while(in.read(buffer)!=-1) { /* Wait for the command to finish. */ }
        }
    }
    @Rule public org.junit.rules.TestName testName = new org.junit.rules.TestName();
    @Before public void allowTestNotifications() throws Exception {
        if ("blockedPermissionSuppressesFixtureDisplay".equals(testName.getMethodName())) return;
        if(android.os.Build.VERSION.SDK_INT>=33) shell("pm grant "+c.getPackageName()+" android.permission.POST_NOTIFICATIONS");
    }
    @Test public void blockedPermissionSuppressesFixtureDisplay() throws Exception {
        org.junit.Assume.assumeTrue(android.os.Build.VERSION.SDK_INT>=33);
        String title="Disabled "+UUID.randomUUID();
        boolean denied=c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                android.content.pm.PackageManager.PERMISSION_DENIED;
        if("true".equals(InstrumentationRegistry.getArguments().getString("requireDenied"))) assertTrue(denied);
        else org.junit.Assume.assumeTrue(denied);
        assertFalse(PushRenderer.enabled(c));
        PushRenderer.preview(c,Collections.singletonMap("title",title));
        for(StatusBarNotification n:manager.getActiveNotifications())
            assertNotEquals(title,n.getNotification().extras.getCharSequence(Notification.EXTRA_TITLE));
    }
    private StatusBarNotification find(String title) throws Exception {
        for(int i=0;i<30;i++) {
            for(StatusBarNotification n:manager.getActiveNotifications())
                if(title.contentEquals(n.getNotification().extras.getCharSequence(Notification.EXTRA_TITLE,""))) return n;
            Thread.sleep(100);
        }
        throw new AssertionError("Missing fixture notification");
    }
    @Test public void distinctIntentsAndDismissOnlyOneNotification() throws Exception {
        String prefix="AndroidTest "+UUID.randomUUID();
        Map<String,String> data=new HashMap<>();
        data.put("title",prefix);data.put("body","Fixture only");
        data.put("ionxReceiptId",UUID.randomUUID().toString());
        data.put("actionButtons","[{\"id\":\"inbox\",\"label\":\"Inbox\",\"action\":\"sample://inbox\"},{\"id\":\"history\",\"label\":\"History\",\"action\":\"sample://history\"},{\"id\":\"dismiss\",\"label\":\"Dismiss\",\"action\":\"dismiss\"}]");
        int depth=IonXPush.pendingEvents(c);
        PushRenderer.preview(c,data);
        StatusBarNotification one=find(prefix);
        data.put("title",prefix+" second");PushRenderer.preview(c,data);
        StatusBarNotification two=find(prefix+" second");
        try {
            Notification n=one.getNotification();
            assertEquals(3,n.actions.length);
            assertEquals(c.getResources().getIdentifier("ic_push","drawable",c.getPackageName()),n.getSmallIcon().getResId());
            assertNotEquals(n.contentIntent,two.getNotification().contentIntent);
            assertNotEquals(n.actions[0].actionIntent,n.actions[1].actionIntent);
            n.actions[2].actionIntent.send();
            for(int i=0;i<30 && present(one.getTag());i++) Thread.sleep(100);
            assertFalse(present(one.getTag()));assertTrue(present(two.getTag()));
            assertEquals(depth,IonXPush.pendingEvents(c));
        } finally {manager.cancel(one.getTag(),0);manager.cancel(two.getTag(),0);}
    }
    private boolean present(String tag) {
        for(StatusBarNotification n:manager.getActiveNotifications()) if(tag.equals(n.getTag())) return true;
        return false;
    }
    @Test public void refreshPreservesInstallIdentityAndServerSubscriberInMockContract() throws Exception {
        File temp=new File(c.getCacheDir(),UUID.randomUUID().toString());
        assertTrue(temp.mkdir());
        Context isolated=new ContextWrapper(c){@Override public File getNoBackupFilesDir(){return temp;}};
        try(MockWebServer server=new MockWebServer()) {
            server.start(java.net.InetAddress.getByName("127.0.0.1"),0);
            String origin="http://127.0.0.1:"+server.getPort();
            String key="ix_enroll_"+new String(new char[64]).replace('\0','a');
            String installation=null;
            for(String token:Arrays.asList("first","rotated")) {
                EnrollmentConfig.save(isolated,origin,"test",key);
                EnrollmentConfig cfg=EnrollmentConfig.read(isolated);
                if(installation==null) installation=cfg.installationKey;
                assertEquals(installation,cfg.installationKey);
                assertEquals(4,UUID.fromString(installation).version());
                server.enqueue(new MockResponse().setBody("{\"success\":true,\"data\":{\"subscriberId\":\"fixture-sub\"}}"));
                assertEquals("fixture-sub",EnrollmentClient.enroll(cfg.endpoint,key,cfg.installationKey,token,null,null,true));
                JsonObject body=JsonParser.parseString(server.takeRequest().getBody().readUtf8()).getAsJsonObject();
                assertEquals(token,body.get("fcmToken").getAsString());
                assertEquals(installation,body.get("installationKey").getAsString());
                assertEquals("sdk",body.get("notificationRenderer").getAsString());
            }
        }
    }
    @Test public void queuedEventsPartitionAndOpenOnce() {
        ReceiptStore store=ReceiptStore.get(c);
        String scope="instrumentation/"+UUID.randomUUID();
        store.add(scope,"a","received",null);store.add(scope,"a","displayed",null);
        assertTrue(store.firstOpen(scope,"a","a","history"));
        assertFalse(store.firstOpen(scope,"a","a","inbox"));
        assertEquals(0,store.depth(scope+"/other"));
        List<ReceiptStore.Event> entries=store.oldest(scope,10);
        assertEquals(3,entries.size());
        assertEquals("received",entries.get(0).kind);assertEquals("history",entries.get(2).action);
        store.pause(scope,"old");assertTrue(store.paused(scope,"old"));assertFalse(store.paused(scope,"new"));
        try {
            ReceiptReplay.deliver("fixture",entries,false,(path,bytes)->{throw new IOException("offline fixture");},e->store.remove(scope,e));
            fail("Offline replay must retain the events");
        } catch(IOException expected) {assertEquals(3,store.depth(scope));}
        try {
            ReceiptReplay.deliver("fixture",store.oldest(scope,10),false,(path,bytes)->{
                assertEquals("receipts/batch",path);
                return new ReceiptClient.Reply(200,JsonParser.parseString("{\"success\":true,\"data\":{\"results\":[{\"recorded\":true},{\"recorded\":true},{\"recorded\":true}]}}").getAsJsonObject(),null);
            },e->store.remove(scope,e));
        } catch(IOException unexpected) {throw new AssertionError(unexpected);}
        assertEquals(0,store.depth(scope));
    }
}
