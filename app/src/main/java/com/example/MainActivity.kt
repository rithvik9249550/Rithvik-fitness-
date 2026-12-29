package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.preferences.LiquidGlassSettings
import com.example.ui.components.AmbientAuroraBackground
import com.example.ui.components.FloatingGlassBottomBar
import com.example.ui.components.FloatingRestTimer
import com.example.ui.components.GlassNavItem
import com.example.ui.components.ProvideGyroTilt
import com.example.ui.components.ThemeCustomizerSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DietScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.WorkoutScreen
import com.example.ui.theme.BetterEverydayTheme
import com.example.ui.theme.LocalLiquidGlassSettings
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

object AppRoutes {
    const val TODAY = "today"
    const val WORKOUT = "workout"
    const val CALENDAR = "calendar"
    const val PROGRESS = "progress"
    const val DIET = "diet"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as BetterEverydayApp).container

        setContent {
            val settings by appContainer.themePreferences.settingsFlow
                .collectAsStateWithLifecycle(initialValue = LiquidGlassSettings())

            BetterEverydayTheme(settings = settings) {
                ProvideGyroTilt {
                    AmbientAuroraBackground {
                        BetterEverydayRoot(appContainer = appContainer)
                    }
                }
            }
        }
    }
}

@Composable
private fun BetterEverydayRoot(appContainer: com.example.di.AppContainer) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var showCustomizer by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            val vm: MainViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer { MainViewModel(appContainer, uid) }
                }
            )
            MainShell(
                viewModel = vm,
                onOpenCustomizer = { showCustomizer = true },
                onSignedOut = { currentUser = null }
            )
        }
    }

    if (showCustomizer) {
        ThemeCustomizerSheet(
            prefsRepo = appContainer.themePreferences,
            onDismiss = { showCustomizer = false }
        )
    }
}

@Composable
private fun MainShell(
    viewModel: MainViewModel,
    onOpenCustomizer: () -> Unit,
    onSignedOut: () -> Unit
) {
    val settings = LocalLiquidGlassSettings.current
    var selectedTab by remember { mutableStateOf(AppRoutes.TODAY) }
    var showProfile by remember { mutableStateOf(false) }

    val restTimer by viewModel.restTimer.collectAsStateWithLifecycle()
    val toastMsg by viewModel.toastMessage.collectAsStateWithLifecycle()

    LaunchedEffect(toastMsg) {
        if (toastMsg != null) {
            delay(2800L)
            viewModel.clearToast()
        }
    }

    val navItems = remember {
        listOf(
            GlassNavItem(AppRoutes.TODAY, "Today", Icons.Outlined.Home, Icons.Filled.Home),
            GlassNavItem(AppRoutes.WORKOUT, "Workout", Icons.Outlined.FitnessCenter, Icons.Filled.FitnessCenter),
            GlassNavItem(AppRoutes.CALENDAR, "Calendar", Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth),
            GlassNavItem(AppRoutes.PROGRESS, "Progress", Icons.Outlined.ShowChart, Icons.Filled.ShowChart),
            GlassNavItem(AppRoutes.DIET, "Diet", Icons.Outlined.Restaurant, Icons.Filled.Restaurant)
        )
    }

    if (showProfile) {
        ProfileSettingsScreen(
            viewModel = viewModel,
            onBack = { showProfile = false },
            onOpenCustomizer = onOpenCustomizer,
            onSignedOut = {
                showProfile = false
                onSignedOut()
            }
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            Crossfade(targetState = selectedTab, label = "tab_crossfade") { route ->
                when (route) {
                    AppRoutes.TODAY -> TodayScreen(
                        viewModel = viewModel,
                        onOpenWorkout = { selectedTab = AppRoutes.WORKOUT },
                        onOpenDiet = { selectedTab = AppRoutes.DIET },
                        onOpenProfile = { showProfile = true },
                        onOpenCustomizer = onOpenCustomizer
                    )
                    AppRoutes.WORKOUT -> WorkoutScreen(viewModel = viewModel)
                    AppRoutes.CALENDAR -> CalendarScreen(viewModel = viewModel)
                    AppRoutes.PROGRESS -> ProgressScreen(viewModel = viewModel)
                    AppRoutes.DIET -> DietScreen(viewModel = viewModel)
                }
            }
        }

        // Floating Rest Timer above the bottom nav bar
        FloatingRestTimer(
            state = restTimer,
            onStartPreset = { viewModel.startRestTimer(it) },
            onTogglePause = { viewModel.toggleRestTimerPause() },
            onReset = { viewModel.startRestTimer(restTimer.totalSeconds) },
            onDismiss = { viewModel.dismissRestTimer() },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 90.dp)
        )

        // Floating Liquid Glass 5-Tab Bottom Navigation Bar
        FloatingGlassBottomBar(
            items = navItems,
            selectedRoute = selectedTab,
            onSelect = { selectedTab = it },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // Floating feedback toast pill
        AnimatedVisibility(
            visible = toastMsg != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 12.dp, start = 20.dp, end = 20.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (settings.darkMode) Color(0xEE101828) else Color(0xF5FFFFFF),
                shadowElevation = 10.dp
            ) {
                Text(
                    text = toastMsg.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }
    }
}
