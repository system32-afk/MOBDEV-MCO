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
import android.widget.AdapterView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Calendar;

public class myAdapter extends RecyclerView.Adapter<myViewHolder> {
    private ArrayList<alarm> data;
    private final Context context;

    private OnItemClickListener listener;
    public myAdapter(Context context, ArrayList data){
        this.data = data;
        this.context = context;
    }

    @NonNull
    @Override
    public myViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.alarmitemlayout, parent, false);
        return new myViewHolder(view);
    }

    public void onBindViewHolder(@NonNull myViewHolder holder, int position) {
        alarm currentAlarm = data.get(position);

        holder.setDays(data.get(position).getDays().toString());
        holder.setTime(data.get(position).getTime());

        holder.switchBtn.setOnCheckedChangeListener(null);
        holder.switchBtn.setChecked(data.get(position).isEnabled());
        applySwitchColors(holder, data.get(position).isEnabled());

        holder.switchBtn.setOnCheckedChangeListener((buttonView, isChecked) -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) return;

            alarm item = data.get(pos);
            item.setEnabled(isChecked);
            applySwitchColors(holder, isChecked);

            MyDbHelper.getInstance(context).updateAlarmEnabled(item.getId(), isChecked);

            if (isChecked){
                scheduleAlarm(item);
            }else {
                cancelAlarm(item);
            }
        });

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (listener != null && pos != RecyclerView.NO_POSITION) {
                listener.onItemClick(data.get(pos), pos);
            }
        });
    }
    private void scheduleAlarm(alarm item) {
        String[] parts = item.getTime().split(":");
        int hour12 = Integer.parseInt(parts[0]);
        int minute = Integer.parseInt(parts[1]);

        int hour24 = hour12 % 12;
        if ("PM".equals(item.getDayPart())) {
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

        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.putExtra("ALARM_ID", item.getId());
        intent.putExtra("ALARM_TIME", item.getTime());
        intent.putExtra("DAY_PART", item.getDayPart());
        intent.putExtra("METHOD", item.getMethod());
        intent.putExtra("RINGTONE", item.getSound());
        intent.putExtra("DAILY_CHALLENGE", item.isDailyChallenge());

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                (int) item.getId(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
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

    public int getItemCount() {
        return data.size();
    }



    private void applySwitchColors(myViewHolder holder, boolean isOn) {
        int track = ContextCompat.getColor(context, isOn ? R.color.navy : R.color.switch_off_track);
        holder.switchBtn.setTrackTintList(ColorStateList.valueOf(track));
    }
    //DELETE THIS. THIS IS FOR MCO2 ONLY FOR GOING TO THE CHALLENGES
    public interface OnItemClickListener {
        void onItemClick(alarm item, int position);
    }
    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }
}
