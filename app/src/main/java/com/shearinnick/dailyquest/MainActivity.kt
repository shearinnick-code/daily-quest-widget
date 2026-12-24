package com.shearinnick.dailyquest

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.inputmethod.EditorInfo
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.glance.appwidget.updateAll
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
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
    private val skillMenus = mutableMapOf<String, Spinner>()
    private lateinit var nameField: EditText
    private lateinit var skills: TextView
    private lateinit var art: ImageView
    private lateinit var level: TextView
    private lateinit var experience: ProgressBar
    private lateinit var progress: TextView
    private lateinit var summit: TextView
    private lateinit var lower: Button
    private lateinit var higher: Button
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
                    if (!fieldsReady) {
                        nameField.setText(state.name)
                        showGoals()
                    }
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
        level = text(size = 22f, bold = true)
        experience = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal)
        progress = text(size = 16f, bold = true)
        summit = text(size = 22f, bold = true).apply { gravity = Gravity.CENTER }
        lower = button(R.string.minus) { moveSummit(-1) }
        lower.contentDescription = getString(R.string.lower_summit)
        higher = button(R.string.plus) { moveSummit(1) }
        higher.contentDescription = getString(R.string.raise_summit)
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
        column.addView(level)
        column.addView(experience)
        column.addView(progress)
        column.addView(text(R.string.intro, 16f))
        nameField = EditText(this).apply {
            id = View.generateViewId()
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
            filters = arrayOf(InputFilter.LengthFilter(MAX_NAME_LENGTH))
            imeOptions = EditorInfo.IME_ACTION_DONE
            isSaveEnabled = false
            minimumHeight = dp(48)
            setHint(R.string.default_name)
            setOnEditorActionListener { _, action, _ ->
                if (action == EditorInfo.IME_ACTION_DONE) saveName()
                false // Let Android close the keyboard as usual.
            }
        }
        column.addView(text(R.string.name_heading, 22f, bold = true, topSpace = 24).apply { labelFor = nameField.id })
        column.addView(text(R.string.name_hint, 14f))
        column.addView(nameField)
        column.addView(button(R.string.save_name) { saveName() })
        skills = text(size = 16f)
        column.addView(text(R.string.skills_heading, 22f, bold = true, topSpace = 24))
        column.addView(text(R.string.skills_hint, 14f))
        column.addView(skills)
        column.addView(text(R.string.summit_heading, 22f, bold = true, topSpace = 24))
        column.addView(text(R.string.summit_hint, 14f))
        column.addView(
            LinearLayout(this).apply {
                gravity = Gravity.CENTER_VERTICAL
                addView(lower)
                addView(summit, LinearLayout.LayoutParams(dp(72), LinearLayout.LayoutParams.WRAP_CONTENT))
                addView(higher)
            },
        )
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
            val menu = Spinner(this).apply {
                id = View.generateViewId()
                isSaveEnabled = false
                minimumHeight = dp(48)
            }
            skillMenus[questId] = menu
            column.addView(text(R.string.trains, 14f).apply { labelFor = menu.id })
            column.addView(menu)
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
        val today = LocalDate.now()
        val steps = saved.steps(today)
        val goal = saved.summitSteps
        art.setImageBitmap(MountainArt.render(240f, 200f, steps, goal, SkyPhase.at(LocalTime.now())))
        art.contentDescription = getString(R.string.climber_at, steps, goal)
        level.text = getString(R.string.level, saved.level)
        experience.max = goal
        experience.progress = steps
        progress.text = if (saved.atSummit(today)) {
            getString(R.string.summit_reached)
        } else {
            getString(R.string.progress, steps, goal)
        }
        skills.text = saved.skills(today).toList().joinToString("\n") { (skill, score) ->
            val row = getString(R.string.skill_row, skill.label, score.value, score.quests, QUESTS_PER_POINT)
            if (score.ready > 0) row + getString(R.string.skill_ready, score.ready) else row
        }
        summit.text = goal.toString()
        lower.isEnabled = goal > SUMMIT_RANGE.first
        higher.isEnabled = goal < SUMMIT_RANGE.last
    }

    private fun moveSummit(by: Int) {
        screen?.launch {
            store.moveSummit(by, LocalDate.now())
            QuestWidget().updateAll(this@MainActivity)
        }
    }

    private fun saveName() {
        val typed = nameField.text.toString()
        screen?.launch {
            store.setName(typed)
            QuestWidget().updateAll(this@MainActivity)
            Toast.makeText(this@MainActivity, R.string.name_saved, Toast.LENGTH_SHORT).show()
        }
    }

    private fun showGoals() {
        fieldsReady = true
        val day = shownDay
        hint.setText(if (day == null) R.string.every_day_hint else R.string.weekday_hint)
        DEFAULT_QUESTS.forEach { quest ->
            val field = fields.getValue(quest.id)
            val typed = if (day == null) saved.plan.everyDay else saved.plan.byDay[day].orEmpty()
            val usual = saved.plan.usual(quest)
            field.setText(typed[quest.id]?.title.orEmpty())
            field.hint = if (day == null) quest.title else usual.title
            val menu = skillMenus.getValue(quest.id)
            menu.adapter = ArrayAdapter(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                skillChoices(day).map { skill ->
                    if (skill == null) {
                        getString(R.string.same_skill, usual.skill.label)
                    } else {
                        getString(R.string.skill_choice, skill.label, skill.hint)
                    }
                },
            )
            val chosen = if (day == null) usual.skill else typed[quest.id]?.skill
            menu.setSelection(skillChoices(day).indexOf(chosen))
        }
    }

    /** A weekday can also keep the every-day skill, shown as null. */
    private fun skillChoices(day: DayOfWeek?): List<Skill?> =
        if (day == null) Skill.entries else listOf(null) + Skill.entries

    private fun saveGoals(): Job? {
        val day = shownDay
        val goals = fields.mapValues { (questId, field) ->
            Goal(field.text.toString(), skillChoices(day)[skillMenus.getValue(questId).selectedItemPosition])
        }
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
