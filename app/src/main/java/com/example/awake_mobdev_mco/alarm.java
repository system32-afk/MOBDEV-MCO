package com.example.awake_mobdev_mco;

import java.util.ArrayList;

public class alarm {

    private long id;
    private String time;
    private ArrayList<String> days;
    private String sound;
    private String method;
    private boolean dailyChallenge;
    private boolean enabled;
    private String dayPart; // AM or PM

    public alarm(String time, ArrayList<String> days, String dayPart) {
        this.time = time;
        this.days = days;
        this.dayPart = dayPart;
        this.enabled = true;
    }

    public alarm(long id, String time, String dayPart, ArrayList<String> days,
                 String method, boolean dailyChallenge, String sound, boolean enabled) {
        this.id = id;
        this.time = time;
        this.dayPart = dayPart;
        this.days = days;
        this.method = method;
        this.dailyChallenge = dailyChallenge;
        this.sound = sound;
        this.enabled = enabled;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public void setDayPart(String dayPart) {
        this.dayPart = dayPart;
    }

    public void setDays(ArrayList<String> days) {
        this.days = days;
    }

    public void setSound(String sound) {
        this.sound = sound;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public void setDailyChallenge(boolean dailyChallenge) {
        this.dailyChallenge = dailyChallenge;
    }

    public ArrayList<String> getDays() {
        return days;
    }

    public String getSound() {
        return sound;
    }

    public String getTime() {
        return time;
    }

    public String getDayPart() {
        return dayPart;
    }

    public String getMethod() {
        return method;
    }

    public boolean isDailyChallenge() {
        return dailyChallenge;
    }

    public boolean isEnabled() {
        return enabled;
    }

    // Helper to convert ArrayList<String> to comma-separated text for SQLite
    public String getDaysAsString() {
        if (days == null || days.isEmpty()) {
            return "Once";
        }
        return String.join(",", days);
    }
}