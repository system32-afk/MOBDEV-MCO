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

    private boolean isEditMode = false;
    private long editingAlarmId = -1;
    private boolean existingEnabledState = true;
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

            alarm alarmObj = new alarm(formattedTime, selectedDaysList, dayPart);
            alarmObj.setMethod(selectedMethod);
            alarmObj.setDailyChallenge(isDailyChallenge);
            alarmObj.setSound(selectedRingtone);

            if (isEditMode && editingAlarmId != -1) {
                alarmObj.setId(editingAlarmId);
                alarmObj.setEnabled(existingEnabledState);

                MyDbHelper.getInstance(SetAlarm.this).updateAlarm(alarmObj);

                if (existingEnabledState) {
                    scheduleSystemAlarm(editingAlarmId, hour12, minute, dayPart, selectedMethod, isDailyChallenge, selectedDaysList);
                }
                Toast.makeText(SetAlarm.this, "Alarm Updated", Toast.LENGTH_SHORT).show();
            } else {
                alarmObj.setEnabled(true);
                long alarmId = MyDbHelper.getInstance(SetAlarm.this).insertAlarm(alarmObj);
                scheduleSystemAlarm(alarmId, hour12, minute, dayPart, selectedMethod, isDailyChallenge, selectedDaysList);
                Toast.makeText(SetAlarm.this, "Alarm Saved for " + formattedTime + " " + dayPart, Toast.LENGTH_SHORT).show();
            }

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

        Intent incoming = getIntent();
        if (incoming != null && incoming.getBooleanExtra("EDIT_MODE", false)) {
            isEditMode = true;
            editingAlarmId = incoming.getLongExtra("ALARM_ID", -1);
            existingEnabledState = incoming.getBooleanExtra("IS_ENABLED", true);


            String existingTime = incoming.getStringExtra("ALARM_TIME");
            if (existingTime != null && existingTime.contains(":")) {
                String[] parts = existingTime.split(":");
                hourTv.setText(parts[0]);
                minuteTv.setText(parts[1]);
            }

            // 2. Pre-fill AM / PM
            String existingDayPart = incoming.getStringExtra("DAY_PART");
            if ("PM".equals(existingDayPart) && btnPm != null && btnAm != null) {
                btnPm.setSelected(true);
                btnAm.setSelected(false);
            } else if (btnAm != null && btnPm != null) {
                btnAm.setSelected(true);
                btnPm.setSelected(false);
            }

            // 3. Pre-fill Selected Days
            ArrayList<String> existingDays = incoming.getStringArrayListExtra("DAYS");
            if (existingDays != null) {
                for (int i = 0; i < dayButtons.length; i++) {
                    if (dayButtons[i] != null) {
                        dayButtons[i].setSelected(existingDays.contains(dayCodes[i]));
                    }
                }
            }


            String existingMethod = incoming.getStringExtra("METHOD");
            if (existingMethod != null && btnAudio != null && btnVibration != null && btnBoth != null) {
                selectedMethod = existingMethod;
                btnAudio.setSelected("Audio".equals(existingMethod));
                btnVibration.setSelected("Vibration".equals(existingMethod));
                btnBoth.setSelected("Both".equals(existingMethod));
            }

            String existingRingtone = incoming.getStringExtra("RINGTONE");
            if (existingRingtone != null && ringtoneDaybreak != null && ringtoneSlowRise != null && ringtoneRooster != null) {
                selectedRingtone = existingRingtone;
                ringtoneDaybreak.setSelected("Daybreak".equals(existingRingtone));
                ringtoneSlowRise.setSelected("Slow Rise".equals(existingRingtone));
                ringtoneRooster.setSelected("Rooster".equals(existingRingtone));
            }

            // 6. Pre-fill Daily Challenge switch
            if (switchDailyChallenge != null) {
                switchDailyChallenge.setChecked(incoming.getBooleanExtra("DAILY_CHALLENGE", false));
            }
        }
    }

    private void scheduleSystemAlarm(long alarmId, int hour12, int minute, String dayPart,
                                     String method, boolean isDailyChallenge, ArrayList<String> days) {
        long triggerAtMillis = getNextAlarmTimeMillis(hour12, minute, dayPart, days);
        String formattedTime = String.format("%02d:%02d", hour12, minute);

        Intent intent = new Intent(this, AlarmReceiver.class);
        intent.putExtra("ALARM_ID", alarmId);
        intent.putExtra("ALARM_TIME", formattedTime);
        intent.putExtra("DAY_PART", dayPart);
        intent.putExtra("METHOD", method);
        intent.putExtra("RINGTONE", selectedRingtone);
        intent.putExtra("DAILY_CHALLENGE", isDailyChallenge);
        intent.putStringArrayListExtra("DAYS", days);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                (int) alarmId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        AlarmManager alarmManager = (AlarmManager) getSystemService(ALARM_SERVICE);
        if (alarmManager != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            }
        }
    }

    public static long getNextAlarmTimeMillis(int hour12, int minute, String dayPart, ArrayList<String> days) {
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

        if (days != null && !days.isEmpty()) {
            for (int i = 0; i < 7; i++) {
                String dayCode = getDayCode(calendar.get(Calendar.DAY_OF_WEEK));
                if (days.contains(dayCode)) {
                    break;
                }
                calendar.add(Calendar.DAY_OF_YEAR, 1);
            }
        }

        return calendar.getTimeInMillis();
    }

    private static String getDayCode(int calendarDayOfWeek) {
        switch (calendarDayOfWeek) {
            case Calendar.SUNDAY:    return "Su";
            case Calendar.MONDAY:    return "M";
            case Calendar.TUESDAY:   return "T";
            case Calendar.WEDNESDAY: return "W";
            case Calendar.THURSDAY:  return "Th";
            case Calendar.FRIDAY:    return "F";
            case Calendar.SATURDAY:  return "Sa";
            default:                 return "";
        }
    }
}