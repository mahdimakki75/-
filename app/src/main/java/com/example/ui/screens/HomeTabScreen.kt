package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FontScaleOption
import com.example.notification.ChellehNotificationScheduler
import com.example.ui.ChellehUiState
import com.example.ui.ChellehViewModel
import com.example.ui.components.CompactDropdownSelector
import com.example.ui.components.TimePickerRow
import com.example.ui.components.copyTextToClipboard
import com.example.ui.theme.CrimsonEmergency
import com.example.ui.theme.GoldWarm
import com.example.ui.theme.TealDark
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.VazirmatnDownloadState
import com.example.util.JalaliCalendar

@Composable
fun HomeTabScreen(
    state: ChellehUiState,
    viewModel: ChellehViewModel,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var tafsirExpanded by rememberSaveable { mutableStateOf(false) }
    var guideExpanded by rememberSaveable { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showRemovePinDialog by remember { mutableStateOf(false) }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            pendingNotificationAction?.invoke()
        } else {
            viewModel.showStatusMessage("برای دریافت یادآوری، مجوز اعلان را در تنظیمات گوشی فعال کنید.")
        }
        pendingNotificationAction = null
    }

    val runWithNotificationPermission: (() -> Unit) -> Unit = { action ->
        if (ChellehNotificationScheduler.hasNotificationPermission(context)) {
            action()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingNotificationAction = action
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    val exportJsonFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val json = viewModel.buildBackupJson()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            }
            viewModel.showStatusMessage("فایل پشتیبان JSON با موفقیت ذخیره شد.")
        } catch (_: Exception) {
            viewModel.showStatusMessage("خطا در ذخیره فایل JSON.")
        }
    }

    val importJsonFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            }.orEmpty()
            if (!viewModel.restoreFromBackup(raw)) {
                viewModel.showStatusMessage("فایل انتخاب‌شده معتبر نیست.")
            }
        } catch (_: Exception) {
            viewModel.showStatusMessage("خطا در خواندن فایل پشتیبان.")
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // 1. Verse of Light Card
        item {
            Card(
                shape = RoundedCornerShape(32.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "آیه‌ای از نور",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(TealPrimary),
                    )
                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = state.currentVerse.arabic,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 36.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = state.currentVerse.translation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { tafsirExpanded = !tafsirExpanded },
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "شرح و تفسیر (تفسیر نور)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Icon(
                                    imageVector = if (tafsirExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            AnimatedVisibility(visible = tafsirExpanded) {
                                Column {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        color = TealPrimary.copy(alpha = 0.15f),
                                    )
                                    Text(
                                        text = state.currentVerse.tafsir,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = viewModel::changeVerse,
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TealDark, contentColor = Color.White),
                        modifier = Modifier.testTag("change_verse_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تغییر آیه", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // 2. Daily Reminder Card (یادآوری)
        item {
            val reminder = state.dailyReminder
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, TealPrimary.copy(alpha = 0.25f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = TealPrimary.copy(alpha = 0.14f),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(8.dp).size(22.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "یادآوری",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (reminder.enabled) {
                                        "فعال • هر روز ساعت ${ChellehNotificationScheduler.formatTime(reminder.hour, reminder.minute)}"
                                    } else {
                                        "اعلان روزانه چله‌ها"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }

                        Switch(
                            checked = reminder.enabled,
                            onCheckedChange = { wantEnable ->
                                if (wantEnable) {
                                    runWithNotificationPermission {
                                        viewModel.updateDailyReminder(true, reminder.hour, reminder.minute)
                                    }
                                } else {
                                    viewModel.updateDailyReminder(false, reminder.hour, reminder.minute)
                                }
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = TealPrimary),
                            modifier = Modifier.testTag("daily_reminder_switch"),
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "هر روز در ساعتی که مشخص می‌کنید اعلانی با مضمون «چله‌هایی که داری فراموش نشه» برای شما ارسال می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    TimePickerRow(
                        hour = reminder.hour,
                        minute = reminder.minute,
                        onTimeChange = { newHour, newMinute ->
                            if (reminder.enabled) {
                                runWithNotificationPermission {
                                    viewModel.updateDailyReminder(true, newHour, newMinute)
                                }
                            } else {
                                viewModel.updateDailyReminder(false, newHour, newMinute)
                            }
                        },
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = {
                            runWithNotificationPermission {
                                viewModel.sendTestDailyReminder()
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.2.dp, TealPrimary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("test_daily_reminder_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ارسال اعلان آزمایشی",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // 3. Settings Card
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, TealPrimary.copy(alpha = 0.2f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(8.dp).size(22.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "تنظیمات برنامه",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("تم برنامه:", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                        CompactDropdownSelector(
                            selectedLabel = if (state.isDarkMode) "شب (مشکی خالص)" else "روز (روشن)",
                            options = listOf(false to "روز (روشن)", true to "شب (مشکی خالص)"),
                            onSelect = viewModel::setDarkMode,
                            modifier = Modifier.width(165.dp),
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("اندازه متون:", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                        CompactDropdownSelector(
                            selectedLabel = state.fontScale.label,
                            options = FontScaleOption.entries.map { it to it.label },
                            onSelect = viewModel::setFontScale,
                            modifier = Modifier.width(165.dp),
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("فونت برنامه (Vazirmatn):", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                            Text(
                                text = when (state.fontDownloadState) {
                                    VazirmatnDownloadState.DOWNLOADED -> "نسخه کامل دانلود و فعال شد"
                                    VazirmatnDownloadState.DOWNLOADING -> "در حال دانلود خودکار فونت…"
                                    VazirmatnDownloadState.BUNDLED_OFFLINE -> "فعال (دانلود خودکار در اولین اتصال اینترنت)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (state.fontDownloadState != VazirmatnDownloadState.DOWNLOADED) {
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = viewModel::retryVazirmatnFontDownload,
                                enabled = state.fontDownloadState != VazirmatnDownloadState.DOWNLOADING,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("download_font_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("دانلود", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp))

                    Text("امنیت و رمز عبور:", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Button(
                            onClick = { showPinSetupDialog = true },
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("create_pin_button"),
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (state.pin != null) "تغییر رمز" else "ایجاد رمز", style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = {
                                if (state.pin != null) showRemovePinDialog = true
                            },
                            enabled = state.pin != null,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonEmergency.copy(alpha = 0.12f),
                                contentColor = CrimsonEmergency,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("remove_pin_button"),
                        ) {
                            Text("حذف رمز", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // 3. Guide + Replay Tutorial Card
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, GoldWarm.copy(alpha = 0.3f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { guideExpanded = !guideExpanded }
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = GoldWarm.copy(alpha = 0.14f),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = null,
                                    tint = GoldWarm,
                                    modifier = Modifier.padding(8.dp).size(22.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("آموزش استفاده از نرم‌افزار", style = MaterialTheme.typography.titleMedium)
                        }
                        Icon(
                            imageVector = if (guideExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    AnimatedVisibility(visible = guideExpanded) {
                        Column(
                            modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "۱. ایجاد عادت و تعریف لقمه‌ها: ابتدا در تب «عادت‌ها» یک عادت جدید بسازید و روی نام آن بزنید تا سه لقمه کوچک (حداقل روزانه)، ویژه (نصف لقمه کوچک برای روزهای شلوغ) و اضطراری (کمترین حالت ممکن مثل ۱ دقیقه) را تعریف کنید. لقمه عالی (ستاره) برای روزهای فراتر از انتظار است.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            HorizontalDivider()
                            Text(
                                text = "۲. ثبت روزانه: هر روز در تب «ثبت روزانه» مشخص کنید کدام لقمه را انجام داده‌اید. با لمس نام عادت، جدول ۴۰ روزه چله‌های شما نمایش داده می‌شود.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            HorizontalDivider()
                            Text(
                                text = "۳. بکاپ‌گیری: برای حفظ اطلاعات هنگام تعویض گوشی، هر چند وقت یک‌بار دکمه کپی بکاپ را بزنید و متن آن را در یادداشت‌های (Note) گوشی ذخیره کنید.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            HorizontalDivider()
                            Text(
                                text = "۴. کارها و تقویم: در تب «کارها»، کارهای زمان‌دار و تکرارشونده یا کارهای آزاد خود را همراه با چک‌لیست زیردسته‌ها مدیریت کنید.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            HorizontalDivider()
                            Text(
                                text = "۵. پشتیبانی: در صورت نیاز به راهنمایی، به آیدی @ImamHadiZn_Admin در پیام‌رسان ایتا پیام دهید.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = viewModel::replayTutorial,
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TealDark, contentColor = Color.White),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("replay_tutorial_button"),
                            ) {
                                Text("مشاهده مجدد آموزش قدم‌به‌قدم", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // 4. JSON & Text Backup Card
        item {
            val backupBlue = Color(0xFF2563EB)
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = backupBlue.copy(alpha = 0.06f)),
                border = BorderStroke(1.dp, backupBlue.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = backupBlue, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("پشتیبان‌گیری و بازیابی (JSON و متنی)", style = MaterialTheme.typography.titleMedium, color = backupBlue)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "می‌توانید از کل عادت‌ها، گزارش‌ها، کارها، یادآوری‌ها و تنظیمات خود فایل JSON ذخیره یا بازیابی کنید، یا از کد متنی استفاده کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    // Row 1: Export & Import JSON file (SAF - zero storage permissions)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Button(
                            onClick = {
                                val fileName = "chelleh_neshin_backup_${JalaliCalendar.todayIso()}.json"
                                exportJsonFileLauncher.launch(fileName)
                            },
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB), contentColor = Color.White),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_json_file_button"),
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("خروجی JSON", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = {
                                importJsonFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.5.dp, Color(0xFF2563EB).copy(alpha = 0.55f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("import_json_file_button"),
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ورودی JSON", style = MaterialTheme.typography.labelLarge, color = Color(0xFF2563EB))
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Row 2: Copy JSON & Share JSON
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedButton(
                            onClick = {
                                val json = viewModel.buildBackupJson()
                                copyTextToClipboard(context, "chelleh_backup_json", json)
                            },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, backupBlue.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("copy_json_backup_button"),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = backupBlue, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("کپی JSON", style = MaterialTheme.typography.labelMedium, color = backupBlue)
                        }
                        OutlinedButton(
                            onClick = {
                                val json = viewModel.buildBackupJson()
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "پشتیبان چله‌نشین (${JalaliCalendar.todayIso()})")
                                    putExtra(Intent.EXTRA_TEXT, json)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "اشتراک‌گذاری پشتیبان JSON"))
                            },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, backupBlue.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("share_json_backup_button"),
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, tint = backupBlue, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("اشتراک JSON", style = MaterialTheme.typography.labelMedium, color = backupBlue)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Row 3: Legacy compact text copy & universal paste restore (JSON or Base64)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedButton(
                            onClick = {
                                val text = viewModel.buildBackupText()
                                copyTextToClipboard(context, "chelleh_backup", text)
                            },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("copy_backup_button"),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("کپی کد متنی", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(
                            onClick = { showRestoreDialog = true },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("restore_backup_button"),
                        ) {
                            Icon(Icons.Filled.ContentPaste, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("بازیابی متنی", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // 5. Credit Footer
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
            ) {
                Text(
                    text = "تهیه شده توسط تیم برنامه‌نویسی\nمجموعه امام هادی علیه‌السلام زنجان",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    TextButton(
                        onClick = {
                            try {
                                uriHandler.openUri("https://instagram.com/imamhadizn")
                            } catch (_: Exception) {
                                viewModel.showStatusMessage("مرورگر برای باز کردن لینک یافت نشد.")
                            }
                        },
                        modifier = Modifier.testTag("instagram_credit_link"),
                    ) {
                        Text(
                            text = "@ImamHadiZn",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                textDecoration = TextDecoration.Underline,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }

    if (showPinSetupDialog) {
        var pinText by remember { mutableStateOf("") }
        var pinErr by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showPinSetupDialog = false },
            title = { Text("تعیین رمز عبور", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("لطفاً یک رمز ۴ رقمی وارد کنید.", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = pinText,
                            onValueChange = { raw ->
                                pinText = raw.filter { it.isDigit() }.take(4)
                                pinErr = false
                            },
                            singleLine = true,
                            isError = pinErr,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            textStyle = MaterialTheme.typography.titleLarge.copy(
                                textAlign = TextAlign.Center,
                                letterSpacing = 10.sp,
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (pinErr) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("دقیقاً ۴ رقم وارد کنید.", color = CrimsonEmergency, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (viewModel.savePin(pinText)) showPinSetupDialog = false else pinErr = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealDark),
                ) { Text("ثبت رمز") }
            },
            dismissButton = {
                TextButton(onClick = { showPinSetupDialog = false }) { Text("انصراف") }
            },
        )
    }

    if (showRemovePinDialog) {
        AlertDialog(
            onDismissRequest = { showRemovePinDialog = false },
            title = { Text("حذف رمز عبور", style = MaterialTheme.typography.titleLarge) },
            text = { Text("آیا از حذف رمز عبور اطمینان دارید؟", style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.removePin()
                        showRemovePinDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonEmergency),
                ) { Text("بله، حذف کن") }
            },
            dismissButton = {
                TextButton(onClick = { showRemovePinDialog = false }) { Text("انصراف") }
            },
        )
    }

    if (showRestoreDialog) {
        var backupText by remember { mutableStateOf("") }
        var restoreErr by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            title = { Text("بازیابی اطلاعات (JSON یا متنی)", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column {
                    Text("متن فایل JSON یا کد بکاپ را در کادر زیر قرار دهید:", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = backupText,
                            onValueChange = {
                                backupText = it
                                restoreErr = false
                            },
                            minLines = 3,
                            maxLines = 5,
                            isError = restoreErr,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (restoreErr) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("متن وارد شده نامعتبر است.", color = CrimsonEmergency, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (viewModel.restoreFromBackup(backupText)) showRestoreDialog = false else restoreErr = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6)),
                ) { Text("بازیابی") }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreDialog = false }) { Text("انصراف") }
            },
        )
    }
}
