package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BiteDefs
import com.example.data.BiteType
import com.example.data.ChellehAppState
import com.example.data.ChellehStorageRepository
import com.example.data.DailyReminderConfig
import com.example.data.DatedCompletion
import com.example.data.DatedProgram
import com.example.data.FontScaleOption
import com.example.data.FreeProgram
import com.example.data.HabitTask
import com.example.data.MainTab
import com.example.data.QuoteItem
import com.example.data.RecurrenceType
import com.example.data.VerseItem
import androidx.compose.ui.text.font.FontFamily
import com.example.notification.ChellehNotificationScheduler
import com.example.ui.theme.VazirmatnDownloadState
import com.example.ui.theme.VazirmatnFontFamily
import com.example.ui.theme.VazirmatnFontManager
import com.example.util.JalaliCalendar
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface AppStage {
    data object Loading : AppStage
    data object OnboardingTutorial : AppStage
    data object Welcome : AppStage
    data object MainApp : AppStage
}

data class ChellehUiState(
    val stage: AppStage = AppStage.Loading,
    val selectedTab: MainTab = MainTab.TRACKER,
    val hasRequestedNotificationPermission: Boolean = false,
    val isDarkMode: Boolean = false,
    val fontScale: FontScaleOption = FontScaleOption.MD,
    val activeFontFamily: FontFamily = VazirmatnFontFamily,
    val fontDownloadState: VazirmatnDownloadState = VazirmatnDownloadState.BUNDLED_OFFLINE,
    val pin: String? = null,
    val dailyReminder: DailyReminderConfig = DailyReminderConfig(),
    val appState: ChellehAppState = ChellehAppState(),
    val currentQuote: QuoteItem = QuoteItem("", null),
    val currentVerse: VerseItem = VerseItem("", "", ""),
    val trackerDayOffset: Int = 0,
    val programMonthOffset: Int = 0,
    val statusMessage: String? = null,
)

