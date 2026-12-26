
package ru.radarnn.app
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.runtime.
import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

private val Background = Color(0xFF101513)
private val Panel = Color(0xFF1B2420)
private val Accent = Color(0xFFC6A56B)
private val TextMain = Color(0xFFF2EFE7)
private val TextMuted = Color(0xFF9BA69E)
private val Danger = Color(0xFFE05B55)
private val Safe = Color(0xFF78B889)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RadarApp(this) }
    }
}

@Composable
fun RadarApp(context: Context) {
    var speed by remember { mutableIntStateOf(0) }
    val preferences = remember {
    context.getSharedPreferences("radar_settings", Context.MODE_PRIVATE)
}

var speedLimit by remember {
    mutableIntStateOf(preferences.getInt("speed_limit", 60))
}

LaunchedEffect(speedLimit) {
    preferences.edit()
        .putInt("speed_limit", speedLimit)
        .apply()
}
var soundEnabled by remember {
    mutableStateOf(preferences.getBoolean("sound_enabled", true))
}

LaunchedEffect(soundEnabled) {
    preferences.edit()
        .putBoolean("sound_enabled", soundEnabled)
        .apply()
}
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var selectedTab by remember { mutableIntStateOf(0) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasPermission =
            result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) {
            startGps(context) { speed = it }
        }
    }

    val isOverLimit = hasPermission && speed > speedLimit && speed > 0
    val gaugeColor = if (isOverLimit) Danger else Accent
val toneGenerator = remember {
    ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70)
}

DisposableEffect(Unit) {
    onDispose {
        toneGenerator.release()
    }
}

LaunchedEffect(isOverLimit, soundEnabled) {
    if (isOverLimit && soundEnabled) {
        toneGenerator.startTone(
            ToneGenerator.TONE_PROP_BEEP,
            250
        )
    }
}
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Background,
            surface = Panel,
            primary = Accent,
            onBackground = TextMain,
            onSurface = TextMain
        )
    ) {
        Scaffold(
            containerColor = Background,
            bottomBar = {
                NavigationBar(containerColor = Panel) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.Home, null) },
                        label = { Text("Главная") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.Map, null) },
                        label = { Text("Карта") }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.Settings, null) },
                        label = { Text("Настройки") }
                    )
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Background)
                    .padding(padding)
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Text(
                    "RADAR NN",
                    color = Accent,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "ПОМОЩНИК ВОДИТЕЛЯ",
                    color = TextMuted,
                    fontSize = 11.sp,
                    letterSpacing = 2.sp
                )

                Spacer(Modifier.height(24.dp))

                when (selectedTab) {
                    0 -> {
                        Text(
                            "КОНТРОЛЬ СКОРОСТИ",
                            color = TextMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )

                        Spacer(Modifier.height(18.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(245.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                progress = {
                                    (speed / 160f).coerceIn(0f, 1f)
                                },
                                modifier = Modifier.size(220.dp),
                                color = gaugeColor,
                                trackColor = Panel,
                                strokeWidth = 12.dp
                            )

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    if (hasPermission) "$speed" else "—",
                                    color = TextMain,
                                    fontSize = 68.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "КМ/Ч",
                                    color = Accent,
                                    fontSize = 15.sp,
                                    letterSpacing = 3.sp
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "GPS SPEED",
                                    color = TextMuted,
                                    fontSize = 10.sp,
                                    letterSpacing = 2.sp
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Panel
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "РАЗРЕШЁННАЯ СКОРОСТЬ",
                                        color = TextMuted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "$speedLimit км/ч",
                                        color = Accent,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Slider(
                                    value = speedLimit.toFloat(),
                                    onValueChange = {
                                        speedLimit = (it / 5).toInt() * 5
                                    },
                                    valueRange = 30f..130f,
                                    steps = 19,
                                    colors = SliderDefaults.colors(
                                        thumbColor = Accent,
                                        activeTrackColor = Accent,
                                        inactiveTrackColor = Background
                                    )
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("30 км/ч", color = TextMuted, fontSize = 11.sp)
                                    Text("130 км/ч", color = TextMuted, fontSize = 11.sp)
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Panel
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(
                                            if (isOverLimit) Danger else Safe,
                                            CircleShape
                                        )
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        if (isOverLimit)
                                            "ПРЕВЫШЕНИЕ ЛИМИТА"
                                        else
                                            "СКОРОСТНОЙ РЕЖИМ",
                                        color = if (isOverLimit) Danger else Accent,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        when {
                                            !hasPermission ->
                                                "Разрешите доступ к GPS"
                                            speed == 0 ->
                                                "Ожидание данных GPS"
                                            isOverLimit ->
                                                "Скорость выше заданного лимита"
                                            else ->
                                                "Скорость в пределах заданного лимита"
                                        },
                                        color = TextMain,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Button(
                            onClick = {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Accent,
                                contentColor = Background
                            )
                        ) {
                            Text(
                                if (hasPermission) "GPS РАЗРЕШЁН"
                                else "ВКЛЮЧИТЬ GPS",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    1 -> {
                        Text(
                            "КАРТА",
                            color = TextMain,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Раздел карты будет добавлен следующим этапом.",
                            color = TextMuted
                        )
                    }

                    2 -> {
                        Text(
                            "НАСТРОЙКИ",
                            color = TextMain,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Настройки приложения появятся в следующих обновлениях.",
                            Spacer(Modifier.height(24.dp))

Card(
    modifier = Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(
        containerColor = Panel
    ),
    shape = RoundedCornerShape(18.dp)
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                "Звуковое предупреждение",
                color = TextMain,
                fontWeight = FontWeight.Bold
            )
            Text(
                if (soundEnabled) "Включено" else "Отключено",
                color = TextMuted,
                fontSize = 12.sp
            )
        }

        Switch(
            checked = soundEnabled,
            onCheckedChange = { soundEnabled = it }
        )
    }
}
                            color = TextMuted
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
private fun startGps(
    context: Context,
    onSpeedChanged: (Int) -> Unit
) {
    val manager = context.getSystemService(
        Context.LOCATION_SERVICE
    ) as LocationManager

    if (
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) != PackageManager.PERMISSION_GRANTED &&
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) != PackageManager.PERMISSION_GRANTED
    ) return

    val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            onSpeedChanged((location.speed * 3.6f).toInt())
        }
    }

    try {
        manager.requestLocationUpdates(
            LocationManager.GPS_PROVIDER,
            1000L,
            0f,
            listener,
            Looper.getMainLooper()
        )
    } catch (_: Exception) {
        onSpeedChanged(0)
    }
}
