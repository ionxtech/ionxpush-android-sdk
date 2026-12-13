package com.ionxtech.push;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;
import androidx.annotation.NonNull;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

/** Register this service in the host app manifest or extend it in the app's Firebase service. */
public class IonXMessagingService extends FirebaseMessagingService {
    public static final String NOTIFICATION_CHANNEL_ID = "ionxpush_default";

    @Override
    public void onNewToken(@NonNull String token) {
        IonXPush.refreshEnrollment(this);
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        PushRenderer.receive(this, message);
    }

    public static void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(new NotificationChannel(
                        NOTIFICATION_CHANNEL_ID, "Push notifications", NotificationManager.IMPORTANCE_DEFAULT));
            }
        }
    }
}
