package com.ionxtech.push;

import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import java.io.*;
import java.util.*;

final class ReceiptStore extends SQLiteOpenHelper {
    private static ReceiptStore instance;
    static synchronized ReceiptStore get(Context c) {
        if (instance == null) instance = new ReceiptStore(c.getApplicationContext());
        return instance;
    }
    private ReceiptStore(Context c) {
        super(c, new File(c.getNoBackupFilesDir(),"ionxpush-events.db").getPath(), null, 2);
    }
    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE event (seq INTEGER PRIMARY KEY, scope TEXT NOT NULL, receipt TEXT NOT NULL, kind TEXT NOT NULL, action TEXT, UNIQUE(scope,receipt,kind))");
        db.execSQL("CREATE INDEX pending ON event(scope,seq)");
        createTaps(db);
        db.execSQL("CREATE TABLE state (scope TEXT PRIMARY KEY, last TEXT, paused TEXT, afterMs INTEGER DEFAULT 0)");
    }
    @Override public void onUpgrade(SQLiteDatabase db,int oldVersion,int newVersion) {
        if(oldVersion<2) createTaps(db);
    }

    private static void createTaps(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE tap(scope TEXT, identity TEXT, UNIQUE(scope,identity))");
    }
    boolean firstOpen(String scope,String identity,String receipt,String action) {
        SQLiteDatabase db=getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues row=new ContentValues();
            row.put("scope",scope);
            row.put("identity",identity);
            boolean first=db.insertWithOnConflict("tap",null,row,SQLiteDatabase.CONFLICT_IGNORE)!=-1;
            if(first && receipt!=null) add(scope,receipt,"opened",action);
            db.execSQL("DELETE FROM tap WHERE rowid IN (SELECT rowid FROM tap ORDER BY rowid DESC LIMIT -1 OFFSET 1024)");
            db.setTransactionSuccessful();
            return first;
        } finally {db.endTransaction();}
    }

    static String scope(EnrollmentConfig config) { return config.endpoint.toString()+"|"+config.installationKey; }

    long add(String scope,String receipt,String kind,String action) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values=new ContentValues();
            values.put("scope",scope); values.put("receipt",receipt);
            values.put("kind",kind); values.put("action",action);
            long seq=db.insertWithOnConflict("event",null,values,SQLiteDatabase.CONFLICT_IGNORE);
            db.execSQL("DELETE FROM event WHERE seq IN (SELECT seq FROM event ORDER BY seq DESC LIMIT -1 OFFSET 512)");
            db.execSQL("INSERT OR IGNORE INTO state(scope) VALUES(?)",new Object[]{scope});
            db.execSQL("UPDATE state SET last=? WHERE scope=?",new Object[]{kind,scope});
            db.setTransactionSuccessful();
            return seq;
        } finally { db.endTransaction(); }
    }

    private String state(String scope,String column) {
        try(Cursor row=getReadableDatabase().query("state",new String[]{column},"scope=?",new String[]{scope},null,null,null)) {
            return row.moveToFirst() ? row.getString(0) : null;
        }
    }
    String last(String scope) { return state(scope,"last"); }
    int depth(String scope) {
        return (int) android.database.DatabaseUtils.longForQuery(getReadableDatabase(),
                "SELECT COUNT(*) FROM event WHERE scope=?",new String[]{scope});
    }
    private static String keyDigest(String key) {
        try {
            byte[] hash=java.security.MessageDigest.getInstance("SHA-256").digest(key.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return android.util.Base64.encodeToString(hash,android.util.Base64.NO_WRAP);
        } catch(java.security.NoSuchAlgorithmException impossible) {throw new AssertionError(impossible);}
    }
    void pause(String scope,String key) {
        getWritableDatabase().execSQL("UPDATE state SET paused=? WHERE scope=?",new Object[]{keyDigest(key),scope});
    }
    boolean paused(String scope,String key) {
        String fingerprint=state(scope,"paused");
        return fingerprint!=null && fingerprint.equals(keyDigest(key));
    }
    void defer(String scope,long millis) {
        getWritableDatabase().execSQL("UPDATE state SET afterMs=? WHERE scope=?",new Object[]{millis,scope});
    }
    long retryAfter(String scope) {
        String value=state(scope,"afterMs");
        return value==null ? 0 : Long.parseLong(value);
    }

    static final class Event {
        final long seq;
        final String receipt, kind, action;
        Event(long seq,String receipt,String kind,String action) {
            this.seq=seq; this.receipt=receipt; this.kind=kind; this.action=action;
        }
    }
    List<Event> oldest(String scope,int count) {
        ArrayList<Event> events = new ArrayList<>();
        try(Cursor rows=getReadableDatabase().rawQuery("SELECT seq,receipt,kind,action FROM event WHERE scope=? ORDER BY seq LIMIT ?",new String[]{scope,Integer.toString(count)})) {
            while(rows.moveToNext()) events.add(new Event(rows.getLong(0),rows.getString(1),rows.getString(2),rows.getString(3)));
        }
        return events;
    }
    void remove(String scope,Event event) {
        getWritableDatabase().delete("event","scope=? AND seq=? AND receipt=? AND kind=?",new String[]{scope,Long.toString(event.seq),event.receipt,event.kind});
    }
}
