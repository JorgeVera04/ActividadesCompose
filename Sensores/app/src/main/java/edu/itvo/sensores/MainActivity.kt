package edu.itvo.sensores

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.*
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            AmbientLightThemeApp()
        }
    }
}

@Composable
fun AmbientLightThemeApp() {
    val context = LocalContext.current
    val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    val lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

    var lightValue by remember { mutableStateOf(0f) }

    // Si hay poca luz, activar modo oscuro
    val isDark = lightValue < 10f

    val colorScheme =
        if (isDark) darkColorScheme()
        else lightColorScheme()

    MaterialTheme(colorScheme = colorScheme) {
        Surface(
            modifier = Modifier.fillMaxSize(),
        ) {
            LightSensorReader(
                lightSensor = lightSensor,
                sensorManager = sensorManager
            ) { lux ->
                lightValue = lux
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Intensidad de luz (lux):", fontSize = 22.sp)
                Text("${lightValue}", fontSize = 28.sp)

                Text(
                    if (isDark) "Modo Oscuro Activado"
                    else "Modo Claro Activado",
                    fontSize = 20.sp
                )
            }
        }
    }
}

@Composable
fun LightSensorReader(
    lightSensor: Sensor?,
    sensorManager: SensorManager,
    onValueChange: (Float) -> Unit
) {
    DisposableEffect(Unit) {

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event?.sensor?.type == Sensor.TYPE_LIGHT) {
                    onValueChange(event.values[0])
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        if (lightSensor != null) {
            sensorManager.registerListener(
                listener,
                lightSensor,
                SensorManager.SENSOR_DELAY_NORMAL
            )
        }

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }
}
