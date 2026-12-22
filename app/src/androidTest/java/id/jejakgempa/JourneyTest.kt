package id.jejakgempa

import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.material.navigation.NavigationBarView
import com.google.android.material.navigationrail.NavigationRailView
import id.jejakgempa.core.domain.QuakeRepository
import id.jejakgempa.core.domain.RefreshQuakes
import java.io.File
import kotlinx.coroutines.flow.flowOf
import leakcanary.DetectLeaksAfterTestSuccess
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.loadKoinModules
import org.koin.dsl.module

/** Run on a fresh test install. No dependence on the order of the live BMKG feed. */
@RunWith(AndroidJUnit4::class)
class JourneyTest {
    @get:Rule
    val leaks = DetectLeaksAfterTestSuccess()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context get() = instrumentation.targetContext

    @Test
    fun migrateRotateAndToggleFavorite() {
        check(!context.getDatabasePath("jejak-secure.db").exists()) { "Use a fresh emulator or clean test install" }
        val key = File(context.noBackupFilesDir, "vault.key")
        check(!key.exists() && !context.getDatabasePath("jejak.db").exists())
        seedLegacyReports()
        // A damaged wrapped key must never erase the legacy source.
        key.writeBytes(byteArrayOf(1, 2, 3))
        val repository = GlobalContext.get().get<QuakeRepository>()
        val offline = object : QuakeRepository by repository {
            override fun refresh() = flowOf(1797750500000L)
        }
        loadKoinModules(module { factory { RefreshQuakes(offline) } })

        ActivityScenario.launch(MainActivity::class.java).use { screen ->
            screen.await("recovery controls") { findViewById<View>(R.id.reset)?.isShown == true }
            capture("recovery")
            onView(withId(R.id.reset)).perform(click())
            onView(withId(android.R.id.button2)).perform(click())
            check(key.length() == 3L && context.getDatabasePath("jejak.db").exists())
            onView(withId(R.id.reset)).perform(click())
            onView(withId(android.R.id.button1)).perform(click())
            screen.await("portrait list") { (findViewById<RecyclerView>(R.id.reports)?.childCount ?: 0) > 0 }
            verifyVault()
            capture("home")
            screen.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
            screen.await("first card visible in landscape") {
                val list = findViewById<RecyclerView>(R.id.reports)
                val card = list?.getChildAt(0)
                resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE &&
                    findViewById<View>(R.id.navigation) is NavigationRailView &&
                    card != null && card.height > 0 && card.bottom <= list.height &&
                    card.height == card.findViewById<View>(R.id.content).height
            }
            capture("landscape")
            screen.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
            screen.await("return to portrait") {
                resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT &&
                    findViewById<RecyclerView>(R.id.reports)?.getChildAt(0) != null
            }
            screen.onActivity { it.findViewById<RecyclerView>(R.id.reports).getChildAt(0).performClick() }
            screen.awaitButton(R.string.save)
            capture("detail")
            screen.onActivity { it.findViewById<View>(R.id.save).performClick() }
            screen.awaitButton(R.string.unsave)
            screen.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            screen.await("home after save") { findViewById<View>(R.id.reports)?.isShown == true }
            screen.onActivity { it.findViewById<NavigationBarView>(R.id.navigation).selectedItemId = R.id.favorites }
            screen.await("original and new favorites in split") { currentList()?.adapter?.itemCount == 2 }
            capture("favorite")
            screen.onActivity { it.currentList()!!.getChildAt(0).performClick() }
            screen.awaitButton(R.string.unsave)
            screen.onActivity { it.findViewById<View>(R.id.save).performClick() }
            screen.awaitButton(R.string.save)
            screen.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            screen.await("original favorite preserved") { currentList()?.adapter?.itemCount == 1 }
            screen.onActivity { it.findViewById<NavigationBarView>(R.id.navigation).selectedItemId = R.id.home }
            screen.await("list restored") { findViewById<RecyclerView>(R.id.reports)?.getChildAt(0) != null }
            screen.onActivity { it.delegate.localNightMode = AppCompatDelegate.MODE_NIGHT_YES }
            screen.await("night theme") {
                val mode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                mode == Configuration.UI_MODE_NIGHT_YES && findViewById<RecyclerView>(R.id.reports)?.getChildAt(0) != null
            }
            capture("night")
        }
    }

    private fun MainActivity.currentList(): RecyclerView? {
        val host = supportFragmentManager.findFragmentById(R.id.navHost)
        val root = host?.childFragmentManager?.primaryNavigationFragment?.view ?: return null
        return root.findViewWithTag("favorite_list")
    }

    private fun ActivityScenario<MainActivity>.awaitButton(label: Int) {
        await("favorite action " + context.getString(label)) {
            val button = findViewById<TextView>(R.id.save)
            button?.isShown == true && button.isEnabled && button.text == getString(label)
        }
    }

    private fun ActivityScenario<MainActivity>.await(description: String, ready: MainActivity.() -> Boolean) {
        val deadline = SystemClock.elapsedRealtime() + 15_000
        do {
            instrumentation.waitForIdleSync()
            var done = false
            onActivity { done = ready(it) }
            if (done) return
            SystemClock.sleep(100)
        } while (SystemClock.elapsedRealtime() < deadline)
        error("Timeout waiting for $description")
    }

    private fun capture(name: String) {
        instrumentation.waitForIdleSync()
        SystemClock.sleep(450)
        val bitmap = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        File(context.cacheDir, "$name.png").outputStream().use {
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
        bitmap.recycle()
    }

    private fun verifyVault() {
        check(!context.getDatabasePath("jejak.db").exists())
        val vault = context.getDatabasePath("jejak-secure.db")
        val header = ByteArray(16)
        vault.inputStream().use { check(it.read(header) == header.size) }
        check(!header.decodeToString().startsWith("SQLite format"))
        check(File(context.noBackupFilesDir, "vault.key").length() == 60L)
    }

    private fun seedLegacyReports() {
        context.openOrCreateDatabase("jejak.db", Context.MODE_PRIVATE, null).use { db ->
            db.execSQL(
                "CREATE TABLE quakes (id TEXT PRIMARY KEY, region TEXT, felt TEXT, magnitude REAL, " +
                    "depth TEXT, latitude REAL, longitude REAL, occurredAt INTEGER, syncedAt INTEGER, recent INTEGER, saved INTEGER)"
            )
            val regions = listOf(
                "Laut 30 km timur Morowali",
                "Laut 201 km barat daya Seram Bagian Timur",
                "Darat 18 km selatan Bantul",
                "Laut 74 km barat daya Pangandaran",
                "Darat 12 km tenggara Garut"
            )
            regions.forEachIndexed { index, region ->
                db.execSQL(
                    "INSERT INTO quakes VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 1, ?)",
                    arrayOf<Any>(
                        "fixture-$index", region, "III Morowali", listOf(3.8, 5.9, 3.1, 4.2, 3.6)[index],
                        listOf("5 km", "15 km", "11 km", "32 km", "9 km")[index], -2.75, 122.17,
                        1797749143000L - index * 86400000L, 1797750500000L, if (index == 2) 1 else 0
                    )
                )
            }
        }
    }
}
