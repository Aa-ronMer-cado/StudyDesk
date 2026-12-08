package com.studydesk.android.ui.components

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.studydesk.android.R
import com.studydesk.android.ui.theme.*

@Composable
internal fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    wordmarkStyle: TextStyle = Wordmark,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
) {
    val typography = MaterialTheme.typography
    val minHeight = with(LocalDensity.current) {
        val textHeight = if (leading == null) {
            typography.titleLarge.lineHeight.toDp() + typography.bodySmall.lineHeight.toDp()
        } else {
            wordmarkStyle.lineHeight.toDp()
        }
        maxOf(HeaderHeight, textHeight + contentPadding.calculateTopPadding() + contentPadding.calculateBottomPadding())
    }
    Surface(color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = minHeight).padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(painterResource(R.drawable.arrow_back), stringResource(R.string.back), Modifier.size(20.dp))
                }
            }
            if (leading != null) {
                leading()
                Spacer(Modifier.width(MediumGap))
            }
            if (leading == null) {
                Column(Modifier.weight(1f)) {
                    Text(
                        title, Modifier.semantics { heading() }, style = typography.titleLarge,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitle != null) {
                        Text(subtitle, style = typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else {
                Text(
                    title, Modifier.weight(1f).semantics { heading() }, style = wordmarkStyle,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            trailing?.invoke()
        }
    }
}

@Composable
internal fun Art(
    @DrawableRes id: Int,
    modifier: Modifier = Modifier,
    description: String? = null,
    scale: ContentScale = ContentScale.Fit,
) {
    Image(painterResource(id), description, modifier, contentScale = scale)
}

@Composable
internal fun ProfileAvatar(
    image: Bitmap?,
    resolved: Boolean,
    size: Dp,
    description: String,
    @DrawableRes fallback: Int? = null,
) {
    if (!resolved) {
        Spacer(Modifier.size(size))
        return
    }
    val modifier = Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
    if (image != null) {
        Image(
            remember(image) { image.asImageBitmap() },
            description,
            modifier,
            contentScale = ContentScale.Crop,
        )
    } else if (fallback != null) {
        Art(fallback, modifier, scale = ContentScale.Crop)
    } else {
        Box(modifier, contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.student_outline), stringResource(R.string.no_profile_picture),
                Modifier.size(size * .46f), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun TallyCard(
    modifier: Modifier = Modifier,
    fill: Color = MaterialTheme.colorScheme.surface,
    border: Color = MaterialTheme.colorScheme.outlineVariant,
    onClick: (() -> Unit)? = null,
    elevation: Dp = 1.dp,
    shape: Shape = CardDefaults.shape,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = CardDefaults.cardColors(containerColor = fill, contentColor = MaterialTheme.colorScheme.onSurface)
    val cardElevation = CardDefaults.cardElevation(defaultElevation = elevation)
    val stroke = BorderStroke(1.dp, border)
    if (onClick == null) {
        Card(modifier, shape = shape, colors = colors, elevation = cardElevation, border = stroke, content = content)
    } else {
        Card(onClick, modifier, shape = shape, colors = colors, elevation = cardElevation, border = stroke, content = content)
    }
}

@Composable
internal fun Caption(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text, modifier, color = color, style = MaterialTheme.typography.bodySmall)
}

@Composable
internal fun StatusPill(text: String, color: Color, fill: Color = Cream, borderColor: Color = color) {
    Surface(shape = CircleShape, color = fill, border = BorderStroke(1.dp, borderColor)) {
        Text(text, Modifier.padding(horizontal = 9.dp, vertical = 3.dp), color = color,
            style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
internal fun LoadingContent() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
internal fun DataLoadError(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.padding(ScreenGutter), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.load_error))
        TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
    }
}
