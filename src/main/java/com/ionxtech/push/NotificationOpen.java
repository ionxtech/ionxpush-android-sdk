package com.ionxtech.push;

import android.app.NotificationManager;
import android.content.*;
import java.util.List;

final class NotificationOpen {
    static String route(String raw,List<String> routes) {
        String result=PushActions.destination(raw,routes);
        return result==null || "dismiss".equals(result) ? "open_app" : result;
    }

    static String consume(Context c,Intent intent) {
        if(intent==null || (intent.getFlags() & Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)!=0) return null;
        boolean sdk=PushActions.proof(c).equals(intent.getParcelableExtra(PushActions.PROOF));
        String receipt=intent.getStringExtra(sdk ? PushActions.RECEIPT : "ionxReceiptId");
        if(!sdk && (receipt==null || !Intent.ACTION_MAIN.equals(intent.getAction())
                || !intent.hasCategory(Intent.CATEGORY_LAUNCHER))) return null;
        String tag=sdk ? intent.getStringExtra(PushActions.TAG) : receipt;
        if(tag==null) return null;
        String action=sdk ? intent.getStringExtra(PushActions.ACTION_ID) : null;
        String raw=intent.getStringExtra(sdk ? PushActions.DEST : "deepLink");
        String scope=intent.getStringExtra(PushActions.PARTITION);
        intent.removeExtra(PushActions.PROOF);
        intent.removeExtra("ionxReceiptId");
        if(sdk) c.getSystemService(NotificationManager.class).cancel(tag,0);
        EnrollmentConfig cfg=Receipts.config(c);
        String current=cfg==null ? "" : ReceiptStore.scope(cfg);
        if(!sdk) scope=current;
        if(scope==null) scope="";
        boolean report=receipt!=null && !receipt.isEmpty() && receipt.length()<=128 && cfg!=null && current.equals(scope);
        ReceiptStore store=ReceiptStore.get(c);
        if(!store.firstOpen(scope,receipt==null ? tag : receipt,report ? receipt : null,action)) return null;
        if(report) Receipts.schedule(c);
        return route(raw,PushActions.routes(c));
    }
}
