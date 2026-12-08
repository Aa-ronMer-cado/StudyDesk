package com.studydesk.android.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.studydesk.android.R
import com.studydesk.android.ui.theme.*
import kotlinx.coroutines.launch
import java.util.Locale

private val CardTop = 5.dp
private val CardHeight = 178.dp
private val FirstPreviewTop = 52.dp
private val PreviewSpacing = 28.dp
private val CardShadowInset = 12.dp
private const val PreviewScale = 0.873f
private const val PreviewAlpha = 0.72f
private val DeckTransition = tween<Float>(420, easing = CubicBezierEasing(0f, 0f, 0.58f, 1f))

@Composable
internal fun TodayClassDeck(
    classes: List<TodayClass>,
    compact: Boolean,
    modifier: Modifier = Modifier,
    onSubject: ((Long) -> Unit)? = null,
) {
    if (classes.isEmpty()) return

    val meetingKeys = classes.map { it.scheduled.key }
    key(meetingKeys) {
        var selected by rememberSaveable { mutableIntStateOf(0) }
        var progress by remember { mutableFloatStateOf(0f) }
        var settling by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()
        val density = LocalDensity.current
        val canAdvance = classes.size > 1
        val cardHeight = CardHeight + 112.dp * (density.fontScale - 1f).coerceAtLeast(0f)
        val previewCount = (classes.size - 1).coerceAtMost(3)
        val firstPreviewTop = if (compact) 24.dp else FirstPreviewTop
        val previewSpacing = if (compact) 9.dp else PreviewSpacing
        val frontBottom = CardTop + cardHeight
        val bottom = if (previewCount == 0) frontBottom else {
            maxOf(frontBottom, firstPreviewTop + previewSpacing * (previewCount - 1) + cardHeight * PreviewScale)
        }
        val travel = cardHeight + 17.dp
        val travelPx = with(density) { travel.toPx() }
        val thresholdPx = with(density) { 43.dp.toPx() }
        val flingPx = with(density) { 450.dp.toPx() }
        val nextLabel = stringResource(R.string.dashboard_next_class_action)
        val settle: (Boolean) -> Unit = { advance ->
            if (canAdvance && !settling && (advance || progress > 0f)) {
                settling = true
                scope.launch {
                    animate(progress, if (advance) 1f else 0f, animationSpec = DeckTransition) { value, _ ->
                        progress = value
                    }
                    if (advance) selected = (selected + 1) % classes.size
                    progress = 0f
                    settling = false
                }
            }
        }
        val drag = rememberDraggableState { delta ->
            if (canAdvance && !settling) {
                progress = (progress - delta / travelPx).coerceIn(0f, 1f)
            }
        }

        Box(
            modifier.fillMaxWidth().height(bottom + 8.dp).clipToBounds(),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (progress > 0f && canAdvance) {
                val tail = (selected + previewCount + 1) % classes.size
                DeckCard(
                    classes[tail], cardHeight,
                    Modifier.deckPosition(
                        firstPreviewTop + previewSpacing * (previewCount - 1),
                        PreviewScale, PreviewAlpha * progress, 2.1.dp,
                    ).clearAndSetSemantics {},
                )
            }
            for (depth in previewCount downTo 1) {
                val fromTop = firstPreviewTop + previewSpacing * (depth - 1)
                val toTop = if (depth == 1) CardTop else fromTop - previewSpacing
                val promotion = if (depth == 1) progress else 0f
                DeckCard(
                    classes[(selected + depth) % classes.size], cardHeight,
                    Modifier.deckPosition(
                        fromTop + (toTop - fromTop) * progress,
                        lerp(PreviewScale, 1f, promotion),
                        lerp(PreviewAlpha, 1f, promotion),
                        2.1.dp * (1f - promotion),
                    ).clearAndSetSemantics {},
                )
            }

            val front = classes[selected]
            DeckCard(
                front, cardHeight,
                Modifier.deckPosition(CardTop - travel * progress)
                    .draggable(
                        state = drag,
                        orientation = Orientation.Vertical,
                        onDragStopped = { velocity ->
                            settle(progress * travelPx >= thresholdPx || velocity < -flingPx)
                        },
                    )
                    .semantics(mergeDescendants = true) {
                        if (canAdvance) {
                            customActions = listOf(CustomAccessibilityAction(nextLabel) {
                                settle(true)
                                true
                            })
                        }
                    },
                onClick = onSubject?.let { open -> { open(front.scheduled.subject.id) } },
            )
        }
    }
}

