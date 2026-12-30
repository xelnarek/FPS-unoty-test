package com.example.ember.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ember.game.GameInput
import com.example.ember.model.GameSettings
import com.example.ember.model.HudSnapshot
import com.example.ember.model.PlayerClass
import com.example.ember.model.RunResult
import com.example.ember.model.UpgradeOption
import com.example.ui.theme.AbyssVoid
import com.example.ui.theme.AshBorder
import com.example.ui.theme.AshText
import com.example.ui.theme.BellAmethyst
import com.example.ui.theme.BoneText
import com.example.ui.theme.EmberCopper
import com.example.ui.theme.EmberGold
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ShieldCyan
import com.example.ui.theme.ThreatCrimson

@Composable
fun MainMenuOverlay(
    settings: GameSettings,
    bestTimeSec: Float,
    input: GameInput,
    onSelectClass: (PlayerClass) -> Unit,
    onPlay: () -> Unit,
    onOpenCodex: () -> Unit,
    onOpenOptions: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        AbyssVoid.copy(alpha = 0.55f),
                        Color.Transparent,
                        AbyssVoid.copy(alpha = 0.85f)
                    )
                )
            )
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        input.menuParallaxX = 0f
                        input.menuParallaxY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        input.menuParallaxX = (input.menuParallaxX + dragAmount.x * 0.004f).coerceIn(-1f, 1f)
                        input.menuParallaxY = (input.menuParallaxY + dragAmount.y * 0.004f).coerceIn(-1f, 1f)
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Monumental gothic-brutalist header
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp),
                    color = EmberGold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BadgeChip(settings.arena.label.uppercase(), BellAmethyst)
                    BadgeChip(settings.quality.label.uppercase(), EmberCopper)
                    if (bestTimeSec > 0f) {
                        BadgeChip("PB ${formatRunTime(bestTimeSec)}", ShieldCyan)
                    }
                }
            }

            // Bottom brutalist action deck
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "${stringResource(R.string.menu_class)}: ${settings.selectedClass.displayName.uppercase()}  ·  ULT: ${settings.selectedClass.ultName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = AshText
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(PlayerClass.entries) { pc ->
                        val selected = pc == settings.selectedClass
                        val accent = Color(pc.colorHex)
                        Surface(
                            onClick = { onSelectClass(pc) },
                            color = if (selected) accent.copy(alpha = 0.22f) else ObsidianGlass,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) accent else AshBorder
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("class_${pc.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Text(
                                    text = pc.displayName,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) BoneText else AshText
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = onPlay,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmberCopper,
                        contentColor = AbyssVoid
                    ),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("play_button")
                ) {
                    Text(
                        text = stringResource(R.string.menu_play),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenCodex,
                        border = BorderStroke(1.dp, EmberCopper.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("codex_button")
                    ) {
                        Text(
                            text = stringResource(R.string.menu_codex),
                            style = MaterialTheme.typography.labelLarge,
                            color = BoneText
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenOptions,
                        border = BorderStroke(1.dp, AshBorder),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("options_button")
                    ) {
                        Text(
                            text = stringResource(R.string.menu_options),
                            style = MaterialTheme.typography.labelLarge,
                            color = BoneText
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PauseOverlay(
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssVoid.copy(alpha = 0.72f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = ObsidianSurface,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, EmberCopper.copy(alpha = 0.55f)),
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 360.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.pause_title),
                    style = MaterialTheme.typography.displayMedium,
                    color = EmberGold
                )
                Button(
                    onClick = onResume,
                    colors = ButtonDefaults.buttonColors(containerColor = EmberCopper, contentColor = AbyssVoid),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("resume_button")
                ) {
                    Text(stringResource(R.string.pause_resume), style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onRestart,
                    border = BorderStroke(1.dp, EmberCopper.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_restart_button")
                ) {
                    Text(stringResource(R.string.pause_restart), style = MaterialTheme.typography.labelLarge, color = BoneText)
                }
                OutlinedButton(
                    onClick = onMenu,
                    border = BorderStroke(1.dp, AshBorder),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_menu_button")
                ) {
                    Text(stringResource(R.string.pause_menu), style = MaterialTheme.typography.labelLarge, color = AshText)
                }
            }
        }
    }
}

@Composable
fun ChoiceOverlay(
    snap: HudSnapshot,
    onSelect: (UpgradeOption) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssVoid.copy(alpha = 0.78f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val isPact = snap.choices.firstOrNull()?.branch?.startsWith("PAKT") == true
            Text(
                text = if (isPact) "WYBIERZ PAKT" else "EWOLUCJA BRONI",
                style = MaterialTheme.typography.displayMedium,
                color = if (isPact) BellAmethyst else EmberGold,
                textAlign = TextAlign.Center
            )
            snap.choices.forEach { opt ->
                val accent = Color(opt.accentHex)
                Surface(
                    onClick = { onSelect(opt) },
                    color = ObsidianSurface,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.5.dp, accent.copy(alpha = 0.78f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("choice_${opt.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = opt.branch,
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                        Text(
                            text = opt.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = BoneText
                        )
                        Text(
                            text = opt.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = AshText
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ResultCardOverlay(
    result: RunResult,
    onRematch: () -> Unit,
    onMenu: () -> Unit
) {
    val delta = result.timeSec - result.previousBestSec
    val deltaText = if (result.previousBestSec <= 0f) {
        "PIERWSZY WYNIK"
    } else if (delta >= 0f) {
        "+${formatRunTime(delta)} do PB"
    } else {
        "${formatRunTime(delta)} do PB"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssVoid.copy(alpha = 0.80f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = ObsidianSurface,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.5.dp, if (result.isNewPb) EmberGold else ThreatCrimson),
            modifier = Modifier
                .padding(20.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (result.isNewPb) stringResource(R.string.result_new_pb) else stringResource(R.string.result_title),
                    style = MaterialTheme.typography.displayMedium,
                    color = if (result.isNewPb) EmberGold else ThreatCrimson
                )
                Text(
                    text = formatRunTime(result.timeSec),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = MaterialTheme.typography.labelLarge.fontFamily,
                        fontSize = 38.sp
                    ),
                    color = BoneText
                )
                BadgeChip(deltaText, if (result.isNewPb) EmberGold else AshText)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatCell("FALA", "${result.waveReached}")
                    StatCell("ZABÓJSTWA", "${result.kills}")
                    StatCell("ELITY", "${result.elitesKilled}")
                    StatCell("SERIA", "×${result.maxStreak}")
                }
                Text(
                    text = "${result.playerClass.displayName}  ·  ${result.arena.label}  ·  SEED #${result.eliteSeed % 100000}",
                    style = MaterialTheme.typography.labelMedium,
                    color = AshText,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onRematch,
                    colors = ButtonDefaults.buttonColors(containerColor = EmberCopper, contentColor = AbyssVoid),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("rematch_button")
                ) {
                    Text(stringResource(R.string.result_rematch), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                }
                OutlinedButton(
                    onClick = onMenu,
                    border = BorderStroke(1.dp, AshBorder),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("result_menu_button")
                ) {
                    Text(stringResource(R.string.pause_menu), style = MaterialTheme.typography.labelLarge, color = AshText)
                }
            }
        }
    }
}

@Composable
private fun StatCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = BoneText)
        Text(label, style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp), color = AshText)
    }
}

@Composable
fun BadgeChip(text: String, accent: Color) {
    Box(
        modifier = Modifier
            .background(accent.copy(alpha = 0.14f), RoundedCornerShape(4.dp))
            .border(1.dp, accent.copy(alpha = 0.48f), RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
            color = accent
        )
    }
}
