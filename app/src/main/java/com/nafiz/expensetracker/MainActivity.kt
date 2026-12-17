package com.nafiz.expensetracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nafiz.expensetracker.core.datastore.UserPreferencesDataStore
import com.nafiz.expensetracker.core.designsystem.MyExpenseTrackerTheme
import com.nafiz.expensetracker.core.navigation.AppNavGraph
import com.nafiz.expensetracker.domain.model.UserProfileAndPreferences
import dagger.hilt.android.AndroidEntryPoint
import java.io.File
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var preferencesDataStore: UserPreferencesDataStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs by preferencesDataStore.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = UserProfileAndPreferences()
            )
            val hasWallpaper = prefs.wallpaperPath?.let { File(it).exists() } == true

            MyExpenseTrackerTheme(
                themePreference = prefs.themePreference,
                hasWallpaper = hasWallpaper
            ) {
                AppNavGraph(prefs = prefs)
            }
        }
    }
}
