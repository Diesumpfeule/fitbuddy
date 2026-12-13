package com.diesumpfeule.fitbuddy

import android.content.Context
import java.time.LocalDate

enum class Kind { CALISTHENICS, RUN, REST }

data class Exercise(val icon: String, val name: String, val detail: String)

data class Day(val short: String, val title: String, val kind: Kind, val exercises: List<Exercise>)

val PLAN = listOf(
    Day("Mo", "Calisthenics A – Push/Beine", Kind.CALISTHENICS, listOf(
        Exercise("💪", "Liegestütze", "3 × 8-12 (ggf. auf den Knien)"),
        Exercise("🦵", "Kniebeugen", "3 × 8-12"),
        Exercise("🔺", "Pike-Liegestütze", "3 × 8-12 (leichter: enge Liegestütze auf Knien)"),
        Exercise("🚶", "Ausfallschritte", "3 × 8-12 pro Bein"),
    )),
    Day("Di", "Laufintervall", Kind.RUN, listOf(
        Exercise("🚶", "Gehen", "10 min"), Exercise("🏃", "Joggen", "5 min locker"),
        Exercise("🚶", "Gehen", "10 min"), Exercise("🏃", "Joggen", "5 min locker"),
    )),
    Day("Mi", "Calisthenics B – Pull/Core", Kind.CALISTHENICS, listOf(
        Exercise("🦸", "Superman", "3 × 10-12, oben 2 s halten"),
        Exercise("❄️", "Reverse Snow Angels", "3 × 10-12 (auf dem Bauch)"),
        Exercise("🌉", "Glute Bridge", "3 × 12-15"),
        Exercise("📏", "Plank", "3 × 20-40 s"),
        Exercise("🐞", "Dead Bug", "3 × 8-10 pro Seite"),
    )),
    Day("Do", "Frei", Kind.REST, listOf(Exercise("🧘", "Spaziergang / Dehnen", "locker"))),
    Day("Fr", "Calisthenics C – Ganzkörper", Kind.CALISTHENICS, listOf(
        Exercise("💪", "Liegestütze", "3 × 8-12"),
        Exercise("🦵", "Kniebeugen", "3 × 8-12"),
        Exercise("🦸", "Superman", "3 × 10-12"),
        Exercise("📏", "Plank", "3 × 20-40 s"),
        Exercise("🦿", "Beinheben", "3 × 8-12"),
    )),
    Day("Sa", "Laufintervall", Kind.RUN, listOf(
        Exercise("🚶", "Gehen", "10 min"), Exercise("🏃", "Joggen", "5 min locker"),
        Exercise("🚶", "Gehen", "10 min"), Exercise("🏃", "Joggen", "5 min locker"),
    )),
    Day("So", "Frei", Kind.REST, listOf(Exercise("🧘", "Erholung", "nichts Geplantes"))),
)

data class WeightEntry(val date: LocalDate, val kg: Float)

class Store(ctx: Context) {
    private val p = ctx.getSharedPreferences("fitbuddy", Context.MODE_PRIVATE)

    var heightCm: Float
        get() = p.getFloat("height", 0f)
        set(v) = p.edit().putFloat("height", v).apply()

    var reminderEnabled: Boolean
        get() = p.getBoolean("rem_on", false)
        set(v) = p.edit().putBoolean("rem_on", v).apply()

    var reminderHour: Int
        get() = p.getInt("rem_h", 18)
        set(v) = p.edit().putInt("rem_h", v).apply()

    var reminderMinute: Int
        get() = p.getInt("rem_m", 0)
        set(v) = p.edit().putInt("rem_m", v).apply()

    fun weights(): List<WeightEntry> =
        (p.getString("weights", "") ?: "").split(";").filter { it.isNotBlank() }.mapNotNull {
            val (d, w) = it.split("=").takeIf { s -> s.size == 2 } ?: return@mapNotNull null
            WeightEntry(LocalDate.parse(d), w.toFloat())
        }.sortedBy { it.date }

    fun addWeight(kg: Float, date: LocalDate = LocalDate.now()) {
        val all = weights().filter { it.date != date } + WeightEntry(date, kg)
        p.edit().putString("weights", all.joinToString(";") { "${it.date}=${it.kg}" }).apply()
    }

    fun isDone(date: LocalDate, idx: Int) = p.getBoolean("done_${date}_$idx", false)
    fun setDone(date: LocalDate, idx: Int, v: Boolean) = p.edit().putBoolean("done_${date}_$idx", v).apply()
}
