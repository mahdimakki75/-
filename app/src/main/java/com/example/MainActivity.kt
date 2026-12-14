package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ChellehStorageRepository
import com.example.ui.AppStage
import com.example.ui.ChellehViewModel
import com.example.ui.screens.ChellehMainScreen
import com.example.ui.screens.OnboardingTutorialScreen
import com.example.ui.screens.WelcomeOverlayScreen
import com.example.ui.theme.ChellehNeshinTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = ChellehStorageRepository(applicationContext)

        setContent {
            val viewModel: ChellehViewModel = viewModel(
                factory = ChellehViewModel.Factory(
                    appContext = applicationContext,
                    repository = repository,
                )
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            ChellehNeshinTheme(
                darkTheme = uiState.isDarkMode,
                fontScaleMultiplier = uiState.fontScale.scale,
            ) {
                ChellehNeshinRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun ChellehNeshinRoot(viewModel: ChellehViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Crossfade(
        targetState = uiState.stage,
        label = "app_stage_crossfade",
    ) { currentStage ->
        when (currentStage) {
            AppStage.Loading -> {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.loading_app),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            AppStage.OnboardingTutorial -> {
                OnboardingTutorialScreen(
                    onFinishTutorial = viewModel::finishTutorial,
                )
            }

            AppStage.Welcome -> {
                WelcomeOverlayScreen(
                    quote = uiState.currentQuote,
                    hasPin = uiState.pin != null,
                    onEnter = viewModel::enterFromWelcome,
                )
            }

            AppStage.MainApp -> {
                ChellehMainScreen(
                    state = uiState,
                    viewModel = viewModel,
                )
            }
        }
    }
}
