package com.example.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.AnimeAssetManager
import com.example.engine.AnimeStageRenderer
import com.example.engine.ShonenCharacterBlueprint
import com.example.engine.StageFrameState
import com.example.ui.theme.LocalShonenAccents
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AnimeStageCanvas(
    renderer: AnimeStageRenderer,
    assetManager: AnimeAssetManager,
    frameState: StageFrameState,
    assetVersion: Long,
    modifier: Modifier = Modifier,
    contentDesc: String = "2D anime stage preview"
) {
    Canvas(
        modifier = modifier.semantics { contentDescription = contentDesc }
    ) {
        // Read assetVersion so Canvas redraws immediately when a user picks or resets a custom asset
        @Suppress("UNUSED_VARIABLE")
        val _version = assetVersion
        drawIntoCanvas { canvas ->
            renderer.drawFrame(
                canvas = canvas.nativeCanvas,
                width = size.width,
                height = size.height,
                state = frameState,
                assetManager = assetManager
            )
        }
    }
}

@Composable
fun CharacterPortraitCanvas(
    @Suppress("UNUSED_PARAMETER") renderer: AnimeStageRenderer,
    assetManager: AnimeAssetManager,
    characterId: String,
    accentHex: String,
    assetVersion: Long,
    modifier: Modifier = Modifier,
    contentDesc: String = "Character portrait",
    widthPx: Int = AnimeAssetManager.DEFAULT_CHAR_THUMB_PX,
    heightPx: Int = AnimeAssetManager.DEFAULT_CHAR_THUMB_PX,
    blueprint: ShonenCharacterBlueprint? = null
) {
    if (blueprint != null) {
        Canvas(modifier = modifier.semantics { contentDescription = contentDesc }) {
            @Suppress("UNUSED_VARIABLE")
            val _version = assetVersion
            drawIntoCanvas { canvas ->
                renderer.drawCharacterPortrait(
                    canvas = canvas.nativeCanvas,
                    width = size.width,
                    height = size.height,
                    characterId = characterId,
                    assetManager = assetManager,
                    accentHex = accentHex,
                    blueprint = blueprint
                )
            }
        }
        return
    }
    val accentColor = parseAccentColor(accentHex, MaterialTheme.colorScheme.primary)
    val cachedInitial = remember(characterId, accentHex, assetVersion, widthPx, heightPx) {
        assetManager.getCachedCharacterThumbnail(characterId, accentHex, widthPx, heightPx)?.asImageBitmap()
    }
    val imageBitmap: ImageBitmap? by produceState(
        initialValue = cachedInitial,
        characterId,
        accentHex,
        assetVersion,
        widthPx,
        heightPx
    ) {
        if (value !== cachedInitial) {
            value = cachedInitial
        }
        if (value == null) {
            value = assetManager.getOrRenderCharacterThumbnail(
                characterId = characterId,
                accentHex = accentHex,
                widthPx = widthPx,
                heightPx = heightPx
            )?.asImageBitmap()
        }
    }

    val bmp = imageBitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = contentDesc,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            accentColor.copy(alpha = 0.24f)
                        )
                    )
                )
                .semantics { contentDescription = contentDesc }
        )
    }
}

@Composable
fun BackgroundThumbnailCanvas(
    @Suppress("UNUSED_PARAMETER") renderer: AnimeStageRenderer,
    assetManager: AnimeAssetManager,
    backgroundId: String,
    assetVersion: Long,
    modifier: Modifier = Modifier,
    contentDesc: String = "Background preview",
    widthPx: Int = AnimeAssetManager.DEFAULT_BG_THUMB_W,
    heightPx: Int = AnimeAssetManager.DEFAULT_BG_THUMB_H
) {
    val cachedInitial = remember(backgroundId, assetVersion, widthPx, heightPx) {
        assetManager.getCachedBackgroundThumbnail(backgroundId, widthPx, heightPx)?.asImageBitmap()
    }
    val imageBitmap: ImageBitmap? by produceState(
        initialValue = cachedInitial,
        backgroundId,
        assetVersion,
        widthPx,
        heightPx
    ) {
        if (value !== cachedInitial) {
            value = cachedInitial
        }
        if (value == null) {
            value = assetManager.getOrRenderBackgroundThumbnail(
                backgroundId = backgroundId,
                widthPx = widthPx,
                heightPx = heightPx
            )?.asImageBitmap()
        }
    }

    val bmp = imageBitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = contentDesc,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    )
                )
                .semantics { contentDescription = contentDesc }
        )
    }
}

@Composable
fun ShonenSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    accentColor: Color = LocalShonenAccents.current.vermilion,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(if (subtitle != null) 34.dp else 20.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accentColor)
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun StudioTagPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    borderColor: Color? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = containerColor,
        border = borderColor?.let { BorderStroke(1.dp, it) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StudioEmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(18.dp))
            Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

fun parseAccentColor(hex: String, fallback: Color): Color {
    return runCatching { Color(AndroidColor.parseColor(hex)) }.getOrDefault(fallback)
}

fun formatTimecode(seconds: Float): String {
    val total = seconds.coerceAtLeast(0f).roundToInt()
    val mins = total / 60
    val secs = total % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

fun formatDurationShort(seconds: Float): String {
    return String.format(Locale.US, "%.1fs", seconds.coerceAtLeast(0f))
}

fun formatFileSize(bytes: Long): String {
    return when {
        bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
        else -> "$bytes B"
    }
}
