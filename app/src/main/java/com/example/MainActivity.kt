package com.example

import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppContainer
import com.example.ui.CalculatorApp
import com.example.ui.CalculatorViewModel
import com.example.ui.theme.resolveThemeBackgroundColor

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Apply cached theme background before super/setContent so reopening from RAM never flashes default light/blue.
        val cachedTheme = AppContainer.getInstance(applicationContext).settingsRepository.readCachedThemeSettings()
        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val initialBg = resolveThemeBackgroundColor(cachedTheme.themeMode, systemDark)
        window.setBackgroundDrawable(ColorDrawable(initialBg.toArgb()))

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            val lightBars = initialBg.luminance() > 0.5f
            isAppearanceLightStatusBars = lightBars
            isAppearanceLightNavigationBars = lightBars
        }
        setContent {
            val calculatorViewModel: CalculatorViewModel = viewModel(
                factory = CalculatorViewModel.Factory()
            )
            CalculatorApp(viewModel = calculatorViewModel)
        }
    }
}
