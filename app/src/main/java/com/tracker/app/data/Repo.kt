package com.tracker.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.tracker.app.core.AppData
import java.io.File

/** Holds the app's data in memory and keeps it saved in a file on the phone. */
object Repo {
    var data by mutableStateOf(AppData())
        private set

    private var file: File? = null

    fun init(context: Context) {
        if (file != null) return
        val f = File(context.filesDir, "data.json")
        file = f
        if (f.exists()) {
            try {
                data = Json.decode(f.readText())
            } catch (e: Exception) {
                // Keep the unreadable file so nothing is lost, and start fresh.
                f.copyTo(File(context.filesDir, "data-unreadable.json"), overwrite = true)
            }
        }
    }

    fun update(change: (AppData) -> AppData) {
        data = change(data)
        save()
    }

    fun exportText(): String = Json.encode(data)

    /** Replaces everything with the contents of a backup file. Throws if the text is not a backup. */
    fun restore(text: String) {
        data = Json.decode(text)
        save()
    }

    private fun save() {
        val f = file ?: return
        val tmp = File(f.parentFile, f.name + ".tmp")
        tmp.writeText(Json.encode(data))
        if (!tmp.renameTo(f)) {
            f.writeText(Json.encode(data))
            tmp.delete()
        }
    }
}
