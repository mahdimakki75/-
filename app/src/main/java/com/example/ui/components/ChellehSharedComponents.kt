package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BiteType
import com.example.data.HabitTask
import com.example.ui.theme.CrimsonEmergency
import com.example.ui.theme.EmeraldSmall
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.OrangeSpecial
import com.example.util.HabitCycleStatus
import com.example.util.JalaliCalendar

fun playSoftTickSound() {
    try {
        val tone = ToneGenerator(AudioManager.STREAM_SYSTEM, 35)
        tone.startTone(ToneGenerator.TONE_PROP_BEEP, 35)
    } catch (_: Exception) {
    }
}

fun copyTextToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, context.getString(R.string.clipboard_copied), Toast.LENGTH_SHORT).show()
}

@Composable
fun <T> CompactDropdownSelector(
    selectedLabel: String,
    options: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { expanded = true },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = selectedLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { (value, label) ->
                DropdownMenuItem(
                    text = { Text(label, style = MaterialTheme.typography.bodyMedium) },
                    onClick = {
                        expanded = false
                        onSelect(value)
                    },
                )
            }
        }
    }
}

@Composable
fun JalaliDatePickerRow(
    day: Int,
    month: Int,
    year: Int,
    onDateChange: (day: Int, month: Int, year: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val days = remember { (1..31).map { it to it.toString() } }
    val months = remember { JalaliCalendar.MONTH_NAMES.mapIndexed { idx, name -> (idx + 1) to name } }
    val years = remember { (1395..1410).map { it to it.toString() } }

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        CompactDropdownSelector(
            selectedLabel = day.toString(),
            options = days,
            onSelect = { onDateChange(it, month, year) },
            modifier = Modifier.weight(0.8f),
        )
        CompactDropdownSelector(
            selectedLabel = JalaliCalendar.MONTH_NAMES[(month - 1).coerceIn(0, 11)],
            options = months,
            onSelect = { onDateChange(day, it, year) },
            modifier = Modifier.weight(1.3f),
        )
        CompactDropdownSelector(
            selectedLabel = year.toString(),
            options = years,
            onSelect = { onDateChange(day, month, it) },
            modifier = Modifier.weight(1.0f),
        )
    }
}

@Composable
fun TimePickerRow(
    hour: Int,
    minute: Int,
    onTimeChange: (hour: Int, minute: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hours = remember { (0..23).map { it to String.format(java.util.Locale.US, "%02d", it) } }
    val minutes = remember { (0..59).map { it to String.format(java.util.Locale.US, "%02d", it) } }

    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "ساعت",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            CompactDropdownSelector(
                selectedLabel = String.format(java.util.Locale.US, "%02d", hour.coerceIn(0, 23)),
                options = hours,
                onSelect = { onTimeChange(it, minute) },
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "دقیقه",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            CompactDropdownSelector(
                selectedLabel = String.format(java.util.Locale.US, "%02d", minute.coerceIn(0, 59)),
                options = minutes,
                onSelect = { onTimeChange(hour, it) },
            )
        }
    }
}

@Composable
fun HabitCycleGridReport(
    habit: HabitTask,
    status: HabitCycleStatus,
    logs: Map<String, Map<String, BiteType>>,
) {
    val startGreg = remember(habit.startDateIso) {
        JalaliCalendar.parseIsoDate(habit.startDateIso) ?: JalaliCalendar.todayGregorian()
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        for (cycle in status.cycle downTo 1) {
            var pf = 0
            var sm = 0
            var sp = 0
            var em = 0

            val cellColors = List(40) { index ->
                val offset = ((cycle - 1) * 40) + index
                val isFuture = offset >= status.totalDays
                if (isFuture) {
                    null to true
                } else {
                    val cellIso = startGreg.plusDays(offset).toIsoDateString()
                    val bite = logs[cellIso]?.get(habit.id)
                    when (bite) {
                        BiteType.PERFECT -> { pf++; GoldAccent to false }
                        BiteType.SMALL -> { sm++; EmeraldSmall to false }
                        BiteType.SPECIAL -> { sp++; OrangeSpecial to false }
                        BiteType.EMERGENCY -> { em++; CrimsonEmergency to false }
                        null -> null to false
                    }
                }
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "چله $cycle",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CycleCountChip(GoldAccent, pf, isStar = true)
                        CycleCountChip(EmeraldSmall, sm)
                        CycleCountChip(OrangeSpecial, sp)
                        CycleCountChip(CrimsonEmergency, em)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (row in 0 until 4) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            for (col in 0 until 10) {
                                val (fillColor, isFuture) = cellColors[row * 10 + col]
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            when {
                                                fillColor != null -> fillColor
                                                isFuture -> Color.Transparent
                                                else -> MaterialTheme.colorScheme.surface
                                            }
                                        )
                                        .then(
                                            if (isFuture) {
                                                Modifier.border(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                                    RoundedCornerShape(8.dp),
                                                )
                                            } else {
                                                Modifier
                                            }
                                        ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CycleCountChip(color: Color, count: Int, isStar: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Icon(
            imageVector = if (isStar) Icons.Filled.Star else Icons.Filled.Check,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = color,
        )
    }
}
