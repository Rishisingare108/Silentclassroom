package com.example.silentclassroom;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.os.Build;
import android.util.Log;

// --- FIX ---
// Added the correct AndroidX import
import androidx.annotation.Nullable;

import java.util.Calendar;
import java.util.Collections;
import java.util.List;

public class TimetableData {

    private static final String TAG = "TimetableData";
    private static final int ALARM_REQUEST_CODE = 100;

    // ... (TimetableEvent class remains identical to your previous version)
    // Data class for a single event (class start, class end)
    public static class TimetableEvent implements Comparable<TimetableEvent> {
        public int dayOfWeek; // Calendar.MONDAY, Calendar.TUESDAY, etc.
        public int hour;
        public int minute;
        public int targetMode; // AudioManager.RINGER_MODE_SILENT, _VIBRATE, or _NORMAL
        public String eventName;

        // Public constructor for GSON
        public TimetableEvent() { }

        public TimetableEvent(int day, int h, int m, int mode, String name) {
            this.dayOfWeek = day;
            this.hour = h;
            this.minute = m;
            this.targetMode = mode;
            this.eventName = name;
        }

        // Helper to get the time in "minutes since Monday morning" for easy sorting
        public int getMinutesSinceWeekStart() {
            // Adjust day to be 0 (Monday) to 6 (Sunday)
            int adjustedDay = (dayOfWeek == Calendar.SUNDAY) ? 6 : dayOfWeek - Calendar.MONDAY;
            return (adjustedDay * 24 * 60) + (hour * 60) + minute;
        }

        @Override
        public int compareTo(TimetableEvent other) {
            return Integer.compare(this.getMinutesSinceWeekStart(), other.getMinutesSinceWeekStart());
        }

        public Calendar getNextOccurrence(Calendar from) {
            Calendar eventTime = (Calendar) from.clone();
            eventTime.set(Calendar.DAY_OF_WEEK, dayOfWeek);
            eventTime.set(Calendar.HOUR_OF_DAY, hour);
            eventTime.set(Calendar.MINUTE, minute);
            eventTime.set(Calendar.SECOND, 0);
            eventTime.set(Calendar.MILLISECOND, 0);

            // If this time has already passed *today*, set it for the same time *next week*
            if (eventTime.before(from)) {
                eventTime.add(Calendar.WEEK_OF_YEAR, 1);
            }
            return eventTime;
        }
    }

    public static List<TimetableEvent> getTimetable(Context context) {
        List<TimetableEvent> events = EventStorage.loadEvents(context);
        Collections.sort(events);
        return events;
    }

    public static TimetableEvent findNextEvent(Context context) {
        Calendar now = Calendar.getInstance();
        List<TimetableEvent> timetable = getTimetable(context);
        TimetableEvent nextEvent = null;
        Calendar nextEventTime = null;

        for (TimetableEvent event : timetable) {
            Calendar eventOccurrence = event.getNextOccurrence(now);
            if (nextEvent == null || eventOccurrence.before(nextEventTime)) {
                nextEvent = event;
                nextEventTime = eventOccurrence;
            }
        }
        return nextEvent;
    }

    /**
     * This is the core scheduling function.
     * It finds the next event and tells AlarmManager to wake up our app at that exact time.
     */
    public static String scheduleNextAlarm(Context context) {
        // **NEW FEATURE CHECK**
        // First, check if the master switch is on.
        if (!EventStorage.isServiceEnabled(context)) {
            Log.d(TAG, "Scheduler is disabled by user. Cancelling alarms.");
            cancelAllAlarms(context); // Ensure no alarms are set
            return "Scheduler is disabled.";
        }

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

        // 1. Find the next event from our list
        TimetableEvent nextEvent = findNextEvent(context);
        if (nextEvent == null) {
            Log.w(TAG, "No events in timetable. Scheduler stopping.");
            return "No timetable events found.";
        }

        // 2. Calculate its next occurrence time
        Calendar nextEventTime = nextEvent.getNextOccurrence(Calendar.getInstance());
        long triggerTimeMillis = nextEventTime.getTimeInMillis();

        // 3. Create an Intent for our BroadcastReceiver
        PendingIntent pendingIntent = createAlarmPendingIntent(context, nextEvent);

        // 4. Check for permission
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                Log.e(TAG, "Cannot schedule exact alarms! Permission not granted.");
                return "Error: Permission to schedule exact alarms is not granted.";
            }
        }

        // 5. Set the exact alarm
        try {
            alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTimeMillis,
                    pendingIntent
            );

            String status = "Next Alarm: " + nextEvent.eventName + " at " + nextEventTime.getTime().toString();
            Log.d(TAG, status);
            return status;

        } catch (SecurityException se) {
            Log.e(TAG, "SecurityException while setting alarm.", se);
            return "Error: Security exception. Check permissions.";
        }
    }

    /**
     * **NEW METHOD**
     * Creates the PendingIntent used to set and cancel alarms.
     * Extracts the data for the intent.
     */
    // --- FIX ---
    // Replaced @javax.annotation.Nullable with @androidx.annotation.Nullable
    private static PendingIntent createAlarmPendingIntent(Context context, @Nullable TimetableEvent event) {
        Intent intent = new Intent(context, RingerModeReceiver.class);
        if (event != null) {
            // Only add extras if we are setting an alarm
            intent.putExtra("TARGET_MODE", event.targetMode);
            intent.putExtra("EVENT_NAME", event.eventName);
        }

        return PendingIntent.getBroadcast(
                context,
                ALARM_REQUEST_CODE, // Must be a consistent request code
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    /**
     * ***************************************************************
     *
     * THIS IS THE MISSING METHOD THAT IS CAUSING THE ERROR
     *
     * ***************************************************************
     * Cancels any previously scheduled alarm.
     */
    public static void cancelAllAlarms(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        // Create an intent that *matches* the one used to set the alarm
        PendingIntent pendingIntent = createAlarmPendingIntent(context, null);
        alarmManager.cancel(pendingIntent);
        Log.d(TAG, "All alarms cancelled.");
    }
}