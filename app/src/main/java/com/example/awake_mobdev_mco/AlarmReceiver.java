package com.example.awake_mobdev_mco;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import java.util.ArrayList;

public class AlarmReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "awake_alarm_channel";

    @Override
    public void onReceive(Context context, Intent intent) {
        long alarmId = intent.getLongExtra("ALARM_ID", -1);
        String alarmTime = intent.getStringExtra("ALARM_TIME");
        String dayPart = intent.getStringExtra("DAY_PART");
        String method = intent.getStringExtra("METHOD");
        String ringtone = intent.getStringExtra("RINGTONE");
        boolean startChallenges = intent.getBooleanExtra("DAILY_CHALLENGE", false);
        ArrayList<String> days = intent.getStringArrayListExtra("DAYS");

        MyDbHelper dbHelper = MyDbHelper.getInstance(context);

        if (alarmId > 0) {
            if (days != null && !days.isEmpty()) {
                // Repeating alarm: schedule the next selected day of the week
                if (alarmTime != null && dayPart != null) {
                    String[] parts = alarmTime.split(":");
                    int h12 = Integer.parseInt(parts[0]);
                    int min = Integer.parseInt(parts[1]);
                    long nextTrigger = SetAlarm.getNextAlarmTimeMillis(h12, min, dayPart, days);

                    PendingIntent nextPi = PendingIntent.getBroadcast(
                            context,
                            (int) alarmId,
                            intent,
                            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                    );
                    AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
                    if (am != null) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTrigger, nextPi);
                        } else {
                            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTrigger, nextPi);
                        }
                    }
                }
            } else {
                // One-time alarm ("Once"): disable it in SQLite after it triggers
                dbHelper.updateAlarmEnabled(alarmId, false);
            }
        }

        Intent ringingIntent = new Intent(context, activity_alarm_ringing.class);
        ringingIntent.putExtra("ALARM_ID", alarmId);
        ringingIntent.putExtra("ALARM_TIME", alarmTime);
        ringingIntent.putExtra("DAY_PART", dayPart);
        ringingIntent.putExtra("METHOD", method);
        ringingIntent.putExtra("RINGTONE", ringtone);
        ringingIntent.putExtra("DAILY_CHALLENGE", startChallenges);
        ringingIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        showFullScreenAlarmNotification(context, (int) alarmId, alarmTime, dayPart, ringingIntent);

        try {
            context.startActivity(ringingIntent);
        } catch (Exception ignored) {
        }
    }

    private void showFullScreenAlarmNotification(Context context, int notificationId,
                                                 String alarmTime, String dayPart, Intent ringingIntent) {
        NotificationManager notificationManager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        if (notificationManager == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Alarms",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Alarm ringing alerts");
            notificationManager.createNotificationChannel(channel);
        }

        PendingIntent fullScreenPendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                ringingIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        String timeText = (alarmTime != null && dayPart != null)
                ? alarmTime + " " + dayPart
                : "Wake up!";

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher_foreground)
                .setContentTitle("Awake Alarm")
                .setContentText(timeText)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setFullScreenIntent(fullScreenPendingIntent, true)
                .setContentIntent(fullScreenPendingIntent)
                .setAutoCancel(true);

        notificationManager.notify(notificationId, builder.build());
    }
}