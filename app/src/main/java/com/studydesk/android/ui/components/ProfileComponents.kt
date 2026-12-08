package com.studydesk.android.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.studydesk.android.R
import com.studydesk.android.ui.theme.MediumGap
import com.studydesk.android.ui.theme.TouchTarget

internal val ProfilePhotoSize = 180.dp

@Composable
internal fun ProfilePhotoButton(
    enabled: Boolean,
    showBadge: Boolean,
    onClick: () -> Unit,
    photo: @Composable () -> Unit,
) {
    val changePhoto = stringResource(R.string.change_photo)
    Box(
        Modifier.size(ProfilePhotoSize)
            .semantics(mergeDescendants = true) { contentDescription = changePhoto }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        Box(Modifier.clearAndSetSemantics { }, content = { photo() })
        if (showBadge) {
            Surface(
                modifier = Modifier.align(Alignment.BottomEnd).size(48.dp),
                shape = CircleShape, color = MaterialTheme.colorScheme.primary, shadowElevation = 2.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.profile_camera), null, Modifier.size(24.dp),
                        tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
    }
}

@Composable
internal fun ProfileFact(icon: Int, label: Int, value: String) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = TouchTarget).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MediumGap),
    ) {
        Icon(painterResource(icon), null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Column {
            Caption(stringResource(label))
            Text(value, style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
internal fun ProfileAction(
    icon: Int,
    label: Int,
    chevron: Boolean = true,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).heightIn(min = TouchTarget),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MediumGap),
    ) {
        Icon(painterResource(icon), null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            stringResource(label), Modifier.weight(1f),
            color = if (chevron) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.bodyMedium,
        )
        if (chevron) Icon(painterResource(R.drawable.chevron_right), null, Modifier.size(16.dp))
    }
}
