package com.example.data

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLDecoder
import java.net.URLEncoder

private val Context.chellehDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "chelleh_neshin_store"
)

data class PersistedSettings(
    val hasCompletedTutorial: Boolean = false,
    val hasRequestedNotificationPermission: Boolean = false,
    val isDarkMode: Boolean = false,
    val fontScale: FontScaleOption = FontScaleOption.MD,
    val pin: String? = null,
    val dailyReminder: DailyReminderConfig = DailyReminderConfig(),
    val appState: ChellehAppState = ChellehAppState(),
)

data class RestoredBackupData(
    val appState: ChellehAppState,
    val pin: String?,
    val dailyReminder: DailyReminderConfig? = null,
    val isDarkMode: Boolean? = null,
    val fontScale: FontScaleOption? = null,
)

class ChellehStorageRepository(private val context: Context) {

    private object Keys {
        val HAS_COMPLETED_TUTORIAL = booleanPreferencesKey("has_completed_tutorial")
        val HAS_REQUESTED_NOTIFICATION_PERMISSION = booleanPreferencesKey("has_requested_notification_permission")
        val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
        val FONT_SCALE = stringPreferencesKey("font_scale")
        val PIN_CODE = stringPreferencesKey("pin_code")
        val DAILY_REMINDER_ENABLED = booleanPreferencesKey("daily_reminder_enabled")
        val DAILY_REMINDER_HOUR = intPreferencesKey("daily_reminder_hour")
        val DAILY_REMINDER_MINUTE = intPreferencesKey("daily_reminder_minute")
        val APP_STATE_JSON = stringPreferencesKey("app_state_json")
        val QUOTE_HISTORY = stringPreferencesKey("quote_history")
        val VERSE_HISTORY = stringPreferencesKey("verse_history")
    }

    val quotes: List<QuoteItem> by lazy { loadContent().first }
    val verses: List<VerseItem> by lazy { loadContent().second }

