package com.example.awake_mobdev_mco;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.Calendar;

public class SetAlarm extends AppCompatActivity {

    private String selectedMethod = "Audio";
    private String selectedRingtone = "Daybreak";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_set_alarm);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        View cancelBtn = findViewById(R.id.cancelBtn);

        TextView hourTv = findViewById(R.id.hourTv);
        TextView minuteTv = findViewById(R.id.minuteTv);

        View minuteDownBtn = findViewById(R.id.minuteDownBtn);
        View hourUpBtn = findViewById(R.id.hourUpBtn);
        View hourDownBtn = findViewById(R.id.hourDownBtn);
        View minuteUpBtn2 = findViewById(R.id.minuteUpBtn2);

        View btnAm = findViewById(R.id.btnAm);
        View btnPm = findViewById(R.id.btnPm);
        View submitBtn = findViewById(R.id.saveAlarmBtn);

        View btnAudio = findViewById(R.id.btnAudio);
        View btnVibration = findViewById(R.id.btnVibration);
        View btnBoth = findViewById(R.id.btnBoth);

        SwitchCompat switchDailyChallenge = findViewById(R.id.dailySwitch);
        View ringtoneDaybreak = findViewById(R.id.radioDaybreak);
        View ringtoneSlowRise = findViewById(R.id.radioSlowRise);
        View ringtoneRooster = findViewById(R.id.radioRooster);

        AppCompatButton[] dayButtons = new AppCompatButton[] {
                findViewById(R.id.sundayBtn),
                findViewById(R.id.mondayBtn),
                findViewById(R.id.tuesdayBtn),
                findViewById(R.id.wednesdayBtn),
                findViewById(R.id.thursdayBtn),
                findViewById(R.id.fridayBtn),
                findViewById(R.id.saturdayBtn)
        };
        String[] dayCodes = {"Su", "M", "T", "W", "Th", "F", "Sa"};

        if (btnAm != null && btnPm != null) {
            btnAm.setSelected(true);
            btnPm.setSelected(false);

            btnAm.setOnClickListener(v -> {
                btnAm.setSelected(true);
                btnPm.setSelected(false);
            });

            btnPm.setOnClickListener(v -> {
                btnAm.setSelected(false);
                btnPm.setSelected(true);
            });
        }

        if (btnAudio != null && btnVibration != null && btnBoth != null) {
            btnAudio.setSelected(true);
            btnVibration.setSelected(false);
            btnBoth.setSelected(false);

            btnAudio.setOnClickListener(v -> {
                selectedMethod = "Audio";
                btnAudio.setSelected(true);
                btnVibration.setSelected(false);
                btnBoth.setSelected(false);
            });

            btnVibration.setOnClickListener(v -> {
                selectedMethod = "Vibration";
                btnAudio.setSelected(false);
                btnVibration.setSelected(true);
                btnBoth.setSelected(false);
            });

            btnBoth.setOnClickListener(v -> {
                selectedMethod = "Both";
                btnAudio.setSelected(false);
                btnVibration.setSelected(false);
                btnBoth.setSelected(true);
            });
        }

        if (ringtoneDaybreak != null && ringtoneSlowRise != null && ringtoneRooster != null) {
            ringtoneDaybreak.setSelected(true);

            ringtoneDaybreak.setOnClickListener(v -> {
                selectedRingtone = "Daybreak";
                ringtoneDaybreak.setSelected(true);
                ringtoneSlowRise.setSelected(false);
                ringtoneRooster.setSelected(false);
            });

            ringtoneSlowRise.setOnClickListener(v -> {
                selectedRingtone = "Slow Rise";
                ringtoneDaybreak.setSelected(false);
                ringtoneSlowRise.setSelected(true);
                ringtoneRooster.setSelected(false);
            });

            ringtoneRooster.setOnClickListener(v -> {
                selectedRingtone = "Rooster";
                ringtoneDaybreak.setSelected(false);
                ringtoneSlowRise.setSelected(false);
                ringtoneRooster.setSelected(true);
            });
        }

        for (AppCompatButton button : dayButtons) {
            if (button != null) {
                button.setOnClickListener(v -> v.setSelected(!v.isSelected()));
            }
        }

        cancelBtn.setOnClickListener(view -> finish());

        submitBtn.setOnClickListener(view -> {
            int hour12 = Integer.parseInt(hourTv.getText().toString());
            int minute = Integer.parseInt(minuteTv.getText().toString());
            String dayPart = (btnPm != null && btnPm.isSelected()) ? "PM" : "AM";
            String formattedTime = String.format("%02d:%02d", hour12, minute);

            ArrayList<String> selectedDaysList = new ArrayList<>();
            for (int i = 0; i < dayButtons.length; i++) {
                if (dayButtons[i] != null && dayButtons[i].isSelected()) {
                    selectedDaysList.add(dayCodes[i]);
                }
            }

            boolean isDailyChallenge = switchDailyChallenge != null && switchDailyChallenge.isChecked();


            alarm newAlarm = new alarm(formattedTime, selectedDaysList, dayPart);
            newAlarm.setMethod(selectedMethod);
            newAlarm.setDailyChallenge(isDailyChallenge);
            newAlarm.setSound(selectedRingtone);
            newAlarm.setEnabled(true);

            // Save to SQLite and schedule
            long alarmId = MyDbHelper.getInstance(SetAlarm.this).insertAlarm(newAlarm);
            scheduleSystemAlarm(alarmId, hour12, minute, dayPart, selectedMethod, isDailyChallenge);

            Toast.makeText(SetAlarm.this, "Alarm Saved for " + formattedTime + " " + dayPart, Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK);
            finish();
        });

        if (hourUpBtn != null && hourTv != null) {
            hourUpBtn.setOnClickListener(v -> {
                int currentHour = Integer.parseInt(hourTv.getText().toString()) + 1;
                if (currentHour > 12) {
                    currentHour = 1;
                }
                hourTv.setText(currentHour < 10 ? "0" + currentHour : String.valueOf(currentHour));
            });
        }

        if (hourDownBtn != null && hourTv != null) {
            hourDownBtn.setOnClickListener(v -> {
                int currentHour = Integer.parseInt(hourTv.getText().toString()) - 1;
                if (currentHour < 1) {
                    currentHour = 12;
                }
                hourTv.setText(currentHour < 10 ? "0" + currentHour : String.valueOf(currentHour));
            });
        }

        if (minuteUpBtn2 != null && minuteTv != null) {
            minuteUpBtn2.setOnClickListener(v -> {
                int currentMinute = Integer.parseInt(minuteTv.getText().toString()) + 1;
                if (currentMinute > 59) {
                    currentMinute = 0;
                }
                minuteTv.setText(currentMinute < 10 ? "0" + currentMinute : String.valueOf(currentMinute));
            });
        }

        if (minuteDownBtn != null && minuteTv != null) {
            minuteDownBtn.setOnClickListener(v -> {
                int currentMinute = Integer.parseInt(minuteTv.getText().toString()) - 1;
                if (currentMinute < 0) {
                    currentMinute = 59;
                }
                minuteTv.setText(currentMinute < 10 ? "0" + currentMinute : String.valueOf(currentMinute));
            });
        }
    }

    private void scheduleSystemAlarm(long alarmId, int hour12, int minute, String dayPart,
                                     String method, boolean isDailyChallenge) {
        int hour24 = hour12 % 12;
        if ("PM".equals(dayPart)) {
            hour24 += 12;
        }

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, hour24);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }

        String formattedTime = String.format("%02d:%02d", hour12, minute);

        Intent intent = new Intent(this, AlarmReceiver.class);
        intent.putExtra("ALARM_ID", alarmId);
        intent.putExtra("ALARM_TIME", formattedTime);
        intent.putExtra("DAY_PART", dayPart);
        intent.putExtra("METHOD", method);
        intent.putExtra("RINGTONE", selectedRingtone);
        intent.putExtra("DAILY_CHALLENGE", isDailyChallenge);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                (int) alarmId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        AlarmManager alarmManager = (AlarmManager) getSystemService(ALARM_SERVICE);
        if (alarmManager != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
            }
        }
    }
}