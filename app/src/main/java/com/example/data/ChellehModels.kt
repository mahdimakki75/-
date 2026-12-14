package com.example.data

enum class BiteType(val key: String, val code: Int, val label: String) {
    PERFECT("perfect", 4, "عالی"),
    SMALL("small", 1, "کوچک"),
    SPECIAL("special", 2, "ویژه"),
    EMERGENCY("emergency", 3, "اضطراری");

    companion object {
        fun fromKey(key: String?): BiteType? = entries.firstOrNull { it.key == key }
        fun fromCode(code: Int): BiteType? = entries.firstOrNull { it.code == code }
    }
}

enum class RecurrenceType(val key: String, val label: String) {
    NONE("none", "بدون تکرار (فقط یکبار)"),
    DAILY("daily", "هر روز"),
    WEEKLY("weekly", "هر هفته"),
    MONTHLY("monthly", "هر ماه");

    companion object {
        fun fromKey(key: String?): RecurrenceType =
            entries.firstOrNull { it.key == key } ?: NONE
    }
}

enum class FontScaleOption(val key: String, val label: String, val scale: Float) {
    XS("12px", "خیلی کوچک", 0.86f),
    SM("13px", "کمی کوچک", 0.93f),
    MD("14px", "متوسط", 1.0f),
    LG("16px", "بزرگ", 1.12f),
    XL("18px", "خیلی بزرگ", 1.24f),
    XXL("20px", "غول‌پیکر", 1.36f);

    companion object {
        fun fromKey(key: String?): FontScaleOption =
            entries.firstOrNull { it.key == key } ?: MD
    }
}

data class BiteDefs(
    val small: String = "",
    val special: String = "",
    val emergency: String = "",
)

data class HabitTask(
    val id: String,
    val name: String,
    val startDateIso: String,
    val biteDefs: BiteDefs = BiteDefs(),
)

data class DatedCompletion(
    val done: Boolean = false,
    val subtasks: List<Int> = emptyList(),
)

data class DailyReminderConfig(
    val enabled: Boolean = false,
    val hour: Int = 21,
    val minute: Int = 0,
)

data class DatedProgram(
    val id: String,
    val title: String,
    val desc: String = "",
    val dateIso: String,
    val done: Boolean = false,
    val recurrence: RecurrenceType = RecurrenceType.NONE,
    val subtasks: List<String> = emptyList(),
    val completions: Map<String, DatedCompletion> = emptyMap(),
    val notifyEnabled: Boolean = false,
    val notifyHour: Int = 9,
    val notifyMinute: Int = 0,
)

data class FreeProgram(
    val id: String,
    val title: String,
    val desc: String = "",
    val done: Boolean = false,
    val subtasks: List<String> = emptyList(),
    val doneSubtasks: List<Int> = emptyList(),
    val notifyEnabled: Boolean = false,
    val notifyHour: Int = 9,
    val notifyMinute: Int = 0,
)

data class ChellehAppState(
    val tasks: List<HabitTask> = emptyList(),
    val logs: Map<String, Map<String, BiteType>> = emptyMap(),
    val datedPrograms: List<DatedProgram> = emptyList(),
    val freePrograms: List<FreeProgram> = emptyList(),
    val datedOrders: Map<String, List<String>> = emptyMap(),
    val doneOrders: Map<String, List<String>> = emptyMap(),
)

data class VerseItem(
    val arabic: String,
    val translation: String,
    val tafsir: String,
)

data class QuoteItem(
    val text: String,
    val source: String?,
)

enum class MainTab(val title: String) {
    HOME("خانه"),
    HABITS("عادت‌ها"),
    TRACKER("ثبت روزانه"),
    PROGRAMS("کارها"),
    REPORT("گزارش"),
}