    private fun loadContent(): Pair<List<QuoteItem>, List<VerseItem>> {
        return try {
            val raw = context.assets.open("chelleh_content.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = JSONObject(raw)
            val qArr = root.optJSONArray("quotes") ?: JSONArray()
            val parsedQuotes = buildList {
                for (i in 0 until qArr.length()) {
                    val full = qArr.optString(i)
                    val regex = Regex("(.+?)\\s*\\((.+)\\)$")
                    val match = regex.find(full)
                    if (match != null) {
                        add(QuoteItem(match.groupValues[1].trim(), match.groupValues[2].trim()))
                    } else if (full.isNotBlank()) {
                        add(QuoteItem(full.trim(), null))
                    }
                }
            }
            val vArr = root.optJSONArray("verses") ?: JSONArray()
            val parsedVerses = buildList {
                for (i in 0 until vArr.length()) {
                    val obj = vArr.optJSONObject(i) ?: continue
                    add(
                        VerseItem(
                            arabic = obj.optString("a"),
                            translation = obj.optString("t"),
                            tafsir = obj.optString("d"),
                        )
                    )
                }
            }
            parsedQuotes to parsedVerses
        } catch (_: Exception) {
            listOf(QuoteItem("کار اندکی که بر آن مداومت ورزی، از کار بسیاری که از آن خسته شوی امیدوارکننده‌تر است.", "امام علی ع")) to
                listOf(VerseItem("فَإِنَّ مَعَ الْعُسْرِ يُسْرًا", "پس به یقین با سختی آسانی است. (انشراح/۵)", "پیام آیه: سختی‌ها و مشکلات، درون خود آسانی و گشایش به همراه دارند."))
        }
    }

    val settingsFlow: Flow<PersistedSettings> = context.chellehDataStore.data.map { prefs ->
        PersistedSettings(
            hasCompletedTutorial = prefs[Keys.HAS_COMPLETED_TUTORIAL] ?: false,
            hasRequestedNotificationPermission = prefs[Keys.HAS_REQUESTED_NOTIFICATION_PERMISSION] ?: false,
            isDarkMode = prefs[Keys.IS_DARK_MODE] ?: false,
            fontScale = FontScaleOption.fromKey(prefs[Keys.FONT_SCALE]),
            pin = prefs[Keys.PIN_CODE]?.takeIf { it.length == 4 },
            dailyReminder = DailyReminderConfig(
                enabled = prefs[Keys.DAILY_REMINDER_ENABLED] ?: false,
                hour = (prefs[Keys.DAILY_REMINDER_HOUR] ?: 21).coerceIn(0, 23),
                minute = (prefs[Keys.DAILY_REMINDER_MINUTE] ?: 0).coerceIn(0, 59),
            ),
            appState = decodeAppState(prefs[Keys.APP_STATE_JSON]),
        )
    }

    suspend fun saveDailyReminder(config: DailyReminderConfig) {
        context.chellehDataStore.edit { prefs ->
            prefs[Keys.DAILY_REMINDER_ENABLED] = config.enabled
            prefs[Keys.DAILY_REMINDER_HOUR] = config.hour.coerceIn(0, 23)
            prefs[Keys.DAILY_REMINDER_MINUTE] = config.minute.coerceIn(0, 59)
        }
    }

    suspend fun markTutorialCompleted() {
        context.chellehDataStore.edit { it[Keys.HAS_COMPLETED_TUTORIAL] = true }
    }

    suspend fun markNotificationPermissionRequested() {
        context.chellehDataStore.edit { it[Keys.HAS_REQUESTED_NOTIFICATION_PERMISSION] = true }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.chellehDataStore.edit { it[Keys.IS_DARK_MODE] = enabled }
    }

    suspend fun setFontScale(option: FontScaleOption) {
        context.chellehDataStore.edit { it[Keys.FONT_SCALE] = option.key }
    }

    suspend fun setPin(pin: String?) {
        context.chellehDataStore.edit { prefs ->
            if (pin.isNullOrEmpty()) prefs.remove(Keys.PIN_CODE) else prefs[Keys.PIN_CODE] = pin
        }
    }

    suspend fun saveAppState(state: ChellehAppState) {
        val json = encodeAppState(state)
        context.chellehDataStore.edit { it[Keys.APP_STATE_JSON] = json }
    }

    suspend fun nextUniqueQuote(): QuoteItem {
        val list = quotes
        if (list.isEmpty()) return QuoteItem("", null)
        val idx = pickNextUniqueIndex(list.size, Keys.QUOTE_HISTORY)
        return list[idx]
    }

    suspend fun nextUniqueVerse(): VerseItem {
        val list = verses
        if (list.isEmpty()) return VerseItem("", "", "")
        val idx = pickNextUniqueIndex(list.size, Keys.VERSE_HISTORY)
        return list[idx]
    }

    private suspend fun pickNextUniqueIndex(size: Int, key: Preferences.Key<String>): Int {
        val raw = context.chellehDataStore.data.first()[key]
        val history = mutableListOf<Int>()
        if (!raw.isNullOrBlank()) {
            try {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val v = arr.optInt(i, -1)
                    if (v in 0 until size) history.add(v)
                }
            } catch (_: Exception) {
            }
        }
        val activeHistory = if (history.size >= size) mutableListOf() else history
        val available = (0 until size).filter { it !in activeHistory }
        val chosen = available.random()
        activeHistory.add(chosen)
        val outArr = JSONArray().apply { activeHistory.forEach { put(it) } }
        context.chellehDataStore.edit { it[key] = outArr.toString() }
        return chosen
    }

