package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.data.DatedProgram
import com.example.data.FreeProgram
import com.example.data.RecurrenceType
import com.example.notification.ChellehNotificationScheduler
import com.example.ui.ChellehUiState
import com.example.ui.ChellehViewModel
import com.example.ui.components.CompactDropdownSelector
import com.example.ui.components.JalaliDatePickerRow
import com.example.ui.components.TimePickerRow
import com.example.ui.components.playSoftTickSound
import com.example.ui.theme.CrimsonEmergency
import com.example.ui.theme.EmeraldSmall
import com.example.ui.theme.GoldWarm
import com.example.ui.theme.TealDark
import com.example.ui.theme.TealPrimary
import com.example.util.JalaliCalendar

private data class ProgramInstance(
    val id: String,
    val title: String,
    val desc: String,
    val isDated: Boolean,
    val instanceDateIso: String?,
    val isDone: Boolean,
    val recurrence: RecurrenceType,
    val subtasks: List<String>,
    val doneSubtasks: List<Int>,
    val notifyEnabled: Boolean = false,
    val notifyHour: Int = 9,
    val notifyMinute: Int = 0,
    val sourceDated: DatedProgram? = null,
    val sourceFree: FreeProgram? = null,
) {
    val cardKey: String
        get() = if (isDated) "dated_${id}_${instanceDateIso}" else "free_$id"
    val datedMoveKey: String
        get() = "${id}_${instanceDateIso}"
}

@Composable
fun ProgramsTabScreen(
    state: ChellehUiState,
    viewModel: ChellehViewModel,
) {
    val currentDensity = LocalDensity.current
    val compactFontDensity = remember(currentDensity) {
        Density(
            density = currentDensity.density,
            fontScale = (currentDensity.fontScale * 0.90f).coerceAtLeast(0.70f),
        )
    }

    CompositionLocalProvider(LocalDensity provides compactFontDensity) {
        ProgramsTabScreenContent(state = state, viewModel = viewModel)
    }
}

