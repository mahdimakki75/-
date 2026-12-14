package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.BiteDefs
import com.example.data.HabitTask
import com.example.ui.ChellehUiState
import com.example.ui.ChellehViewModel
import com.example.ui.components.CompactDropdownSelector
import com.example.ui.components.JalaliDatePickerRow
import com.example.ui.theme.CrimsonEmergency
import com.example.ui.theme.EmeraldSmall
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.OrangeSpecial
import com.example.ui.theme.TealDark
import com.example.ui.theme.TealPrimary
import com.example.util.JalaliCalendar

@Composable
fun HabitsTabScreen(
    state: ChellehUiState,
    viewModel: ChellehViewModel,
) {
    val todayJ = remember {
        val g = JalaliCalendar.todayGregorian()
        JalaliCalendar.g2j(g.year, g.month, g.day)
    }

    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var habitName by rememberSaveable { mutableStateOf("") }
    var useCustomDate by rememberSaveable { mutableStateOf(false) }
    var selDay by rememberSaveable { mutableIntStateOf(todayJ.day) }
    var selMonth by rememberSaveable { mutableIntStateOf(todayJ.month) }
    var selYear by rememberSaveable { mutableIntStateOf(todayJ.year) }
    var habitPendingDelete by remember { mutableStateOf<HabitTask?>(null) }

    val resetForm = {
        editingId = null
        habitName = ""
        useCustomDate = false
        selDay = todayJ.day
        selMonth = todayJ.month
        selYear = todayJ.year
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // Add/Edit Habit Card
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = habitName,
                        onValueChange = { habitName = it },
                        placeholder = { Text("عادت جدید (مثال: ورزش، قرآن...)") },
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TealPrimary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("habit_name_input"),
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = TealPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text("شروع از:", style = MaterialTheme.typography.labelLarge)
                        CompactDropdownSelector(
                            selectedLabel = if (useCustomDate) "انتخاب تاریخ" else "همین امروز",
                            options = listOf(false to "همین امروز", true to "انتخاب تاریخ"),
                            onSelect = { useCustomDate = it },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    AnimatedVisibility(visible = useCustomDate) {
                        JalaliDatePickerRow(
                            day = selDay,
                            month = selMonth,
                            year = selYear,
                            onDateChange = { d, m, y ->
                                selDay = d
                                selMonth = m
                                selYear = y
                            },
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Button(
                            onClick = {
                                if (habitName.isNotBlank()) {
                                    val iso = if (useCustomDate) {
                                        JalaliCalendar.j2g(selYear, selMonth, selDay).toIsoDateString()
                                    } else {
                                        JalaliCalendar.todayIso()
                                    }
                                    viewModel.addOrUpdateHabit(editingId, habitName, iso)
                                    resetForm()
                                }
                            },
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TealDark, contentColor = Color.White),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("add_habit_button"),
                        ) {
                            Text(
                                text = if (editingId != null) "ذخیره تغییرات" else "افزودن عادت",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }

                        if (editingId != null) {
                            OutlinedButton(
                                onClick = resetForm,
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("cancel_edit_habit_button"),
                            ) {
                                Text("انصراف", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        if (state.appState.tasks.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "عادتی ثبت نشده است.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                    )
                }
            }
        } else {
            itemsIndexed(state.appState.tasks, key = { _, t -> t.id }) { index, habit ->
                HabitItemCard(
                    habit = habit,
                    isFirst = index == 0,
                    isLast = index == state.appState.tasks.lastIndex,
                    onMoveUp = { viewModel.moveHabit(habit.id, -1) },
                    onMoveDown = { viewModel.moveHabit(habit.id, 1) },
                    onEdit = {
                        editingId = habit.id
                        habitName = habit.name
                        useCustomDate = true
                        val g = JalaliCalendar.parseIsoDate(habit.startDateIso) ?: JalaliCalendar.todayGregorian()
                        val j = JalaliCalendar.g2j(g.year, g.month, g.day)
                        selDay = j.day
                        selMonth = j.month
                        selYear = j.year
                    },
                    onDelete = { habitPendingDelete = habit },
                    onUpdateBiteDefs = { defs -> viewModel.updateHabitBiteDefs(habit.id, defs) },
                )
            }
        }
    }

    habitPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { habitPendingDelete = null },
            title = { Text("حذف عادت", style = MaterialTheme.typography.titleLarge) },
            text = { Text("آیا از حذف کامل عادت «${target.name}» اطمینان دارید؟", style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteHabit(target.id)
                        if (editingId == target.id) resetForm()
                        habitPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonEmergency),
                ) { Text("حذف کن") }
            },
            dismissButton = {
                TextButton(onClick = { habitPendingDelete = null }) { Text("انصراف") }
            },
        )
    }
}

@Composable
private fun HabitItemCard(
    habit: HabitTask,
    isFirst: Boolean,
    isLast: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onUpdateBiteDefs: (BiteDefs) -> Unit,
) {
    var expanded by rememberSaveable(habit.id) { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = habit.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "شروع: ${JalaliCalendar.formatPersianDateFromIso(habit.startDateIso)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        IconButton(
                            onClick = onMoveUp,
                            enabled = !isFirst,
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "بالا", modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = onMoveDown,
                            enabled = !isLast,
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "پایین", modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF3B82F6).copy(alpha = 0.12f),
                    ) {
                        IconButton(onClick = onEdit, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Filled.Edit, contentDescription = "ویرایش", tint = Color(0xFF3B82F6), modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CrimsonEmergency.copy(alpha = 0.12f),
                    ) {
                        IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = CrimsonEmergency, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HorizontalDivider()
                    Text(
                        text = "تعریف لقمه‌های این عادت:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "لقمه عالی (ستاره) نیازی به تعریف ندارد.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    BiteDefField(
                        label = "لقمه کوچک:",
                        value = habit.biteDefs.small,
                        accentColor = EmeraldSmall,
                        onValueChange = { onUpdateBiteDefs(habit.biteDefs.copy(small = it)) },
                    )
                    BiteDefField(
                        label = "لقمه ویژه:",
                        value = habit.biteDefs.special,
                        accentColor = OrangeSpecial,
                        onValueChange = { onUpdateBiteDefs(habit.biteDefs.copy(special = it)) },
                    )
                    BiteDefField(
                        label = "لقمه اضطراری:",
                        value = habit.biteDefs.emergency,
                        accentColor = CrimsonEmergency,
                        onValueChange = { onUpdateBiteDefs(habit.biteDefs.copy(emergency = it)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun BiteDefField(
    label: String,
    value: String,
    accentColor: Color,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(label, color = accentColor.copy(alpha = 0.8f)) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = accentColor,
            unfocusedBorderColor = accentColor.copy(alpha = 0.35f),
            focusedContainerColor = accentColor.copy(alpha = 0.06f),
            unfocusedContainerColor = accentColor.copy(alpha = 0.06f),
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}
