package com.ionxtech.push;

import android.content.Context;
import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import java.io.IOException;
import java.util.concurrent.TimeUnit;

public final class IonXPush {
    /** Name of the WorkManager chain that handles device enrollment. */
    public static final String ENROLLMENT_WORK_NAME = "ionxpush-device-enrollment";

    private IonXPush() {}

    public static int pendingEvents(Context c) {
        EnrollmentConfig cfg=Receipts.config(c);
        return cfg==null ? 0 : ReceiptStore.get(c).depth(ReceiptStore.scope(cfg));
    }
    public static String lastEvent(Context c) {
        EnrollmentConfig cfg=Receipts.config(c);
        return cfg==null ? null : ReceiptStore.get(c).last(ReceiptStore.scope(cfg));
    }

    /** Consume a tap in onCreate or onNewIntent. Returns an approved route, open_app or null. */
    public static String consumeOpen(Context context, android.content.Intent intent) {
        return NotificationOpen.consume(context,intent);
    }

    /**
     * Configures this app and schedules enrollment. Call from the application process after
     * enabling push in the host app. Supply the mobile enrollment key from the Control Center.
     */
    public static void init(Context context, String apiBaseUrl, String appId, String enrollmentKey) {
        Context application = context.getApplicationContext();
        try {
            EnrollmentConfig.save(application, apiBaseUrl, appId, enrollmentKey);
        } catch (IOException error) {
            throw new IllegalStateException("Could not save ionXpush enrollment configuration.", error);
        }

        IonXMessagingService.createNotificationChannel(application);
        refreshEnrollment(application);
        Receipts.resume(application);
    }

    /** Call after Firebase rotates the token if the host uses its own FirebaseMessagingService. */
    public static void refreshEnrollment(Context context) {
        OneTimeWorkRequest work = new OneTimeWorkRequest.Builder(EnrollmentWorker.class)
                .setConstraints(new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build();

        // Serialize attempts so a token refresh is processed after a send that has already started.
        WorkManager.getInstance(context.getApplicationContext())
                .enqueueUniqueWork(ENROLLMENT_WORK_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, work);
    }
}
