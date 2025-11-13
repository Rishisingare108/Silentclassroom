package com.example.silentclassroom;

import android.app.TimePickerDialog;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.floatingactionbutton.FloatingActionButton; // **NEW**

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ManageTimetableActivity extends AppCompatActivity {

    private ListView eventListView;
    private FloatingActionButton addEventFab; // **MODIFIED**
    private List<TimetableData.TimetableEvent> eventList;
    private EventAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_timetable);

        eventListView = findViewById(R.id.event_list_view);
        addEventFab = findViewById(R.id.add_event_fab); // **MODIFIED**

        eventList = EventStorage.loadEvents(this);

        adapter = new EventAdapter(this, eventList);
        eventListView.setAdapter(adapter);

        // Show "Add" dialog when FAB is clicked
        addEventFab.setOnClickListener(v -> showAddEditEventDialog(null, -1));

        // **NEW** Show "Edit" dialog on regular item click
        eventListView.setOnItemClickListener((parent, view, position, id) -> {
            TimetableData.TimetableEvent eventToEdit = eventList.get(position);
            showAddEditEventDialog(eventToEdit, position);
        });

        // Show "Delete" dialog on long click
        eventListView.setOnItemLongClickListener((parent, view, position, id) -> {
            new AlertDialog.Builder(this)
                    .setTitle("Delete Event")
                    .setMessage("Are you sure you want to delete this event?")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        eventList.remove(position);
                        adapter.notifyDataSetChanged();
                        saveAndReschedule();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            return true;
        });
    }

    /**
     * **MODIFIED**
     * This single method now handles both ADDING and EDITING events.
     * @param eventToEdit The event to edit, or null if adding a new event.
     * @param position The position of the event being edited, or -1 if adding.
     */
    private void showAddEditEventDialog(@Nullable final TimetableData.TimetableEvent eventToEdit, final int position) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        LayoutInflater inflater = this.getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_add_event, null);
        builder.setView(dialogView);

        final EditText eventName = dialogView.findViewById(R.id.edit_event_name);
        final Spinner daySpinner = dialogView.findViewById(R.id.spinner_day);
        final Button timeButton = dialogView.findViewById(R.id.button_time);
        final Spinner modeSpinner = dialogView.findViewById(R.id.spinner_mode);

        // Setup Day spinner
        ArrayAdapter<String> dayAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item,
                new String[]{"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"});
        dayAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        daySpinner.setAdapter(dayAdapter);

        // Setup Mode spinner
        ArrayAdapter<String> modeAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item,
                new String[]{"Silent", "Vibrate", "Normal"});
        modeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        modeSpinner.setAdapter(modeAdapter);

        final int[] selectedHour = new int[1];
        final int[] selectedMinute = new int[1];

        // This block determines if we are ADDING or EDITING
        if (eventToEdit != null) {
            // EDITING mode: Pre-fill dialog with existing event data
            builder.setTitle("Edit Event");
            eventName.setText(eventToEdit.eventName);
            daySpinner.setSelection(eventToEdit.dayOfWeek - Calendar.MONDAY); // Assumes MONDAY=2
            selectedHour[0] = eventToEdit.hour;
            selectedMinute[0] = eventToEdit.minute;
            switch (eventToEdit.targetMode) {
                case AudioManager.RINGER_MODE_SILENT: modeSpinner.setSelection(0); break;
                case AudioManager.RINGER_MODE_VIBRATE: modeSpinner.setSelection(1); break;
                case AudioManager.RINGER_MODE_NORMAL: modeSpinner.setSelection(2); break;
            }
        } else {
            // ADDING mode: Set defaults
            builder.setTitle("Add New Event");
            Calendar now = Calendar.getInstance();
            selectedHour[0] = now.get(Calendar.HOUR_OF_DAY);
            selectedMinute[0] = now.get(Calendar.MINUTE);
            daySpinner.setSelection(now.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY); // Pre-select today
        }

        // Set time button text and listener
        timeButton.setText(String.format(Locale.US, "%02d:%02d", selectedHour[0], selectedMinute[0]));
        timeButton.setOnClickListener(v -> {
            TimePickerDialog timePicker = new TimePickerDialog(this, (view, hourOfDay, minute) -> {
                selectedHour[0] = hourOfDay;
                selectedMinute[0] = minute;
                timeButton.setText(String.format(Locale.US, "%02d:%02d", selectedHour[0], selectedMinute[0]));
            }, selectedHour[0], selectedMinute[0], true);
            timePicker.show();
        });

        builder.setPositiveButton(eventToEdit != null ? "Save" : "Add", (dialog, which) -> {
            String name = eventName.getText().toString();
            // Calendar.MONDAY is 2, so position 0 (Monday) + 2 = 2
            int day = daySpinner.getSelectedItemPosition() + Calendar.MONDAY;
            int hour = selectedHour[0];
            int minute = selectedMinute[0];

            int mode = AudioManager.RINGER_MODE_NORMAL;
            switch (modeSpinner.getSelectedItemPosition()) {
                case 0: mode = AudioManager.RINGER_MODE_SILENT; break;
                case 1: mode = AudioManager.RINGER_MODE_VIBRATE; break;
            }

            if(name.isEmpty()) name = "New Event";

            TimetableData.TimetableEvent newEvent = new TimetableData.TimetableEvent(day, hour, minute, mode, name);

            if (position != -1) {
                // We are in EDIT mode, replace the old event
                eventList.set(position, newEvent);
            } else {
                // We are in ADD mode, add the new event
                eventList.add(newEvent);
            }

            adapter.notifyDataSetChanged();
            saveAndReschedule();
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void saveAndReschedule() {
        EventStorage.saveEvents(this, eventList);
        String status = TimetableData.scheduleNextAlarm(this);
        Toast.makeText(this, "Timetable saved. " + status, Toast.LENGTH_LONG).show();
    }

    /**
     * **MODIFIED**
     * The adapter is updated to support the new list_item_event.xml layout
     * with the colored mode indicator.
     */
    private static class EventAdapter extends ArrayAdapter<TimetableData.TimetableEvent> {
        public EventAdapter(Context context, List<TimetableData.TimetableEvent> events) {
            super(context, 0, events);
        }

        @NonNull
        @Override
        public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
            TimetableData.TimetableEvent event = getItem(position);
            if (convertView == null) {
                convertView = LayoutInflater.from(getContext()).inflate(R.layout.list_item_event, parent, false);
            }

            TextView eventName = convertView.findViewById(R.id.item_event_name);
            TextView eventTime = convertView.findViewById(R.id.item_event_time);
            TextView eventModeText = convertView.findViewById(R.id.item_event_mode_text);
            View modeIndicator = convertView.findViewById(R.id.mode_indicator);

            eventName.setText(event.eventName);
            eventTime.setText(String.format(Locale.US, "%s at %02d:%02d",
                    getDayString(event.dayOfWeek), event.hour, event.minute));

            // Get the drawable shape
            GradientDrawable indicatorDrawable = (GradientDrawable) modeIndicator.getBackground();

            // Set text and color based on the mode
            switch (event.targetMode) {
                case AudioManager.RINGER_MODE_SILENT:
                    eventModeText.setText("SILENT");
                    indicatorDrawable.setColor(ContextCompat.getColor(getContext(), R.color.mode_silent));
                    break;
                case AudioManager.RINGER_MODE_VIBRATE:
                    eventModeText.setText("VIBRATE");
                    indicatorDrawable.setColor(ContextCompat.getColor(getContext(), R.color.mode_vibrate));
                    break;
                case AudioManager.RINGER_MODE_NORMAL:
                default:
                    eventModeText.setText("NORMAL");
                    indicatorDrawable.setColor(ContextCompat.getColor(getContext(), R.color.mode_normal));
                    break;
            }

            return convertView;
        }

        private String getDayString(int day) {
            switch (day) {
                case Calendar.MONDAY: return "Mon";
                case Calendar.TUESDAY: return "Tue";
                case Calendar.WEDNESDAY: return "Wed";
                case Calendar.THURSDAY: return "Thu";
                case Calendar.FRIDAY: return "Fri";
                case Calendar.SATURDAY: return "Sat";
                case Calendar.SUNDAY: return "Sun";
                default: return "Day";
            }
        }
    }
}