    // --- Backup v7 format (100% compatible with original HTML app) ---
    fun exportBackupV7(state: ChellehAppState, pin: String?): String {
        val pTasks = JSONArray()
        state.tasks.forEach { t ->
            val arr = JSONArray().apply {
                put(t.id.removePrefix("tk_"))
                put(t.name)
                put(t.startDateIso)
                put(t.biteDefs.small)
                put(t.biteDefs.special)
                put(t.biteDefs.emergency)
            }
            pTasks.put(arr)
        }

        val taskIds = state.tasks.map { it.id }
        val pLogs = JSONArray()
        state.logs.forEach { (dateStr, taskMap) ->
            val entries = JSONArray()
            taskMap.forEach { (taskId, bite) ->
                val idx = taskIds.indexOf(taskId)
                if (idx >= 0) {
                    entries.put(JSONArray().apply { put(idx); put(bite.code) })
                }
            }
            if (entries.length() > 0) {
                pLogs.put(JSONArray().apply { put(dateStr); put(entries) })
            }
        }

        val pDated = JSONArray()
        state.datedPrograms.forEach { p ->
            val subs = JSONArray().apply { p.subtasks.forEach { put(it) } }
            val compObj = JSONObject()
            p.completions.forEach { (dKey, comp) ->
                compObj.put(
                    dKey,
                    JSONObject().apply {
                        put("done", comp.done)
                        put("subtasks", JSONArray().apply { comp.subtasks.forEach { put(it) } })
                    }
                )
            }
            pDated.put(
                JSONArray().apply {
                    put(p.id.removePrefix("pg_"))
                    put(p.title)
                    put(p.dateIso)
                    put(if (p.done) 1 else 0)
                    put(p.desc)
                    put(p.recurrence.key)
                    put(subs)
                    put(compObj)
                }
            )
        }

        val pFree = JSONArray()
        state.freePrograms.forEach { p ->
            pFree.put(
                JSONArray().apply {
                    put(p.id.removePrefix("pf_"))
                    put(p.title)
                    put(if (p.done) 1 else 0)
                    put(p.desc)
                    put(JSONArray().apply { p.subtasks.forEach { put(it) } })
                    put(JSONArray().apply { p.doneSubtasks.forEach { put(it) } })
                }
            )
        }

        val packed = JSONArray().apply {
            put(7)
            put(pTasks)
            put(pLogs)
            put(pin ?: "")
            put(JSONArray().apply { put(pDated); put(pFree) })
        }

        val utf8Bytes = packed.toString().toByteArray(Charsets.UTF_8)
        return Base64.encodeToString(utf8Bytes, Base64.NO_WRAP)
    }

    // --- Full Human-Readable JSON Backup (v8) ---
    fun exportBackupJson(
        state: ChellehAppState,
        pin: String?,
        dailyReminder: DailyReminderConfig,
        isDarkMode: Boolean,
        fontScale: FontScaleOption,
        exportedAtIso: String,
    ): String {
        val settingsObj = JSONObject().apply {
            put("isDarkMode", isDarkMode)
            put("fontScale", fontScale.key)
            put(
                "dailyReminder",
                JSONObject().apply {
                    put("enabled", dailyReminder.enabled)
                    put("hour", dailyReminder.hour.coerceIn(0, 23))
                    put("minute", dailyReminder.minute.coerceIn(0, 59))
                }
            )
        }
        val root = JSONObject().apply {
            put("app", "chelleh_neshin")
            put("formatVersion", 8)
            put("exportedAt", exportedAtIso)
            put("pin", pin ?: "")
            put("settings", settingsObj)
            put("state", encodeAppStateObject(state))
        }
        return root.toString(2)
    }

    fun importBackup(rawInput: String): RestoredBackupData? {
        val trimmed = rawInput.trim().removePrefix("\uFEFF")
        if (trimmed.isEmpty() || trimmed.length > 5_000_000) return null

        val decodedStr = if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            trimmed
        } else {
            try {
                val bytes = Base64.decode(trimmed, Base64.DEFAULT)
                val s = String(bytes, Charsets.UTF_8).trim().removePrefix("\uFEFF")
                if (s.startsWith("[") || s.startsWith("{")) s
                else URLDecoder.decode(s, "UTF-8")
            } catch (_: Exception) {
                return null
            }
        }

