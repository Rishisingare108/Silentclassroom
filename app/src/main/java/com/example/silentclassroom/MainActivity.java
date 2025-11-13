package com.example.silentclassroom;

import android.app.AlarmManager;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.switchmaterial.SwitchMaterial; // **NEW IMPORT**

public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_DND = 101;
    private static final int REQUEST_EXACT_ALARM = 102;

    private TextView statusTextView;
    private Button permissionButton;
    private Button manageTimetableButton;
    private SwitchMaterial serviceEnabledSwitch; // **NEW**
    private View mainControlsView; // **NEW**

    private NotificationManager notificationManager;
    private AlarmManager alarmManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusTextView = findViewById(R.id.status_text);
        permissionButton = findViewById(R.id.permission_button);
        manageTimetableButton = findViewById(R.id.manage_timetable_button);
        serviceEnabledSwitch = findViewById(R.id.service_enabled_switch); // **NEW**
        mainControlsView = findViewById(R.id.main_controls_card); // **NEW**

        notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);

        // Load the saved state of the switch
        boolean isServiceEnabled = EventStorage.isServiceEnabled(this);
        serviceEnabledSwitch.setChecked(isServiceEnabled);

        // **NEW** Add listener for the switch
        serviceEnabledSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            EventStorage.setServiceEnabled(this, isChecked);
            if (isChecked) {
                // If turned on, schedule the next alarm
                startScheduler();
                Toast.makeText(this, "Scheduler Enabled", Toast.LENGTH_SHORT).show();
            } else {
                // If turned off, cancel all alarms
                TimetableData.cancelAllAlarms(this);
                statusTextView.setText("Scheduler is disabled.");
                Toast.makeText(this, "Scheduler Disabled", Toast.LENGTH_SHORT).show();
            }
        });

        // Set listener for the timetable button
        manageTimetableButton.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ManageTimetableActivity.class);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Check permissions and update UI every time the user comes back
        checkAndRequestPermissions();
    }

    private void checkAndRequestPermissions() {
        // --- Check 1: Do Not Disturb Permission ---
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!notificationManager.isNotificationPolicyAccessGranted()) {
                statusTextView.setText("Please grant 'Do Not Disturb' access to allow the app to change ringer modes.");
                permissionButton.setText("Grant DND Access");
                permissionButton.setVisibility(View.VISIBLE);
                mainControlsView.setVisibility(View.GONE); // Hide main controls
                permissionButton.setOnClickListener(v -> {
                    Intent intent = new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);
                    startActivityForResult(intent, REQUEST_DND);
                });
                return; // Stop checking
            }
        }

        // --- Check 2: Schedule Exact Alarm Permission (Android 12+) ---
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                statusTextView.setText("Please grant 'Alarms & Reminders' permission to schedule class changes.");
                permissionButton.setText("Grant Alarm Access");
                permissionButton.setVisibility(View.VISIBLE);
                mainControlsView.setVisibility(View.GONE); // Hide main controls
                permissionButton.setOnClickListener(v -> {
                    Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                    startActivityForResult(intent, REQUEST_EXACT_ALARM);
                });
                return; // Stop checking
            }
        }

        // --- All Permissions Granted! ---
        permissionButton.setVisibility(View.GONE);
        mainControlsView.setVisibility(View.VISIBLE); // Show main controls
        startScheduler(); // This will now respect the switch state
    }

    /**
     * This function kicks off the *first* alarm.
     * It will now check the switch state internally.
     */
    private void startScheduler() {
        // scheduleNextAlarm() now handles the switch state,
        // so we just call it.
        String status = TimetableData.scheduleNextAlarm(this);
        statusTextView.setText(status);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_DND || requestCode == REQUEST_EXACT_ALARM) {
            // Let the onResume() handle the re-check
        }
    }
}