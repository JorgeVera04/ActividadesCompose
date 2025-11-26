package edu.itvo.proximidad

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
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {

    private lateinit var sensorManager: SensorManager
    private var proximitySensor: Sensor? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        proximitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)

        setContent {
            MaterialTheme {
                ProximityScreen(sensorManager, proximitySensor)
            }
        }
    }
}

@Composable
fun ProximityScreen(sensorManager: SensorManager, proximitySensor: Sensor?) {

    var isNear by remember { mutableStateOf(false) }

    val sensorListener = remember {
        object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event?.let {
                    isNear = it.values[0] < proximitySensor!!.maximumRange
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
    }

    // Registramos y desregistramos el sensor
    DisposableEffect(proximitySensor) {
        proximitySensor?.let {
            sensorManager.registerListener(sensorListener, it, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose {
            sensorManager.unregisterListener(sensorListener)
        }
    }

    // Cambiamos la UI según cercanía
    val backgroundColor = if (isNear) Color.Black else Color.White
    val textColor = if (isNear) Color.White else Color.Black
    val displayText = if (isNear) "Objeto cerca: Modo ahorro" else "Pantalla normal"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .padding(16.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(displayText, fontSize = 24.sp, color = textColor)
    }
}
