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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ember.game.GameInput
import com.example.ember.model.ArenaType
import com.example.ember.model.EnemyKind
import com.example.ember.model.FpsCap
import com.example.ember.model.GameSettings
import com.example.ember.model.QualityPreset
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
fun Codex3DOverlay(
    selectedKind: EnemyKind,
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
                horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                        tint = BoneText
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.menu_codex),
                        style = MaterialTheme.typography.headlineMedium,
                        color = EmberGold
                    )
                    Text(
                        text = stringResource(R.string.codex_hint),
                        style = MaterialTheme.typography.labelMedium,
                        color = AshText
                    )
                }
            }

            // Bottom codex info sheet leaving upper area completely open for the live 3D pedestal
            Surface(
                color = ObsidianGlass,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, EmberCopper.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EnemyKind.entries.forEach { k ->
                            val sel = k == selectedKind
                            Surface(
                                onClick = { onSelectKind(k) },
                                color = if (sel) EmberCopper.copy(alpha = 0.25f) else ObsidianSurface,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, if (sel) EmberGold else AshBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("codex_${k.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = k.title.uppercase(),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (sel) EmberGold else BoneText
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(selectedKind.subtitle, style = MaterialTheme.typography.titleLarge, color = BoneText)
                        BadgeChip("HP ${selectedKind.baseHp.toInt()} · R ${selectedKind.radius}", ThreatCrimson)
                    }
                    Text(selectedKind.threatDesc, style = MaterialTheme.typography.bodyLarge, color = AshText)
                    Text(
                        text = "Kontra: ${selectedKind.counterDesc}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ShieldCyan
                    )
                }
            }
        }
    }
}

