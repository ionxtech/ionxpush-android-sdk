package com.ionxtech.push;
import java.util.*;
import com.google.gson.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class ReceiptReplayTest {
    final List<ReceiptStore.Event> events=Arrays.asList(new ReceiptStore.Event(1,"a","received",null),
            new ReceiptStore.Event(2,"b","opened","scan"),new ReceiptStore.Event(3,"c","displayed",null));
    static ReceiptClient.Reply reply(String rows) {
        return new ReceiptClient.Reply(200,JsonParser.parseString("{\"success\":true,\"data\":{\"results\":"+rows+"}}").getAsJsonObject(),null);
    }
    @Test public void matchesByIndexAndKeepsIncompleteEntries() throws Exception {
        List<Long> ack=new ArrayList<>();
        ReceiptReplay.Outcome out=ReceiptReplay.deliver("install",events,false,(path,body)->{
            assertEquals("receipts/batch",path);
            return reply("[{\"recorded\":true},{\"recorded\":false,\"code\":\"NOT_FOUND\"}]");
        },e->ack.add(e.seq));
        assertEquals(Arrays.asList(1L,2L),ack);assertTrue(out.retry);
    }
    @Test public void splitsAndIsolatesMalformedEvents() throws Exception {
        List<Long> ack=new ArrayList<>();
        ReceiptReplay.Outcome out=ReceiptReplay.deliver("install",events,false,(p,b)->{
            JsonArray a=JsonParser.parseString(new String(b,"UTF-8")).getAsJsonObject().getAsJsonArray("events");
            if(a.size()>1) return new ReceiptClient.Reply(413,null,null);
            if(a.get(0).getAsJsonObject().get("receiptId").getAsString().equals("b")) return new ReceiptClient.Reply(400,null,null);
            return reply("[{\"recorded\":true}]");
        },e->ack.add(e.seq));
        assertEquals(Arrays.asList(1L,2L,3L),ack);assertFalse(out.retry);
    }
    @Test public void pausesOrDefersWithoutDeleting() throws Exception {
        assertTrue(ReceiptReplay.deliver("i",events,false,(p,b)->new ReceiptClient.Reply(401,null,null),e->fail()).unauthorized);
        long start=System.currentTimeMillis();
        assertTrue(ReceiptReplay.deliver("i",events,false,(p,b)->new ReceiptClient.Reply(429,null,"120"),e->fail()).after>=start+120000);
        assertEquals(1445412480000L,ReceiptReplay.retryAt("Wed, 21 Oct 2015 07:28:00 GMT",0));
    }
}
