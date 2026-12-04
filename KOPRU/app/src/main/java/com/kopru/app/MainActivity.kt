package com.kopru.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kopru.app.data.db.AppDatabase
import com.kopru.app.data.repository.ReleaseRepository
import com.kopru.app.data.settings.ArtistSettingsStore
import com.kopru.app.ui.dashboard.DashboardScreen
import com.kopru.app.ui.dashboard.DashboardViewModel
import com.kopru.app.ui.theme.KopruTheme

class MainActivity : ComponentActivity() {
    private val dashboardFactory by lazy {
        val database = AppDatabase.getInstance(applicationContext)
        val settingsStore = ArtistSettingsStore(applicationContext)
        val repository = ReleaseRepository(
            releaseDao = database.releaseBatchDao(),
            trackDao = database.trackItemDao(),
            streamMetricDao = database.streamMetricDao(),
            cashFlowDao = database.cashFlowDao()
        )
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(DashboardViewModel::class.java)) {
                    return DashboardViewModel(repository, settingsStore) as T
                }
                throw IllegalArgumentException("Bilinmeyen ViewModel: ${modelClass.name}")
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            KopruTheme {
                val dashboardViewModel: DashboardViewModel = viewModel(factory = dashboardFactory)
                DashboardScreen(viewModel = dashboardViewModel)
            }
        }
    }
}
