package com.ionxtech.push;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.util.AtomicFile;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URI;
import java.util.UUID;

final class EnrollmentConfig {
    final URI endpoint;
    final String enrollmentKey;
    final String installationKey;

    private EnrollmentConfig(URI endpoint, String enrollmentKey, String installationKey) {
        this.endpoint = endpoint;
        this.enrollmentKey = enrollmentKey;
        this.installationKey = installationKey;
    }

    static synchronized void save(Context context, String apiBaseUrl, String appId, String enrollmentKey)
            throws IOException {
        boolean debuggable = isDebuggable(context);
        URI endpoint = EnrollmentClient.endpoint(apiBaseUrl, appId, debuggable);
        if (enrollmentKey == null || !enrollmentKey.matches("ix_enroll_[a-f0-9]{64}")) {
            throw new IllegalArgumentException("Use the enrollment key issued for this ionXpush app.");
        }

        EnrollmentConfig existing = read(context);
        boolean sameTarget = existing != null && endpoint.equals(existing.endpoint);
        if (sameTarget && enrollmentKey.equals(existing.enrollmentKey)) {
            return;
        }
        String installationKey = sameTarget ? existing.installationKey : UUID.randomUUID().toString();

        AtomicFile file = file(context);
        FileOutputStream stream = file.startWrite();
        try {
            DataOutputStream output = new DataOutputStream(stream);
            output.writeUTF(apiBaseUrl);
            output.writeUTF(appId);
            output.writeUTF(enrollmentKey);
            output.writeUTF(installationKey);
            output.flush();
            file.finishWrite(stream);
        } catch (IOException error) {
            file.failWrite(stream);
            throw error;
        }
    }

    static synchronized EnrollmentConfig read(Context context) throws IOException {
        try (DataInputStream input = new DataInputStream(file(context).openRead())) {
            URI endpoint = EnrollmentClient.endpoint(input.readUTF(), input.readUTF(), isDebuggable(context));
            return new EnrollmentConfig(endpoint, input.readUTF(), input.readUTF());
        } catch (FileNotFoundException error) {
            return null;
        }
    }

    private static AtomicFile file(Context context) {
        return new AtomicFile(new File(context.getNoBackupFilesDir(), "ionxpush-enrollment"));
    }

    private static boolean isDebuggable(Context context) {
        return (context.getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
    }
}
