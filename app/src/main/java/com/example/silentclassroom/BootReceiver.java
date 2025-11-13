package com.example.silentclassroom;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/**
 * This BroadcastReceiver is triggered when the phone finishes booting.
 * Its only job is to re-schedule the next alarm, ensuring the app
 * continues to work even after a restart.
 */
public class BootReceiver extends BroadcastReceiver {

    private static final String TAG = "BootReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            Log.d(TAG, "Phone has booted. Rescheduling alarm...");
            // We just need to kick off the scheduler again.
            // It will check if the service is enabled and schedule the next event.
            TimetableData.scheduleNextAlarm(context);
        }
    }
}