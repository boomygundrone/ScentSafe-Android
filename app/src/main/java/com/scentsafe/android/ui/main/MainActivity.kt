package com.scentsafe.android.ui.main

import android.content.res.Configuration
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.scentsafe.android.R
import com.scentsafe.android.data.PreferencesManager
import com.scentsafe.android.databinding.ActivityMainBinding
import com.scentsafe.android.ui.dialog.SleepCheckDialog
import com.scentsafe.android.viewmodel.*
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    @Inject
    lateinit var preferencesManager: PreferencesManager

    val drowsinessDetectionManager: DrowsinessDetectionManager by lazy { DrowsinessDetectionManager() }
    val faceLandmarkViewModel: FaceLandmarkViewModel by lazy { FaceLandmarkViewModel() }
    val bluetoothManager: BluetoothManager by lazy { BluetoothManager(this) }
    val soundManager: SoundManager by lazy { SoundManager(this) }
    val alertnessScoreManager: AlertnessScoreManager by lazy { AlertnessScoreManager(this) }
    val rideHistoryManager: RideHistoryManager by lazy { RideHistoryManager(this) }
    val drivingMonitor: DrivingMonitor by lazy { DrivingMonitor(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        applyThemeFromPreferences()
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupNavigation()
        showSleepCheckIfNeeded()
    }

    private fun applyThemeFromPreferences() {
        val isDark = preferencesManager.isDarkMode
        AppCompatDelegate.setDefaultNightMode(
            if (isDark) AppCompatDelegate.MODE_NIGHT_YES
            else AppCompatDelegate.MODE_NIGHT_NO
        )
    }

    private fun setupNavigation() {
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.fragmentContainer) as NavHostFragment
        val navController = navHostFragment.navController
        binding.bottomNav.setupWithNavController(navController)
    }

    private fun showSleepCheckIfNeeded() {
        if (preferencesManager.needsSleepCheck) {
            SleepCheckDialog.show(this, preferencesManager) {
                preferencesManager.markSleepChecked()
                alertnessScoreManager.applyDailySleepReplenish(it)
            }
        }
    }

    fun recreateWithTheme() {
        recreate()
    }
}
