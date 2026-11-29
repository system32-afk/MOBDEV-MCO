package com.example.awake_mobdev_mco;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

public class activity_alarm_ringing extends AppCompatActivity {

    private Button btnStopAlarm;
    private ObjectAnimator pulseAnimator;
    private Ringtone ringtone;
    private Vibrator vibrator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alarm_ringing);

        btnStopAlarm = findViewById(R.id.btnStopAlarm);
        btnStopAlarm.setOnClickListener(v -> {
            startActivity(new Intent(activity_alarm_ringing.this, activity_search_object.class));
        });

        View orangeCircle = findViewById(R.id.orangeCircle);
        pulseAnimator = createPulse(orangeCircle);
    }

    private void startAlarmAlert(String method) {
        // Trigger Audio
        if ("Audio".equals(method) || "Both".equals(method)) {
            Uri alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (alarmUri == null) {
                alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            }
            ringtone = RingtoneManager.getRingtone(this, alarmUri);
            if (ringtone != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ringtone.setLooping(true);
                }
                ringtone.play();
            }
        }
        if ("Vibration".equals(method) || "Both".equals(method)) {
            vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vibrator != null) {
                long[] pattern = {0, 800, 500}; // wait 0ms, vibrate 800ms, pause 500ms
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0));
                } else {
                    vibrator.vibrate(pattern, 0);
                }
            }
        }
    }

    private void stopAlarmAlert(int notificationId){
        if (ringtone != null && ringtone.isPlaying()){
            ringtone.stop();
        }
        if (vibrator != null){
            vibrator.cancel();
        }
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm!=null){
            nm.cancel(notificationId);
        }
    }

    // Grows and shrinks the circle forever, going back and forth
    private ObjectAnimator createPulse(View circle) {
        PropertyValuesHolder scaleX = PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.12f);
        PropertyValuesHolder scaleY = PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.12f);

        ObjectAnimator animator = ObjectAnimator.ofPropertyValuesHolder(circle, scaleX, scaleY);
        animator.setDuration(800);                       // one grow or shrink takes 0.8 seconds
        animator.setRepeatCount(ObjectAnimator.INFINITE);
        animator.setRepeatMode(ObjectAnimator.REVERSE);  // grow, then shrink, then repeat
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        return animator;
    }

    @Override
    protected void onResume() {
        super.onResume();
        pulseAnimator.start();
    }

    @Override
    protected void onPause() {
        super.onPause();
        pulseAnimator.cancel();
    }
}
