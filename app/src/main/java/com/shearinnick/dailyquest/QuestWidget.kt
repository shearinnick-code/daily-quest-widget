package com.shearinnick.dailyquest

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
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
            QuestWidgetContent(state, LocalDateTime.now(), sheetOpen = currentState(SHEET_OPEN) ?: false)
        }
    }
}

/** Whether this widget shows the character sheet instead of the mountain. */
private val SHEET_OPEN = booleanPreferencesKey("sheet_open")
private val QUEST_ID = ActionParameters.Key<String>("quest_id")
private val DONE = ActionParameters.Key<Boolean>("done")

/** Runs when a quest is checked or unchecked on the home screen. */
class ToggleQuest : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val questId = parameters[QUEST_ID] ?: return
        val done = parameters[DONE] ?: return
        QuestStore(context).setDone(questId, LocalDate.now(), done)
        QuestWidget().updateAll(context)
    }
}

/** Runs when the picture is tapped. */
class FlipWidget : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        updateAppWidgetState(context, glanceId) { it[SHEET_OPEN] = !(it[SHEET_OPEN] ?: false) }
        QuestWidget().update(context, glanceId)
    }
}

private class Look(night: Boolean) {
    val paperColor = if (night) Color(0xFF35283A) else Color(0xFFF4E3B5)
    val paper = fixed(paperColor)
    val inkColor = if (night) Color(0xFFF8E7C0) else Color(0xFF4A2C1A)
    val ink = fixed(inkColor)
    val greenColor = if (night) Color(0xFF8CCB6E) else Color(0xFF3F7D3A)
    val green = fixed(greenColor)
    val track = fixed(if (night) Color(0xFF5A4660) else Color(0xFFD9C08A))
    val heading = TextStyle(color = ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun QuestWidgetContent(state: QuestState, now: LocalDateTime, sheetOpen: Boolean) {
    val today = now.toLocalDate()
    val uiMode = LocalContext.current.resources.configuration.uiMode
    val look = Look(night = uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES)

    val size = LocalSize.current
    val steps = state.steps(today)
    val summit = state.summitSteps
    val artWidth = (size.width.value * 0.42f).coerceIn(100f, 180f)
    val phase = SkyPhase.at(now.toLocalTime())
    val art = if (sheetOpen) {
        MountainArt.portrait(artWidth, size.height.value, phase)
    } else {
        MountainArt.render(artWidth, size.height.value, steps, summit, phase)
    }

    Row(
        modifier = GlanceModifier.fillMaxSize().background(look.paper).cornerRadius(24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            provider = ImageProvider(art),
            contentDescription = if (sheetOpen) {
                "Your climber, level ${state.level}. Tap to show the mountain"
            } else {
                "Climber at step $steps of $summit. Tap to show the character sheet"
            },
            modifier = GlanceModifier.width(artWidth.dp).fillMaxHeight()
                .clickable(actionRunCallback<FlipWidget>()),
            contentScale = ContentScale.Crop,
        )
        Column(
            modifier = GlanceModifier.defaultWeight().fillMaxHeight()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                Text(
                    text = when {
                        sheetOpen -> state.name.ifEmpty { LocalContext.current.getString(R.string.default_name) }
                        state.atSummit(today) -> "Summit reached!"
                        else -> "Step $steps of $summit"
                    },
                    modifier = GlanceModifier.defaultWeight(),
                    style = look.heading,
                    maxLines = 1,
                )
                Text(text = "Lv ${state.level}", style = look.heading, maxLines = 1)
            }
            // The experience bar fills as the week's climb goes on. A full bar is a new level.
            LinearProgressIndicator(
                progress = steps.toFloat() / summit,
                modifier = GlanceModifier.fillMaxWidth().height(6.dp),
                color = look.green,
                backgroundColor = look.track,
            )
            if (sheetOpen) {
                val cellWidth = (size.width - artWidth.dp - 20.dp) / 2
                state.skills(today).toList().chunked(2).forEach { pair ->
                    Row(
                        modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        pair.forEach { (skill, score) ->
                            SkillCell(skill, score, look, cellWidth, GlanceModifier.defaultWeight())
                        }
                    }
                }
            } else {
                state.plan.questsFor(today).forEach { quest ->
                    QuestRow(quest, state.log.isDone(quest, today), look, GlanceModifier.defaultWeight())
                }
            }
        }
    }
}

/**
 * A quest with its checkbox. The box is a picture instead of Android's own checkbox, which can
 * get stuck halfway through its fill animation when the widget redraws.
 */
@Composable
private fun QuestRow(quest: Quest, done: Boolean, look: Look, modifier: GlanceModifier) {
    Row(
        modifier = modifier.fillMaxWidth().clickable(
            actionRunCallback<ToggleQuest>(actionParametersOf(QUEST_ID to quest.id, DONE to !done)),
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val box = if (done) {
            SkillArt.checkedBox(look.greenColor.toArgb(), look.paperColor.toArgb())
        } else {
            SkillArt.emptyBox(look.inkColor.toArgb())
        }
        Image(
            provider = ImageProvider(box),
            contentDescription = if (done) "Done" else "Not done",
            modifier = GlanceModifier.size(24.dp),
        )
        Spacer(GlanceModifier.width(10.dp))
        Text(
            text = quest.title,
            modifier = GlanceModifier.defaultWeight(),
            style = TextStyle(color = look.ink, fontSize = 15.sp),
            maxLines = 2,
        )
    }
}

/** One skill: its icon, value, points on the way and a block for each quest toward the next one. */
@Composable
private fun SkillCell(skill: Skill, score: SkillScore, look: Look, width: Dp, modifier: GlanceModifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        // Leave the icon out when the widget is too narrow for it.
        if (width >= 84.dp) {
            Image(
                provider = ImageProvider(SkillArt.icon(skill)),
                contentDescription = null,
                modifier = GlanceModifier.size(18.dp),
            )
            Spacer(GlanceModifier.width(6.dp))
        }
        Column {
            val ready = if (score.ready > 0) "+${score.ready}" else ""
            Text(text = "${skill.short} ${score.value}$ready", style = look.heading, maxLines = 1)
            Image(
                provider = ImageProvider(SkillArt.blocks(score.quests, look.inkColor.toArgb())),
                contentDescription = "${skill.label}: ${score.quests} quests toward the next point",
                modifier = GlanceModifier.width(54.dp).height(8.dp),
            )
        }
    }
}

private fun fixed(color: Color) = ColorProvider(day = color, night = color)
