package com.example.ember.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ember.game.GameInput
import com.example.ember.model.HudSnapshot
import com.example.ui.theme.BellAmethyst
import com.example.ui.theme.BoneText
import com.example.ui.theme.EmberCopper
import com.example.ui.theme.EmberGold
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ShieldCyan
import com.example.ui.theme.ThreatCrimson
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

@Composable
fun CombatHud(
    snap: HudSnapshot,
    input: GameInput,
    onPause: () -> Unit
) {
    var stickKnob by remember { mutableStateOf(Offset.Zero) }
    val cdMoveStick = stringResource(R.string.cd_move_stick)

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-screen right-side look pad (behind interactive buttons)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDrag = { change, dragAmount ->
                            change.consume()
                            input.pendingYawDelta += dragAmount.x
                            input.pendingPitchDelta += dragAmount.y
                        }
                    )
                }
        )

        // Central Blood Ember crosshair + hitmarker + Rear Threat Arc
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val pulse = 1f + snap.bloodEmber * 0.45f
            val gap = 9.dp.toPx() * pulse
            val arm = 7.dp.toPx()
            val crossColor = if (snap.bloodEmber > 0.35f) {
                EmberGold.copy(alpha = 0.85f + snap.bloodEmber * 0.15f)
            } else {
                BoneText.copy(alpha = 0.82f)
            }

            // Crosshair ticks
            drawLine(crossColor, Offset(cx - gap - arm, cy), Offset(cx - gap, cy), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(crossColor, Offset(cx + gap, cy), Offset(cx + gap + arm, cy), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(crossColor, Offset(cx, cy - gap - arm), Offset(cx, cy - gap), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(crossColor, Offset(cx, cy + gap), Offset(cx, cy + gap + arm), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(crossColor, radius = 1.6.dp.toPx(), center = Offset(cx, cy))

            // Hit marker X
            if (snap.hitMarker > 0.05f) {
                val hmCol = ThreatCrimson.copy(alpha = snap.hitMarker)
                val d = 6.dp.toPx()
                val l = 13.dp.toPx()
                drawLine(hmCol, Offset(cx - l, cy - l), Offset(cx - d, cy - d), strokeWidth = 2.4.dp.toPx())
                drawLine(hmCol, Offset(cx + d, cy - d), Offset(cx + l, cy - l), strokeWidth = 2.4.dp.toPx())
                drawLine(hmCol, Offset(cx - l, cy + l), Offset(cx - d, cy + d), strokeWidth = 2.4.dp.toPx())
                drawLine(hmCol, Offset(cx + d, cy + d), Offset(cx + l, cy + l), strokeWidth = 2.4.dp.toPx())
            }

            // Diegetic rear threat arc
            if (snap.threatArcStrength > 0.08f) {
                val arcR = min(size.width, size.height) * 0.21f
                val angleDeg = (snap.threatArcAngleRad * 180f / PI.toFloat()) - 90f
                drawArc(
                    color = ThreatCrimson.copy(alpha = snap.threatArcStrength * 0.85f),
                    startAngle = angleDeg - 26f,
                    sweepAngle = 52f,
                    useCenter = false,
                    topLeft = Offset(cx - arcR, cy - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // Safe-area HUD chrome
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Timer | Wave / Gems / Streak | Pause
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = formatRunTime(snap.timeSec),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = MaterialTheme.typography.labelLarge.fontFamily,
                                fontSize = 24.sp
                            ),
                            color = BoneText
                        )
                        Surface(
                            color = ObsidianGlass,
                            shape = RoundedCornerShape(4.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, EmberCopper.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "FALA ${snap.wave}",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmberGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Shield pips + compact stats
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val maxS = snap.maxShield.toInt().coerceAtLeast(1)
                        for (i in 0 until maxS) {
                            val active = snap.shield >= i + 0.5f
                            Box(
                                modifier = Modifier
                                    .width(18.dp)
                                    .height(6.dp)
                                    .background(
                                        if (active) ShieldCyan else Color.White.copy(alpha = 0.14f),
                                        RoundedCornerShape(2.dp)
                                    )
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "◆ ${snap.gems}",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmberGold
                        )
                        if (snap.streak >= 3) {
                            Text(
                                text = "×${snap.streak}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ThreatCrimson
                            )
                        }
                    }
                    // XP thin line
                    Box(
                        modifier = Modifier
                            .width(136.dp)
                            .height(3.dp)
                            .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(2.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(snap.xpProgress)
                                .background(
                                    Brush.horizontalGradient(listOf(EmberCopper, EmberGold)),
                                    RoundedCornerShape(2.dp)
                                )
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${snap.fpsEstimate} FPS",
                            style = MaterialTheme.typography.labelMedium,
                            color = BoneText.copy(alpha = 0.58f)
                        )
                        if (snap.hdrActive) {
                            Text(
                                text = "HDR",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmberCopper.copy(alpha = 0.8f)
                            )
                        }
                    }
                    IconButton(
                        onClick = onPause,
                        modifier = Modifier
                            .testTag("pause_button")
                            .background(ObsidianGlass, CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Pause,
                            contentDescription = stringResource(R.string.cd_pause),
                            tint = BoneText,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Ritual subtitles (preserved even when Cathedral Voices muted!)
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = snap.subtitleAlpha > 0.05f && snap.subtitleText.isNotEmpty(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        color = ObsidianGlass,
                        shape = RoundedCornerShape(4.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, BellAmethyst.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = snap.subtitleText,
                            style = MaterialTheme.typography.labelLarge,
                            color = BoneText.copy(alpha = snap.subtitleAlpha.coerceIn(0.4f, 1f)),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Bottom Controls: Left Virtual Stick | Right Action Cluster
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // Virtual Movement Thumbstick
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .semantics { contentDescription = cdMoveStick }
                        .testTag("move_thumbstick")
                        .clip(CircleShape)
                        .background(ObsidianGlass.copy(alpha = 0.45f))
                        .border(1.5.dp, EmberCopper.copy(alpha = 0.35f), CircleShape)
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragEnd = {
                                    stickKnob = Offset.Zero
                                    input.moveX = 0f
                                    input.moveY = 0f
                                },
                                onDragCancel = {
                                    stickKnob = Offset.Zero
                                    input.moveX = 0f
                                    input.moveY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val maxR = 40.dp.toPx()
                                    val next = stickKnob + dragAmount
                                    val len = hypot(next.x, next.y)
                                    val clamped = if (len > maxR) {
                                        val angle = atan2(next.y, next.x)
                                        Offset(cos(angle) * maxR, sin(angle) * maxR)
                                    } else next
                                    stickKnob = clamped
                                    input.moveX = (clamped.x / maxR).coerceIn(-1f, 1f)
                                    input.moveY = (-clamped.y / maxR).coerceIn(-1f, 1f)
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width * 0.5f, size.height * 0.5f)
                        drawCircle(
                            color = BoneText.copy(alpha = 0.14f),
                            radius = size.minDimension * 0.28f,
                            center = c,
                            style = Stroke(width = 1.dp.toPx())
                        )
                        drawCircle(
                            color = EmberCopper.copy(alpha = 0.85f),
                            radius = 20.dp.toPx(),
                            center = c + stickKnob
                        )
                    }
                }

                // Right Action Cluster (all >= 48.dp touch targets!)
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ChargeActionButton(
                            label = stringResource(R.string.btn_bell),
                            charge = snap.bellCharge,
                            accent = BellAmethyst,
                            tag = "bell_button",
                            cd = stringResource(R.string.cd_bell),
                            onClick = { input.bellPressed = true }
                        )
                        ChargeActionButton(
                            label = stringResource(R.string.btn_ult),
                            charge = snap.ultCharge,
                            accent = EmberGold,
                            tag = "ult_button",
                            cd = stringResource(R.string.cd_ult),
                            onClick = { input.ultPressed = true }
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChargeActionButton(
                                label = stringResource(R.string.btn_jump),
                                charge = 1f,
                                accent = BoneText,
                                tag = "jump_button",
                                cd = stringResource(R.string.cd_jump),
                                onClick = { input.jumpPressed = true }
                            )
                            ChargeActionButton(
                                label = stringResource(R.string.btn_dash),
                                charge = snap.dashCharge,
                                accent = ShieldCyan,
                                tag = "dash_button",
                                cd = stringResource(R.string.cd_dash),
                                onClick = { input.dashPressed = true }
                            )
                        }
                        // Primary Fire hold trigger
                        val fireCd = stringResource(R.string.cd_fire)
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .testTag("fire_button")
                                .semantics { contentDescription = fireCd }
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(ThreatCrimson.copy(alpha = 0.72f), ObsidianGlass)
                                    )
                                )
                                .border(2.dp, EmberCopper, CircleShape)
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        input.firing = true
                                        waitForUpOrCancellation()
                                        input.firing = false
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.btn_fire),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = BoneText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChargeActionButton(
    label: String,
    charge: Float,
    accent: Color,
    tag: String,
    cd: String,
    onClick: () -> Unit
) {
    val ready = charge >= 0.99f
    Surface(
        onClick = onClick,
        color = if (ready) accent.copy(alpha = 0.24f) else ObsidianGlass,
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(
            width = if (ready) 1.5.dp else 1.dp,
            color = if (ready) accent else Color.White.copy(alpha = 0.16f)
        ),
        modifier = Modifier
            .size(width = 68.dp, height = 48.dp)
            .testTag(tag)
            .semantics { contentDescription = cd }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(charge.coerceIn(0f, 1f))
                    .height(3.dp)
                    .background(accent)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 10.sp,
                    fontWeight = if (ready) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (ready) BoneText else BoneText.copy(alpha = 0.55f),
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

fun formatRunTime(sec: Float): String {
    val totalTenths = (sec.coerceAtLeast(0f) * 10f).toInt()
    val tenths = totalTenths % 10
    val totalSec = totalTenths / 10
    val mins = totalSec / 60
    val secs = totalSec % 60
    return if (mins > 0) {
        String.format(java.util.Locale.US, "%d:%02d.%d", mins, secs, tenths)
    } else {
        String.format(java.util.Locale.US, "%02d.%d s", secs, tenths)
    }
}
