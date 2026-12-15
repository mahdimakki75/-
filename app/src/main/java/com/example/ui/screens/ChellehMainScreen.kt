package com.example.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MainTab
import com.example.ui.ChellehUiState
import com.example.ui.ChellehViewModel
import com.example.ui.theme.CardDark
import com.example.ui.theme.TealDark
import com.example.ui.theme.TealLight
import com.example.ui.theme.TealPrimary

private fun tabIcon(tab: MainTab): ImageVector = when (tab) {
    MainTab.HOME -> Icons.Filled.Home
    MainTab.HABITS -> Icons.Filled.FormatListBulleted
    MainTab.TRACKER -> Icons.Filled.EventAvailable
    MainTab.PROGRAMS -> Icons.Filled.CalendarMonth
    MainTab.REPORT -> Icons.Filled.PieChart
}

@Composable
fun ChellehMainScreen(
    state: ChellehUiState,
    viewModel: ChellehViewModel,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val availableWidth = maxWidth
        val isLandscape = availableWidth > maxHeight && availableWidth >= 560.dp

        if (isLandscape) {
            // In RTL LayoutDirection:
            // First child in Row = visual RIGHT (Header)
            // Middle child in Row = visual CENTER (Main content, centered & optimized for landscape)
            // Last child in Row = visual LEFT (Footer / vertical navigation menu)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.displayCutout),
            ) {
                // Visual RIGHT: Header rail
                LandscapeChellehHeaderRail(
                    isDarkMode = state.isDarkMode,
                    modifier = Modifier
                        .width(if (availableWidth >= 840.dp) 188.dp else 156.dp)
                        .fillMaxHeight(),
                )

                // Visual CENTER: Centered main content with full landscape height
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    TabContentHost(
                        state = state,
                        viewModel = viewModel,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 640.dp),
                    )

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }

                // Visual LEFT: Footer moved to left side as a vertical translucent rail
                LandscapeLeftFooterNav(
                    selectedTab = state.selectedTab,
                    onSelectTab = viewModel::selectTab,
                    modifier = Modifier
                        .width(if (availableWidth >= 840.dp) 96.dp else 84.dp)
                        .fillMaxHeight(),
                )
            }
        } else {
            Scaffold(
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(bottom = 86.dp),
                    )
                },
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = { ChellehHeader(isDarkMode = state.isDarkMode) },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        TabContentHost(
                            state = state,
                            viewModel = viewModel,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 640.dp),
                        )
                    }

                    // Soft misty/blurred fade backdrop behind and underneath the bottom menu
                    val fadeBg = MaterialTheme.colorScheme.background
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color.Transparent,
                                        0.28f to fadeBg.copy(alpha = 0.58f),
                                        0.62f to fadeBg.copy(alpha = 0.88f),
                                        1.0f to fadeBg.copy(alpha = 0.98f),
                                    )
                                )
                            )
                            .navigationBarsPadding()
                            .padding(top = 24.dp, bottom = 12.dp, start = 16.dp, end = 16.dp),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        FloatingChellehBottomNav(
                            selectedTab = state.selectedTab,
                            onSelectTab = viewModel::selectTab,
                            modifier = Modifier.widthIn(max = 600.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChellehHeader(isDarkMode: Boolean) {
    val headerModifier = if (isDarkMode) {
        Modifier.background(CardDark)
    } else {
        Modifier.background(Brush.linearGradient(colors = listOf(TealPrimary, TealDark)))
    }

    Surface(
        shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
        shadowElevation = if (isDarkMode) 0.dp else 10.dp,
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(headerModifier)
                .statusBarsPadding()
                .padding(top = 12.dp, bottom = 16.dp, start = 20.dp, end = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "چله‌نشین",
                style = MaterialTheme.typography.headlineMedium,
                color = if (isDarkMode) TealLight else Color.White,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "مدیریت هوشمند عادت‌سازی",
                style = MaterialTheme.typography.bodySmall,
                color = if (isDarkMode) TealLight.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun LandscapeChellehHeaderRail(
    isDarkMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val headerModifier = if (isDarkMode) {
        Modifier.background(CardDark)
    } else {
        Modifier.background(Brush.verticalGradient(colors = listOf(TealPrimary, TealDark)))
    }

    // In RTL, topEnd/bottomEnd are on the visual left edge (facing center content)
    Surface(
        shape = RoundedCornerShape(topEnd = 32.dp, bottomEnd = 32.dp),
        shadowElevation = if (isDarkMode) 0.dp else 10.dp,
        color = Color.Transparent,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(headerModifier)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "چله‌نشین",
                style = MaterialTheme.typography.headlineSmall,
                color = if (isDarkMode) TealLight else Color.White,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (isDarkMode) TealLight.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.55f)),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "مدیریت هوشمند\nعادت‌سازی",
                style = MaterialTheme.typography.bodySmall,
                color = if (isDarkMode) TealLight.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun LandscapeLeftFooterNav(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    // In RTL, topStart/bottomStart are on the visual right edge (facing center content)
    Box(
        modifier = modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(vertical = 10.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)),
            shadowElevation = 12.dp,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp, horizontal = 5.dp),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MainTab.entries.forEach { tab ->
                    val active = tab == selectedTab
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                else Color.Transparent
                            )
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 8.dp, horizontal = 2.dp)
                            .testTag("nav_tab_${tab.name.lowercase()}"),
                    ) {
                        Icon(
                            imageVector = tabIcon(tab),
                            contentDescription = tab.title,
                            tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = tab.title,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 9.5.sp,
                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                            ),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingChellehBottomNav(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)),
        shadowElevation = 14.dp,
        tonalElevation = 6.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MainTab.entries.forEach { tab ->
                val active = tab == selectedTab
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)
                            else Color.Transparent
                        )
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 8.dp, horizontal = 2.dp)
                        .testTag("nav_tab_${tab.name.lowercase()}"),
                ) {
                    Icon(
                        imageVector = tabIcon(tab),
                        contentDescription = tab.title,
                        tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = tab.title,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 10.5.sp,
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                        ),
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun TabContentHost(
    state: ChellehUiState,
    viewModel: ChellehViewModel,
    modifier: Modifier = Modifier,
) {
    Crossfade(
        targetState = state.selectedTab,
        label = "main_tab_crossfade",
        modifier = modifier,
    ) { tab ->
        when (tab) {
            MainTab.HOME -> HomeTabScreen(state = state, viewModel = viewModel)
            MainTab.HABITS -> HabitsTabScreen(state = state, viewModel = viewModel)
            MainTab.TRACKER -> TrackerTabScreen(state = state, viewModel = viewModel)
            MainTab.PROGRAMS -> ProgramsTabScreen(state = state, viewModel = viewModel)
            MainTab.REPORT -> ReportTabScreen(state = state, viewModel = viewModel)
        }
    }
}
