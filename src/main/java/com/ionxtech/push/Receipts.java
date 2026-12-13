package com.ionxtech.push;

import android.content.Context;
import androidx.work.*;
import java.io.IOException;

final class Receipts {
    static EnrollmentConfig config(Context c) {
        try { return EnrollmentConfig.read(c); }
        catch(IOException | IllegalArgumentException unreadable) { return null; }
    }
    static void record(Context c, String receipt, String kind, String action, String expectedScope) {
        if (receipt == null || receipt.isEmpty() || receipt.length()>128) return;
        EnrollmentConfig config=config(c);
        if(config==null) return;
        String scope=ReceiptStore.scope(config);
        if(expectedScope!=null && !expectedScope.equals(scope)) return;
        ReceiptStore store=ReceiptStore.get(c);
        long seq=store.add(scope,receipt,kind,action);
        if (!store.paused(scope,config.enrollmentKey)) schedule(c,seq);
    }
    static void schedule(Context c) {
        schedule(c,-1);
    }
    static void resume(Context c) {
        EnrollmentConfig cfg=config(c);
        if(cfg==null) return;
        ReceiptStore store=ReceiptStore.get(c);
        String scope=ReceiptStore.scope(cfg);
        if(store.depth(scope)>0 && !store.paused(scope,cfg.enrollmentKey)) schedule(c);
    }
    private static void schedule(Context c,long fresh) {
        android.net.ConnectivityManager cm=c.getSystemService(android.net.ConnectivityManager.class);
        if(cm.getActiveNetwork()==null) fresh=-1;
        OneTimeWorkRequest work=new OneTimeWorkRequest.Builder(ReceiptWorker.class)
                .setInputData(new Data.Builder().putLong("fresh",fresh).putLong("until",System.currentTimeMillis()+30000).build())
                .setConstraints(new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build();
        WorkManager.getInstance(c).enqueueUniqueWork("ionxpush-receipts",ExistingWorkPolicy.APPEND_OR_REPLACE,work);
    }
}
