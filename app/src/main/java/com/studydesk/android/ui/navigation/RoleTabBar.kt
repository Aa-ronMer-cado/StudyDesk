package com.studydesk.android.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studydesk.android.R
import com.studydesk.android.ui.components.StudyCircleButton
import com.studydesk.android.ui.theme.ScreenGutter
import com.studydesk.android.ui.theme.SmallGap
import com.studydesk.android.ui.theme.StudyMotionMillis
import com.studydesk.android.ui.theme.StudyPillShape

internal interface RoleTab {
    @get:StringRes val title: Int
    @get:DrawableRes val icon: Int
}

@Composable
internal fun <Tab : RoleTab> RoleTabBar(tabs: List<Tab>, active: Tab, onTab: (Tab) -> Unit, onAddTask: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(
            Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(horizontal = ScreenGutter, vertical = SmallGap),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SmallGap),
        ) {
            Surface(
                Modifier.weight(1f),
                shape = StudyPillShape,
                color = colors.surface.copy(alpha = .94f),
                border = BorderStroke(Dp.Hairline, colors.outlineVariant),
            ) {
                Row(Modifier.fillMaxWidth().selectableGroup().padding(4.dp)) {
                    tabs.forEach { tab ->
                        val selected = tab == active
                        val foreground by animateColorAsState(
                            if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                            tween(StudyMotionMillis, easing = LinearOutSlowInEasing), label = "tab tint",
                        )
                        Column(
                            Modifier.weight(1f).heightIn(min = 50.dp).clip(StudyPillShape)
                                .background(if (selected) colors.primaryContainer else Color.Transparent)
                                .selectable(selected, role = Role.Tab, onClick = { onTab(tab) })
                                .padding(vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(painterResource(tab.icon), null, Modifier.size(20.dp), tint = foreground)
                            Text(
                                stringResource(tab.title), color = foreground,
                                style = MaterialTheme.typography.labelMedium, fontSize = 10.sp, lineHeight = 14.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            StudyCircleButton(R.drawable.study_add_icon, stringResource(R.string.add_task), onAddTask,
                filled = true, size = 52.dp)
        }
    }
}
