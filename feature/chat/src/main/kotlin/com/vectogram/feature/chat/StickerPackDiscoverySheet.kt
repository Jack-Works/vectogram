package com.vectogram.feature.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.vectogram.core.design.VectogramIcons
import com.vectogram.core.design.VectogramTheme
import com.vectogram.core.model.StickerItem
import com.vectogram.core.model.StickerPack
import com.vectogram.core.model.StickerPackRef
import java.io.File
import com.vectogram.core.design.R as DesignR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StickerPackDiscoverySheet(
    state: StickerDiscoveryUiState,
    favoriteStickers: List<StickerItem>,
    resolveMxcUrl: (String?) -> String?,
    onDismiss: () -> Unit,
    onSavePack: (StickerPack) -> Unit,
    onRemovePack: (String) -> Unit,
    onToggleFavoriteSticker: (StickerItem) -> Unit,
    onSendSticker: (StickerItem) -> Unit,
    onRetryDiscoverByName: (String) -> Unit,
) {
    if (state is StickerDiscoveryUiState.Hidden) return
    val colors = VectogramTheme.colors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
        ) {
            when (state) {
                is StickerDiscoveryUiState.Hidden -> Unit

                is StickerDiscoveryUiState.Loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CircularProgressIndicator(
                            color = colors.primaryAccent,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(36.dp),
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(DesignR.string.stickers_discovering),
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                        )
                        if (state.query.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = state.query,
                                color = colors.textSecondary,
                                fontSize = 13.sp,
                            )
                        }
                    }
                }

                is StickerDiscoveryUiState.Loaded -> {
                    LoadedStickerPackContent(
                        pack = state.pack,
                        fromTelegramServer = state.fromTelegramServer,
                        isSaved = state.isSaved,
                        favoriteStickers = favoriteStickers,
                        resolveMxcUrl = resolveMxcUrl,
                        onSavePack = { onSavePack(state.pack) },
                        onRemovePack = { onRemovePack(state.pack.shortName) },
                        onToggleFavoriteSticker = onToggleFavoriteSticker,
                        onSendSticker = { sticker ->
                            onSendSticker(sticker)
                            onDismiss()
                        },
                    )
                }

                is StickerDiscoveryUiState.NotFound -> {
                    NotFoundStickerPackContent(
                        initialQuery = state.query,
                        reason = state.reason,
                        onRetryDiscover = onRetryDiscoverByName,
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadedStickerPackContent(
    pack: StickerPack,
    fromTelegramServer: Boolean,
    isSaved: Boolean,
    favoriteStickers: List<StickerItem>,
    resolveMxcUrl: (String?) -> String?,
    onSavePack: () -> Unit,
    onRemovePack: () -> Unit,
    onToggleFavoriteSticker: (StickerItem) -> Unit,
    onSendSticker: (StickerItem) -> Unit,
) {
    val colors = VectogramTheme.colors
    val context = LocalContext.current
    val imageLoader = rememberAnimatedImageLoader()
    val favoriteIds = remember(favoriteStickers) {
        favoriteStickers.mapTo(mutableSetOf()) { it.id }
    }

    // Header: Pack title + Source badge
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.primaryAccent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = VectogramIcons.StickerFold,
                contentDescription = null,
                tint = colors.primaryAccent,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = pack.title.ifBlank { pack.shortName },
                color = colors.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val sourceLabel = if (fromTelegramServer || pack.source == StickerPackRef.SOURCE_TELEGRAM) {
                stringResource(DesignR.string.stickers_pack_from_telegram, pack.shortName)
            } else {
                pack.shortName
            }
            Text(
                text = sourceLabel,
                color = colors.textSecondary,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // 4-column sticker preview grid with per-sticker favorite star
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        contentPadding = PaddingValues(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 120.dp, max = 320.dp),
    ) {
        items(
            items = pack.stickers,
            key = { "${it.packRef.shortName}_${it.id}" },
        ) { sticker ->
            val isFav = sticker.id in favoriteIds
            val modelSource: Any? = sticker.localCachePath?.let { File(it) }
                ?: sticker.remoteUrl
                ?: resolveMxcUrl(sticker.mxcUrl)

            Box(
                modifier = Modifier
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceElevated)
                    .clickable { onSendSticker(sticker) },
            ) {
                if (modelSource != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(modelSource)
                            .crossfade(true)
                            .build(),
                        imageLoader = imageLoader,
                        contentDescription = sticker.body,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp),
                    )
                } else {
                    Text(
                        text = sticker.emoji,
                        fontSize = 36.sp,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                // Favorite toggle badge
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(0x88000000))
                        .clickable { onToggleFavoriteSticker(sticker) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isFav) VectogramIcons.FavoritesFilled else VectogramIcons.Favorites,
                        contentDescription = if (isFav) {
                            stringResource(DesignR.string.action_remove_fav_sticker)
                        } else {
                            stringResource(DesignR.string.action_save_sticker)
                        },
                        tint = if (isFav) Color(0xFFFFD54F) else Color.White,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    // Primary Add / Remove Sticker Pack button
    if (isSaved) {
        OutlinedButton(
            onClick = onRemovePack,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
        ) {
            Icon(
                imageVector = VectogramIcons.Delete,
                contentDescription = null,
                tint = colors.danger,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(DesignR.string.stickers_remove_pack),
                color = colors.danger,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    } else {
        Button(
            onClick = onSavePack,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primaryAccent,
                contentColor = colors.onAccent,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
        ) {
            Icon(
                imageVector = VectogramIcons.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(DesignR.string.stickers_add_pack, pack.stickers.size),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun NotFoundStickerPackContent(
    initialQuery: String,
    reason: String,
    onRetryDiscover: (String) -> Unit,
) {
    val colors = VectogramTheme.colors
    var manualInput by remember(initialQuery) { mutableStateOf(initialQuery) }

    Column(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(DesignR.string.stickers_not_found, initialQuery),
            color = colors.textPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
        )
        if (reason.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = reason,
                color = colors.textSecondary,
                fontSize = 13.sp,
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = manualInput,
            onValueChange = { manualInput = it },
            singleLine = true,
            placeholder = {
                Text(
                    text = stringResource(DesignR.string.stickers_import_hint),
                    color = colors.textHint,
                    fontSize = 14.sp,
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = { onRetryDiscover(manualInput.trim()) },
            enabled = manualInput.isNotBlank(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primaryAccent,
                contentColor = colors.onAccent,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
        ) {
            Icon(
                imageVector = VectogramIcons.Search,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(DesignR.string.stickers_import_action),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