@Composable
fun OptionsOverlay(
    settings: GameSettings,
    hardwareNote: String,
    checksum: String,
    hasBackup: Boolean,
    onUpdateSettings: (GameSettings) -> Unit,
    onAutoDetect: () -> String,
    onExportEmber1: () -> String,
    onImportEmber1: (String) -> Result<Unit>,
    onRestoreBackup: () -> Result<Unit>,
    onBack: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    var importText by remember { mutableStateOf("") }
    var statusMsg by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssVoid.copy(alpha = 0.88f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                        tint = BoneText
                    )
                }
                Text(
                    text = stringResource(R.string.menu_options),
                    style = MaterialTheme.typography.headlineMedium,
                    color = EmberGold
                )
            }

            // Tabs
            val tabs = listOf(
                stringResource(R.string.opt_tab_graphics),
                stringResource(R.string.opt_tab_gameplay),
                stringResource(R.string.opt_tab_audio),
                stringResource(R.string.opt_tab_profile)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tabs.forEachIndexed { idx, title ->
                    val sel = tab == idx
                    Surface(
                        onClick = { tab = idx },
                        color = if (sel) EmberCopper.copy(alpha = 0.24f) else ObsidianSurface,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, if (sel) EmberGold else AshBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("opt_tab_$idx")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (sel) EmberGold else AshText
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
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            QualityPreset.entries.forEach { preset ->
                                OptionChip(
                                    label = preset.label,
                                    selected = settings.quality == preset,
                                    modifier = Modifier.weight(1f).testTag("quality_${preset.name.lowercase()}"),
                                    onClick = { onUpdateSettings(settings.copy(quality = preset)) }
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { statusMsg = onAutoDetect() },
                            border = BorderStroke(1.dp, ShieldCyan.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("hw_detect_button")
                        ) {
                            Text(stringResource(R.string.opt_hw_detect), style = MaterialTheme.typography.labelLarge, color = ShieldCyan)
                        }
                        Text(hardwareNote, style = MaterialTheme.typography.labelMedium, color = AshText)

                        SectionLabel(stringResource(R.string.opt_arena))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ArenaType.entries.forEach { a ->
                                OptionChip(
                                    label = a.label,
                                    selected = settings.arena == a,
                                    modifier = Modifier.weight(1f).testTag("arena_${a.name.lowercase()}"),
                                    onClick = { onUpdateSettings(settings.copy(arena = a)) }
                                )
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

                        ToggleRow(stringResource(R.string.opt_hdr), settings.hdrEnabled, "toggle_hdr") {
                            onUpdateSettings(settings.copy(hdrEnabled = it))
                        }
                        ToggleRow(
                            label = if (settings.autoResolution) "${stringResource(R.string.opt_res_scale)}: AUTO" else "${stringResource(R.string.opt_res_scale)}: NATYWNA",
                            checked = settings.autoResolution,
                            tag = "toggle_auto_res"
                        ) {
                            onUpdateSettings(settings.copy(autoResolution = it))
                        }
                        ToggleRow(stringResource(R.string.opt_grayscale), settings.grayscaleDebug, "toggle_grayscale") {
                            onUpdateSettings(settings.copy(grayscaleDebug = it))
                        }
                    }

                    1 -> {
                        ToggleRow(stringResource(R.string.opt_reduced_shake), settings.reducedShake, "toggle_shake") {
                            onUpdateSettings(settings.copy(reducedShake = it))
                        }
                        ToggleRow(stringResource(R.string.opt_aim_assist), settings.aimAssist, "toggle_aim_assist") {
                            onUpdateSettings(settings.copy(aimAssist = it))
                        }
                        ToggleRow(stringResource(R.string.opt_threat_arc), settings.threatArc, "toggle_threat_arc") {
                            onUpdateSettings(settings.copy(threatArc = it))
                        }
                        SectionLabel("${stringResource(R.string.opt_sensitivity)}: ${"%.2f".format(settings.sensitivity)}×")
                        Slider(
                            value = settings.sensitivity,
                            onValueChange = { onUpdateSettings(settings.copy(sensitivity = it)) },
                            valueRange = 0.4f..2.2f,
                            colors = SliderDefaults.colors(thumbColor = EmberGold, activeTrackColor = EmberCopper)
                        )
                    }

                    2 -> {
                        ToggleRow(stringResource(R.string.opt_voices), settings.cathedralVoices, "toggle_voices") {
                            onUpdateSettings(settings.copy(cathedralVoices = it))
                        }
                        SectionLabel("${stringResource(R.string.opt_sfx_vol)}: ${(settings.sfxVolume * 100).toInt()}%")
                        Slider(
                            value = settings.sfxVolume,
                            onValueChange = { onUpdateSettings(settings.copy(sfxVolume = it)) },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(thumbColor = EmberGold, activeTrackColor = EmberCopper)
                        )
                        SectionLabel("${stringResource(R.string.opt_drone_vol)}: ${(settings.droneVolume * 100).toInt()}%")
                        Slider(
                            value = settings.droneVolume,
                            onValueChange = { onUpdateSettings(settings.copy(droneVolume = it)) },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(thumbColor = BellAmethyst, activeTrackColor = BellAmethyst)
                        )
                    }

                    3 -> {
                        Text(
                            text = "100% offline · Suma kontrolna profilu: $checksum",
                            style = MaterialTheme.typography.labelMedium,
                            color = ShieldCyan
                        )
                        Button(
                            onClick = {
                                val exported = onExportEmber1()
                                clipboard.setText(AnnotatedString(exported))
                                importText = exported
                                statusMsg = "Skopiowano kod EMBER1. do schowka."
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmberCopper, contentColor = AbyssVoid),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("export_ember1_button")
                        ) {
                            Text(stringResource(R.string.opt_export), style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedTextField(
                            value = importText,
                            onValueChange = { importText = it },
                            label = { Text("EMBER1.<SUMA>.<DANE>", style = MaterialTheme.typography.labelMedium) },
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth().testTag("import_ember1_input")
                        )
                        OutlinedButton(
                            onClick = {
                                statusMsg = onImportEmber1(importText).fold(
                                    onSuccess = { "Profil EMBER1. zaimportowany pomyślnie." },
                                    onFailure = { it.message ?: "Błąd importu EMBER1." }
                                )
                            },
                            border = BorderStroke(1.dp, EmberCopper),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("import_ember1_button")
                        ) {
                            Text(stringResource(R.string.opt_import), style = MaterialTheme.typography.labelLarge, color = BoneText)
                        }
                        OutlinedButton(
                            onClick = {
                                statusMsg = onRestoreBackup().fold(
                                    onSuccess = { "Przywrócono „Poprzedni profil”." },
                                    onFailure = { it.message ?: "Brak kopii zapasowej." }
                                )
                            },
                            enabled = hasBackup,
                            border = BorderStroke(1.dp, AshBorder),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("restore_backup_button")
                        ) {
                            Text(
                                text = stringResource(R.string.opt_restore_prev),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (hasBackup) BoneText else AshText.copy(alpha = 0.4f)
                            )
                        }
                    }
                }

                if (statusMsg.isNotEmpty()) {
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, ShieldCyan.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusMsg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = BoneText,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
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
        color = if (selected) EmberCopper.copy(alpha = 0.25f) else ObsidianSurface,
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
private fun ToggleRow(
    label: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, AshBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = BoneText,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = checked,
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
