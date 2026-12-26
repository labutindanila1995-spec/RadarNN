package ru.radarnn.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.util.Locale

private val Background = Color(0xFF10161D)
private val Panel = Color(0xFF1B2631)
private val Amber = Color(0xFFFFB84D)
private val Muted = Color(0xFF9BAAB8)
private val Green = Color(0xFF67D49A)

class MainActivity : ComponentActivity() {
    private var speedState by mutableStateOf<Double?>(null)
    private var gpsState by mutableStateOf(false)
    private var locationManager: LocationManager? = null
    private var locationListener: LocationListener? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            startGps()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                background = Background,
                surface = Panel,
                primary = Amber,
                onBackground = Color.White,
                onSurface = Color.White
            )) {
                RadarHome(
                    speed = speedState,
                    gpsActive = gpsState,
                    onGpsClick = { requestGps() }
                )
            }
        }
        if (hasLocationPermission()) startGps()
    }

    private fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun requestGps() {
        if (hasLocationPermission()) startGps()
        else permissionLauncher.launch(arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ))
    }

    @Suppress("MissingPermission")
    private fun startGps() {
        val manager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        locationManager = manager
        val provider = when {
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> null
        }
        if (provider == null) {
            gpsState = false
            return
        }
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                val metersPerSecond = if (location.hasSpeed()) location.speed else 0f
                speedState = (metersPerSecond * 3.6).coerceAtLeast(0.0)
                gpsState = location.hasAccuracy() && location.accuracy < 100f
            }
        }
        locationListener = listener
        try {
            manager.requestLocationUpdates(provider, 1000L, 0f, listener, mainLooper)
            manager.getLastKnownLocation(provider)?.let { listener.onLocationChanged(it) }
        } catch (_: SecurityException) {
            gpsState = false
        }
    }

    override fun onDestroy() {
        locationListener?.let { locationManager?.removeUpdates(it) }
        super.onDestroy()
    }
}

@Composable
private fun RadarHome(
    speed: Double?,
    gpsActive: Boolean,
    onGpsClick: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val speedText = speed?.let { String.format(Locale.US, "%.0f", it) } ?: "—"

    Scaffold(
        containerColor = Background,
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF151E27), contentColor = Amber) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Speed, contentDescription = "Скорость") },
                    label = { Text("Радар") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Map, contentDescription = "Карта") },
                    label = { Text("Карта") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Настройки") },
                    label = { Text("Настройки") }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().background(Background)
                .padding(padding).padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("RADAR NN", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    Text("АВТОМОБИЛЬНЫЙ ПОМОЩНИК", color = Muted, fontSize = 9.sp, letterSpacing = 1.5.sp)
                }
                Surface(shape = RoundedCornerShape(50), color = if (gpsActive) Color(0xFF173B2D) else Color(0xFF3A2D1C)) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.GpsFixed, null, tint = if (gpsActive) Green else Amber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (gpsActive) "GPS АКТИВЕН" else "НЕТ GPS", color = if (gpsActive) Green else Amber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (selectedTab == 0) {
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(26.dp)) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("ТЕКУЩАЯ СКОРОСТЬ", color = Muted, fontSize = 11.sp, letterSpacing = 2.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(speedText, color = Color.White, fontSize = 88.sp, fontWeight = FontWeight.Light, lineHeight = 94.sp)
                        Text("КМ/Ч", color = Amber, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                        Spacer(Modifier.height(18.dp))
                        HorizontalDivider(color = Color(0xFF34424F), modifier = Modifier.padding(horizontal = 24.dp))
                        Spacer(Modifier.height(14.dp))
                        Row(Modifier.fillMaxWidth().padding(horizontal = 28.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Ограничение скорости", color = Muted, fontSize = 12.sp)
                            Text("— км/ч", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp)) {
                        Text("ДОРОЖНЫЕ ПРЕДУПРЕЖДЕНИЯ", color = Muted, fontSize = 10.sp, letterSpacing = 1.5.sp)
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = Color(0xFF3A2D1C), shape = RoundedCornerShape(12.dp)) {
                                Text("!", Modifier.padding(horizontal = 14.dp, vertical = 8.dp), color = Amber, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Пока нет данных о камерах", color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text("Подключение дорожной базы — следующий этап", color = Muted, fontSize = 11.sp)
                            }
                        }
                    }
                }

                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp)) {
                        Text("КАРТА", color = Muted, fontSize = 10.sp, letterSpacing = 1.5.sp)
                        Spacer(Modifier.height(8.dp))
                        Box(Modifier.fillMaxWidth().height(88.dp).background(Color(0xFF263640), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center) {
                            Text("Карта Нижнего Новгорода будет подключена на следующем этапе", color = Muted, fontSize = 11.sp)
                        }
                    }
                }
                Button(onClick = onGpsClick, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Amber, contentColor = Color(0xFF171B20)), shape = RoundedCornerShape(14.dp)) {
                    Text("ПОДКЛЮЧИТЬ GPS", fontWeight = FontWeight.Bold)
                }
            } else {
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                    Column(Modifier.fillMaxWidth().padding(20.dp)) {
                        Text(if (selectedTab == 1) "КАРТА И МАРШРУТЫ" else "НАСТРОЙКИ", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (selectedTab == 1) "На следующем этапе подключим карту и дорожные объекты Нижегородской области."
                            else "Здесь появятся настройки голоса, расстояния предупреждений и обновления базы.",
                            color = Muted
                        )
                    }
                }
            }
        }
    }
}
