package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BiteType
import com.example.data.HabitTask
import com.example.ui.ChellehUiState
import com.example.ui.ChellehViewModel
import com.example.ui.components.HabitCycleGridReport
import com.example.ui.components.playSoftTickSound
import com.example.ui.theme.CrimsonEmergency
import com.example.ui.theme.EmeraldSmall
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.OrangeSpecial
import com.example.ui.theme.TealPrimary
import com.example.util.JalaliCalendar

@Composable
fun TrackerTabScreen(
    state: ChellehUiState,
    viewModel: ChellehViewModel,
) {
    val selectedGreg = remember(state.trackerDayOffset) {
        JalaliCalendar.todayGregorian().plusDays(state.trackerDayOffset)
    }
    val selectedIso = remember(selectedGreg) { selectedGreg.toIsoDateString() }
    val todayIso = remember { JalaliCalendar.todayIso() }
    val dayLogs = state.appState.logs[selectedIso].orEmpty()

    val activeHabits = remember(state.appState.tasks, selectedIso) {
        state.appState.tasks.mapNotNull { habit ->
            val st = JalaliCalendar.getHabitStatus(habit.startDateIso, selectedIso)
            if (st != null) habit to st else null
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // Date Navigation Header
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        IconButton(
                            onClick = { viewModel.shiftTrackerDay(-1) },
                            modifier = Modifier.testTag("tracker_prev_day"),
                        ) {
                            Icon(Icons.Filled.ChevronRight, contentDescription = "روز قبل")
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = JalaliCalendar.formatPersianDate(selectedGreg),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "ثبت وضعیت چله‌ها",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        IconButton(
                            onClick = { viewModel.shiftTrackerDay(1) },
                            enabled = state.trackerDayOffset < 0,
                            modifier = Modifier.testTag("tracker_next_day"),
                        ) {
                            Icon(Icons.Filled.ChevronLeft, contentDescription = "روز بعد")
                        }
                    }
                }
            }
        }

        if (state.appState.tasks.isEmpty()) {
            item {
                EmptyTrackerCard("عادتی اضافه نشده است.\nاز تب «عادت‌ها» اولین عادت خود را بسازید.")
            }
        } else if (activeHabits.isEmpty()) {
            item {
                EmptyTrackerCard("برای این تاریخ عادتی وجود ندارد.")
            }
        } else {
            items(activeHabits, key = { it.first.id }) { (habit, status) ->
                TrackerHabitCard(
                    habit = habit,
                    cycle = status.cycle,
                    dayInCycle = status.dayInCycle,
                    selectedBite = dayLogs[habit.id],
                    allLogs = state.appState.logs,
                    todayIso = todayIso,
                    onSelectBite = { bite ->
                        playSoftTickSound()
                        viewModel.toggleBiteLog(selectedIso, habit.id, bite)
                    },
                )
            }
        }
    }
}

@Composable
private fun EmptyTrackerCard(message: String) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
        )
    }
}

@Composable
private fun TrackerHabitCard(
    habit: HabitTask,
    cycle: Int,
    dayInCycle: Int,
    selectedBite: BiteType?,
    allLogs: Map<String, Map<String, BiteType>>,
    todayIso: String,
    onSelectBite: (BiteType) -> Unit,
) {
    var reportExpanded by rememberSaveable(habit.id) { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { reportExpanded = !reportExpanded }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = habit.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = TealPrimary.copy(alpha = 0.1f),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PieChart,
                                contentDescription = "نمایش جدول چله",
                                tint = TealPrimary,
                                modifier = Modifier.padding(5.dp).size(16.dp),
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = TealPrimary.copy(alpha = 0.12f),
                    ) {
                        Text(
                            text = "چله $cycle | روز $dayInCycle",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    BiteOptionPill(
                        bite = BiteType.PERFECT,
                        selected = selectedBite == BiteType.PERFECT,
                        activeColor = GoldAccent,
                        onClick = { onSelectBite(BiteType.PERFECT) },
                        modifier = Modifier.weight(1f),
                    )
                    BiteOptionPill(
                        bite = BiteType.SMALL,
                        selected = selectedBite == BiteType.SMALL,
                        activeColor = EmeraldSmall,
                        onClick = { onSelectBite(BiteType.SMALL) },
                        modifier = Modifier.weight(1f),
                    )
                    BiteOptionPill(
                        bite = BiteType.SPECIAL,
                        selected = selectedBite == BiteType.SPECIAL,
                        activeColor = OrangeSpecial,
                        onClick = { onSelectBite(BiteType.SPECIAL) },
                        modifier = Modifier.weight(1f),
                    )
                    BiteOptionPill(
                        bite = BiteType.EMERGENCY,
                        selected = selectedBite == BiteType.EMERGENCY,
                        activeColor = CrimsonEmergency,
                        onClick = { onSelectBite(BiteType.EMERGENCY) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            AnimatedVisibility(visible = reportExpanded) {
                val reportStatus = remember(habit.startDateIso, todayIso) {
                    JalaliCalendar.getHabitStatus(habit.startDateIso, todayIso)
                }
                if (reportStatus != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .padding(16.dp),
                    ) {
                        HorizontalDivider(modifier = Modifier.padding(bottom = 12.dp))
                        HabitCycleGridReport(
                            habit = habit,
                            status = reportStatus,
                            logs = allLogs,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BiteOptionPill(
    bite: BiteType,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) activeColor else MaterialTheme.colorScheme.surfaceVariant,
        shadowElevation = if (selected) 5.dp else 0.dp,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (bite == BiteType.PERFECT) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = "لقمه عالی",
                    tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            } else {
                Text(
                    text = bite.label,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}
