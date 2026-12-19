package co.resume

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import co.resume.ads.AdManager
import co.resume.analytics.Analytics
import co.resume.data.migration.TinyDbImporter
import co.resume.navigation.RootNavHost
import co.resume.navigation.Screen
import co.resume.ui.component.AiQuotaHost
import co.resume.ui.theme.AppBackground
import co.resume.ui.theme.ResumeBuilderTheme
import co.resume.ui.theme.ThemeManager
import co.resume.ui.theme.appBackgroundEdgeColors
import co.resume.ui.theme.isAppInDarkTheme
import co.resume.utils.Constants
import co.resume.utils.LanguageManager
import co.resume.utils.SharedPref
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var tinyDbImporter: TinyDbImporter
    @Inject lateinit var adManager: AdManager
    @Inject lateinit var sharedPref: SharedPref

    /**
     * Called before onCreate — wraps the base context with the saved locale so that
     * all string resources and Compose stringResource() calls resolve in the right language.
     */
    override fun attachBaseContext(newBase: Context) {
        val code = LanguageManager.getSavedLanguageCode(newBase)
        super.attachBaseContext(LanguageManager.wrap(newBase, code))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        ThemeManager.load(this)
        lifecycleScope.launch { tinyDbImporter.importIfNeeded() }
        adManager.preload()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) { adManager.runInterstitialTimer(this@MainActivity) }
        }

        val onboardingDone = sharedPref.getBoolean(Constants.ONBOARDING_DONE, false)
        val startDestination = if (onboardingDone) Screen.Dashboard.route else Screen.Onboarding.route

        setContent {
            ResumeBuilderTheme {
                val dark = isAppInDarkTheme()
                // Paint the system bars with the page's own gradient ends so the status bar blends
                // into the background (top color) and the nav bar into its bottom, in both themes.
                val (barTop, barBottom) = appBackgroundEdgeColors()
                SideEffect {
                    window.statusBarColor = barTop.toArgb()
                    window.navigationBarColor = barBottom.toArgb()
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !dark
                        isAppearanceLightNavigationBars = !dark
                    }
                }
                // Single static themed background painted once behind the whole nav host.
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onBackground
                ) {
                    AppBackground()
                    // Android 15+ draws the app under the system bars: keep every screen inside them
                    // (and above the keyboard), while the background above still fills the window.
                    Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                        RootNavHost(
                            startDestination = startDestination,
                            onLanguageSelected = { code -> applyLanguageAndRestart(code) },
                            onOnboardingFinished = {
                                sharedPref.saveBoolean(Constants.ONBOARDING_DONE, true)
                                Analytics.logEvent(Analytics.Event.ONBOARDING_COMPLETED)
                            }
                        )
                    }
                    AiQuotaHost(this@MainActivity, adManager)
                }
            }
        }
    }

    private fun applyLanguageAndRestart(languageCode: String) {
        Analytics.logEvent(Analytics.Event.LANGUAGE_CHANGED, mapOf(Analytics.Param.LANGUAGE_CODE to languageCode))
        getSharedPreferences("Settings", Context.MODE_PRIVATE)
            .edit()
            .putString(Constants.APP_LANG, languageCode)
            .apply()
        startActivity(Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        })
        finishAffinity()
    }
}
