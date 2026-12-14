package com.example.progr3ssapp

import android.Manifest
import android.animation.ObjectAnimator
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.animation.doOnEnd
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.example.progr3ssapp.network.AuthRepository
import com.example.progr3ssapp.network.RefreshResult
import com.example.progr3ssapp.network.RetrofitClient
import com.example.progr3ssapp.ui.theme.Progr3ssAppTheme
import com.example.progr3ssapp.utils.SessionManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    // Becomes true once the saved login has been checked; until then the splash stays up
    private var sessionChecked by mutableStateOf(false)

    // Android 17+ silently blocks local network access unless this is granted
    private val requestLocalNetworkPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) {
                Toast.makeText(
                    this,
                    "Local network access is required to reach the backend server",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        RetrofitClient.init(applicationContext) // lets every request carry the saved token
        requestLocalNetworkPermissionIfNeeded()

        // Keep the splash on screen while we check (and renew) the saved login
        lifecycleScope.launch {
            checkSession()
            sessionChecked = true
        }
        splashScreen.setKeepOnScreenCondition { !sessionChecked }

        splashScreen.setOnExitAnimationListener { provider ->
            ObjectAnimator.ofFloat(provider.view, View.ALPHA, 1f, 0f).apply {
                duration = 500L
                interpolator = AccelerateDecelerateInterpolator()
                doOnEnd { provider.remove() }
                start()
            }
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            Progr3ssAppTheme {
                // Only build the screens after the check, so the NavGraph knows
                // whether to start on Home (still logged in) or on Login
                if (sessionChecked) {
                    AppNavGraph()
                }
            }
        }
    }

    // Auto-login (spec, splash screen): if a login is saved, ask the backend for fresh tokens.
    private suspend fun checkSession() {
        val startedAt = System.currentTimeMillis()
        val session = SessionManager.getInstance(applicationContext)
        val refreshToken = session.refreshToken

        if (session.isLoggedIn && !refreshToken.isNullOrEmpty()) {
            when (val result = AuthRepository().refreshTokens(refreshToken)) {
                is RefreshResult.Success ->
                    session.saveTokens(result.tokens.accessToken, result.tokens.refreshToken)
                RefreshResult.Rejected ->
                    session.clear()   // login expired or logged out elsewhere: show Login
                RefreshResult.Failed ->
                    Unit              // backend not reachable: keep the saved login for now
            }
        }

        // Show the splash for at least a moment, so it doesn't just flash
        val elapsed = System.currentTimeMillis() - startedAt
        if (elapsed < 800) delay(800 - elapsed)
    }

    private fun requestLocalNetworkPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA &&
            checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            requestLocalNetworkPermission.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
        }
    }
}