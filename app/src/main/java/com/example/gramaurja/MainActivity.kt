
package com.example.gramaurja
import android.os.Build
import android.os.Bundle
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            GramaUrjaApp()
        }
    }
}

@Composable
fun GramaUrjaApp() {

    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "splash"
    ) {

        composable("splash") {
            SplashScreen(navController)
        }

        composable("zones") {
            ZoneSelectionScreen(navController)
        }

        composable(
            "monitor/{zone}",
            arguments = listOf(
                navArgument("zone") {
                    type = NavType.StringType
                }
            )
        ) { backStackEntry ->

            val zone =
                backStackEntry.arguments?.getString("zone")
                    ?: "Zone A - Hirehal Village"

            MonitoringScreen(navController, zone)
        }

        composable("guide") {
            CropGuideScreen(navController)
        }
    }
}

@Composable
fun SplashScreen(navController: androidx.navigation.NavController) {

    LaunchedEffect(Unit) {

        kotlinx.coroutines.delay(2500)

        navController.navigate("zones") {

            popUpTo("splash") {
                inclusive = true
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Color(0xFF08131F)
            ),

        contentAlignment = Alignment.Center
    ) {

        Column(
            horizontalAlignment =
                Alignment.CenterHorizontally
        ) {

            Text(
                text = "⚡",
                fontSize = 90.sp
            )

            Spacer(
                modifier = Modifier.height(16.dp)
            )

            Text(
                text = "Grama-Urja",
                fontSize = 38.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFFFD600)
            )

            Spacer(
                modifier = Modifier.height(10.dp)
            )

            Text(
                text = "Smart Community Power Monitoring",
                fontSize = 15.sp,
                color = Color(0xFFCFD8DC),
                textAlign = TextAlign.Center
            )

            Spacer(
                modifier = Modifier.height(40.dp)
            )

            CircularProgressIndicator(
                color = Color(0xFFFFD600),
                strokeWidth = 4.dp
            )

            Spacer(
                modifier = Modifier.height(16.dp)
            )

            Text(
                text = "Connecting villages in realtime...",
                fontSize = 13.sp,
                color = Color(0xFF90A4AE)
            )
        }
    }
}

@Composable
fun ZoneSelectionScreen(navController: androidx.navigation.NavController) {

    val zones = listOf(
        "Zone A - Hirehal Village",
        "Zone B - Kaval Village",
        "Zone C - Doddi Village",
        "Zone D - Nandi Village"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D1B2A))
            .padding(20.dp),

        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Spacer(modifier = Modifier.height(40.dp))

        Text(
            text = "📍 Select Transformer Zone",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFFD600)
        )

        Spacer(modifier = Modifier.height(30.dp))

        zones.forEach { zone ->

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .clickable {
                        navController.navigate("monitor/$zone")
                    },

                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF1E3A5F)
                ),

                shape = RoundedCornerShape(16.dp)
            ) {

                Text(
                    text = zone,
                    color = Color.White,
                    fontSize = 18.sp,
                    modifier = Modifier.padding(20.dp)
                )
            }
        }
    }
}

