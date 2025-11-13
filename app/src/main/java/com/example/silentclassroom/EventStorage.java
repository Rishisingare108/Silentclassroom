package com.example.silentclassroom;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class EventStorage {

    private static final String PREFS_NAME = "SilentAppPrefs";
    private static final String EVENTS_KEY = "TimetableEvents";
    private static final String SERVICE_ENABLED_KEY = "ServiceEnabled"; // **NEW**
    private static final String TAG = "EventStorage";

    private static final Gson gson = new Gson();

    /**
     * Saves the user's list of events to SharedPreferences.
     */
    public static void saveEvents(Context context, List<TimetableData.TimetableEvent> events) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        String json = gson.toJson(events);
        editor.putString(EVENTS_KEY, json);
        editor.apply();
        Log.d(TAG, "Events saved!");
    }

    /**
     * Loads the list of events from SharedPreferences.
     * If no events are found, it creates and saves a default list.
     */
    public static List<TimetableData.TimetableEvent> loadEvents(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String json = prefs.getString(EVENTS_KEY, null);

        if (json == null || json.isEmpty()) {
            Log.d(TAG, "No events found, creating default list.");
            List<TimetableData.TimetableEvent> defaultEvents = createDefaultTimetable();
            saveEvents(context, defaultEvents); // Save the defaults for next time
            return defaultEvents;
        }

        Type type = new TypeToken<ArrayList<TimetableData.TimetableEvent>>() {}.getType();
        List<TimetableData.TimetableEvent> events = gson.fromJson(json, type);
        Log.d(TAG, "Loaded " + events.size() + " events from storage.");
        return events;
    }

    /**
     * Creates a default timetable for the first time the app is run.
     */
    private static List<TimetableData.TimetableEvent> createDefaultTimetable() {
        List<TimetableData.TimetableEvent> events = new ArrayList<>();
        // === MONDAY ===
        events.add(new TimetableData.TimetableEvent(Calendar.MONDAY, 9, 0, AudioManager.RINGER_MODE_SILENT, "Math Start"));
        events.add(new TimetableData.TimetableEvent(Calendar.MONDAY, 9, 50, AudioManager.RINGER_MODE_NORMAL, "Math End"));
        // === TUESDAY ===
        events.add(new TimetableData.TimetableEvent(Calendar.TUESDAY, 10, 0, AudioManager.RINGER_MODE_VIBRATE, "Science Start"));
        events.add(new TimetableData.TimetableEvent(Calendar.TUESDAY, 11, 30, AudioManager.RINGER_MODE_NORMAL, "Science End"));
        return events;
    }

    // --- **NEW METHODS for Enable/Disable switch** ---

    /**
     * Saves the state of the master service switch.
     */
    public static void setServiceEnabled(Context context, boolean isEnabled) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean(SERVICE_ENABLED_KEY, isEnabled);
        editor.apply();
    }

    /**
     * Checks if the master service switch is enabled.
     * Defaults to 'true' (enabled) the first time.
     */
    public static boolean isServiceEnabled(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean(SERVICE_ENABLED_KEY, true); // Default to true
    }
}