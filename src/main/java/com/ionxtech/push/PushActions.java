package com.ionxtech.push;

import android.app.*;
import android.content.*;
import android.net.Uri;
import androidx.core.app.NotificationCompat;
import com.google.gson.*;
import java.net.URI;
import java.util.*;

final class PushActions {
    static final String DEST = "com.ionxtech.push.destination", TAG = "com.ionxtech.push.tag",
            ACTION_ID = "com.ionxtech.push.actionId", RECEIPT = "com.ionxtech.push.receipt",
            PROOF = "com.ionxtech.push.origin", PARTITION = "com.ionxtech.push.installation";

    static List<String> routes(Context c) {
        int res = PushRenderer.metadata(c).getInt("com.ionxtech.push.routes");
        return res == 0 ? Collections.emptyList() : Arrays.asList(c.getResources().getStringArray(res));
    }

    static String destination(String action, List<String> routes) {
        if (action == null || action.trim().isEmpty() || "open_app".equals(action)) return "open_app";
        if ("dismiss".equals(action)) return action;
        if (!routes.contains(action)) return null;
        try {
            URI uri = URI.create(action);
            if (uri.getHost() == null || uri.getUserInfo() != null || uri.getScheme() == null) return null;
            if (Arrays.asList("http","file","intent","content","javascript","data","android.resource").contains(uri.getScheme().toLowerCase(Locale.ROOT))) return null;
            return action;
        } catch (IllegalArgumentException invalid) { return null; }
    }

    static String field(JsonObject obj, String key) {
        JsonElement v = obj.get(key);
        return v != null && v.isJsonPrimitive() && v.getAsJsonPrimitive().isString() ? v.getAsString() : null;
    }

    static List<String[]> parse(String json, List<String> routes) {
        List<String[]> actions = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        if (json == null) return actions;
        try {
            for (JsonElement item : JsonParser.parseString(json).getAsJsonArray()) {
                if (!item.isJsonObject()) continue;
                JsonObject obj = item.getAsJsonObject();
                String id = field(obj,"id"), label = field(obj,"label"), raw = field(obj,"action");
                if (raw == null || id == null || id.trim().isEmpty() || label == null || label.trim().isEmpty()) continue;
                String dest = destination(raw, routes);
                if (dest != null && ids.add(id)) actions.add(new String[]{id, label, dest});
                if (actions.size() == 3) break;
            }
        } catch (JsonParseException | IllegalStateException invalid) { /* Plain text remains usable. */ }
        return actions;
    }

    static PendingIntent proof(Context c) {
        return PendingIntent.getBroadcast(c, 0, new Intent(c,DismissReceiver.class).setAction(PROOF), PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent intent(Context c, String tag, String id, String dest, String receipt) {
        Uri.Builder identity = new Uri.Builder().scheme("ionxpush-tap").authority(c.getPackageName())
                .appendPath(tag).appendPath(id == null ? "body" : "action");
        if (id != null) identity.appendPath(id);
        int flags = PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;
        if ("dismiss".equals(dest)) {
            Intent dismiss = new Intent(c,DismissReceiver.class).addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
                    .setData(identity.build()).putExtra(TAG,tag);
            return PendingIntent.getBroadcast(c,0,dismiss,flags);
        }
        Intent open = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        if (open == null) return null;
        open.setData(identity.build()).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        open.putExtra(DEST,dest).putExtra(TAG,tag).putExtra(ACTION_ID,id).putExtra(RECEIPT,receipt).putExtra(PROOF,proof(c));
        EnrollmentConfig cfg=Receipts.config(c);
        if(cfg!=null) open.putExtra(PARTITION,ReceiptStore.scope(cfg));
        return PendingIntent.getActivity(c,0,open,flags);
    }

    static void attach(Context c, NotificationCompat.Builder builder, String tag, Map<String,String> data) {
        List<String> routes = routes(c);
        String body = destination(data.get("deepLink"), routes);
        String receipt = data.get("ionxReceiptId");
        builder.setContentIntent(intent(c,tag,null,body == null || "dismiss".equals(body) ? "open_app" : body,receipt));
        for (String[] action : parse(data.get("actionButtons"), routes)) {
            PendingIntent pi = intent(c,tag,action[0],action[2],receipt);
            if (pi != null) builder.addAction(0,action[1],pi);
        }
    }
}
