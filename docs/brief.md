# Product brief

## Goal

A polished Android widget, built as a portfolio piece, that nudges its user to act
on their day and habits. The repository should show the design reasoning as well as the code.

## Interview decisions

| Topic | Decision |
| --- | --- |
| Platform | Android |
| Purpose | Portfolio piece |
| Focus | Day planning, health and habits |
| Job at a glance | Nudge me to act |
| Concept | Daily Quest |
| First habits | Movement; focus and learning; food, water or meds |
| Missed days | Forgiven |
| Visual style | Pixel art inspired by the warm, cozy feel of Stardew Valley, using only original art |
| Story | A climber going up a mountain |
| Climber | A small sprite of Nick: orange hat, blonde hair and beard, olive skin, olive green jacket, black pants, tan boots |
| Map | Starts again every Monday |
| Summit | 15 of the week's 21 quests by default, so a few misses still allow a summit. Adjustable from 3 to 21, and the path redraws to match |
| Levels | Each week that reaches the summit adds one level. The experience bar is the current week's climb. Past levels are never lost |
| Skills | The six abilities from classic tabletop RPGs: Strength, Dexterity, Constitution, Intelligence, Wisdom and Charisma. Each goal trains one chosen skill. On a level-up, every five quests in a skill become a point, and extras carry over |
| Character sheet | Tap the mountain to flip to it, and tap the portrait to flip back. The name at the top is typed in the app and starts as "Climber" |
| Sky | Sunrise from 6:00, day from 9:00, sunset from 17:00, night from 20:00. Fixed hours avoid asking for a location |
| First layout | A, side by side |
| Test phone | Pixel 9a |
| Working style | Nick leads product and design; Claude writes and explains the code |

## First version

1. Three quests a day, one from each habit area.
2. One tap on the widget completes a quest. A second tap undoes it.
3. Each completed quest moves a character one step along a map.
4. The map shows weekly progress. A missed day adds nothing and removes nothing.
5. A companion app shows progress and lets the user set goals for every day or for one weekday.

### Example quests

- Movement: walk for 10 minutes
- Focus and learning: read 5 pages
- Food, water or meds: drink a glass of water

## Left out of the first version

Accounts, cloud sync, calendar access, notifications, social features and a Play Store release.

## Design rules

- The next action is readable without opening the app.
- Quest text is real text, not part of an image.
- Completion is shown by shape as well as color.
- The widget works in light and dark themes and when resized.
- Medication quests are simple check-offs. The widget is not a medical reminder
  and must not be relied on for doses.

## Milestones

1. **Design:** sketch the small, medium and empty states.
2. **Working widget:** three fixed quests that can be checked off and stay checked.
3. **Quest loop:** map progress, daily reset and weekly totals.
4. **Editing:** change quests in the companion app.
5. **Polish:** art, themes, widget picker preview and accessibility.
6. **Case study:** screenshots, a short demo and lessons from two weeks of use.

## Open decisions

See the [interactive sketch](sketches/widget-sketch.html). Download it and open it in a browser.

- What happens to quests completed after the summit
- Whether the number of quests a day should be adjustable
