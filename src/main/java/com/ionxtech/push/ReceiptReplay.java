package com.ionxtech.push;

import com.google.gson.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.*;
import java.util.*;

final class ReceiptReplay {
    static final int MAX_BYTES = 16 * 1024;
    interface Sender { ReceiptClient.Reply send(String path,byte[] bytes) throws IOException; }
    interface Acknowledge { void remove(ReceiptStore.Event event); }
    static final class Outcome {
        boolean retry, unauthorized;
        long after;
    }

    static byte[] encode(String installation,List<ReceiptStore.Event> events,boolean single) {
        JsonObject body;
        if(single) body=ReceiptClient.payload(events.get(0));
        else {
            body=new JsonObject();
            JsonArray array=new JsonArray();
            for(ReceiptStore.Event e:events) array.add(ReceiptClient.payload(e));
            body.add("events",array);
        }
        body.addProperty("installationKey",installation);
        return body.toString().getBytes(StandardCharsets.UTF_8);
    }

    static long retryAt(String value,long now) {
        if(value==null) return 0;
        try {
            long seconds=Long.parseLong(value.trim());
            if(seconds<=0) return 0;
            return seconds>(Long.MAX_VALUE-now)/1000 ? Long.MAX_VALUE : now+seconds*1000;
        } catch(NumberFormatException date) {
            SimpleDateFormat format=new SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz",Locale.US);
            format.setLenient(false);
            try {return Math.max(0,format.parse(value).getTime());}
            catch(ParseException invalid) {return 0;}
        }
    }

    private static boolean bool(JsonObject obj,String key,boolean expected) {
        JsonElement e=obj.get(key);
        return e!=null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isBoolean() && e.getAsBoolean()==expected;
    }

    static Outcome deliver(String installation,List<ReceiptStore.Event> events,boolean single,Sender sender,Acknowledge ack) throws IOException {
        Outcome result=new Outcome();
        byte[] bytes=encode(installation,events,single);
        ReceiptClient.Reply reply=bytes.length>MAX_BYTES ? new ReceiptClient.Reply(413,null,null)
                : sender.send(single ? "receipts" : "receipts/batch",bytes);
        if(reply.status==400 || reply.status==413) {
            if(events.size()==1) { ack.remove(events.get(0)); return result; }
            int mid=events.size()/2;
            Outcome first=deliver(installation,events.subList(0,mid),false,sender,ack);
            if(first.retry || first.unauthorized) return first;
            return deliver(installation,events.subList(mid,events.size()),false,sender,ack);
        }
        if(reply.status==401) { result.unauthorized=true; return result; }
        if(single && reply.status==404) { ack.remove(events.get(0)); return result; }
        JsonObject root=reply.json;
        if(reply.status!=200 || root==null || !bool(root,"success",true) || !root.has("data") || !root.get("data").isJsonObject()) {
            result.retry=true;
            result.after=retryAt(reply.retryAfter,System.currentTimeMillis());
            return result;
        }
        JsonObject data=root.getAsJsonObject("data");
        if(single) {
            if(bool(data,"recorded",true)) ack.remove(events.get(0));
            else result.retry=true;
            return result;
        }
        JsonElement items=data.get("results");
        if(items==null || !items.isJsonArray() || items.getAsJsonArray().size()>events.size()) {result.retry=true;return result;}
        JsonArray rows=items.getAsJsonArray();
        for(int i=0;i<events.size();i++) {
            if(i<rows.size() && rows.get(i).isJsonObject()) {
                JsonObject row=rows.get(i).getAsJsonObject();
                if(bool(row,"recorded",true) || (bool(row,"recorded",false) && "NOT_FOUND".equals(PushActions.field(row,"code")))) {
                    ack.remove(events.get(i));
                    continue;
                }
            }
            result.retry=true;
        }
        return result;
    }
}
