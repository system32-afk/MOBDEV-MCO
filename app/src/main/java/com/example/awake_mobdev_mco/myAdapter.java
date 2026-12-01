package com.example.awake_mobdev_mco;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Build;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

public class myAdapter extends RecyclerView.Adapter<myViewHolder> {
    private ArrayList<alarm> data;
    private final Context context;

    private final MyDbHelper dbHelper;
    private OnItemClickListener listener;

    public interface OnAlarmToggledListener {
        void onToggled();
    }

    private OnAlarmToggledListener toggledListener;

    public void setOnAlarmToggledListener(OnAlarmToggledListener l) {
        this.toggledListener = l;
    }

    public myAdapter(Context context, ArrayList<alarm> alarms, MyDbHelper dbHelper) {
        this.data = alarms;
        this.context = context;
        this.dbHelper = dbHelper;
    }

    @NonNull
    @Override
    public myViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.alarmitemlayout, parent, false);
        return new myViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull myViewHolder holder, int position) {
        alarm currentAlarm = data.get(position);

        holder.setDays(currentAlarm.getDays().isEmpty() ? "Once" : currentAlarm.getDays().toString());
        holder.setTime(currentAlarm.getTime() + " " + currentAlarm.getDayPart());

        holder.switchBtn.setOnCheckedChangeListener(null);
        holder.switchBtn.setChecked(currentAlarm.isEnabled());
        applySwitchColors(holder, currentAlarm.isEnabled());

        holder.switchBtn.setOnCheckedChangeListener((buttonView, isChecked) -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) return;

            alarm toggledAlarm = data.get(pos);
            toggledAlarm.setEnabled(isChecked);
            applySwitchColors(holder, isChecked);
            dbHelper.updateAlarmEnabled(toggledAlarm.getId(), isChecked);

            if (isChecked) {
                scheduleAlarm(toggledAlarm);
            } else {
                cancelAlarm(toggledAlarm);
            }

            if (toggledListener != null) {
                toggledListener.onToggled();
            }
        });

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (listener != null && pos != RecyclerView.NO_POSITION) {
                listener.onItemClick(data.get(pos), pos);
            }
        });
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    private void scheduleAlarm(alarm item) {
        String[] parts = item.getTime().split(":");
        int hour12 = Integer.parseInt(parts[0]);
        int minute = Integer.parseInt(parts[1]);

        long triggerAtMillis = SetAlarm.getNextAlarmTimeMillis(
                hour12, minute, item.getDayPart(), item.getDays()
        );

        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.putExtra("ALARM_ID", item.getId());
        intent.putExtra("ALARM_TIME", item.getTime());
        intent.putExtra("DAY_PART", item.getDayPart());
        intent.putExtra("METHOD", item.getMethod());
        intent.putExtra("RINGTONE", item.getSound());
        intent.putExtra("DAILY_CHALLENGE", item.isDailyChallenge());
        intent.putStringArrayListExtra("DAYS", item.getDays());

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                (int) item.getId(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent);
            }
        }
    }

    private void cancelAlarm(alarm item) {
        Intent intent = new Intent(context, AlarmReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                (int) item.getId(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager != null) {
            alarmManager.cancel(pendingIntent);
        }
    }

    private void applySwitchColors(myViewHolder holder, boolean isOn) {
        int track = ContextCompat.getColor(context, isOn ? R.color.navy : R.color.switch_off_track);
        holder.switchBtn.setTrackTintList(ColorStateList.valueOf(track));
    }

    // DELETE THIS. THIS IS FOR MCO2 ONLY FOR GOING TO THE CHALLENGES
    public interface OnItemClickListener {
        void onItemClick(alarm item, int position);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }
}