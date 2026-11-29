package com.example.awake_mobdev_mco;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.Arrays;

public class activity_alarms_screen extends AppCompatActivity {

    private final ActivityResultLauncher<Intent> addAlarmLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    refreshList();
                }
            });

    private void refreshList() {
        alarmItem.clear();
        alarmItem.addAll(dbHelper.getAllAlarms());
        adapter.notifyDataSetChanged();
    }

    private MyDbHelper dbHelper;

    private LinearLayout badgeBtn, todayBtn;
    private FloatingActionButton addAlarm;

    private ArrayList<alarm> alarmItem;

    private myAdapter adapter;

    private TextView nextAlarmTime, nextAlarmDayPart;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alarms_screen);


         dbHelper = new MyDbHelper(this);

         badgeBtn = findViewById(R.id.navBadges);
         todayBtn = findViewById(R.id.navToday);
         addAlarm = findViewById(R.id.addAlarmBtn);
         nextAlarmTime = findViewById(R.id.nextAlarmTime);
         nextAlarmDayPart = findViewById(R.id.nextAlarmDayPart);
         alarmItem = dbHelper.getAllAlarms();

        RecyclerView alarms = findViewById(R.id.alarmList);
        adapter = new myAdapter(this, alarmItem, dbHelper);
        alarms.setLayoutManager(new LinearLayoutManager(this));
        alarms.setAdapter(adapter);
        adapter.setOnAlarmToggledListener(() -> updateNextAlarmLabel());







        //CHANGE TO EDIT ALARM FEATURE
        adapter.setOnItemClickListener((item, position) -> {
            Intent intent = new Intent(activity_alarms_screen.this, activity_alarm_ringing.class);

            startActivity(intent);
        });



        addAlarm.setOnClickListener(v ->
                addAlarmLauncher.launch(
                        new Intent(activity_alarms_screen.this, SetAlarm.class)));












        //ON CLICK LISTENERS FOR NAVIGATION BAR
        todayBtn.setOnClickListener(v -> {
            Intent intent = new Intent(activity_alarms_screen.this, activity_today.class);
            startActivity(intent);
        });

        badgeBtn.setOnClickListener(v -> {
            Intent intent = new Intent(activity_alarms_screen.this, activity_badges.class);
            startActivity(intent);
        });



    }

    private void updateNextAlarmLabel() {

        alarm next = dbHelper.getNextAlarm();

        if (next == null) {
            nextAlarmTime.setText("No upcoming alarms");
            nextAlarmTime.setTextSize(32);
            nextAlarmDayPart.setText("");
        } else {
            nextAlarmTime.setTextSize(52);
            nextAlarmTime.setText(next.getTime());
            nextAlarmDayPart.setText(next.getDayPart().toLowerCase());

        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateNextAlarmLabel();
    }
}
