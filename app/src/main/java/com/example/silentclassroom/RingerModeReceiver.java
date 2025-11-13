package com.example.silentclassroom;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.util.Log;
import android.widget.Toast;

public class RingerModeReceiver extends BroadcastReceiver {

    private static final String TAG = "RingerModeReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        Log.d(TAG, "Alarm received!");

        // 1. Get the data from the intent (set by TimetableData.scheduleNextAlarm)
        int targetMode = intent.getIntExtra("TARGET_MODE", AudioManager.RINGER_MODE_NORMAL);
        String eventName = intent.getStringExtra("EVENT_NAME");

        AudioManager audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);

        try {
            // 2. *** CHANGE THE RINGER MODE ***
            audioManager.setRingerMode(targetMode);

            String modeStr = (targetMode == AudioManager.RINGER_MODE_SILENT) ? "SILENT"
                    : (targetMode == AudioManager.RINGER_MODE_VIBRATE) ? "VIBRATE" : "NORMAL";
            Log.d(TAG, "Set ringer mode to " + modeStr + " for event: " + eventName);
            Toast.makeText(context, eventName + ": Setting mode to " + modeStr, Toast.LENGTH_SHORT).show();

        } catch (SecurityException e) {
            Log.e(TAG, "Could not set ringer mode. DND Permission likely missing.");
            Toast.makeText(context, "Error: Check 'Do Not Disturb' permission.", Toast.LENGTH_LONG).show();
        }

        // 3. *** SCHEDULE THE *NEXT* ALARM ***
        // This creates a chain reaction. This alarm is finished, so we schedule
        // the next one in the timetable.
        TimetableData.scheduleNextAlarm(context);
    }
}