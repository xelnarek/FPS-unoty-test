package com.example.ember.game

import com.example.ember.audio.AudioEngine3D
import com.example.ember.model.ArenaType
import com.example.ember.model.ChoiceKind
import com.example.ember.model.DamageNumberHud
import com.example.ember.model.EliteAffix
import com.example.ember.model.EnemyKind
import com.example.ember.model.EnemyMarkerHud
import com.example.ember.model.GameMode
import com.example.ember.model.GameSettings
import com.example.ember.model.HudSnapshot
import com.example.ember.model.MetaUpgrade
import com.example.ember.model.PlayerClass
import com.example.ember.model.altFireDescription
import com.example.ember.model.altFireName
import com.example.ember.model.RadarBlipHud
import com.example.ember.model.RunResult
import com.example.ember.model.StatusFlags
import com.example.ember.model.UpgradeOption
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

class GameInput {
    @Volatile var moveX = 0f
    @Volatile var moveY = 0f // +1 forward, -1 backward
    @Volatile var firing = false
    @Volatile var pendingYawDelta = 0f
    @Volatile var pendingPitchDelta = 0f
    @Volatile var jumpPressed = false
    @Volatile var dashPressed = false
    @Volatile var ultPressed = false
    @Volatile var bellPressed = false
    @Volatile var altFirePressed = false
    @Volatile var codexDragYaw = 0f
    @Volatile var codexDragPitch = 0f
    @Volatile var menuParallaxX = 0f
    @Volatile var menuParallaxY = 0f
}

