package com.studydesk.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.studydesk.android.R
import com.studydesk.android.ui.theme.SmallGap
import com.studydesk.android.ui.theme.StudyPillShape
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun StudyCalendar(
    month: YearMonth,
    selected: LocalDate?,
    today: LocalDate,
    daysWithTasks: Set<LocalDate>,
    onMonth: (YearMonth) -> Unit,
    onDay: (LocalDate) -> Unit,
) {
    val first = month.atDay(1)
    val offset = first.dayOfWeek.value % 7
    val colors = MaterialTheme.colorScheme
    StudyCard {
        Column(Modifier.padding(SmallGap)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                StudyCircleButton(R.drawable.arrow_back, stringResource(R.string.previous_month),
                    { onMonth(month.minusMonths(1)) })
                Text(month.format(DateTimeFormatter.ofPattern("LLLL yyyy")), Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                StudyCircleButton(R.drawable.chevron_right, stringResource(R.string.next_month),
                    { onMonth(month.plusMonths(1)) })
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp)) {
                for (index in 0..6) {
                    val day = DayOfWeek.of(if (index == 0) 7 else index)
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        StudyMuted(day.getDisplayName(TextStyle.SHORT, Locale.getDefault()))
                    }
                }
            }
            Column(Modifier.selectableGroup()) {
                val rows = (offset + month.lengthOfMonth() + 6) / 7
                repeat(rows) { row ->
                    Row(Modifier.fillMaxWidth()) {
                        repeat(7) { col ->
                            val number = row * 7 + col - offset + 1
                            if (number !in 1..month.lengthOfMonth()) {
                                Spacer(Modifier.weight(1f))
                            } else {
                                val date = month.atDay(number)
                                val active = date == selected
                                val hasTasks = date in daysWithTasks
                                val label = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)) +
                                    if (hasTasks) stringResource(R.string.calendar_has_tasks) else ""
                                Column(
                                    Modifier.weight(1f).heightIn(min = 46.dp).clip(StudyPillShape)
                                        .selectable(active, role = Role.Button) { onDay(date) }
                                        .semantics { contentDescription = label },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                                ) {
                                    val circle = if (date == today) Modifier.border(1.dp, colors.onPrimaryContainer, StudyPillShape)
                                        else Modifier
                                    Box(
                                        circle.size(34.dp).background(if (active) colors.primary else Color.Transparent, StudyPillShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(number.toString(), Modifier.clearAndSetSemantics { },
                                            color = if (active) colors.onPrimary else colors.onSurface,
                                            style = MaterialTheme.typography.labelLarge)
                                    }
                                    Spacer(Modifier.size(4.dp).background(
                                        if (hasTasks) colors.onPrimaryContainer else Color.Transparent, StudyPillShape,
                                    ))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
