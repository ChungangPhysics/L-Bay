package com.cau.lift.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.cau.lift.data.model.Course
import com.cau.lift.data.model.NextClassRoute
import com.cau.lift.data.model.building310Floors
import com.cau.lift.data.model.nextClassRouteWithFirstDeparture
import java.time.LocalDateTime

/** Device-local weekday settings, kept separate from the server course payload. */
internal object FirstClassDepartureStore {
    private var prefs: SharedPreferences? = null
    private var owner: String? = null

    fun setOwner(username: String?) { owner = username }

    private fun key(day: Int): String = owner?.let { "account:$it:$day" } ?: day.toString()

    fun initialize(context: Context) {
        prefs = context.applicationContext.getSharedPreferences("first_class_departure", Context.MODE_PRIVATE)
    }

    fun get(day: Int): Int? = prefs?.getInt(key(day), 0)?.takeIf { it in building310Floors }

    fun set(day: Int, floor: Int?) {
        if (day !in 1..7 || (floor != null && floor !in building310Floors)) return
        prefs?.edit()?.apply {
            if (floor == null) remove(key(day)) else putInt(key(day), floor)
        }?.apply()
    }

    fun resolve(courses: List<Course>, now: LocalDateTime): NextClassRoute? =
        nextClassRouteWithFirstDeparture(courses, now, ::get)
}
