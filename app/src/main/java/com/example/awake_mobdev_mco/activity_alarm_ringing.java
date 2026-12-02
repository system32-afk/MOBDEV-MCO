package com.example.awake_mobdev_mco;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.Button;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

public class activity_alarm_ringing extends AppCompatActivity {

    private Button btnStopAlarm;
    private ObjectAnimator pulseAnimator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Forcefully wake screen & show over lock screen
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
            KeyguardManager keyguardManager = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
            if (keyguardManager != null) {
                keyguardManager.requestDismissKeyguard(this, null);
            }
        } else {
            getWindow().addFlags(
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED |
                            WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD |
                            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            );
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        setContentView(R.layout.activity_alarm_ringing);

        // Read extras & start shared audio/vibration alert
        long alarmId = getIntent().getLongExtra("ALARM_ID", -1);
        String method = getIntent().getStringExtra("METHOD");
        boolean isDailyChallenge = getIntent().getBooleanExtra("DAILY_CHALLENGE", false);
        if (method == null) {
            method = "Both";
        }
        AlarmAlertController.startAlert(this, method);

        btnStopAlarm = findViewById(R.id.btnStopAlarm);
        btnStopAlarm.setOnClickListener(v -> {
            Intent intent = new Intent(activity_alarm_ringing.this, activity_search_object.class);
            intent.putExtra("ALARM_ID", alarmId);
            intent.putExtra("FROM_ALARM", true);
            intent.putExtra("DAILY_CHALLENGE", isDailyChallenge);
            startActivity(intent);
            finish(); // Sound & vibration continue via AlarmAlertController until object detection succeeds
        });

        View orangeCircle = findViewById(R.id.orangeCircle);
        pulseAnimator = createPulse(orangeCircle);

        // Block back button so user cannot dismiss the ringing screen without completing object detection
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                // Intentionally disabled while alarm is ringing
            }
        });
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
        if (pulseAnimator != null) {
            pulseAnimator.start();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (pulseAnimator != null) {
            pulseAnimator.cancel();
        }
    }
}