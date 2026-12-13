package com.ionxtech.push;

import android.app.*;
import android.content.Context;
import android.graphics.*;
import android.service.notification.StatusBarNotification;
import androidx.annotation.*;
import androidx.core.app.NotificationCompat;
import androidx.work.*;
import java.io.*;
import java.net.*;

@Keep
public final class PictureWorker extends Worker {
    static final int LIMIT = 1024 * 1024;
    public PictureWorker(@NonNull Context c, @NonNull WorkerParameters params) { super(c, params); }

    static boolean validUrl(String value) {
        if (value == null || value.length() > 2048) return false;
        try {
            URI uri = URI.create(value);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null && uri.getUserInfo() == null;
        } catch (IllegalArgumentException invalid) { return false; }
    }

    static byte[] readImage(InputStream input) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        long start = System.nanoTime();
        int count;
        while ((count = input.read(buffer)) != -1) {
            if (bytes.size() + count > LIMIT || System.nanoTime() - start > 8_000_000_000L)
                throw new IOException("Image exceeds download limits");
            bytes.write(buffer, 0, count);
        }
        return bytes.toByteArray();
    }

    private static Bitmap download(String url) throws IOException {
        if (!validUrl(url)) return null;
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        try {
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(3500);
            conn.setReadTimeout(3500);
            if (conn.getResponseCode() != 200 || conn.getContentLength() > LIMIT) return null;
            byte[] bytes;
            try (InputStream in = conn.getInputStream()) { bytes = readImage(in); }
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);
            if (options.outWidth <= 0 || options.outHeight <= 0 || (long)options.outWidth * options.outHeight > 16_000_000) return null;
            options.inSampleSize = 1;
            while (Math.max(options.outWidth, options.outHeight) / options.inSampleSize > 1024) options.inSampleSize *= 2;
            options.inJustDecodeBounds = false;
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);
        } finally { conn.disconnect(); }
    }

    private Notification active(NotificationManager manager, String tag, String generation) {
        for (StatusBarNotification entry : manager.getActiveNotifications()) {
            if (entry.getId() == 0 && tag.equals(entry.getTag()) &&
                    generation.equals(entry.getNotification().extras.getString("ionx.generation"))) return entry.getNotification();
        }
        return null;
    }

    @NonNull @Override public Result doWork() {
        Context c = getApplicationContext();
        NotificationManager manager = c.getSystemService(NotificationManager.class);
        String tag = getInputData().getString("tag"), generation = getInputData().getString("generation");
        if (tag == null || generation == null || active(manager, tag, generation) == null) return Result.success();
        try {
            Bitmap image = download(getInputData().getString("url"));
            if (image == null || !PushRenderer.enabled(c)) return Result.success();
            Notification current = active(manager, tag, generation);
            if (current != null) {
                Notification update = new NotificationCompat.Builder(c, current)
                        .setStyle(new NotificationCompat.BigPictureStyle().bigPicture(image)).setOnlyAlertOnce(true).build();
                manager.notify(tag, 0, update);
            }
        } catch (IOException | SecurityException ignored) { /* Keep the text notification. */ }
        return Result.success();
    }
}
