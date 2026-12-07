package com.tallyo.android.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tallyo.android.ui.theme.DashboardSand
import com.tallyo.android.ui.theme.DashboardText
import com.tallyo.android.ui.theme.Maroon

internal interface RoleTab {
    @get:StringRes val title: Int
    @get:DrawableRes val icon: Int
}

private val TabBarHeight = 83.dp
private val TabWidth = 60.dp
private const val MaxRoleTabs = 5

@Composable
internal fun <Tab : RoleTab> RoleTabBar(tabs: List<Tab>, active: Tab, onTab: (Tab) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().background(Maroon).padding(horizontal = 10.dp)) {
        val tabWidth = minOf(TabWidth, maxWidth / MaxRoleTabs)
        Row(
            Modifier.fillMaxWidth().height(TabBarHeight).selectableGroup(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            tabs.forEach { tab ->
                val selected = tab == active
                val foreground = if (selected) Maroon else DashboardSand
                Column(
                    Modifier.width(tabWidth).fillMaxHeight()
                        .background(if (selected) DashboardSand else Color.Transparent)
                        .selectable(selected, role = Role.Tab, onClick = { onTab(tab) })
                        .padding(vertical = 12.dp),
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
