package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.ScoreDeltaEvent
import com.example.ui.theme.CyberBorderMuted
import com.example.ui.theme.CyberGold
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceElevated
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

fun Modifier.cyberpunkGridBackground(): Modifier = this.drawBehind {
    // Deep obsidian base
    drawRect(color = CyberVoid)

    // Subtle top-center cyan ambient glow and bottom-right violet ambient glow
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(NeonCyan.copy(alpha = 0.08f), Color.Transparent),
            center = Offset(size.width * 0.5f, size.height * 0.14f),
            radius = size.maxDimension * 0.55f,
        )
    )
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(NeonMagenta.copy(alpha = 0.06f), Color.Transparent),
            center = Offset(size.width * 0.85f, size.height * 0.88f),
            radius = size.maxDimension * 0.45f,
        )
    )

    // Fine technical matrix grid lines (very subtle, never competes with board)
    val gridStep = 36.dp.toPx()
    val lineColor = Color(0xFF142038).copy(alpha = 0.42f)
    var x = 0f
    while (x <= size.width) {
        drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 0.7.dp.toPx())
        x += gridStep
    }
    var y = 0f
    while (y <= size.height) {
        drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.7.dp.toPx())
        y += gridStep
    }
}

@Composable
fun CyberHeader(
    score: Int,
    bestScore: Int,
    lastScoreDelta: ScoreDeltaEvent?,
    isNewBestScore: Boolean,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(NeonCyan)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.subtitle_neural_grid),
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.title_cyber_2048),
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 27.sp,
                    letterSpacing = 1.8.sp,
                    color = TextPrimary,
                    maxLines = 1,
                )
            }

            val settingsCd = stringResource(R.string.cd_settings_button)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CyberSurface,
                border = BorderStroke(1.dp, CyberBorderMuted),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .testTag("settings_button")
                    .semantics { contentDescription = settingsCd }
                    .clickable(onClick = onOpenSettings),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ScoreCard(
                label = stringResource(R.string.label_score),
                value = score,
                accentColor = NeonCyan,
                deltaEvent = lastScoreDelta,
                showNewBadge = false,
                testTag = "score_card",
                modifier = Modifier.weight(1f),
            )
            ScoreCard(
                label = stringResource(R.string.label_best),
                value = bestScore,
                accentColor = if (isNewBestScore) CyberGold else NeonMagenta,
                deltaEvent = null,
                showNewBadge = isNewBestScore && bestScore > 0,
                testTag = "best_score_card",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun ScoreCard(
    label: String,
    value: Int,
    accentColor: Color,
    deltaEvent: ScoreDeltaEvent?,
    showNewBadge: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val animatedScore by animateIntAsState(
        targetValue = value,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "score_counter",
    )

    val pulseScale = remember { Animatable(1f) }
    var visibleDelta by remember { mutableStateOf<ScoreDeltaEvent?>(null) }

    LaunchedEffect(deltaEvent?.id) {
        if (deltaEvent != null && deltaEvent.delta > 0) {
            visibleDelta = deltaEvent
            pulseScale.snapTo(1.06f)
            pulseScale.animateTo(1f, tween(durationMillis = 180, easing = FastOutSlowInEasing))
            delay(520)
            visibleDelta = null
        }
    }

    LaunchedEffect(showNewBadge) {
        if (showNewBadge) {
            pulseScale.snapTo(1.07f)
            pulseScale.animateTo(1f, tween(durationMillis = 240, easing = FastOutSlowInEasing))
        }
    }

    Box(
        modifier = modifier
            .testTag(testTag)
            .graphicsLayer {
                scaleX = pulseScale.value
                scaleY = pulseScale.value
            }
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(CyberSurfaceElevated, CyberSurface),
                )
            )
            .border(
                width = 1.dp,
                color = if (showNewBadge) CyberGold.copy(alpha = 0.75f) else CyberBorderMuted,
                shape = RoundedCornerShape(12.dp),
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    letterSpacing = 1.4.sp,
                    color = TextSecondary,
                )

                if (showNewBadge) {
                    Text(
                        text = stringResource(R.string.badge_new_record),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.8.sp,
                        color = CyberGold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = animatedScore.toString(),
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("${testTag}_value"),
                )

                AnimatedVisibility(
                    visible = visibleDelta != null,
                    enter = fadeIn(tween(90)) + slideInVertically { it / 2 },
                    exit = fadeOut(tween(180)) + slideOutVertically { -it / 2 },
                ) {
                    Text(
                        text = "+${visibleDelta?.delta ?: 0}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = NeonCyan,
                        modifier = Modifier.offset(y = (-2).dp),
                    )
                }
            }
        }
    }
}

@Composable
fun CyberControlsRow(
    canUndo: Boolean,
    onUndo: () -> Unit,
    onNewGame: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val undoCd = stringResource(R.string.cd_undo_button)
        OutlinedButton(
            onClick = onUndo,
            enabled = canUndo,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(
                width = 1.dp,
                color = if (canUndo) NeonCyan.copy(alpha = 0.65f) else CyberBorderMuted.copy(alpha = 0.5f),
            ),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = CyberSurface,
                contentColor = NeonCyan,
                disabledContainerColor = CyberSurface.copy(alpha = 0.55f),
                disabledContentColor = TextMuted.copy(alpha = 0.5f),
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = Modifier
                .weight(1f)
                .height(50.dp)
                .testTag("undo_button")
                .semantics { contentDescription = undoCd },
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Undo,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.action_undo),
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                letterSpacing = 1.sp,
                maxLines = 1,
            )
        }

        val newGameCd = stringResource(R.string.cd_new_game_button)
        Button(
            onClick = onNewGame,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = CyberSurfaceElevated,
                contentColor = TextPrimary,
            ),
            border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.6f)),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier = Modifier
                .weight(1f)
                .height(50.dp)
                .testTag("new_game_button")
                .semantics { contentDescription = newGameCd },
        ) {
            Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = null,
                tint = NeonMagenta,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.action_new_game),
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                letterSpacing = 1.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun CyberFooter(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.footer_hint),
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            letterSpacing = 1.1.sp,
            color = TextSecondary.copy(alpha = 0.8f),
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = stringResource(R.string.footer_version),
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            letterSpacing = 0.9.sp,
            color = TextMuted,
        )
    }
}
