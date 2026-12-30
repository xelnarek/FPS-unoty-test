package com.example.ember.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MenuBook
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ember.game.GameInput
import com.example.ember.model.ChoiceKind
import com.example.ember.model.HudSnapshot
import com.example.ember.model.PlayerClass
import com.example.ember.model.RunResult
import com.example.ember.model.UpgradeOption
import com.example.ember.model.UserProfile
import com.example.ember.model.WeaponDef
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

private fun masteryRoman(level: Int): String = when (level) {
    1 -> "I"
    2 -> "II"
    3 -> "III"
    4 -> "IV"
    else -> "V"
}

@Composable
fun MainMenuOverlay(
    profile: UserProfile,
    input: GameInput,
    onSelectClass: (PlayerClass) -> Unit,
    onSelectWeapon: (Int) -> Unit,
    onSelectDifficulty: (com.example.ember.model.DifficultyTier) -> Unit = {},
    onPlay: () -> Unit,
    onPlayIntro: () -> Unit,
    onOpenCodex: () -> Unit,
    onOpenOptions: () -> Unit
) {
    val settings = profile.settings
    val pc = settings.selectedClass
    val activeWep = settings.effectiveWeapon()
    val classBest = profile.bestPerClass[pc.name] ?: 0f
    val masteryLv = profile.masteryLevel(pc)
    var showGuide by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        AbyssVoid.copy(alpha = 0.42f),
                        Color.Transparent,
                        AbyssVoid.copy(alpha = 0.24f),
                        AbyssVoid.copy(alpha = 0.90f)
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
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top subtle status ribbon leaving the Cathedral 3D view open
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BadgeChip(settings.arena.label.uppercase(), Color(settings.arena.accentHex))
                    BadgeChip("✦ ${profile.ashShards}", EmberGold)
                    if (isWide) {
                        BadgeChip(settings.quality.label.uppercase(), EmberCopper)
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (profile.bestTimeSec > 0f && isWide) {
                        BadgeChip("PB ${formatRunTime(profile.bestTimeSec)}", ShieldCyan)
                    }
                    Surface(
                        onClick = { showGuide = true },
                        color = ObsidianGlass,
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, EmberGold.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("guide_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MenuBook,
                                contentDescription = stringResource(R.string.menu_guide),
                                tint = EmberGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.menu_guide),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = EmberGold
                            )
                        }
                    }
                    Surface(
                        onClick = onPlayIntro,
                        color = ObsidianGlass,
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, BellAmethystBright.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("replay_intro_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Text(
                                text = "INTRO ▶",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                ),
                                color = BellAmethystBright
                            )
                        }
                    }
                }
            }

            // Build reusable Left (Title + Difficulty + Actions) & Right (Class + Weapon Altar) blocks
            val titleAndActions: @Composable (Modifier) -> Unit = { mod ->
                Column(
                    modifier = mod,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GothicCrest(modifier = Modifier.size(if (isWide) 44.dp else 48.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = if (isWide) 26.sp else 30.sp,
                                    letterSpacing = 3.6.sp
                                ),
                                color = EmberGold
                            )
                            Text(
                                text = stringResource(R.string.subtitle_tagline).uppercase(),
                                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.8.sp),
                                color = BellAmethystBright.copy(alpha = 0.88f)
                            )
                        }
                    }

                    GothicDivider(color = EmberGold)

                    // Quick Difficulty Selector Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        com.example.ember.model.DifficultyTier.entries.forEach { diff ->
                            val sel = settings.difficulty == diff
                            val dCol = Color(diff.colorHex)
                            Surface(
                                onClick = { onSelectDifficulty(diff) },
                                color = if (sel) dCol.copy(alpha = 0.24f) else ObsidianGlass,
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(if (sel) 1.5.dp else 1.dp, if (sel) dCol else AshBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("menu_diff_${diff.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                    Text(
                                        text = diff.title.uppercase(),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 10.sp,
                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (sel) dCol else BoneText.copy(alpha = 0.78f)
                                    )
                                }
                            }
                        }
                    }

                    GothicRitualButton(
                        text = stringResource(R.string.menu_play),
                        tag = "play_button",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onPlay
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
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

            val altarCard: @Composable (Modifier) -> Unit = { mod ->
                GothicPanel(
                    topAccent = Color(pc.colorHex),
                    bottomAccent = Color(activeWep.colorHex),
                    contentPadding = 0.dp,
                    modifier = mod
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        EmberArtImage(
                            resId = EmberArt.menuAltar,
                            contentDescription = "Relikwiarz Ołtarza",
                            alpha = 0.14f,
                            modifier = Modifier.matchParentSize()
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Generated dark-fantasy class portrait
                                EmberArtImage(
                                    resId = EmberArt.classPortrait(pc),
                                    contentDescription = pc.displayName,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .border(1.5.dp, Color(pc.colorHex), RoundedCornerShape(6.dp))
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = pc.displayName.uppercase(),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = BoneText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        BadgeChip("MISTRZ. ${masteryRoman(masteryLv)}", BellAmethystBright)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "ULT: ${pc.ultName}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color(pc.colorHex),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        BadgeChip(
                                            text = if (classBest > 0f) formatRunTime(classBest) else "BRAK PB",
                                            accent = if (classBest > 0f) EmberGold else AshText
                                        )
                                    }
                                    Text(
                                        text = "◆ ${pc.passiveTitle}: ${pc.passiveDesc}",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 10.5.sp,
                                            lineHeight = 13.sp
                                        ),
                                        color = BoneText.copy(alpha = 0.86f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Active Weapon & Alt-Fire highlight
                            Surface(
                                color = ObsidianGlass.copy(alpha = 0.82f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, Color(activeWep.colorHex).copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "BROŃ: ${activeWep.title.uppercase()}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color(activeWep.colorHex),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "ALT: ${activeWep.altFireName}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.5.sp),
                                            color = EmberGold
                                        )
                                    }
                                    Text(
                                        text = activeWep.altFireDesc,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.5.sp, lineHeight = 13.sp),
                                        color = AshText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Weapon & Shield stat bars
                            val dmgFrac = ((activeWep.damage * activeWep.pelletCount) / 85f).coerceIn(0.2f, 1f)
                            val rofFrac = (1f - (activeWep.fireRate - 0.085f) / 0.36f).coerceIn(0.2f, 1f)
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
                                contentPadding = PaddingValues(top = 1.dp)
                            ) {
                                items(PlayerClass.entries) { item ->
                                    val sel = item == pc
                                    val accent = Color(item.colorHex)
                                    Surface(
                                        onClick = { onSelectClass(item) },
                                        color = if (sel) accent.copy(alpha = 0.26f) else ObsidianGlass,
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
                                            modifier = Modifier.padding(horizontal = 11.dp)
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

                            // Horizontal selector for Weapon Loadout (Class Default or any of the 7 Weapons)
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                item {
                                    val isDefault = settings.selectedWeaponId !in 0 until WeaponDef.entries.size
                                    Surface(
                                        onClick = { onSelectWeapon(-1) },
                                        color = if (isDefault) EmberGold.copy(alpha = 0.22f) else ObsidianGlass,
                                        shape = RoundedCornerShape(4.dp),
                                        border = BorderStroke(1.dp, if (isDefault) EmberGold else AshBorder),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("weapon_default")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp)
                                        ) {
                                            Text(
                                                text = "BROŃ KLASY",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = if (isDefault) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (isDefault) EmberGold else AshText
                                            )
                                        }
                                    }
                                }
                                items(WeaponDef.entries) { wep ->
                                    val sel = settings.selectedWeaponId == wep.id
                                    val wCol = Color(wep.colorHex)
                                    Surface(
                                        onClick = { onSelectWeapon(wep.id) },
                                        color = if (sel) wCol.copy(alpha = 0.24f) else ObsidianGlass,
                                        shape = RoundedCornerShape(4.dp),
                                        border = BorderStroke(1.dp, if (sel) wCol else AshBorder),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("weapon_${wep.id}")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp)
                                        ) {
                                            Text(
                                                text = wep.title,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontSize = 10.sp,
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
                }
            }

            if (isWide) {
                // Landscape 2-column altar leaving the center 3D Cathedral dramatic & open
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    titleAndActions(
                        Modifier
                            .widthIn(max = 310.dp)
                            .fillMaxWidth(0.38f)
                            .verticalScroll(rememberScrollState())
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    altarCard(
                        Modifier
                            .widthIn(max = 420.dp)
                            .fillMaxWidth(0.50f)
                            .verticalScroll(rememberScrollState())
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    altarCard(Modifier.fillMaxWidth())
                    titleAndActions(Modifier.fillMaxWidth())
                }
            }
        }

        if (showGuide) {
            InstructionsDialogOverlay(onClose = { showGuide = false })
        }
    }
}

@Composable
private fun InstructionsDialogOverlay(onClose: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssVoid.copy(alpha = 0.88f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        GothicPanel(
            topAccent = EmberGold,
            bottomAccent = BellAmethystBright,
            contentPadding = 18.dp,
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "KSIĘGA INSTRUKCJI",
                        style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 2.2.sp),
                        color = EmberGold
                    )
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("guide_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = EmberGold
                        )
                    }
                }
                GothicDivider(color = EmberGold)

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GuideSection(
                        title = "1. STEROWANIE NA TELEFONIE",
                        accent = ShieldCyan,
                        body = "• Lewy drążek: ruch i uniki.\n" +
                            "• Ekran / przycisk OGIEŃ: przeciągnij palcem, aby celować jednocześnie strzelając.\n" +
                            "• Przycisk ALT: unikalny alternatywny strzał wybranej broni.\n" +
                            "• AUTO-OGIEŃ: opcjonalny przycisk w górnym rogu automatycznie strzela, gdy celownik mija wroga.\n" +
                            "• ŻYROSKOP: włącz w Opcjach → Gra, aby precyzyjnie docelowywać ruchem telefonu."
                    )
                    GuideSection(
                        title = "2. STEROWANIE NA WINDOWS / PC",
                        accent = EmberGold,
                        body = "• W A S D / Strzałki: ruch i skręt.\n" +
                            "• Mysz: rozglądanie 360°.\n" +
                            "• LPM: strzał główny  |  PPM / C / V: Alt-Ogień.\n" +
                            "• SHIFT: Zryw  |  SPACJA: Podwójny / Potrójny Skok.\n" +
                            "• Q: Dzwon (parowanie)  |  E / R: ULT  |  F: Auto-Ogień  |  P / ESC: Pauza."
                    )
                    GuideSection(
                        title = "3. ZAAWANSOWANE MECHANIKI WALKI",
                        accent = ThreatCrimson,
                        body = "• IDEALNY ZRYW: Zryw tuż przed szarżą lub pociskiem uruchamia spowolnienie czasu i ładuje +25% ULT.\n" +
                            "• PAROWANIE I ZESTRZELIWUJĄCE KULE: Uderz w Dzwon (Q), by odbić pociski, lub zestrzeliwuj wielkie kule bossów dla +2% ULT.\n" +
                            "• SIGILE I TELEGRY: Paski HP elit i bossów pojawiają się, gdy wróg jest ranny lub na celowniku. Rosnący pierścień i rozbłysk rdzenia sygnalizują atak!\n" +
                            "• KONTRAKTY FALI: Wypełniaj mini-cele każdej fali, aby zdobyć +12 Odłamków Popiołu, tarczę i XP."
                    )
                    GuideSection(
                        title = "4. ROGUELIKE, ARTEFAKTY I MINI-BOSSY",
                        accent = BellAmethystBright,
                        body = "• 7 BRONI I 7 KLAS: Możesz dowolnie łączyć klasę z wybraną bronią oraz poziomem trudności (Łagodny / Normalny / Otchłań).\n" +
                            "• ARTEFAKTY I OŁTARZE: Co kilka fal na arenie pojawiają się Kapliczki. Zbieraj Artefakty po Mini-Bossach (Herold, Matka Pająków, Arcyinkwizytor) i Archonie.\n" +
                            "• PRZELOSOWANIE I RZADKOŚĆ: Używaj PRZELOSUJ, by szukać Epickich i Przeklętych kart oraz Synergii. Każde 2 ewolucje wzmacniają broń (I–IV).\n" +
                            "• BESTIARIUSZ (13 STWORZEŃ): Zabójstwa trwale odblokowują progi bonusów i Odłamki Popiołu."
                    )
                }

                GothicRitualButton(
                    text = "POWRÓT DO MENU",
                    tag = "guide_done_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onClose
                )
            }
        }
    }
}

