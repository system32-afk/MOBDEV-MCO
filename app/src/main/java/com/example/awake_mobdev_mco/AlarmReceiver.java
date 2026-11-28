package com.example.awake_mobdev_mco;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.widget.Toast;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String method = intent.getStringExtra("METHOD");
        boolean startChallenges = intent.getBooleanExtra("DAILY_CHALLENGE", false);

        Toast.makeText(context, "Wake up! Alarm ringing!", Toast.LENGTH_LONG).show();

        // Trigger Audio
        if ("Audio".equals(method) || "Both".equals(method)) {
            Uri alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (alarmUri == null) {
                alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            }
            Ringtone ringtone = RingtoneManager.getRingtone(context, alarmUri);
            if (ringtone != null) {
                ringtone.play();
            }
        }


        if ("Vibration".equals(method) || "Both".equals(method)) {
            Vibrator vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
            if (vibrator != null) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(2000, VibrationEffect.DEFAULT_AMPLITUDE));
                } else {
                    vibrator.vibrate(2000);
                }
            }
        }


        if (startChallenges) {
            Intent challengeIntent = new Intent(context, activity_daily_math.class);
            challengeIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(challengeIntent);
        }
    }
}