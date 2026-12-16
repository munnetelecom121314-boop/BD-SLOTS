package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.notifications.DailyBonusReminderScheduler
import com.example.ui.AppNavigation
import com.example.ui.theme.BdSlotsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        DailyBonusReminderScheduler.createNotificationChannel(this)
        setContent {
            BdSlotsTheme {
                AppNavigation()
            }
        }
    }
}
