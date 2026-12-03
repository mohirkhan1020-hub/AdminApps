package com.example.adminapp.fragments;

import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.adminapp.R;
import com.example.adminapp.models.ScheduleRule;
import com.example.adminapp.utils.CircularSliderView;
import com.example.adminapp.utils.FirebaseHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TimeLimitFragment extends Fragment {

    private static final String ARG_ID = "arg_id";
    private String deviceId = "";

    private CircularSliderView circularSlider;
    private TextView tvLimitMinutes;
    private MaterialButton btnSleepStart, btnSleepEnd;
    private SwitchMaterial switchGuardSettings, switchGuardPlayStore, switchAutoLockNew;
    private String sleepStart = "22:00";
    private String sleepEnd = "07:00";
    private List<ScheduleRule> existingSchedules = new ArrayList<>();

    public static TimeLimitFragment newInstance(String deviceId) {
        TimeLimitFragment f = new TimeLimitFragment();
        Bundle b = new Bundle();
        b.putString(ARG_ID, deviceId);
        f.setArguments(b);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_time_limit, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (getArguments() != null) deviceId = getArguments().getString(ARG_ID, "");

        circularSlider = view.findViewById(R.id.circularSlider);
        tvLimitMinutes = view.findViewById(R.id.tvLimitMinutes);
        btnSleepStart = view.findViewById(R.id.btnSleepStart);
        btnSleepEnd = view.findViewById(R.id.btnSleepEnd);
        MaterialButton btnSave = view.findViewById(R.id.btnSaveTimeLimit);

        switchGuardSettings = view.findViewById(R.id.switchGuardSettings);
        switchGuardPlayStore = view.findViewById(R.id.switchGuardPlayStore);
        switchAutoLockNew = view.findViewById(R.id.switchAutoLockNew);
        MaterialButton btnSaveTamperGuard = view.findViewById(R.id.btnSaveTamperGuard);

        circularSlider.setOnProgressChangeListener(this::updateMinutesLabel);
        updateMinutesLabel(circularSlider.getMinutes());

        FirebaseHelper firebaseHelper = new FirebaseHelper(requireContext());
        firebaseHelper.fetchSettings(deviceId, (limitMin, start, end, pin) -> {
            if (!isAdded()) return;
            circularSlider.setMinutes(limitMin);
            sleepStart = start;
            sleepEnd = end;
            btnSleepStart.setText(sleepStart);
            btnSleepEnd.setText(sleepEnd);
        });

        firebaseHelper.fetchProScheduleAndTamper(deviceId, (schedules, guardSettings, guardPlayStore, autoLockNew) -> {
            if (!isAdded()) return;
            existingSchedules = schedules != null ? schedules : new ArrayList<>();
            switchGuardSettings.setChecked(guardSettings);
            switchGuardPlayStore.setChecked(guardPlayStore);
            switchAutoLockNew.setChecked(autoLockNew);
        });

        btnSleepStart.setOnClickListener(v -> pickTime(sleepStart, picked -> {
            sleepStart = picked;
            btnSleepStart.setText(sleepStart);
        }));

        btnSleepEnd.setOnClickListener(v -> pickTime(sleepEnd, picked -> {
            sleepEnd = picked;
            btnSleepEnd.setText(sleepEnd);
        }));

        btnSave.setOnClickListener(v -> {
            int mins = circularSlider.getMinutes();
            firebaseHelper.saveTimeLimitAndSchedule(deviceId, mins, sleepStart, sleepEnd, (ok, msg) -> {
                if (isAdded()) {
                    Toast.makeText(requireContext(),
                            ok ? getString(R.string.msg_schedule_saved) : msg,
                            Toast.LENGTH_SHORT).show();
                }
            });
        });

        btnSaveTamperGuard.setOnClickListener(v ->
                firebaseHelper.saveSchedulesAndTamper(
                        deviceId,
                        existingSchedules,
                        switchGuardSettings.isChecked(),
                        switchGuardPlayStore.isChecked(),
                        switchAutoLockNew.isChecked(),
                        (ok, msg) -> {
                            if (isAdded()) {
                                Toast.makeText(requireContext(),
                                        ok ? "Security settings saved!" : msg,
                                        Toast.LENGTH_SHORT).show();
                            }
                        }
                ));
    }

    private void updateMinutesLabel(int mins) {
        tvLimitMinutes.setText(mins == 0
                ? getString(R.string.unlimited_label)
                : getString(R.string.minutes_unit, mins));
    }

    private interface TimeCallback { void onPicked(String hhmm); }

    private void pickTime(String current, TimeCallback cb) {
        int h = 22, m = 0;
        try {
            String[] parts = current.split(":");
            h = Integer.parseInt(parts[0]);
            m = Integer.parseInt(parts[1]);
        } catch (Exception ignored) {}

        new TimePickerDialog(requireContext(), (tp, hourOfDay, minute) ->
                cb.onPicked(String.format(Locale.US, "%02d:%02d", hourOfDay, minute)),
                h, m, true).show();
    }
}
