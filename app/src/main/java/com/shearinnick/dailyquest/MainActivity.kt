package com.shearinnick.dailyquest

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.res.Configuration
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.view.View
import android.view.WindowInsets
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.glance.appwidget.updateAll
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Shows this week's climb and lets the user change their goals. */
class MainActivity : Activity() {
    /** The choices in the day menu. Null means every day. */
    private val days: List<DayOfWeek?> = listOf(null) + DayOfWeek.entries

    private val store by lazy { QuestStore(this) }
    private val fields = mutableMapOf<String, EditText>()
    private lateinit var art: ImageView
    private lateinit var progress: TextView
    private lateinit var hint: TextView
    private lateinit var dayMenu: Spinner
    private var screen: CoroutineScope? = null
    private var saved = QuestState()
    private var shownDay: DayOfWeek? = null
    private var fieldsReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildScreen())
    }

    override fun onStart() {
        super.onStart()
        screen = MainScope().also { scope ->
            // Opening the app also refreshes the widget, in case it is out of date.
            scope.launch { QuestWidget().updateAll(this@MainActivity) }
            scope.launch {
                store.state.collect { state ->
                    saved = state
                    showProgress()
                    if (!fieldsReady) showGoals()
                }
            }
        }
    }

    override fun onStop() {
        screen?.cancel()
        screen = null
        super.onStop()
    }

    private fun buildScreen(): View {
        val space = dp(24)
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(space, space, space, space)
        }
        art = ImageView(this).apply { scaleType = ImageView.ScaleType.FIT_CENTER }
        progress = text(size = 22f, bold = true)
        hint = text(size = 14f)
        dayMenu = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                days.map { it?.getDisplayName(TextStyle.FULL, Locale.getDefault()) ?: getString(R.string.every_day) },
            )
            contentDescription = getString(R.string.choose_day)
            minimumHeight = dp(48)
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    if (days[position] == shownDay) return
                    shownDay = days[position]
                    if (fieldsReady) showGoals()
                }

                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            }
        }

        column.addView(art, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(200)))
        column.addView(progress)
        column.addView(text(R.string.intro, 16f))
        column.addView(text(R.string.goals_heading, 22f, bold = true, topSpace = 24))
        column.addView(dayMenu)
        column.addView(hint)
        mapOf(
            "move" to R.string.area_move,
            "learn" to R.string.area_learn,
            "fuel" to R.string.area_fuel,
        ).forEach { (questId, label) ->
            val field = EditText(this).apply {
                id = View.generateViewId()
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                filters = arrayOf(InputFilter.LengthFilter(40))
                isSaveEnabled = false
                minimumHeight = dp(48)
            }
            fields[questId] = field
            column.addView(text(label, 16f, topSpace = 12).apply { labelFor = field.id })
            column.addView(field)
        }
        column.addView(button(R.string.save_goals) { saveGoals() })
        column.addView(button(R.string.add_widget) { addWidget() })

        return ScrollView(this).apply {
            addView(column)
            // Keep content clear of the status bar, navigation bar and keyboard.
            setOnApplyWindowInsetsListener { view, insets ->
                if (Build.VERSION.SDK_INT >= 30) {
                    val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime())
                    view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
                }
                insets
            }
        }
    }

    private fun showProgress() {
        val steps = saved.log.stepsThisWeek(LocalDate.now())
        val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        art.setImageBitmap(MountainArt.render(240f, 200f, steps, night))
        art.contentDescription = getString(R.string.climber_at, steps, SUMMIT_STEPS)
        progress.text = if (steps >= SUMMIT_STEPS) {
            getString(R.string.summit_reached)
        } else {
            getString(R.string.progress, steps, SUMMIT_STEPS)
        }
    }

    private fun showGoals() {
        fieldsReady = true
        val day = shownDay
        hint.setText(if (day == null) R.string.every_day_hint else R.string.weekday_hint)
        DEFAULT_QUESTS.forEach { quest ->
            val field = fields.getValue(quest.id)
            val typed = if (day == null) saved.plan.everyDay else saved.plan.byDay[day].orEmpty()
            field.setText(typed[quest.id].orEmpty())
            field.hint = if (day == null) quest.title else saved.plan.everyDayTitle(quest)
        }
    }

    private fun saveGoals(): Job? {
        val day = shownDay
        val goals = fields.mapValues { it.value.text.toString() }
        return screen?.launch {
            store.setGoals(day, goals)
            QuestWidget().updateAll(this@MainActivity)
            Toast.makeText(this@MainActivity, R.string.goals_saved, Toast.LENGTH_SHORT).show()
        }
    }

    private fun addWidget() {
        val manager = getSystemService(AppWidgetManager::class.java)
        val widget = ComponentName(this, QuestWidgetReceiver::class.java)
        val asked = manager.isRequestPinAppWidgetSupported &&
            manager.requestPinAppWidget(widget, null, null)
        if (!asked) Toast.makeText(this, R.string.add_widget_manually, Toast.LENGTH_LONG).show()
    }

    private fun text(label: Int? = null, size: Float, bold: Boolean = false, topSpace: Int = 4) =
        TextView(this).apply {
            label?.let { setText(it) }
            textSize = size
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(topSpace), 0, dp(4))
        }

    private fun button(label: Int, onClick: () -> Unit) = Button(this).apply {
        setText(label)
        setOnClickListener { onClick() }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
