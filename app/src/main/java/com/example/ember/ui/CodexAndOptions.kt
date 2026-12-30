package com.example.ember.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.HdrOn
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ember.game.GameInput
import com.example.ember.model.ArenaType
import com.example.ember.model.EnemyKind
import com.example.ember.model.FpsCap
import com.example.ember.model.GameSettings
import com.example.ember.model.MetaUpgrade
import com.example.ember.model.PlayerClass
import com.example.ember.model.QualityPreset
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
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ShieldCyan
import com.example.ui.theme.ThreatCrimson

private fun arenaArt(arena: ArenaType): Int = when (arena) {
    ArenaType.OPEN_ABYSS -> EmberArt.introEclipse
    ArenaType.CATHEDRAL -> EmberArt.arenaCathedral
    ArenaType.ECLIPSE_ALTAR -> EmberArt.bossLeviathan
}

private fun romanLevel(level: Int): String = when (level) {
    1 -> "I"
    2 -> "II"
    3 -> "III"
    4 -> "IV"
    else -> "V"
}

@Composable
fun Codex3DOverlay(
    selectedKind: EnemyKind,
    profile: UserProfile,
    input: GameInput,
    onSelectKind: (EnemyKind) -> Unit,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    input.codexDragYaw += dragAmount.x
                    input.codexDragPitch += dragAmount.y
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .background(ObsidianGlass, RoundedCornerShape(6.dp))
                        .testTag("codex_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = EmberGold
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.menu_codex),
                        style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 2.4.sp),
                        color = EmberGold
                    )
                    Text(
                        text = stringResource(R.string.codex_hint),
                        style = MaterialTheme.typography.labelMedium,
                        color = BellAmethystBright.copy(alpha = 0.85f)
                    )
                }
            }

            // Bottom gothic sheet keeping upper area fully clear for rotating 3D enemy pedestal
            var filterIdx by remember { mutableIntStateOf(0) }
            val filteredEntries = remember(filterIdx) {
                when (filterIdx) {
                    1 -> EnemyKind.entries.filter { !it.isMiniBoss && !it.isBoss }
                    2 -> EnemyKind.entries.filter { it.isMiniBoss }
                    3 -> EnemyKind.entries.filter { it.isBoss }
                    else -> EnemyKind.entries.toList()
                }
            }
            val topAccent = when {
                selectedKind.isBoss -> ThreatCrimson
                selectedKind.isMiniBoss -> EmberGold
                else -> BellAmethystBright
            }
            val bottomAccent = when {
                selectedKind.isBoss -> EmberGold
                selectedKind.isMiniBoss -> ThreatCrimson
                else -> EmberCopper
            }

            GothicPanel(
                topAccent = topAccent,
                bottomAccent = bottomAccent,
                contentPadding = 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Category filter chips over all 13 bestiary entries
                    val filterLabels = listOf(
                        "WSZYSCY (${EnemyKind.entries.size})",
                        "ZWYKLI (9)",
                        "MINI-BOSSY (3)",
                        "BOSS (1)"
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filterLabels.size) { idx ->
                            val active = filterIdx == idx
                            Surface(
                                onClick = {
                                    filterIdx = idx
                                    val first = when (idx) {
                                        1 -> EnemyKind.entries.first { !it.isMiniBoss && !it.isBoss }
                                        2 -> EnemyKind.entries.first { it.isMiniBoss }
                                        3 -> EnemyKind.entries.first { it.isBoss }
                                        else -> selectedKind
                                    }
                                    if (!when (idx) {
                                            1 -> !selectedKind.isMiniBoss && !selectedKind.isBoss
                                            2 -> selectedKind.isMiniBoss
                                            3 -> selectedKind.isBoss
                                            else -> true
                                        }
                                    ) {
                                        onSelectKind(first)
                                    }
                                },
                                color = if (active) EmberGold.copy(alpha = 0.22f) else ObsidianSurface,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, if (active) EmberGold else AshBorder),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("codex_filter_$idx")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                ) {
                                    Text(
                                        text = filterLabels[idx],
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 10.sp,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (active) EmberGold else AshText
                                    )
                                }
                            }
                        }
                    }

                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredEntries) { k ->
                            val sel = k == selectedKind
                            val borderCol = when {
                                sel && k.isBoss -> ThreatCrimson
                                sel && k.isMiniBoss -> EmberGold
                                sel -> EmberGold
                                k.isBoss -> ThreatCrimson.copy(alpha = 0.55f)
                                k.isMiniBoss -> EmberCopper.copy(alpha = 0.60f)
                                else -> AshBorder
                            }
                            Surface(
                                onClick = { onSelectKind(k) },
                                color = if (sel) {
                                    when {
                                        k.isBoss -> ThreatCrimson.copy(alpha = 0.28f)
                                        k.isMiniBoss -> EmberCopper.copy(alpha = 0.28f)
                                        else -> BellAmethyst.copy(alpha = 0.28f)
                                    }
                                } else {
                                    ObsidianSurface
                                },
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, borderCol),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("codex_${k.name.lowercase()}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    val prefix = when {
                                        k.isBoss -> "★ "
                                        k.isMiniBoss -> "◈ "
                                        else -> ""
                                    }
                                    Text(
                                        text = "$prefix${k.title.uppercase()}",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = when {
                                            sel -> EmberGold
                                            k.isBoss -> ThreatCrimson
                                            k.isMiniBoss -> EmberCopper
                                            else -> BoneText
                                        }
                                    )
                                }
                            }
                        }
                    }

                    GothicDivider(color = topAccent)

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (selectedKind.isBoss || selectedKind.isMiniBoss) {
                            EmberArtImage(
                                resId = if (selectedKind.isBoss) EmberArt.bossLeviathan else EmberArt.introEclipse,
                                contentDescription = selectedKind.subtitle,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = selectedKind.subtitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (selectedKind.isBoss || selectedKind.isMiniBoss) EmberGold else BoneText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    when {
                                        selectedKind.isBoss -> BadgeChip("BOSS", ThreatCrimson)
                                        selectedKind.isMiniBoss -> BadgeChip("MINI-BOSS", EmberCopper)
                                        else -> BadgeChip(selectedKind.categoryLabel, BellAmethystBright)
                                    }
                                    BadgeChip("HP ${selectedKind.baseHp.toInt()} · R ${selectedKind.radius}", ThreatCrimson)
                                }
                            }
                            Text(selectedKind.threatDesc, style = MaterialTheme.typography.bodyMedium, color = AshText)
                        }
                    }
                    Text(
                        text = "Kontra: ${selectedKind.counterDesc}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ShieldCyan
                    )

                    val bKills = profile.bestiaryCount(selectedKind)
                    val bTier = profile.bestiaryTier(selectedKind)
                    val bNext = profile.bestiaryNextTarget(selectedKind)
                    val bFrac = if (bTier >= 3) 1f else (bKills.toFloat() / bNext.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    val bBadge = when (bTier) {
                        1 -> "PRÓG I"
                        2 -> "PRÓG II"
                        3 -> "PRÓG III · MAKS."
                        else -> "NIEODKRYTY"
                    }
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, if (bTier > 0) EmberGold.copy(alpha = 0.72f) else AshBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "BESTIARIUSZ · $bKills / $bNext",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (bTier > 0) EmberGold else BoneText
                                )
                                BadgeChip(bBadge, if (bTier > 0) EmberGold else AshText)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(3.dp))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(bFrac)
                                        .background(
                                            Brush.horizontalGradient(listOf(ThreatCrimson, EmberCopper, EmberGold)),
                                            RoundedCornerShape(3.dp)
                                        )
                                )
                            }
                            Text(
                                text = selectedKind.bestiaryBonusLabel(bTier),
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                                color = if (bTier > 0) EmberGold else AshText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OptionsOverlay(
    profile: UserProfile,
    hasGyro: Boolean,
    checksum: String,
    hasBackup: Boolean,
    onUpdateSettings: (GameSettings) -> Unit,
    onAutoDetect: () -> String,
    onPurchaseMeta: (MetaUpgrade) -> Result<Unit>,
    onExportEmber1: () -> String,
    onImportEmber1: (String) -> Result<Unit>,
    onRestoreBackup: () -> Result<Unit>,
    onBack: () -> Unit
) {
    val settings = profile.settings
    var tab by remember { mutableIntStateOf(0) }
    var importText by remember { mutableStateOf("") }
    var statusMsg by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xEE0B0816),
                        AbyssVoid.copy(alpha = 0.94f),
                        Color(0xF509080F)
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .align(Alignment.Center)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .background(ObsidianSurface, RoundedCornerShape(6.dp))
                            .testTag("options_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = EmberGold
                        )
                    }
                    Text(
                        text = stringResource(R.string.menu_options),
                        style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 2.4.sp),
                        color = EmberGold
                    )
                }
                BadgeChip("✦ ${profile.ashShards}", EmberGold)
            }

            GothicDivider(color = EmberGold)

            // Ornamental 5-Tab Bar including Ash Altar meta-progression
            val tabs = listOf(
                stringResource(R.string.opt_tab_graphics),
                "GRA",
                stringResource(R.string.opt_tab_audio),
                "OŁTARZ",
                stringResource(R.string.opt_tab_profile)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tabs.forEachIndexed { idx, title ->
                    val sel = tab == idx
                    Surface(
                        onClick = { tab = idx },
                        color = if (sel) BellAmethyst.copy(alpha = 0.28f) else ObsidianSurface,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(
                            width = if (sel) 1.5.dp else 1.dp,
                            color = if (sel) EmberGold else if (idx == 3) BellAmethyst.copy(alpha = 0.55f) else AshBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("opt_tab_$idx")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 2.dp)) {
                            Text(
                                text = title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (sel) EmberGold else if (idx == 3) BellAmethystBright else AshText
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (tab) {
                    0 -> {
                        SectionLabel(stringResource(R.string.opt_quality))
                        val presets = QualityPreset.entries
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (row in 0..1) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    for (col in 0..1) {
                                        val p = presets[row * 2 + col]
                                        PresetSummaryCard(
                                            preset = p,
                                            selected = settings.quality == p,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("quality_${p.name.lowercase()}"),
                                            onClick = { onUpdateSettings(settings.copy(quality = p)) }
                                        )
                                    }
                                }
                            }
                        }

                        GothicPanel(
                            topAccent = ShieldCyan,
                            bottomAccent = BellAmethyst,
                            contentPadding = 12.dp,
                            onClick = { statusMsg = onAutoDetect() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hw_detect_button")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Outlined.Memory, contentDescription = null, tint = ShieldCyan, modifier = Modifier.size(22.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.opt_hw_detect),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ShieldCyan
                                    )
                                    Text(
                                        text = profile.hardwareNote,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = AshText
                                    )
                                }
                            }
                        }

                        SectionLabel(stringResource(R.string.opt_arena))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ArenaType.entries.forEach { a ->
                                val sel = settings.arena == a
                                val accent = Color(a.accentHex)
                                GothicPanel(
                                    topAccent = if (sel) accent else AshBorder,
                                    bottomAccent = if (sel) EmberGold else AshBorder,
                                    contentPadding = 8.dp,
                                    onClick = { onUpdateSettings(settings.copy(arena = a)) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("arena_${a.name.lowercase()}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        EmberArtImage(
                                            resId = arenaArt(a),
                                            contentDescription = a.label,
                                            alpha = if (sel) 1f else 0.72f,
                                            modifier = Modifier
                                                .width(84.dp)
                                                .height(52.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                        )
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = a.label.uppercase(),
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = if (sel) EmberGold else BoneText
                                                )
                                                if (sel) {
                                                    BadgeChip("AKTYWNA", accent)
                                                }
                                            }
                                            Text(
                                                text = a.subtitle,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp, lineHeight = 14.sp),
                                                color = AshText,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        SectionLabel(stringResource(R.string.opt_fps_limit))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            FpsCap.entries.forEach { cap ->
                                OptionChip(
                                    label = cap.label,
                                    selected = settings.fpsCap == cap,
                                    modifier = Modifier.weight(1f).testTag("fps_${cap.label.lowercase()}"),
                                    onClick = { onUpdateSettings(settings.copy(fpsCap = cap)) }
                                )
                            }
                        }

                        IconToggleRow(Icons.Outlined.HdrOn, stringResource(R.string.opt_hdr), settings.hdrEnabled, "toggle_hdr") {
                            onUpdateSettings(settings.copy(hdrEnabled = it))
                        }
                        IconToggleRow(
                            Icons.Outlined.DisplaySettings,
                            if (settings.autoResolution) "${stringResource(R.string.opt_res_scale)}: AUTO" else "${stringResource(R.string.opt_res_scale)}: NATYWNA",
                            settings.autoResolution,
                            "toggle_auto_res"
                        ) {
                            onUpdateSettings(settings.copy(autoResolution = it))
                        }
                        IconToggleRow(Icons.Outlined.Contrast, stringResource(R.string.opt_grayscale), settings.grayscaleDebug, "toggle_grayscale") {
                            onUpdateSettings(settings.copy(grayscaleDebug = it))
                        }
                    }

                    1 -> {
                        SectionLabel("POZIOM TRUDNOŚCI")
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            com.example.ember.model.DifficultyTier.entries.forEach { diff ->
                                val sel = settings.difficulty == diff
                                val dCol = Color(diff.colorHex)
                                Surface(
                                    onClick = { onUpdateSettings(settings.copy(difficulty = diff)) },
                                    color = if (sel) dCol.copy(alpha = 0.22f) else ObsidianSurface,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(if (sel) 1.5.dp else 1.dp, if (sel) dCol else AshBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("opt_diff_${diff.name.lowercase()}")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                        Text(
                                            text = diff.title.uppercase(),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 10.sp
                                            ),
                                            color = if (sel) dCol else BoneText.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = settings.difficulty.subtitle,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                            color = AshText
                        )

                        IconToggleRow(Icons.Outlined.Vibration, stringResource(R.string.opt_reduced_shake), settings.reducedShake, "toggle_shake") {
                            onUpdateSettings(settings.copy(reducedShake = it))
                        }
                        IconToggleRow(Icons.Outlined.CenterFocusStrong, stringResource(R.string.opt_aim_assist), settings.aimAssist, "toggle_aim_assist") {
                            onUpdateSettings(settings.copy(aimAssist = it))
                        }
                        IconToggleRow(Icons.Outlined.TrackChanges, "Auto-ogień (celownik automatyczny)", settings.autoFire, "toggle_autofire") {
                            onUpdateSettings(settings.copy(autoFire = it))
                        }
                        IconToggleRow(Icons.Outlined.TrackChanges, stringResource(R.string.opt_threat_arc), settings.threatArc, "toggle_threat_arc") {
                            onUpdateSettings(settings.copy(threatArc = it))
                        }
                        GothicPanel(topAccent = EmberGold, bottomAccent = EmberCopper, contentPadding = 14.dp) {
                            Column {
                                SectionLabel("KĄT WIDZENIA (FOV): ${settings.baseFovDeg.toInt()}°")
                                Slider(
                                    value = settings.baseFovDeg,
                                    onValueChange = { onUpdateSettings(settings.copy(baseFovDeg = it)) },
                                    valueRange = 88f..120f,
                                    modifier = Modifier.testTag("slider_fov"),
                                    colors = SliderDefaults.colors(thumbColor = EmberGold, activeTrackColor = EmberCopper)
                                )
                            }
                        }
                        GothicPanel(topAccent = EmberCopper, bottomAccent = BellAmethyst, contentPadding = 14.dp) {
                            Column {
                                SectionLabel("${stringResource(R.string.opt_sensitivity)}: ${"%.2f".format(settings.sensitivity)}×")
                                Slider(
                                    value = settings.sensitivity,
                                    onValueChange = { onUpdateSettings(settings.copy(sensitivity = it)) },
                                    valueRange = 0.4f..2.2f,
                                    colors = SliderDefaults.colors(thumbColor = EmberGold, activeTrackColor = EmberCopper)
                                )
                            }
                        }

                        IconToggleRow(
                            icon = Icons.Outlined.ScreenRotation,
                            label = if (hasGyro) "Celowanie żyroskopem" else "Celowanie żyroskopem (Brak żyroskopu w urządzeniu)",
                            checked = hasGyro && settings.gyroEnabled,
                            tag = "toggle_gyro",
                            enabled = hasGyro
                        ) {
                            if (hasGyro) onUpdateSettings(settings.copy(gyroEnabled = it))
                        }

                        if (hasGyro && settings.gyroEnabled) {
                            GothicPanel(topAccent = ShieldCyan, bottomAccent = EmberGold, contentPadding = 14.dp) {
                                Column {
                                    SectionLabel("CZUŁOŚĆ ŻYROSKOPU: ${"%.2f".format(settings.gyroSensitivity)}×")
                                    Slider(
                                        value = settings.gyroSensitivity,
                                        onValueChange = { onUpdateSettings(settings.copy(gyroSensitivity = it)) },
                                        valueRange = 0.35f..2.2f,
                                        colors = SliderDefaults.colors(thumbColor = ShieldCyan, activeTrackColor = EmberGold)
                                    )
                                }
                            }
                        }
                    }

                    2 -> {
                        IconToggleRow(
                            Icons.Outlined.RecordVoiceOver,
                            "${stringResource(R.string.opt_voices)} (napisy zawsze widoczne)",
                            settings.cathedralVoices,
                            "toggle_voices"
                        ) {
                            onUpdateSettings(settings.copy(cathedralVoices = it))
                        }
                        IconToggleRow(
                            Icons.Outlined.RecordVoiceOver,
                            "Narrator (polski głos TTS offline)",
                            settings.narratorEnabled,
                            "toggle_narrator"
                        ) {
                            onUpdateSettings(settings.copy(narratorEnabled = it))
                        }
                        GothicPanel(topAccent = EmberGold, bottomAccent = EmberCopper, contentPadding = 14.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SectionLabel("${stringResource(R.string.opt_sfx_vol)}: ${(settings.sfxVolume * 100).toInt()}%")
                                Slider(
                                    value = settings.sfxVolume,
                                    onValueChange = { onUpdateSettings(settings.copy(sfxVolume = it)) },
                                    valueRange = 0f..1f,
                                    colors = SliderDefaults.colors(thumbColor = EmberGold, activeTrackColor = EmberCopper)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = BellAmethystBright, modifier = Modifier.size(18.dp))
                                    SectionLabel("${stringResource(R.string.opt_drone_vol)}: ${(settings.droneVolume * 100).toInt()}%")
                                }
                                Slider(
                                    value = settings.droneVolume,
                                    onValueChange = { onUpdateSettings(settings.copy(droneVolume = it)) },
                                    valueRange = 0f..1f,
                                    colors = SliderDefaults.colors(thumbColor = BellAmethystBright, activeTrackColor = BellAmethyst)
                                )
                            }
                        }
                    }

                    3 -> {
                        // Ash Altar permanent meta-progression tab
                        GothicPanel(topAccent = BellAmethystBright, bottomAccent = EmberGold, contentPadding = 14.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    SectionLabel("OŁTARZ POPIOŁU")
                                    Text(
                                        text = "Stałe błogosławieństwa dla wszystkich 7 klas. Zdobywaj odłamki za fale, elity i bossy.",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                                        color = AshText
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                BadgeChip("✦ ${profile.ashShards}", EmberGold)
                            }
                        }

                        MetaUpgrade.entries.forEach { u ->
                            val rank = profile.metaRank(u)
                            val maxed = rank >= u.maxRank
                            val cost = u.baseCost + rank * u.costStep
                            val canBuy = !maxed && profile.ashShards >= cost
                            val accent = Color(u.accentHex)
                            val frac = rank.toFloat() / u.maxRank.toFloat()

                            GothicPanel(
                                topAccent = if (maxed) EmberGold else accent,
                                bottomAccent = if (canBuy) EmberGold else AshBorder,
                                contentPadding = 12.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = u.title.uppercase(),
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = BoneText
                                            )
                                            Text(
                                                text = "$rank / ${u.maxRank}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = accent
                                            )
                                        }
                                        Text(
                                            text = u.desc,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                                            color = AshText
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(3.dp))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxHeight()
                                                    .fillMaxWidth(frac.coerceIn(0f, 1f))
                                                    .background(
                                                        Brush.horizontalGradient(listOf(accent.copy(alpha = 0.7f), accent)),
                                                        RoundedCornerShape(3.dp)
                                                    )
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = {
                                            statusMsg = onPurchaseMeta(u).fold(
                                                onSuccess = { "Ulepszono: ${u.title} (poz. ${rank + 1}/${u.maxRank})." },
                                                onFailure = { it.message ?: "Nie można ulepszyć." }
                                            )
                                        },
                                        enabled = canBuy,
                                        color = if (maxed) {
                                            EmberGold.copy(alpha = 0.18f)
                                        } else if (canBuy) {
                                            accent.copy(alpha = 0.28f)
                                        } else {
                                            ObsidianSurface
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = if (maxed) EmberGold else if (canBuy) accent else AshBorder
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .widthIn(min = 82.dp)
                                            .testTag("meta_${u.name.lowercase()}")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp)
                                        ) {
                                            Text(
                                                text = if (maxed) "MAKS." else "✦ $cost",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = if (maxed) EmberGold else if (canBuy) BoneText else AshText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    4 -> {
                        // Overall records banner
                        GothicPanel(topAccent = EmberGold, bottomAccent = BellAmethystBright, contentPadding = 14.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionLabel("KRONIKA REKORDÓW")
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    ProfileMetric("REKORD PB", formatRunTime(profile.bestTimeSec), EmberGold)
                                    ProfileMetric("ZABÓJSTWA", "${profile.bestKills}", BoneText)
                                    ProfileMetric("BOSSY", "${profile.bossesSlain}", ThreatCrimson)
                                    ProfileMetric("SERIA", "×${profile.bestStreak}", BellAmethystBright)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                    ProfileMetric("BIEGI", "${profile.totalRuns}", ShieldCyan)
                                    ProfileMetric("ODŁAMKI", "✦ ${profile.ashShards}", EmberGold)
                                }
                            }
                        }

                        // Per-class records, mastery level & progress bars for all 7 classes
                        GothicPanel(topAccent = BellAmethystBright, bottomAccent = EmberCopper, contentPadding = 14.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SectionLabel("POSTĘP, MISTRZOSTWO I REKORDY KLAS")
                                val maxTime = profile.bestTimeSec.coerceAtLeast(30f)
                                PlayerClass.entries.forEach { pc ->
                                    val best = profile.bestPerClass[pc.name] ?: 0f
                                    val frac = (best / maxTime).coerceIn(0f, 1f)
                                    val masteryLv = profile.masteryLevel(pc)
                                    val masteryXp = profile.masteryXp(pc)
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${pc.displayName}  ·  Poz. ${romanLevel(masteryLv)} ($masteryXp XP)",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Medium,
                                                    fontSize = 12.sp
                                                ),
                                                color = BoneText
                                            )
                                            Text(
                                                text = if (best > 0f) formatRunTime(best) else "—",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (best > 0f) Color(pc.colorHex) else AshText
                                            )
                                        }
                                        GothicStatBar("", frac, Color(pc.colorHex))
                                    }
                                }
                            }
                        }

                        // EMBER1. Export / Import card
                        GothicPanel(topAccent = ShieldCyan, bottomAccent = EmberCopper, contentPadding = 14.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SectionLabel("ZAPIS PRZENOŚNY EMBER1.")
                                    BadgeChip("SHA #$checksum", ShieldCyan)
                                }
                                GothicRitualButton(
                                    text = stringResource(R.string.opt_export),
                                    tag = "export_ember1_button",
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    val exported = onExportEmber1()
                                    clipboard.setText(AnnotatedString(exported))
                                    importText = exported
                                    statusMsg = "Skopiowano kod EMBER1. do schowka."
                                }
                                OutlinedTextField(
                                    value = importText,
                                    onValueChange = { importText = it },
                                    label = { Text("EMBER1.<SUMA>.<DANE>", style = MaterialTheme.typography.labelMedium) },
                                    maxLines = 4,
                                    modifier = Modifier.fillMaxWidth().testTag("import_ember1_input")
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    GothicSecondaryButton(
                                        text = stringResource(R.string.opt_import),
                                        accent = EmberCopper,
                                        tag = "import_ember1_button",
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        statusMsg = onImportEmber1(importText).fold(
                                            onSuccess = { "Profil EMBER1. zaimportowany pomyślnie." },
                                            onFailure = { it.message ?: "Błąd importu EMBER1." }
                                        )
                                    }
                                    GothicSecondaryButton(
                                        text = "POPRZEDNI",
                                        accent = BellAmethystBright,
                                        tag = "restore_backup_button",
                                        enabled = hasBackup,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        statusMsg = onRestoreBackup().fold(
                                            onSuccess = { "Przywrócono „Poprzedni profil”." },
                                            onFailure = { it.message ?: "Brak kopii zapasowej." }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (statusMsg.isNotEmpty()) {
                    GothicPanel(topAccent = ShieldCyan, bottomAccent = ShieldCyan, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
                        Text(statusMsg, style = MaterialTheme.typography.bodyMedium, color = BoneText)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PresetSummaryCard(
    preset: QualityPreset,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val summary = buildString {
        append(if (preset.shadowSize > 0) "Cień ${preset.shadowSize}" else "Bez cienia")
        append(" · Par. ${preset.parallaxSteps}")
        append("\n")
        append(if (preset.bloomPasses > 0) "Kawase ${(preset.bloomPasses + 1).coerceAtMost(5)}×" else "Prosty glow")
        append(if (preset.fxaa) " · FXAA" else "")
    }
    GothicPanel(
        topAccent = if (selected) EmberGold else AshBorder,
        bottomAccent = if (selected) BellAmethystBright else AshBorder,
        contentPadding = 10.dp,
        onClick = onClick,
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = preset.label.uppercase(),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) EmberGold else BoneText
                )
                Text(
                    text = "${(preset.autoScale * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) BellAmethystBright else AshText
                )
            }
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.sp, lineHeight = 14.sp),
                color = AshText
            )
        }
    }
}

@Composable
private fun ProfileMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = color)
        Text(label, style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp), color = AshText)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text = text, style = MaterialTheme.typography.labelLarge, color = EmberGold)
}

@Composable
private fun OptionChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (selected) BellAmethyst.copy(alpha = 0.28f) else ObsidianSurface,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, if (selected) EmberGold else AshBorder),
        modifier = modifier.height(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) EmberGold else BoneText
            )
        }
    }
}

@Composable
private fun IconToggleRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    tag: String,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, if (checked && enabled) BellAmethyst.copy(alpha = 0.55f) else AshBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked && enabled) EmberGold else AshText,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) BoneText else AshText,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = checked,
                enabled = enabled,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(tag),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = AbyssVoid,
                    checkedTrackColor = EmberCopper
                )
            )
        }
    }
}
