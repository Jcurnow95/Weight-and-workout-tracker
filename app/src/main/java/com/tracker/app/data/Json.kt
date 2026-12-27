package com.tracker.app.data

import com.tracker.app.core.AppData
import com.tracker.app.core.MealLog
import com.tracker.app.core.MealSlot
import com.tracker.app.core.MealStatus
import com.tracker.app.core.PlanDay
import com.tracker.app.core.SetEntry
import com.tracker.app.core.Settings
import com.tracker.app.core.WeightEntry
import com.tracker.app.core.Workout
import com.tracker.app.core.WorkoutType
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Turns the app's data into JSON text and back. */
object Json {
    fun encode(d: AppData): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("weights", JSONArray().also { a ->
            d.weights.forEach { a.put(JSONObject().put("date", it.date.toString()).put("lb", it.lb)) }
        })
        root.put("meals", JSONArray().also { a ->
            d.meals.forEach { m ->
                val o = JSONObject().put("date", m.date.toString()).put("slot", m.slot.name).put("note", m.note)
                m.status?.let { o.put("status", it.name) }
                m.calories?.let { o.put("calories", it) }
                a.put(o)
            }
        })
        root.put("plan", JSONArray().also { a ->
            d.plan.forEach { a.put(JSONObject().put("lunch", it.lunch).put("snack", it.snack).put("dinner", it.dinner).put("evening", it.evening)) }
        })
        root.put("workouts", JSONArray().also { a ->
            d.workouts.forEach { w ->
                val o = JSONObject().put("id", w.id).put("date", w.date.toString()).put("type", w.type.name)
                    .put("name", w.name).put("notes", w.notes)
                w.durationSec?.let { o.put("durationSec", it) }
                w.distanceMi?.let { o.put("distanceMi", it) }
                w.workSec?.let { o.put("workSec", it) }
                w.restSec?.let { o.put("restSec", it) }
                w.rounds?.let { o.put("rounds", it) }
                w.effort?.let { o.put("effort", it) }
                w.avgHr?.let { o.put("avgHr", it) }
                w.caloriesBurned?.let { o.put("caloriesBurned", it) }
                o.put("sets", JSONArray().also { sa ->
                    w.sets.forEach { s ->
                        val so = JSONObject().put("exercise", s.exercise).put("reps", s.reps).put("weightLb", s.weightLb)
                        s.restSec?.let { so.put("restSec", it) }
                        sa.put(so)
                    }
                })
                a.put(o)
            }
        })
        val s = JSONObject().put("calorieMargin", d.settings.calorieMargin).put("breakfastName", d.settings.breakfastName).put("theme", d.settings.theme)
        d.settings.startDate?.let { s.put("startDate", it.toString()) }
        d.settings.startWeight?.let { s.put("startWeight", it) }
        d.settings.goalWeight?.let { s.put("goalWeight", it) }
        root.put("settings", s)
        return root.toString()
    }

    fun decode(text: String): AppData {
        val root = JSONObject(text)
        val weights = list(root.optJSONArray("weights")) { WeightEntry(LocalDate.parse(it.getString("date")), it.getDouble("lb")) }
        val meals = list(root.optJSONArray("meals")) {
            MealLog(
                LocalDate.parse(it.getString("date")),
                MealSlot.valueOf(it.getString("slot")),
                if (it.has("status")) MealStatus.valueOf(it.getString("status")) else null,
                if (it.has("calories")) it.getInt("calories") else null,
                it.optString("note", "")
            )
        }
        val plan = list(root.optJSONArray("plan")) {
            PlanDay(it.optString("lunch", ""), it.optString("snack", ""), it.optString("dinner", ""), it.optString("evening", ""))
        }
        val workouts = list(root.optJSONArray("workouts")) { o ->
            Workout(
                id = o.getString("id"),
                date = LocalDate.parse(o.getString("date")),
                type = WorkoutType.valueOf(o.getString("type")),
                sets = list(o.optJSONArray("sets")) { s ->
                    SetEntry(s.optString("exercise", ""), s.optInt("reps", 0), s.optDouble("weightLb", 0.0), if (s.has("restSec")) s.getInt("restSec") else null)
                },
                name = o.optString("name", ""),
                durationSec = if (o.has("durationSec")) o.getInt("durationSec") else null,
                distanceMi = if (o.has("distanceMi")) o.getDouble("distanceMi") else null,
                workSec = if (o.has("workSec")) o.getInt("workSec") else null,
                restSec = if (o.has("restSec")) o.getInt("restSec") else null,
                rounds = if (o.has("rounds")) o.getInt("rounds") else null,
                effort = if (o.has("effort")) o.getString("effort") else null,
                avgHr = if (o.has("avgHr")) o.getInt("avgHr") else null,
                caloriesBurned = if (o.has("caloriesBurned")) o.getInt("caloriesBurned") else null,
                notes = o.optString("notes", "")
            )
        }
        val s = root.optJSONObject("settings") ?: JSONObject()
        val settings = Settings(
            startDate = if (s.has("startDate")) LocalDate.parse(s.getString("startDate")) else null,
            startWeight = if (s.has("startWeight")) s.getDouble("startWeight") else null,
            goalWeight = if (s.has("goalWeight")) s.getDouble("goalWeight") else null,
            calorieMargin = s.optInt("calorieMargin", 50),
            breakfastName = s.optString("breakfastName", "Protein shake"),
            theme = s.optString("theme", "Forest")
        )
        return AppData(weights, meals, plan, workouts, settings)
    }

    private fun <T> list(a: JSONArray?, f: (JSONObject) -> T): List<T> {
        if (a == null) return emptyList()
        val out = ArrayList<T>()
        for (i in 0 until a.length()) out.add(f(a.getJSONObject(i)))
        return out
    }
}
