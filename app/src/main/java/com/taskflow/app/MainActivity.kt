package com.taskflow.app

import android.Manifest
import androidx.core.content.edit
import com.taskflow.app.ui.settings.notificationPage
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowCompat
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.taskflow.app.data.model.AppTheme
import com.taskflow.app.data.local.ThemePreferences
import com.taskflow.app.data.local.removeRetiredCredentials
import kotlinx.coroutines.Dispatchers
import com.taskflow.app.di.DefaultAppContainer
import com.taskflow.app.ui.navigation.TaskFlowNavHost
import com.taskflow.app.ui.theme.TaskFlowTheme
import com.taskflow.app.worker.ExpiredTaskWorker
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateOf
import android.content.Intent
import androidx.lifecycle.lifecycleScope

class MainActivity : ComponentActivity() {

    private lateinit var appContainer: DefaultAppContainer
    private lateinit var themePreferences: ThemePreferences

    // Android 13+ (API 33+) butuh runtime permission sebelum notifikasi bisa muncul.
    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) android.widget.Toast.makeText(this,
            "Notifikasi belum aktif. Ubah izin di Pengaturan TaskFlow.", android.widget.Toast.LENGTH_LONG).show()
    }

    private fun askForNotifications() {
        val prefs = getSharedPreferences("planner", MODE_PRIVATE)
        if (Build.VERSION.SDK_INT < 33) {
            notificationPage()
            return
        }
        val permission = Manifest.permission.POST_NOTIFICATIONS
        when {
            shouldShowRequestPermissionRationale(permission) -> android.app.AlertDialog.Builder(this)
                .setTitle("Aktifkan pengingat?")
                .setMessage("TaskFlow memerlukan izin notifikasi untuk menampilkan pengingat pada jam yang dipilih.")
                .setNegativeButton("Nanti", null)
                .setPositiveButton("Lanjut") { _, _ -> requestNotificationPermission.launch(permission) }.show()
            prefs.getBoolean("notificationAsked", false) -> notificationPage()
            else -> {
                prefs.edit { putBoolean("notificationAsked", true) }
                requestNotificationPermission.launch(permission)
            }
        }
    }

    private val notification = mutableStateOf<Long?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        notification.value = intent.data?.lastPathSegment?.toLongOrNull()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) notification.value = intent.data?.lastPathSegment?.toLongOrNull()
        appContainer = DefaultAppContainer(applicationContext)
        lifecycleScope.launch(Dispatchers.IO) { removeRetiredCredentials(applicationContext) }
        themePreferences = ThemePreferences(applicationContext)

        androidx.work.WorkManager.getInstance(applicationContext)
            .cancelUniqueWork(ExpiredTaskWorker.WORK_NAME)

        setContent {
            val savedTheme by themePreferences.theme.collectAsState(initial = null)
            val theme = savedTheme ?: return@setContent
            val darkTheme = theme.resolve(isSystemInDarkTheme()) != AppTheme.LIGHT

            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
            TaskFlowTheme(theme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    TaskFlowNavHost(
                        taskRepository = appContainer.taskRepository,
                        subtaskRepository = appContainer.subtaskRepository,
                        notificationId = notification.value,
                        consumed = { notification.value = null },
                        requestPermission = ::askForNotifications,
                        theme = theme,
                        onThemeChange = { choice ->
                            lifecycleScope.launch {
                                themePreferences.setTheme(choice)
                            }
                        }
                    )
                }
            }
        }
    }
}