@Composable
private fun GuideSection(title: String, accent: Color, body: String) {
    Surface(
        color = ObsidianGlass,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, lineHeight = 16.sp),
                color = BoneText.copy(alpha = 0.90f)
            )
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
    onSelect: (UpgradeOption) -> Unit,
    onReroll: () -> Unit = {}
) {
    val firstKind = snap.choices.firstOrNull()?.kind ?: ChoiceKind.EVOLUTION
    val headerTitle = when (firstKind) {
        ChoiceKind.SYNERGY -> "PRZEBUDŹ SYNERGIĘ"
        ChoiceKind.PACT -> "WYBIERZ PAKT"
        ChoiceKind.ARTIFACT -> "WYBIERZ ARTEFAKT"
        ChoiceKind.EVOLUTION -> "EWOLUCJA BRONI"
    }
    val headerColor = when (firstKind) {
        ChoiceKind.SYNERGY -> ShieldCyan
        ChoiceKind.PACT -> BellAmethystBright
        ChoiceKind.ARTIFACT -> EmberGold
        ChoiceKind.EVOLUTION -> EmberGold
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssVoid.copy(alpha = 0.84f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = headerTitle,
                style = MaterialTheme.typography.displayMedium.copy(letterSpacing = 2.8.sp),
                color = headerColor,
                textAlign = TextAlign.Center
            )
            GothicDivider(color = headerColor)
            snap.choices.forEach { opt ->
                val accent = Color(opt.accentHex)
                val botAccent = when (opt.kind) {
                    ChoiceKind.SYNERGY -> ShieldCyan
                    ChoiceKind.PACT -> BellAmethyst
                    ChoiceKind.ARTIFACT -> EmberGold
                    ChoiceKind.EVOLUTION -> EmberCopper
                }
                GothicPanel(
                    topAccent = accent,
                    bottomAccent = botAccent,
                    contentPadding = 16.dp,
                    onClick = { onSelect(opt) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("choice_${opt.id}")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BadgeChip(opt.branch, accent)
                            BadgeChip(opt.rarity.label, Color(opt.rarity.accentHex))
                        }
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

            GothicSecondaryButton(
                text = if (snap.rerollsRemaining > 0) "PRZELOSUJ (${snap.rerollsRemaining})" else "BRAK PRZELOSOWAŃ",
                accent = ShieldCyan,
                tag = "reroll_button",
                enabled = snap.rerollsRemaining > 0,
                modifier = Modifier.fillMaxWidth(),
                onClick = onReroll
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
            .background(AbyssVoid.copy(alpha = 0.86f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        EmberArtImage(
            resId = EmberArt.menuAltar,
            contentDescription = "Tło relikwiarza",
            alpha = 0.22f,
            scale = 1.05f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        listOf(AbyssVoid.copy(alpha = 0.45f), AbyssVoid.copy(alpha = 0.90f))
                    )
                )
        )

        GothicPanel(
            topAccent = topCol,
            bottomAccent = BellAmethystBright,
            contentPadding = 20.dp,
            modifier = Modifier
                .padding(18.dp)
                .widthIn(max = 430.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (result.isNewPb) stringResource(R.string.result_new_pb) else stringResource(R.string.result_title),
                    style = MaterialTheme.typography.displayMedium.copy(letterSpacing = 2.6.sp),
                    color = topCol,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = formatRunTime(result.timeSec),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = MaterialTheme.typography.labelLarge.fontFamily,
                        fontSize = 38.sp
                    ),
                    color = BoneText
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BadgeChip(deltaText, if (result.isNewPb) EmberGold else AshText)
                    BadgeChip("+${result.ashShardsEarned} ✦ POPIOŁU", BellAmethystBright)
                    if (result.difficultyTitle.isNotBlank()) {
                        BadgeChip(result.difficultyTitle.uppercase(), EmberCopper)
                    }
                    if (result.contractsCompleted > 0) {
                        BadgeChip("KONTRAKTY: ${result.contractsCompleted}", ShieldCyan)
                    }
                }

                if (result.newBestiaryTiers.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        result.newBestiaryTiers.take(3).forEach { tierLabel ->
                            BadgeChip("BESTIARIUSZ: $tierLabel", EmberGold)
                        }
                    }
                }

                if (result.artifactsCollected.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        result.artifactsCollected.take(4).forEach { artName ->
                            BadgeChip("❖ $artName", ShieldCyan)
                        }
                    }
                }

                GothicDivider(color = topCol)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ResultStat("FALA", "${result.waveReached}", EmberGold)
                    ResultStat("ZABÓJSTWA", "${result.kills}", BoneText)
                    ResultStat("BOSSY", "${result.bossesKilled}", ThreatCrimson)
                    ResultStat("ELITY", "${result.elitesKilled}", EmberCopper)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ResultStat("SERIA", "×${result.maxStreak}", BellAmethystBright)
                    ResultStat("ID. ZRYW", "${result.perfectDashes}", ShieldCyan)
                    ResultStat("PAROW.", "${result.parries}", EmberGold)
                    ResultStat("TEMPO", "${"%.2f".format(result.maxTempo)}×", ThreatCrimson)
                }

                val wepPart = if (result.weaponUsed.isNotBlank()) "  ·  ${result.weaponUsed}" else ""
                Text(
                    text = "${result.playerClass.displayName}$wepPart  ·  ${result.arena.label}  ·  SEED #${result.eliteSeed % 100000}",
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
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = color)
        Text(label, style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp), color = AshText)
    }
}
