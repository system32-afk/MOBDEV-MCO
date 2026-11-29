package com.example.awake_mobdev_mco;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;

public class AlarmReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "awake_alarm_channel";

    @Override
    public void onReceive(Context context, Intent intent) {
        long alarmId = intent.getLongExtra("ALARM_ID", 0);
        String alarmTime = intent.getStringExtra("ALARM_TIME");
        String dayPart = intent.getStringExtra("DAY_PART");
        String method = intent.getStringExtra("METHOD");
        String ringtone = intent.getStringExtra("RINGTONE");
        boolean startChallenges = intent.getBooleanExtra("DAILY_CHALLENGE", false);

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
