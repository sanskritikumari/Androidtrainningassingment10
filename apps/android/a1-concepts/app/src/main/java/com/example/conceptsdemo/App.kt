package com.example.conceptsdemo

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.example.conceptsdemo.util.NotificationHelper
import com.example.conceptsdemo.util.Prefs

/**
 * CONCEPT: Application class.
 * Created once, before any Activity/Service. Good place for app-wide setup.
 *
 * COMBINATION: SharedPreferences (Prefs) + Notifications + Theming are all
 * initialised here so every component can rely on them.
 */
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannel(this)

        // Apply the theme the user saved in SettingsActivity
        AppCompatDelegate.setDefaultNightMode(
            if (Prefs.isDarkMode(this)) AppCompatDelegate.MODE_NIGHT_YES
            else AppCompatDelegate.MODE_NIGHT_NO
        )
    }
}
