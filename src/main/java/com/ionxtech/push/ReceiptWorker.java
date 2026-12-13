package com.ionxtech.push;

import android.content.Context;
import androidx.annotation.*;
import androidx.work.*;
import java.io.IOException;
import java.util.List;

@Keep public final class ReceiptWorker extends Worker {
    public ReceiptWorker(@NonNull Context c,@NonNull WorkerParameters p) {super(c,p);}
    @NonNull @Override public Result doWork() {
        Context c=getApplicationContext();
        ReceiptStore store=ReceiptStore.get(c);
        for(int batch=0; batch<10 && !isStopped(); batch++) {
            EnrollmentConfig cfg=Receipts.config(c);
            if(cfg==null) return Result.success();
            String scope=ReceiptStore.scope(cfg);
            List<ReceiptStore.Event> events=store.oldest(scope,10);
            if(events.isEmpty() || store.paused(scope,cfg.enrollmentKey)) return Result.success();
            if(store.retryAfter(scope)>System.currentTimeMillis()) return Result.retry();
            boolean fresh=events.size()==1 && events.get(0).seq==getInputData().getLong("fresh",-1)
                    && getRunAttemptCount()==0 && System.currentTimeMillis()<getInputData().getLong("until",0);
            try {
                ReceiptReplay.Outcome result=ReceiptReplay.deliver(cfg.installationKey,events,fresh,
                        (path,bytes)->ReceiptClient.send(cfg.endpoint.resolve(path),cfg.enrollmentKey,bytes),
                        event->store.remove(scope,event));
                if(result.unauthorized) { store.pause(scope,cfg.enrollmentKey); return Result.success(); }
                if(result.retry) {
                    store.defer(scope,result.after);
                    return Result.retry();
                }
            } catch(IOException unavailable) { return Result.retry(); }
        }
        return Result.retry();
    }
}
