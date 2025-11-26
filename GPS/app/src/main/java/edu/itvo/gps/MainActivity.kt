package edu.itvo.gps

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.*
import edu.itvo.sensores.ui.theme.SensoresTheme

class LocationActivity : ComponentActivity() {

    private lateinit var fusedClient: FusedLocationProviderClient

    // Launcher para permisos
    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            // No hacemos nada; Compose vuelve a verificar los permisos
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        fusedClient = LocationServices.getFusedLocationProviderClient(this)

        // Solicitar permisos al abrir
        requestLocationPermissions()

        setContent {
            LocationScreen(fusedClient)
        }
    }

    private fun requestLocationPermissions() {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }
}

@Composable
fun LocationScreen(fusedClient: FusedLocationProviderClient) {
    SensoresTheme {

        val context = LocalContext.current

        var lat by remember { mutableStateOf<Double?>(null) }
        var lon by remember { mutableStateOf<Double?>(null) }
        var status by remember { mutableStateOf("Esperando...") }

        fun loadLocation() {
            val fine = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

            val coarse = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

            if (!fine && !coarse) {
                status = "Permiso no concedido"
                return
            }

            fusedClient.lastLocation
                .addOnSuccessListener { location: Location? ->
                    if (location != null) {
                        lat = location.latitude
                        lon = location.longitude
                        status = "Ubicación actualizada"
                    } else {
                        status = "No se pudo obtener ubicación"
                    }
                }
                .addOnFailureListener {
                    status = "Error: ${it.message}"
                }
        }

        // Cargar ubicación al abrir
        LaunchedEffect(Unit) {
            loadLocation()
        }

        Surface(modifier = Modifier.fillMaxSize()) {

            Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {

                Text("Ejercicio 9: Ubicación GPS", fontSize = 24.sp)
                Spacer(Modifier.height(20.dp))

                Text("Estado: $status", fontSize = 18.sp)
                Spacer(Modifier.height(20.dp))

                Text("Latitud: ${lat ?: "..."}", fontSize = 20.sp)
                Text("Longitud: ${lon ?: "..."}", fontSize = 20.sp)
                Spacer(Modifier.height(30.dp))

                Button(onClick = { loadLocation() }) {
                    Text("Actualizar ubicación")
                }
            }
        }
    }
}
