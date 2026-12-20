package com.vectogram.feature.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vectogram.core.design.VectogramIcons
import com.vectogram.core.design.VectogramTheme
import com.vectogram.core.design.R as DesignR
import com.vectogram.core.model.AuthSessionState
import com.vectogram.core.model.InitialSyncStage

@Composable
fun InitialSyncScreen(
    syncState: AuthSessionState.SyncingInitial,
    onSkipToBackground: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VectogramTheme.colors

    val targetProgress = syncState.progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "InitialSyncProgress",
    )

    val pulseTransition = rememberInfiniteTransition(label = "SyncPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "SyncPulseScale",
    )

    val stageMessage = when (syncState.stage) {
        InitialSyncStage.CONNECTING -> stringResource(DesignR.string.sync_stage_connecting)
        InitialSyncStage.FETCHING_KEYS -> stringResource(DesignR.string.sync_stage_keys)
        InitialSyncStage.SYNCING_ROOMS -> stringResource(
            DesignR.string.sync_stage_rooms,
            syncState.syncedRooms,
        )
        InitialSyncStage.DECRYPTING_TIMELINES -> stringResource(DesignR.string.sync_stage_timelines)
        InitialSyncStage.COMPLETED -> stringResource(DesignR.string.sync_stage_completed)
    }

    val stageIcon = when (syncState.stage) {
        InitialSyncStage.CONNECTING -> VectogramIcons.Refresh
        InitialSyncStage.FETCHING_KEYS -> VectogramIcons.Lock
        InitialSyncStage.SYNCING_ROOMS -> VectogramIcons.Messages
        InitialSyncStage.DECRYPTING_TIMELINES -> VectogramIcons.Lock
        InitialSyncStage.COMPLETED -> VectogramIcons.Ok
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = colors.windowBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.weight(1f))

            // Animated circular progress ring + icon
            Box(
                modifier = Modifier.size(124.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (syncState.stage != InitialSyncStage.COMPLETED) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(colors.primaryAccent.copy(alpha = 0.10f)),
                    )
                }

                Canvas(modifier = Modifier.size(116.dp)) {
                    val stroke = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(
                        color = colors.divider,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke,
                    )
                    drawArc(
                        color = if (syncState.stage == InitialSyncStage.COMPLETED) {
                            colors.verifiedGreen
                        } else {
                            colors.primaryAccent
                        },
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress.coerceAtLeast(0.06f),
                        useCenter = false,
                        style = stroke,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .clip(CircleShape)
                        .background(
                            if (syncState.stage == InitialSyncStage.COMPLETED) {
                                colors.verifiedGreen.copy(alpha = 0.14f)
                            } else {
                                colors.primaryAccent.copy(alpha = 0.14f)
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = stageIcon,
                        contentDescription = stageMessage,
                        tint = if (syncState.stage == InitialSyncStage.COMPLETED) {
                            colors.verifiedGreen
                        } else {
                            colors.primaryAccent
                        },
                        modifier = Modifier.size(36.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            Text(
                text = stringResource(DesignR.string.sync_title),
                color = colors.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )

            if (syncState.homeserver.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceElevated,
                    border = BorderStroke(1.dp, colors.divider),
                ) {
                    Text(
                        text = syncState.homeserver,
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            AnimatedContent(
                targetState = stageMessage,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                label = "SyncStageText",
            ) { label ->
                Text(
                    text = label,
                    color = colors.textSecondary,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Column(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (syncState.stage == InitialSyncStage.COMPLETED) {
                        colors.verifiedGreen
                    } else {
                        colors.primaryAccent
                    },
                    trackColor = colors.divider,
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (syncState.syncedRooms > 0) {
                            stringResource(DesignR.string.sync_stage_rooms, syncState.syncedRooms)
                        } else {
                            ""
                        },
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                    )
                    Text(
                        text = "${(animatedProgress * 100).toInt()}%",
                        color = colors.primaryAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // 5-step stage indicator dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val currentOrdinal = syncState.stage.ordinal
                    InitialSyncStage.entries.forEachIndexed { index, _ ->
                        val active = index <= currentOrdinal
                        val isCurrent = index == currentOrdinal
                        Box(
                            modifier = Modifier
                                .size(if (isCurrent) 9.dp else 7.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        syncState.stage == InitialSyncStage.COMPLETED -> colors.verifiedGreen
                                        active -> colors.primaryAccent
                                        else -> colors.divider
                                    },
                                ),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            OutlinedButton(
                onClick = onSkipToBackground,
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, colors.divider),
            ) {
                Text(
                    text = stringResource(DesignR.string.sync_skip_background),
                    color = colors.primaryAccent,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}
