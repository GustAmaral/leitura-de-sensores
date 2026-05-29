
package com.example.leituradesensores;

import android.app.Activity;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Switch;
import android.widget.TextView;
import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    // Ação personalizada que o App B irá filtrar
    public static final String ACTION_CLASSIFICAR =
            "com.example.appa.ACTION_CLASSIFICAR";

    // Chaves para extras na Intent
    public static final String EXTRA_PROXIMIDADE = "proximidade";
    public static final String EXTRA_LUMINOSIDADE = "luminosidade";
    public static final String EXTRA_CLASS_LUZ = "classLuz";
    public static final String EXTRA_CLASS_PROX = "classProx";

    private SensorManager sensorManager;
    private Sensor sensorProximidade, sensorLuz;

    private float valorProximidade = 0f;
    private float valorLuminosidade = 0f;

    private Switch switchLanterna, switchVibracao;
    private TextView tvProximidade, tvLuminosidade;
    private Button btnClassificar;

    private LanternaHelper lanternaHelper;
    private MotorHelper motorHelper;

    // Launcher para receber resultado do App B
    private final ActivityResultLauncher<Intent> launcher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    new ActivityResultCallback<ActivityResult>() {
                        @Override
                        public void onActivityResult(ActivityResult result) {
                            if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                                Intent data = result.getData();
                                String classLuz  = data.getStringExtra(EXTRA_CLASS_LUZ);
                                String classProx = data.getStringExtra(EXTRA_CLASS_PROX);
                                aplicarClassificacoes(classLuz, classProx);
                            }
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        switchLanterna  = findViewById(R.id.switchLanterna);
        switchVibracao  = findViewById(R.id.switchVibracao);
        tvProximidade   = findViewById(R.id.tvProximidade);
        tvLuminosidade  = findViewById(R.id.tvLuminosidade);
        btnClassificar  = findViewById(R.id.btnClassificar);

        lanternaHelper = new LanternaHelper(this);
        motorHelper    = new MotorHelper(this);

        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        sensorProximidade = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY);
        sensorLuz         = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT);

        btnClassificar.setOnClickListener(v -> enviarParaAppB());
    }

    private final SensorEventListener sensorListener = new SensorEventListener() {
        @Override
        public void onSensorChanged(SensorEvent event) {
            if (event.sensor.getType() == Sensor.TYPE_PROXIMITY) {
                valorProximidade = event.values[0];
                tvProximidade.setText("Proximidade: " + valorProximidade + " cm");
            } else if (event.sensor.getType() == Sensor.TYPE_LIGHT) {
                valorLuminosidade = event.values[0];
                tvLuminosidade.setText("Luminosidade: " + valorLuminosidade + " lx");
            }
        }

        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {}
    };

    private void enviarParaAppB() {
        Intent intent = new Intent(ACTION_CLASSIFICAR);
        intent.putExtra(EXTRA_PROXIMIDADE, valorProximidade);
        intent.putExtra(EXTRA_LUMINOSIDADE, valorLuminosidade);
        launcher.launch(intent);
    }

    private void aplicarClassificacoes(String classLuz, String classProx) {
        // Lanterna
        if ("baixa".equals(classLuz)) {
            lanternaHelper.ligar();
            switchLanterna.setChecked(true);
        } else {
            lanternaHelper.desligar();
            switchLanterna.setChecked(false);
        }

        // Motor de vibração
        if ("distante".equals(classProx)) {
            motorHelper.iniciarVibracao();
            switchVibracao.setChecked(true);
        } else {
            motorHelper.pararVibracao();
            switchVibracao.setChecked(false);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        sensorManager.registerListener(sensorListener, sensorProximidade,
                SensorManager.SENSOR_DELAY_NORMAL);
        sensorManager.registerListener(sensorListener, sensorLuz,
                SensorManager.SENSOR_DELAY_NORMAL);
    }

    @Override
    protected void onPause() {
        super.onPause();
        sensorManager.unregisterListener(sensorListener);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Ao fechar, sempre desativa lanterna e motor
        lanternaHelper.desligar();
        motorHelper.pararVibracao();
    }
}