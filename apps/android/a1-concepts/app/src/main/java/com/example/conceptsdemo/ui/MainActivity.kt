package com.example.conceptsdemo.ui

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.commit
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.conceptsdemo.R
import com.example.conceptsdemo.databinding.ActivityMainBinding
import com.example.conceptsdemo.receiver.AirplaneModeReceiver
import com.example.conceptsdemo.service.SyncService
import com.example.conceptsdemo.util.NotificationHelper
import com.example.conceptsdemo.util.Prefs
import com.example.conceptsdemo.worker.ReminderWorker
import java.util.concurrent.TimeUnit

/**
 * CONCEPT HUB: the host Activity that ties everything together.
 *
 *  - Activity lifecycle (every callback is logged: filter Logcat by "Lifecycle")
 *  - Fragments + back stack (list <-> add screen)
 *  - Options menu
 *  - Explicit Intents (SettingsActivity) and starting a Service
 *  - Runtime permissions (Activity Result API)
 *  - Dynamic BroadcastReceivers (system + custom), tied to onStart/onStop
 *  - WorkManager scheduling
 *  - SharedPreferences read in onResume
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val tag = "Lifecycle"

    // --- Runtime permission (Android 13+) ---------------------------------
    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            toast(if (granted) "Notifications enabled" else "Notifications denied")
        }

    // --- Receivers ----------------------------------------------------------
    private val airplaneReceiver = AirplaneModeReceiver { on ->
        toast("Airplane mode ${if (on) "ON: sync unavailable" else "OFF"}")
    }

    private val syncReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val pending = intent.getIntExtra(SyncService.EXTRA_PENDING, 0)
            toast("Sync finished: $pending pending")
            supportActionBar?.subtitle = "Last sync: $pending pending"
        }
    }

    // --- Lifecycle ----------------------------------------------------------
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(tag, "onCreate (restored=${savedInstanceState != null})")

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        // Only add the first fragment once; after rotation the FragmentManager restores it
        if (savedInstanceState == null) {
            supportFragmentManager.commit {
                replace(R.id.fragment_container, TaskListFragment())
            }
        }
        askNotificationPermissionIfNeeded()
    }

    override fun onStart() {
        super.onStart()
        Log.d(tag, "onStart: registering receivers")
        ContextCompat.registerReceiver(
            this, airplaneReceiver,
            IntentFilter(Intent.ACTION_AIRPLANE_MODE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        ContextCompat.registerReceiver(
            this, syncReceiver,
            IntentFilter(SyncService.ACTION_SYNC_COMPLETE),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    override fun onResume() {
        super.onResume()
        Log.d(tag, "onResume")
        // Re-read preferences: the user may have just changed them in SettingsActivity
        val name = Prefs.userName(this)
        supportActionBar?.title = if (name.isBlank()) getString(R.string.app_name)
                                  else "Hi, $name"
    }

    override fun onPause()   { super.onPause();   Log.d(tag, "onPause") }

    override fun onStop() {
        super.onStop()
        Log.d(tag, "onStop: unregistering receivers")
        unregisterReceiver(airplaneReceiver)
        unregisterReceiver(syncReceiver)
    }

    override fun onDestroy() { super.onDestroy(); Log.d(tag, "onDestroy") }

    // --- Menu ---------------------------------------------------------------
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.action_sync -> {
            // Start a Service with an explicit Intent
            startService(Intent(this, SyncService::class.java))
            toast("Syncing…")
            true
        }
        R.id.action_remind -> {
            val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(10, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(this).enqueue(request)
            toast("Reminder scheduled in 10 s (you can close the app)")
            true
        }
        R.id.action_settings -> {
            startActivity(Intent(this, SettingsActivity::class.java))
            true
        }
        else -> super.onOptionsItemSelected(item)
    }

    // --- Fragment navigation (called by TaskListFragment) -------------------
    fun showAddTask() {
        supportFragmentManager.commit {
            setCustomAnimations(
                android.R.anim.slide_in_left, android.R.anim.fade_out,
                android.R.anim.fade_in, android.R.anim.slide_out_right
            )
            replace(R.id.fragment_container, AddTaskFragment())
            addToBackStack("add")   // Back button returns to the list
        }
    }

    // --- Helpers ------------------------------------------------------------
    private fun askNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.canNotify(this)
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
