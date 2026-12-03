package com.emanuel.dorisnooze

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.emanuel.dorisnooze.alarm.AlarmScheduler
import com.emanuel.dorisnooze.ui.screens.AlarmListScreen
import com.emanuel.dorisnooze.ui.screens.EditAlarmScreen
import com.emanuel.dorisnooze.ui.theme.DoriSnoozeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val notificationPermissionLauncher =
            registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            DoriSnoozeTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    LaunchedEffect(Unit) {
                        if (!AlarmScheduler.canScheduleExactAlarms(this@MainActivity)) {
                            startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                        }
                    }

                    val navController = rememberNavController()
                    NavHost(navController = navController, startDestination = "list") {
                        composable("list") {
                            AlarmListScreen(
                                onAddAlarm = { navController.navigate("edit/0") },
                                onEditAlarm = { id -> navController.navigate("edit/$id") },
                            )
                        }
                        composable("edit/{alarmId}") { backStackEntry ->
                            val alarmId = backStackEntry.arguments?.getString("alarmId")?.toLongOrNull() ?: 0L
                            EditAlarmScreen(alarmId = alarmId, onDone = { navController.popBackStack() })
                        }
                    }
                }
            }
        }
    }
}
