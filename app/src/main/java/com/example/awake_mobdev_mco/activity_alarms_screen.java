package com.example.awake_mobdev_mco;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.Arrays;

public class activity_alarms_screen extends AppCompatActivity {

    private final ActivityResultLauncher<Intent> addAlarmLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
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


        //edit alarm
        adapter.setOnItemClickListener((item, position) -> {
            Intent intent = new Intent(activity_alarms_screen.this, SetAlarm.class);
            intent.putExtra("EDIT_MODE", true);
            intent.putExtra("ALARM_ID", item.getId());
            intent.putExtra("ALARM_TIME", item.getTime());
            intent.putExtra("DAY_PART", item.getDayPart());
            intent.putStringArrayListExtra("DAYS", item.getDays());
            intent.putExtra("METHOD", item.getMethod());
            intent.putExtra("RINGTONE", item.getSound());
            intent.putExtra("DAILY_CHALLENGE", item.isDailyChallenge());
            intent.putExtra("IS_ENABLED", item.isEnabled());
            startActivity(intent);
        });


        //add alarm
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


        ItemTouchHelper.SimpleCallback swipeCallback = new ItemTouchHelper.SimpleCallback(0,ItemTouchHelper.LEFT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView,
                                  @NonNull RecyclerView.ViewHolder viewHolder,
                                  @NonNull RecyclerView.ViewHolder target) {
                return false; //disregard attempts to reorder list
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getBindingAdapterPosition();
                alarm removed = alarmItem.get(position);

                dbHelper.deleteAlarm(removed.getId());
                cancelScheduledAlarm(removed.getId());

                alarmItem.remove(position);
                adapter.notifyItemRemoved(position);
                updateNextAlarmLabel();
            }
        };
        new ItemTouchHelper(swipeCallback).attachToRecyclerView(alarms);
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
        if (dbHelper != null && alarmItem != null && adapter != null) {
            alarmItem.clear();
            alarmItem.addAll(dbHelper.getAllAlarms());
            adapter.notifyDataSetChanged();
            updateNextAlarmLabel();
        }
    }

    //to cancel deleted alarm
    private void cancelScheduledAlarm(long alarmID){
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent receiverIntent = new Intent(this, AlarmReceiver.class);
        PendingIntent pendingAlarm = PendingIntent.getBroadcast(this, (int) alarmID, receiverIntent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);

        if(pendingAlarm != null){
            alarmManager.cancel(pendingAlarm);
            pendingAlarm.cancel();
        }

    }
}
