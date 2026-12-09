package com.example.conceptsdemo.ui

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.example.conceptsdemo.databinding.ActivitySettingsBinding
import com.example.conceptsdemo.util.Prefs

/**
 * CONCEPT: SharedPreferences + runtime theming.
 * COMBINATION: the name saved here is read by MainActivity.onResume,
 * which runs automatically when the user comes back (Activity lifecycle).
 */
class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        binding.nameInput.setText(Prefs.userName(this))
        binding.darkSwitch.isChecked = Prefs.isDarkMode(this)

        binding.saveButton.setOnClickListener {
            val dark = binding.darkSwitch.isChecked
            Prefs.save(this, binding.nameInput.text?.toString()?.trim().orEmpty(), dark)
            AppCompatDelegate.setDefaultNightMode(
                if (dark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