@Composable
private fun ProgramsTabScreenContent(
    state: ChellehUiState,
    viewModel: ChellehViewModel,
) {
    val context = LocalContext.current
    val todayGreg = remember { JalaliCalendar.todayGregorian() }
    val todayIso = remember { todayGreg.toIsoDateString() }
    val todayJ = remember { JalaliCalendar.g2j(todayGreg.year, todayGreg.month, todayGreg.day) }

    var formExpanded by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingWasDated by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var titleInput by rememberSaveable { mutableStateOf("") }
    var descInput by rememberSaveable { mutableStateOf("") }
    var subtaskInput by rememberSaveable { mutableStateOf("") }
    val tempSubtasks = remember { mutableStateListOf<String>() }
    var hasDate by rememberSaveable { mutableStateOf(false) }
    var dateMode by rememberSaveable { mutableStateOf("today") }
    var selDay by rememberSaveable { mutableIntStateOf(todayJ.day) }
    var selMonth by rememberSaveable { mutableIntStateOf(todayJ.month) }
    var selYear by rememberSaveable { mutableIntStateOf(todayJ.year) }
    var recurrence by rememberSaveable { mutableStateOf(RecurrenceType.NONE) }
    var notifyEnabled by rememberSaveable { mutableStateOf(false) }
    var notifyHour by rememberSaveable { mutableIntStateOf(9) }
    var notifyMinute by rememberSaveable { mutableIntStateOf(0) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            notifyEnabled = true
        } else {
            notifyEnabled = false
            viewModel.showStatusMessage("برای ارسال اعلان کار، مجوز نوتیفیکیشن را در تنظیمات گوشی فعال کنید.")
        }
    }

    val resetForm = {
        editingId = null
        editingWasDated = null
        titleInput = ""
        descInput = ""
        subtaskInput = ""
        tempSubtasks.clear()
        hasDate = false
        dateMode = "today"
        selDay = todayJ.day
        selMonth = todayJ.month
        selYear = todayJ.year
        recurrence = RecurrenceType.NONE
        notifyEnabled = false
        notifyHour = 9
        notifyMinute = 0
        formExpanded = false
    }

    val startEditing: (ProgramInstance) -> Unit = { inst ->
        editingId = inst.id
        editingWasDated = inst.isDated
        titleInput = inst.title
        descInput = inst.desc
        subtaskInput = ""
        tempSubtasks.clear()
        tempSubtasks.addAll(inst.subtasks)
        hasDate = inst.isDated
        recurrence = inst.recurrence
        notifyEnabled = inst.notifyEnabled
        notifyHour = inst.notifyHour
        notifyMinute = inst.notifyMinute
        if (inst.isDated && inst.sourceDated != null) {
            dateMode = "custom"
            val g = JalaliCalendar.parseIsoDate(inst.sourceDated.dateIso) ?: todayGreg
            val j = JalaliCalendar.g2j(g.year, g.month, g.day)
            selDay = j.day
            selMonth = j.month
            selYear = j.year
        } else {
            dateMode = "today"
        }
        formExpanded = true
    }

    // Compute visible month
    val (viewYear, viewMonth) = remember(state.programMonthOffset, todayJ) {
        var y = todayJ.year
        var m = todayJ.month + state.programMonthOffset
        while (m > 12) { m -= 12; y++ }
        while (m < 1) { m += 12; y-- }
        y to m
    }
    val monthKey = "$viewYear-$viewMonth"

    val (undoneFree, undoneDated, doneTasks) = remember(
        state.appState.freePrograms,
        state.appState.datedPrograms,
        state.appState.datedOrders,
        state.appState.doneOrders,
        viewYear,
        viewMonth,
    ) {
        val uFree = state.appState.freePrograms.filter { !it.done }.map { p ->
            ProgramInstance(
                id = p.id, title = p.title, desc = p.desc, isDated = false,
                instanceDateIso = null, isDone = false, recurrence = RecurrenceType.NONE,
                subtasks = p.subtasks, doneSubtasks = p.doneSubtasks,
                notifyEnabled = p.notifyEnabled, notifyHour = p.notifyHour, notifyMinute = p.notifyMinute,
                sourceFree = p,
            )
        }
        val dFree = state.appState.freePrograms.filter { it.done }.map { p ->
            ProgramInstance(
                id = p.id, title = p.title, desc = p.desc, isDated = false,
                instanceDateIso = null, isDone = true, recurrence = RecurrenceType.NONE,
                subtasks = p.subtasks, doneSubtasks = p.doneSubtasks,
                notifyEnabled = p.notifyEnabled, notifyHour = p.notifyHour, notifyMinute = p.notifyMinute,
                sourceFree = p,
            )
        }

        val uDated = mutableListOf<ProgramInstance>()
        val dDated = mutableListOf<ProgramInstance>()
        val daysInMonth = JalaliCalendar.daysInJalaliMonth(viewMonth)

        state.appState.datedPrograms.forEach { p ->
            val startG = JalaliCalendar.parseIsoDate(p.dateIso) ?: return@forEach
            val startJ = JalaliCalendar.g2j(startG.year, startG.month, startG.day)
            for (d in 1..daysInMonth) {
                val curG = JalaliCalendar.j2g(viewYear, viewMonth, d)
                val curIso = curG.toIsoDateString()
                if (curIso < p.dateIso) continue

                val matches = when (p.recurrence) {
                    RecurrenceType.NONE -> curIso == p.dateIso
                    RecurrenceType.DAILY -> true
                    RecurrenceType.WEEKLY -> {
                        val diff = JalaliCalendar.diffDays(p.dateIso, curIso) ?: -1
                        diff >= 0 && diff % 7 == 0
                    }
                    RecurrenceType.MONTHLY -> d == startJ.day || (startJ.day > daysInMonth && d == daysInMonth)
                }
                if (matches) {
                    val comp = p.completions[curIso]
                    val isDone = comp?.done ?: (p.dateIso == curIso && p.done)
                    val doneSubs = comp?.subtasks ?: emptyList()
                    val inst = ProgramInstance(
                        id = p.id, title = p.title, desc = p.desc, isDated = true,
                        instanceDateIso = curIso, isDone = isDone, recurrence = p.recurrence,
                        subtasks = p.subtasks, doneSubtasks = doneSubs,
                        notifyEnabled = p.notifyEnabled, notifyHour = p.notifyHour, notifyMinute = p.notifyMinute,
                        sourceDated = p,
                    )
                    if (isDone) dDated.add(inst) else uDated.add(inst)
                }
            }
        }

        uDated.sortBy { it.instanceDateIso }
        state.appState.datedOrders[monthKey]?.let { order ->
            uDated.sortWith(compareBy<ProgramInstance> {
                val idx = order.indexOf(it.datedMoveKey)
                if (idx == -1) Int.MAX_VALUE else idx
            }.thenBy { it.instanceDateIso })
        }

        dDated.sortBy { it.instanceDateIso }
        val allDone = (dFree + dDated).toMutableList()
        state.appState.doneOrders[monthKey]?.let { order ->
            allDone.sortWith(compareBy {
                val idx = order.indexOf(it.cardKey)
                if (idx == -1) Int.MAX_VALUE else idx
            })
        }

        Triple(uFree, uDated.toList(), allDone.toList())
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // Collapsible Add / Edit Program Form
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.2f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { formExpanded = !formExpanded }
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.EventAvailable, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (editingId != null) "ویرایش کار" else "افزودن کار جدید",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Icon(
                            imageVector = if (formExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }

                    AnimatedVisibility(visible = formExpanded) {
                        Column(
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            HorizontalDivider()
                            OutlinedTextField(
                                value = titleInput,
                                onValueChange = { titleInput = it },
                                placeholder = { Text("عنوان کار (مثلاً: خریدهای فروشگاه، تماس‌ها...)") },
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth().testTag("program_title_input"),
                            )
                            OutlinedTextField(
                                value = descInput,
                                onValueChange = { descInput = it },
                                placeholder = { Text("توضیحات (اختیاری)...") },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )

                            // Subtasks builder
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("زیردسته‌ها (چک‌لیست):", style = MaterialTheme.typography.labelLarge)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedTextField(
                                            value = subtaskInput,
                                            onValueChange = { subtaskInput = it },
                                            placeholder = { Text("مثلاً: گوجه، خیار...") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f),
                                        )
                                        Button(
                                            onClick = {
                                                val v = subtaskInput.trim()
                                                if (v.isNotEmpty()) {
                                                    tempSubtasks.add(v)
                                                    subtaskInput = ""
                                                }
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = TealPrimary.copy(alpha = 0.14f),
                                                contentColor = MaterialTheme.colorScheme.primary,
                                            ),
                                            modifier = Modifier.height(52.dp),
                                        ) { Text("افزودن", style = MaterialTheme.typography.labelLarge) }
                                    }
                                    tempSubtasks.forEachIndexed { idx, st ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(st, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                                IconButton(onClick = { tempSubtasks.removeAt(idx) }, modifier = Modifier.size(32.dp)) {
                                                    Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = CrimsonEmergency, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Timed toggle
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("کار زمان‌دار است؟", style = MaterialTheme.typography.titleMedium)
                                    Switch(
                                        checked = hasDate,
                                        onCheckedChange = { hasDate = it },
                                        colors = SwitchDefaults.colors(checkedTrackColor = TealPrimary),
                                    )
                                }
                            }

                            AnimatedVisibility(visible = hasDate) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = TealPrimary.copy(alpha = 0.06f),
                                    border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("زمان:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                            CompactDropdownSelector(
                                                selectedLabel = when (dateMode) {
                                                    "tomorrow" -> "فردا"
                                                    "custom" -> "انتخاب تاریخ دقیق"
                                                    else -> "همین امروز"
                                                },
                                                options = listOf("today" to "همین امروز", "tomorrow" to "فردا", "custom" to "انتخاب تاریخ دقیق"),
                                                onSelect = { dateMode = it },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        AnimatedVisibility(visible = dateMode == "custom") {
                                            JalaliDatePickerRow(
                                                day = selDay,
                                                month = selMonth,
                                                year = selYear,
                                                onDateChange = { d, m, y -> selDay = d; selMonth = m; selYear = y },
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("تکرار:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                            CompactDropdownSelector(
                                                selectedLabel = recurrence.label,
                                                options = RecurrenceType.entries.map { it to it.label },
                                                onSelect = { recurrence = it },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                }
                            }

                            // Notification checkbox + time selector for this task
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                val wantEnable = !notifyEnabled
                                                if (wantEnable && !ChellehNotificationScheduler.hasNotificationPermission(context) &&
                                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                                ) {
                                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                } else {
                                                    notifyEnabled = wantEnable
                                                }
                                            }
                                            .padding(vertical = 4.dp),
                                    ) {
                                        Checkbox(
                                            checked = notifyEnabled,
                                            onCheckedChange = { checked ->
                                                if (checked && !ChellehNotificationScheduler.hasNotificationPermission(context) &&
                                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                                ) {
                                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                } else {
                                                    notifyEnabled = checked
                                                }
                                            },
                                            colors = CheckboxDefaults.colors(checkedColor = TealPrimary),
                                            modifier = Modifier.testTag("program_notify_checkbox"),
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.NotificationsActive,
                                            contentDescription = null,
                                            tint = if (notifyEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "ارسال اعلان (نوتیفیکیشن) در ساعت مشخص",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }

                                    AnimatedVisibility(visible = notifyEnabled) {
                                        Column(modifier = Modifier.padding(top = 8.dp, bottom = 6.dp, start = 6.dp, end = 6.dp)) {
                                            TimePickerRow(
                                                hour = notifyHour,
                                                minute = notifyMinute,
                                                onTimeChange = { h, m ->
                                                    notifyHour = h
                                                    notifyMinute = m
                                                },
                                            )
                                        }
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        if (titleInput.isNotBlank()) {
                                            val iso = when {
                                                !hasDate -> todayIso
                                                dateMode == "tomorrow" -> todayGreg.plusDays(1).toIsoDateString()
                                                dateMode == "custom" -> JalaliCalendar.j2g(selYear, selMonth, selDay).toIsoDateString()
                                                else -> todayIso
                                            }
                                            viewModel.saveProgram(
                                                editingId = editingId,
                                                editingWasDated = editingWasDated,
                                                title = titleInput,
                                                desc = descInput,
                                                subtasks = tempSubtasks.toList(),
                                                hasDate = hasDate,
                                                dateIso = iso,
                                                recurrence = if (hasDate) recurrence else RecurrenceType.NONE,
                                                notifyEnabled = notifyEnabled,
                                                notifyHour = notifyHour,
                                                notifyMinute = notifyMinute,
                                            )
                                            resetForm()
                                        }
                                    },
                                    shape = RoundedCornerShape(18.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = TealDark, contentColor = Color.White),
                                    modifier = Modifier.weight(1.6f).height(50.dp).testTag("save_program_button"),
                                ) {
                                    Text(if (editingId != null) "ذخیره تغییرات" else "ثبت کار", style = MaterialTheme.typography.titleMedium)
                                }

                                if (editingId != null) {
                                    Button(
                                        onClick = { showDeleteConfirm = true },
                                        shape = RoundedCornerShape(18.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = CrimsonEmergency.copy(alpha = 0.14f),
                                            contentColor = CrimsonEmergency,
                                        ),
                                        modifier = Modifier.height(50.dp),
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = "حذف")
                                    }
                                    OutlinedButton(
                                        onClick = resetForm,
                                        shape = RoundedCornerShape(18.dp),
                                        modifier = Modifier.height(50.dp),
                                    ) { Text("انصراف") }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Unified Calendar & Tasks Card
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Month navigation pill
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                                IconButton(onClick = { viewModel.shiftProgramMonth(-1) }, modifier = Modifier.size(40.dp)) {
                                    Icon(Icons.Filled.ChevronRight, contentDescription = "ماه قبل")
                                }
                            }
                            Text(
                                text = "${JalaliCalendar.MONTH_NAMES[viewMonth - 1]} $viewYear",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                                IconButton(onClick = { viewModel.shiftProgramMonth(1) }, modifier = Modifier.size(40.dp)) {
                                    Icon(Icons.Filled.ChevronLeft, contentDescription = "ماه بعد")
                                }
                            }
                        }
                    }

                    if (undoneFree.isEmpty() && undoneDated.isEmpty() && doneTasks.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "در این ماه کاری ثبت نشده است.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(28.dp),
                            )
                        }
                    } else {
                        if (undoneFree.isNotEmpty()) {
                            SectionTitleRow(Icons.Filled.FormatListBulleted, "کارهای آزاد (بدون زمان)", GoldWarm)
                            val keys = undoneFree.map { it.id }
                            undoneFree.forEachIndexed { idx, inst ->
                                ProgramCardItem(
                                    inst = inst,
                                    todayIso = todayIso,
                                    isFirst = idx == 0,
                                    isLast = idx == undoneFree.lastIndex,
                                    onToggleMain = {
                                        playSoftTickSound()
                                        viewModel.toggleProgramDone(false, inst.id, null, null)
                                    },
                                    onToggleSubtask = { subIdx ->
                                        playSoftTickSound()
                                        viewModel.toggleProgramDone(false, inst.id, null, subIdx)
                                    },
                                    onMoveUp = {
                                        playSoftTickSound()
                                        viewModel.moveProgramOrder("free", monthKey, keys, inst.id, -1)
                                    },
                                    onMoveDown = {
                                        playSoftTickSound()
                                        viewModel.moveProgramOrder("free", monthKey, keys, inst.id, 1)
                                    },
                                    onEdit = { startEditing(inst) },
                                )
                            }
                        }

                        if (undoneDated.isNotEmpty()) {
                            if (undoneFree.isNotEmpty()) HorizontalDivider()
                            SectionTitleRow(Icons.Filled.CalendarMonth, "کارهای این ماه", MaterialTheme.colorScheme.primary)
                            val keys = undoneDated.map { it.datedMoveKey }
                            undoneDated.forEachIndexed { idx, inst ->
                                ProgramCardItem(
                                    inst = inst,
                                    todayIso = todayIso,
                                    isFirst = idx == 0,
                                    isLast = idx == undoneDated.lastIndex,
                                    onToggleMain = {
                                        playSoftTickSound()
                                        viewModel.toggleProgramDone(true, inst.id, inst.instanceDateIso, null)
                                    },
                                    onToggleSubtask = { subIdx ->
                                        playSoftTickSound()
                                        viewModel.toggleProgramDone(true, inst.id, inst.instanceDateIso, subIdx)
                                    },
                                    onMoveUp = {
                                        playSoftTickSound()
                                        viewModel.moveProgramOrder("dated", monthKey, keys, inst.datedMoveKey, -1)
                                    },
                                    onMoveDown = {
                                        playSoftTickSound()
                                        viewModel.moveProgramOrder("dated", monthKey, keys, inst.datedMoveKey, 1)
                                    },
                                    onEdit = { startEditing(inst) },
                                )
                            }
                        }

                        if (doneTasks.isNotEmpty()) {
                            if (undoneFree.isNotEmpty() || undoneDated.isNotEmpty()) HorizontalDivider()
                            SectionTitleRow(Icons.Filled.Check, "انجام شده‌ها", MaterialTheme.colorScheme.onSurfaceVariant)
                            val keys = doneTasks.map { it.cardKey }
                            doneTasks.forEachIndexed { idx, inst ->
                                ProgramCardItem(
                                    inst = inst,
                                    todayIso = todayIso,
                                    isFirst = idx == 0,
                                    isLast = idx == doneTasks.lastIndex,
                                    onToggleMain = {
                                        playSoftTickSound()
                                        viewModel.toggleProgramDone(inst.isDated, inst.id, inst.instanceDateIso, null)
                                    },
                                    onToggleSubtask = { subIdx ->
                                        playSoftTickSound()
                                        viewModel.toggleProgramDone(inst.isDated, inst.id, inst.instanceDateIso, subIdx)
                                    },
                                    onMoveUp = {
                                        playSoftTickSound()
                                        viewModel.moveProgramOrder("done", monthKey, keys, inst.cardKey, -1)
                                    },
                                    onMoveDown = {
                                        playSoftTickSound()
                                        viewModel.moveProgramOrder("done", monthKey, keys, inst.cardKey, 1)
                                    },
                                    onEdit = { startEditing(inst) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && editingId != null && editingWasDated != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("حذف کار", style = MaterialTheme.typography.titleLarge) },
            text = { Text("آیا از حذف این کار اطمینان دارید؟", style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteProgram(editingWasDated!!, editingId!!)
                        showDeleteConfirm = false
                        resetForm()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonEmergency),
                ) { Text("حذف کن") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("انصراف") }
            },
        )
    }
}

