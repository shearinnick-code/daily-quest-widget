package com.shearinnick.dailyquest

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.CheckBox
import androidx.glance.appwidget.CheckboxDefaults
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.ToggleableStateKey
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.first

class QuestWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuestWidget()
}

class QuestWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val store = QuestStore(context)
        val initial = store.state.first()
        provideContent {
            val state by store.state.collectAsState(initial)
            QuestWidgetContent(state, LocalDateTime.now())
        }
    }
}

private val QUEST_ID = ActionParameters.Key<String>("quest_id")

/** Runs when a quest is checked or unchecked on the home screen. */
class ToggleQuest : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val questId = parameters[QUEST_ID] ?: return
        val done = parameters[ToggleableStateKey] ?: return
        QuestStore(context).setDone(questId, LocalDate.now(), done)
        QuestWidget().updateAll(context)
    }
}

@Composable
private fun QuestWidgetContent(state: QuestState, now: LocalDateTime) {
    val today = now.toLocalDate()
    val uiMode = LocalContext.current.resources.configuration.uiMode
    val night = uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    val paper = fixed(if (night) Color(0xFF35283A) else Color(0xFFF4E3B5))
    val ink = fixed(if (night) Color(0xFFF8E7C0) else Color(0xFF4A2C1A))
    val green = fixed(if (night) Color(0xFF8CCB6E) else Color(0xFF3F7D3A))
    val track = fixed(if (night) Color(0xFF5A4660) else Color(0xFFD9C08A))

    val size = LocalSize.current
    val steps = state.steps(today)
    val summit = state.summitSteps
    val artWidth = (size.width.value * 0.42f).coerceIn(100f, 180f)
    val art = MountainArt.render(artWidth, size.height.value, steps, summit, SkyPhase.at(now.toLocalTime()))
    val heading = TextStyle(color = ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)

    Row(
        modifier = GlanceModifier.fillMaxSize().background(paper).cornerRadius(24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            provider = ImageProvider(art),
            contentDescription = "Climber at step $steps of $summit",
            modifier = GlanceModifier.width(artWidth.dp).fillMaxHeight(),
            contentScale = ContentScale.Crop,
        )
        Column(
            modifier = GlanceModifier.defaultWeight().fillMaxHeight()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                Text(
                    text = if (state.atSummit(today)) "Summit reached!" else "Step $steps of $summit",
                    modifier = GlanceModifier.defaultWeight(),
                    style = heading,
                    maxLines = 1,
                )
                Text(text = "Lv ${state.level}", style = heading, maxLines = 1)
            }
            // The experience bar fills as the week's climb goes on. A full bar is a new level.
            LinearProgressIndicator(
                progress = steps.toFloat() / summit,
                modifier = GlanceModifier.fillMaxWidth().height(6.dp),
                color = green,
                backgroundColor = track,
            )
            state.plan.questsFor(today).forEach { quest ->
                val done = state.log.isDone(quest, today)
                CheckBox(
                    checked = done,
                    onCheckedChange = actionRunCallback<ToggleQuest>(
                        actionParametersOf(QUEST_ID to quest.id),
                    ),
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                    text = quest.title,
                    style = TextStyle(
                        color = ink,
                        fontSize = 15.sp,
                        textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    colors = CheckboxDefaults.colors(checkedColor = green, uncheckedColor = ink),
                    maxLines = 2,
                )
            }
        }
    }
}

private fun fixed(color: Color) = ColorProvider(day = color, night = color)
