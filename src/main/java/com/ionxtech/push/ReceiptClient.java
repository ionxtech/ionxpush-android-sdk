package com.ionxtech.push;

import com.google.gson.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

final class ReceiptClient {
    static JsonObject payload(ReceiptStore.Event event) {
        JsonObject json = new JsonObject();
        json.addProperty("receiptId",event.receipt);
        json.addProperty("event",event.kind);
        if ("opened".equals(event.kind) && event.action != null) json.addProperty("actionId",event.action);
        return json;
    }

    static final class Reply {
        final int status;
        final JsonObject json;
        final String retryAfter;
        Reply(int status, JsonObject json, String retryAfter) {this.status=status;this.json=json;this.retryAfter=retryAfter;}
    }
    static Reply send(URI url,String key,byte[] bytes) throws IOException {
        HttpURLConnection c=(HttpURLConnection)url.toURL().openConnection();
        try {
            c.setRequestMethod("POST");
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(10000);
            c.setReadTimeout(10000);
            c.setDoOutput(true);
            c.setFixedLengthStreamingMode(bytes.length);
            c.setRequestProperty("Content-Type","application/json");
            c.setRequestProperty("Authorization","Bearer "+key);
            try(OutputStream out=c.getOutputStream()) {out.write(bytes);}
            int status=c.getResponseCode();
            JsonObject json=null;
            if(status==200) {
                try(InputStream in=c.getInputStream(); ByteArrayOutputStream out=new ByteArrayOutputStream()) {
                    byte[] block=new byte[2048];
                    int n;
                    while((n=in.read(block))!=-1) {
                        if(out.size()+n>32768) throw new IOException("Invalid receipt response");
                        out.write(block,0,n);
                    }
                    JsonElement result=JsonParser.parseString(new String(out.toByteArray(),StandardCharsets.UTF_8));
                    if(result.isJsonObject()) json=result.getAsJsonObject();
                } catch (JsonParseException invalid) { throw new IOException("Invalid receipt response"); }
            }
            return new Reply(status,json,c.getHeaderField("Retry-After"));
        } finally {c.disconnect();}
    }
}
