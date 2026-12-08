package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.StudioAiRepository
import com.example.ai.configureAppCheck
import com.example.data.ProjectRepository
import com.example.data.StudioDatabase
import com.example.ui.StudioScreen
import com.example.ui.StudioViewModel
import com.example.ui.theme.Studio2DTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        val db = StudioDatabase.getInstance(applicationContext)
        val projectRepository = ProjectRepository(db.projectDao())
        val aiRepository = StudioAiRepository()

        setContent {
            Studio2DTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val studioViewModel: StudioViewModel = viewModel(
                        factory = StudioViewModel.Factory(
                            projectRepository = projectRepository,
                            aiRepository = aiRepository
                        )
                    )
                    StudioScreen(viewModel = studioViewModel)
                }
            }
        }
    }
}
