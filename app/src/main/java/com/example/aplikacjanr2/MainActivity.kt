package com.example.aplikacjanr2

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.ImportExport
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.aplikacjanr2.ui.theme.Aplikacjanr2Theme

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Accelerometer : Screen("accel", "Poziomica", Icons.Default.Vibration)
    object Light : Screen("light", "Światło", Icons.Default.Highlight)
    object Proximity : Screen("prox", "Zbliżenie", Icons.Default.ImportExport)
}
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        var keepSplashOnScreen = true
        splashScreen.setKeepOnScreenCondition { keepSplashOnScreen }
        Thread {
            Thread.sleep(2000)
            keepSplashOnScreen = false
        }.start()
        setContent {
            SensorApp()
        }
    }
}

@Composable
fun SensorApp() {
    val navController = rememberNavController()
    val items = listOf(Screen.Accelerometer, Screen.Light, Screen.Proximity)
    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                items.forEach { screen ->
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = screen.title) },
                        label = { Text(screen.title) },
                        selected = currentRoute == screen.route,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Accelerometer.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Accelerometer.route) { AccelerometerScreen() }
            composable(Screen.Light.route) { LightSensorScreen() }
            composable(Screen.Proximity.route) { ProximitySensorScreen() }
        }
    }
}

@Composable
fun rememberSensorValue(sensorType: Int): FloatArray {
    val context = LocalContext.current
    val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    val sensor = sensorManager.getDefaultSensor(sensorType)
    val sensorValues = remember { mutableStateOf(floatArrayOf(0f, 0f, 0f)) }

    DisposableEffect(sensor) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event?.let {
                    sensorValues.value = it.values.clone()
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (sensor != null) {
            sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        }
        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    return sensorValues.value
}

@Composable
fun AccelerometerScreen() {
    val values = rememberSensorValue(Sensor.TYPE_ACCELEROMETER)
    val x = values[0]
    val y = values[1]
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Akcelerometr", style = MaterialTheme.typography.headlineMedium)
        Text("X: ${"%.2f".format(x)} | Y: ${"%.2f".format(y)}", modifier = Modifier.padding(8.dp))

        Spacer(modifier = Modifier.height(20.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(300.dp)
                .clip(CircleShape)
                .background(Color.LightGray)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawLine(Color.Gray, start = Offset(size.width / 2, 0f), end = Offset(size.width / 2, size.height))
                drawLine(Color.Gray, start = Offset(0f, size.height / 2), end = Offset(size.width, size.height / 2))
            }
            val moveX by animateFloatAsState(targetValue = -x * 20)
            val moveY by animateFloatAsState(targetValue = y * 20)
            Box(
                modifier = Modifier
                    .offset(x = moveX.dp, y = moveY.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Red)
            )
        }
    }
}

@Composable
fun LightSensorScreen() {
    val values = rememberSensorValue(Sensor.TYPE_LIGHT)
    val lux = values[0]
    val intensity = (lux / 500f).coerceIn(0f, 1f)
    val bulbColor by animateColorAsState(
        targetValue = Color(1f, 1f, 0f, 0.2f + (intensity * 0.8f))
    )
    val textColor by animateColorAsState(
        targetValue = if (intensity > 0.5f) Color.Black else Color.White
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Czujnik Światła",
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White
        )
        Text(
            text = "${lux.toInt()} lx",
            style = MaterialTheme.typography.displayMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(50.dp))
        Icon(
            imageVector = Icons.Default.Highlight,
            contentDescription = null,
            modifier = Modifier.size(200.dp),
            tint = bulbColor
        )
    }
}
@Composable
fun ProximitySensorScreen() {
    val values = rememberSensorValue(Sensor.TYPE_PROXIMITY)
    val distance = values[0]
    val isNear = distance < 5f
    val scale by animateFloatAsState(targetValue = if (isNear) 3.5f else 1f)
    val color by animateColorAsState(targetValue = if (isNear) Color(0xFFE91E63) else Color(0xFF2196F3))
    val text = if (isNear) "BLISKO!" else "DALEKO"
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Czujnik Zbliżeniowy", style = MaterialTheme.typography.headlineMedium)
        Text("Dystans: $distance cm", modifier = Modifier.padding(8.dp))
        Spacer(modifier = Modifier.height(50.dp))
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(CircleShape)
                    .background(color)
                    .graphicsLayer {
                        this.scaleX = scale
                        this.scaleY = scale
                    }
            )
            Text(
                text = text,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        }
    }
}
