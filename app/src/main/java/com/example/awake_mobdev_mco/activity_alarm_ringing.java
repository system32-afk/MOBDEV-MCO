package com.example.awake_mobdev_mco;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

public class activity_alarm_ringing extends AppCompatActivity {

    private Button btnStopAlarm;
    private ObjectAnimator pulseAnimator;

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
