package com.hkm.linkbox.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hkm.linkbox.data.model.Link

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinkActionBottomSheet(
    link: Link,
    onDismiss: () -> Unit,
    onCopyUrl: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = link.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            Text(
                text = link.domain,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            HorizontalDivider(modifier = Modifier.padding(bottom = 12.dp))

            ActionItem(
                icon = Icons.Outlined.ContentCopy,
                title = "Copy URL",
                onClick = { onCopyUrl(); onDismiss() }
            )
            ActionItem(
                icon = Icons.Outlined.Share,
                title = "Share",
                onClick = { onShare(); onDismiss() }
            )
            ActionItem(
                icon = Icons.Outlined.Edit,
                title = "Edit",
                onClick = { onEdit(); onDismiss() }
            )
            ActionItem(
                icon = Icons.Filled.ContentCopy,
                title = "Duplicate",
                onClick = { onDuplicate(); onDismiss() }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            ActionItem(
                icon = if (link.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                title = if (link.isPinned) "Unpin" else "Pin to top",
                onClick = { onTogglePin(); onDismiss() }
            )
            ActionItem(
                icon = if (link.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                title = if (link.isFavorite) "Remove from Favorites" else "Add to Favorites",
                onClick = { onToggleFavorite(); onDismiss() },
                tint = if (link.isFavorite) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurface
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            ActionItem(
                icon = Icons.Outlined.Delete,
                title = "Delete",
                onClick = { onDelete(); onDismiss() },
                tint = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun ActionItem(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        color = Color.Transparent,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalArrangement = Arrangement.Start
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = tint
            )
        }
    }
}
