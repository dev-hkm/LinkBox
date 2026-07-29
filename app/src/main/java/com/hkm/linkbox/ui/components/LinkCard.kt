package com.hkm.linkbox.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.hkm.linkbox.data.model.Link
import com.hkm.linkbox.data.model.ColorLabel
import com.hkm.linkbox.data.model.ViewMode
import com.hkm.linkbox.ui.foundation.LocalLinkBoxMotion
import com.hkm.linkbox.util.toRelativeTime

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LinkCard(
    link: Link,
    viewMode: ViewMode,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val motion = LocalLinkBoxMotion.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !motion.reduced) 0.985f else 1f,
        animationSpec = motion.quick(),
        label = "link-card-press",
    )
    val accent = linkAccent(link.colorLabel)
    val container = if (ColorLabel.fromStored(link.colorLabel) == ColorLabel.DEFAULT) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        accent.copy(alpha = 0.11f)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
                onLongClickLabel = "More actions for ${link.title}",
            ),
        shape = RoundedCornerShape(if (viewMode == ViewMode.GRID) 22.dp else 18.dp),
        colors = CardDefaults.cardColors(containerColor = container),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
        if (viewMode == ViewMode.GRID) {
            GridCardContent(link = link, accent = accent)
        } else {
            ListCardContent(link = link, accent = accent)
        }
    }
}

@Composable
private fun GridCardContent(link: Link, accent: Color) {
    Column(Modifier.padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Favicon(link = link, size = 44)
            StatusIcons(link = link, accent = accent)
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = link.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (link.description.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = link.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(10.dp))
        DomainRow(domain = link.domain, accent = accent)
        TagSummary(tags = link.tags)
        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Spacer(Modifier.height(9.dp))
        LinkStats(link)
    }
}

@Composable
private fun ListCardContent(link: Link, accent: Color) {
    Row(
        modifier = Modifier.padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Favicon(link = link, size = 48)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = link.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                StatusIcons(link = link, accent = accent)
            }
            Spacer(Modifier.height(5.dp))
            DomainRow(domain = link.domain, accent = accent)
            if (link.tags.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = link.tags.take(3).joinToString(" · ") +
                        if (link.tags.size > 3) " · +${link.tags.size - 3}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun Favicon(link: Link, size: Int) {
    Surface(
        modifier = Modifier.size(size.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (link.faviconUrl.isNotBlank()) {
                AsyncImage(
                    model = link.faviconUrl,
                    contentDescription = null,
                    modifier = Modifier.size((size * 0.62f).dp),
                    contentScale = ContentScale.Fit,
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Link,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size((size * 0.5f).dp),
                )
            }
        }
    }
}

@Composable
private fun StatusIcons(link: Link, accent: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (link.isPinned) {
            Icon(
                Icons.Filled.PushPin,
                contentDescription = "Pinned",
                tint = accent,
                modifier = Modifier.size(17.dp),
            )
        }
        if (link.isPinned && link.isFavorite) Spacer(Modifier.width(6.dp))
        if (link.isFavorite) {
            Icon(
                Icons.Filled.Favorite,
                contentDescription = "Favorite",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

@Composable
private fun DomainRow(domain: String, accent: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
        Spacer(Modifier.width(7.dp))
        Text(
            text = domain.ifBlank { "Web link" },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TagSummary(tags: List<String>) {
    if (tags.isEmpty()) return
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        tags.take(2).forEach { tag ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
            ) {
                Text(
                    text = tag,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        if (tags.size > 2) {
            Text(
                text = "+${tags.size - 2}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
        }
    }
}

@Composable
private fun LinkStats(link: Link) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = link.lastOpenedAt?.toRelativeTime() ?: "Not opened yet",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (link.openCount > 0) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.Visibility,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = link.openCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun linkAccent(label: String): Color = when (ColorLabel.fromStored(label)) {
    ColorLabel.RED -> Color(0xFFC62828)
    ColorLabel.BLUE -> Color(0xFF1565C0)
    ColorLabel.GREEN -> Color(0xFF2E7D32)
    ColorLabel.PURPLE -> Color(0xFF7B1FA2)
    ColorLabel.ORANGE -> Color(0xFFEF6C00)
    ColorLabel.TEAL -> Color(0xFF00796B)
    ColorLabel.PINK -> Color(0xFFC2185B)
    ColorLabel.DEFAULT,
    ColorLabel.MATERIAL_YOU,
    -> MaterialTheme.colorScheme.primary
}