@Composable
fun MonitoringScreen(
    navController: androidx.navigation.NavController,
    selectedZone: String
) {

    var powerStatus by remember {
        mutableStateOf("Unknown")
    }
    var firstLoad by remember {
        mutableStateOf(true)
    }

    var lastUpdated by remember {
        mutableStateOf("")
    }

    var freshnessText by remember {
        mutableStateOf("Fetching...")
    }

    val database = remember {

        FirebaseDatabase
            .getInstance(
                "https://gramaurja-ca39f-default-rtdb.asia-southeast1.firebasedatabase.app"
            )
            .getReference("zones")
    }

    val context =
        androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(Unit) {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            val permission =
                android.Manifest.permission.POST_NOTIFICATIONS

            if (
                ContextCompat.checkSelfPermission(
                    context,
                    permission
                ) != PackageManager.PERMISSION_GRANTED
            ) {

                (context as? ComponentActivity)
                    ?.requestPermissions(
                        arrayOf(permission),
                        100
                    )
            }
        }
    }

    LaunchedEffect(selectedZone) {

        val zoneKey =
            selectedZone
                .replace(" ", "_")
                .replace("-", "")

        database
            .child(zoneKey)
            .addValueEventListener(object : ValueEventListener {

                override fun onDataChange(snapshot: DataSnapshot) {

                    val newStatus =
                        snapshot.child("status")
                            .getValue(String::class.java)
                            ?: "Unknown"

                    if (!firstLoad && powerStatus != newStatus) {

                        if (newStatus == "ON") {

                            showPowerOnNotification(
                                context,
                                selectedZone
                            )
                        }

                        else if (newStatus == "OFF") {

                            showPowerOffNotification(
                                context,
                                selectedZone
                            )
                        }
                    }

                    powerStatus = newStatus
                    firstLoad = false

                    val timestamp =
                        snapshot.child("timestamp")
                            .getValue(Long::class.java)
                            ?: 0L

                    if (timestamp > 0) {

                        val diff =
                            (System.currentTimeMillis() - timestamp) / 1000

                        freshnessText = when {

                            diff < 60 ->
                                "Updated just now"

                            diff < 3600 ->
                                "Updated ${diff / 60} min ago"

                            else ->
                                "Updated ${diff / 3600} hr ago"
                        }

                        val sdf =
                            SimpleDateFormat(
                                "hh:mm a",
                                Locale.getDefault()
                            )

                        lastUpdated =
                            sdf.format(Date(timestamp))
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    val isOn = powerStatus == "ON"

    val bgColor =
        if (isOn)
            Color(0xFF1B5E20)
        else
            Color(0xFFB71C1C)

    val statusEmoji =
        if (isOn) "⚡" else "🔴"

    val statusLabel =
        if (isOn)
            "POWER IS ON"
        else
            "POWER IS OFF"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D1B2A))
            .padding(20.dp),

        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),

            horizontalArrangement =
                Arrangement.Start
        ) {

            Button(
                onClick = {
                    navController.popBackStack()
                },

                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF1E3A5F)
                )
            ) {

                Text(
                    text = "⬅ Back",
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = selectedZone,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFFD600),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(30.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp),

            colors = CardDefaults.cardColors(
                containerColor = bgColor
            ),

            shape = RoundedCornerShape(30.dp),

            elevation = CardDefaults.cardElevation(
                defaultElevation = 12.dp
            )
        ) {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),

                horizontalAlignment = Alignment.CenterHorizontally,

                verticalArrangement = Arrangement.Center
            ) {

                Text(
                    text =
                        if (isOn) "🟢 LIVE POWER"
                        else "🔴 POWER CUT",

                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Spacer(
                    modifier = Modifier.height(8.dp)
                )

                Text(
                    text = statusEmoji,
                    fontSize = 75.sp
                )

                Spacer(
                    modifier = Modifier.height(10.dp)
                )

                Text(
                    text = statusLabel,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Spacer(
                    modifier = Modifier.height(14.dp)
                )

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor =
                            Color.Black.copy(alpha = 0.18f)
                    ),

                    shape = RoundedCornerShape(16.dp)
                ) {

                    Column(
                        modifier = Modifier.padding(
                            horizontal = 18.dp,
                            vertical = 10.dp
                        ),

                        horizontalAlignment =
                            Alignment.CenterHorizontally
                    ) {

                        Text(
                            text = freshnessText,
                            fontSize = 14.sp,
                            color = Color.White
                        )

                        if (lastUpdated.isNotEmpty()) {

                            Spacer(
                                modifier = Modifier.height(4.dp)
                            )

                            Text(
                                text = "Last seen at $lastUpdated",
                                fontSize = 12.sp,
                                color = Color(0xFFE0E0E0)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(30.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),

            horizontalArrangement =
                Arrangement.spacedBy(12.dp)
        ) {

            Button(
                onClick = {

                    val zoneKey =
                        selectedZone
                            .replace(" ", "_")
                            .replace("-", "")

                    database.child(zoneKey).setValue(
                        mapOf(
                            "status" to "ON",
                            "timestamp" to System.currentTimeMillis()
                        )
                    )
                },

                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2E7D32).copy(alpha=0.92f)                ),

                shape = RoundedCornerShape(16.dp),

                modifier = Modifier
                    .weight(1f)
                    .height(64.dp)
            ) {

                Text(
                    "⚡ Power ON",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Button(
                onClick = {

                    val zoneKey =
                        selectedZone
                            .replace(" ", "_")
                            .replace("-", "")

                    database.child(zoneKey).setValue(
                        mapOf(
                            "status" to "OFF",
                            "timestamp" to System.currentTimeMillis()
                        )
                    )
                },

                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFC62828).copy(alpha=0.92f)
                ),

                shape = RoundedCornerShape(16.dp),

                modifier = Modifier
                    .weight(1f)
                    .height(64.dp)
            ) {

                Text(
                    "🔴 Power OFF",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(30.dp))

        Button(
            onClick = {
                navController.navigate("guide")
            },

            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF1E3A5F)
            ),

            modifier = Modifier.fillMaxWidth()
        ) {

            Text(
                text = "🌾 Open Crop Guide",
                color = Color.White
            )
        }
    }
}