class GameSimulation(
    private val audio: AudioEngine3D,
    private val onRunFinished: (RunResult) -> Unit
) {
    companion object {
        const val ARENA_RADIUS = 24f // 24-unit ritual platform threshold
        const val PLAYER_EYE_HEIGHT = 1.72f
        const val MAX_ENEMIES = 64
        const val MAX_PROJ = 240
        const val MAX_GEMS = 130
        const val MAX_PARTICLES = 960
        const val MAX_RIPPLES = 4
        const val MAX_DECALS = 16
        const val MAX_DMG_NUMS = 28
        const val MAX_HAZARDS = 10
        const val FIXED_DT = 1f / 60f
        const val FLY_IN_DURATION = 1.15f
        const val INTRO_CUTSCENE_DURATION = 9.0f
        const val BOSS_CUTSCENE_DURATION = 2.6f
        private const val GRAVITY = 24.5f
    }

    val input = GameInput()

    @Volatile var settings = GameSettings()
    @Volatile var mode = GameMode.MENU
    @Volatile var codexKind = EnemyKind.SQUID
    @Volatile var bestTimeSec = 0f
    @Volatile var metaRanks: Map<String, Int> = emptyMap()
    @Volatile var bestiaryKills: Map<String, Int> = emptyMap()

    private fun bestiaryTier(k: EnemyKind): Int = k.bestiaryTierFor(bestiaryKills[k.name] ?: 0)
    private val runKillsByKind = IntArray(EnemyKind.entries.size)

    // Player state
    var px = 0f
    var py = 0f
    var pz = 11f
    var vx = 0f
    var vy = 0f
    var vz = 0f
    var yaw = 0f   // radians, 0 looks toward -Z
    var pitch = 0f // radians
    var grounded = true
    var jumpsRemaining = 2
    var coyoteTimer = 0f
    var jumpBufferTimer = 0f
    var dashBufferTimer = 0f
    var dashTimer = 0f
    var dashCooldown = 0f
    var dashCooldownBase = 1.12f
    var dashDirX = 0f
    var dashDirZ = 0f

    var shield = 2f
    var maxShield = 2f
    var invulnTimer = 0f
    var ultCharge = 0f
    var ultActiveTimer = 0f
    var bellCharge = 1f
    var fireTimer = 0f
    var altFireCooldown = 0f
    private var altFireCooldownBase = 8.5f
    var hitstopTimer = 0f
    var slowMoTimer = 0f
    var closeKillsCounter = 0

    // Dynamic camera & weapon feel
    var fovDeg = 76f
    var strafeTilt = 0f
    var landingDip = 0f
    var weaponRecoil = 0f
    var weaponSwayX = 0f
    var weaponSwayY = 0f
    var shakeMag = 0f
    var walkBobPhase = 0f
    var bloodEmber = 0f // 0..1 crescendo from streak
    var tempoMultiplier = 1f // 1.0 .. 1.85 accelerating action!
    var maxTempoReached = 1f
    var adrenalineActive = false
    var pylonBoostActive = false
    var lastFlashR = 0.91f
    var lastFlashG = 0.61f
    var lastFlashB = 0.24f
    var lastFlashStrength = 0f
    var speedPulse = 0f
    var shockwaveDistort = 0f
    var chromaticAberration = 0f
    var perfectDashFlash = 0f
    var parryFlash = 0f

    // Menu, fly-in & cutscene cameras
    var flyInTimer = 0f
    var menuOrbitTime = 0f
    var cutsceneTimer = 0f
    var cutsceneAct = 0
    var cutsceneTitle = ""
    var cutsceneSubtitle = ""
    private var bossCutsceneFocusIdx = -1
    private var pendingRunAfterIntro = false
    var camX = 0f
    var camY = 6.5f
    var camZ = 18f
    var camYaw = 0f
    var camPitch = -0.25f

    // Codex turntable
    var codexYaw = 0.45f
    var codexPitch = 0.12f

    // Run progression
    var runTime = 0f
    var wave = 1
    var gems = 0
    var xp = 0f
    var xpToNext = 7f
    var level = 1
    var streak = 0
    var streakTimer = 0f
    var maxStreak = 0
    var kills = 0
    var elitesKilled = 0
    var bossesKilled = 0
    var perfectDashes = 0
    var parries = 0
    var eliteSeed = 0L
    var spawnTimer = 0f
    var bellCooldownSec = 13f
    var atmosphereArc = 0f // 0 = cold basalt, 0.5 = copper ember, 1 = blood eclipse
    var activeBossSlot = -1
    var lastBossWave = 0
    private var eventCooldown = 28f
    private var eventRemaining = 0f
    private var eventSpawnTimer = 0f
    private var eventType = -1
    private var eventLabel = ""
    var worldEventProgress = 0f
    private var altFireDamageMult = 1f
    private var eliteDamageMult = 1f
    private var critChance = 0.05f
    private var slowDurationMult = 1f

    // Active modifiers from Evolutions, Pacts, Synergies & Meta Altar
    private var dmgMult = 1f
    private var fireRateMult = 1f
    private var moveMult = 1f
    private var gemMagnetBonus = 0f
    private var pierceCount = 0
    private var slowOnHit = false
    private var markOnHit = false
    private var bloodPact = false
    private var whisperPact = false
    private var shadowPact = false
    private var twinBolts = false
    private var executeLowHp = false
    private var chainSpark = false
    private var eclipseXpBoost = false
    private var bellShieldBurst = false
    private var hunterInstinct = false
    private var frostCore = false
    private var phaseStep = false
    val activeEvolutions = mutableListOf<String>()
    val activePacts = mutableListOf<String>()
    val activeSynergies = mutableListOf<String>()

    // Feedback & subtitles
    var hitMarker = 0f
    var damageFlash = 0f
    var threatArcAngle = 0f
    var threatArcStrength = 0f
    private var subtitleText = ""
    private var subtitleTimer = 0f
    private var lastAdrenalineMilestone = 0

    private var activeChoices: List<UpgradeOption> = emptyList()
    private var lastResult: RunResult? = null
    private var accumulator = 0f
    private var rngState = 0x9E3779B97F4A7C15UL
    private var eliteRngState = 0xD1B54A32D192ED03UL
    private var resultSent = false
    private var lastSnapshotMs = 0L

    // Enemies pool (primitive arrays — zero GC!)
    val eActive = BooleanArray(MAX_ENEMIES)
    val eKind = IntArray(MAX_ENEMIES)
    val eElite = IntArray(MAX_ENEMIES)
    val eStatus = IntArray(MAX_ENEMIES)
    val eX = FloatArray(MAX_ENEMIES)
    val eY = FloatArray(MAX_ENEMIES)
    val eZ = FloatArray(MAX_ENEMIES)
    val eVx = FloatArray(MAX_ENEMIES)
    val eVz = FloatArray(MAX_ENEMIES)
    val eYaw = FloatArray(MAX_ENEMIES)
    val eHp = FloatArray(MAX_ENEMIES)
    val eMaxHp = FloatArray(MAX_ENEMIES)
    val eHitFlash = FloatArray(MAX_ENEMIES)
    val eDissolve = FloatArray(MAX_ENEMIES)
    val eAttackTimer = FloatArray(MAX_ENEMIES)
    val eTelegraph = FloatArray(MAX_ENEMIES)
    val eStunTimer = FloatArray(MAX_ENEMIES)
    val eSlowTimer = FloatArray(MAX_ENEMIES)
    val eMarkTimer = FloatArray(MAX_ENEMIES)
    val ePulsePhase = FloatArray(MAX_ENEMIES)
    val eBossPhase = IntArray(MAX_ENEMIES)
    var activeEnemyCount = 0

    // Projectiles pool (player + enemy + parried)
    val pActive = BooleanArray(MAX_PROJ)
    val pFriendly = BooleanArray(MAX_PROJ)
    val pX = FloatArray(MAX_PROJ)
    val pY = FloatArray(MAX_PROJ)
    val pZ = FloatArray(MAX_PROJ)
    val pVx = FloatArray(MAX_PROJ)
    val pVy = FloatArray(MAX_PROJ)
    val pVz = FloatArray(MAX_PROJ)
    val pLife = FloatArray(MAX_PROJ)
    val pDmg = FloatArray(MAX_PROJ)
    val pPierce = IntArray(MAX_PROJ)
    val pRadius = FloatArray(MAX_PROJ)
    val pColorR = FloatArray(MAX_PROJ)
    val pColorG = FloatArray(MAX_PROJ)
    val pColorB = FloatArray(MAX_PROJ)
    val pLastHit = IntArray(MAX_PROJ)

    // Telegraphing arena hazards / temporary environmental obstacles
    val hActive = BooleanArray(MAX_HAZARDS)
    val hX = FloatArray(MAX_HAZARDS)
    val hZ = FloatArray(MAX_HAZARDS)
    val hRadius = FloatArray(MAX_HAZARDS)
    val hTimer = FloatArray(MAX_HAZARDS)
    val hLife = FloatArray(MAX_HAZARDS)
    val hType = IntArray(MAX_HAZARDS) // 0 impact zone, 1 void mine, 2 spike pillar
    val hAngle = FloatArray(MAX_HAZARDS)
    private var hazardCursor = 0

    // XP Gems pool (gValue == 99 denotes Crimson Blood Vitality Orb!)
    val gActive = BooleanArray(MAX_GEMS)
    val gX = FloatArray(MAX_GEMS)
    val gY = FloatArray(MAX_GEMS)
    val gZ = FloatArray(MAX_GEMS)
    val gVy = FloatArray(MAX_GEMS)

    // Floating 3D damage numbers pool (zero-GC)
    val dnActive = BooleanArray(MAX_DMG_NUMS)
    val dnX = FloatArray(MAX_DMG_NUMS)
    val dnY = FloatArray(MAX_DMG_NUMS)
    val dnZ = FloatArray(MAX_DMG_NUMS)
    val dnVy = FloatArray(MAX_DMG_NUMS)
    val dnAmount = IntArray(MAX_DMG_NUMS)
    val dnCrit = BooleanArray(MAX_DMG_NUMS)
    val dnLife = FloatArray(MAX_DMG_NUMS)
    val dnMaxLife = FloatArray(MAX_DMG_NUMS)
    private var dnCursor = 0
    val gLife = FloatArray(MAX_GEMS)
    val gValue = IntArray(MAX_GEMS)
    val gPhase = FloatArray(MAX_GEMS)

    // Particles pool
    val ptActive = BooleanArray(MAX_PARTICLES)
    val ptX = FloatArray(MAX_PARTICLES)
    val ptY = FloatArray(MAX_PARTICLES)
    val ptZ = FloatArray(MAX_PARTICLES)
    val ptVx = FloatArray(MAX_PARTICLES)
    val ptVy = FloatArray(MAX_PARTICLES)
    val ptVz = FloatArray(MAX_PARTICLES)
    val ptLife = FloatArray(MAX_PARTICLES)
    val ptMaxLife = FloatArray(MAX_PARTICLES)
    val ptSize = FloatArray(MAX_PARTICLES)
    val ptR = FloatArray(MAX_PARTICLES)
    val ptG = FloatArray(MAX_PARTICLES)
    val ptB = FloatArray(MAX_PARTICLES)
    private var ptCursor = 0

    // Floor reactive ripples (Bell / ULT / Boss)
    val ripX = FloatArray(MAX_RIPPLES)
    val ripZ = FloatArray(MAX_RIPPLES)
    val ripRadius = FloatArray(MAX_RIPPLES)
    val ripStrength = FloatArray(MAX_RIPPLES)
    val ripColorR = FloatArray(MAX_RIPPLES)
    val ripColorG = FloatArray(MAX_RIPPLES)
    val ripColorB = FloatArray(MAX_RIPPLES)
    private var ripCursor = 0

    // Floor scorch / elite death decals ring buffer
    val decX = FloatArray(MAX_DECALS)
    val decZ = FloatArray(MAX_DECALS)
    val decRadius = FloatArray(MAX_DECALS)
    val decAlpha = FloatArray(MAX_DECALS)
    val decKind = FloatArray(MAX_DECALS) // 0 scorch, 1 elite ring, 2 ult seal
    private var decCursor = 0

    // Pylon positions for ECLIPSE_ALTAR arena
    val pylonAngles = floatArrayOf(0.785f, 2.356f, 3.927f, 5.498f)
    val pylonRadius = 11.5f

    init {
        seedAmbientAsh()
    }

    private fun metaRank(u: MetaUpgrade): Int = (metaRanks[u.name] ?: 0).coerceIn(0, u.maxRank)

    fun startIntroCutscene(launchRunAfter: Boolean) {
        pendingRunAfterIntro = launchRunAfter
        cutsceneTimer = 0f
        cutsceneAct = 0
        cutsceneTitle = "ZAĆMIENIE OTCHŁANI"
        cutsceneSubtitle = "Gdy zgasło ostatnie słońce, Otchłań otworzyła oko."
        mode = GameMode.CUTSCENE_INTRO
        audio.setPaused(false)
        audio.playCutsceneChord(1.0f)
    }

    fun skipCutscene() {
        when (mode) {
            GameMode.CUTSCENE_INTRO -> {
                if (pendingRunAfterIntro) {
                    pendingRunAfterIntro = false
                    startRun(instant = false)
                } else {
                    mode = GameMode.MENU
                }
            }
            GameMode.CUTSCENE_BOSS -> {
                mode = GameMode.PLAYING
                syncPlayerCamera()
                audio.playBossRoar()
            }
            else -> Unit
        }
    }

    fun startRun(instant: Boolean = false) {
        val pc = settings.selectedClass
        resetPools()
        px = 0f; py = 0f; pz = 11.5f
        vx = 0f; vy = 0f; vz = 0f
        yaw = 0f; pitch = -0.02f
        grounded = true
        jumpsRemaining = 2
        coyoteTimer = 0f
        jumpBufferTimer = 0f
        dashBufferTimer = 0f
        dashTimer = 0f
        dashCooldown = 0f
        dashCooldownBase = if (pc == PlayerClass.WANDERER) 0.88f else 1.12f

        val shellRank = metaRank(MetaUpgrade.WARD_SHELL)
        val bonusShield = (if (shellRank >= 3) 1f else 0f) + (if (shellRank >= 5) 1f else 0f)
        maxShield = pc.maxShield + bonusShield
        shield = maxShield
        invulnTimer = 0f
        ultCharge = (0.20f + metaRank(MetaUpgrade.ECLIPSE_WILL) * 0.12f).coerceAtMost(1f)
        ultActiveTimer = 0f
        bellCharge = 1f
        fireTimer = 0f
        altFireCooldown = 0f
        altFireCooldownBase = 8.5f
        hitstopTimer = 0f
        slowMoTimer = 0f
        closeKillsCounter = 0

        fovDeg = 76f
        strafeTilt = 0f
        landingDip = 0f
        weaponRecoil = 0f
        shakeMag = 0f
        bloodEmber = 0f
        tempoMultiplier = 1f
        maxTempoReached = 1f
        adrenalineActive = false
        pylonBoostActive = false
        lastFlashStrength = 0f
        speedPulse = 0f
        shockwaveDistort = 0f
        chromaticAberration = 0f
        perfectDashFlash = 0f
        parryFlash = 0f

        runTime = 0f
        wave = 1
        gems = 0
        xp = 0f
        xpToNext = 7f
        level = 1
        streak = 0
        streakTimer = 0f
        maxStreak = 0
        kills = 0
        elitesKilled = 0
        bossesKilled = 0
        runKillsByKind.fill(0)
        perfectDashes = 0
        parries = 0
        lastAdrenalineMilestone = 0
        activeBossSlot = -1
        lastBossWave = 0
        eventCooldown = 28f
        eventRemaining = 0f
        eventSpawnTimer = 0f
        eventType = -1
        eventLabel = ""
        worldEventProgress = 0f
        eliteSeed = (System.nanoTime() xor 0x5A5A3C3CL) and 0x7FFFFFFFL
        eliteRngState = (eliteSeed.toULong() shl 17) xor 0x9E3779B97F4A7C15UL
        spawnTimer = 0.45f
        val bellBase = if (pc == PlayerClass.CANTOR) 9.8f else 13f
        val cultistBellBonus = bestiaryTier(EnemyKind.CULTIST) * 0.6f
        bellCooldownSec = max(4.6f, bellBase - metaRank(MetaUpgrade.BELL_ECHO) * 1.1f - cultistBellBonus)
        atmosphereArc = 0f

        dmgMult = 1f + metaRank(MetaUpgrade.EMBER_POWER) * 0.06f
        fireRateMult = 1f + metaRank(MetaUpgrade.RITUAL_HASTE) * 0.05f
        moveMult = 1f
        gemMagnetBonus = metaRank(MetaUpgrade.SOUL_MAGNET) * 2.0f
        pierceCount = if (pc == PlayerClass.LANCER) 2 else 0
        slowOnHit = pc == PlayerClass.CANTOR
        markOnHit = pc == PlayerClass.ORACLE_HUNTER
        bloodPact = false
        whisperPact = false
        shadowPact = false
        twinBolts = false
        executeLowHp = false
        chainSpark = false
        eclipseXpBoost = false
        bellShieldBurst = false
        hunterInstinct = false
        frostCore = false
        phaseStep = false
        altFireDamageMult = 1f
        eliteDamageMult = 1f
        critChance = 0.05f
        slowDurationMult = 1f
        activeEvolutions.clear()
        activePacts.clear()
        activeSynergies.clear()
        activeChoices = emptyList()
        lastResult = null
        resultSent = false
        hitMarker = 0f
        damageFlash = 0f
        threatArcStrength = 0f

        input.firing = false
        input.moveX = 0f
        input.moveY = 0f
        input.pendingYawDelta = 0f
        input.pendingPitchDelta = 0f
        input.jumpPressed = false
        input.dashPressed = false
        input.ultPressed = false
        input.bellPressed = false
        input.altFirePressed = false

        seedAmbientAsh()
        spawnWaveOpening()

        if (instant) {
            mode = GameMode.PLAYING
            flyInTimer = FLY_IN_DURATION
            syncPlayerCamera()
        } else {
            mode = GameMode.FLY_IN
            flyInTimer = 0f
            val entryLine = when (settings.arena) {
                ArenaType.OPEN_ABYSS -> "OTCHŁAŃ ROZSTĘPUJE SIĘ"
                ArenaType.CATHEDRAL -> "KATEDRA DZWONU PRZEBUDZA SIĘ"
                ArenaType.ECLIPSE_ALTAR -> "ZAĆMIENIE POCHŁANIA OŁTARZ"
            }
            showSubtitle(entryLine, 2.2f)
        }
        audio.setPaused(false)
        audio.playCathedralVoice()
    }

    fun selectChoice(option: UpgradeOption) {
        when (option.id) {
            "evo_lance" -> { pierceCount += 2; dmgMult *= 1.18f; activeEvolutions.add("Lanca") }
            "evo_sickle" -> { slowOnHit = true; fireRateMult *= 1.12f; activeEvolutions.add("Sierp") }
            "evo_star" -> { markOnHit = true; gemMagnetBonus += 5f; activeEvolutions.add("Gwiazda") }
            "evo_aegis" -> { maxShield += 1f; shield = min(maxShield, shield + 1.5f); activeEvolutions.add("Tarcza Fazowa") }
            "evo_ember" -> { fireRateMult *= 1.24f; bloodEmber = max(bloodEmber, 0.55f); activeEvolutions.add("Żar Serii") }
            "evo_bell" -> { bellCooldownSec = max(4.8f, bellCooldownSec - 2.6f); bellCharge = 1f; activeEvolutions.add("Echo Dzwonu") }
            "evo_twin" -> { twinBolts = true; dmgMult *= 1.08f; activeEvolutions.add("Bliźniacze Strzały") }
            "evo_venom" -> { executeLowHp = true; dmgMult *= 1.12f; activeEvolutions.add("Żądło Pustki") }
            "evo_spark" -> { chainSpark = true; fireRateMult *= 1.08f; activeEvolutions.add("Grzmot Serii") }
            "evo_eclipse" -> { eclipseXpBoost = true; gemMagnetBonus += 6f; activeEvolutions.add("Sfera Zaćmienia") }
            "evo_bastion" -> { bellShieldBurst = true; maxShield += 1f; shield = min(maxShield, shield + 1f); activeEvolutions.add("Korona Bazaltu") }
            "evo_hunter" -> { hunterInstinct = true; eliteDamageMult *= 1.32f; activeEvolutions.add("Instynkt Łowcy") }
            "evo_arsenal" -> { altFireDamageMult *= 1.38f; altFireCooldownBase *= 0.88f; activeEvolutions.add("Arsenał Reliktów") }
            "evo_tempest" -> { fireRateMult *= 1.13f; moveMult *= 1.08f; activeEvolutions.add("Burza Żaru") }
            "evo_frost" -> { frostCore = true; slowOnHit = true; slowDurationMult *= 1.85f; activeEvolutions.add("Rdzeń Mrozu") }
            "evo_phase" -> { phaseStep = true; dashCooldownBase *= 0.78f; maxShield += 1f; shield = min(maxShield, shield + 1f); activeEvolutions.add("Krok Fazowy") }
            "evo_crit" -> { critChance = min(0.35f, critChance + 0.13f); activeEvolutions.add("Oko Egzekutora") }
            "pact_blood" -> { bloodPact = true; dmgMult *= 1.48f; maxShield = max(1f, maxShield - 1f); shield = min(shield, maxShield); activePacts.add("Pakt Krwi") }
            "pact_whisper" -> { whisperPact = true; moveMult *= 1.22f; ultCharge = min(1f, ultCharge + 0.45f); activePacts.add("Pakt Szeptu") }
            "pact_shadow" -> { shadowPact = true; fireRateMult *= 1.32f; gemMagnetBonus += 7f; activePacts.add("Pakt Cienia") }
        }
        evaluateSynergies()
        activeChoices = emptyList()
        mode = GameMode.PLAYING
        triggerRipple(px, pz, 0.78f, 0.42f, 1.0f, 1.1f)
        audio.setPaused(false)
        audio.playUpgrade()
        showSubtitle(option.title.uppercase(), 1.8f)
    }

    private fun evaluateSynergies() {
        fun unlock(name: String, apply: () -> Unit) {
            if (!activeSynergies.contains(name)) {
                activeSynergies.add(name)
                apply()
                showSubtitle("SYNERGIA: ${name.uppercase()}", 2.6f)
                audio.playBell()
            }
        }
        if (activeEvolutions.contains("Lanca") && activePacts.contains("Pakt Krwi")) {
            unlock("Krwawa Lanca") { dmgMult *= 1.28f; pierceCount += 1 }
        }
        if (activeEvolutions.contains("Echo Dzwonu") && activeEvolutions.contains("Korona Bazaltu")) {
            unlock("Sąd Dzwonu") { bellCooldownSec = max(4.2f, bellCooldownSec - 1.5f); shield = maxShield }
        }
        if (activeEvolutions.contains("Żar Serii") && activeEvolutions.contains("Grzmot Serii")) {
            unlock("Burza Żaru") { fireRateMult *= 1.20f }
        }
        if (activeEvolutions.contains("Gwiazda") && activePacts.contains("Pakt Cienia")) {
            unlock("Nocne Zaćmienie") { gemMagnetBonus += 8f; moveMult *= 1.12f }
        }
        if (activeEvolutions.contains("Instynkt Łowcy") && activeEvolutions.contains("Oko Egzekutora")) {
            unlock("Łowca Koron") { eliteDamageMult *= 1.18f; critChance = min(0.45f, critChance + 0.08f) }
        }
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0f, 0.05f)
        menuOrbitTime += dt

        if (mode == GameMode.CODEX) {
            codexYaw += input.codexDragYaw * 0.0085f + dt * 0.45f
            codexPitch = (codexPitch + input.codexDragPitch * 0.005f).coerceIn(-0.45f, 0.65f)
            input.codexDragYaw = 0f
            input.codexDragPitch = 0f
            updateParticlesOnly(dt * 0.7f)
            return
        }

        if (mode == GameMode.CUTSCENE_INTRO) {
            cutsceneTimer += dt
            val prevAct = cutsceneAct
            val act = when {
                cutsceneTimer < 3.1f -> 0
                cutsceneTimer < 6.2f -> 1
                else -> 2
            }
            cutsceneAct = act
            if (act != prevAct) {
                when (act) {
                    1 -> {
                        cutsceneTitle = "KATEDRA DZWONU"
                        cutsceneSubtitle = "Kto uderzy w brąz, rozbije mrok i odbije gniew bóstw."
                        audio.playBell()
                    }
                    2 -> {
                        cutsceneTitle = "WEJŚCIE W OTCHŁAŃ"
                        cutsceneSubtitle = "Przyspieszaj rytm. Nie daj się dogonić zaćmieniu."
                        audio.playCutsceneChord(1.26f)
                    }
                }
            }
            // Sweeping 3D background camera behind the art vignette
            camX = sin(cutsceneTimer * 0.35f) * 18f
            camZ = cos(cutsceneTimer * 0.35f) * 18f
            camY = 8.5f - (cutsceneTimer / INTRO_CUTSCENE_DURATION) * 3.2f
            camYaw = atan2(-camX, -camZ)
            camPitch = -0.28f
            atmosphereArc = (cutsceneTimer / INTRO_CUTSCENE_DURATION) * 0.65f
            updateParticlesOnly(dt)
            if (cutsceneTimer >= INTRO_CUTSCENE_DURATION) {
                skipCutscene()
            }
            return
        }

        if (mode == GameMode.CUTSCENE_BOSS) {
            cutsceneTimer += dt
            val bIdx = bossCutsceneFocusIdx
            if (bIdx in 0 until MAX_ENEMIES && eActive[bIdx]) {
                val bx = eX[bIdx]
                val by = eY[bIdx]
                val bz = eZ[bIdx]
                val u = (cutsceneTimer / BOSS_CUTSCENE_DURATION).coerceIn(0f, 1f)
                val orbit = u * 0.7f - 0.35f
                camX = bx + sin(orbit) * (12.5f - u * 3.2f)
                camZ = bz + cos(orbit) * (12.5f - u * 3.2f)
                camY = by + 1.4f - u * 0.9f
                camYaw = atan2(-(bx - camX), -(bz - camZ))
                camPitch = atan2(by - camY, hypot(bx - camX, bz - camZ))
            }
            updateRipplesAndDecals(dt)
            updateParticlesOnly(dt)
            if (cutsceneTimer >= BOSS_CUTSCENE_DURATION) {
                mode = GameMode.PLAYING
                syncPlayerCamera()
                showSubtitle("ARCHON ZAĆMIENIA", 2.4f)
            }
            return
        }

        if (mode == GameMode.MENU || mode == GameMode.OPTIONS) {
            val parX = input.menuParallaxX * 1.8f
            val parY = input.menuParallaxY * 0.9f
            camX = sin(menuOrbitTime * 0.22f) * 15.5f + parX
            camZ = cos(menuOrbitTime * 0.22f) * 15.5f
            camY = 6.2f + sin(menuOrbitTime * 0.35f) * 1.0f + parY
            camYaw = atan2(-camX, -camZ)
            camPitch = -0.23f
            atmosphereArc = if (settings.arena == ArenaType.ECLIPSE_ALTAR) 0.72f else 0.14f + sin(menuOrbitTime * 0.12f) * 0.08f
            updateRipplesAndDecals(dt)
            updateParticlesOnly(dt)
            audio.setPaused(false)
            audio.updateMix(
                settings.sfxVolume, settings.droneVolume, settings.cathedralVoices,
                settings.arena, 0.1f, 0f, false, 1f, false
            )
            return
        }

        if (mode == GameMode.PAUSED || mode == GameMode.CHOICE) {
            audio.setPaused(true)
            return
        }

        if (mode == GameMode.DEAD) {
            updateRipplesAndDecals(dt)
            updateParticlesOnly(dt * 0.5f)
            damageFlash = max(0f, damageFlash - dt * 1.4f)
            chromaticAberration = max(0f, chromaticAberration - dt * 1.5f)
            audio.updateMix(
                settings.sfxVolume, settings.droneVolume, settings.cathedralVoices,
                settings.arena, atmosphereArc, 0f, true, 1f, false
            )
            return
        }

        if (mode == GameMode.FLY_IN) {
            flyInTimer += dt
            val interrupt = input.firing || abs(input.moveX) > 0.1f || abs(input.moveY) > 0.1f
            val u = (flyInTimer / FLY_IN_DURATION).coerceIn(0f, 1f)
            val ease = 1f - (1f - u) * (1f - u) * (1f - u)
            val startX = sin(menuOrbitTime * 0.22f) * 15.5f
            val startZ = cos(menuOrbitTime * 0.22f) * 15.5f
            val startY = 8.4f
            val targetX = px
            val targetY = py + PLAYER_EYE_HEIGHT
            val targetZ = pz
            camX = startX + (targetX - startX) * ease
            camY = startY + (targetY - startY) * ease
            camZ = startZ + (targetZ - startZ) * ease
            val lookX = 0f
            val lookZ = -2f * ease + (-4f) * (1f - ease)
            camYaw = atan2(-(lookX - camX), -(lookZ - camZ))
            camPitch = (-0.24f) * (1f - ease)
            updateRipplesAndDecals(dt)
            updateParticlesOnly(dt)
            if (u >= 1f || interrupt) {
                mode = GameMode.PLAYING
                syncPlayerCamera()
            }
            return
        }

        // Always gently animate floating damage numbers even during hitstop freeze
        updateDamageNumbers(dt)

        // Fixed timestep combat simulation (with brief heroic slow-mo on Perfect Dash!)
        val timeScale = if (slowMoTimer > 0f) {
            slowMoTimer = max(0f, slowMoTimer - dt)
            0.38f
        } else 1f
        accumulator += dt * timeScale
        var substeps = 0
        while (accumulator >= FIXED_DT && substeps < 4) {
            fixedUpdate(FIXED_DT)
            accumulator -= FIXED_DT
            substeps++
        }
    }

    private fun fixedUpdate(dt: Float) {
        if (hitstopTimer > 0f) {
            hitstopTimer = max(0f, hitstopTimer - dt)
            return
        }

        runTime += dt
        val waveLen = if (whisperPact) 16f else 18f
        val newWave = 1 + (runTime / waveLen).toInt()
        if (newWave > wave) {
            wave = newWave
            showSubtitle("FALA $wave  ·  TEMPO ${"%.2f".format(tempoMultiplier)}×", 2.0f)
            audio.playCathedralVoice()
            spawnWaveOpening()
            // A level guardian arrives every fifth wave; the Archon remains the third-wave boss.
            if (activeBossSlot == -1 && wave != lastBossWave) {
                when {
                    wave >= 5 && wave % 5 == 0 -> { lastBossWave = wave; spawnGatekeeperBoss() }
                    wave >= 3 && wave % 3 == 0 -> { lastBossWave = wave; spawnArchonBoss() }
                }
            }
        }

        // Accelerating Action Tempo (ramps smoothly with time, wave & streak!)
        val targetTempo = (1f + runTime / 145f * 0.42f + (streak / 35f) * 0.35f + if (adrenalineActive) 0.16f else 0f).coerceIn(1f, 1.88f)
        tempoMultiplier += (targetTempo - tempoMultiplier) * min(1f, dt * 1.8f)
        maxTempoReached = max(maxTempoReached, tempoMultiplier)

        atmosphereArc = ((runTime / 140f) + if (settings.arena == ArenaType.ECLIPSE_ALTAR) 0.35f else 0f + if (activeBossSlot != -1) 0.25f else 0f).coerceIn(0f, 1f)

        // Check Arcane Pylon proximity in ECLIPSE_ALTAR arena
        pylonBoostActive = false
        if (settings.arena == ArenaType.ECLIPSE_ALTAR) {
            for (a in pylonAngles) {
                val pzx = cos(a) * pylonRadius
                val pzz = sin(a) * pylonRadius
                if (hypot(px - pzx, pz - pzz) < 3.6f) {
                    pylonBoostActive = true
                    break
                }
            }
        }

        // Look input + optional soft aim assist
        val sens = 0.0042f * settings.sensitivity
        yaw -= input.pendingYawDelta * sens
        pitch = (pitch - input.pendingPitchDelta * sens).coerceIn(-1.15f, 1.15f)
        input.pendingYawDelta = 0f
        input.pendingPitchDelta = 0f

        if (settings.aimAssist && input.firing) {
            applySoftAimAssist(dt)
        }

        // Input buffers
        if (input.jumpPressed) { jumpBufferTimer = 0.15f; input.jumpPressed = false }
        if (input.dashPressed) { dashBufferTimer = 0.15f; input.dashPressed = false }
        if (input.ultPressed) { tryTriggerUlt(); input.ultPressed = false }
        if (input.bellPressed) { tryRingBell(); input.bellPressed = false }
        if (input.altFirePressed) { triggerAltFire(); input.altFirePressed = false }

        if (jumpBufferTimer > 0f) jumpBufferTimer -= dt
        if (dashBufferTimer > 0f) dashBufferTimer -= dt
        if (dashCooldown > 0f) dashCooldown = max(0f, dashCooldown - dt * (if (adrenalineActive) 1.25f else 1f))
        if (invulnTimer > 0f) invulnTimer = max(0f, invulnTimer - dt)
        if (altFireCooldown > 0f) altFireCooldown = max(0f, altFireCooldown - dt)
        if (ultActiveTimer > 0f) ultActiveTimer = max(0f, ultActiveTimer - dt)

        val pylonRate = if (pylonBoostActive) 1.9f else 1f
        bellCharge = min(1f, bellCharge + dt * pylonRate / bellCooldownSec)
        ultCharge = min(1f, ultCharge + dt * pylonRate * if (whisperPact) 0.036f else 0.022f)

        val fwdX = -sin(yaw)
        val fwdZ = -cos(yaw)
        val rightX = cos(yaw)
        val rightZ = -sin(yaw)

        val wishX = rightX * input.moveX + fwdX * input.moveY
        val wishZ = rightZ * input.moveX + fwdZ * input.moveY
        val wishLen = hypot(wishX, wishZ)
        val normWishX = if (wishLen > 0.001f) wishX / max(1f, wishLen) else 0f
        val normWishZ = if (wishLen > 0.001f) wishZ / max(1f, wishLen) else 0f

        val penitentHaste = if (settings.selectedClass == PlayerClass.PENITENT && shield <= 1f) 1.15f else 1f
        val speed = settings.selectedClass.moveSpeed * moveMult * penitentHaste *
            (1f + (tempoMultiplier - 1f) * 0.25f) *
            (if (ultActiveTimer > 0f) 1.25f else 1f)

        if (dashBufferTimer > 0f && dashCooldown <= 0f) {
            dashBufferTimer = 0f
            dashTimer = 0.19f
            dashCooldown = dashCooldownBase
            invulnTimer = max(invulnTimer, 0.26f)
            if (wishLen > 0.05f) {
                dashDirX = wishX / wishLen
                dashDirZ = wishZ / wishLen
            } else {
                dashDirX = fwdX
                dashDirZ = fwdZ
            }
            speedPulse = 1f
            audio.playDash()
            checkPerfectDash()
        }

        if (dashTimer > 0f) {
            dashTimer -= dt
            vx = dashDirX * 24f
            vz = dashDirZ * 24f
        } else {
            val accel = if (grounded) 15f else 7.5f
            vx += (normWishX * speed - vx) * min(1f, accel * dt)
            vz += (normWishZ * speed - vz) * min(1f, accel * dt)
        }

        if (grounded) {
            coyoteTimer = 0.13f
            jumpsRemaining = 2
        } else {
            coyoteTimer = max(0f, coyoteTimer - dt)
        }
        if (jumpBufferTimer > 0f && (coyoteTimer > 0f || jumpsRemaining > 0)) {
            val isDouble = coyoteTimer <= 0f
            vy = if (isDouble) 8.9f else 9.6f
            grounded = false
            coyoteTimer = 0f
            jumpsRemaining = max(0, if (isDouble) 0 else 1)
            jumpBufferTimer = 0f
            if (isDouble) {
                spawnBurst(px, py + 0.2f, pz, 10, 0.78f, 0.42f, 1.4f, 6f)
                audio.playDash()
            }
        }

        val wasGrounded = grounded
        vy -= GRAVITY * dt
        px += vx * dt
        py += vy * dt
        pz += vz * dt
        if (py <= 0f) {
            if (!wasGrounded && vy < -4.5f) {
                landingDip = min(0.32f, abs(vy) * 0.022f)
                if (vy < -12f) {
                    triggerRipple(px, pz, 0.9f, 0.55f, 0.25f, 0.45f)
                }
            }
            py = 0f
            vy = 0f
            grounded = true
        }

        // Enforce 24-unit ritual platform barrier (soft knockback + crimson warning flash)
        val distFromCenter = hypot(px, pz)
        if (distFromCenter > ARENA_RADIUS - 0.85f) {
            val scale = (ARENA_RADIUS - 0.85f) / distFromCenter
            px *= scale
            pz *= scale
            damageFlash = max(damageFlash, 0.22f)
            if (settings.selectedClass == PlayerClass.WARDEN) {
                triggerRipple(px, pz, 0.22f, 0.82f, 0.78f, 0.4f)
            }
        }

        // Dynamic camera & weapon polish
        val shakeScale = if (settings.reducedShake) 0.25f else 1.0f
        val targetFov = 76f + (tempoMultiplier - 1f) * 8f + (if (dashTimer > 0f) 10f else 0f) + (if (ultActiveTimer > 0f) 6f else 0f)
        fovDeg += (targetFov - fovDeg) * min(1f, dt * 10f)
        val targetTilt = -input.moveX * 0.052f * shakeScale
        strafeTilt += (targetTilt - strafeTilt) * min(1f, dt * 10f)
        landingDip *= (1f - min(1f, dt * 10f))
        weaponRecoil *= (1f - min(1f, dt * 14f))
        weaponSwayX += ((-input.moveX * 0.05f) - weaponSwayX) * min(1f, dt * 8f)
        weaponSwayY += ((if (grounded) sin(walkBobPhase) * 0.017f else 0.024f) - weaponSwayY) * min(1f, dt * 8f)
        walkBobPhase += dt * hypot(vx, vz) * (if (grounded) 1.45f else 0.2f)
        shakeMag = max(0f, shakeMag - dt * 2.8f)
        lastFlashStrength = max(0f, lastFlashStrength - dt * 5.2f)
        speedPulse = max(0f, speedPulse - dt * 2.6f)
        shockwaveDistort = max(0f, shockwaveDistort - dt * 2.1f)
        chromaticAberration = max(0f, chromaticAberration - dt * 2.6f)
        perfectDashFlash = max(0f, perfectDashFlash - dt * 2.5f)
        parryFlash = max(0f, parryFlash - dt * 2.4f)
        hitMarker = max(0f, hitMarker - dt * 5.0f)
        damageFlash = max(0f, damageFlash - dt * 2.2f)
        if (subtitleTimer > 0f) subtitleTimer = max(0f, subtitleTimer - dt)

        // Streak & Blood Ember crescendo
        if (streakTimer > 0f) {
            streakTimer -= dt
            if (streakTimer <= 0f) {
                streak = 0
                adrenalineActive = false
                lastAdrenalineMilestone = 0
            }
        }
        val emberGain = if (settings.selectedClass == PlayerClass.WANDERER) 1.25f else 1f
        val targetEmber = (streak * emberGain / 20f).coerceIn(0f, 1f)
        bloodEmber += (targetEmber - bloodEmber) * min(1f, dt * 3.5f)
        adrenalineActive = streak >= 10

        // Adrenaline milestone callouts!
        if (streak >= 10 && lastAdrenalineMilestone < 10) {
            lastAdrenalineMilestone = 10
            showSubtitle("SZAŁ ŻARU ×10  ·  PRZYSPIESZENIE", 2.0f)
            speedPulse = 1f
            audio.playUpgrade()
        } else if (streak >= 25 && lastAdrenalineMilestone < 25) {
            lastAdrenalineMilestone = 25
            showSubtitle("FURIA OTCHŁANI ×25", 2.2f)
            shockwaveDistort = 0.6f
            audio.playCutsceneChord(1.33f)
        } else if (streak >= 45 && lastAdrenalineMilestone < 45) {
            lastAdrenalineMilestone = 45
            showSubtitle("BOSKI GNIEW ×45", 2.4f)
            shockwaveDistort = 0.8f
            audio.playBell()
        }

        // Weapon fire
        fireTimer = max(0f, fireTimer - dt)
        if (input.firing && fireTimer <= 0f) {
            fireWeapon()
        }

        // Accelerating enemy spawning
        spawnTimer -= dt * tempoMultiplier
        val maxActiveForWave = min(MAX_ENEMIES - 6, 7 + wave * 3)
        if (spawnTimer <= 0f && activeEnemyCount < maxActiveForWave) {
            val rate = max(0.50f, 2.05f - wave * 0.13f)
            spawnTimer = rate / (if (eventType == 1 && eventRemaining > 0f) 1.28f else 1f)
            val eliteChance = (0.10f + wave * 0.025f + if (eventType == 2 && eventRemaining > 0f) 0.16f else 0f).coerceAtMost(0.48f)
            spawnRandomEnemy(forceElite = randFloat() < eliteChance)
        }

        updateWorldEvents(dt)
        updateHazards(dt)
        updateEnemies(dt)
        updateProjectiles(dt)
        updateGems(dt)
        updateRipplesAndDecals(dt)
        updateParticlesOnly(dt)
        syncPlayerCamera()

        audio.updateMix(
            settings.sfxVolume,
            settings.droneVolume,
            settings.cathedralVoices,
            settings.arena,
            atmosphereArc,
            if (shield <= 1f) 1f else 0f,
            false,
            tempoMultiplier,
            activeBossSlot != -1
        )
    }

    private fun checkPerfectDash() {
        val spiderTier = bestiaryTier(EnemyKind.SPIDER)
        val rangeBonus = spiderTier * 0.35f
        val ultGain = (0.24f + spiderTier * 0.04f).coerceAtMost(0.42f)
        var nearDanger = false
        for (i in 0 until MAX_PROJ) {
            if (!pActive[i] || pFriendly[i]) continue
            if (hypot(pX[i] - px, pZ[i] - pz) < 3.4f + rangeBonus && abs(pY[i] - (py + 1.2f)) < 2.2f) {
                nearDanger = true
                break
            }
        }
        if (!nearDanger) {
            for (i in 0 until MAX_ENEMIES) {
                if (!eActive[i] || eDissolve[i] > 0f) continue
                if (hypot(eX[i] - px, eZ[i] - pz) < 3.2f + rangeBonus && eTelegraph[i] > 0.25f) {
                    nearDanger = true
                    break
                }
            }
        }
        if (nearDanger) {
            perfectDashes++
            slowMoTimer = 0.22f
            perfectDashFlash = 1f
            ultCharge = min(1f, ultCharge + ultGain)
            dashCooldown = dashCooldownBase * (if (phaseStep) 0.25f else 0.4f)
            chromaticAberration = 0.48f
            showSubtitle("IDEALNY ZRYW! +${(ultGain * 100f).toInt()}% ULT", 1.5f)
            audio.playPerfectDash()
            triggerRipple(px, pz, 0.18f, 0.85f, 0.92f, 0.95f)
        }
    }

    private fun syncPlayerCamera() {
        val shakeScale = if (settings.reducedShake) 0.2f else 1.0f
        val sx = (randFloat() - 0.5f) * shakeMag * 0.24f * shakeScale
        val sy = (randFloat() - 0.5f) * shakeMag * 0.24f * shakeScale
        camX = px + sx
        camY = py + PLAYER_EYE_HEIGHT - landingDip * shakeScale + sy
        camZ = pz
        camYaw = yaw
        camPitch = pitch
    }

    private fun fireWeapon() {
        val pc = settings.selectedClass
        val ultRoF = if (ultActiveTimer > 0f) 1.48f else 1f
        val pylonRoF = if (pylonBoostActive) 1.28f else 1f
        val emberRoF = 1f + bloodEmber * 0.22f
        val tempoRoF = 1f + (tempoMultiplier - 1f) * 0.25f
        fireTimer = pc.fireRate / (fireRateMult * ultRoF * pylonRoF * emberRoF * tempoRoF)
        weaponRecoil = 1f
        lastFlashR = ((pc.colorHex shr 16) and 0xFF) / 255f
        lastFlashG = ((pc.colorHex shr 8) and 0xFF) / 255f
        lastFlashB = (pc.colorHex and 0xFF) / 255f
        lastFlashStrength = 0.9f
        shakeMag = max(shakeMag, 0.16f)

        val fwdX = -sin(yaw) * cos(pitch)
        val fwdY = sin(pitch)
        val fwdZ = -cos(yaw) * cos(pitch)
        val rX = cos(yaw)
        val rZ = -sin(yaw)

        val penitentBonus = if (pc == PlayerClass.PENITENT && shield <= 1f) 1.45f else 1f
        val dmg = pc.damage * dmgMult * penitentBonus * (1f + bloodEmber * 0.25f) * (if (ultActiveTimer > 0f) 1.38f else 1f)
        val pellets = (if (ultActiveTimer > 0f) pc.pelletCount + 1 else pc.pelletCount) + (if (twinBolts) 1 else 0)
        for (i in 0 until pellets) {
            val spreadScale = if (twinBolts && pellets > 1) pc.spread + 0.025f else pc.spread
            val spX = (randFloat() - 0.5f) * spreadScale * 2f
            val spY = (randFloat() - 0.5f) * spreadScale * 2f
            val dirX = fwdX + rX * spX
            val dirY = fwdY + spY
            val dirZ = fwdZ + rZ * spX
            val len = sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ).coerceAtLeast(0.001f)
            spawnProjectile(
                friendly = true,
                x = camX + fwdX * 0.9f + rX * 0.22f,
                y = camY + fwdY * 0.9f - 0.14f,
                z = camZ + fwdZ * 0.9f + rZ * 0.22f,
                vx = (dirX / len) * pc.projectileSpeed,
                vy = (dirY / len) * pc.projectileSpeed,
                vz = (dirZ / len) * pc.projectileSpeed,
                dmg = dmg,
                pierce = pierceCount,
                radius = 0.34f,
                life = 1.6f,
                cr = 1.45f * lastFlashR,
                cg = 1.45f * lastFlashG,
                cb = 1.45f * lastFlashB
            )
        }
        audio.playFire(0.90f + randFloat() * 0.20f)
    }

    private fun triggerAltFire() {
        if (altFireCooldown > 0f || mode != GameMode.PLAYING) return
        val pc = settings.selectedClass
        val colorR = ((pc.colorHex shr 16) and 0xFF) / 255f
        val colorG = ((pc.colorHex shr 8) and 0xFF) / 255f
        val colorB = (pc.colorHex and 0xFF) / 255f
        val baseDamage = pc.damage * dmgMult * altFireDamageMult * (1f + bloodEmber * 0.18f)
        altFireCooldown = altFireCooldownBase * (if (pylonBoostActive) 0.82f else 1f)
        weaponRecoil = max(weaponRecoil, 1.35f)
        shakeMag = max(shakeMag, 0.42f)
        lastFlashR = colorR; lastFlashG = colorG; lastFlashB = colorB
        lastFlashStrength = 1.45f
        speedPulse = max(speedPulse, 0.38f)

        when (pc) {
            PlayerClass.WANDERER -> spawnAltShot(0f, 0f, baseDamage * 3.2f, 5, 0.50f, colorR, colorG, colorB)
            PlayerClass.LANCER -> {
                for (offset in -1..1) spawnAltShot(offset * 0.028f, 0f, baseDamage * 1.65f, 6, 0.27f, 0.18f, 0.86f, 1.25f)
            }
            PlayerClass.REAPER -> {
                for (pellet in 0 until 11) {
                    val spread = (pellet - 5) * 0.036f
                    spawnAltShot(spread, (randFloat() - 0.5f) * 0.035f, baseDamage * 0.72f, 0, 0.26f, 1.65f, 0.24f, 0.30f)
                }
            }
            PlayerClass.CANTOR -> {
                var hits = 0
                for (i in 0 until MAX_ENEMIES) {
                    if (!eActive[i] || eDissolve[i] > 0f) continue
                    val d = hypot(eX[i] - px, eZ[i] - pz)
                    if (d <= 10.5f) {
                        damageEnemy(i, baseDamage * 2.25f, isCrit = true)
                        eStunTimer[i] = max(eStunTimer[i], if (EnemyKind.entries[eKind[i]].isBoss) 0.42f else 1.05f)
                        eStatus[i] = eStatus[i] or StatusFlags.STUNNED.bit
                        hits++
                    }
                }
                triggerRipple(px, pz, 0.55f, 0.22f, 1.9f, 1.8f)
                spawnBurst(px, 1.0f, pz, 34, 0.55f, 0.28f, 1.9f, 9.5f)
                showSubtitle("REZON KATEDRY · $hits CELÓW", 1.7f)
            }
            PlayerClass.ORACLE_HUNTER -> {
                val targets = (0 until MAX_ENEMIES)
                    .filter { eActive[it] && eDissolve[it] <= 0f }
                    .sortedBy { hypot(eX[it] - px, eZ[it] - pz) }
                    .take(4)
                for (idx in targets) {
                    eMarkTimer[idx] = max(eMarkTimer[idx], 6.2f)
                    eStatus[idx] = eStatus[idx] or StatusFlags.MARKED.bit
                    damageEnemy(idx, baseDamage * 1.75f, isCrit = true)
                }
                if (targets.isEmpty()) spawnAltShot(0f, 0f, baseDamage * 2.8f, 2, 0.4f, 1.5f, 0.84f, 0.25f)
                showSubtitle("PIĘTNO ZAĆMIENIA · ${targets.size} ZNACZONYCH", 1.7f)
            }
            PlayerClass.PENITENT -> {
                val riskBonus = if (shield <= 1f) 1.65f else 1f
                spawnAltShot(0f, 0f, baseDamage * 4.4f * riskBonus, 2, 0.72f, 2.1f, 0.12f, 0.18f)
            }
            PlayerClass.WARDEN -> {
                var hits = 0
                for (i in 0 until MAX_ENEMIES) {
                    if (!eActive[i] || eDissolve[i] > 0f) continue
                    val dx = eX[i] - px
                    val dz = eZ[i] - pz
                    val d = hypot(dx, dz)
                    if (d <= 9.5f) {
                        damageEnemy(i, baseDamage * 1.85f, isCrit = false)
                        if (d > 0.01f && !EnemyKind.entries[eKind[i]].isBoss) {
                            eVx[i] += dx / d * 10f
                            eVz[i] += dz / d * 10f
                        }
                        hits++
                    }
                }
                shield = min(maxShield, shield + 0.75f)
                triggerRipple(px, pz, 0.18f, 0.92f, 0.76f, 1.9f)
                spawnBurst(px, 0.9f, pz, 26, 0.18f, 1.0f, 0.78f, 8f)
                showSubtitle("BASTION · IMPULS OCHRONNY · $hits CELÓW", 1.8f)
            }
        }
        audio.playBell()
    }

    private fun spawnAltShot(
        yawOffset: Float, pitchOffset: Float, damage: Float, pierce: Int,
        radius: Float, cr: Float, cg: Float, cb: Float
    ) {
        val fwdX = -sin(yaw) * cos(pitch)
        val fwdY = sin(pitch)
        val fwdZ = -cos(yaw) * cos(pitch)
        val rightX = cos(yaw)
        val rightZ = -sin(yaw)
        val dirX = fwdX + rightX * yawOffset
        val dirY = fwdY + pitchOffset
        val dirZ = fwdZ + rightZ * yawOffset
        val len = sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ).coerceAtLeast(0.001f)
        spawnProjectile(
            friendly = true,
            x = camX + fwdX * 0.9f + rightX * 0.22f,
            y = camY + fwdY * 0.9f - 0.14f,
            z = camZ + fwdZ * 0.9f + rightZ * 0.22f,
            vx = dirX / len * 58f,
            vy = dirY / len * 58f,
            vz = dirZ / len * 58f,
            dmg = damage,
            pierce = pierce + pierceCount,
            radius = radius,
            life = 2.1f,
            cr = cr * 1.55f,
            cg = cg * 1.55f,
            cb = cb * 1.55f
        )
    }

    private fun tryTriggerUlt() {
        if (ultCharge < 1f) return
        ultCharge = 0f
        ultActiveTimer = 5.8f
        val pc = settings.selectedClass
        lastFlashR = ((pc.colorHex shr 16) and 0xFF) / 255f
        lastFlashG = ((pc.colorHex shr 8) and 0xFF) / 255f
        lastFlashB = (pc.colorHex and 0xFF) / 255f
        lastFlashStrength = 1.7f
        shockwaveDistort = 0.95f
        chromaticAberration = 0.78f
        speedPulse = 1.0f
        shakeMag = max(shakeMag, 0.8f)
        triggerRipple(px, pz, lastFlashR, lastFlashG, lastFlashB, 1.4f)
        spawnDecal(px, pz, 5.6f, 2f)

        for (i in 0 until MAX_ENEMIES) {
            if (!eActive[i] || eDissolve[i] > 0f) continue
            val dx = eX[i] - px
            val dz = eZ[i] - pz
            val d = hypot(dx, dz)
            if (d < 17f) {
                damageEnemy(i, 78f * dmgMult, isCrit = true)
                if (d > 0.01f && !EnemyKind.entries[eKind[i]].isBoss) {
                    eVx[i] += (dx / d) * 15f
                    eVz[i] += (dz / d) * 15f
                }
                eStunTimer[i] = max(eStunTimer[i], if (EnemyKind.entries[eKind[i]].isBoss) 0.5f else 1.2f)
            }
        }
        spawnBurst(px, 1.2f, pz, 38, lastFlashR * 1.7f, lastFlashG * 1.7f, lastFlashB * 1.7f, 12f)
        showSubtitle("ULT: ${pc.ultName.uppercase()}", 2.2f)
        audio.playUlt()
    }

    private fun tryRingBell() {
        if (bellCharge < 1f) return
        bellCharge = 0f
        lastFlashR = 0.68f
        lastFlashG = 0.34f
        lastFlashB = 0.96f
        lastFlashStrength = 2.0f
        shockwaveDistort = 1.0f
        chromaticAberration = 0.9f
        shakeMag = max(shakeMag, 0.95f)
        val bellRange = if (settings.selectedClass == PlayerClass.WARDEN) 28f else 21f
        triggerRipple(0f, 0f, 0.68f, 0.34f, 0.96f, 1.6f)
        spawnDecal(px, pz, 4.4f, 1f)

        // Reflect enemy projectiles back as supercharged amethyst bolts!
        var reflected = 0
        for (i in 0 until MAX_PROJ) {
            if (pActive[i] && !pFriendly[i]) {
                val dist = hypot(pX[i] - px, pZ[i] - pz)
                if (dist < bellRange) {
                    pFriendly[i] = true
                    pVx[i] = -pVx[i] * 2.2f
                    pVy[i] = -pVy[i] * 1.2f
                    pVz[i] = -pVz[i] * 2.2f
                    pDmg[i] = 68f * dmgMult
                    pPierce[i] = 1
                    pLife[i] = 2.2f
                    pColorR[i] = 1.3f; pColorG[i] = 0.55f; pColorB[i] = 2.2f
                    reflected++
                } else {
                    pActive[i] = false
                }
            }
        }
        if (reflected > 0) {
            parries += reflected
            parryFlash = 1f
            audio.playParry()
        }

        for (i in 0 until MAX_ENEMIES) {
            if (!eActive[i] || eDissolve[i] > 0f) continue
            val isBoss = EnemyKind.entries[eKind[i]].isBoss
            eStunTimer[i] = max(eStunTimer[i], if (isBoss) 0.7f else 2.4f)
            eStatus[i] = eStatus[i] or StatusFlags.STUNNED.bit
            damageEnemy(i, 42f * dmgMult, isCrit = reflected > 0)
        }
        val healAmt = if (settings.selectedClass == PlayerClass.CANTOR || bellShieldBurst) 1.0f else 0.5f
        shield = min(maxShield, shield + healAmt)
        showSubtitle(
            if (reflected > 0) "DZWON ODBIŁ $reflected POCISKI!" else "DZWON POD KATEDRĄ",
            2.1f
        )
        audio.playBell()
    }

    private fun spawnWaveOpening() {
        val count = min(5, 2 + wave / 2)
        for (i in 0 until count) {
            spawnRandomEnemy(forceElite = (i == 0 && wave >= 2 && wave % 2 == 0))
        }
    }

    private fun spawnArchonBoss() = spawnBoss(EnemyKind.ARCHON)

    private fun spawnGatekeeperBoss() = spawnBoss(EnemyKind.GATEKEEPER)

    private fun spawnBoss(kind: EnemyKind) {
        var slot = -1
        for (i in 0 until MAX_ENEMIES) {
            if (!eActive[i]) { slot = i; break }
        }
        if (slot == -1) slot = 0

        val hpScale = 1f + (wave / 3 - 1).coerceAtLeast(0) * 0.48f
        val hp = kind.baseHp * hpScale
        eActive[slot] = true
        eKind[slot] = kind.id
        eElite[slot] = if (kind == EnemyKind.GATEKEEPER) EliteAffix.VOIDBOUND.ordinal else EliteAffix.BLOOD.ordinal
        eStatus[slot] = 0
        eX[slot] = 0f
        eY[slot] = if (kind == EnemyKind.GATEKEEPER) 2.5f else 5.4f
        eZ[slot] = -12f
        eVx[slot] = 0f
        eVz[slot] = 0f
        eYaw[slot] = 0f
        eHp[slot] = hp
        eMaxHp[slot] = hp
        eHitFlash[slot] = 0f
        eDissolve[slot] = 0f
        eAttackTimer[slot] = 2.0f
        eTelegraph[slot] = 0f
        eStunTimer[slot] = 0f
        eSlowTimer[slot] = 0f
        eMarkTimer[slot] = 0f
        ePulsePhase[slot] = 0f
        eBossPhase[slot] = 1
        activeBossSlot = slot
        bossCutsceneFocusIdx = slot

        triggerRipple(0f, -12f, 1.4f, 0.25f, 0.28f, 1.6f)
        spawnDecal(0f, -12f, 6.2f, 1f)
        spawnBurst(0f, eY[slot], -12f, 56, 1.8f, 0.55f, 0.25f, 11f)
        cutsceneTimer = 0f
        cutsceneAct = 0
        cutsceneTitle = kind.title.uppercase()
        cutsceneSubtitle = if (kind == EnemyKind.GATEKEEPER) {
            "Strażnik Bram Zaćmienia zamyka arenę. Przetrwaj jego próbę."
        } else {
            "Władca Pękniętego Oka zstępuje na arenę!"
        }
        mode = GameMode.CUTSCENE_BOSS
        audio.playBossRoar()
    }

    private fun spawnRandomEnemy(forceElite: Boolean) {
        var slot = -1
        for (i in 0 until MAX_ENEMIES) {
            if (!eActive[i]) { slot = i; break }
        }
        if (slot == -1) return

        val kindRoll = randFloat()
        val kind = when {
            wave >= 5 && kindRoll > 0.91f -> EnemyKind.RIFTWEAVER
            wave >= 4 && kindRoll > 0.82f -> EnemyKind.MORTAR
            wave >= 3 && kindRoll > 0.72f -> EnemyKind.BRUTE
            wave >= 2 && kindRoll > 0.60f -> EnemyKind.WRAITH
            wave >= 2 && kindRoll > 0.48f -> EnemyKind.ORACLE
            wave >= 2 && kindRoll > 0.34f -> EnemyKind.CULTIST
            kindRoll > 0.20f -> EnemyKind.SPIDER
            else -> EnemyKind.SQUID
        }
        val eliteAffix = if (forceElite) {
            when (nextEliteRandInt(6)) {
                0 -> EliteAffix.ARMORED
                1 -> EliteAffix.FRENZIED
                2 -> EliteAffix.BLOOD
                3 -> EliteAffix.PHASED
                4 -> EliteAffix.BROOD
                else -> EliteAffix.VOIDBOUND
            }
        } else EliteAffix.NONE

        val angle = randFloat() * (PI.toFloat() * 2f)
        val dist = 16.5f + randFloat() * 5.2f
        val sx = cos(angle) * dist
        val sz = sin(angle) * dist
        val hpScale = (1f + (wave - 1) * 0.20f) * when (eliteAffix) {
            EliteAffix.ARMORED -> 2.1f
            EliteAffix.FRENZIED -> 1.5f
            EliteAffix.BLOOD -> 1.85f
            EliteAffix.PHASED -> 1.55f
            EliteAffix.BROOD -> 1.7f
            EliteAffix.VOIDBOUND -> 2.0f
            EliteAffix.NONE -> 1.0f
        }
        val hp = kind.baseHp * hpScale

        eActive[slot] = true
        eKind[slot] = kind.id
        eElite[slot] = eliteAffix.ordinal
        eStatus[slot] = 0
        eX[slot] = sx
        eY[slot] = when (kind) {
            EnemyKind.SQUID -> 2.3f + randFloat() * 1.1f
            EnemyKind.SPIDER, EnemyKind.BRUTE, EnemyKind.MORTAR -> 0.75f
            EnemyKind.ORACLE -> 3.0f + randFloat() * 0.9f
            EnemyKind.CULTIST -> 1.45f
            EnemyKind.ARCHON -> 5.4f
            EnemyKind.WRAITH -> 1.9f
            EnemyKind.RIFTWEAVER -> 2.8f
            EnemyKind.GATEKEEPER -> 2.4f
        }
        eZ[slot] = sz
        eVx[slot] = 0f
        eVz[slot] = 0f
        eYaw[slot] = atan2(px - sx, pz - sz)
        eHp[slot] = hp
        eMaxHp[slot] = hp
        eHitFlash[slot] = 0f
        eDissolve[slot] = 0f
        eAttackTimer[slot] = 1.05f + randFloat() * 1.45f
        eTelegraph[slot] = 0f
        eStunTimer[slot] = 0f
        eSlowTimer[slot] = 0f
        eMarkTimer[slot] = 0f
        ePulsePhase[slot] = randFloat() * 6.28f
        eBossPhase[slot] = 1

        val tint = when (kind) {
            EnemyKind.BRUTE -> 0.7f
            EnemyKind.WRAITH -> 1.2f
            EnemyKind.MORTAR -> 0.55f
            EnemyKind.RIFTWEAVER -> 1.4f
            else -> 1f
        }
        spawnBurst(sx, eY[slot], sz, 12, 0.9f * tint, 0.35f, 1.2f * tint, 5.5f)
        if (eliteAffix != EliteAffix.NONE) {
            showSubtitle("ELITA: ${eliteAffix.label.uppercase()} ${kind.title.uppercase()}", 2.0f)
        }
    }

    private fun updateWorldEvents(dt: Float) {
        if (eventRemaining > 0f) {
            eventRemaining = max(0f, eventRemaining - dt)
            worldEventProgress = (eventRemaining / 15f).coerceIn(0f, 1f)
            eventSpawnTimer -= dt
            if (eventSpawnTimer <= 0f) {
                when (eventType) {
                    0 -> {
                        val ox = px + (randFloat() - 0.5f) * 13f
                        val oz = pz + (randFloat() - 0.5f) * 13f
                        spawnHazard(ox, oz, 2.4f + randFloat() * 0.8f, 0)
                        eventSpawnTimer = 2.0f
                    }
                    1 -> {
                        if (activeEnemyCount < 18) spawnRandomEnemy(forceElite = randFloat() < 0.32f)
                        if (randFloat() > 0.35f) spawnHazard(px + (randFloat() - 0.5f) * 10f, pz + (randFloat() - 0.5f) * 10f, 1.65f, 1)
                        eventSpawnTimer = 3.2f
                    }
                    2 -> {
                        if (activeEnemyCount < 19) spawnRandomEnemy(forceElite = true)
                        eventSpawnTimer = 3.8f
                    }
                }
            }
            if (eventRemaining <= 0f) {
                showSubtitle("WYDARZENIE ZAKOŃCZONE · ODETCHNIJ", 1.8f)
                eventType = -1
                eventLabel = ""
                worldEventProgress = 0f
                eventCooldown = 31f + randFloat() * 12f
            }
        } else {
            eventCooldown -= dt
            if (runTime > 22f && eventCooldown <= 0f) {
                eventType = nextEliteRandInt(3)
                eventRemaining = 15f
                eventSpawnTimer = 0.35f
                worldEventProgress = 1f
                eventLabel = when (eventType) {
                    0 -> "DESZCZ POPIOŁU · UNIKAJ ZNACZONYCH STREF"
                    1 -> "SZCZELINA PUSTKI · WROGOWIE NADCIĄGAJĄ"
                    else -> "KRWAWA PEŁNIA · WIĘCEJ ELIT"
                }
                showSubtitle(eventLabel, 2.8f)
                if (eventType == 1) {
                    spawnRandomEnemy(forceElite = true)
                    spawnRandomEnemy(forceElite = false)
                } else if (eventType == 2) {
                    spawnHazard(px + 5.5f, pz, 1.9f, 1)
                    spawnHazard(px - 5.5f, pz, 1.9f, 1)
                }
                audio.playBossRoar()
            }
        }
    }

    private fun spawnHazard(x: Float, z: Float, radius: Float, type: Int) {
        val slot = hazardCursor % MAX_HAZARDS
        hazardCursor++
        val safeRadius = ARENA_RADIUS - 2f
        val len = hypot(x, z).coerceAtLeast(0.001f)
        val scale = if (len > safeRadius) safeRadius / len else 1f
        hActive[slot] = true
        hX[slot] = x * scale
        hZ[slot] = z * scale
        hRadius[slot] = radius.coerceIn(1.3f, 4.2f)
        hType[slot] = type.coerceIn(0, 2)
        hTimer[slot] = if (type == 0) 1.05f else 0.82f
        hLife[slot] = when (type) {
            0 -> 0.12f
            1 -> 2.4f
            else -> 3.2f
        }
        hAngle[slot] = randFloat() * PI.toFloat() * 2f
        triggerRipple(hX[slot], hZ[slot], 1.8f, 0.18f, 0.22f, 0.6f)
    }

    private fun updateHazards(dt: Float) {
        for (i in 0 until MAX_HAZARDS) {
            if (!hActive[i]) continue
            if (hTimer[i] > 0f) {
                hTimer[i] = max(0f, hTimer[i] - dt)
                continue
            }
            val dx = px - hX[i]
            val dz = pz - hZ[i]
            val dist = hypot(dx, dz)
            if (hType[i] == 0) {
                if (dist < hRadius[i]) {
                    hurtPlayer(hX[i], hZ[i])
                    damageFlash = max(damageFlash, 0.18f)
                }
                spawnBurst(hX[i], 0.2f, hZ[i], 24, 2.0f, 0.24f, 0.16f, 8.5f)
                triggerRipple(hX[i], hZ[i], 1.9f, 0.22f, 0.15f, 1.25f)
                hActive[i] = false
            } else {
                hLife[i] -= dt
                if (dist < hRadius[i] + 0.55f) {
                    hurtPlayer(hX[i], hZ[i])
                }
                // Spike pillars are solid temporary obstacles, not only damage circles.
                if (hType[i] == 2 && dist < hRadius[i] * 0.72f) {
                    val pushX = if (dist > 0.01f) dx / dist else cos(hAngle[i])
                    val pushZ = if (dist > 0.01f) dz / dist else sin(hAngle[i])
                    val penetration = hRadius[i] * 0.72f - dist + 0.16f
                    px += pushX * penetration
                    pz += pushZ * penetration
                    vx += pushX * 1.8f
                    vz += pushZ * 1.8f
                }
                if (hLife[i] <= 0f) {
                    hActive[i] = false
                    spawnBurst(hX[i], 0.4f, hZ[i], 12, 0.55f, 0.25f, 1.6f, 5.5f)
                }
            }
        }
    }

    private fun updateEnemies(dt: Float) {
        var count = 0
        var strongestThreat = 0f
        var strongestAngle = 0f
        var bossFound = -1

        for (i in 0 until MAX_ENEMIES) {
            if (!eActive[i]) continue
            if (eDissolve[i] > 0f) {
                eDissolve[i] += dt * (if (EnemyKind.entries[eKind[i]].isBoss) 0.75f else 1.75f)
                if (eDissolve[i] >= 1f) {
                    eActive[i] = false
                    if (activeBossSlot == i) activeBossSlot = -1
                }
                continue
            }
            count++
            val kind = EnemyKind.entries[eKind[i]]
            val elite = EliteAffix.entries.getOrElse(eElite[i]) { EliteAffix.NONE }
            if (kind.isBoss) bossFound = i
            ePulsePhase[i] += dt * 3.1f * tempoMultiplier
            eHitFlash[i] = max(0f, eHitFlash[i] - dt * 6.5f)
            if (eSlowTimer[i] > 0f) {
                eSlowTimer[i] -= dt
                if (eSlowTimer[i] <= 0f) eStatus[i] = eStatus[i] and StatusFlags.SLOWED.bit.inv()
            }
            if (eMarkTimer[i] > 0f) {
                eMarkTimer[i] -= dt
                if (eMarkTimer[i] <= 0f) eStatus[i] = eStatus[i] and StatusFlags.MARKED.bit.inv()
            }
            if (eStunTimer[i] > 0f) {
                eStunTimer[i] -= dt
                if (eStunTimer[i] <= 0f) eStatus[i] = eStatus[i] and StatusFlags.STUNNED.bit.inv()
                eVx[i] *= 0.88f
                eVz[i] *= 0.88f
                continue
            }

            val dx = px - eX[i]
            val dz = pz - eZ[i]
            val dist = hypot(dx, dz).coerceAtLeast(0.01f)
            val dirX = dx / dist
            val dirZ = dz / dist
            eYaw[i] = atan2(dx, dz)

            // Boss Phase 2 transition (<50% HP!)
            if (kind.isBoss && eBossPhase[i] == 1 && eHp[i] < eMaxHp[i] * 0.55f) {
                eBossPhase[i] = 2
                triggerRipple(eX[i], eZ[i], 1.8f, 0.25f, 0.22f, 1.5f)
                shockwaveDistort = 0.8f
                shakeMag = 0.9f
                showSubtitle("${kind.title.uppercase()} · FAZA II · ZAĆMIENIE KRWI", 2.4f)
                audio.playBossRoar()
                spawnRandomEnemy(forceElite = kind == EnemyKind.GATEKEEPER)
                spawnRandomEnemy(forceElite = kind == EnemyKind.GATEKEEPER)
            }

            // Separation steering
            var sepX = 0f
            var sepZ = 0f
            for (j in 0 until MAX_ENEMIES) {
                if (j == i || !eActive[j] || eDissolve[j] > 0f) continue
                val sdx = eX[i] - eX[j]
                val sdz = eZ[i] - eZ[j]
                val sd = hypot(sdx, sdz)
                val minSep = if (kind.isBoss) 4.8f else if (kind == EnemyKind.BRUTE) 3.1f else 2.4f
                if (sd in 0.001f..minSep) {
                    val push = (minSep - sd) / minSep
                    sepX += (sdx / sd) * push * 5.2f
                    sepZ += (sdz / sd) * push * 5.2f
                }
            }

            val slowFactor = if (eSlowTimer[i] > 0f) 0.55f else 1f
            val frenzy = (if (elite == EliteAffix.FRENZIED) 1.38f else if (elite == EliteAffix.PHASED) 1.20f else 1f) * (1f + (tempoMultiplier - 1f) * 0.45f)
            val desiredSpeed = kind.speed * slowFactor * frenzy

            val moveWeight = when (kind) {
                EnemyKind.SQUID -> if (dist < 7f) -0.25f else 1f
                EnemyKind.SPIDER -> 1.18f
                EnemyKind.ORACLE -> if (dist < 11f) -0.35f else 0.7f
                EnemyKind.CULTIST -> if (dist < 10f) -0.30f else 0.85f
                EnemyKind.ARCHON, EnemyKind.GATEKEEPER -> if (dist < 10f) -0.18f else 0.72f
                EnemyKind.BRUTE -> 1.22f
                EnemyKind.WRAITH -> if (dist < 6f) -0.15f else 1.15f
                EnemyKind.MORTAR -> if (dist < 13f) -0.55f else 0.42f
                EnemyKind.RIFTWEAVER -> if (dist < 8f) -0.18f else 0.68f
            }
            val targetVx = dirX * desiredSpeed * moveWeight + sepX
            val targetVz = dirZ * desiredSpeed * moveWeight + sepZ
            eVx[i] += (targetVx - eVx[i]) * min(1f, dt * 4.5f)
            eVz[i] += (targetVz - eVz[i]) * min(1f, dt * 4.5f)
            eX[i] += eVx[i] * dt
            eZ[i] += eVz[i] * dt

            // Floating hover heights
            when (kind) {
                EnemyKind.SQUID -> eY[i] = 2.2f + sin(ePulsePhase[i]) * 0.35f
                EnemyKind.ORACLE -> eY[i] = 3.1f + sin(ePulsePhase[i]) * 0.4f
                EnemyKind.ARCHON -> eY[i] = 4.6f + sin(ePulsePhase[i] * 0.5f) * 0.65f
                EnemyKind.GATEKEEPER -> eY[i] = 2.35f + sin(ePulsePhase[i] * 0.45f) * 0.28f
                EnemyKind.WRAITH -> eY[i] = 1.9f + sin(ePulsePhase[i] * 1.7f) * 0.28f
                EnemyKind.RIFTWEAVER -> eY[i] = 2.8f + sin(ePulsePhase[i] * 0.75f) * 0.46f
                else -> Unit
            }

            val r = hypot(eX[i], eZ[i])
            if (r > ARENA_RADIUS - 1.4f) {
                eX[i] *= (ARENA_RADIUS - 1.4f) / r
                eZ[i] *= (ARENA_RADIUS - 1.4f) / r
            }

            // Telegraph & attacks
            eAttackTimer[i] -= dt * frenzy
            if (eAttackTimer[i] < 0.72f && eAttackTimer[i] > 0f) {
                val prevT = eTelegraph[i]
                eTelegraph[i] = (1f - eAttackTimer[i] / 0.72f).coerceIn(0f, 1f)
                if (prevT <= 0.05f) {
                    audio.playTelegraph(kind.id, stereoPan(eX[i], eZ[i]))
                }
            } else if (eAttackTimer[i] <= 0f) {
                eTelegraph[i] = 0f
                when (kind) {
                    EnemyKind.SQUID -> {
                        eAttackTimer[i] = 2.5f + randFloat() * 1.1f
                        fireEnemyProjectile(eX[i], eY[i], eZ[i], 14.2f, 0f, 0.38f, 2.2f, 0.2f, 0.26f)
                        if (elite != EliteAffix.NONE) {
                            fireEnemyProjectile(eX[i], eY[i], eZ[i], 13.4f, 0.16f, 0.36f, 2.2f, 0.2f, 0.26f)
                            fireEnemyProjectile(eX[i], eY[i], eZ[i], 13.4f, -0.16f, 0.36f, 2.2f, 0.2f, 0.26f)
                        }
                    }
                    EnemyKind.SPIDER -> {
                        eAttackTimer[i] = 2.1f + randFloat() * 0.7f
                        eVx[i] += dirX * 16.5f
                        eVz[i] += dirZ * 16.5f
                    }
                    EnemyKind.ORACLE -> {
                        eAttackTimer[i] = 3.6f + randFloat() * 1.0f
                        val ringCount = if (elite != EliteAffix.NONE) 8 else 5
                        for (k in 0 until ringCount) {
                            val a = (k.toFloat() / ringCount) * PI.toFloat() * 2f + ePulsePhase[i]
                            spawnProjectile(friendly = false, x = eX[i], y = eY[i] * 0.65f, z = eZ[i],
                                vx = cos(a) * 10.2f, vy = -0.25f, vz = sin(a) * 10.2f,
                                dmg = 1f, pierce = 0, radius = 0.42f, life = 4.0f,
                                cr = 2.2f, cg = 0.22f, cb = 0.28f)
                        }
                    }
                    EnemyKind.CULTIST -> {
                        eAttackTimer[i] = 2.75f + randFloat() * 0.9f
                        fireEnemyProjectile(eX[i], eY[i] + 0.3f, eZ[i], 15.0f, -0.18f, 0.36f, 1.4f, 0.38f, 2.2f)
                        fireEnemyProjectile(eX[i], eY[i] + 0.3f, eZ[i], 15.0f, 0f, 0.36f, 1.4f, 0.38f, 2.2f)
                        fireEnemyProjectile(eX[i], eY[i] + 0.3f, eZ[i], 15.0f, 0.18f, 0.36f, 1.4f, 0.38f, 2.2f)
                    }
                    EnemyKind.BRUTE -> {
                        eAttackTimer[i] = 3.1f + randFloat() * 0.65f
                        if (dist < 5.5f) {
                            eVx[i] += dirX * 19f
                            eVz[i] += dirZ * 19f
                            spawnHazard(px, pz, 2.7f, 0)
                        } else {
                            fireEnemyProjectile(eX[i], 0.65f, eZ[i], 9.5f, 0f, 0.62f, 1.6f, 0.34f, 0.18f)
                        }
                    }
                    EnemyKind.WRAITH -> {
                        eAttackTimer[i] = 2.8f + randFloat() * 0.55f
                        val side = if (randFloat() > 0.5f) 1f else -1f
                        val tx = px + cos(yaw + side * 1.15f) * 5.3f
                        val tz = pz - sin(yaw + side * 1.15f) * 5.3f
                        spawnBurst(eX[i], eY[i], eZ[i], 9, 1.1f, 0.3f, 1.7f, 5f)
                        eX[i] = tx.coerceIn(-ARENA_RADIUS + 2f, ARENA_RADIUS - 2f)
                        eZ[i] = tz.coerceIn(-ARENA_RADIUS + 2f, ARENA_RADIUS - 2f)
                        eVx[i] = 0f; eVz[i] = 0f
                        for (k in -1..1) fireEnemyProjectile(eX[i], eY[i], eZ[i], 13.5f, k * 0.16f, 0.31f, 1.55f, 0.32f, 1.9f)
                        spawnBurst(eX[i], eY[i], eZ[i], 12, 1.2f, 0.25f, 1.8f, 6f)
                    }
                    EnemyKind.MORTAR -> {
                        eAttackTimer[i] = 3.9f + randFloat() * 0.8f
                        val offsetX = (randFloat() - 0.5f) * 3.8f
                        val offsetZ = (randFloat() - 0.5f) * 3.8f
                        spawnHazard(px + offsetX, pz + offsetZ, 3.0f, 0)
                        fireEnemyProjectile(eX[i], eY[i] + 0.55f, eZ[i], 8.5f, 0f, 0.46f, 2.1f, 0.30f, 0.12f)
                    }
                    EnemyKind.RIFTWEAVER -> {
                        eAttackTimer[i] = 3.0f + randFloat() * 0.6f
                        for (k in 0 until 9) {
                            val a = ePulsePhase[i] + k * (PI.toFloat() * 2f / 9f)
                            spawnProjectile(friendly = false, x = eX[i], y = eY[i], z = eZ[i],
                                vx = cos(a) * 9.4f, vy = sin(a) * 1.1f, vz = sin(a) * 9.4f,
                                dmg = 1f, pierce = 0, radius = 0.36f, life = 4.5f,
                                cr = 0.75f, cg = 0.2f, cb = 2.2f)
                        }
                        if (activeEnemyCount < 18) spawnRandomEnemy(forceElite = elite == EliteAffix.BROOD)
                    }
                    EnemyKind.ARCHON -> {
                        val phase2 = eBossPhase[i] == 2
                        eAttackTimer[i] = if (phase2) 2.25f else 3.0f
                        val spiralCount = if (phase2) 14 else 9
                        for (k in 0 until spiralCount) {
                            val a = (k.toFloat() / spiralCount) * PI.toFloat() * 2f + ePulsePhase[i] * 0.7f
                            spawnProjectile(friendly = false, x = eX[i], y = eY[i] - 1.2f, z = eZ[i],
                                vx = cos(a) * (if (phase2) 12.2f else 10.4f), vy = -0.8f,
                                vz = sin(a) * (if (phase2) 12.2f else 10.4f),
                                dmg = 1f, pierce = 0, radius = 0.48f, life = 4.6f,
                                cr = if (phase2) 2.4f else 1.9f, cg = if (phase2) 0.28f else 0.72f,
                                cb = if (phase2) 0.25f else 0.18f)
                        }
                        fireEnemyProjectile(eX[i], eY[i] - 0.6f, eZ[i], 16.5f, 0f, 0.50f, 2.4f, 1.2f, 0.2f)
                        if (phase2 && activeEnemyCount < 16) spawnRandomEnemy(forceElite = false)
                    }
                    EnemyKind.GATEKEEPER -> {
                        val phase2 = eBossPhase[i] == 2
                        eAttackTimer[i] = if (phase2) 2.2f else 3.1f
                        val fanCount = if (phase2) 13 else 9
                        for (k in 0 until fanCount) {
                            val spread = (k - (fanCount - 1) * 0.5f) * 0.075f
                            fireEnemyProjectile(eX[i], eY[i] + 0.2f, eZ[i], if (phase2) 15f else 12.5f,
                                spread, 0.42f, 1.85f, 0.18f, 2.3f)
                        }
                        spawnHazard(px + (randFloat() - 0.5f) * 5f, pz + (randFloat() - 0.5f) * 5f, 2.7f, 2)
                        if (phase2) spawnHazard(px, pz, 3.2f, 0)
                        if (activeEnemyCount < 18) spawnRandomEnemy(forceElite = true)
                    }
                }
                if (elite == EliteAffix.VOIDBOUND && randFloat() < 0.42f) {
                    spawnHazard(px + (randFloat() - 0.5f) * 7f, pz + (randFloat() - 0.5f) * 7f, 1.8f, 1)
                }
            }

            // Diegetic rear threat detection
            val toEnemyYaw = atan2(-(eX[i] - px), -(eZ[i] - pz))
            val relAngle = wrapAngle(toEnemyYaw - yaw)
            if (abs(relAngle) > 1.05f && dist < 13.5f) {
                val strength = ((13.5f - dist) / 13.5f * (0.65f + eTelegraph[i] * 0.6f)).coerceIn(0f, 1f)
                if (strength > strongestThreat) {
                    strongestThreat = strength
                    strongestAngle = relAngle
                }
            }

            // Melee collision with player
            if (dist < kind.radius + 0.65f && abs(py + 1.0f - eY[i]) < (if (kind.isBoss) 4.5f else 1.85f)) {
                hurtPlayer(eX[i], eZ[i])
            }
        }
        activeEnemyCount = count
        activeBossSlot = bossFound
        threatArcStrength += (strongestThreat - threatArcStrength) * min(1f, dt * 8f)
        threatArcAngle = strongestAngle
    }

    private fun fireEnemyProjectile(
        sx: Float, sy: Float, sz: Float, speed: Float,
        yawOffset: Float, radius: Float, cr: Float, cg: Float, cb: Float
    ) {
        val dx = px - sx
        val dy = (py + 1.25f) - sy
        val dz = pz - sz
        val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.01f)
        val baseX = dx / len
        val baseY = dy / len
        val baseZ = dz / len
        val c = cos(yawOffset)
        val s = sin(yawOffset)
        spawnProjectile(
            friendly = false,
            x = sx, y = sy, z = sz,
            vx = (baseX * c - baseZ * s) * speed,
            vy = baseY * speed,
            vz = (baseX * s + baseZ * c) * speed,
            dmg = 1f, pierce = 0, radius = radius, life = 4.2f,
            cr = cr, cg = cg, cb = cb
        )
    }

    private fun updateProjectiles(dt: Float) {
        for (i in 0 until MAX_PROJ) {
            if (!pActive[i]) continue
            pLife[i] -= dt
            if (pLife[i] <= 0f) {
                pActive[i] = false
                continue
            }
            pX[i] += pVx[i] * dt
            pY[i] += pVy[i] * dt
            pZ[i] += pVz[i] * dt

            if (pY[i] <= 0.1f || hypot(pX[i], pZ[i]) > ARENA_RADIUS + 4f) {
                if (pY[i] <= 0.1f) spawnDecal(pX[i], pZ[i], 0.9f, 0f)
                spawnBurst(pX[i], max(0.2f, pY[i]), pZ[i], 4, pColorR[i], pColorG[i], pColorB[i], 4f)
                pActive[i] = false
                continue
            }

            if (pFriendly[i]) {
                for (e in 0 until MAX_ENEMIES) {
                    if (!eActive[e] || eDissolve[e] > 0f || pLastHit[i] == e) continue
                    val kind = EnemyKind.entries[eKind[e]]
                    val dx = pX[i] - eX[e]
                    val dy = pY[i] - eY[e]
                    val dz = pZ[i] - eZ[e]
                    val hitR = kind.radius + pRadius[i]
                    if (dx * dx + dy * dy + dz * dz < hitR * hitR) {
                        val isCrit = eMarkTimer[e] > 0f
                        damageEnemy(e, pDmg[i], isCrit = isCrit)
                        if (chainSpark && isCrit) {
                            spawnChainSpark(e, pDmg[i] * 0.45f)
                        }
                        if (slowOnHit) {
                            eSlowTimer[e] = 2.4f * slowDurationMult
                            eStatus[e] = eStatus[e] or StatusFlags.SLOWED.bit
                        }
                        if (markOnHit) {
                            eMarkTimer[e] = 3.8f
                            eStatus[e] = eStatus[e] or StatusFlags.MARKED.bit
                        }
                        if (pPierce[i] > 0) {
                            pPierce[i]--
                            pLastHit[i] = e
                            eStatus[e] = eStatus[e] or StatusFlags.PIERCED.bit
                        } else {
                            pActive[i] = false
                        }
                        break
                    }
                }
            } else {
                val dx = pX[i] - px
                val dy = pY[i] - (py + 1.25f)
                val dz = pZ[i] - pz
                val hitR = 0.72f + pRadius[i]
                if (dx * dx + dy * dy + dz * dz < hitR * hitR) {
                    pActive[i] = false
                    hurtPlayer(pX[i], pZ[i])
                }
            }
        }
    }

    private fun spawnChainSpark(originIdx: Int, dmg: Float) {
        val ox = eX[originIdx]; val oz = eZ[originIdx]
        var hits = 0
        for (j in 0 until MAX_ENEMIES) {
            if (j == originIdx || !eActive[j] || eDissolve[j] > 0f) continue
            if (hypot(eX[j] - ox, eZ[j] - oz) < 7.5f) {
                damageEnemy(j, dmg, isCrit = false)
                hits++
                if (hits >= 2) break
            }
        }
    }

    private fun damageEnemy(idx: Int, baseAmount: Float, isCrit: Boolean) {
        val kindId = eKind[idx]
        val targetKind = EnemyKind.entries[kindId]
        val isBossTarget = targetKind.isBoss
        val isEliteTarget = eElite[idx] != EliteAffix.NONE.ordinal && !isBossTarget
        val isFlyer = kindId == EnemyKind.SQUID.id || kindId == EnemyKind.ORACLE.id || kindId == EnemyKind.WRAITH.id || kindId == EnemyKind.RIFTWEAVER.id || isBossTarget
        val squidBonus = if (isFlyer) 1f + bestiaryTier(EnemyKind.SQUID) * 0.05f else 1f
        val bossBonus = if (isBossTarget) 1f + bestiaryTier(targetKind) * 0.07f else 1f
        val eliteBonus = if (isEliteTarget) eliteDamageMult else 1f
        val eliteAffix = EliteAffix.entries.getOrElse(eElite[idx]) { EliteAffix.NONE }
        if (!isBossTarget && eliteAffix == EliteAffix.PHASED && randFloat() < 0.09f) {
            val away = atan2(eZ[idx] - pz, eX[idx] - px)
            eX[idx] = (eX[idx] + cos(away) * 2.0f).coerceIn(-ARENA_RADIUS + 2f, ARENA_RADIUS - 2f)
            eZ[idx] = (eZ[idx] + sin(away) * 2.0f).coerceIn(-ARENA_RADIUS + 2f, ARENA_RADIUS - 2f)
            spawnBurst(eX[idx], eY[idx], eZ[idx], 7, 0.25f, 1.1f, 1.65f, 4.5f)
            return
        }
        val armorTaken = if (isEliteTarget && eliteAffix == EliteAffix.ARMORED) 0.64f else if (isEliteTarget && eliteAffix == EliteAffix.VOIDBOUND) 0.82f else 1f
        val rolledCrit = isCrit || randFloat() < critChance
        val oracleCritBonus = bestiaryTier(EnemyKind.ORACLE) * 0.05f

        val critMult = if (rolledCrit) {
            (if (settings.selectedClass == PlayerClass.LANCER) 2.0f else 1.38f) + oracleCritBonus
        } else 1f
        val execMult = if (executeLowHp && eHp[idx] < eMaxHp[idx] * 0.22f) 1.55f else 1f
        val finalDmg = baseAmount * critMult * execMult * squidBonus * bossBonus * eliteBonus * armorTaken
        eHp[idx] -= finalDmg
        eHitFlash[idx] = 1f
        hitMarker = 1f
        spawnDamageNumber(
            x = eX[idx] + (randFloat() - 0.5f) * 0.65f,
            y = eY[idx] + (if (isBossTarget) 2.4f else 1.35f) + (randFloat() - 0.5f) * 0.35f,
            z = eZ[idx] + (randFloat() - 0.5f) * 0.65f,
            amount = max(1, finalDmg.toInt()),
            isCrit = rolledCrit || execMult > 1.1f
        )
        audio.playHit(stereoPan(eX[idx], eZ[idx]))
        spawnBurst(eX[idx], eY[idx], eZ[idx], 5, 1.5f, 0.85f, 0.35f, 5.5f)

        if (eHp[idx] <= 0f && eDissolve[idx] == 0f) {
            eDissolve[idx] = 0.01f
            val isBoss = isBossTarget
            val isElite = eElite[idx] != 0 && !isBoss
            val wasMarked = eMarkTimer[idx] > 0f
            kills++
            if (kindId in runKillsByKind.indices) {
                runKillsByKind[kindId]++
            }

            // Reaper passive: close kill shield siphon
            if (settings.selectedClass == PlayerClass.REAPER && hypot(eX[idx] - px, eZ[idx] - pz) < 7.5f) {
                closeKillsCounter++
                if (closeKillsCounter >= 12) {
                    closeKillsCounter = 0
                    shield = min(maxShield, shield + 1f)
                    showSubtitle("ŻNIWO BLISKOŚCI: +1 TARCZA", 1.5f)
                }
            }

            // Oracle Hunter passive: marked enemy bursts shards
            if (settings.selectedClass == PlayerClass.ORACLE_HUNTER && wasMarked) {
                spawnChainSpark(idx, 24f * dmgMult)
            }

            if (isBoss) {
                bossesKilled++
                hitstopTimer = 0.09f
                slowMoTimer = 0.32f
                shakeMag = 1.25f
                weaponRecoil = 1.0f
                fovDeg = min(98f, fovDeg + 4.2f)
                shockwaveDistort = 1.0f
                maxShield += 1f
                shield = maxShield
                triggerRipple(eX[idx], eZ[idx], 1.8f, 1.1f, 0.32f, 1.8f)
                spawnDecal(eX[idx], eZ[idx], 6.8f, 2f)
                spawnBurst(eX[idx], eY[idx], eZ[idx], 72, 2.2f, 1.2f, 0.32f, 14f)
                showSubtitle("${targetKind.title.uppercase()} POKONANY! +1 MAKS. TARCZA", 2.8f)
                audio.playBossDeath()
                for (g in 0 until 7) {
                    spawnGem(
                        eX[idx] + (randFloat() - 0.5f) * 3.2f,
                        max(1.0f, eY[idx] * 0.5f),
                        eZ[idx] + (randFloat() - 0.5f) * 3.2f,
                        if (g == 0) 99 else 3
                    )
                }
            } else if (isElite) {
                elitesKilled++
                if (EliteAffix.entries.getOrElse(eElite[idx]) { EliteAffix.NONE } == EliteAffix.BROOD) {
                    if (activeEnemyCount < MAX_ENEMIES - 2) {
                        spawnRandomEnemy(forceElite = false)
                        spawnRandomEnemy(forceElite = false)
                        showSubtitle("ROJOWA ELITA · OSTATNI WYLĘG", 1.6f)
                    }
                }
                hitstopTimer = max(hitstopTimer, 0.045f)
                shakeMag = max(shakeMag, 0.72f)
                weaponRecoil = max(weaponRecoil, 1.0f)
                fovDeg = min(96f, fovDeg + 2.8f)
                spawnDecal(eX[idx], eZ[idx], 3.4f, 1f)
                spawnBurst(eX[idx], eY[idx], eZ[idx], 28, 1.9f, 0.65f, 0.2f, 8.8f)
                // Drop crimson Blood Vitality Orb!
                spawnGem(eX[idx], max(0.7f, eY[idx]), eZ[idx], 99)
                for (g in 0 until 3) {
                    spawnGem(
                        eX[idx] + (randFloat() - 0.5f) * 1.1f,
                        max(0.6f, eY[idx]),
                        eZ[idx] + (randFloat() - 0.5f) * 1.1f,
                        2
                    )
                }
                audio.playEnemyDeath(stereoPan(eX[idx], eZ[idx]), true)
            } else {
                // Crisp short kill hitstop & punchy recoil kick on regular kills
                hitstopTimer = max(hitstopTimer, 0.024f)
                weaponRecoil = max(weaponRecoil, 0.92f)
                shakeMag = max(shakeMag, 0.28f)
                fovDeg = min(94f, fovDeg + 1.8f)
                audio.playEnemyDeath(stereoPan(eX[idx], eZ[idx]), false)
                spawnBurst(eX[idx], eY[idx], eZ[idx], 15, 1.9f, 0.65f, 0.2f, 8.2f)
                val gemCount = 1 + if (eKind[idx] == EnemyKind.ORACLE.id || eKind[idx] == EnemyKind.CULTIST.id) 1 else 0
                for (g in 0 until gemCount) {
                    spawnGem(
                        eX[idx] + (randFloat() - 0.5f) * 0.8f,
                        max(0.6f, eY[idx]),
                        eZ[idx] + (randFloat() - 0.5f) * 0.8f,
                        1
                    )
                }
            }
            ultCharge = min(1f, ultCharge + if (isBoss) 0.55f else if (isElite) 0.18f else 0.055f)
            streak++
            streakTimer = 4.6f
            maxStreak = max(maxStreak, streak)
        }
    }

    private fun spawnDamageNumber(x: Float, y: Float, z: Float, amount: Int, isCrit: Boolean) {
        val slot = dnCursor
        dnCursor = (dnCursor + 1) % MAX_DMG_NUMS
        dnActive[slot] = true
        dnX[slot] = x
        dnY[slot] = y
        dnZ[slot] = z
        dnVy[slot] = if (isCrit) 2.6f else 1.9f
        dnAmount[slot] = amount
        dnCrit[slot] = isCrit
        val maxL = if (isCrit) 0.92f else 0.68f
        dnLife[slot] = maxL
        dnMaxLife[slot] = maxL
    }

    private fun updateDamageNumbers(dt: Float) {
        for (i in 0 until MAX_DMG_NUMS) {
            if (!dnActive[i]) continue
            dnLife[i] -= dt
            if (dnLife[i] <= 0f) {
                dnActive[i] = false
                continue
            }
            dnY[i] += dnVy[i] * dt
            dnVy[i] *= (1f - min(1f, dt * 3.0f))
        }
    }

    private fun hurtPlayer(srcX: Float, srcZ: Float) {
        if (invulnTimer > 0f || mode != GameMode.PLAYING) return
        shield -= 1f
        invulnTimer = 0.95f
        damageFlash = 1.0f
        chromaticAberration = 0.72f
        shakeMag = max(shakeMag, 0.88f)
        audio.playHurt(stereoPan(srcX, srcZ))

        if (shield <= 0f) {
            mode = GameMode.DEAD
            val archonBonusShards = runKillsByKind[EnemyKind.ARCHON.id] * bestiaryTier(EnemyKind.ARCHON) * 12 +
                runKillsByKind[EnemyKind.GATEKEEPER.id] * bestiaryTier(EnemyKind.GATEKEEPER) * 18
            val cultistShardMult = 1f + bestiaryTier(EnemyKind.CULTIST) * 0.06f
            val baseShards = (kills * 2 + elitesKilled * 14 + bossesKilled * 60 + wave * 6 + (maxStreak / 2)).coerceAtLeast(10)
            val shardsEarned = ((baseShards + archonBonusShards) * cultistShardMult).toInt()

            val runKillsMap = mutableMapOf<String, Int>()
            val newTiers = mutableListOf<String>()
            for (k in EnemyKind.entries) {
                val gained = runKillsByKind[k.id]
                if (gained > 0) {
                    runKillsMap[k.name] = gained
                    val prevTotal = bestiaryKills[k.name] ?: 0
                    val prevTier = k.bestiaryTierFor(prevTotal)
                    val nextTier = k.bestiaryTierFor(prevTotal + gained)
                    if (nextTier > prevTier) {
                        val roman = when (nextTier) {
                            1 -> "I"
                            2 -> "II"
                            else -> "III"
                        }
                        newTiers.add("${k.title.uppercase()} $roman")
                    }
                }
            }

            val isNewPb = runTime > bestTimeSec
            val res = RunResult(
                timeSec = runTime,
                previousBestSec = bestTimeSec,
                isNewPb = isNewPb,
                kills = kills,
                elitesKilled = elitesKilled,
                bossesKilled = bossesKilled,
                maxStreak = maxStreak,
                waveReached = wave,
                eliteSeed = eliteSeed,
                playerClass = settings.selectedClass,
                arena = settings.arena,
                ashShardsEarned = shardsEarned,
                perfectDashes = perfectDashes,
                parries = parries,
                maxTempo = maxTempoReached,
                killsByKind = runKillsMap,
                newBestiaryTiers = newTiers
            )
            lastResult = res
            if (!resultSent) {
                resultSent = true
                onRunFinished(res)
            }
        } else {
            showSubtitle("TARCZA OSŁABŁA", 1.3f)
        }
    }

    private fun updateGems(dt: Float) {
        val magnetRange = 6.5f + gemMagnetBonus + bloodEmber * 2.8f + (if (pylonBoostActive) 3.5f else 0f)
        for (i in 0 until MAX_GEMS) {
            if (!gActive[i]) continue
            gLife[i] -= dt
            gPhase[i] += dt * 4.5f
            if (gLife[i] <= 0f) { gActive[i] = false; continue }

            val dx = px - gX[i]
            val dz = pz - gZ[i]
            val d = hypot(dx, dz)
            if (d < magnetRange && d > 0.01f) {
                val pull = 13f + (magnetRange - d) * 2.6f
                gX[i] += (dx / d) * pull * dt
                gZ[i] += (dz / d) * pull * dt
                gY[i] += (1.1f - gY[i]) * min(1f, dt * 6f)
            } else {
                gVy[i] -= 12f * dt
                gY[i] += gVy[i] * dt
                if (gY[i] < 0.45f) { gY[i] = 0.45f; gVy[i] = 0f }
            }

            if (d < 1.25f) {
                val v = gValue[i]
                gActive[i] = false
                if (v == 99) {
                    // Crimson Blood Vitality Orb!
                    if (shield < maxShield) {
                        shield = min(maxShield, shield + 1f)
                        showSubtitle("KRWAWY KLEJNOT: +1 TARCZA", 1.4f)
                    } else {
                        ultCharge = min(1f, ultCharge + 0.30f)
                        showSubtitle("KRWAWY KLEJNOT: +30% ULT", 1.4f)
                    }
                    audio.playUpgrade()
                } else {
                    gems += v
                    xp += v * (if (eclipseXpBoost) 1.35f else 1f)
                    streak++
                    streakTimer = 4.6f
                    maxStreak = max(maxStreak, streak)
                    lastFlashR = 0.96f
                    lastFlashG = 0.72f
                    lastFlashB = 0.28f
                    lastFlashStrength = max(lastFlashStrength, 0.35f)
                    audio.playGem(streak, stereoPan(gX[i], gZ[i]))
                    if (xp >= xpToNext) {
                        xp -= xpToNext
                        level++
                        xpToNext = 7f + level * 4.2f
                        presentChoices()
                    }
                }
            }
        }
    }

    private fun presentChoices() {
        val isPact = level % 3 == 0
        val pool = if (isPact) {
            listOf(
                UpgradeOption("pact_blood", ChoiceKind.PACT, "PAKT KRWI", "Krwawy Dar", "+48% obrażeń · −1 tarcza", 0xFFE83340),
                UpgradeOption("pact_whisper", ChoiceKind.PACT, "PAKT SZEPTU", "Szept Otchłani", "+22% prędkość · szybkie ULT i fale", 0xFFC77DFF),
                UpgradeOption("pact_shadow", ChoiceKind.PACT, "PAKT CIENIA", "Zasłona Cienia", "+32% szybkostrzelność · +7 j. magnes", 0xFF2DCAD9)
            )
        } else {
            listOf(
                UpgradeOption("evo_lance", ChoiceKind.EVOLUTION, "EWOLUCJA", "Lanca", "+2 przebicia · +18% obrażeń", 0xFF2DCAD9),
                UpgradeOption("evo_sickle", ChoiceKind.EVOLUTION, "EWOLUCJA", "Sierp", "Spowalnia wrogów · +12% tempo", 0xFFE83340),
                UpgradeOption("evo_star", ChoiceKind.EVOLUTION, "EWOLUCJA", "Gwiazda", "Piętnuje cele (kryty) · magnes", 0xFFFFC86B),
                UpgradeOption("evo_aegis", ChoiceKind.EVOLUTION, "EWOLUCJA", "Tarcza Fazowa", "+1 maks. tarcza i odnowienie", 0xFF2DCAD9),
                UpgradeOption("evo_ember", ChoiceKind.EVOLUTION, "EWOLUCJA", "Żar Serii", "+24% szybkostrzelność · moc Żaru", 0xFFE89B3C),
                UpgradeOption("evo_bell", ChoiceKind.EVOLUTION, "EWOLUCJA", "Echo Dzwonu", "Szybsze odnowienie Dzwonu", 0xFFC77DFF),
                UpgradeOption("evo_twin", ChoiceKind.EVOLUTION, "EWOLUCJA", "Bliźniacze Strzały", "+1 pocisk w salwie · +8% obrażeń", 0xFFFFCF75),
                UpgradeOption("evo_venom", ChoiceKind.EVOLUTION, "EWOLUCJA", "Żądło Pustki", "Egzekucja (+55% poniżej 22% HP)", 0xFFE83340),
                UpgradeOption("evo_spark", ChoiceKind.EVOLUTION, "EWOLUCJA", "Grzmot Serii", "Łańcuchowy przeskok iskry przy krycie", 0xFF39D2C0),
                UpgradeOption("evo_eclipse", ChoiceKind.EVOLUTION, "EWOLUCJA", "Sfera Zaćmienia", "+35% XP z klejnotów · +6 j. magnes", 0xFFC77DFF),
                UpgradeOption("evo_bastion", ChoiceKind.EVOLUTION, "EWOLUCJA", "Korona Bazaltu", "Dzwon odnawia +1 tarczę · +1 maks.", 0xFF2DCAD9),
                UpgradeOption("evo_hunter", ChoiceKind.EVOLUTION, "EWOLUCJA", "Instynkt Łowcy", "+32% obrażeń w elity · łatwiej rozrywać pancerz", 0xFFFFB703),
                UpgradeOption("evo_arsenal", ChoiceKind.EVOLUTION, "EWOLUCJA", "Arsenał Reliktów", "+38% mocy alt-strzału · −12% odnowienia", 0xFF39D2C0),
                UpgradeOption("evo_tempest", ChoiceKind.EVOLUTION, "EWOLUCJA", "Burza Żaru", "+13% szybkostrzelność · +8% ruch", 0xFFE89B3C),
                UpgradeOption("evo_frost", ChoiceKind.EVOLUTION, "EWOLUCJA", "Rdzeń Mrozu", "Dłuższe spowolnienie trafionych celów", 0xFF65C8FF),
                UpgradeOption("evo_phase", ChoiceKind.EVOLUTION, "EWOLUCJA", "Krok Fazowy", "−22% odnowienia zrywu · +1 tarcza", 0xFF39D2C0),
                UpgradeOption("evo_crit", ChoiceKind.EVOLUTION, "EWOLUCJA", "Oko Egzekutora", "+13% szansy na trafienie krytyczne", 0xFFFFCF75)
            )
        }
        activeChoices = pool.shuffled().take(3)
        mode = GameMode.CHOICE
        audio.setPaused(true)
    }

    private fun applySoftAimAssist(dt: Float) {
        var bestAngle = 0.24f
        var bestYawDelta = 0f
        for (i in 0 until MAX_ENEMIES) {
            if (!eActive[i] || eDissolve[i] > 0f) continue
            val targetYaw = atan2(-(eX[i] - px), -(eZ[i] - pz))
            val dYaw = wrapAngle(targetYaw - yaw)
            if (abs(dYaw) < bestAngle) {
                bestAngle = abs(dYaw)
                bestYawDelta = dYaw
            }
        }
        yaw += bestYawDelta * min(1f, dt * 4.4f)
    }

    private fun updateRipplesAndDecals(dt: Float) {
        for (i in 0 until MAX_RIPPLES) {
            if (ripStrength[i] > 0f) {
                ripRadius[i] += dt * 24f
                ripStrength[i] = max(0f, ripStrength[i] - dt * 0.72f)
            }
        }
        for (i in 0 until MAX_DECALS) {
            if (decAlpha[i] > 0f) {
                decAlpha[i] = max(0f, decAlpha[i] - dt * 0.08f)
            }
        }
    }

    private fun updateParticlesOnly(dt: Float) {
        for (i in 0 until MAX_PARTICLES) {
            if (!ptActive[i]) continue
            ptLife[i] -= dt
            if (ptLife[i] <= 0f) {
                if (i < 96) {
                    respawnAmbientAsh(i)
                } else {
                    ptActive[i] = false
                }
                continue
            }
            ptX[i] += ptVx[i] * dt
            ptY[i] += ptVy[i] * dt
            ptZ[i] += ptVz[i] * dt
            if (i >= 96) {
                ptVy[i] -= 7.5f * dt
            }
        }
    }

    private fun seedAmbientAsh() {
        for (i in 0 until 96) {
            respawnAmbientAsh(i)
        }
    }

    private fun respawnAmbientAsh(i: Int) {
        ptActive[i] = true
        if (i >= 48) {
            // Dedicated rising flame sparks & ember smoke from the 6 arena braziers (zero extra allocations!)
            val bIdx = i % 6
            val angle = (bIdx / 6f) * 6.28318f + 0.52f
            val bx = cos(angle) * 21.6f
            val bz = sin(angle) * 21.6f
            ptX[i] = bx + (randFloat() - 0.5f) * 1.1f
            ptY[i] = 2.65f + randFloat() * 0.8f
            ptZ[i] = bz + (randFloat() - 0.5f) * 1.1f
            ptVx[i] = (randFloat() - 0.5f) * 0.9f
            ptVy[i] = 2.4f + randFloat() * 2.2f
            ptVz[i] = (randFloat() - 0.5f) * 0.9f
            ptMaxLife[i] = 0.85f + randFloat() * 1.25f
            ptLife[i] = ptMaxLife[i]
            val isSmoke = (i % 4 == 0)
            if (isSmoke) {
                ptSize[i] = 0.22f + randFloat() * 0.24f
                ptR[i] = 0.14f; ptG[i] = 0.08f; ptB[i] = 0.07f
            } else {
                ptSize[i] = 0.07f + randFloat() * 0.10f
                ptR[i] = 2.4f; ptG[i] = 0.92f + randFloat() * 0.55f; ptB[i] = 0.16f
            }
            return
        }
        val a = randFloat() * 6.283f
        val r = randFloat() * 24f
        ptX[i] = cos(a) * r
        ptY[i] = 0.5f + randFloat() * 14f
        ptZ[i] = sin(a) * r
        ptVx[i] = (randFloat() - 0.5f) * 1.1f
        ptVy[i] = 0.45f + randFloat() * 0.8f
        ptVz[i] = (randFloat() - 0.5f) * 1.1f
        ptMaxLife[i] = 4f + randFloat() * 5f
        ptLife[i] = ptMaxLife[i]
        ptSize[i] = 0.06f + randFloat() * 0.11f
        val ember = randFloat() > 0.35f
        if (ember) {
            ptR[i] = 2.0f; ptG[i] = 0.68f; ptB[i] = 0.16f
        } else {
            ptR[i] = 1.25f; ptG[i] = 0.18f; ptB[i] = 0.12f
        }
    }

    private fun spawnBurst(x: Float, y: Float, z: Float, count: Int, r: Float, g: Float, b: Float, speed: Float) {
        val cap = settings.quality.maxParticles
        for (n in 0 until count) {
            val slot = 96 + (ptCursor % (cap - 96).coerceAtLeast(32))
            ptCursor++
            ptActive[slot] = true
            ptX[slot] = x
            ptY[slot] = y
            ptZ[slot] = z
            ptVx[slot] = (randFloat() - 0.5f) * speed * 2f
            ptVy[slot] = (randFloat() * 0.9f + 0.15f) * speed
            ptVz[slot] = (randFloat() - 0.5f) * speed * 2f
            ptMaxLife[slot] = 0.35f + randFloat() * 0.48f
            ptLife[slot] = ptMaxLife[slot]
            ptSize[slot] = 0.12f + randFloat() * 0.18f
            ptR[slot] = r; ptG[slot] = g; ptB[slot] = b
        }
    }

    private fun spawnProjectile(
        friendly: Boolean, x: Float, y: Float, z: Float,
        vx: Float, vy: Float, vz: Float, dmg: Float,
        pierce: Int, radius: Float, life: Float,
        cr: Float, cg: Float, cb: Float
    ) {
        for (i in 0 until MAX_PROJ) {
            if (!pActive[i]) {
                pActive[i] = true
                pFriendly[i] = friendly
                pX[i] = x; pY[i] = y; pZ[i] = z
                pVx[i] = vx; pVy[i] = vy; pVz[i] = vz
                pDmg[i] = dmg; pPierce[i] = pierce
                pRadius[i] = radius; pLife[i] = life
                pColorR[i] = cr; pColorG[i] = cg; pColorB[i] = cb
                pLastHit[i] = -1
                return
            }
        }
    }

    private fun spawnGem(x: Float, y: Float, z: Float, value: Int) {
        for (i in 0 until MAX_GEMS) {
            if (!gActive[i]) {
                gActive[i] = true
                gX[i] = x; gY[i] = y; gZ[i] = z
                gVy[i] = 4.4f
                gLife[i] = 16f
                gValue[i] = value
                gPhase[i] = randFloat() * 6.28f
                return
            }
        }
    }

    private fun triggerRipple(x: Float, z: Float, r: Float, g: Float, b: Float, strength: Float) {
        val idx = ripCursor % MAX_RIPPLES
        ripCursor++
        ripX[idx] = x; ripZ[idx] = z
        ripRadius[idx] = 0.5f
        ripStrength[idx] = strength
        ripColorR[idx] = r; ripColorG[idx] = g; ripColorB[idx] = b
    }

    private fun spawnDecal(x: Float, z: Float, radius: Float, kind: Float) {
        val idx = decCursor % MAX_DECALS
        decCursor++
        decX[idx] = x; decZ[idx] = z
        decRadius[idx] = radius
        decAlpha[idx] = 0.9f
        decKind[idx] = kind
    }

    private fun showSubtitle(text: String, duration: Float) {
        subtitleText = text
        subtitleTimer = duration
    }

    private fun resetPools() {
        eActive.fill(false)
        pActive.fill(false)
        hActive.fill(false)
        gActive.fill(false)
        dnActive.fill(false)
        ripStrength.fill(0f)
        decAlpha.fill(0f)
        activeEnemyCount = 0
        activeBossSlot = -1
        for (i in 96 until MAX_PARTICLES) ptActive[i] = false
    }

    fun shouldPublishSnapshot(): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastSnapshotMs >= 42L) {
            lastSnapshotMs = now
            return true
        }
        return false
    }

    private fun computeRadarBlips(): List<RadarBlipHud> {
        if (mode != GameMode.PLAYING) return emptyList()
        val maxRange = 28f
        val fwdX = -sin(yaw)
        val fwdZ = -cos(yaw)
        val rightX = cos(yaw)
        val rightZ = -sin(yaw)
        val candidates = ArrayList<Pair<Float, RadarBlipHud>>(12)
        for (i in 0 until MAX_ENEMIES) {
            if (!eActive[i] || eDissolve[i] > 0f) continue
            val dx = eX[i] - px
            val dz = eZ[i] - pz
            val dist = hypot(dx, dz)
            if (dist < 0.4f) continue
            val fwdDot = dx * fwdX + dz * fwdZ
            val rightDot = dx * rightX + dz * rightZ
            val relAngle = atan2(rightDot, fwdDot) // 0 = ahead, +PI/2 = right, PI = behind
            val isPriority = eElite[i] != EliteAffix.NONE.ordinal || EnemyKind.entries[eKind[i]].isBoss || eKind[i] >= EnemyKind.MORTAR.id
            candidates.add(dist to RadarBlipHud(relAngle, (dist / maxRange).coerceIn(0.18f, 1f), isPriority))
        }
        if (candidates.isEmpty()) return emptyList()
        candidates.sortBy { it.first }
        return candidates.take(10).map { it.second }
    }

    fun buildSnapshot(
        fpsEstimate: Int,
        hdrActive: Boolean,
        damageNumbers: List<DamageNumberHud> = emptyList(),
        enemyMarkers: List<EnemyMarkerHud> = emptyList()
    ): HudSnapshot {
        val bIdx = activeBossSlot
        val bValid = bIdx in 0 until MAX_ENEMIES && eActive[bIdx] && eDissolve[bIdx] <= 0f
        val cutDur = if (mode == GameMode.CUTSCENE_BOSS) BOSS_CUTSCENE_DURATION else INTRO_CUTSCENE_DURATION
        return HudSnapshot(
            mode = mode,
            timeSec = runTime,
            wave = wave,
            gems = gems,
            xpProgress = (xp / xpToNext).coerceIn(0f, 1f),
            level = level,
            streak = streak,
            bloodEmber = bloodEmber,
            tempoMultiplier = tempoMultiplier,
            adrenalineActive = adrenalineActive,
            pylonBoostActive = pylonBoostActive,
            jumpsRemaining = jumpsRemaining,
            shield = shield,
            maxShield = maxShield,
            ultCharge = ultCharge,
            bellCharge = bellCharge,
            dashCharge = (1f - dashCooldown / dashCooldownBase).coerceIn(0f, 1f),
            kills = kills,
            elitesKilled = elitesKilled,
            bossesKilled = bossesKilled,
            enemyCount = activeEnemyCount,
            eliteSeed = eliteSeed,
            hitMarker = hitMarker,
            damageFlash = damageFlash,
            perfectDashFlash = perfectDashFlash,
            parryFlash = parryFlash,
            threatArcAngleRad = threatArcAngle,
            threatArcStrength = if (settings.threatArc) threatArcStrength else 0f,
            bossActive = bValid,
            bossName = if (bValid) "${EnemyKind.entries[eKind[bIdx]].title.uppercase()} · FAZA ${eBossPhase[bIdx]}" else "",
            bossHpRatio = if (bValid) (eHp[bIdx] / max(1f, eMaxHp[bIdx])).coerceIn(0f, 1f) else 0f,
            bossPhase = if (bValid) eBossPhase[bIdx] else 1,
            subtitleText = subtitleText,
            subtitleAlpha = (subtitleTimer / 0.5f).coerceIn(0f, 1f),
            cutsceneProgress = (cutsceneTimer / cutDur).coerceIn(0f, 1f),
            cutsceneAct = cutsceneAct,
            cutsceneTitle = cutsceneTitle,
            cutsceneSubtitle = cutsceneSubtitle,
            choices = activeChoices,
            result = lastResult,
            activeEvolutions = activeEvolutions.toList(),
            activePacts = activePacts.toList(),
            activeSynergies = activeSynergies.toList(),
            codexKind = codexKind,
            fpsEstimate = fpsEstimate,
            hdrActive = hdrActive,
            damageNumbers = damageNumbers,
            enemyMarkers = enemyMarkers,
            radarBlips = computeRadarBlips(),
            altFireCharge = (1f - altFireCooldown / altFireCooldownBase).coerceIn(0f, 1f),
            altFireLabel = settings.selectedClass.altFireName(),
            altFireDescription = settings.selectedClass.altFireDescription(),
            classAbilityHint = "${settings.selectedClass.passiveTitle}: ${settings.selectedClass.passiveDesc}",
            worldEventLabel = if (eventRemaining > 0f) eventLabel else "",
            worldEventProgress = worldEventProgress
        )
    }

    private fun stereoPan(worldX: Float, worldZ: Float): Float {
        val dx = worldX - px
        val dz = worldZ - pz
        val len = hypot(dx, dz).coerceAtLeast(0.01f)
        val rX = cos(yaw)
        val rZ = -sin(yaw)
        return ((dx * rX + dz * rZ) / len).coerceIn(-1f, 1f)
    }

    private fun wrapAngle(a: Float): Float {
        var r = a
        while (r > PI.toFloat()) r -= (PI * 2.0).toFloat()
        while (r < -PI.toFloat()) r += (PI * 2.0).toFloat()
        return r
    }

    private fun randFloat(): Float {
        rngState = rngState * 6364136223846793005UL + 1442695040888963407UL
        return ((rngState shr 40).toLong() and 0xFFFFFFL).toFloat() / 0x1000000L.toFloat()
    }

    private fun nextEliteRandInt(bound: Int): Int {
        eliteRngState = eliteRngState * 6364136223846793005UL + 1442695040888963407UL
        return (((eliteRngState shr 33).toLong() and 0x7FFFFFFFL) % bound).toInt()
    }
}
