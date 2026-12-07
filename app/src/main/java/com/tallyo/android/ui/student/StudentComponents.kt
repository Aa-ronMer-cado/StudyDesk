package com.tallyo.android.ui.student

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tallyo.android.R
import com.tallyo.android.ui.components.*
import com.tallyo.android.ui.student.dashboard.StudentUiState
import com.tallyo.android.ui.student.dashboard.StudentViewModel
import com.tallyo.android.ui.theme.ScreenGutter

@Composable
internal fun StudentBrandHeader() {
    var notifications by rememberSaveable { mutableStateOf(false) }
    DashboardBrandHeader { notifications = true }
    if (notifications) {
        StudentMessage(R.string.notifications, R.string.student_notifications_empty) { notifications = false }
    }
}

@Composable
internal fun StudentMessage(title: Int, message: Int, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = { Text(stringResource(message)) },
        confirmButton = { TextButton(onDismiss) { Text(stringResource(R.string.dismiss)) } },
    )
}

@Composable
internal fun StudentAvatar(model: StudentViewModel, size: Dp, @DrawableRes fallback: Int? = null) {
    val photo by model.photo.collectAsStateWithLifecycle()
    val image = photo
    ProfileAvatar(image?.bitmap, image != null, size, stringResource(R.string.student_profile_picture), fallback)
}

@Composable
internal fun StudentBody(
    modifier: Modifier,
    state: StudentUiState,
    onRetry: () -> Unit,
    content: @Composable BoxScope.(StudentUiState.Ready) -> Unit,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = 600.dp).fillMaxWidth().fillMaxSize()) {
            when (state) {
                StudentUiState.Loading -> Caption(
                    stringResource(R.string.student_loading),
                    Modifier.padding(ScreenGutter).semantics { liveRegion = LiveRegionMode.Polite },
                )
                StudentUiState.Failed -> DataLoadError(onRetry, Modifier.align(Alignment.Center))
                is StudentUiState.Ready -> content(state)
            }
        }
    }
}
