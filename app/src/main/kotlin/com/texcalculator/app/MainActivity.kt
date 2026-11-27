package com.texcalculator.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.os.LocaleListCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.texcalculator.app.ui.TexAppViewModel
import com.texcalculator.app.ui.navigation.TexNavHost
import com.texcalculator.app.ui.theme.TexCalculatorTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: TexAppViewModel = hiltViewModel()
            val prefs by viewModel.preferences.collectAsState()

            LaunchedEffect(prefs.language) {
                val currentTags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
                if (currentTags != prefs.language.code) {
                    AppCompatDelegate.setApplicationLocales(
                        LocaleListCompat.forLanguageTags(prefs.language.code)
                    )
                }
            }

            TexCalculatorTheme(themeMode = prefs.themeMode) {
                TexNavHost(viewModel = viewModel)
            }
        }
    }
}
