package com.example.awake_mobdev_mco;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class MyDbHelper extends SQLiteOpenHelper {
    public static MyDbHelper instance = null;
    private static final java.util.Set<String> STAT_COLUMNS = new java.util.HashSet<>(
            java.util.Arrays.asList("steps", "shakes", "problemsSolved"));

    public MyDbHelper(Context context) {
        super(context, DbReferences.DATABASE_NAME, null, DbReferences.DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase sqLiteDatabase) {
        sqLiteDatabase.execSQL(DbReferences.CREATE_CHALLENGE_COMPLETION_TABLE);
        sqLiteDatabase.execSQL(DbReferences.CREATE_ALARMS_TABLE);
        sqLiteDatabase.execSQL(DbReferences.CREATE_DAILY_STATS_TABLE);
    }

    // Uncomment this to test out the dummy data for badges
    /*
    public synchronized void seedDummyBadgeData() {
        // Skip if already seeded, so repeated runs don't add duplicate rows
        if (isChallengeCompleted("MATH", dayOffset(-2))) return;

        SQLiteDatabase db = getWritableDatabase();

        // Completed challenges on 3 consecutive days (streak of 3)
        for (int i = -2; i <= 0; i++) {
            ContentValues values = new ContentValues();
            values.put("challengeType", "MATH");
            values.put("epoch", System.currentTimeMillis());
            values.put("day", dayOffset(i));
            db.insert(DbReferences.TABLE_CHALLENGE_COMPLETION, null, values);
        }

        // Today's stats
        addToDailyStat("steps", 6000);
        addToDailyStat("shakes", 120);
        addToDailyStat("problemsSolved", 20);
    }
    */

    private String dayOffset(int days) {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, days);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.getTime());
    }

    // Called when a new version of the DB is present; hence, an "upgrade" to a newer version
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        onCreate(db); // all CREATE statements use IF NOT EXISTS, so no data is lost
    }

    // Adds to today's total for one stat ("steps", "shakes", or "problemsSolved")
    public synchronized void addToDailyStat(String column, int amount) {
        checkStatColumn(column);
        String day = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        SQLiteDatabase db = getWritableDatabase();
        db.execSQL("INSERT OR IGNORE INTO " + DbReferences.TABLE_DAILY_STATS + " (day) VALUES (?)",
                new Object[]{day});
        db.execSQL("UPDATE " + DbReferences.TABLE_DAILY_STATS + " SET " + column + " = " + column + " + ? WHERE day = ?",
                new Object[]{amount, day});
    }

    // Highest value for one stat on any single day (e.g. most steps in a day)
    public synchronized int getMaxDailyValue(String column) {
        checkStatColumn(column);
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT COALESCE(MAX(" + column + "), 0) FROM " + DbReferences.TABLE_DAILY_STATS, null)) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    // Total of one stat across all days (e.g. all shakes ever)
    public synchronized int getTotalDailyValue(String column) {
        checkStatColumn(column);
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT COALESCE(SUM(" + column + "), 0) FROM " + DbReferences.TABLE_DAILY_STATS, null)) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    // Longest run of consecutive days with at least one completed challenge
    public synchronized int getLongestStreak() {
        int best = 0;
        int run = 0;
        long previous = Long.MIN_VALUE;
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT DISTINCT day FROM " + DbReferences.TABLE_CHALLENGE_COMPLETION + " ORDER BY day ASC", null)) {
            while (c.moveToNext()) {
                long index = dayIndex(c.getString(0));
                if (index < 0) continue;
                run = (index == previous + 1) ? run + 1 : 1;
                best = Math.max(best, run);
                previous = index;
            }
        }
        return best;
    }

    // Converts "yyyy-MM-dd" into a day number so consecutive days differ by 1
    private long dayIndex(String day) {
        try {
            long millis = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(day).getTime();
            // Add 12 hours so daylight saving changes don't shift the result
            return (millis + 12L * 60 * 60 * 1000) / (24L * 60 * 60 * 1000);
        } catch (ParseException e) {
            return -1;
        }
    }

    private void checkStatColumn(String column) {
        if (!STAT_COLUMNS.contains(column)) {
            throw new IllegalArgumentException("Unknown stat: " + column);
        }
    }

    public static synchronized MyDbHelper getInstance(Context context) {
        if (instance == null) {
            instance = new MyDbHelper(context.getApplicationContext());
        }

        return instance;
    }

    public synchronized long insertAlarm(alarm a) {
        ContentValues values = new ContentValues();
        values.put("time", a.getTime());
        values.put("dayPart", a.getDayPart());
        values.put("days", a.getDaysAsString());
        values.put("method", a.getMethod());
        values.put("isDailyChallenge", a.isDailyChallenge() ? 1 : 0);
        values.put("ringtone", a.getSound());
        values.put("isEnabled", a.isEnabled() ? 1 : 0);

        long id = getWritableDatabase().insert("alarms_tbl", null, values);
        a.setId(id);
        return id;
    }

    public synchronized int updateAlarm(alarm item) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("time", item.getTime());
        values.put("dayPart", item.getDayPart());
        values.put("days", item.getDaysAsString());
        values.put("method", item.getMethod());
        values.put("isDailyChallenge", item.isDailyChallenge() ? 1 : 0);
        values.put("ringtone", item.getSound());
        values.put("isEnabled", item.isEnabled() ? 1 : 0);

        return db.update("alarms_tbl", values, "alarmID = ?", new String[]{String.valueOf(item.getId())});
    }

    public void deleteAlarm(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("alarms_tbl", "alarmID = ?", new String[]{String.valueOf(id)});
    }



    public synchronized ArrayList<alarm> getAllAlarms() {
        ArrayList<alarm> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT * FROM alarms_tbl ORDER BY alarmID DESC", null)) {
            while (c.moveToNext()) {
                String daysStr = c.getString(c.getColumnIndexOrThrow("days"));
                ArrayList<String> daysList = new ArrayList<>();
                if (daysStr != null && !daysStr.isEmpty() && !"Once".equals(daysStr)) {
                    Collections.addAll(daysList, daysStr.split(","));
                }

                list.add(new alarm(
                        c.getLong(c.getColumnIndexOrThrow("alarmID")),
                        c.getString(c.getColumnIndexOrThrow("time")),
                        c.getString(c.getColumnIndexOrThrow("dayPart")),
                        daysList,
                        c.getString(c.getColumnIndexOrThrow("method")),
                        c.getInt(c.getColumnIndexOrThrow("isDailyChallenge")) == 1,
                        c.getString(c.getColumnIndexOrThrow("ringtone")),
                        c.getInt(c.getColumnIndexOrThrow("isEnabled")) == 1
                ));
            }
        }
        return list;
    }

    // Toggle an alarm ON/OFF from your alarms list screen
    public synchronized void updateAlarmEnabled(long alarmId, boolean enabled) {
        ContentValues values = new ContentValues();
        values.put("isEnabled", enabled ? 1 : 0);
        getWritableDatabase().update("alarms_tbl", values, "alarmID = ?", new String[]{String.valueOf(alarmId)});
    }

    public synchronized alarm getNextAlarm(){
        alarm nextAlarm = null;

        long nextMillis = Long.MAX_VALUE;
        long now = System.currentTimeMillis();

        for(alarm a : getAllAlarms()){
            if(!a.isEnabled()) continue;

            long trigger = getNextTriggerMillis(a,now);
            if(trigger != -1 && trigger < nextMillis){
                nextMillis = trigger;
                nextAlarm = a;
            }
        }


        return nextAlarm; // null if no enabled alarms
    }

    // Returns the next time this alarm will ring , or -1 if it can't be parsed
    public static long getNextTriggerMillis(alarm a, long now) {
        int hour, minute;
        try {
            // assumes time = "7:30" and dayPart = "AM"/"PM"
            Date parsed = new SimpleDateFormat("h:mm a", Locale.US)
                    .parse(a.getTime() + " " + a.getDayPart());
            Calendar t = Calendar.getInstance();
            t.setTime(parsed);
            hour = t.get(Calendar.HOUR_OF_DAY);
            minute = t.get(Calendar.MINUTE);
        } catch (ParseException e) {
            return -1;
        }

        // Build the set of repeat days ("Once" / empty = no repeat)
        Set<String> repeatDays = new HashSet<>();
        String daysStr = a.getDaysAsString();
        if (daysStr != null && !daysStr.isEmpty() && !"Once".equals(daysStr)) {
            for (String d : daysStr.split(",")) repeatDays.add(d.trim());
        }
        String[] dayKeys = {"Su", "M", "T", "W", "Th", "F", "Sa"}; // index = Calendar.DAY_OF_WEEK - 1

        // Check today, then up to 7 days ahead
        for (int offset = 0; offset <= 7; offset++) {
            Calendar c = Calendar.getInstance();
            c.setTimeInMillis(now);
            c.add(Calendar.DAY_OF_YEAR, offset);
            c.set(Calendar.HOUR_OF_DAY, hour);
            c.set(Calendar.MINUTE, minute);
            c.set(Calendar.SECOND, 0);
            c.set(Calendar.MILLISECOND, 0);

            if (c.getTimeInMillis() <= now) continue; // already passed

            if (repeatDays.isEmpty()
                    || repeatDays.contains(dayKeys[c.get(Calendar.DAY_OF_WEEK) - 1])) {
                return c.getTimeInMillis();
            }
        }
        return -1;
    }



    //USE THIS WHEN RECORDING DAILY CHALLENGES AS DONE
    public synchronized void recordChallenge(String challengeType) {
        ContentValues values = new ContentValues();
        long now = System.currentTimeMillis();
        values.put("challengeType", challengeType);
        values.put("epoch", now);
        values.put("day", new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(now)));
        getWritableDatabase().insert(DbReferences.TABLE_CHALLENGE_COMPLETION, null, values);
    }

    // Check if a daily challenge is completed
    public synchronized boolean isChallengeCompleted(String challengeType, String day) {
        String sql = "SELECT 1 FROM " + DbReferences.TABLE_CHALLENGE_COMPLETION +
                " WHERE challengeType = ? AND day = ? LIMIT 1";

        try (Cursor c = getReadableDatabase().rawQuery(
                sql, new String[]{challengeType, day})) {
            return c.moveToFirst();
        }
    }
    public synchronized int getCompletedChallengeCount(String day) {     // count completed daily challenges
        String sql = "SELECT COUNT(DISTINCT challengeType) FROM " +
                DbReferences.TABLE_CHALLENGE_COMPLETION +
                " WHERE day = ? AND challengeType IN ('MATH', 'SHAKE', 'WALK')";

        try (Cursor c = getReadableDatabase().rawQuery(
                sql, new String[]{day})) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }
    public synchronized void logChallengeCompletions() {
        String sql = "SELECT * FROM " + DbReferences.TABLE_CHALLENGE_COMPLETION + " ORDER BY epoch DESC";
        try (Cursor c = getReadableDatabase().rawQuery(sql, null)) {
            Log.d("CHALLENGE_DB", "rows: " + c.getCount());
            while (c.moveToNext()) {
                Log.d("CHALLENGE_DB", c.getLong(0) + " | " + c.getString(1)
                        + " | " + c.getLong(2) + " | " + c.getString(3));
            }
        }
    }
    private final class DbReferences {
        public static final int DATABASE_VERSION = 4;
        public static final String DATABASE_NAME = "awake_db.db";
//    public static final String CREATE_TABLE_STATEMENT =
//
//        private static final String
//            TABLE_NAME = "alarms",
//            _ID = "id",
//            COLUMN_NAME_TIME = "time",
//            COLUMN_NAME_DAYPART = "dayPart",
//            COLUMN_NAME_SOUNDID= "soundID",
//           COLUMN_NAME_METHODID = "methodID",
//                COLUMN_NAME_DAY = "day";

        private static final String CREATE_ALARMS_TABLE =
                "CREATE TABLE IF NOT EXISTS alarms_tbl (" +
                        "alarmID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "time TEXT NOT NULL, " +
                        "dayPart TEXT NOT NULL, " +
                        "days TEXT, " +
                        "method TEXT NOT NULL, " +
                        "isDailyChallenge INTEGER NOT NULL, " +
                        "ringtone TEXT, " +
                        "isEnabled INTEGER NOT NULL DEFAULT 1)";

    private static final String CREATE_DAYS_TABLE =
            "CREATE TABLE IF NOT EXISTS " + "days_tbl" + " (" +
                    "dayID" + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "day" + " TEXT)";

    private static final String CREATE_METHODS_TABLE =
            "CREATE TABLE IF NOT EXISTS " + "methods_tbl" + " (" +
                    "methodID" + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "method" + " TEXT)";

    private static final String CREATE_DAILY_CHALLENGES_TABLE =
            "CREATE TABLE IF NOT EXISTS " + "daily_challnges_tbl" + " (" +
                    "dayID" + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "day" + "DATETIME , "+
                    "mathID" + " INTEGER FOREIGN KEY, " +
                    "walkID" + " INTEGER FOREIGN KEY, " +
                    "shakeID" + "INTEGER FOREIGN KEY) ";

    private static final String CREATE_MATH_CHALLENGE_TABLE =
            "CREATE TABLE IF NOT EXISTS " + "math_challenge_tbl" + " (" +
                    "mathID" + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "questionsSolved" + " INTEGER )";

    private static final String CREATE_WALK_CHALLENGE_TABLE =
            "CREATE TABLE IF NOT EXISTS " + "walk_challenge_tbl" + " (" +
                    "walkID" + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "steps" + " INTEGER )";

    private static final String CREATE_SHAKE_CHALLENGE_TABLE =
            "CREATE TABLE IF NOT EXISTS " + "shake_challenge_tbl" + " (" +
                    "shakeID" + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "shakes" + " INTEGER )";

        private static final String TABLE_CHALLENGE_COMPLETION = "challenge_completion_tbl";

        private static final String CREATE_CHALLENGE_COMPLETION_TABLE =
                "CREATE TABLE IF NOT EXISTS " + TABLE_CHALLENGE_COMPLETION + " (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "challengeType TEXT NOT NULL, " +
                        "epoch INTEGER NOT NULL, " +
                        "day TEXT NOT NULL)";

        private static final String TABLE_DAILY_STATS = "daily_stats_tbl";

        private static final String CREATE_DAILY_STATS_TABLE =
                "CREATE TABLE IF NOT EXISTS " + TABLE_DAILY_STATS + " (" +
                        "day TEXT PRIMARY KEY, " +
                        "steps INTEGER NOT NULL DEFAULT 0, " +
                        "shakes INTEGER NOT NULL DEFAULT 0, " +
                        "problemsSolved INTEGER NOT NULL DEFAULT 0)";

//        private static final String DROP_TABLE_STATEMENT =
//                "DROP TABLE IF EXISTS " + TABLE_NAME;

//        private static final String DELETE_ALARM_CLAUSE = DbReferences._ID + "=";
    }
}
