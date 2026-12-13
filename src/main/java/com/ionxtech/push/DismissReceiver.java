package com.ionxtech.push;
import android.app.NotificationManager;
import android.content.*;
public final class DismissReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent intent) {
        String tag = intent.getStringExtra(PushActions.TAG);
        if (tag != null) c.getSystemService(NotificationManager.class).cancel(tag,0);
    }
}
