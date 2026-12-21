package id.jejakgempa

import androidx.core.os.bundleOf
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.NavController

/** One typed contract shared by both list destinations and the detail screen. */
object ReportRoute {
    private const val KEY = "quakeId"

    fun open(nav: NavController, id: String) {
        if (id.isBlank() || nav.currentDestination?.id == R.id.detail) return
        nav.navigate(R.id.detail, bundleOf(KEY to id))
    }

    fun read(handle: SavedStateHandle): String = handle.get<String>(KEY).orEmpty()
}
