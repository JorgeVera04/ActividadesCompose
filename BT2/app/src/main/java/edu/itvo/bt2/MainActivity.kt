package edu.itvo.bt2

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.*

class MainActivity : ComponentActivity() {

    private val bluetoothAdapter: BluetoothAdapter? = BluetoothAdapter.getDefaultAdapter()

    private val requestPermissions =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { perms ->
            val granted = perms.values.all { it }
            if (!granted) {
                // Mostrar mensaje de error si se quiere
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestBluetoothPermissions()

        setContent {
            MaterialTheme {
                if (bluetoothAdapter == null) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = androidx.compose.ui.Alignment.Center
                    ) {
                        Text("Bluetooth no disponible en este dispositivo")
                    }
                } else {
                    BluetoothScreen(bluetoothAdapter)
                }
            }
        }
    }

    private fun requestBluetoothPermissions() {
        val permissions = mutableListOf(
            Manifest.permission.BLUETOOTH,
            Manifest.permission.BLUETOOTH_ADMIN
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissions.add(Manifest.permission.BLUETOOTH_CONNECT)
            permissions.add(Manifest.permission.BLUETOOTH_SCAN)
        }

        val needed = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (needed.isNotEmpty()) {
            requestPermissions.launch(needed.toTypedArray())
        }
    }
}

fun hasBluetoothConnectPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.BLUETOOTH_CONNECT
        ) == PackageManager.PERMISSION_GRANTED
    } else true
}

@SuppressLint("MissingPermission")
@Composable
fun BluetoothScreen(bluetoothAdapter: BluetoothAdapter) {
    val context = LocalContext.current
    val devices = if (hasBluetoothConnectPermission(context)) bluetoothAdapter.bondedDevices.toList() else emptyList()

    var selectedDevice by remember { mutableStateOf<BluetoothDevice?>(null) }
    var message by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var isServer by remember { mutableStateOf(false) }

    Column(modifier = Modifier
        .fillMaxSize()
        .padding(16.dp)) {

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Button(onClick = { isServer = true }) { Text("Iniciar como Servidor") }
            Button(onClick = { isServer = false }) { Text("Actuar como Cliente") }
        }

        Spacer(Modifier.height(16.dp))

        if (isServer) {
            Text("Servidor activo. Esperando conexiones...", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                CoroutineScope(Dispatchers.IO).launch {
                    startServer(bluetoothAdapter) { msg ->
                        result = msg
                    }
                }
            }) { Text("Escuchar cliente") }
            Spacer(Modifier.height(16.dp))
            Text("Último mensaje recibido: $result")
        } else {
            if (selectedDevice == null) {
                Text("Selecciona un dispositivo:", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                PairedDevicesList(devices) { device ->
                    selectedDevice = device
                }
            } else {
                Text("Enviar mensaje a ${selectedDevice?.name}", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Mensaje") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    selectedDevice?.let { device ->
                        CoroutineScope(Dispatchers.IO).launch {
                            connectToServer(device, message) { msg ->
                                result = msg
                            }
                        }
                    }
                }) { Text("Enviar") }
                Spacer(Modifier.height(16.dp))
                Text("Respuesta: $result")
                Spacer(Modifier.height(16.dp))
                Button(onClick = { selectedDevice = null }) { Text("Volver a la lista") }
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
fun PairedDevicesList(devices: List<BluetoothDevice>, onSelect: (BluetoothDevice) -> Unit) {
    LazyColumn {
        items(devices) { device ->
            Text(
                "${device.name ?: "Desconocido"} - ${device.address}",
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(device) }
                    .padding(16.dp)
            )
            Divider()
        }
    }
}

// UUID único para la conexión entre dispositivos Android
private val APP_UUID: UUID = UUID.fromString("12345678-1234-1234-1234-123456789abc")

@SuppressLint("MissingPermission")
fun startServer(adapter: BluetoothAdapter, onMessageReceived: (String) -> Unit) {
    try {
        val serverSocket: BluetoothServerSocket =
            adapter.listenUsingRfcommWithServiceRecord("BTAppServer", APP_UUID)

        val socket: BluetoothSocket = serverSocket.accept() // Bloqueante
        val input: InputStream = socket.inputStream
        val output: OutputStream = socket.outputStream

        val buffer = ByteArray(1024)
        val bytesRead = input.read(buffer)
        val message = String(buffer, 0, bytesRead)

        // Enviar eco
        output.write(("Eco: $message").toByteArray())
        output.flush()

        socket.close()
        serverSocket.close()
        onMessageReceived(message)
    } catch (e: IOException) {
        e.printStackTrace()
        onMessageReceived("Error servidor: ${e.message}")
    }
}

@SuppressLint("MissingPermission")
fun connectToServer(device: BluetoothDevice, message: String, onResult: (String) -> Unit) {
    try {
        val socket: BluetoothSocket = device.createRfcommSocketToServiceRecord(APP_UUID)
        socket.connect()
        val output: OutputStream = socket.outputStream
        val input: InputStream = socket.inputStream

        output.write(message.toByteArray())
        output.flush()

        val buffer = ByteArray(1024)
        val bytesRead = input.read(buffer)
        val reply = String(buffer, 0, bytesRead)

        socket.close()
        onResult(reply)
    } catch (e: IOException) {
        e.printStackTrace()
        onResult("Error cliente: ${e.message}")
    }
}
