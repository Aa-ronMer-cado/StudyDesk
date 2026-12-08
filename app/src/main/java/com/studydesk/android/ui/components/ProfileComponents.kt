package com.studydesk.android.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.studydesk.android.R

internal val ProfilePhotoSize = 112.dp

@Composable
internal fun ProfilePhotoButton(
    enabled: Boolean,
    showBadge: Boolean,
    onClick: () -> Unit,
    photo: @Composable () -> Unit,
) {
    val changePhoto = stringResource(R.string.change_photo)
    Box(
        Modifier.size(ProfilePhotoSize).clip(CircleShape)
            .semantics(mergeDescendants = true) { contentDescription = changePhoto }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        Box(Modifier.clearAndSetSemantics { }, content = { photo() })
        if (showBadge) {
            Surface(
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 12.dp).size(34.dp),
                shape = CircleShape, color = MaterialTheme.colorScheme.primary,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.profile_camera), null, Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
    }
}

@Composable
internal fun ProfileFact(icon: Int, label: Int, value: String) {
    StudyRow(value, Modifier.padding(vertical = 6.dp), stringResource(label), leading = { StudyIcon(icon) })
}

@Composable
internal fun ProfileAction(
    icon: Int,
    label: Int,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    StudyRow(
        stringResource(label), Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 6.dp),
        leading = { StudyIcon(icon) },
        trailing = {
            Icon(painterResource(R.drawable.chevron_right), null, Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant)
        },
    )
}