@Composable
private fun SectionTitleRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        Text(title, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

@Composable
private fun ProgramCardItem(
    inst: ProgramInstance,
    todayIso: String,
    isFirst: Boolean,
    isLast: Boolean,
    onToggleMain: () -> Unit,
    onToggleSubtask: (Int) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEdit: () -> Unit,
) {
    var subtasksExpanded by rememberSaveable(inst.cardKey) { mutableStateOf(false) }

    val isPast = inst.isDated && !inst.isDone && (inst.instanceDateIso ?: "") < todayIso
    val isToday = inst.isDated && !inst.isDone && inst.instanceDateIso == todayIso

    val borderColor = when {
        isPast -> CrimsonEmergency.copy(alpha = 0.45f)
        isToday -> EmeraldSmall.copy(alpha = 0.5f)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (inst.isDone) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, borderColor),
        shadowElevation = if (inst.isDone) 0.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (inst.isDone) 0.78f else 1f),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            // Checkbox
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (inst.isDone) TealPrimary else Color.Transparent)
                    .border(
                        2.dp,
                        if (inst.isDone) TealPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        RoundedCornerShape(10.dp),
                    )
                    .clickable(onClick = onToggleMain),
            ) {
                if (inst.isDone) {
                    Icon(Icons.Filled.Check, contentDescription = "تکمیل شد", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = inst.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    textDecoration = if (inst.isDone) TextDecoration.LineThrough else TextDecoration.None,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                if (inst.desc.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = inst.desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (inst.subtasks.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    val doneCount = inst.subtasks.indices.count { it in inst.doneSubtasks }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TealPrimary.copy(alpha = 0.1f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { subtasksExpanded = !subtasksExpanded },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "زیردسته‌ها ($doneCount از ${inst.subtasks.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Icon(
                                imageVector = if (subtasksExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    AnimatedVisibility(visible = subtasksExpanded) {
                        Column(
                            modifier = Modifier.padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            inst.subtasks.forEachIndexed { sIdx, stText ->
                                val stDone = sIdx in inst.doneSubtasks
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onToggleSubtask(sIdx) }
                                        .padding(vertical = 3.dp),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (stDone) TealPrimary else Color.Transparent)
                                            .border(
                                                1.5.dp,
                                                if (stDone) TealPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                RoundedCornerShape(6.dp),
                                            ),
                                    ) {
                                        if (stDone) {
                                            Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stText,
                                        style = MaterialTheme.typography.bodySmall,
                                        textDecoration = if (stDone) TextDecoration.LineThrough else TextDecoration.None,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (stDone) 0.55f else 1f),
                                    )
                                }
                            }
                        }
                    }
                }

                if ((inst.isDated && inst.instanceDateIso != null) || (inst.notifyEnabled && !inst.isDone)) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (inst.isDated && inst.instanceDateIso != null) {
                            val (bg, fg, label) = when {
                                inst.isDone -> Triple(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    MaterialTheme.colorScheme.onSurfaceVariant,
                                    JalaliCalendar.formatPersianDateFromIso(inst.instanceDateIso),
                                )
                                isPast -> Triple(
                                    CrimsonEmergency,
                                    Color.White,
                                    "عقب‌افتاده (${JalaliCalendar.formatPersianDateFromIso(inst.instanceDateIso)})",
                                )
                                isToday -> Triple(EmeraldSmall, Color.White, "امروز")
                                else -> Triple(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    MaterialTheme.colorScheme.onSurfaceVariant,
                                    JalaliCalendar.formatPersianDateFromIso(inst.instanceDateIso),
                                )
                            }
                            Surface(shape = RoundedCornerShape(10.dp), color = bg) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = fg,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            if (inst.recurrence != RecurrenceType.NONE) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF3B82F6).copy(alpha = 0.12f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Filled.Sync, contentDescription = null, tint = Color(0xFF3B82F6), modifier = Modifier.size(12.dp))
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = when (inst.recurrence) {
                                                RecurrenceType.DAILY -> "هر روز"
                                                RecurrenceType.WEEKLY -> "هر هفته"
                                                RecurrenceType.MONTHLY -> "هر ماه"
                                                RecurrenceType.NONE -> ""
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color(0xFF3B82F6),
                                        )
                                    }
                                }
                            }
                        }

                        if (inst.notifyEnabled && !inst.isDone) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = TealPrimary.copy(alpha = 0.14f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsActive,
                                        contentDescription = "اعلان فعال",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = ChellehNotificationScheduler.formatTime(inst.notifyHour, inst.notifyMinute),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column {
                    IconButton(onClick = onMoveUp, enabled = !isFirst, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "بالا", modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onMoveDown, enabled = !isLast, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "پایین", modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(modifier = Modifier.width(2.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF3B82F6).copy(alpha = 0.12f),
                ) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Filled.Edit, contentDescription = "ویرایش", tint = Color(0xFF3B82F6), modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