@Composable
fun CropGuideScreen(navController: androidx.navigation.NavController) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D1B2A))
            .padding(20.dp)
            .verticalScroll(
                rememberScrollState()
            )
    ) {

        Spacer(modifier = Modifier.height(30.dp))

        Text(
            text = "🌾 Crop Irrigation Guide",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFFD600)
        )

        Spacer(modifier = Modifier.height(24.dp))

        val cropGuide = listOf(
            "Rice / Paddy" to "Run pump for 3 hours",
            "Sugarcane" to "Run pump for 2 hours",
            "Wheat" to "Run pump for 1.5 hours",
            "Vegetables" to "Run pump for 1 hour"
        )

        cropGuide.forEach { (crop, advice) ->

            val cropEmoji = when (crop) {

                "Rice / Paddy" -> "🌾"
                "Sugarcane" -> "🎋"
                "Wheat" -> "🌽"
                else -> "🥬"
            }

            val waterLevel = when (crop) {

                "Rice / Paddy" -> "High Water Requirement"
                "Sugarcane" -> "Moderate Water Requirement"
                "Wheat" -> "Medium Water Requirement"
                else -> "Low Water Requirement"
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),

                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF1E3A5F)
                ),

                shape = RoundedCornerShape(22.dp),

                elevation = CardDefaults.cardElevation(
                    defaultElevation = 8.dp
                )
            ) {

                Column(
                    modifier = Modifier.padding(20.dp)
                ) {

                    Row(
                        verticalAlignment =
                            Alignment.CenterVertically
                    ) {

                        Text(
                            text = cropEmoji,
                            fontSize = 32.sp
                        )

                        Spacer(
                            modifier = Modifier.width(12.dp)
                        )

                        Column {

                            Text(
                                text = crop,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )

                            Spacer(
                                modifier = Modifier.height(4.dp)
                            )

                            Text(
                                text = waterLevel,
                                fontSize = 13.sp,
                                color = Color(0xFFB0BEC5)
                            )
                        }
                    }

                    Spacer(
                        modifier = Modifier.height(18.dp)
                    )

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor =
                                Color.Black.copy(alpha = 0.18f)
                        ),

                        shape = RoundedCornerShape(14.dp)
                    ) {

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = 16.dp,
                                    vertical = 12.dp
                                ),

                            horizontalArrangement =
                                Arrangement.SpaceBetween
                        ) {

                            Text(
                                text = "⏱ Pump Time",
                                fontSize = 14.sp,
                                color = Color.White
                            )

                            Text(
                                text = advice,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF80CBC4)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                navController.popBackStack()
            },

            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF2E7D32)
            ),

            modifier = Modifier.fillMaxWidth()
        ) {

            Text(
                text = "⬅ Back",
                color = Color.White
            )
        }
    }
}

fun showPowerOnNotification(
    context: android.content.Context,
    zoneName: String
) {

    val channelId = "grama_urja_channel"

    val notificationManager =
        context.getSystemService(
            android.content.Context.NOTIFICATION_SERVICE
        ) as android.app.NotificationManager

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

        val channel =
            android.app.NotificationChannel(
                channelId,
                "Power Alerts",
                android.app.NotificationManager.IMPORTANCE_HIGH
            ).apply {

                enableLights(true)
                enableVibration(true)
            }

        notificationManager
            .createNotificationChannel(channel)
    }

    val notification =
        androidx.core.app.NotificationCompat.Builder(
            context,
            channelId
        )
            .setSmallIcon(
                android.R.drawable.ic_dialog_info
            )
            .setContentTitle("⚡ Power is Back!")
            .setContentText(
                "Power is ON in $zoneName"
            )
            .setPriority(
                androidx.core.app.NotificationCompat.PRIORITY_HIGH
            )
            .setAutoCancel(true)
            .setVibrate(
                longArrayOf(0, 500, 200, 500)
            )
            .build()

    notificationManager.notify(
        System.currentTimeMillis().toInt(),
        notification
    )
}

fun showPowerOffNotification(
    context: android.content.Context,
    zoneName: String
) {

    val channelId = "grama_urja_channel"

    val notificationManager =
        context.getSystemService(
            android.content.Context.NOTIFICATION_SERVICE
        ) as android.app.NotificationManager

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

        val channel =
            android.app.NotificationChannel(
                channelId,
                "Power Alerts",
                android.app.NotificationManager.IMPORTANCE_HIGH
            ).apply {

                enableLights(true)
                enableVibration(true)
            }

        notificationManager
            .createNotificationChannel(channel)
    }

    val notification =
        androidx.core.app.NotificationCompat.Builder(
            context,
            channelId
        )
            .setSmallIcon(
                android.R.drawable.ic_dialog_alert
            )
            .setContentTitle("⚠ Power Cut Alert")
            .setContentText(
                "Power is OFF in $zoneName"
            )
            .setPriority(
                androidx.core.app.NotificationCompat.PRIORITY_HIGH
            )
            .setAutoCancel(true)
            .setVibrate(
                longArrayOf(0, 500, 200, 500)
            )
            .build()

    notificationManager.notify(
        System.currentTimeMillis().toInt(),
        notification
    )
}

