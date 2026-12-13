package com.ionxtech.push;

import android.content.Context;
import android.os.Build;
import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.work.Data;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.messaging.FirebaseMessaging;
import java.io.IOException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** WorkManager creates this worker when an enrollment request becomes eligible to run. */
@Keep
public final class EnrollmentWorker extends Worker {
    public EnrollmentWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        EnrollmentConfig config;
        try {
            config = EnrollmentConfig.read(getApplicationContext());
        } catch (IOException | IllegalArgumentException error) {
            return finishedWithError("ENROLLMENT_CONFIGURATION_UNREADABLE");
        }
        if (config == null) {
            return finishedWithError("ENROLLMENT_NOT_CONFIGURED");
        }

        try {
            String token = Tasks.await(FirebaseMessaging.getInstance().getToken(), 20, TimeUnit.SECONDS);
            if (token == null || token.isEmpty()) {
                return retryOrFinish("FCM_TOKEN_UNAVAILABLE");
            }
            String subscriberId = EnrollmentClient.enroll(config.endpoint, config.enrollmentKey,
                    config.installationKey, token, Build.MODEL, "Android " + Build.VERSION.RELEASE,
                    PushRenderer.metadata(getApplicationContext()).getBoolean("com.ionxtech.push.sdkRenderer", false));
            return Result.success(new Data.Builder().putString("subscriberId", subscriberId).build());
        } catch (EnrollmentClient.Rejected error) {
            String reason = "ENROLLMENT_HTTP_" + error.status();
            return error.isRetryable() ? retryOrFinish(reason) : finishedWithError(reason);
        } catch (IllegalStateException error) {
            return finishedWithError("FIREBASE_NOT_CONFIGURED");
        } catch (IOException | ExecutionException | TimeoutException error) {
            return retryOrFinish("ENROLLMENT_UNAVAILABLE");
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            return Result.retry();
        }
    }

    private Result retryOrFinish(String reason) {
        return getRunAttemptCount() < 4 ? Result.retry() : finishedWithError(reason);
    }

    private static Result finishedWithError(String reason) {
        // A terminal error should not cancel newer token updates queued behind this attempt.
        return Result.success(new Data.Builder().putString("enrollmentError", reason).build());
    }
}
