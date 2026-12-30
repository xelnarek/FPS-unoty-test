package com.example.ember.ui

import android.opengl.GLSurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ember.audio.AudioEngine3D
import com.example.ember.audio.NarratorEngine
import com.example.ember.data.ProfileStore
import com.example.ember.game.GameSimulation
import com.example.ember.game.GyroscopeController
import com.example.ember.gfx.EmberRenderer
import com.example.ember.model.GameMode
import com.example.ember.model.GameSettings
import com.example.ember.model.HudSnapshot
import com.example.ember.model.MetaUpgrade

@Composable
fun EmberGameScreen() {
    val context = LocalContext.current
    val profileStore = remember { ProfileStore(context) }
    var profile by remember { mutableStateOf(profileStore.loadOrDetect()) }
    var snap by remember { mutableStateOf(HudSnapshot()) }

    val audio = remember { AudioEngine3D() }
    val narrator = remember {
        NarratorEngine(context).apply {
            enabled = profile.settings.narratorEnabled
        }
    }
    val sim = remember {
        var self: GameSimulation? = null
        GameSimulation(
            audio = audio,
            onRunFinished = { result ->
                val updated = profileStore.recordRun(profile, result)
                profile = updated
                self?.bestTimeSec = updated.bestTimeSec
                self?.bestiaryKills = updated.bestiaryKills
            },
            onNarrate = { line, urgent ->
                narrator.speak(line, urgent)
            }
        ).apply {
            self = this
            settings = profile.settings
            bestTimeSec = profile.bestTimeSec
            metaRanks = profile.metaRanks
            bestiaryKills = profile.bestiaryKills
        }
    }
    val gyroController = remember { GyroscopeController(context, sim) }

    val mainHandler = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    val renderer = remember {
        EmberRenderer(sim) { latest ->
            mainHandler.post { snap = latest }
        }
    }

    var glView by remember { mutableStateOf<GLSurfaceView?>(null) }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        audio.start()
        if (profile.settings.gyroEnabled && gyroController.hasGyro) {
            gyroController.start()
        }
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> {
                    glView?.onResume()
                    audio.setPaused(sim.mode == GameMode.PAUSED || sim.mode == GameMode.CHOICE)
                    if (sim.settings.gyroEnabled && gyroController.hasGyro) {
                        gyroController.start()
                    }
                }
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> {
                    glView?.onPause()
                    audio.setPaused(true)
                    narrator.stopSpeaking()
                    gyroController.stop()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            gyroController.stop()
            narrator.shutdown()
            audio.stop()
            glView?.queueEvent { renderer.release() }
        }
    }

    fun applySettings(updated: GameSettings) {
        profile = profile.copy(settings = updated)
        profileStore.save(profile)
        sim.settings = updated
        narrator.enabled = updated.narratorEnabled
        if (!updated.narratorEnabled) narrator.stopSpeaking()
        if (updated.gyroEnabled && gyroController.hasGyro) {
            gyroController.start()
        } else {
            gyroController.stop()
        }
    }

    fun applyMetaPurchase(upgrade: MetaUpgrade): Result<Unit> {
        return profileStore.purchaseMetaUpgrade(profile, upgrade).map { updated ->
            profile = updated
            sim.metaRanks = updated.metaRanks
            audio.playUpgrade()
        }
    }

    // Back navigation handling for all secondary modes
    BackHandler(enabled = snap.mode != GameMode.MENU) {
        when (snap.mode) {
            GameMode.CUTSCENE_INTRO, GameMode.CUTSCENE_BOSS -> {
                sim.skipCutscene()
            }
            GameMode.PLAYING, GameMode.FLY_IN -> {
                sim.mode = GameMode.PAUSED
                audio.setPaused(true)
            }
            GameMode.PAUSED -> {
                sim.mode = GameMode.PLAYING
                audio.setPaused(false)
            }
            GameMode.CODEX, GameMode.OPTIONS, GameMode.DEAD -> {
                sim.mode = GameMode.MENU
                audio.setPaused(false)
            }
            GameMode.CHOICE, GameMode.MENU -> Unit
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                GLSurfaceView(ctx).apply {
                    setEGLContextClientVersion(3)
                    setEGLConfigChooser(8, 8, 8, 8, 24, 0)
                    preserveEGLContextOnPause = true
                    setRenderer(renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    glView = this
                }
            },
            update = { view ->
                glView = view
            }
        )

        when (snap.mode) {
            GameMode.MENU -> MainMenuOverlay(
                profile = profile,
                input = sim.input,
                onSelectClass = { pc -> applySettings(profile.settings.copy(selectedClass = pc)) },
                onSelectWeapon = { wid -> applySettings(profile.settings.copy(selectedWeaponId = wid)) },
                onSelectDifficulty = { diff -> applySettings(profile.settings.copy(difficulty = diff)) },
                onPlay = {
                    if (!profile.introSeen) {
                        profile = profileStore.markIntroSeen(profile)
                        sim.startIntroCutscene(launchRunAfter = true)
                    } else {
                        sim.startRun(instant = false)
                    }
                },
                onPlayIntro = { sim.startIntroCutscene(launchRunAfter = false) },
                onOpenCodex = { sim.mode = GameMode.CODEX },
                onOpenOptions = { sim.mode = GameMode.OPTIONS }
            )

            GameMode.CUTSCENE_INTRO -> IntroCutsceneOverlay(
                snap = snap,
                onSkip = { sim.skipCutscene() }
            )

            GameMode.CUTSCENE_BOSS -> BossCutsceneOverlay(
                snap = snap,
                onSkip = { sim.skipCutscene() }
            )

            GameMode.FLY_IN, GameMode.PLAYING -> CombatHud(
                snap = snap,
                input = sim.input,
                onToggleAutoFire = {
                    applySettings(profile.settings.copy(autoFire = !profile.settings.autoFire))
                },
                onPause = {
                    sim.mode = GameMode.PAUSED
                    audio.setPaused(true)
                },
                onOpenBuild = {
                    sim.mode = GameMode.PAUSED
                    audio.setPaused(true)
                }
            )

            GameMode.PAUSED -> PauseOverlay(
                snap = snap,
                onResume = {
                    sim.mode = GameMode.PLAYING
                    audio.setPaused(false)
                },
                onRestart = { sim.startRun(instant = true) },
                onMenu = {
                    sim.mode = GameMode.MENU
                    audio.setPaused(false)
                }
            )

            GameMode.CHOICE -> ChoiceOverlay(
                snap = snap,
                onSelect = { opt -> sim.selectChoice(opt) },
                onReroll = { sim.rerollChoices() }
            )

            GameMode.DEAD -> snap.result?.let { res ->
                ResultCardOverlay(
                    result = res,
                    onRematch = { sim.startRun(instant = true) },
                    onMenu = { sim.mode = GameMode.MENU }
                )
            }

            GameMode.CODEX -> Codex3DOverlay(
                selectedKind = sim.codexKind,
                profile = profile,
                input = sim.input,
                onSelectKind = { kind -> sim.codexKind = kind },
                onBack = { sim.mode = GameMode.MENU }
            )

            GameMode.OPTIONS -> OptionsOverlay(
                profile = profile,
                hasGyro = gyroController.hasGyro,
                checksum = profileStore.checksumPreview(profile),
                hasBackup = profileStore.hasPreviousBackup(),
                onUpdateSettings = ::applySettings,
                onAutoDetect = {
                    val (preset, note) = profileStore.detectHardwarePreset()
                    profile = profile.copy(hardwareNote = note, settings = profile.settings.copy(quality = preset))
                    profileStore.save(profile)
                    sim.settings = profile.settings
                    "Wykryto: $note"
                },
                onPurchaseMeta = ::applyMetaPurchase,
                onExportEmber1 = { profileStore.exportEmber1(profile) },
                onImportEmber1 = { code ->
                    profileStore.importEmber1(code).map { imported ->
                        profile = imported
                        sim.settings = imported.settings
                        sim.bestTimeSec = imported.bestTimeSec
                        sim.metaRanks = imported.metaRanks
                        sim.bestiaryKills = imported.bestiaryKills
                        narrator.enabled = imported.settings.narratorEnabled
                        if (imported.settings.gyroEnabled && gyroController.hasGyro) {
                            gyroController.start()
                        } else {
                            gyroController.stop()
                        }
                    }
                },
                onRestoreBackup = {
                    profileStore.restorePreviousProfile().map { restored ->
                        profile = restored
                        sim.settings = restored.settings
                        sim.bestTimeSec = restored.bestTimeSec
                        sim.metaRanks = restored.metaRanks
                        sim.bestiaryKills = restored.bestiaryKills
                        narrator.enabled = restored.settings.narratorEnabled
                        if (restored.settings.gyroEnabled && gyroController.hasGyro) {
                            gyroController.start()
                        } else {
                            gyroController.stop()
                        }
                    }
                },
                onBack = { sim.mode = GameMode.MENU }
            )
        }
    }
}
