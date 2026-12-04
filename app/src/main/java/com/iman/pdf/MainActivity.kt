package com.iman.pdf

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.iman.pdf.data.UserPrefs
import com.iman.pdf.ui.AppSplash
import com.iman.pdf.ui.MainScreen
import com.iman.pdf.ui.theme.ImanTheme
import com.iman.pdf.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {
    /** Deletes temp files older than 24 hours that earlier sessions left in the cache. */
    private fun cleanOldCache() {
        val dir = cacheDir
        Thread {
            val limit = System.currentTimeMillis() - 24L * 60 * 60 * 1000
            try {
                dir.listFiles()?.forEach { f ->
                    if (f.isFile && f.lastModified() < limit) {
                        f.delete()
                    }
                }
                java.io.File(dir, "scans").listFiles()?.forEach { f ->
                    if (f.isFile && f.lastModified() < limit) {
                        f.delete()
                    }
                }
            } catch (e: Exception) {
                com.iman.pdf.logSwallowed("MainActivity:49", e)
            }
        }.start()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cleanOldCache()
        val prefs = UserPrefs(applicationContext)
        val incoming: Uri? =
            if (intent?.action == Intent.ACTION_VIEW) intent.data else null
        val showSplashFirst = savedInstanceState == null && incoming == null

        setContent {
            val themeName by prefs.themeMode.collectAsState(initial = "SYSTEM")
            val mode = try {
                ThemeMode.valueOf(themeName)
            } catch (e: Exception) {
                com.iman.pdf.logSwallowed("MainActivity:72", e)
                ThemeMode.SYSTEM
            }
            ImanTheme(mode = mode) {
                var splash by rememberSaveable { mutableStateOf(showSplashFirst) }
                if (splash) {
                    AppSplash(onFinished = { splash = false })
                } else {
                    MainScreen(incomingUri = incoming)
                }
            }
        }
    }
}