private fun Modifier.deckPosition(
    top: Dp,
    scale: Float = 1f,
    opacity: Float = 1f,
    blur: Dp = 0.dp,
): Modifier = graphicsLayer {
        translationY = (top - CardShadowInset * scale).toPx()
        scaleX = scale
        scaleY = scale
        alpha = opacity
        transformOrigin = TransformOrigin(0.5f, 0f)
    }
    .blur(blur, BlurredEdgeTreatment.Unbounded)
    .padding(start = 6.dp, end = 12.dp, top = CardShadowInset, bottom = CardShadowInset)

@Composable
private fun DeckCard(
    item: TodayClass,
    height: Dp,
    modifier: Modifier,
    onClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val (subject, meeting) = item.scheduled
    val roomOrSection = if (meeting.room.isBlank()) subject.section
        else context.roomLabel(meeting.room, withRoomPrefix = true)
    val status = item.status
    val colors = MaterialTheme.colorScheme
    val label = when (status) {
        ClassStatus.Ongoing -> R.string.dashboard_current_class
        ClassStatus.Upcoming -> R.string.dashboard_next_class
        ClassStatus.Done -> R.string.dashboard_completed_class
    }
    val ring = when (status) {
        ClassStatus.Ongoing -> R.drawable.dashboard_ring
        ClassStatus.Upcoming -> R.drawable.dashboard_ring_upcoming
        ClassStatus.Done -> R.drawable.dashboard_ring_done
    }
    TallyCard(
        modifier.fillMaxWidth().height(height),
        fill = colors.surface,
        border = if (status == ClassStatus.Done) colors.outlineVariant else colors.primary,
        elevation = 4.dp,
        onClick = onClick,
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(22.dp).background(colors.primaryContainer)) {
            val rings = (maxWidth / 20.dp).toInt().coerceIn(10, 24)
            Row(
                Modifier.fillMaxSize().padding(start = 4.dp, end = 10.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(rings) {
                    Art(ring, Modifier.size(6.4.dp, 16.dp))
                }
            }
            HorizontalDivider(Modifier.align(Alignment.BottomCenter), color = colors.outlineVariant)
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 21.dp, end = 15.dp, top = 6.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.weight(1f).padding(top = 7.dp)) {
                Text(
                    stringResource(label).uppercase(Locale.getDefault()),
                    color = colors.primary, style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.sp, letterSpacing = 0.7.sp, fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(9.dp))
                Text(
                    dashboardCourseTitle(subject.code, subject.name),
                    color = colors.onSurface, style = MaterialTheme.typography.headlineSmall,
                    fontSize = 23.sp, lineHeight = 26.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    context.times(meeting.startsAt, meeting.endsAt),
                    color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, fontSize = 14.sp,
                )
                Text(
                    roomOrSection,
                    color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall,
                )
            }
            DeckIllustration(status)
        }
    }
}

@Composable
private fun DeckIllustration(status: ClassStatus) {
    val (label, foreground, border, fill) = when (status) {
        ClassStatus.Ongoing -> Chip(R.string.student_ongoing, DashboardOngoing, DashboardOngoingBorder, DashboardOngoingFill)
        ClassStatus.Upcoming -> Chip(R.string.student_upcoming, DashboardUpcoming, DashboardUpcomingBorder, DashboardUpcomingFill)
        ClassStatus.Done -> Chip(R.string.done, DashboardDone, DashboardDoneBorder, DashboardDoneFill)
    }
    Box(Modifier.width(116.dp).heightIn(min = 123.dp), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.size(116.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape))
        val ongoing = status == ClassStatus.Ongoing
        Art(
            if (ongoing) R.drawable.dashboard_book_open else R.drawable.dashboard_book_closed,
            Modifier.padding(top = 26.dp).size(55.dp),
        )
        Surface(
            modifier = Modifier.padding(top = 91.dp).widthIn(min = 94.dp),
            shape = RoundedCornerShape(22.dp),
            color = fill,
            border = BorderStroke(if (ongoing) 2.dp else 1.dp, border),
        ) {
            Box(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                Text(
                    stringResource(label), color = foreground, style = DashboardText,
                    fontSize = 13.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

private data class Chip(
    val label: Int,
    val text: Color,
    val border: Color,
    val fill: Color,
)
