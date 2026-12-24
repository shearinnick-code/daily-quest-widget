package com.shearinnick.dailyquest

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.glance.appwidget.updateAll
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Hosts the real widget, taps a quest and checks that the climb moves. */
@RunWith(AndroidJUnit4::class)
class WidgetTapTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Test
    fun tapsMoveTheClimberAndNewGoalsAppear() {
        shell("appwidget grantbind --package ${context.packageName} --user 0")
        val activity: Activity = instrumentation.startActivitySync(
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        shot("0-app")
        val manager = AppWidgetManager.getInstance(context)
        val host = AppWidgetHost(activity, 1)
        lateinit var root: FrameLayout
        instrumentation.runOnMainSync {
            host.startListening()
            val id = host.allocateAppWidgetId()
            val size = Bundle().apply {
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 380)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 380)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 200)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 200)
            }
            val provider = ComponentName(context, QuestWidgetReceiver::class.java)
            assertTrue("bind widget", manager.bindAppWidgetIdIfAllowed(id, provider, size))
            val view = host.createView(activity, id, manager.getAppWidgetInfo(id))
            val density = activity.resources.displayMetrics.density
            root = FrameLayout(activity).apply {
                setPadding(0, (120 * density).toInt(), 0, 0)
                addView(view, FrameLayout.LayoutParams((380 * density).toInt(), (200 * density).toInt()))
            }
            activity.setContentView(root)
        }

        waitFor(root, "Step 0 of 15")
        shot("1-before")
        tap(root, "Walk 10 minutes")
        waitFor(root, "Step 1 of 15")
        assertEquals(1, views(root).count { it.contentDescription == "Done" })
        shot("2-after-tap")
        tap(root, "Walk 10 minutes")
        waitFor(root, "Step 0 of 15")
        shot("3-after-undo")

        // Lower the summit to three steps, then climb it to gain a level.
        waitFor(root, "Lv 1")
        runBlocking {
            QuestStore(context).moveSummit(-12, LocalDate.now())
            QuestWidget().updateAll(context)
        }
        waitFor(root, "Step 0 of 3")
        DEFAULT_QUESTS.forEachIndexed { index, quest ->
            tap(root, quest.title)
            waitFor(root, if (index < 2) "Step ${index + 1} of 3" else "Summit reached!")
        }
        waitFor(root, "Lv 2")
        shot("4-level-up")

        val today = LocalDate.now().dayOfWeek
        runBlocking {
            QuestStore(context).setGoals(null, mapOf("move" to Goal("Stretch"), "learn" to Goal("Sketch")))
            QuestStore(context).setGoals(today, mapOf("move" to Goal("Run 2 miles", Skill.DEXTERITY)))
            QuestWidget().updateAll(context)
        }
        waitFor(root, "Run 2 miles")
        waitFor(root, "Sketch")
        shot("5-new-goals")

        // Today's finished walk keeps the skill it had when it was checked off.
        tap(root, "character sheet")
        waitFor(root, "Climber")
        runBlocking {
            QuestStore(context).setName("  Robin  Hill ")
            QuestWidget().updateAll(context)
        }
        waitFor(root, "Robin Hill")
        waitFor(root, "STR 1")
        waitFor(root, "CHA 1")
        shot("6-character-sheet")
        val skills = runBlocking { QuestStore(context).state.first() }.skills(LocalDate.now())
        assertEquals(1, skills.getValue(Skill.STRENGTH).quests)
        assertEquals(0, skills.getValue(Skill.DEXTERITY).quests)
        tap(root, "mountain")
        waitFor(root, "Run 2 miles")
    }

    @Test
    fun everySkyAndSummitDrawsItsOwnPicture() {
        for (summit in SUMMIT_RANGE) {
            for (step in 0..summit) {
                val pictures = SkyPhase.entries.map { MountainArt.render(160f, 200f, step, summit, it) }
                for (a in pictures.indices) {
                    for (b in 0 until a) assertFalse(pictures[a].sameAs(pictures[b]))
                }
            }
        }
    }

    /** Taps the picture or row whose text or description contains [label]. */
    private fun tap(root: View, label: String) = instrumentation.runOnMainSync {
        var view: View? = views(root).first {
            label in it.contentDescription?.toString().orEmpty() || (it as? TextView)?.text?.contains(label) == true
        }
        while (view != null && !view.hasOnClickListeners()) view = view.parent as? View
        assertTrue("tap $label", view?.performClick() == true)
    }

    private fun waitFor(root: View, text: String) {
        val end = SystemClock.uptimeMillis() + 30_000
        var seen = emptyList<String>()
        while (SystemClock.uptimeMillis() < end) {
            instrumentation.runOnMainSync {
                seen = views(root).filterIsInstance<TextView>().map { it.text.toString() }
            }
            if (text in seen) return
            SystemClock.sleep(250)
        }
        shot("failed")
        throw AssertionError("Expected \"$text\" but the widget shows $seen")
    }

    private fun views(view: View): List<View> =
        listOf(view) + if (view is ViewGroup) (0 until view.childCount).flatMap { views(view.getChildAt(it)) } else emptyList()

    private fun shot(name: String) {
        SystemClock.sleep(700)
        shell("screencap -p /sdcard/Download/widget-$name.png")
    }

    private fun shell(command: String): String =
        ParcelFileDescriptor.AutoCloseInputStream(
            instrumentation.uiAutomation.executeShellCommand(command),
        ).use { it.readBytes().decodeToString() }
}
