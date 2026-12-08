package com.studydesk.android.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studydesk.android.ui.theme.DashboardSand
import com.studydesk.android.ui.theme.DashboardText
import com.studydesk.android.ui.theme.Maroon

internal interface RoleTab {
    @get:StringRes val title: Int
    @get:DrawableRes val icon: Int
}

@Composable
internal fun <Tab : RoleTab> RoleTabBar(tabs: List<Tab>, active: Tab, onTab: (Tab) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(26.dp)
    Surface(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        shape = shape, color = colors.surface, shadowElevation = 2.dp) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 58.dp).selectableGroup().padding(4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            tabs.forEach { tab ->
                val selected = tab == active
                val foreground = if (selected) colors.primary else colors.onSurfaceVariant
                Column(
                    Modifier.weight(1f).heightIn(min = 50.dp).clip(shape)
                        .background(if (selected) colors.primaryContainer else Color.Transparent)
                        .selectable(selected, role = Role.Tab, onClick = { onTab(tab) })
                        .padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(painterResource(tab.icon), contentDescription = null, Modifier.size(24.dp), tint = foreground)
                    Text(
                        stringResource(tab.title), color = foreground,
                        style = DashboardText, fontSize = 11.sp, lineHeight = 14.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
