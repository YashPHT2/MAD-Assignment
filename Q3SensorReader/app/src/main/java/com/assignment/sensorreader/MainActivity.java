package com.assignment.sensorreader;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.assignment.sensorreader.databinding.ActivityMainBinding;

import java.util.Locale;

public class MainActivity extends AppCompatActivity implements SensorEventListener {

    private ActivityMainBinding binding;
    private SensorManager sensorManager;
    private Sensor accelerometer;
    private Sensor lightSensor;
    private Sensor proximitySensor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT);
        proximitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY);

        renderAvailabilityState();
    }

    @Override
    protected void onResume() {
        super.onResume();
        registerIfAvailable(accelerometer);
        registerIfAvailable(lightSensor);
        registerIfAvailable(proximitySensor);
    }

    @Override
    protected void onPause() {
        super.onPause();
        sensorManager.unregisterListener(this);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        int sensorType = event.sensor.getType();
        if (sensorType == Sensor.TYPE_ACCELEROMETER) {
            binding.accelXValue.setText(formatAxisValue("X", event.values[0]));
            binding.accelYValue.setText(formatAxisValue("Y", event.values[1]));
            binding.accelZValue.setText(formatAxisValue("Z", event.values[2]));
            binding.accelerometerStatusText.setText(R.string.sensor_status_live);
        } else if (sensorType == Sensor.TYPE_LIGHT) {
            binding.lightValue.setText(getString(
                    R.string.sensor_value_light,
                    String.format(Locale.US, "%.2f", event.values[0])
            ));
            binding.lightStatusText.setText(R.string.sensor_status_live);
        } else if (sensorType == Sensor.TYPE_PROXIMITY) {
            binding.proximityValue.setText(getString(
                    R.string.sensor_value_proximity,
                    String.format(Locale.US, "%.2f", event.values[0])
            ));
            binding.proximityStatusText.setText(R.string.sensor_status_live);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // The assignment only needs live values, so no extra handling is required here.
    }

    private void registerIfAvailable(Sensor sensor) {
        if (sensor != null) {
            sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI);
        }
    }

    private void renderAvailabilityState() {
        updateCardState(binding.accelerometerStatusText, accelerometer != null);
        updateCardState(binding.lightStatusText, lightSensor != null);
        updateCardState(binding.proximityStatusText, proximitySensor != null);

        if (accelerometer == null) {
            binding.accelXValue.setText(R.string.sensor_unavailable);
            binding.accelYValue.setText(R.string.sensor_unavailable);
            binding.accelZValue.setText(R.string.sensor_unavailable);
        }

        if (lightSensor == null) {
            binding.lightValue.setText(R.string.sensor_unavailable);
        }

        if (proximitySensor == null) {
            binding.proximityValue.setText(R.string.sensor_unavailable);
        }
    }

    private void updateCardState(@NonNull android.widget.TextView statusView, boolean available) {
        statusView.setText(available ? R.string.sensor_status_waiting : R.string.sensor_unavailable);
    }

    private String formatAxisValue(String axisLabel, float value) {
        return getString(
                R.string.sensor_value_axis,
                axisLabel,
                String.format(Locale.US, "%.2f", value)
        );
    }
}