class ChellehViewModel(
    private val appContext: Context,
    private val repository: ChellehStorageRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChellehUiState())
    val uiState: StateFlow<ChellehUiState> = _uiState.asStateFlow()

    private var unregisterNetworkObserver: (() -> Unit)? = null

    init {
        ChellehNotificationScheduler.ensureChannels(appContext)
        initVazirmatnFont()
        viewModelScope.launch {
            val initial = repository.settingsFlow.first()
            val quote = repository.nextUniqueQuote()
            val verse = repository.nextUniqueVerse()
            ChellehNotificationScheduler.rescheduleAll(appContext, initial)
            _uiState.update {
                it.copy(
                    stage = if (initial.hasCompletedTutorial) AppStage.Welcome else AppStage.OnboardingTutorial,
                    hasRequestedNotificationPermission = initial.hasRequestedNotificationPermission,
                    isDarkMode = initial.isDarkMode,
                    fontScale = initial.fontScale,
                    pin = initial.pin,
                    dailyReminder = initial.dailyReminder,
                    appState = initial.appState,
                    currentQuote = quote,
                    currentVerse = verse,
                )
            }
        }
    }

    private fun initVazirmatnFont() {
        val cached = VazirmatnFontManager.loadCachedFontFamily(appContext)
        if (cached != null) {
            _uiState.update {
                it.copy(
                    activeFontFamily = cached,
                    fontDownloadState = VazirmatnDownloadState.DOWNLOADED,
                )
            }
            return
        }

        // Attempt immediate download if already online, and listen for first internet connection if offline
        attemptVazirmatnFontDownload(userTriggered = false)
        unregisterNetworkObserver = VazirmatnFontManager.observeFirstInternetConnection(appContext) {
            attemptVazirmatnFontDownload(userTriggered = false)
        }
    }

    fun retryVazirmatnFontDownload() {
        attemptVazirmatnFontDownload(userTriggered = true)
    }

    private fun attemptVazirmatnFontDownload(userTriggered: Boolean) {
        if (_uiState.value.fontDownloadState == VazirmatnDownloadState.DOWNLOADED) return
        viewModelScope.launch {
            if (!VazirmatnFontManager.isInternetAvailable(appContext)) {
                if (userTriggered) {
                    showStatusMessage("اینترنت متصل نیست؛ در اولین اتصال به اینترنت فونت Vazirmatn دانلود می‌شود.")
                }
                return@launch
            }
            _uiState.update { it.copy(fontDownloadState = VazirmatnDownloadState.DOWNLOADING) }
            val downloaded = VazirmatnFontManager.downloadIfNeeded(appContext)
            if (downloaded != null) {
                unregisterNetworkObserver?.invoke()
                unregisterNetworkObserver = null
                _uiState.update {
                    it.copy(
                        activeFontFamily = downloaded,
                        fontDownloadState = VazirmatnDownloadState.DOWNLOADED,
                        statusMessage = if (userTriggered) "فونت کامل Vazirmatn با موفقیت دانلود و اعمال شد." else it.statusMessage,
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        fontDownloadState = VazirmatnDownloadState.BUNDLED_OFFLINE,
                        statusMessage = if (userTriggered) "دانلود فونت ناموفق بود؛ فونت آفلاین Vazirmatn فعال است." else it.statusMessage,
                    )
                }
            }
        }
    }

    override fun onCleared() {
        unregisterNetworkObserver?.invoke()
        unregisterNetworkObserver = null
        super.onCleared()
    }

    fun markNotificationPermissionRequested() {
        _uiState.update { it.copy(hasRequestedNotificationPermission = true) }
        viewModelScope.launch { repository.markNotificationPermissionRequested() }
    }

    fun showStatusMessage(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun finishTutorial() {
        viewModelScope.launch {
            repository.markTutorialCompleted()
            _uiState.update {
                it.copy(
                    stage = if (it.pin != null) AppStage.Welcome else AppStage.MainApp,
                    selectedTab = MainTab.TRACKER,
                )
            }
        }
    }

    fun replayTutorial() {
        _uiState.update { it.copy(stage = AppStage.OnboardingTutorial) }
    }

    fun enterFromWelcome(enteredPin: String): Boolean {
        val requiredPin = _uiState.value.pin
        if (requiredPin != null && enteredPin != requiredPin) {
            return false
        }
        _uiState.update { it.copy(stage = AppStage.MainApp, selectedTab = MainTab.TRACKER) }
        return true
    }

    fun selectTab(tab: MainTab) {
        _uiState.update {
            it.copy(
                selectedTab = tab,
                trackerDayOffset = if (tab == MainTab.TRACKER) 0 else it.trackerDayOffset,
                programMonthOffset = if (tab == MainTab.PROGRAMS) 0 else it.programMonthOffset,
            )
        }
    }

    fun changeVerse() {
        viewModelScope.launch {
            val next = repository.nextUniqueVerse()
            _uiState.update { it.copy(currentVerse = next) }
        }
    }

    fun setDarkMode(enabled: Boolean) {
        _uiState.update { it.copy(isDarkMode = enabled) }
        viewModelScope.launch { repository.setDarkMode(enabled) }
    }

    fun setFontScale(option: FontScaleOption) {
        _uiState.update { it.copy(fontScale = option) }
        viewModelScope.launch { repository.setFontScale(option) }
    }

    fun updateDailyReminder(enabled: Boolean, hour: Int, minute: Int) {
        val config = DailyReminderConfig(
            enabled = enabled,
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
        )
        if (config.enabled) {
            ChellehNotificationScheduler.scheduleDailyReminder(appContext, config.hour, config.minute)
        } else {
            ChellehNotificationScheduler.cancelDailyReminder(appContext)
        }
        val msg = if (config.enabled) {
            "یادآوری روزانه برای ساعت ${ChellehNotificationScheduler.formatTime(config.hour, config.minute)} تنظیم شد."
        } else {
            "یادآوری روزانه غیرفعال شد."
        }
        _uiState.update { it.copy(dailyReminder = config, statusMessage = msg) }
        viewModelScope.launch { repository.saveDailyReminder(config) }
    }

    fun sendTestDailyReminder() {
        val sent = ChellehNotificationScheduler.showDailyHabitNotification(appContext)
        val msg = if (sent) {
            "اعلان آزمایشی با موفقیت ارسال شد."
        } else {
            "لطفاً ابتدا مجوز ارسال اعلان را تایید کنید."
        }
        _uiState.update { it.copy(statusMessage = msg) }
    }

    fun savePin(newPin: String): Boolean {
        if (newPin.length != 4 || !newPin.all { it.isDigit() }) return false
        _uiState.update { it.copy(pin = newPin, statusMessage = "رمز عبور ۴ رقمی با موفقیت ثبت شد.") }
        viewModelScope.launch { repository.setPin(newPin) }
        return true
    }

    fun removePin() {
        _uiState.update { it.copy(pin = null, statusMessage = "رمز عبور با موفقیت حذف شد.") }
        viewModelScope.launch { repository.setPin(null) }
    }

    // --- Habits CRUD ---
    fun addOrUpdateHabit(editingId: String?, name: String, startDateIso: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        mutateAppState { st ->
            val updatedTasks = if (editingId != null) {
                st.tasks.map { if (it.id == editingId) it.copy(name = cleanName, startDateIso = startDateIso) else it }
            } else {
                st.tasks + HabitTask(
                    id = "tk_${System.currentTimeMillis()}",
                    name = cleanName,
                    startDateIso = startDateIso,
                )
            }
            st.copy(tasks = updatedTasks)
        }
    }

    fun updateHabitBiteDefs(habitId: String, biteDefs: BiteDefs) {
        mutateAppState { st ->
            st.copy(tasks = st.tasks.map { if (it.id == habitId) it.copy(biteDefs = biteDefs) else it })
        }
    }

    fun deleteHabit(habitId: String) {
        mutateAppState { st ->
            st.copy(tasks = st.tasks.filterNot { it.id == habitId })
        }
    }

    fun moveHabit(habitId: String, direction: Int) {
        mutateAppState { st ->
            val idx = st.tasks.indexOfFirst { it.id == habitId }
            val targetIdx = idx + direction
            if (idx < 0 || targetIdx !in st.tasks.indices) return@mutateAppState st
            val mutable = st.tasks.toMutableList()
            val item = mutable.removeAt(idx)
            mutable.add(targetIdx, item)
            st.copy(tasks = mutable)
        }
    }

    // --- Daily Tracker ---
    fun shiftTrackerDay(offset: Int) {
        _uiState.update { st ->
            val next = (st.trackerDayOffset + offset).coerceAtMost(0)
            st.copy(trackerDayOffset = next)
        }
    }

    fun toggleBiteLog(dateIso: String, habitId: String, bite: BiteType) {
        mutateAppState { st ->
            val currentDayLogs = st.logs[dateIso]?.toMutableMap() ?: mutableMapOf()
            if (currentDayLogs[habitId] == bite) {
                currentDayLogs.remove(habitId)
            } else {
                currentDayLogs[habitId] = bite
            }
            val updatedLogs = st.logs.toMutableMap()
            if (currentDayLogs.isEmpty()) updatedLogs.remove(dateIso) else updatedLogs[dateIso] = currentDayLogs
            st.copy(logs = updatedLogs)
        }
    }

    // --- Programs (Tasks & Calendar) ---
    fun shiftProgramMonth(offset: Int) {
        _uiState.update { it.copy(programMonthOffset = it.programMonthOffset + offset) }
    }

    fun saveProgram(
        editingId: String?,
        editingWasDated: Boolean?,
        title: String,
        desc: String,
        subtasks: List<String>,
        hasDate: Boolean,
        dateIso: String,
        recurrence: RecurrenceType,
        notifyEnabled: Boolean,
        notifyHour: Int,
        notifyMinute: Int,
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return

        var createdDated: DatedProgram? = null
        var createdFree: FreeProgram? = null

        mutateAppState { st ->
            var dated = st.datedPrograms
            var free = st.freePrograms
            val existingDated = if (editingId != null && editingWasDated == true) dated.find { it.id == editingId } else null
            val existingFree = if (editingId != null && editingWasDated == false) free.find { it.id == editingId } else null

            if (editingId != null) {
                dated = dated.filterNot { it.id == editingId }
                free = free.filterNot { it.id == editingId }
            }

            if (hasDate) {
                val id = editingId ?: "pg_${System.currentTimeMillis()}"
                val item = DatedProgram(
                    id = id,
                    title = cleanTitle,
                    desc = desc.trim(),
                    dateIso = dateIso,
                    done = existingDated?.done ?: false,
                    recurrence = recurrence,
                    subtasks = subtasks,
                    completions = existingDated?.completions ?: emptyMap(),
                    notifyEnabled = notifyEnabled,
                    notifyHour = notifyHour.coerceIn(0, 23),
                    notifyMinute = notifyMinute.coerceIn(0, 59),
                )
                createdDated = item
                dated = dated + item
            } else {
                val id = editingId ?: "pf_${System.currentTimeMillis()}"
                val item = FreeProgram(
                    id = id,
                    title = cleanTitle,
                    desc = desc.trim(),
                    done = existingFree?.done ?: false,
                    subtasks = subtasks,
                    doneSubtasks = existingFree?.doneSubtasks?.filter { it < subtasks.size } ?: emptyList(),
                    notifyEnabled = notifyEnabled,
                    notifyHour = notifyHour.coerceIn(0, 23),
                    notifyMinute = notifyMinute.coerceIn(0, 59),
                )
                createdFree = item
                free = free + item
            }
            st.copy(datedPrograms = dated, freePrograms = free)
        }

        createdDated?.let {
            ChellehNotificationScheduler.scheduleDatedTaskReminder(appContext, it)
            if (it.notifyEnabled) {
                showStatusMessage("اعلان کار برای ساعت ${ChellehNotificationScheduler.formatTime(it.notifyHour, it.notifyMinute)} ثبت شد.")
            }
        }
        createdFree?.let {
            ChellehNotificationScheduler.scheduleFreeTaskReminder(appContext, it)
            if (it.notifyEnabled) {
                showStatusMessage("اعلان کار برای ساعت ${ChellehNotificationScheduler.formatTime(it.notifyHour, it.notifyMinute)} ثبت شد.")
            }
        }
    }

    fun deleteProgram(isDated: Boolean, id: String) {
        ChellehNotificationScheduler.cancelTaskReminder(appContext, id)
        mutateAppState { st ->
            if (isDated) st.copy(datedPrograms = st.datedPrograms.filterNot { it.id == id })
            else st.copy(freePrograms = st.freePrograms.filterNot { it.id == id })
        }
    }

    fun toggleProgramDone(isDated: Boolean, id: String, instanceDateIso: String?, subtaskIndex: Int?) {
        mutateAppState { st ->
            if (isDated && instanceDateIso != null) {
                val updated = st.datedPrograms.map { p ->
                    if (p.id != id) return@map p
                    val comps = p.completions.toMutableMap()
                    val existing = comps[instanceDateIso] ?: DatedCompletion(
                        done = (p.dateIso == instanceDateIso && p.done),
                        subtasks = emptyList(),
                    )
                    val nextComp = if (subtaskIndex != null) {
                        val subList = existing.subtasks.toMutableList()
                        if (subtaskIndex in subList) subList.remove(subtaskIndex) else subList.add(subtaskIndex)
                        val allDone = p.subtasks.isNotEmpty() && p.subtasks.indices.all { it in subList }
                        existing.copy(done = if (allDone) true else existing.done, subtasks = subList)
                    } else {
                        existing.copy(done = !existing.done)
                    }
                    comps[instanceDateIso] = nextComp
                    val updatedItem = p.copy(
                        done = if (p.recurrence == RecurrenceType.NONE && p.dateIso == instanceDateIso) nextComp.done else p.done,
                        completions = comps,
                    )
                    ChellehNotificationScheduler.scheduleDatedTaskReminder(appContext, updatedItem)
                    updatedItem
                }
                st.copy(datedPrograms = updated)
            } else {
                val updated = st.freePrograms.map { p ->
                    if (p.id != id) return@map p
                    val updatedItem = if (subtaskIndex != null) {
                        val subList = p.doneSubtasks.toMutableList()
                        if (subtaskIndex in subList) subList.remove(subtaskIndex) else subList.add(subtaskIndex)
                        val allDone = p.subtasks.isNotEmpty() && p.subtasks.indices.all { it in subList }
                        p.copy(done = if (allDone) true else p.done, doneSubtasks = subList)
                    } else {
                        p.copy(done = !p.done)
                    }
                    ChellehNotificationScheduler.scheduleFreeTaskReminder(appContext, updatedItem)
                    updatedItem
                }
                st.copy(freePrograms = updated)
            }
        }
    }

    fun moveProgramOrder(
        group: String,
        monthKey: String,
        orderedKeys: List<String>,
        moveKey: String,
        direction: Int,
    ) {
        val idx = orderedKeys.indexOf(moveKey)
        val targetIdx = idx + direction
        if (idx < 0 || targetIdx !in orderedKeys.indices) return

        mutateAppState { st ->
            when (group) {
                "free" -> {
                    val otherKey = orderedKeys[targetIdx]
                    val idxA = st.freePrograms.indexOfFirst { it.id == moveKey }
                    val idxB = st.freePrograms.indexOfFirst { it.id == otherKey }
                    if (idxA < 0 || idxB < 0) return@mutateAppState st
                    val mutable = st.freePrograms.toMutableList()
                    val temp = mutable[idxA]
                    mutable[idxA] = mutable[idxB]
                    mutable[idxB] = temp
                    st.copy(freePrograms = mutable)
                }

                "dated" -> {
                    val newOrder = orderedKeys.toMutableList().apply {
                        val t = this[idx]
                        this[idx] = this[targetIdx]
                        this[targetIdx] = t
                    }
                    st.copy(datedOrders = st.datedOrders + (monthKey to newOrder))
                }

                "done" -> {
                    val newOrder = orderedKeys.toMutableList().apply {
                        val t = this[idx]
                        this[idx] = this[targetIdx]
                        this[targetIdx] = t
                    }
                    st.copy(doneOrders = st.doneOrders + (monthKey to newOrder))
                }

                else -> st
            }
        }
    }

    // --- Backup / Restore & Report Export ---
    fun buildBackupText(): String = repository.exportBackupV7(_uiState.value.appState, _uiState.value.pin)

    fun buildBackupJson(): String {
        val current = _uiState.value
        return repository.exportBackupJson(
            state = current.appState,
            pin = current.pin,
            dailyReminder = current.dailyReminder,
            isDarkMode = current.isDarkMode,
            fontScale = current.fontScale,
            exportedAtIso = JalaliCalendar.todayIso(),
        )
    }

    fun restoreFromBackup(rawText: String): Boolean {
        val parsed = repository.importBackup(rawText) ?: return false
        val current = _uiState.value
        val nextReminder = parsed.dailyReminder ?: current.dailyReminder
        val nextDark = parsed.isDarkMode ?: current.isDarkMode
        val nextFontScale = parsed.fontScale ?: current.fontScale

        _uiState.update {
            it.copy(
                appState = parsed.appState,
                pin = parsed.pin,
                dailyReminder = nextReminder,
                isDarkMode = nextDark,
                fontScale = nextFontScale,
                selectedTab = MainTab.TRACKER,
                statusMessage = "اطلاعات با موفقیت بازیابی شد.",
            )
        }
        viewModelScope.launch {
            repository.saveAppState(parsed.appState)
            repository.setPin(parsed.pin)
            if (parsed.dailyReminder != null) repository.saveDailyReminder(parsed.dailyReminder)
            if (parsed.isDarkMode != null) repository.setDarkMode(parsed.isDarkMode)
            if (parsed.fontScale != null) repository.setFontScale(parsed.fontScale)
            val refreshed = repository.settingsFlow.first()
            ChellehNotificationScheduler.rescheduleAll(appContext, refreshed)
        }
        return true
    }

    fun buildWrittenReportText(): String {
        val st = _uiState.value.appState
        val todayStr = JalaliCalendar.todayIso()
        val sb = StringBuilder()
        sb.appendLine("📊 گزارش وضعیت چله‌نشین")
        sb.appendLine("🎯 تعداد عادت‌های فعال: ${st.tasks.size}")
        sb.appendLine("ــــــــــــــــــــــــــــــــــــــــ")
        sb.appendLine()

        st.tasks.forEach { t ->
            val status = JalaliCalendar.getHabitStatus(t.startDateIso, todayStr) ?: return@forEach
            var pf = 0
            var sm = 0
            var sp = 0
            var em = 0
            st.logs.values.forEach { dayMap ->
                when (dayMap[t.id]) {
                    BiteType.PERFECT -> pf++
                    BiteType.SMALL -> sm++
                    BiteType.SPECIAL -> sp++
                    BiteType.EMERGENCY -> em++
                    null -> Unit
                }
            }
            val missed = (status.totalDays - (pf + sm + sp + em)).coerceAtLeast(0)
            sb.appendLine("🔹 عادت: ${t.name}")
            sb.appendLine("📅 وضعیت: چله ${status.cycle} | روز ${status.dayInCycle}")
            sb.appendLine()
            sb.appendLine("عملکرد تا امروز:")
            if (pf > 0) sb.appendLine("🌟 عالی (ستاره): $pf")
            if (sm > 0) sb.appendLine("✅ کوچک: $sm")
            if (sp > 0) sb.appendLine("🔶 ویژه: $sp")
            if (em > 0) sb.appendLine("🔴 اضطراری: $em")
            if (missed > 0) sb.appendLine("🔲 روزهای خالی: $missed")
            sb.appendLine("ــــــــــــــــــــــــــــــــــــــــ")
            sb.appendLine()
        }
        return sb.toString()
    }

    private fun mutateAppState(transform: (ChellehAppState) -> ChellehAppState) {
        val updated = transform(_uiState.value.appState)
        _uiState.update { it.copy(appState = updated) }
        viewModelScope.launch { repository.saveAppState(updated) }
    }

    class Factory(
        private val appContext: Context,
        private val repository: ChellehStorageRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ChellehViewModel(appContext.applicationContext, repository) as T
        }
    }
}
