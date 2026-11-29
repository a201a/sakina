package com.sakina.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.sakina.app.data.Cfg
import com.sakina.app.notify.Scheduler
import com.sakina.app.widget.NextPrayerWidget

private class TabItem(val label: String, val icon: ImageVector)

@Composable
fun App() {
    val ctx = LocalContext.current
    val sk = LocalSk.current
    var tab by rememberSaveable { mutableIntStateOf(0) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // أي تغيير في الإعدادات يعيد جدولة الأذان وتحديث الودجت
    val rev = Cfg.rev.intValue
    LaunchedEffect(rev) {
        Scheduler.scheduleNext(ctx.applicationContext)
        NextPrayerWidget.refresh(ctx.applicationContext)
    }

    val tabs = listOf(
        TabItem("الرئيسية", Icons.Filled.Home),
        TabItem("التقويم", Icons.Filled.DateRange),
        TabItem("القبلة", Icons.Filled.Place),
        TabItem("الأذكار", Icons.Filled.Favorite),
        TabItem("الإعدادات", Icons.Filled.Settings)
    )

    Scaffold(
        containerColor = sk.bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar(containerColor = sk.card) {
                tabs.forEachIndexed { i, item ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Tx(item.label, size = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = sk.ink,
                            indicatorColor = sk.accentLight,
                            unselectedIconColor = sk.mu
                        )
                    )
                }
            }
        }
    ) { pad ->
        Box(Modifier.padding(pad)) {
            when (tab) {
                0 -> HomeScreen()
                1 -> CalendarScreen()
                2 -> QiblaScreen()
                3 -> AdhkarScreen()
                else -> SettingsScreen()
            }
        }
    }
}
