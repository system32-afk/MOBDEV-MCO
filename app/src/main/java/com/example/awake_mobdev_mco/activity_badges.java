package com.example.awake_mobdev_mco;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.GridLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class activity_badges extends AppCompatActivity {

    private final List<View> cards = new ArrayList<>();

    // Reads the current value for a badge from the database
    private interface Metric {
        int read(MyDbHelper db);
    }

    private static class BadgeDef {
        final String tag;          // matches the filter chips: streaks, steps, shake, mind
        final String circleLabel;  // text inside the circle
        final String title;
        final String unit;         // shown after the progress numbers
        final int goal;
        final Metric metric;

        BadgeDef(String tag, String circleLabel, String title, String unit, int goal, Metric metric) {
            this.tag = tag;
            this.circleLabel = circleLabel;
            this.title = title;
            this.unit = unit;
            this.goal = goal;
            this.metric = metric;
        }
    }

    private final List<BadgeDef> badges = Arrays.asList(
            new BadgeDef("streaks", "3", "3-day streak", "days", 3,
                    db -> db.getLongestStreak()),
            new BadgeDef("streaks", "7", "7-day streak", "days", 7,
                    db -> db.getLongestStreak()),
            new BadgeDef("streaks", "30", "30-day streak", "days", 30,
                    db -> db.getLongestStreak()),
            new BadgeDef("steps", "1K", "1,000 steps in a day", "steps", 1000,
                    db -> db.getMaxDailyValue("steps")),
            new BadgeDef("steps", "500", "500 steps in a day", "steps", 500,
                    db -> db.getMaxDailyValue("steps")),
            new BadgeDef("shake", "100", "100 shakes in a day", "shakes", 100,
                    db -> db.getMaxDailyValue("shakes")),
            new BadgeDef("shake", "500", "500 shakes in total", "shakes", 500,
                    db -> db.getTotalDailyValue("shakes")),
            new BadgeDef("mind", "50", "50 problems solved", "problems", 50,
                    db -> db.getTotalDailyValue("problemsSolved"))
    );

    private GridLayout badgeGrid;
    private TextView chipAll, chipStreaks, chipSteps, chipShake, chipMind;
    private TextView tvEarnedCount;
    private String currentFilter = "all";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_badges);

        badgeGrid = findViewById(R.id.badgeGrid);
        tvEarnedCount = findViewById(R.id.tvEarnedCount);
        chipAll = findViewById(R.id.chipAll);
        chipStreaks = findViewById(R.id.chipStreaks);
        chipSteps = findViewById(R.id.chipSteps);
        chipShake = findViewById(R.id.chipShake);
        chipMind = findViewById(R.id.chipMind);

        // Top navbar: filter chips
        chipAll.setOnClickListener(v -> applyFilter("all"));
        chipStreaks.setOnClickListener(v -> applyFilter("streaks"));
        chipSteps.setOnClickListener(v -> applyFilter("steps"));
        chipShake.setOnClickListener(v -> applyFilter("shake"));
        chipMind.setOnClickListener(v -> applyFilter("mind"));

        // Bottom navbar
        findViewById(R.id.navToday).setOnClickListener(v -> {
            startActivity(new Intent(this, activity_today.class));
            finish();
        });
        findViewById(R.id.navAlarms).setOnClickListener(v -> {
            startActivity(new Intent(this, activity_alarms_screen.class));
            finish();
        });
        findViewById(R.id.navBadges).setOnClickListener(v -> recreate());

        // This is for dummy data for the badges
        //MyDbHelper.getInstance(this).seedDummyBadgeData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadBadges(); // reload so newly earned badges appear when returning to this screen
    }

    private void loadBadges() {
        MyDbHelper db = MyDbHelper.getInstance(this);
        LayoutInflater inflater = LayoutInflater.from(this);
        cards.clear();

        int earnedCount = 0;
        for (BadgeDef badge : badges) {
            int value = badge.metric.read(db);
            boolean earned = value >= badge.goal;
            if (earned) earnedCount++;

            View card = inflater.inflate(R.layout.item_badge, badgeGrid, false);
            card.setTag(badge.tag);

            TextView circle = card.findViewById(R.id.badgeCircle);
            TextView title = card.findViewById(R.id.badgeTitle);
            TextView status = card.findViewById(R.id.badgeStatus);
            ProgressBar progress = card.findViewById(R.id.badgeProgress);

            circle.setText(badge.circleLabel);
            title.setText(badge.title);

            if (earned) {
                circle.setBackgroundResource(R.drawable.shape_circle_orange);
                circle.setTextColor(ContextCompat.getColor(this, R.color.ink));
                status.setText("Earned");
                progress.setVisibility(View.GONE);
            } else if (value > 0) {
                circle.setBackgroundResource(R.drawable.shape_circle_peach);
                circle.setTextColor(ContextCompat.getColor(this, R.color.ink));
                status.setText(String.format(Locale.US, "%,d of %,d %s", value, badge.goal, badge.unit));
                progress.setProgress((int) (value * 100L / badge.goal));
                progress.setVisibility(View.VISIBLE);
            } else {
                circle.setBackgroundResource(R.drawable.shape_circle_lavender);
                circle.setTextColor(ContextCompat.getColor(this, R.color.muted_light));
                status.setText("Locked");
                progress.setVisibility(View.GONE);
            }

            cards.add(card); // stored here, added to the grid by applyFilter
        }

        tvEarnedCount.setText(earnedCount + " of " + badges.size() + " earned");
        applyFilter(currentFilter);
    }

    private void applyFilter(String filter) {
        currentFilter = filter;

        // Rebuild the grid with only the matching cards so there are no gaps
        badgeGrid.removeAllViews();
        for (View card : cards) {
            boolean show = filter.equals("all") || filter.equals(card.getTag());
            if (show) badgeGrid.addView(card);
        }

        // Highlight the selected chip
        styleChip(chipAll, filter.equals("all"));
        styleChip(chipStreaks, filter.equals("streaks"));
        styleChip(chipSteps, filter.equals("steps"));
        styleChip(chipShake, filter.equals("shake"));
        styleChip(chipMind, filter.equals("mind"));
    }

    private void styleChip(TextView chip, boolean selected) {
        chip.setBackgroundResource(selected ? R.drawable.shape_pill_ink : R.drawable.shape_pill_white);
        chip.setTextColor(ContextCompat.getColor(this, selected ? R.color.card_white : R.color.ink));
        chip.setTypeface(null, selected ? Typeface.BOLD : Typeface.NORMAL);
    }
}