        return try {
            if (decodedStr.trimStart().startsWith("[")) {
                val imp = JSONArray(decodedStr)
                if (imp.optInt(0) != 7) return null
                val pTasks = imp.optJSONArray(1) ?: JSONArray()
                val pLogs = imp.optJSONArray(2) ?: JSONArray()
                val pin = imp.optString(3).takeIf { it.length == 4 }
                val pProgs = imp.optJSONArray(4)

                val tasks = mutableListOf<HabitTask>()
                for (i in 0 until pTasks.length()) {
                    val t = pTasks.optJSONArray(i) ?: continue
                    val rawId = t.optString(0)
                    val id = if (rawId.startsWith("tk_") || rawId.startsWith("task_")) rawId else "tk_$rawId"
                    tasks.add(
                        HabitTask(
                            id = id,
                            name = t.optString(1),
                            startDateIso = t.optString(2).take(10),
                            biteDefs = BiteDefs(
                                small = t.optString(3),
                                special = t.optString(4),
                                emergency = t.optString(5),
                            ),
                        )
                    )
                }

                val logs = mutableMapOf<String, MutableMap<String, BiteType>>()
                for (i in 0 until pLogs.length()) {
                    val entry = pLogs.optJSONArray(i) ?: continue
                    val dateKey = entry.optString(0)
                    val items = entry.optJSONArray(1) ?: continue
                    val dayMap = mutableMapOf<String, BiteType>()
                    for (j in 0 until items.length()) {
                        val dl = items.optJSONArray(j) ?: continue
                        val tIdx = dl.optInt(0, -1)
                        val bite = BiteType.fromCode(dl.optInt(1, -1))
                        if (tIdx in tasks.indices && bite != null) {
                            dayMap[tasks[tIdx].id] = bite
                        }
                    }
                    if (dayMap.isNotEmpty()) logs[dateKey] = dayMap
                }

                val dated = mutableListOf<DatedProgram>()
                val free = mutableListOf<FreeProgram>()
                if (pProgs != null && pProgs.length() >= 2) {
                    val dArr = pProgs.optJSONArray(0) ?: JSONArray()
                    for (i in 0 until dArr.length()) {
                        val p = dArr.optJSONArray(i) ?: continue
                        val subsArr = p.optJSONArray(6) ?: JSONArray()
                        val subs = (0 until subsArr.length()).map { subsArr.optString(it) }
                        val compObj = p.optJSONObject(7) ?: JSONObject()
                        val compMap = mutableMapOf<String, DatedCompletion>()
                        compObj.keys().forEach { dk ->
                            val co = compObj.optJSONObject(dk) ?: return@forEach
                            val stArr = co.optJSONArray("subtasks") ?: JSONArray()
                            compMap[dk] = DatedCompletion(
                                done = co.optBoolean("done", false),
                                subtasks = (0 until stArr.length()).map { stArr.optInt(it) },
                            )
                        }
                        dated.add(
                            DatedProgram(
                                id = "pg_${p.optString(0)}",
                                title = p.optString(1),
                                dateIso = p.optString(2).take(10),
                                done = p.optInt(3) == 1,
                                desc = p.optString(4),
                                recurrence = RecurrenceType.fromKey(p.optString(5)),
                                subtasks = subs,
                                completions = compMap,
                            )
                        )
                    }

                    val fArr = pProgs.optJSONArray(1) ?: JSONArray()
                    for (i in 0 until fArr.length()) {
                        val p = fArr.optJSONArray(i) ?: continue
                        val subsArr = p.optJSONArray(4) ?: JSONArray()
                        val doneSubsArr = p.optJSONArray(5) ?: JSONArray()
                        free.add(
                            FreeProgram(
                                id = "pf_${p.optString(0)}",
                                title = p.optString(1),
                                done = p.optInt(2) == 1,
                                desc = p.optString(3),
                                subtasks = (0 until subsArr.length()).map { subsArr.optString(it) },
                                doneSubtasks = (0 until doneSubsArr.length()).map { doneSubsArr.optInt(it) },
                            )
                        )
                    }
                }

                RestoredBackupData(
                    appState = ChellehAppState(
                        tasks = tasks,
                        logs = logs,
                        datedPrograms = dated,
                        freePrograms = free,
                    ),
                    pin = pin,
                )
            } else {
                val obj = JSONObject(decodedStr)
                val stObj = obj.optJSONObject("state")
                    ?: obj.optJSONObject("appState")
                    ?: obj.takeIf { it.has("tasks") || it.has("logs") || it.has("programs") }
                    ?: return null
                val pin = obj.optString("pin").takeIf { it.length == 4 && it.all(Char::isDigit) }
                val settingsObj = obj.optJSONObject("settings")
                val isDarkMode = settingsObj?.takeIf { it.has("isDarkMode") }?.optBoolean("isDarkMode")
                val fontScale = settingsObj?.takeIf { it.has("fontScale") }
                    ?.let { FontScaleOption.fromKey(it.optString("fontScale")) }
                val reminderObj = settingsObj?.optJSONObject("dailyReminder")
                val dailyReminder = reminderObj?.let {
                    DailyReminderConfig(
                        enabled = it.optBoolean("enabled", false),
                        hour = it.optInt("hour", 21).coerceIn(0, 23),
                        minute = it.optInt("minute", 0).coerceIn(0, 59),
                    )
                }
                RestoredBackupData(
                    appState = decodeAppState(stObj.toString()),
                    pin = pin,
                    dailyReminder = dailyReminder,
                    isDarkMode = isDarkMode,
                    fontScale = fontScale,
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun encodeAppState(state: ChellehAppState): String = encodeAppStateObject(state).toString()

    private fun encodeAppStateObject(state: ChellehAppState): JSONObject {
        val root = JSONObject()

        val tasksArr = JSONArray()
        state.tasks.forEach { t ->
            tasksArr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("name", t.name)
                    put("startDate", t.startDateIso)
                    put(
                        "biteDefs",
                        JSONObject().apply {
                            put("small", t.biteDefs.small)
                            put("special", t.biteDefs.special)
                            put("emergency", t.biteDefs.emergency)
                        }
                    )
                }
            )
        }
        root.put("tasks", tasksArr)

        val logsObj = JSONObject()
        state.logs.forEach { (dateKey, map) ->
            val dayObj = JSONObject()
            map.forEach { (tid, bite) -> dayObj.put(tid, bite.key) }
            logsObj.put(dateKey, dayObj)
        }
        root.put("logs", logsObj)

        val progsObj = JSONObject()
        val datedArr = JSONArray()
        state.datedPrograms.forEach { p ->
            val compObj = JSONObject()
            p.completions.forEach { (dk, comp) ->
                compObj.put(
                    dk,
                    JSONObject().apply {
                        put("done", comp.done)
                        put("subtasks", JSONArray().apply { comp.subtasks.forEach { put(it) } })
                    }
                )
            }
            datedArr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("title", p.title)
                    put("desc", p.desc)
                    put("date", p.dateIso)
                    put("done", p.done)
                    put("recurrence", p.recurrence.key)
                    put("subtasks", JSONArray().apply { p.subtasks.forEach { put(it) } })
                    put("completions", compObj)
                    put("notifyEnabled", p.notifyEnabled)
                    put("notifyHour", p.notifyHour)
                    put("notifyMinute", p.notifyMinute)
                }
            )
        }
        progsObj.put("dated", datedArr)

