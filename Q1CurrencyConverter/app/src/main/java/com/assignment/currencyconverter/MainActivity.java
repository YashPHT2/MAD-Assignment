package com.assignment.currencyconverter;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.assignment.currencyconverter.databinding.ActivityMainBinding;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "currency_converter_preferences";
    private static final String KEY_LAST_AMOUNT = "last_amount";
    private static final String KEY_FROM_INDEX = "from_index";
    private static final String KEY_TO_INDEX = "to_index";

    private static final Map<String, BigDecimal> USD_RATES = new LinkedHashMap<>();

    static {
        USD_RATES.put("USD", new BigDecimal("1.00"));
        USD_RATES.put("INR", new BigDecimal("83.15"));
        USD_RATES.put("JPY", new BigDecimal("151.60"));
        USD_RATES.put("EUR", new BigDecimal("0.92"));
    }

    private final DecimalFormat amountFormat = new DecimalFormat("#,##0.00",
            DecimalFormatSymbols.getInstance(Locale.US));
    private final DecimalFormat rateFormat = new DecimalFormat("#,##0.####",
            DecimalFormatSymbols.getInstance(Locale.US));

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemePreferenceManager.applyStoredTheme(this);
        super.onCreate(savedInstanceState);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setupCurrencySpinners();
        setupListeners();
        restoreSavedState();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateThemeSummary();
        if (!getTrimmedAmount().isEmpty()) {
            convertCurrency();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        saveUiState();
    }

    private void setupCurrencySpinners() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this,
                R.array.supported_currencies,
                android.R.layout.simple_spinner_item
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.fromCurrencySpinner.setAdapter(adapter);
        binding.toCurrencySpinner.setAdapter(adapter);
        binding.fromCurrencySpinner.setSelection(0);
        binding.toCurrencySpinner.setSelection(1);
    }

    private void setupListeners() {
        binding.convertButton.setOnClickListener(view -> convertCurrency());

        binding.swapButton.setOnClickListener(view -> {
            int fromIndex = binding.fromCurrencySpinner.getSelectedItemPosition();
            int toIndex = binding.toCurrencySpinner.getSelectedItemPosition();
            binding.fromCurrencySpinner.setSelection(toIndex);
            binding.toCurrencySpinner.setSelection(fromIndex);
            if (!getTrimmedAmount().isEmpty()) {
                convertCurrency();
            }
        });

        binding.settingsButton.setOnClickListener(view ->
                startActivity(new Intent(this, SettingsActivity.class)));

        AdapterView.OnItemSelectedListener listener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (!getTrimmedAmount().isEmpty()) {
                    convertCurrency();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };

        binding.fromCurrencySpinner.setOnItemSelectedListener(listener);
        binding.toCurrencySpinner.setOnItemSelectedListener(listener);
    }

    private void convertCurrency() {
        String rawAmount = getTrimmedAmount();
        if (rawAmount.isEmpty()) {
            binding.amountLayout.setError(getString(R.string.error_empty_amount));
            binding.resultText.setText(getString(R.string.default_result_value));
            binding.rateInfoText.setText(getString(R.string.default_rate_message));
            return;
        }

        BigDecimal inputAmount;
        try {
            inputAmount = new BigDecimal(rawAmount);
        } catch (NumberFormatException exception) {
            binding.amountLayout.setError(getString(R.string.error_invalid_amount));
            return;
        }

        if (inputAmount.compareTo(BigDecimal.ZERO) < 0) {
            binding.amountLayout.setError(getString(R.string.error_negative_amount));
            return;
        }

        binding.amountLayout.setError(null);

        String fromCurrency = binding.fromCurrencySpinner.getSelectedItem().toString();
        String toCurrency = binding.toCurrencySpinner.getSelectedItem().toString();

        BigDecimal fromRate = USD_RATES.get(fromCurrency);
        BigDecimal toRate = USD_RATES.get(toCurrency);

        // Convert the entered amount to USD first, then into the target currency.
        BigDecimal amountInUsd = inputAmount.divide(fromRate, 6, RoundingMode.HALF_UP);
        BigDecimal convertedAmount = amountInUsd.multiply(toRate);
        BigDecimal unitRate = BigDecimal.ONE
                .divide(fromRate, 6, RoundingMode.HALF_UP)
                .multiply(toRate)
                .setScale(4, RoundingMode.HALF_UP);

        binding.resultText.setText(getString(
                R.string.result_value_format,
                amountFormat.format(convertedAmount),
                toCurrency
        ));
        binding.rateInfoText.setText(getString(
                R.string.exchange_rate_format,
                fromCurrency,
                rateFormat.format(unitRate),
                toCurrency
        ));
    }

    private void updateThemeSummary() {
        int messageRes = ThemePreferenceManager.isDarkModeEnabled(this)
                ? R.string.theme_summary_dark
                : R.string.theme_summary_light;
        binding.themeSummaryText.setText(messageRes);
    }

    private String getTrimmedAmount() {
        return binding.amountInput.getText() == null
                ? ""
                : binding.amountInput.getText().toString().trim();
    }

    private void saveUiState() {
        SharedPreferences preferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        preferences.edit()
                .putString(KEY_LAST_AMOUNT, getTrimmedAmount())
                .putInt(KEY_FROM_INDEX, binding.fromCurrencySpinner.getSelectedItemPosition())
                .putInt(KEY_TO_INDEX, binding.toCurrencySpinner.getSelectedItemPosition())
                .apply();
    }

    private void restoreSavedState() {
        SharedPreferences preferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        binding.amountInput.setText(preferences.getString(KEY_LAST_AMOUNT, ""));
        binding.fromCurrencySpinner.setSelection(preferences.getInt(KEY_FROM_INDEX, 0));
        binding.toCurrencySpinner.setSelection(preferences.getInt(KEY_TO_INDEX, 1));

        if (!getTrimmedAmount().isEmpty()) {
            convertCurrency();
        }
    }
}
