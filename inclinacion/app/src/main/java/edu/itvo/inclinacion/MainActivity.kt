package edu.itvo.inclinacion

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        setContent {
            MaterialTheme {
                TiltColorScreen(sensorManager, accelerometer)
            }
        }
    }
}

@Composable
fun TiltColorScreen(sensorManager: SensorManager, accelerometer: Sensor?) {

    var x by remember { mutableStateOf(0f) }
    var y by remember { mutableStateOf(0f) }

    val sensorListener = remember {
        object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event?.let {
                    x = it.values[0]
                    y = it.values[1]
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
    }

    // Registramos y desregistramos el sensor con DisposableEffect
    DisposableEffect(accelerometer) {
        accelerometer?.let {
            sensorManager.registerListener(sensorListener, it, SensorManager.SENSOR_DELAY_UI)
        }

        onDispose {
            sensorManager.unregisterListener(sensorListener)
        }
    }

    // Lógica para color de fondo según inclinación
    val backgroundColor = when {
        x > 5 -> Color.Red        // inclinación a la derecha
        x < -5 -> Color.Blue      // inclinación a la izquierda
        y > 5 -> Color.Green      // inclinación hacia atrás
        y < -5 -> Color.Yellow    // inclinación hacia adelante
        else -> Color.White       // plano
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .padding(16.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("Inclinación del teléfono", style = MaterialTheme.typography.titleLarge, color = Color.Black)
        Spacer(Modifier.height(16.dp))
        Text("X: ${"%.2f".format(x)}", color = Color.Black)
        Text("Y: ${"%.2f".format(y)}", color = Color.Black)
    }
}