        val freeArr = JSONArray()
        state.freePrograms.forEach { p ->
            freeArr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("title", p.title)
                    put("desc", p.desc)
                    put("done", p.done)
                    put("subtasks", JSONArray().apply { p.subtasks.forEach { put(it) } })
                    put("doneSubtasks", JSONArray().apply { p.doneSubtasks.forEach { put(it) } })
                    put("notifyEnabled", p.notifyEnabled)
                    put("notifyHour", p.notifyHour)
                    put("notifyMinute", p.notifyMinute)
                }
            )
        }
        progsObj.put("free", freeArr)

        val dOrdersObj = JSONObject()
        state.datedOrders.forEach { (k, list) ->
            dOrdersObj.put(k, JSONArray().apply { list.forEach { put(it) } })
        }
        progsObj.put("datedOrders", dOrdersObj)

        val dnOrdersObj = JSONObject()
        state.doneOrders.forEach { (k, list) ->
            dnOrdersObj.put(k, JSONArray().apply { list.forEach { put(it) } })
        }
        progsObj.put("doneOrders", dnOrdersObj)

        root.put("programs", progsObj)
        return root
    }

    private fun decodeAppState(raw: String?): ChellehAppState {
        if (raw.isNullOrBlank()) return ChellehAppState()
        return try {
            val root = JSONObject(raw)
            val tasksArr = root.optJSONArray("tasks") ?: JSONArray()
            val tasks = (0 until tasksArr.length()).mapNotNull { i ->
                val obj = tasksArr.optJSONObject(i) ?: return@mapNotNull null
                val bd = obj.optJSONObject("biteDefs")
                HabitTask(
                    id = obj.optString("id"),
                    name = obj.optString("name"),
                    startDateIso = obj.optString("startDate").take(10),
                    biteDefs = BiteDefs(
                        small = bd?.optString("small") ?: "",
                        special = bd?.optString("special") ?: "",
                        emergency = bd?.optString("emergency") ?: "",
                    ),
                )
            }

            val logsObj = root.optJSONObject("logs") ?: JSONObject()
            val logs = mutableMapOf<String, Map<String, BiteType>>()
            logsObj.keys().forEach { dateKey ->
                val dayObj = logsObj.optJSONObject(dateKey) ?: return@forEach
                val dayMap = mutableMapOf<String, BiteType>()
                dayObj.keys().forEach { tid ->
                    val bite = BiteType.fromKey(dayObj.optString(tid))
                    if (bite != null) dayMap[tid] = bite
                }
                if (dayMap.isNotEmpty()) logs[dateKey] = dayMap
            }

            val progsObj = root.optJSONObject("programs") ?: JSONObject()
            val datedArr = progsObj.optJSONArray("dated") ?: JSONArray()
            val dated = (0 until datedArr.length()).mapNotNull { i ->
                val obj = datedArr.optJSONObject(i) ?: return@mapNotNull null
                val subsArr = obj.optJSONArray("subtasks") ?: JSONArray()
                val compObj = obj.optJSONObject("completions") ?: JSONObject()
                val comps = mutableMapOf<String, DatedCompletion>()
                compObj.keys().forEach { dk ->
                    val co = compObj.optJSONObject(dk) ?: return@forEach
                    val stArr = co.optJSONArray("subtasks") ?: JSONArray()
                    comps[dk] = DatedCompletion(
                        done = co.optBoolean("done", false),
                        subtasks = (0 until stArr.length()).map { stArr.optInt(it) },
                    )
                }
                DatedProgram(
                    id = obj.optString("id"),
                    title = obj.optString("title"),
                    desc = obj.optString("desc"),
                    dateIso = obj.optString("date").take(10),
                    done = obj.optBoolean("done", false),
                    recurrence = RecurrenceType.fromKey(obj.optString("recurrence")),
                    subtasks = (0 until subsArr.length()).map { subsArr.optString(it) },
                    completions = comps,
                    notifyEnabled = obj.optBoolean("notifyEnabled", false),
                    notifyHour = obj.optInt("notifyHour", 9).coerceIn(0, 23),
                    notifyMinute = obj.optInt("notifyMinute", 0).coerceIn(0, 59),
                )
            }

            val freeArr = progsObj.optJSONArray("free") ?: JSONArray()
            val free = (0 until freeArr.length()).mapNotNull { i ->
                val obj = freeArr.optJSONObject(i) ?: return@mapNotNull null
                val subsArr = obj.optJSONArray("subtasks") ?: JSONArray()
                val doneSubsArr = obj.optJSONArray("doneSubtasks") ?: JSONArray()
                FreeProgram(
                    id = obj.optString("id"),
                    title = obj.optString("title"),
                    desc = obj.optString("desc"),
                    done = obj.optBoolean("done", false),
                    subtasks = (0 until subsArr.length()).map { subsArr.optString(it) },
                    doneSubtasks = (0 until doneSubsArr.length()).map { doneSubsArr.optInt(it) },
                    notifyEnabled = obj.optBoolean("notifyEnabled", false),
                    notifyHour = obj.optInt("notifyHour", 9).coerceIn(0, 23),
                    notifyMinute = obj.optInt("notifyMinute", 0).coerceIn(0, 59),
                )
            }

            val datedOrders = mutableMapOf<String, List<String>>()
            progsObj.optJSONObject("datedOrders")?.let { dObj ->
                dObj.keys().forEach { k ->
                    val arr = dObj.optJSONArray(k) ?: return@forEach
                    datedOrders[k] = (0 until arr.length()).map { arr.optString(it) }
                }
            }

            val doneOrders = mutableMapOf<String, List<String>>()
            progsObj.optJSONObject("doneOrders")?.let { dObj ->
                dObj.keys().forEach { k ->
                    val arr = dObj.optJSONArray(k) ?: return@forEach
                    doneOrders[k] = (0 until arr.length()).map { arr.optString(it) }
                }
            }

            ChellehAppState(
                tasks = tasks,
                logs = logs,
                datedPrograms = dated,
                freePrograms = free,
                datedOrders = datedOrders,
                doneOrders = doneOrders,
            )
        } catch (_: Exception) {
            ChellehAppState()
        }
    }
}
