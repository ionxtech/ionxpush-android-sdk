package com.ionxtech.push;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.os.Build;
import android.os.Bundle;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.work.*;
import com.google.firebase.messaging.RemoteMessage;
import java.util.Map;
import java.util.UUID;

/** Delegate each Firebase message to this renderer once from a single service. */
public final class PushRenderer {
    static final String CHANNEL = IonXMessagingService.NOTIFICATION_CHANNEL_ID;
    private PushRenderer() {}

    /** Render a local preview. A preview never carries a server receipt or reports an event. */
    public static void preview(Context context, Map<String,String> values) {
        Map<String,String> data=new java.util.HashMap<>(values);
        data.remove("ionxReceiptId");
        post(context,"preview-"+UUID.randomUUID(),data,data.get("title"),data.get("body"));
    }

    public static void receive(Context c, RemoteMessage message) {
        Map<String,String> data = message.getData();
        Receipts.record(c,data.get("ionxReceiptId"),"received",null,null);
        String title = data.get("title"), body = data.get("body");
        RemoteMessage.Notification notification = message.getNotification();
        if (notification != null) {
            if (title == null) title = notification.getTitle();
            if (body == null) body = notification.getBody();
        } else if (title == null || body == null) return;
        String tag = message.getMessageId();
        post(c, tag == null ? UUID.randomUUID().toString() : tag, data, title, body);
    }

    public static boolean enabled(Context c) {
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) return false;
        if (!NotificationManagerCompat.from(c).areNotificationsEnabled()) return false;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager manager = c.getSystemService(NotificationManager.class);
            NotificationChannel channel = manager.getNotificationChannel(CHANNEL);
            if (channel == null || channel.getImportance() == NotificationManager.IMPORTANCE_NONE) return false;
            if (Build.VERSION.SDK_INT >= 28 && channel.getGroup() != null) {
                NotificationChannelGroup group = manager.getNotificationChannelGroup(channel.getGroup());
                if (group != null && group.isBlocked()) return false;
            }
        }
        return true;
    }

    static Bundle metadata(Context c) {
        try {
            Bundle meta = c.getPackageManager().getApplicationInfo(c.getPackageName(), PackageManager.GET_META_DATA).metaData;
            if (meta != null) return meta;
        } catch (PackageManager.NameNotFoundException ignored) {}
        return Bundle.EMPTY;
    }

    static void post(Context c, String tag, Map<String,String> data, String title, String body) {
        IonXMessagingService.createNotificationChannel(c);
        if (!enabled(c)) return;
        int icon = metadata(c).getInt("com.google.firebase.messaging.default_notification_icon", android.R.drawable.stat_notify_more);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(c, CHANNEL)
                .setSmallIcon(icon).setContentTitle(title).setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body)).setOnlyAlertOnce(true).setAutoCancel(true);
        try { builder.setNumber(Math.max(0, Integer.parseInt(data.get("badgeCount")))); }
        catch (NumberFormatException ignored) {}
        if ("default".equals(data.get("sound")) && Build.VERSION.SDK_INT < 26) builder.setDefaults(Notification.DEFAULT_SOUND);
        PushActions.attach(c, builder, tag, data);
        String generation = UUID.randomUUID().toString();
        builder.getExtras().putString("ionx.generation", generation);
        try { c.getSystemService(NotificationManager.class).notify(tag, 0, builder.build()); }
        catch (SecurityException denied) { return; }
        Receipts.record(c,data.get("ionxReceiptId"),"displayed",null,null);
        String url = data.get("imageUrl");
        if (PictureWorker.validUrl(url)) {
            WorkManager.getInstance(c).enqueue(new OneTimeWorkRequest.Builder(PictureWorker.class)
                    .setInputData(new Data.Builder().putString("url", url).putString("tag", tag)
                            .putString("generation", generation).build()).build());
        }
    }
}
