package com.example.lifelink

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.example.lifelink.alerts.NotificationHelper
import com.example.lifelink.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NotificationHelper.createChannel(this)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.navHostFragment) as NavHostFragment
        navController = navHostFragment.navController

        // Bind Bottom Navigation View with NavController
        binding.bottomNavigationView.setupWithNavController(navController)

        binding.btnTopSettings.setOnClickListener {
            if (navController.currentDestination?.id != R.id.settingsFragment) {
                navController.navigate(R.id.settingsFragment)
            }
        }
        binding.btnTopAlerts.setOnClickListener {
            if (navController.currentDestination?.id != R.id.allRequestsFragment) {
                navController.navigate(R.id.allRequestsFragment)
            }
        }

        // Hide Top Bar and Bottom Navigation on Splash, Onboarding, and Auth screens
        navController.addOnDestinationChangedListener { _, destination, _ ->
            when (destination.id) {
                R.id.splashFragment, R.id.onboardingFragment, R.id.loginFragment, R.id.registerFragment, R.id.verifyEmailFragment -> {
                    binding.layoutTopBar.visibility = View.GONE
                    binding.bottomNavDivider.visibility = View.GONE
                    binding.bottomNavigationView.visibility = View.GONE
                }
                else -> {
                    binding.layoutTopBar.visibility = View.VISIBLE
                    binding.bottomNavDivider.visibility = View.VISIBLE
                    binding.bottomNavigationView.visibility = View.VISIBLE
                }
            }
        }

        handleNotificationIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val destId = intent?.getIntExtra(NotificationHelper.EXTRA_OPEN_DESTINATION, 0) ?: 0
        if (destId != 0 && ::navController.isInitialized) {
            navController.navigate(destId)
            intent?.removeExtra(NotificationHelper.EXTRA_OPEN_DESTINATION)
        }
    }
}
