package com.assignment.currencyconverter;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.assignment.currencyconverter.databinding.ActivitySettingsBinding;

public class SettingsActivity extends AppCompatActivity {

    private ActivitySettingsBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemePreferenceManager.applyStoredTheme(this);
        super.onCreate(savedInstanceState);

        binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        boolean isDarkModeEnabled = ThemePreferenceManager.isDarkModeEnabled(this);
        binding.themeSwitch.setChecked(isDarkModeEnabled);
        updateDescription(isDarkModeEnabled);

        binding.themeSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            updateDescription(isChecked);
            ThemePreferenceManager.setDarkModeEnabled(this, isChecked);
        });

        binding.backButton.setOnClickListener(view -> finish());
    }

    private void updateDescription(boolean darkModeEnabled) {
        binding.themeDescription.setText(
                darkModeEnabled
                        ? R.string.settings_dark_mode_enabled
                        : R.string.settings_light_mode_enabled
        );
    }
}
