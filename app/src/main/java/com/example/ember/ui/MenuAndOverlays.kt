package com.example.ember.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import com.example.ember.model.UserProfile
import com.example.ui.theme.AbyssVoid
import com.example.ui.theme.AshBorder
import com.example.ui.theme.AshText
import com.example.ui.theme.BellAmethyst
import com.example.ui.theme.BellAmethystBright
import com.example.ui.theme.BoneText
import com.example.ui.theme.EmberCopper
import com.example.ui.theme.EmberGold
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ShieldCyan
import com.example.ui.theme.ThreatCrimson

@Composable
fun MainMenuOverlay(
    profile: UserProfile,
    input: GameInput,
    onSelectClass: (PlayerClass) -> Unit,
    onPlay: () -> Unit,
    onOpenCodex: () -> Unit,
    onOpenOptions: () -> Unit
) {
    val settings = profile.settings
    val pc = settings.selectedClass
    val classBest = profile.bestPerClass[pc.name] ?: 0f

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        AbyssVoid.copy(alpha = 0.42f),
                        Color.Transparent,
                        AbyssVoid.copy(alpha = 0.25f),
                        AbyssVoid.copy(alpha = 0.88f)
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
        val isWide = maxWidth > maxHeight && maxWidth >= 600.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top subtle status ribbon leaving the Cathedral 3D view completely open
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BadgeChip(settings.arena.label.uppercase(), BellAmethystBright)
                    BadgeChip(settings.quality.label.uppercase(), EmberCopper)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (profile.bestTimeSec > 0f) {
                        BadgeChip("PB ${formatRunTime(profile.bestTimeSec)}", ShieldCyan)
                    }
                    if (settings.hdrEnabled) {
                        BadgeChip("HDR", EmberGold)
                    }
                }
            }

            // Asymmetric lower altar (portrait) OR left column altar (landscape)
            val deckModifier = if (isWide) {
                Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth(0.54f)
            } else {
                Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
            }

            Column(
                modifier = deckModifier,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Crest + monumental Ritual Gothic title
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GothicCrest(modifier = Modifier.size(54.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = if (isWide) 32.sp else 34.sp,
                                letterSpacing = 4.sp
                            ),
                            color = EmberGold
                        )
                        Text(
                            text = stringResource(R.string.subtitle_tagline).uppercase(),
                            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.2.sp),
                            color = BellAmethystBright.copy(alpha = 0.85f)
                        )
                    }
                }

                GothicDivider(color = EmberGold)

                // Ornamental Class Altar showing weapon micro-bars + class PB!
                GothicPanel(
                    topAccent = Color(pc.colorHex),
                    bottomAccent = EmberCopper,
                    contentPadding = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = pc.displayName.uppercase(),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = BoneText
                                )
                                Text(
                                    text = "ULT: ${pc.ultName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(pc.colorHex)
                                )
                            }
                            BadgeChip(
                                text = if (classBest > 0f) "PB ${formatRunTime(classBest)}" else "BRAK PB",
                                accent = if (classBest > 0f) EmberGold else AshText
                            )
                        }

                        // Weapon stat bars
                        val dmgFrac = ((pc.damage * pc.pelletCount) / 80f).coerceIn(0.2f, 1f)
                        val rofFrac = (1f - (pc.fireRate - 0.09f) / 0.36f).coerceIn(0.2f, 1f)
                        val shFrac = (pc.maxShield / 4f).coerceIn(0.2f, 1f)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GothicStatBar("OBR", dmgFrac, ThreatCrimson, Modifier.weight(1f))
                            GothicStatBar("TEMPO", rofFrac, EmberGold, Modifier.weight(1f))
                            GothicStatBar("TARCZA", shFrac, ShieldCyan, Modifier.weight(1f))
                        }

                        // Horizontal selector for all 7 classes
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(top = 2.dp)
                        ) {
                            items(PlayerClass.entries) { item ->
                                val sel = item == pc
                                val accent = Color(item.colorHex)
                                Surface(
                                    onClick = { onSelectClass(item) },
                                    color = if (sel) accent.copy(alpha = 0.24f) else ObsidianGlass,
                                    shape = RoundedCornerShape(4.dp),
                                    border = BorderStroke(
                                        width = if (sel) 1.5.dp else 1.dp,
                                        color = if (sel) accent else AshBorder
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("class_${item.name.lowercase()}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    ) {
                                        Text(
                                            text = item.displayName,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (sel) BoneText else AshText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Primary ritual CTA
                GothicRitualButton(
                    text = stringResource(R.string.menu_play),
                    tag = "play_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onPlay
                )

                // Secondary actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GothicSecondaryButton(
                        text = stringResource(R.string.menu_codex),
                        accent = BellAmethystBright,
                        tag = "codex_button",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenCodex
                    )
                    GothicSecondaryButton(
                        text = stringResource(R.string.menu_options),
                        accent = EmberCopper,
                        tag = "options_button",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenOptions
                    )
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
            .background(AbyssVoid.copy(alpha = 0.74f)),
        contentAlignment = Alignment.Center
    ) {
        GothicPanel(
            topAccent = BellAmethystBright,
            bottomAccent = EmberGold,
            contentPadding = 22.dp,
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 360.dp)
                .fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.pause_title),
                    style = MaterialTheme.typography.displayMedium.copy(letterSpacing = 3.sp),
                    color = EmberGold
                )
                GothicDivider()
                GothicRitualButton(
                    text = stringResource(R.string.pause_resume),
                    tag = "resume_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onResume
                )
                GothicSecondaryButton(
                    text = stringResource(R.string.pause_restart),
                    accent = EmberCopper,
                    tag = "pause_restart_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onRestart
                )
                GothicSecondaryButton(
                    text = stringResource(R.string.pause_menu),
                    accent = BellAmethystBright,
                    tag = "pause_menu_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onMenu
                )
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
            .background(AbyssVoid.copy(alpha = 0.80f))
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
                style = MaterialTheme.typography.displayMedium.copy(letterSpacing = 2.8.sp),
                color = if (isPact) BellAmethystBright else EmberGold,
                textAlign = TextAlign.Center
            )
            GothicDivider(color = if (isPact) BellAmethystBright else EmberGold)
            snap.choices.forEach { opt ->
                val accent = Color(opt.accentHex)
                GothicPanel(
                    topAccent = accent,
                    bottomAccent = if (isPact) BellAmethyst else EmberCopper,
                    contentPadding = 16.dp,
                    onClick = { onSelect(opt) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("choice_${opt.id}")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        BadgeChip(opt.branch, accent)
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
    val topCol = if (result.isNewPb) EmberGold else ThreatCrimson

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssVoid.copy(alpha = 0.84f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        GothicPanel(
            topAccent = topCol,
            bottomAccent = BellAmethystBright,
            contentPadding = 22.dp,
            modifier = Modifier
                .padding(20.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (result.isNewPb) stringResource(R.string.result_new_pb) else stringResource(R.string.result_title),
                    style = MaterialTheme.typography.displayMedium.copy(letterSpacing = 2.8.sp),
                    color = topCol
                )
                Text(
                    text = formatRunTime(result.timeSec),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = MaterialTheme.typography.labelLarge.fontFamily,
                        fontSize = 40.sp
                    ),
                    color = BoneText
                )
                BadgeChip(deltaText, if (result.isNewPb) EmberGold else AshText)
                GothicDivider(color = topCol)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ResultStat("FALA", "${result.waveReached}", EmberGold)
                    ResultStat("ZABÓJSTWA", "${result.kills}", BoneText)
                    ResultStat("ELITY", "${result.elitesKilled}", ThreatCrimson)
                    ResultStat("SERIA", "×${result.maxStreak}", BellAmethystBright)
                }
                Text(
                    text = "${result.playerClass.displayName}  ·  ${result.arena.label}  ·  SEED #${result.eliteSeed % 100000}",
                    style = MaterialTheme.typography.labelMedium,
                    color = AshText,
                    textAlign = TextAlign.Center
                )
                GothicRitualButton(
                    text = stringResource(R.string.result_rematch),
                    tag = "rematch_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onRematch
                )
                GothicSecondaryButton(
                    text = stringResource(R.string.pause_menu),
                    accent = BellAmethystBright,
                    tag = "result_menu_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onMenu
                )
            }
        }
    }
}

@Composable
private fun ResultStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = color)
        Text(label, style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp), color = AshText)
    }
}
