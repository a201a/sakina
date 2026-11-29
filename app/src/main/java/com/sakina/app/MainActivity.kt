package com.sakina.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.sakina.app.data.Cfg
import com.sakina.app.notify.Channels
import com.sakina.app.notify.Scheduler
import com.sakina.app.ui.App
import com.sakina.app.ui.SakinaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Cfg.init(this)
        Channels.ensure(this)
        Scheduler.scheduleNext(this)
        setContent {
            SakinaTheme { App() }
        }
    }
}
