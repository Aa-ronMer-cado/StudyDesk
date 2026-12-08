package com.studydesk.android.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.studydesk.android.ui.theme.*

internal enum class PillStyle { Filled, Tonal, Ghost }

@Composable
internal fun StudyPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PillStyle = PillStyle.Filled,
    enabled: Boolean = true,
    @DrawableRes icon: Int? = null,
) {
    val colors = MaterialTheme.colorScheme
    val (fill, text) = when (style) {
        PillStyle.Filled -> colors.primary to colors.onPrimary
        PillStyle.Tonal -> colors.primaryContainer to colors.onPrimaryContainer
        PillStyle.Ghost -> Color.Transparent to colors.onPrimaryContainer
    }
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = TouchTarget),
        enabled = enabled,
        shape = StudyPillShape,
        colors = ButtonDefaults.buttonColors(containerColor = fill, contentColor = text),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        icon?.let {
            Icon(painterResource(it), null, Modifier.size(18.dp))
            Spacer(Modifier.width(SmallGap))
        }
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun StudyCircleButton(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    size: Dp = TouchTarget,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = animateFloatAsState(
        if (pressed) .93f else 1f,
        tween(StudyMotionMillis, easing = LinearOutSlowInEasing),
        label = "circle button press",
    )
    Box(
        modifier.size(size).graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .clip(StudyPillShape)
            .background(if (filled) colors.primary else colors.surfaceContainerHigh)
            .clickable(interactionSource = interaction, indication = LocalIndication.current,
                role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), label, Modifier.size(if (filled) 26.dp else 20.dp),
            tint = if (filled) colors.onPrimary else colors.onSurface)
    }
}

@Composable
internal fun StudyIcon(@DrawableRes icon: Int, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier.size(40.dp).background(colors.primaryContainer, StudyPillShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), null, Modifier.size(20.dp), tint = colors.onPrimaryContainer)
    }
}

@Composable
internal fun StudyCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier.fillMaxWidth(),
        shape = StudyCardShape,
        color = colors.surface,
        border = BorderStroke(Dp.Hairline, colors.outlineVariant),
    ) {
        Column(content = content)
    }
}

@Composable
internal fun StudyRow(
    title: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = TouchTarget),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            label?.let { StudyMuted(it) }
            Text(title, style = MaterialTheme.typography.titleMedium)
        }
        trailing?.invoke()
    }
}

@Composable
internal fun StudyStatus(label: String, tint: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Surface(shape = StudyPillShape, color = tint.copy(alpha = .13f), contentColor = tint) {
        Text(label, Modifier.padding(horizontal = 10.dp, vertical = 5.dp), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
internal fun StudyBanner(message: String, @DrawableRes icon: Int, action: String, onClick: () -> Unit) {
    StudyCard {
        val colors = MaterialTheme.colorScheme
        val illustrationShape = RoundedCornerShape(12.dp)
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.offset(4.dp, 1.dp).rotate(14f).size(36.dp, 44.dp)
                    .background(colors.surfaceContainerHigh, illustrationShape)
                    .border(Dp.Hairline, colors.outlineVariant, illustrationShape))
                Box(
                    Modifier.offset((-4).dp, (-2).dp).rotate(-10f).size(36.dp, 44.dp)
                        .background(colors.primaryContainer, illustrationShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(icon), null, Modifier.size(20.dp), tint = colors.onPrimaryContainer)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(message, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(SmallGap))
                StudyPill(action, onClick, style = PillStyle.Tonal)
            }
        }
    }
}

@Composable
internal fun StudyMuted(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
}

@Composable
internal fun StudySectionTitle(title: String, modifier: Modifier = Modifier) {
    Text(title, modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
}

@Composable
internal fun StudyPageHeading(
    title: String,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(
            Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(horizontal = ScreenGutter, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            leading?.invoke()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
                subtitle?.let { StudyMuted(it) }
            }
            trailing?.invoke()
        }
    }
}

@Composable
internal fun studyHeroGlow(): Brush = Brush.verticalGradient(
    0f to LocalStudyPalette.current.hero,
    1f to MaterialTheme.colorScheme.background,
)
