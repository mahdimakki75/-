package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.BiteType
import com.example.data.ChellehAppState
import com.example.data.HabitTask
import com.example.ui.ChellehUiState
import com.example.ui.ChellehViewModel
import com.example.ui.components.HabitCycleGridReport
import com.example.ui.components.copyTextToClipboard
import com.example.ui.theme.CrimsonEmergency
import com.example.ui.theme.EmeraldSmall
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.OrangeSpecial
import com.example.ui.theme.TealDark
import com.example.ui.theme.TealPrimary
import com.example.util.JalaliCalendar
import kotlin.math.roundToInt

@Composable
fun ReportTabScreen(
    state: ChellehUiState,
    viewModel: ChellehViewModel,
) {
    val context = LocalContext.current
    val todayIso = remember { JalaliCalendar.todayIso() }
    val appState = state.appState

    val stats = remember(appState) {
        var pf = 0
        var sm = 0
        var sp = 0
        var em = 0
        var activeDays = 0
        appState.logs.values.forEach { dayMap ->
            if (dayMap.isNotEmpty()) activeDays++
            dayMap.values.forEach { bite ->
                when (bite) {
                    BiteType.PERFECT -> pf++
                    BiteType.SMALL -> sm++
                    BiteType.SPECIAL -> sp++
                    BiteType.EMERGENCY -> em++
                }
            }
        }
        val total = pf + sm + sp + em
        DashboardStats(
            activeHabits = appState.tasks.size,
            activeDays = activeDays,
            pfPct = if (total > 0) ((pf * 100.0) / total).roundToInt() else 0,
            smPct = if (total > 0) ((sm * 100.0) / total).roundToInt() else 0,
            spPct = if (total > 0) ((sp * 100.0) / total).roundToInt() else 0,
            emPct = if (total > 0) ((em * 100.0) / total).roundToInt() else 0,
            total = total,
        )
    }

    val coachParagraphs = remember(appState, todayIso) {
        buildSmartCoachAnalysis(appState, todayIso)
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (appState.tasks.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "گزارشی برای نمایش وجود ندارد.",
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
            // 1. Smart Dashboard Card
            item {
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.PieChart, contentDescription = null, tint = TealPrimary, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("داشبورد هوشمند", style = MaterialTheme.typography.titleLarge)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            StatTile(value = stats.activeHabits.toString(), label = "عادت فعال", modifier = Modifier.weight(1f))
                            StatTile(value = stats.activeDays.toString(), label = "روز فعالیت", modifier = Modifier.weight(1f))
                        }

                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("★ ${stats.pfPct}%", style = MaterialTheme.typography.labelMedium, color = GoldAccent)
                                    Text("کوچک ${stats.smPct}%", style = MaterialTheme.typography.labelMedium, color = EmeraldSmall)
                                    Text("ویژه ${stats.spPct}%", style = MaterialTheme.typography.labelMedium, color = OrangeSpecial)
                                    Text("اضطراری ${stats.emPct}%", style = MaterialTheme.typography.labelMedium, color = CrimsonEmergency)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(12.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface),
                                ) {
                                    if (stats.pfPct > 0) Box(Modifier.weight(stats.pfPct.toFloat()).fillMaxHeight().background(GoldAccent))
                                    if (stats.smPct > 0) Box(Modifier.weight(stats.smPct.toFloat()).fillMaxHeight().background(EmeraldSmall))
                                    if (stats.spPct > 0) Box(Modifier.weight(stats.spPct.toFloat()).fillMaxHeight().background(OrangeSpecial))
                                    if (stats.emPct > 0) Box(Modifier.weight(stats.emPct.toFloat()).fillMaxHeight().background(CrimsonEmergency))
                                }
                            }
                        }
                    }
                }
            }

            // 2. Export Written Report Button
            item {
                Button(
                    onClick = {
                        val txt = viewModel.buildWrittenReportText()
                        copyTextToClipboard(context, "chelleh_report", txt)
                    },
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealDark, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("copy_report_button"),
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ارسال گزارش کتبی وضعیت", style = MaterialTheme.typography.titleMedium)
                }
            }

            // 3. Per-habit expandable cards
            items(appState.tasks, key = { it.id }) { habit ->
                val status = remember(habit.startDateIso, todayIso) {
                    JalaliCalendar.getHabitStatus(habit.startDateIso, todayIso)
                }
                if (status != null) {
                    ReportHabitExpandableCard(
                        habit = habit,
                        status = status,
                        logs = appState.logs,
                    )
                }
            }

            // 4. Smart Offline Analyzer Card
            item {
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = TealPrimary.copy(alpha = 0.08f)),
                    border = BorderStroke(1.5.dp, TealPrimary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "تحلیل‌گر هوشمند چله‌نشین",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        coachParagraphs.forEach { para ->
                            Text(
                                text = para,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class DashboardStats(
    val activeHabits: Int,
    val activeDays: Int,
    val pfPct: Int,
    val smPct: Int,
    val spPct: Int,
    val emPct: Int,
    val total: Int,
)

@Composable
private fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.ExtraBold,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ReportHabitExpandableCard(
    habit: HabitTask,
    status: com.example.util.HabitCycleStatus,
    logs: Map<String, Map<String, BiteType>>,
) {
    var expanded by rememberSaveable("rep_${habit.id}") { mutableStateOf(false) }

    val counts = remember(logs, habit.id, status.totalDays) {
        var pf = 0
        var sm = 0
        var sp = 0
        var em = 0
        logs.values.forEach { map ->
            when (map[habit.id]) {
                BiteType.PERFECT -> pf++
                BiteType.SMALL -> sm++
                BiteType.SPECIAL -> sp++
                BiteType.EMERGENCY -> em++
                null -> Unit
            }
        }
        val missed = (status.totalDays - (pf + sm + sp + em)).coerceAtLeast(0)
        listOf(pf, sm, sp, em, missed)
    }

    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(habit.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                    Surface(shape = RoundedCornerShape(12.dp), color = TealPrimary.copy(alpha = 0.12f)) {
                        Text(
                            text = "چله ${status.cycle} | روز ${status.dayInCycle}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("${counts[0]}", style = MaterialTheme.typography.labelMedium, color = GoldAccent)
                        }
                        Text("کوچک: ${counts[1]}", style = MaterialTheme.typography.labelMedium, color = EmeraldSmall)
                        Text("ویژه: ${counts[2]}", style = MaterialTheme.typography.labelMedium, color = OrangeSpecial)
                        Text("اضطراری: ${counts[3]}", style = MaterialTheme.typography.labelMedium, color = CrimsonEmergency)
                        Text("خالی: ${counts[4]}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .padding(16.dp),
                ) {
                    HabitCycleGridReport(habit = habit, status = status, logs = logs)
                }
            }
        }
    }
}

private fun buildSmartCoachAnalysis(appState: ChellehAppState, todayIso: String): List<String> {
    val lines = mutableListOf<String>()
    lines.add("رفیق جان؛ تو الان ${appState.tasks.size} عادت فعال داری.")
    val todayGreg = JalaliCalendar.todayGregorian()

    appState.tasks.forEach { t ->
        val st = JalaliCalendar.getHabitStatus(t.startDateIso, todayIso) ?: return@forEach
        if (st.totalDays <= 0) return@forEach

        var pf = 0
        var sm = 0
        var em = 0
        var tot = 0
        appState.logs.values.forEach { dayMap ->
            when (dayMap[t.id]) {
                BiteType.PERFECT -> { pf++; tot++ }
                BiteType.SMALL -> { sm++; tot++ }
                BiteType.SPECIAL -> { tot++ }
                BiteType.EMERGENCY -> { em++; tot++ }
                null -> Unit
            }
        }

        if (tot == 0) {
            lines.add("در مورد «${t.name}»: هنوز هیچ قدمی براش برنداشتی. امروز بهترین زمان برای شروعه، همین الان با قدرت ثبتش کن!")
        } else {
            val missed = (st.totalDays - tot).coerceAtLeast(0)
            val sPer = ((sm * 100.0) / st.totalDays).roundToInt()
            val pfPer = ((pf * 100.0) / st.totalDays).roundToInt()
            val emPer = ((em * 100.0) / st.totalDays).roundToInt()
            val missedPer = ((missed * 100.0) / st.totalDays).roundToInt()

            var streak = 0
            for (i in 0 until st.totalDays) {
                val iso = todayGreg.plusDays(-i).toIsoDateString()
                if (appState.logs[iso]?.get(t.id) != null) streak++ else break
            }

            var feedback = when {
                pfPer >= 10 -> {
                    val base = "وضعیتت تو این عادت عالیه! $pfPer٪ از روزهات رو با لقمه عالی (ستاره‌دار) پشت سر گذاشتی."
                    if (emPer >= 10) "$base فقط حواست باشه که $emPer٪ هم لقمه اضطراری داشتی." else base
                }
                emPer >= 10 -> "نیاز به مراقبت بیشتری داری! $emPer٪ روزهات با لقمه اضطراری گذشته؛ از فردا محکم‌تر به لقمه کوچک برگرد."
                sPer < 70 -> {
                    val base = "روندت نوسان داره ($sPer٪ لقمه کوچک). سعی کن این درصد رو به بالای ۷۰ برسونی و جا نزن!"
                    if (missedPer > 20) "$base راستی $missedPer٪ از روزهات هم خالی مونده." else base
                }
                else -> "وضعیتت خوب و باثباته! $sPer٪ روزهات با لقمه کوچک ثبت شده. کم‌کم وقت اضافه کردن لقمه‌های عالی رسیده."
            }

            if (streak >= 7 && pfPer < 10 && emPer < 10) {
                feedback = "یک زنجیره طلایی $streak روزه ساختی! $feedback"
            }

            lines.add("در مورد «${t.name}»: $feedback")
        }
    }

    lines.add("با قدرت ادامه بده!")
    return lines
}
