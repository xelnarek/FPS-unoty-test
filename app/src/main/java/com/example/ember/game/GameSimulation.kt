package com.example.ember.game

import com.example.ember.audio.AudioEngine3D
import com.example.ember.model.ArenaMutator
import com.example.ember.model.ArenaType
import com.example.ember.model.Artifact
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
import com.example.ember.model.RadarBlipHud
import com.example.ember.model.RunResult
import com.example.ember.model.StatusFlags
import com.example.ember.model.SynergyDef
import com.example.ember.model.UpgradeOption
import com.example.ember.model.UpgradeRarity
import com.example.ember.model.WeaponDef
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
    private val onRunFinished: (RunResult) -> Unit,
    private val onNarrate: (String, Boolean) -> Unit = { _, _ -> }
) {
    companion object {
        const val ARENA_RADIUS = 24f // 24-unit ritual platform threshold
        const val PLAYER_EYE_HEIGHT = 1.92f
        const val MAX_ENEMIES = 72
        const val MAX_PROJ = 240
        const val MAX_GEMS = 160
        const val MAX_RELICS = 3
        const val MAX_PARTICLES = 960
        const val MAX_RIPPLES = 4
        const val MAX_DECALS = 16
        const val MAX_DMG_NUMS = 24
        const val MAX_HAZARDS = 8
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
    var maxJumps = 2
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
    var altFireCharge = 1f
    var fireTimer = 0f
    var hitstopTimer = 0f
    var slowMoTimer = 0f
    var closeKillsCounter = 0
    var leechKillsCounter = 0
    var frenzyTimer = 0f
    private var relicSpawnTimer = 14f
    private var airSlamArmed = false
    private var burnAuraTimer = 0f

    // Roguelike Shrine / Artifact Chest on arena
    var shrineActive = false
    var shrineX = 0f
    var shrineZ = 0f
    var shrineKind = 0 // 0 = Artifact Chest, 1 = Blood Shrine, 2 = Sanctuary Blessing
    private var shrineSpawnTimer = 19f

    // Dynamic camera & weapon feel
    var fovDeg = 76f
    var strafeTilt = 0f
    var landingDip = 0f
    var weaponRecoil = 0f
    var weaponSwayX = 0f
    var weaponSwayY = 0f
    var shakeMag = 0f
    var walkBobPhase = 0f
    var bloodEmber = 0f
    var tempoMultiplier = 1f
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
    var heavyDamageDistort = 0f
    var criticalHealthIntensity = 0f
    var weaponImpactIntensity = 0f
    var weaponImpactX = 0f
    var weaponImpactY = 1.2f
    var weaponImpactZ = 0f
    var weaponImpactColorR = 1.4f
    var weaponImpactColorG = 0.55f
    var weaponImpactColorB = 0.25f
    var weaponImpactAge = 0f
    var weaponFirePulse = 0f
    var weaponFireAberration = 0f
    var weaponFireColorR = 1.4f
    var weaponFireColorG = 0.72f
    var weaponFireColorB = 0.28f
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
    var atmosphereArc = 0f
    var activeBossSlot = -1
    var activeMiniBossSlot = -1
    var lastBossWave = 0
    var lastMiniBossWave = 0
    var rerollsRemaining = 2
    var currentMutator = ArenaMutator.NONE
    private var currentChoicePoolMode = ChoiceKind.EVOLUTION

    // Active modifiers from Evolutions, Pacts, Synergies, Artifacts & Meta Altar
    private var dmgMult = 1f
    private var fireRateMult = 1f
    private var moveMult = 1f
    private var gemMagnetBonus = 0f
    private var pierceCount = 0
    private var critBonusMult = 0f
    private var altFireCdMult = 1f
    private var altFireDmgMult = 1f
    private var altFireNova = false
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
    private var sunBurnAura = false
    private var vitalLeechPerk = false
    private var titanSlayer = false
    private var parryBoost = false
    private var berserkTempo = false
    private var ultSurge = false
    private var frostNovaPerk = false
    private var bloodNovaPerk = false
    private var ricochetPerk = false
    private var altEchoPerk = false
    private var synBloodLance = false
    private var synBellJudgment = false
    private var synEmberStorm = false
    private var synNightEclipse = false
    private var synAlchemistJudgment = false
    private var synGoldenVampire = false
    private var synImmortalBastion = false
    private var synShardStorm = false
    private var synPrismRicochet = false
    private var synFrostCataclysm = false
    private var synBloodEcho = false
    private var synOracleHeart = false
    private var synEternalLoop = false
    private var synPhantomFlight = false
    private var inNovaBurst = false
    private var critChance = 0f
    var runWeaponLevel = 1
    private var vitalityDropCounter = 0

    // Wave Contracts ("Kontrakt Fali")
    private var contractKind = 0 // 0 = kills, 1 = crits, 2 = alt/bell hits
    private var contractProgress = 0
    private var contractTarget = 6
    private var contractDone = false
    private var contractsCompleted = 0
    private var contractShardsBonus = 0

    val activeEvolutions = mutableListOf<String>()
    val activePacts = mutableListOf<String>()
    val activeSynergies = mutableListOf<String>()
    val activeArtifacts = mutableListOf<Artifact>()

    // Feedback, subtitles & offline Narrator
    var hitMarker = 0f
    var damageFlash = 0f
    var threatArcAngle = 0f
    var threatArcStrength = 0f
    private var subtitleText = ""
    private var subtitleTimer = 0f
    private var narratorBanner = ""
    private var narratorBannerTimer = 0f

    private var lastAdrenalineMilestone = 0
    private var lowShieldNarrated = false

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

    // Projectiles pool
    val pActive = BooleanArray(MAX_PROJ)
    val pFriendly = BooleanArray(MAX_PROJ)
    val pHoming = BooleanArray(MAX_PROJ)
    val pExplosive = FloatArray(MAX_PROJ)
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

    // XP Gems pool (gValue == 99 denotes Crimson Blood Vitality Orb!)
    val gActive = BooleanArray(MAX_GEMS)
    val gX = FloatArray(MAX_GEMS)
    val gY = FloatArray(MAX_GEMS)
    val gZ = FloatArray(MAX_GEMS)
    val gVy = FloatArray(MAX_GEMS)
    val gLife = FloatArray(MAX_GEMS)
    val gValue = IntArray(MAX_GEMS)
    val gPhase = FloatArray(MAX_GEMS)

    // Floating Ritual Relics (0 = Fury, 1 = Blood, 2 = Storm)
    val relActive = BooleanArray(MAX_RELICS)
    val relX = FloatArray(MAX_RELICS)
    val relZ = FloatArray(MAX_RELICS)
    val relKind = IntArray(MAX_RELICS)
    val relLife = FloatArray(MAX_RELICS)

    // Arena hazard pylons & telegraphs
    val hActive = BooleanArray(MAX_HAZARDS)
    val hTimer = FloatArray(MAX_HAZARDS)
    val hAngle = FloatArray(MAX_HAZARDS)
    val hX = FloatArray(MAX_HAZARDS)
    val hZ = FloatArray(MAX_HAZARDS)
    val hRadius = FloatArray(MAX_HAZARDS)
    val hType = IntArray(MAX_HAZARDS)

    var worldEventLabel: String = ""
    var worldEventProgress: Float = 0f

    // Floating 3D damage numbers pool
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

    // Floor reactive ripples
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
    val decKind = FloatArray(MAX_DECALS)
    private var decCursor = 0

    val pylonAngles = floatArrayOf(0.785f, 2.356f, 3.927f, 5.498f)
    val pylonRadius = 11.5f

    init {
        seedAmbientAsh()
    }

    private fun metaRank(u: MetaUpgrade): Int = (metaRanks[u.name] ?: 0).coerceIn(0, u.maxRank)
    private fun hasArtifact(a: Artifact): Boolean = activeArtifacts.contains(a)

    private fun narrate(line: String, urgent: Boolean = false, duration: Float = 3.8f) {
        narratorBanner = line
        narratorBannerTimer = duration
        onNarrate(line, urgent)
    }

    fun startIntroCutscene(launchRunAfter: Boolean) {
        pendingRunAfterIntro = launchRunAfter
        cutsceneTimer = 0f
        cutsceneAct = 0
        cutsceneTitle = "ZAĆMIENIE OTCHŁANI"
        cutsceneSubtitle = "Gdy zgasło ostatnie słońce, Otchłań otworzyła oko."
        mode = GameMode.CUTSCENE_INTRO
        audio.setPaused(false)
        audio.playCutsceneChord(1.0f)
        narrate("Gdy zgasło ostatnie słońce, Otchłań otworzyła swoje oko.", urgent = true, duration = 3.2f)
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
        val wep = settings.effectiveWeapon()
        resetPools()
        px = 0f; py = 0f; pz = 11.5f
        vx = 0f; vy = 0f; vz = 0f
        yaw = 0f; pitch = -0.02f
        grounded = true
        maxJumps = 2
        jumpsRemaining = maxJumps
        coyoteTimer = 0f
        jumpBufferTimer = 0f
        dashBufferTimer = 0f
        dashTimer = 0f
        dashCooldown = 0f
        val wraithTier = bestiaryTier(EnemyKind.WRAITH)
        dashCooldownBase = (if (pc == PlayerClass.WANDERER) 0.88f else 1.12f) * (1f - wraithTier * 0.06f)

        val shellRank = metaRank(MetaUpgrade.WARD_SHELL)
        val bonusShield = (if (shellRank >= 3) 1f else 0f) + (if (shellRank >= 5) 1f else 0f)
        maxShield = pc.maxShield + bonusShield + settings.difficulty.bonusShield
        shield = maxShield
        invulnTimer = 1.6f
        ultCharge = (0.20f + metaRank(MetaUpgrade.ECLIPSE_WILL) * 0.12f).coerceAtMost(1f)
        ultActiveTimer = 0f
        bellCharge = 1f
        altFireCharge = 1f
        fireTimer = 0f
        hitstopTimer = 0f
        slowMoTimer = 0f
        closeKillsCounter = 0
        leechKillsCounter = 0
        frenzyTimer = 0f
        relicSpawnTimer = 14f
        shrineActive = false
        shrineSpawnTimer = 16f
        airSlamArmed = false
        burnAuraTimer = 0f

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
        heavyDamageDistort = 0f
        criticalHealthIntensity = 0f
        weaponImpactIntensity = 0f
        weaponImpactX = 0f
        weaponImpactY = 1.2f
        weaponImpactZ = 0f
        weaponImpactColorR = 1.4f
        weaponImpactColorG = 0.55f
        weaponImpactColorB = 0.25f
        weaponImpactAge = 0f
        weaponFirePulse = 0f
        weaponFireAberration = 0f
        weaponFireColorR = 1.4f
        weaponFireColorG = 0.72f
        weaponFireColorB = 0.28f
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
        lowShieldNarrated = false
        activeBossSlot = -1
        activeMiniBossSlot = -1
        lastBossWave = 0
        lastMiniBossWave = 0
        val greedRank = metaRank(MetaUpgrade.GREED_SHARDS)
        rerollsRemaining = 2 + (if (greedRank >= 3) 1 else 0) + (if (greedRank >= 5) 1 else 0)
        currentMutator = ArenaMutator.NONE
        eliteSeed = (System.nanoTime() xor 0x5A5A3C3CL) and 0x7FFFFFFFL
        eliteRngState = (eliteSeed.toULong() shl 17) xor 0x9E3779B97F4A7C15UL
        spawnTimer = 1.05f

        val bellBase = if (pc == PlayerClass.CANTOR) 9.8f else 13f
        val cultistBellBonus = bestiaryTier(EnemyKind.CULTIST) * 0.6f
        bellCooldownSec = max(4.6f, bellBase - metaRank(MetaUpgrade.BELL_ECHO) * 1.1f - cultistBellBonus)
        atmosphereArc = 0f

        val critRank = metaRank(MetaUpgrade.CRIT_MASTERY)
        val altRank = metaRank(MetaUpgrade.ALCHEMIST_ALT)
        dmgMult = 1f + metaRank(MetaUpgrade.EMBER_POWER) * 0.06f
        fireRateMult = 1f + metaRank(MetaUpgrade.RITUAL_HASTE) * 0.05f
        moveMult = 1f + bestiaryTier(EnemyKind.WRAITH) * 0.05f
        gemMagnetBonus = metaRank(MetaUpgrade.SOUL_MAGNET) * 2.0f + bestiaryTier(EnemyKind.SENTINEL) * 1.5f
        pierceCount = if (pc == PlayerClass.LANCER) 2 else 0
        critChance = (critRank * 0.06f).coerceAtMost(0.45f)
        critBonusMult = critRank * 0.06f
        altFireCdMult = (1f - bestiaryTier(EnemyKind.SERAPH) * 0.07f - altRank * 0.07f).coerceAtLeast(0.50f)
        altFireDmgMult = 1f + altRank * 0.10f
        altFireNova = false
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
        sunBurnAura = false
        vitalLeechPerk = false
        titanSlayer = false
        parryBoost = false
        berserkTempo = false
        ultSurge = false
        frostNovaPerk = false
        bloodNovaPerk = false
        ricochetPerk = false
        altEchoPerk = false
        synBloodLance = false
        synBellJudgment = false
        synEmberStorm = false
        synNightEclipse = false
        synAlchemistJudgment = false
        synGoldenVampire = false
        synImmortalBastion = false
        synShardStorm = false
        synPrismRicochet = false
        synFrostCataclysm = false
        synBloodEcho = false
        synOracleHeart = false
        synEternalLoop = false
        synPhantomFlight = false
        inNovaBurst = false
        runWeaponLevel = 1
        vitalityDropCounter = 0
        contractsCompleted = 0
        contractShardsBonus = 0
        rollWaveContract(wave = 1)
        activeEvolutions.clear()
        activePacts.clear()
        activeSynergies.clear()
        activeArtifacts.clear()
        activeChoices = emptyList()
        lastResult = null
        resultSent = false
        hitMarker = 0f
        damageFlash = 0f
        threatArcStrength = 0f
        subtitleText = ""
        subtitleTimer = 0f
        narratorBanner = ""
        narratorBannerTimer = 0f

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
            narrate("${pc.displayName} wkracza z bronią: ${wep.title}. Niech rozpocznie się próba.", urgent = true)
        }
        audio.setPaused(false)
        audio.playCathedralVoice()
    }

    fun selectChoice(option: UpgradeOption) {
        if (option.id.startsWith("art_")) {
            val artName = option.id.removePrefix("art_")
            val art = Artifact.entries.firstOrNull { it.name == artName }
            if (art != null) grantArtifact(art)
        } else {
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
                "evo_alt_cd" -> { altFireCdMult *= 0.72f; altFireDmgMult *= 1.22f; altFireCharge = 1f; activeEvolutions.add("Rytm Alchemii") }
                "evo_alt_nova" -> { altFireNova = true; altFireDmgMult *= 1.15f; activeEvolutions.add("Odłamek Relikwii") }
                "evo_pierce_crit" -> { pierceCount += 1; critBonusMult += 0.25f; activeEvolutions.add("Grot Zaćmienia") }
                "evo_wind_step" -> { moveMult *= 1.14f; dashCooldownBase *= 0.85f; activeEvolutions.add("Krok Cienia") }
                "evo_titan_slayer" -> { titanSlayer = true; dmgMult *= 1.10f; activeEvolutions.add("Zguba Kolosów") }
                "evo_vital_leech" -> { vitalLeechPerk = true; activeEvolutions.add("Krwiopijca") }
                "evo_sun_aura" -> { sunBurnAura = true; activeEvolutions.add("Płomień Katedry") }
                "evo_glass_burst" -> { twinBolts = true; dmgMult *= 1.18f; activeEvolutions.add("Kryształowa Fala") }
                "evo_parry_god" -> { parryBoost = true; bellCooldownSec = max(4.4f, bellCooldownSec - 1.2f); activeEvolutions.add("Mistrz Dzwonu") }
                "evo_acrobat" -> { maxJumps = max(maxJumps, 3); jumpsRemaining = maxJumps; moveMult *= 1.06f; activeEvolutions.add("Taniec Pustki") }
                "evo_ult_surge" -> { ultSurge = true; ultCharge = min(1f, ultCharge + 0.35f); activeEvolutions.add("Pętla Zaćmienia") }
                "evo_magnet_gold" -> { eclipseXpBoost = true; gemMagnetBonus += 8f; activeEvolutions.add("Złoty Relikwiarz") }
                "evo_berserk" -> { berserkTempo = true; fireRateMult *= 1.10f; activeEvolutions.add("Furia Krawędzi") }
                "evo_ricochet" -> { ricochetPerk = true; pierceCount += 1; dmgMult *= 1.12f; activeEvolutions.add("Odbicie Pustki") }
                "evo_frost_nova" -> { frostNovaPerk = true; slowOnHit = true; activeEvolutions.add("Mroźna Nova") }
                "evo_alt_echo" -> { altEchoPerk = true; altFireDmgMult *= 1.28f; activeEvolutions.add("Pogłos Relikwii") }
                "evo_crit_surge" -> { critChance = min(0.75f, critChance + 0.14f); critBonusMult += 0.22f; activeEvolutions.add("Oko Zagłady") }
                "evo_blood_nova" -> { bloodNovaPerk = true; dmgMult *= 1.08f; activeEvolutions.add("Rozbłysk Krwi") }
                "evo_cascade" -> { fireRateMult *= 1.18f; bloodEmber = max(bloodEmber, 0.45f); activeEvolutions.add("Kaskada Żaru") }
                "pact_blood" -> { bloodPact = true; dmgMult *= 1.48f; maxShield = max(1f, maxShield - 1f); shield = min(shield, maxShield); activePacts.add("Pakt Krwi") }
                "pact_whisper" -> { whisperPact = true; moveMult *= 1.22f; ultCharge = min(1f, ultCharge + 0.45f); activePacts.add("Pakt Szeptu") }
                "pact_shadow" -> { shadowPact = true; fireRateMult *= 1.32f; gemMagnetBonus += 7f; activePacts.add("Pakt Cienia") }
                "pact_glass" -> { dmgMult *= 1.55f; maxShield = max(1f, maxShield - 1f); shield = min(shield, maxShield); activePacts.add("Pakt Szkła") }
                "pact_chaos" -> {
                    activePacts.add("Pakt Chaosu")
                    fireRateMult *= 1.22f
                    val avail = Artifact.entries.filter { !activeArtifacts.contains(it) }
                    if (avail.isNotEmpty()) grantArtifact(avail[(randFloat() * avail.size).toInt().coerceIn(0, avail.size - 1)])
                }
            }
            evaluateSynergies()
            runWeaponLevel = (1 + activeEvolutions.size / 2).coerceIn(1, 4)
        }
        activeChoices = emptyList()
        mode = GameMode.PLAYING
        triggerRipple(px, pz, 0.78f, 0.42f, 1.0f, 1.1f)
        audio.setPaused(false)
        audio.playUpgrade()
        showSubtitle(option.title.uppercase(), 1.8f)
    }

    fun rerollChoices() {
        if (mode != GameMode.CHOICE || rerollsRemaining <= 0) return
        rerollsRemaining--
        audio.playUpgrade()
        when (currentChoicePoolMode) {
            ChoiceKind.ARTIFACT -> presentArtifactChoices(keepMode = true)
            ChoiceKind.PACT -> presentChoices(forcePact = true)
            else -> presentChoices(forcePact = false)
        }
    }

    private fun grantArtifact(art: Artifact) {
        if (activeArtifacts.contains(art)) return
        activeArtifacts.add(art)
        when (art) {
            Artifact.BASALT_HEART -> { maxShield += 1f; shield = min(maxShield, shield + 1f) }
            Artifact.VOID_PENDULUM -> { altFireCdMult *= 0.82f; dashCooldownBase *= 0.82f; bellCooldownSec = max(4.2f, bellCooldownSec * 0.84f) }
            Artifact.SHADOW_FEATHER -> { maxJumps = max(maxJumps, 3); jumpsRemaining = maxJumps }
            Artifact.GLASS_LANCE -> { dmgMult *= 1.32f; pierceCount += 1 }
            Artifact.ALCHEMIST_ORB -> { eclipseXpBoost = true; gemMagnetBonus += 5f }
            else -> Unit
        }
        narrate("Artefakt przebudzony: ${art.title}.", urgent = false)
    }

    private fun evaluateSynergies() {
        for (syn in SynergyDef.entries) {
            if (activeSynergies.contains(syn.title) || !syn.matches(activeEvolutions, activePacts)) continue
            activeSynergies.add(syn.title)
            when (syn) {
                SynergyDef.BLOOD_LANCE -> {
                    synBloodLance = true
                    dmgMult *= 1.28f
                    pierceCount += 1
                }
                SynergyDef.BELL_JUDGMENT -> {
                    synBellJudgment = true
                    bellCooldownSec = max(4.2f, bellCooldownSec - 1.5f)
                    shield = maxShield
                }
                SynergyDef.EMBER_STORM -> {
                    synEmberStorm = true
                    fireRateMult *= 1.20f
                }
                SynergyDef.NIGHT_ECLIPSE -> {
                    synNightEclipse = true
                    gemMagnetBonus += 8f
                    moveMult *= 1.12f
                }
                SynergyDef.ALCHEMIST_JUDGMENT -> {
                    synAlchemistJudgment = true
                    altFireCdMult *= 0.78f
                    altFireDmgMult *= 1.25f
                }
                SynergyDef.GOLDEN_VAMPIRE -> {
                    synGoldenVampire = true
                    dmgMult *= 1.18f
                    shield = min(maxShield, shield + 1f)
                }
                SynergyDef.IMMORTAL_BASTION -> {
                    synImmortalBastion = true
                    maxShield += 1f
                    shield = maxShield
                }
                SynergyDef.SHARD_STORM -> {
                    synShardStorm = true
                    dmgMult *= 1.22f
                }
                SynergyDef.PRISM_RICOCHET -> {
                    synPrismRicochet = true
                    critBonusMult += 0.20f
                }
                SynergyDef.FROST_CATACLYSM -> {
                    synFrostCataclysm = true
                    dmgMult *= 1.18f
                }
                SynergyDef.BLOOD_ECHO -> {
                    synBloodEcho = true
                }
                SynergyDef.ORACLE_HEART -> {
                    synOracleHeart = true
                    critChance = min(0.80f, critChance + 0.10f)
                }
                SynergyDef.ETERNAL_LOOP -> {
                    synEternalLoop = true
                    fireRateMult *= 1.15f
                }
                SynergyDef.PHANTOM_FLIGHT -> {
                    synPhantomFlight = true
                    moveMult *= 1.12f
                }
            }
            showSubtitle("SYNERGIA: ${syn.title.uppercase()}", 2.6f)
            narrate("Przebudzono synergię: ${syn.title}!", urgent = false)
            audio.playBell()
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
                        narrate("Kto uderzy w brązowy dzwon, ten odbije gniew dawnych bóstw.", urgent = true)
                    }
                    2 -> {
                        cutsceneTitle = "WEJŚCIE W OTCHŁAŃ"
                        cutsceneSubtitle = "Przyspieszaj rytm. Nie daj się dogonić zaćmieniu."
                        audio.playCutsceneChord(1.26f)
                        narrate("Przyspieszaj krok i nie pozwól, by dogoniło cię zaćmienie.", urgent = true)
                    }
                }
            }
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
            criticalHealthIntensity = 0f
            heavyDamageDistort = 0f
            weaponImpactIntensity = 0f
            weaponFirePulse = 0f
            weaponFireAberration = 0f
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
            chromaticAberration = max(0f, chromaticAberration - dt * 1.1f)
            heavyDamageDistort = max(0f, heavyDamageDistort - dt * 0.9f)
            shockwaveDistort = max(0f, shockwaveDistort - dt * 1.4f)
            weaponImpactIntensity = max(0f, weaponImpactIntensity - dt * 2.5f)
            weaponImpactAge += dt
            weaponFirePulse = max(0f, weaponFirePulse - dt * 4.5f)
            weaponFireAberration = max(0f, weaponFireAberration - dt * 5.2f)
            criticalHealthIntensity += (0.45f - criticalHealthIntensity) * min(1f, dt * 2.5f)
            if (narratorBannerTimer > 0f) narratorBannerTimer = max(0f, narratorBannerTimer - dt)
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

        updateDamageNumbers(dt)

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
            if (wave % 2 == 0) {
                rerollsRemaining = min(4, rerollsRemaining + 1)
            }
            // Roll random Roguelike Wave Mutator starting Wave 2!
            val mutList = ArenaMutator.entries
            currentMutator = if (wave >= 2 && randFloat() < 0.78f) {
                mutList[1 + nextEliteRandInt(mutList.size - 1)]
            } else ArenaMutator.NONE

            val mutNote = if (currentMutator != ArenaMutator.NONE) " · ${currentMutator.shortBadge}" else ""
            showSubtitle("FALA $wave$mutNote", 2.2f)
            audio.playCathedralVoice()
            rollWaveContract(wave = wave)
            spawnWaveOpening()

            // Spawn Archon Boss every 3rd wave
            if (wave >= 3 && wave % 3 == 0 && activeBossSlot == -1 && wave != lastBossWave) {
                lastBossWave = wave
                spawnArchonBoss()
            } else if ((wave == 2 || (wave >= 4 && wave % 3 != 0)) && activeMiniBossSlot == -1 && wave != lastMiniBossWave) {
                // Spawn Mini-Boss on non-Archon escalation waves!
                lastMiniBossWave = wave
                spawnMiniBossForWave()
            } else if (currentMutator != ArenaMutator.NONE) {
                narrate("Fala $wave. ${currentMutator.title}.", urgent = false)
            }
        }

        // Accelerating Action Tempo
        val targetTempo = (1f + runTime / 145f * 0.42f + (streak / 35f) * 0.35f + if (adrenalineActive) 0.16f else 0f).coerceIn(1f, 1.88f)
        tempoMultiplier += (targetTempo - tempoMultiplier) * min(1f, dt * 1.8f)
        maxTempoReached = max(maxTempoReached, tempoMultiplier)

        atmosphereArc = ((runTime / 140f) + (if (settings.arena == ArenaType.ECLIPSE_ALTAR) 0.35f else 0f) + (if (activeBossSlot != -1) 0.25f else 0f)).coerceIn(0f, 1f)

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

        val wantFire = input.firing || (settings.autoFire && hasAutoFireTarget())
        if (settings.aimAssist && wantFire) {
            applySoftAimAssist(dt)
        }

        // Input buffers
        if (input.jumpPressed) { jumpBufferTimer = 0.15f; input.jumpPressed = false }
        if (input.dashPressed) { dashBufferTimer = 0.15f; input.dashPressed = false }
        if (input.ultPressed) { tryTriggerUlt(); input.ultPressed = false }
        if (input.bellPressed) { tryRingBell(); input.bellPressed = false }
        if (input.altFirePressed) { tryAltFire(); input.altFirePressed = false }

        val mutatorCdFactor = if (currentMutator == ArenaMutator.ECLIPSE_HASTE) 1.32f else 1f
        val artCdFactor = if (hasArtifact(Artifact.VOID_PENDULUM)) 1.22f else 1f
        val pylonRate = if (pylonBoostActive) 1.9f else 1f
        val activeWep = settings.effectiveWeapon()

        if (jumpBufferTimer > 0f) jumpBufferTimer -= dt
        if (dashBufferTimer > 0f) dashBufferTimer -= dt
        if (dashCooldown > 0f) dashCooldown = max(0f, dashCooldown - dt * mutatorCdFactor * (if (adrenalineActive) 1.25f else 1f))
        if (invulnTimer > 0f) invulnTimer = max(0f, invulnTimer - dt)
        if (ultActiveTimer > 0f) ultActiveTimer = max(0f, ultActiveTimer - dt)
        if (frenzyTimer > 0f) frenzyTimer = max(0f, frenzyTimer - dt)

        bellCharge = min(1f, bellCharge + dt * pylonRate * artCdFactor / bellCooldownSec)
        val altCdSec = max(1.6f, activeWep.altFireCooldown * altFireCdMult)
        altFireCharge = min(1f, altFireCharge + dt * pylonRate * mutatorCdFactor / altCdSec)
        val ultRate = (if (whisperPact) 0.036f else 0.022f) * (if (ultSurge) 1.35f else 1f)
        ultCharge = min(1f, ultCharge + dt * pylonRate * ultRate)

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
            (if (ultActiveTimer > 0f) 1.25f else 1f) *
            (if (frenzyTimer > 0f) 1.20f else 1f)

        if (dashBufferTimer > 0f && dashCooldown <= 0f) {
            dashBufferTimer = 0f
            dashTimer = 0.19f
            dashCooldown = dashCooldownBase
            invulnTimer = max(invulnTimer, 0.28f)
            if (wishLen > 0.05f) {
                dashDirX = wishX / wishLen
                dashDirZ = wishZ / wishLen
            } else {
                dashDirX = fwdX
                dashDirZ = fwdZ
            }
            if (!grounded && (py > 1.3f || pitch < -0.45f)) {
                vy = -26f
                airSlamArmed = true
                showSubtitle("MIAŻDŻĄCY ZRYW!", 1.0f)
            }
            speedPulse = 1f
            audio.playDash()
            checkPerfectDash()
            if (frostNovaPerk || synPhantomFlight) {
                val r = if (synPhantomFlight) 8.5f else 7.8f
                triggerRipple(px, pz, 0.25f, 0.85f, 1.35f, 1.0f)
                for (i in 0 until MAX_ENEMIES) {
                    if (!eActive[i] || eDissolve[i] > 0f) continue
                    if (hypot(eX[i] - px, eZ[i] - pz) < r) {
                        if (frostNovaPerk) {
                            eSlowTimer[i] = max(eSlowTimer[i], 3.2f)
                            eStatus[i] = eStatus[i] or StatusFlags.SLOWED.bit
                        }
                        if (synPhantomFlight) {
                            damageEnemy(i, 34f * effectiveDamageMult(), isCrit = false)
                        }
                    }
                }
            }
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
            jumpsRemaining = maxJumps
        } else {
            coyoteTimer = max(0f, coyoteTimer - dt)
        }
        if (jumpBufferTimer > 0f && (coyoteTimer > 0f || jumpsRemaining > 0)) {
            val isDouble = coyoteTimer <= 0f
            val gravJumpBoost = if (currentMutator == ArenaMutator.LOW_GRAVITY) 1.14f else 1f
            vy = (if (isDouble) 8.9f else 9.6f) * gravJumpBoost
            grounded = false
            coyoteTimer = 0f
            jumpsRemaining = max(0, jumpsRemaining - 1)
            jumpBufferTimer = 0f
            if (isDouble) {
                spawnBurst(px, py + 0.2f, pz, 10, 0.78f, 0.42f, 1.4f, 6f)
                audio.playDash()
            }
        }

        val wasGrounded = grounded
        val activeGravity = if (currentMutator == ArenaMutator.LOW_GRAVITY) GRAVITY * 0.68f else GRAVITY
        vy -= activeGravity * dt
        px += vx * dt
        py += vy * dt
        pz += vz * dt
        if (py <= 0f) {
            if (airSlamArmed) {
                airSlamArmed = false
                triggerAirSlam(px, pz)
                landingDip = 0.34f
            } else if (!wasGrounded && vy < -4.5f) {
                landingDip = min(0.32f, abs(vy) * 0.022f)
                if (vy < -12f) {
                    triggerRipple(px, pz, 0.9f, 0.55f, 0.25f, 0.45f)
                }
            }
            py = 0f
            vy = 0f
            grounded = true
        }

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

        // Crown of Ash / Sun Burn Aura periodic damage
        if (sunBurnAura || hasArtifact(Artifact.CROWN_OF_ASH)) {
            burnAuraTimer += dt
            if (burnAuraTimer >= 0.95f) {
                burnAuraTimer = 0f
                val auraR = if (hasArtifact(Artifact.CROWN_OF_ASH) && sunBurnAura) 7.5f else 5.8f
                val auraDmg = (18f + wave * 3f) * dmgMult
                for (i in 0 until MAX_ENEMIES) {
                    if (!eActive[i] || eDissolve[i] > 0f) continue
                    if (hypot(eX[i] - px, eZ[i] - pz) < auraR) {
                        val k = EnemyKind.entries.getOrElse(eKind[i]) { EnemyKind.SQUID }
                        val isAuraCrit = synShardStorm && (eElite[i] != 0 || k.isBoss || k.isMiniBoss)
                        damageEnemy(i, auraDmg, isCrit = isAuraCrit)
                    }
                }
            }
        }

        // Camera & weapon polish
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
        chromaticAberration = max(0f, chromaticAberration - dt * 2.1f)
        heavyDamageDistort = max(0f, heavyDamageDistort - dt * 1.45f)
        weaponImpactIntensity = max(0f, weaponImpactIntensity - dt * 2.9f)
        weaponImpactAge += dt
        weaponFirePulse = max(0f, weaponFirePulse - dt * 6.0f)
        weaponFireAberration = max(0f, weaponFireAberration - dt * 7.2f)
        val targetCrit = when {
            shield <= 1f -> 1f
            maxShield >= 4f && shield <= 1.5f -> 0.55f
            else -> 0f
        }
        val critRate = if (targetCrit > criticalHealthIntensity) 5.0f else 2.4f
        criticalHealthIntensity += (targetCrit - criticalHealthIntensity) * min(1f, dt * critRate)
        perfectDashFlash = max(0f, perfectDashFlash - dt * 2.5f)
        parryFlash = max(0f, parryFlash - dt * 2.4f)
        hitMarker = max(0f, hitMarker - dt * 5.0f)
        damageFlash = max(0f, damageFlash - dt * 2.0f)
        if (subtitleTimer > 0f) subtitleTimer = max(0f, subtitleTimer - dt)
        if (narratorBannerTimer > 0f) narratorBannerTimer = max(0f, narratorBannerTimer - dt)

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
            narrate("Furia ogarnia arenę. Tempo osiąga szczyt.", urgent = false)
        } else if (streak >= 45 && lastAdrenalineMilestone < 45) {
            lastAdrenalineMilestone = 45
            showSubtitle("BOSKI GNIEW ×45", 2.4f)
            shockwaveDistort = 0.8f
            audio.playBell()
        }

        // Weapon fire
        fireTimer = max(0f, fireTimer - dt)
        if (wantFire && fireTimer <= 0f) {
            fireWeapon()
        }

        // Accelerating enemy, relic & Roguelike Shrine spawning
        spawnTimer -= dt * tempoMultiplier
        val maxActiveForWave = min(MAX_ENEMIES - 6, 11 + wave * 4)
        if (spawnTimer <= 0f && activeEnemyCount < maxActiveForWave) {
            val rate = max(0.36f, 1.72f - wave * 0.13f)
            spawnTimer = rate
            val baseEliteChance = (0.12f + wave * 0.022f).coerceAtMost(0.38f)
            val eliteChance = if (currentMutator == ArenaMutator.ELITE_SWARM) (baseEliteChance + 0.18f).coerceAtMost(0.55f) else baseEliteChance
            spawnRandomEnemy(forceElite = (randFloat() < eliteChance))
        }
        relicSpawnTimer -= dt * tempoMultiplier
        if (relicSpawnTimer <= 0f) {
            relicSpawnTimer = 15f + randFloat() * 6f
            spawnRandomRelic()
        }
        if (!shrineActive) {
            shrineSpawnTimer -= dt
            if (shrineSpawnTimer <= 0f) {
                spawnShrine()
                shrineSpawnTimer = 26f + randFloat() * 8f
            }
        } else {
            updateShrineProximity()
        }

        updateEnemies(dt)
        updateProjectiles(dt)
        updateGems(dt)
        updateRelics(dt)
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
            activeBossSlot != -1 || activeMiniBossSlot != -1
        )
    }

    private fun checkPerfectDash() {
        val spiderTier = bestiaryTier(EnemyKind.SPIDER)
        val rangeBonus = spiderTier * 0.35f + if (hasArtifact(Artifact.ECLIPSE_CLOCK)) 0.7f else 0f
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
            slowMoTimer = if (hasArtifact(Artifact.ECLIPSE_CLOCK)) 0.40f else 0.22f
            perfectDashFlash = 1f
            ultCharge = min(1f, ultCharge + ultGain)
            dashCooldown = dashCooldownBase * 0.4f
            chromaticAberration = 0.48f
            showSubtitle("IDEALNY ZRYW! +${(ultGain * 100f).toInt()}% ULT", 1.5f)
            audio.playPerfectDash()
            triggerRipple(px, pz, 0.18f, 0.85f, 0.92f, 0.95f)
            if (hasArtifact(Artifact.ECLIPSE_CLOCK)) {
                for (i in 0 until MAX_ENEMIES) {
                    if (eActive[i] && eDissolve[i] <= 0f && hypot(eX[i] - px, eZ[i] - pz) < 7.5f) {
                        damageEnemy(i, 32f * dmgMult, isCrit = true)
                    }
                }
            }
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

    private fun effectiveDamageMult(): Float {
        val pc = settings.selectedClass
        val penitentBonus = if (pc == PlayerClass.PENITENT && shield <= 1f) 1.45f else 1f
        val chaliceBonus = if (hasArtifact(Artifact.BLOOD_CHALICE) && shield <= 1f) 1.38f else 1f
        val berserkBonus = if (berserkTempo) 1f + (tempoMultiplier - 1f) * 0.40f else 1f
        val mutatorBonus = if (currentMutator == ArenaMutator.BLOOD_FRENZY) 1.25f else 1f
        val leechSwarmBonus = 1f + bestiaryTier(EnemyKind.LEECH) * 0.04f
        return dmgMult * penitentBonus * chaliceBonus * berserkBonus * mutatorBonus * leechSwarmBonus
    }

    private fun fireWeapon() {
        val wep = settings.effectiveWeapon()
        val ultRoF = if (ultActiveTimer > 0f) 1.48f else 1f
        val frenzyRoF = if (frenzyTimer > 0f) 1.45f else 1f
        val pylonRoF = if (pylonBoostActive) 1.28f else 1f
        val emberRoF = 1f + bloodEmber * 0.22f
        val tempoRoF = 1f + (tempoMultiplier - 1f) * 0.25f
        val leechRoF = 1f + bestiaryTier(EnemyKind.LEECH) * 0.04f
        fireTimer = wep.fireRate / (fireRateMult * ultRoF * frenzyRoF * pylonRoF * emberRoF * tempoRoF * leechRoF)
        weaponRecoil = 1f
        lastFlashR = ((wep.colorHex shr 16) and 0xFF) / 255f
        lastFlashG = ((wep.colorHex shr 8) and 0xFF) / 255f
        lastFlashB = (wep.colorHex and 0xFF) / 255f
        lastFlashStrength = 0.9f
        shakeMag = max(shakeMag, 0.16f)

        val fwdX = -sin(yaw) * cos(pitch)
        val fwdY = sin(pitch)
        val fwdZ = -cos(yaw) * cos(pitch)
        val rX = cos(yaw)
        val rZ = -sin(yaw)

        val wepOverdriveDmg = 1f + (runWeaponLevel - 1) * 0.08f
        val dmg = wep.damage * effectiveDamageMult() * wepOverdriveDmg * (1f + bloodEmber * 0.25f) * (if (ultActiveTimer > 0f) 1.38f else 1f)
        val pellets = (if (ultActiveTimer > 0f) wep.pelletCount + 1 else wep.pelletCount) + (if (twinBolts) 1 else 0)
        // Spawn projectiles from the right-lower weapon barrel converging cleanly toward the crosshair aim point
        val muzzleX = camX + fwdX * 0.95f + rX * 0.16f
        val muzzleY = camY + fwdY * 0.95f - 0.16f
        val muzzleZ = camZ + fwdZ * 0.95f + rZ * 0.16f
        val aimTargetX = camX + fwdX * 24f
        val aimTargetY = camY + fwdY * 24f
        val aimTargetZ = camZ + fwdZ * 24f
        val baseDirX = aimTargetX - muzzleX
        val baseDirY = aimTargetY - muzzleY
        val baseDirZ = aimTargetZ - muzzleZ
        val baseLen = sqrt(baseDirX * baseDirX + baseDirY * baseDirY + baseDirZ * baseDirZ).coerceAtLeast(0.001f)
        val convX = baseDirX / baseLen
        val convY = baseDirY / baseLen
        val convZ = baseDirZ / baseLen
        for (i in 0 until pellets) {
            val spreadScale = if (twinBolts && pellets > 1) wep.spread + 0.025f else wep.spread
            val spX = (randFloat() - 0.5f) * spreadScale * 2f
            val spY = (randFloat() - 0.5f) * spreadScale * 2f
            val dirX = convX + rX * spX
            val dirY = convY + spY
            val dirZ = convZ + rZ * spX
            val len = sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ).coerceAtLeast(0.001f)
            spawnProjectile(
                friendly = true,
                x = muzzleX,
                y = muzzleY,
                z = muzzleZ,
                vx = (dirX / len) * wep.projectileSpeed,
                vy = (dirY / len) * wep.projectileSpeed,
                vz = (dirZ / len) * wep.projectileSpeed,
                dmg = dmg,
                pierce = pierceCount,
                radius = 0.28f,
                life = 1.6f,
                cr = 1.45f * lastFlashR,
                cg = 1.45f * lastFlashG,
                cb = 1.45f * lastFlashB
            )
        }
        val fireWeight = when (wep) {
            WeaponDef.BLOOD_MORTAR -> 0.88f
            WeaponDef.SAWED_REAPER -> 0.82f
            WeaponDef.VOID_LANCE -> 0.72f
            WeaponDef.BELL_CANTOR -> 0.62f
            WeaponDef.BASTION_STAFF -> 0.56f
            WeaponDef.SUNBURST_CARBINE -> 0.48f
            WeaponDef.RELIC_RIFLE -> 0.42f
        }
        val surge = (if (ultActiveTimer > 0f) 1.24f else 1f) * (1f + bloodEmber * 0.22f)
        triggerWeaponFire(
            intensity = fireWeight * surge,
            r = 1.65f * lastFlashR,
            g = 1.65f * lastFlashG,
            b = 1.65f * lastFlashB
        )
        audio.playFire(0.90f + randFloat() * 0.20f)
    }

    private fun tryAltFire() {
        if (altFireCharge < 1f) return
        altFireCharge = 0f
        val wep = settings.effectiveWeapon()
        weaponRecoil = 1.25f
        shakeMag = max(shakeMag, 0.45f)
        lastFlashR = ((wep.colorHex shr 16) and 0xFF) / 255f
        lastFlashG = ((wep.colorHex shr 8) and 0xFF) / 255f
        lastFlashB = (wep.colorHex and 0xFF) / 255f
        lastFlashStrength = 1.6f

        val fwdX = -sin(yaw) * cos(pitch)
        val fwdY = sin(pitch)
        val fwdZ = -cos(yaw) * cos(pitch)
        val rX = cos(yaw)
        val rZ = -sin(yaw)
        val baseAltDmg = wep.damage * effectiveDamageMult() * altFireDmgMult

        when (wep) {
            WeaponDef.RELIC_RIFLE -> {
                // Triple piercing incendiary spread lance
                for (k in -1..1) {
                    val dirX = fwdX + rX * (k * 0.06f)
                    val dirZ = fwdZ + rZ * (k * 0.06f)
                    val len = sqrt(dirX * dirX + fwdY * fwdY + dirZ * dirZ).coerceAtLeast(0.01f)
                    spawnProjectile(
                        friendly = true,
                        x = camX + fwdX * 0.9f, y = camY + fwdY * 0.9f - 0.1f, z = camZ + fwdZ * 0.9f,
                        vx = (dirX / len) * 62f, vy = (fwdY / len) * 62f, vz = (dirZ / len) * 62f,
                        dmg = baseAltDmg * 2.0f, pierce = pierceCount + 3,
                        radius = 0.46f, life = 1.8f, cr = 2.4f, cg = 1.2f, cb = 0.25f,
                        explosiveRadius = if (altFireNova) 3.2f else 0f
                    )
                }
                triggerWeaponFire(1.18f, 2.4f, 1.25f, 0.28f)
                triggerWeaponImpact(camX + fwdX * 7f, camY + fwdY * 7f, camZ + fwdZ * 7f, 0.82f, 2.4f, 1.2f, 0.28f)
                audio.playUlt()
            }
            WeaponDef.VOID_LANCE -> {
                // Piercing rail beam piercing all enemies in line
                spawnProjectile(
                    friendly = true,
                    x = camX + fwdX * 0.9f, y = camY + fwdY * 0.9f - 0.1f, z = camZ + fwdZ * 0.9f,
                    vx = fwdX * 115f, vy = fwdY * 115f, vz = fwdZ * 115f,
                    dmg = baseAltDmg * 2.65f, pierce = 14,
                    radius = 0.52f, life = 1.0f, cr = 0.35f, cg = 2.45f, cb = 2.6f,
                    explosiveRadius = if (altFireNova) 3.6f else 0f
                )
                chromaticAberration = max(chromaticAberration, 0.52f)
                triggerWeaponFire(1.32f, 0.38f, 2.35f, 2.6f)
                triggerWeaponImpact(camX + fwdX * 6f, camY + fwdY * 6f, camZ + fwdZ * 6f, 0.96f, 0.35f, 2.2f, 2.5f)
                audio.playParry()
            }
            WeaponDef.SAWED_REAPER -> {
                // 10-pellet concussion blast with heavy knockback
                for (k in 0 until 10) {
                    val spX = (randFloat() - 0.5f) * 0.26f
                    val spY = (randFloat() - 0.5f) * 0.18f
                    val dx = fwdX + rX * spX
                    val dy = fwdY + spY
                    val dz = fwdZ + rZ * spX
                    val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.01f)
                    spawnProjectile(
                        friendly = true,
                        x = camX + fwdX * 0.8f, y = camY + fwdY * 0.8f - 0.12f, z = camZ + fwdZ * 0.8f,
                        vx = (dx / len) * 44f, vy = (dy / len) * 44f, vz = (dz / len) * 44f,
                        dmg = baseAltDmg * 1.35f, pierce = pierceCount + 1,
                        radius = 0.40f, life = 0.95f, cr = 2.4f, cg = 0.32f, cb = 0.35f
                    )
                }
                for (i in 0 until MAX_ENEMIES) {
                    if (!eActive[i] || eDissolve[i] > 0f) continue
                    val dx = eX[i] - px; val dz = eZ[i] - pz
                    val d = hypot(dx, dz)
                    if (d < 8.5f && d > 0.05f && eKind[i] != EnemyKind.ARCHON.id) {
                        eVx[i] += (dx / d) * 18f
                        eVz[i] += (dz / d) * 18f
                    }
                }
                triggerWeaponFire(1.38f, 2.45f, 0.36f, 0.32f)
                triggerWeaponImpact(camX + fwdX * 4.5f, camY + fwdY * 4.5f, camZ + fwdZ * 4.5f, 0.94f, 2.4f, 0.35f, 0.38f)
                audio.playEnemyDeath(0f, true)
            }
            WeaponDef.BELL_CANTOR -> {
                // Resonant radial shock-ring stunning and slowing nearby enemies
                triggerRipple(px, pz, 0.78f, 0.38f, 1.95f, 1.45f)
                shockwaveDistort = max(shockwaveDistort, 0.72f)
                triggerWeaponFire(1.22f, 0.82f, 0.42f, 2.15f)
                triggerWeaponImpact(px + fwdX * 4f, camY, pz + fwdZ * 4f, 1.02f, 0.78f, 0.38f, 1.95f)
                for (i in 0 until MAX_ENEMIES) {
                    if (!eActive[i] || eDissolve[i] > 0f) continue
                    val d = hypot(eX[i] - px, eZ[i] - pz)
                    if (d < 13.5f) {
                        eSlowTimer[i] = 3.5f
                        eStunTimer[i] = max(eStunTimer[i], if (eKind[i] == EnemyKind.ARCHON.id) 0.4f else 1.5f)
                        eStatus[i] = eStatus[i] or StatusFlags.SLOWED.bit or StatusFlags.STUNNED.bit
                        damageEnemy(i, baseAltDmg * 1.65f, isCrit = true)
                    }
                }
                audio.playBell()
            }
            WeaponDef.SUNBURST_CARBINE -> {
                // 5 Homing star-seeker bolts that mark enemies
                for (k in -2..2) {
                    val dx = fwdX + rX * (k * 0.16f)
                    val dy = fwdY + 0.12f
                    val dz = fwdZ + rZ * (k * 0.16f)
                    val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.01f)
                    spawnProjectile(
                        friendly = true,
                        x = camX + fwdX * 0.8f, y = camY + fwdY * 0.8f, z = camZ + fwdZ * 0.8f,
                        vx = (dx / len) * 34f, vy = (dy / len) * 34f, vz = (dz / len) * 34f,
                        dmg = baseAltDmg * 1.45f, pierce = pierceCount,
                        radius = 0.40f, life = 2.6f, cr = 2.4f, cg = 1.85f, cb = 0.45f,
                        homing = true
                    )
                }
                triggerWeaponFire(1.12f, 2.45f, 1.85f, 0.48f)
                triggerWeaponImpact(camX + fwdX * 6f, camY + fwdY * 6f, camZ + fwdZ * 6f, 0.72f, 2.4f, 1.85f, 0.45f)
                audio.playPerfectDash()
            }
            WeaponDef.BLOOD_MORTAR -> {
                // Heavy explosive sacrificial blood orb
                spawnProjectile(
                    friendly = true,
                    x = camX + fwdX * 0.9f, y = camY + fwdY * 0.9f, z = camZ + fwdZ * 0.9f,
                    vx = fwdX * 36f, vy = fwdY * 36f + 1.8f, vz = fwdZ * 36f,
                    dmg = baseAltDmg * 2.1f, pierce = 0,
                    radius = 0.68f, life = 2.2f, cr = 2.5f, cg = 0.22f, cb = 0.28f,
                    explosiveRadius = if (altFireNova) 7.4f else 5.6f
                )
                triggerWeaponFire(1.36f, 2.55f, 0.24f, 0.34f)
                triggerWeaponImpact(camX + fwdX * 4f, camY + fwdY * 4f, camZ + fwdZ * 4f, 0.86f, 2.5f, 0.22f, 0.28f)
                audio.playUlt()
            }
            WeaponDef.BASTION_STAFF -> {
                // Deflector ward wave: clears hostile projectiles, knocks enemies back, heals +0.5 shield
                triggerRipple(px, pz, 0.25f, 1.9f, 2.2f, 1.35f)
                var cleared = 0
                for (i in 0 until MAX_PROJ) {
                    if (pActive[i] && !pFriendly[i] && hypot(pX[i] - px, pZ[i] - pz) < 13f) {
                        pActive[i] = false
                        spawnBurst(pX[i], pY[i], pZ[i], 4, 0.35f, 1.8f, 2.2f, 5f)
                        cleared++
                    }
                }
                for (i in 0 until MAX_ENEMIES) {
                    if (!eActive[i] || eDissolve[i] > 0f) continue
                    val dx = eX[i] - px; val dz = eZ[i] - pz
                    val d = hypot(dx, dz)
                    if (d < 10.5f && d > 0.05f) {
                        damageEnemy(i, baseAltDmg * 1.45f, isCrit = cleared > 0)
                        if (eKind[i] != EnemyKind.ARCHON.id) {
                            eVx[i] += (dx / d) * 16f
                            eVz[i] += (dz / d) * 16f
                        }
                    }
                }
                shield = min(maxShield, shield + 0.5f)
                triggerWeaponFire(1.08f, 0.35f, 1.95f, 2.35f)
                triggerWeaponImpact(px + fwdX * 3.5f, camY, pz + fwdZ * 3.5f, 0.78f + cleared * 0.08f, 0.32f, 1.95f, 2.3f)
                audio.playParry()
            }
        }
        if (synAlchemistJudgment) {
            for (side in -1..1 step 2) {
                val dx = fwdX + rX * (side * 0.14f)
                val dz = fwdZ + rZ * (side * 0.14f)
                val len = sqrt(dx * dx + fwdY * fwdY + dz * dz).coerceAtLeast(0.01f)
                spawnProjectile(
                    friendly = true,
                    x = camX + fwdX * 0.85f, y = camY + fwdY * 0.85f, z = camZ + fwdZ * 0.85f,
                    vx = (dx / len) * 38f, vy = (fwdY / len) * 38f + 1.2f, vz = (dz / len) * 38f,
                    dmg = baseAltDmg * 1.15f, pierce = pierceCount,
                    radius = 0.36f, life = 2.4f, cr = 2.4f, cg = 1.65f, cb = 0.35f,
                    homing = true
                )
            }
        }
        if (synBloodEcho) {
            for (i in 0 until MAX_ENEMIES) {
                if (!eActive[i] || eDissolve[i] > 0f) continue
                if (hypot(eX[i] - px, eZ[i] - pz) < 12f) {
                    eMarkTimer[i] = max(eMarkTimer[i], 4.5f)
                    eStatus[i] = eStatus[i] or StatusFlags.MARKED.bit
                }
            }
        }
        if (altEchoPerk) {
            altFireCharge = max(altFireCharge, 0.18f)
        }
        advanceContract(kind = 2, amount = 1)
        showSubtitle("ALT: ${wep.altFireName.uppercase()}", 1.35f)
    }

    private fun tryTriggerUlt() {
        if (ultCharge < 1f) return
        ultCharge = 0f
        ultActiveTimer = if (ultSurge) 7.3f else 5.8f
        val pc = settings.selectedClass
        lastFlashR = ((pc.colorHex shr 16) and 0xFF) / 255f
        lastFlashG = ((pc.colorHex shr 8) and 0xFF) / 255f
        lastFlashB = (pc.colorHex and 0xFF) / 255f
        lastFlashStrength = 1.7f
        shockwaveDistort = 0.95f
        chromaticAberration = 0.78f
        speedPulse = 1.0f
        triggerWeaponImpact(px, camY, pz, 1.15f, lastFlashR * 1.7f, lastFlashG * 1.7f, lastFlashB * 1.7f)
        shakeMag = max(shakeMag, 0.8f)
        triggerRipple(px, pz, lastFlashR, lastFlashG, lastFlashB, 1.4f)
        spawnDecal(px, pz, 5.6f, 2f)

        for (i in 0 until MAX_ENEMIES) {
            if (!eActive[i] || eDissolve[i] > 0f) continue
            val dx = eX[i] - px
            val dz = eZ[i] - pz
            val d = hypot(dx, dz)
            if (d < 17f) {
                damageEnemy(i, 78f * effectiveDamageMult(), isCrit = true)
                if (d > 0.01f && eKind[i] != EnemyKind.ARCHON.id) {
                    eVx[i] += (dx / d) * 15f
                    eVz[i] += (dz / d) * 15f
                }
                eStunTimer[i] = max(eStunTimer[i], if (eKind[i] == EnemyKind.ARCHON.id) 0.5f else 1.2f)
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
        triggerWeaponImpact(px, camY + 0.6f, pz, 1.08f, 0.85f, 0.42f, 1.85f)
        shakeMag = max(shakeMag, 0.95f)
        val bellRange = if (settings.selectedClass == PlayerClass.WARDEN) 28f else 21f
        triggerRipple(0f, 0f, 0.68f, 0.34f, 0.96f, 1.6f)
        spawnDecal(px, pz, 4.4f, 1f)

        val parryMult = (1f + (if (parryBoost) 0.65f else 0f) + bestiaryTier(EnemyKind.INQUISITOR) * 0.08f)
        var reflected = 0
        for (i in 0 until MAX_PROJ) {
            if (pActive[i] && !pFriendly[i]) {
                val dist = hypot(pX[i] - px, pZ[i] - pz)
                if (dist < bellRange) {
                    pFriendly[i] = true
                    pVx[i] = -pVx[i] * 2.2f
                    pVy[i] = -pVy[i] * 1.2f
                    pVz[i] = -pVz[i] * 2.2f
                    pDmg[i] = 68f * dmgMult * parryMult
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

        val matriarchBonus = 1f + bestiaryTier(EnemyKind.MATRIARCH) * 0.06f
        val bellHits = if (synBellJudgment) 2 else 1
        repeat(bellHits) {
            for (i in 0 until MAX_ENEMIES) {
                if (!eActive[i] || eDissolve[i] > 0f) continue
                val isBoss = eKind[i] == EnemyKind.ARCHON.id
                eStunTimer[i] = max(eStunTimer[i], if (isBoss) 0.7f else 2.4f)
                eStatus[i] = eStatus[i] or StatusFlags.STUNNED.bit
                if (frostNovaPerk && hypot(eX[i] - px, eZ[i] - pz) < 12f) {
                    eSlowTimer[i] = max(eSlowTimer[i], 3.5f)
                    eStatus[i] = eStatus[i] or StatusFlags.SLOWED.bit
                }
                damageEnemy(i, 42f * dmgMult * matriarchBonus, isCrit = reflected > 0)
            }
        }
        if (synImmortalBastion && reflected > 0) {
            altFireCharge = min(1f, altFireCharge + 0.50f)
        }
        val healAmt = (if (settings.selectedClass == PlayerClass.CANTOR || bellShieldBurst) 1.0f else 0.5f) +
            (if (parryBoost && reflected > 0) 0.5f else 0f)
        shield = min(maxShield, shield + healAmt)
        advanceContract(kind = 2, amount = 1)
        showSubtitle(
            if (reflected > 0) "DZWON ODBIŁ $reflected POCISKI!" else "DZWON POD KATEDRĄ",
            2.1f
        )
        audio.playBell()
    }

    private fun spawnWaveOpening() {
        val count = min(6, 2 + wave / 2)
        for (i in 0 until count) {
            spawnRandomEnemy(forceElite = (i == 0 && wave >= 2 && wave % 2 == 0))
        }
    }

    private fun spawnMiniBossForWave() {
        val mbKinds = arrayOf(EnemyKind.HERALD, EnemyKind.MATRIARCH, EnemyKind.INQUISITOR)
        val kind = mbKinds[((wave - 2).coerceAtLeast(0)) % mbKinds.size]
        val slot = allocateEnemySlot() ?: return
        val angle = randFloat() * (PI.toFloat() * 2f)
        val sx = cos(angle) * 16.5f
        val sz = sin(angle) * 16.5f
        val hp = kind.baseHp * (1f + (wave - 2) * 0.22f) * settings.difficulty.enemyHpMult

        eActive[slot] = true
        eKind[slot] = kind.id
        eElite[slot] = EliteAffix.BLOOD.ordinal
        eStatus[slot] = 0
        eX[slot] = sx
        eY[slot] = if (kind == EnemyKind.MATRIARCH) 1.05f else 2.4f
        eZ[slot] = sz
        eVx[slot] = 0f; eVz[slot] = 0f
        eYaw[slot] = atan2(px - sx, pz - sz)
        eHp[slot] = hp; eMaxHp[slot] = hp
        eHitFlash[slot] = 0f; eDissolve[slot] = 0f
        eAttackTimer[slot] = 2.0f
        eTelegraph[slot] = 0f
        eStunTimer[slot] = 0f; eSlowTimer[slot] = 0f; eMarkTimer[slot] = 0f
        ePulsePhase[slot] = 0f; eBossPhase[slot] = 1
        activeMiniBossSlot = slot

        triggerRipple(sx, sz, 1.85f, 0.88f, 0.22f, 1.45f)
        spawnDecal(sx, sz, 4.8f, 1f)
        spawnBurst(sx, eY[slot], sz, 28, 2.2f, 1.1f, 0.25f, 9f)
        showSubtitle("MINI-BOSS: ${kind.title.uppercase()}", 2.6f)
        audio.playBossRoar()
        val line = when (kind) {
            EnemyKind.HERALD -> "Herold Popiołu rozpościera skrzydła. Strzeż się ognia."
            EnemyKind.MATRIARCH -> "Matka Pająków budzi gniazdo pod bazaltem."
            else -> "Arcyinkwizytor wstępuje na próg Katedry."
        }
        narrate(line, urgent = true)
    }

    private fun spawnArchonBoss() {
        val slot = allocateEnemySlot() ?: 0
        val hp = EnemyKind.ARCHON.baseHp * (1f + (wave / 3 - 1) * 0.55f) * settings.difficulty.enemyHpMult
        eActive[slot] = true
        eKind[slot] = EnemyKind.ARCHON.id
        eElite[slot] = EliteAffix.BLOOD.ordinal
        eStatus[slot] = 0
        eX[slot] = 0f
        eY[slot] = 5.4f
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
        spawnBurst(0f, 5.4f, -12f, 45, 1.8f, 0.55f, 0.25f, 11f)

        cutsceneTimer = 0f
        cutsceneAct = 0
        cutsceneTitle = "ARCHON ZAĆMIENIA"
        cutsceneSubtitle = "Władca Pękniętego Oka zstępuje na arenę!"
        mode = GameMode.CUTSCENE_BOSS
        audio.playBossRoar()
        narrate("Archon Zaćmienia rozrywa niebo. Zbliża się sąd ostateczny.", urgent = true)
    }

    private fun allocateEnemySlot(): Int? {
        for (i in 0 until MAX_ENEMIES) {
            if (!eActive[i]) return i
        }
        return null
    }

    private fun spawnRandomEnemy(forceElite: Boolean, forcedKind: EnemyKind? = null) {
        val slot = allocateEnemySlot() ?: return
        val isSafeOpening = wave == 1 && runTime < 4.5f

        val kind = forcedKind ?: run {
            val r = randFloat()
            if (isSafeOpening) {
                when {
                    r > 0.62f -> EnemyKind.CULTIST
                    r > 0.32f -> EnemyKind.ORACLE
                    else -> EnemyKind.SQUID
                }
            } else {
                when {
                    wave >= 3 && r > 0.90f -> EnemyKind.JUGGERNAUT
                    wave >= 3 && r > 0.80f -> EnemyKind.SENTINEL
                    wave >= 2 && r > 0.70f -> EnemyKind.SERAPH
                    wave >= 2 && r > 0.59f -> EnemyKind.WRAITH
                    wave >= 2 && r > 0.48f -> EnemyKind.ORACLE
                    wave >= 2 && r > 0.37f -> EnemyKind.CULTIST
                    r > 0.24f -> EnemyKind.LEECH
                    r > 0.12f -> EnemyKind.SPIDER
                    else -> EnemyKind.SQUID
                }
            }
        }
        val eliteAffix = if (forceElite) {
            val eRoll = nextEliteRandInt(3)
            when (eRoll) {
                0 -> EliteAffix.ARMORED
                1 -> EliteAffix.FRENZIED
                else -> EliteAffix.BLOOD
            }
        } else EliteAffix.NONE

        // Ensure spawns stay safely >= 14.5 units from the player, and bias Wave 1 into forward view cone
        var sx = 0f
        var sz = 0f
        var found = false
        for (attempt in 0 until 10) {
            val angle = if (isSafeOpening) {
                // Player faces (sin(yaw), cos(yaw)) in negative direction (-sin(yaw), -cos(yaw))
                val fwdAngle = atan2(-cos(yaw), -sin(yaw))
                fwdAngle + (randFloat() - 0.5f) * 2.2f
            } else {
                randFloat() * (PI.toFloat() * 2f)
            }
            val dist = if (isSafeOpening) 18.0f + randFloat() * 3.5f else 16.5f + randFloat() * 5.2f
            val tx = cos(angle) * dist
            val tz = sin(angle) * dist
            if (hypot(tx - px, tz - pz) >= 14.5f) {
                sx = tx
                sz = tz
                found = true
                break
            }
        }
        if (!found) {
            val away = atan2(-pz, -px) + (randFloat() - 0.5f) * 0.8f
            sx = cos(away) * 20.5f
            sz = sin(away) * 20.5f
        }

        val hpScale = (1f + (wave - 1) * 0.20f) * settings.difficulty.enemyHpMult * when (eliteAffix) {
            EliteAffix.ARMORED -> 2.1f
            EliteAffix.FRENZIED -> 1.5f
            EliteAffix.BLOOD -> 1.85f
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
            EnemyKind.SPIDER -> 0.75f
            EnemyKind.ORACLE -> 3.0f + randFloat() * 0.9f
            EnemyKind.CULTIST -> 1.45f
            EnemyKind.WRAITH -> 1.35f
            EnemyKind.JUGGERNAUT -> 1.55f
            EnemyKind.LEECH -> 0.48f
            EnemyKind.SERAPH -> 3.3f + randFloat() * 0.8f
            EnemyKind.SENTINEL -> 1.85f
            EnemyKind.HERALD -> 2.6f
            EnemyKind.MATRIARCH -> 1.05f
            EnemyKind.INQUISITOR -> 1.85f
            EnemyKind.ARCHON -> 5.4f
            EnemyKind.SAPPER -> 1.05f
            EnemyKind.MORTAR -> 1.05f
            EnemyKind.RIFTWEAVER -> 2.1f + randFloat() * 0.5f
            EnemyKind.HARPOONER -> 1.15f
            EnemyKind.GATEKEEPER -> 4.4f
        }
        eZ[slot] = sz
        eVx[slot] = 0f
        eVz[slot] = 0f
        eYaw[slot] = atan2(px - sx, pz - sz)
        eHp[slot] = hp
        eMaxHp[slot] = hp
        eHitFlash[slot] = 0f
        eDissolve[slot] = 0f
        val baseCd = if (isSafeOpening) 2.2f + randFloat() * 1.0f else 1.45f + randFloat() * 1.3f
        eAttackTimer[slot] = baseCd / settings.difficulty.attackRateMult.coerceAtLeast(0.5f)
        eTelegraph[slot] = 0f
        eStunTimer[slot] = 0f
        eSlowTimer[slot] = 0f
        eMarkTimer[slot] = 0f
        ePulsePhase[slot] = randFloat() * 6.28f
        eBossPhase[slot] = 1

        spawnBurst(sx, eY[slot], sz, 10, 0.9f, 0.35f, 1.2f, 5f)
        if (eliteAffix != EliteAffix.NONE) {
            showSubtitle("ELITA: ${eliteAffix.label.uppercase()} ${kind.title.uppercase()}", 2.0f)
        }
    }

    private fun updateEnemies(dt: Float) {
        var count = 0
        var strongestThreat = 0f
        var strongestAngle = 0f
        var bossFound = -1
        var miniBossFound = -1

        for (i in 0 until MAX_ENEMIES) {
            if (!eActive[i]) continue
            if (eDissolve[i] > 0f) {
                eDissolve[i] += dt * (if (eKind[i] == EnemyKind.ARCHON.id) 0.75f else 1.75f)
                if (eDissolve[i] >= 1f) {
                    eActive[i] = false
                    if (activeBossSlot == i) activeBossSlot = -1
                    if (activeMiniBossSlot == i) activeMiniBossSlot = -1
                }
                continue
            }
            count++
            val kind = EnemyKind.entries.getOrElse(eKind[i]) { EnemyKind.SQUID }
            if (kind.isBoss) bossFound = i
            if (kind.isMiniBoss) miniBossFound = i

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

            val elite = EliteAffix.entries[eElite[i]]
            val dx = px - eX[i]
            val dz = pz - eZ[i]
            val dist = hypot(dx, dz).coerceAtLeast(0.01f)
            val dirX = dx / dist
            val dirZ = dz / dist
            eYaw[i] = atan2(dx, dz)

            if (kind == EnemyKind.ARCHON && eBossPhase[i] == 1 && eHp[i] < eMaxHp[i] * 0.5f) {
                eBossPhase[i] = 2
                triggerRipple(eX[i], eZ[i], 1.8f, 0.25f, 0.22f, 1.5f)
                shockwaveDistort = 0.8f
                shakeMag = 0.9f
                showSubtitle("ARCHON II FAZA  ·  ZAĆMIENIE KRWI", 2.4f)
                audio.playBossRoar()
                narrate("Druga faza Archona! Krew spływa z niebios.", urgent = true)
                spawnRandomEnemy(forceElite = false)
                spawnRandomEnemy(forceElite = false)
            }

            var sepX = 0f
            var sepZ = 0f
            for (j in 0 until MAX_ENEMIES) {
                if (j == i || !eActive[j] || eDissolve[j] > 0f) continue
                val sdx = eX[i] - eX[j]
                val sdz = eZ[i] - eZ[j]
                val sd = hypot(sdx, sdz)
                val minSep = if (kind.isBoss) 4.2f else if (kind.isMiniBoss) 3.1f else 2.2f
                if (sd in 0.001f..minSep) {
                    val push = (minSep - sd) / minSep
                    sepX += (sdx / sd) * push * 5.2f
                    sepZ += (sdz / sd) * push * 5.2f
                }
            }

            val slowFactor = if (eSlowTimer[i] > 0f) 0.55f else 1f
            val mutatorSpd = if (currentMutator == ArenaMutator.BLOOD_FRENZY) 1.25f else 1f
            val waveSpeedRamp = when (wave) {
                1 -> 0.80f
                2 -> 0.90f
                else -> 1.0f
            }
            val frenzy = (if (elite == EliteAffix.FRENZIED) 1.38f else 1f) * mutatorSpd * (1f + (tempoMultiplier - 1f) * 0.45f)
            val desiredSpeed = kind.speed * slowFactor * frenzy * waveSpeedRamp * settings.difficulty.enemySpeedMult

            val moveWeight = when (kind) {
                EnemyKind.SQUID -> if (dist < 7f) -0.25f else 1f
                EnemyKind.SPIDER -> 1.18f
                EnemyKind.ORACLE -> if (dist < 11f) -0.35f else 0.7f
                EnemyKind.CULTIST -> if (dist < 10f) -0.30f else 0.85f
                EnemyKind.WRAITH -> 1.24f
                EnemyKind.JUGGERNAUT -> 0.86f
                EnemyKind.LEECH -> 1.32f
                EnemyKind.SERAPH -> if (dist < 12f) -0.3f else 0.9f
                EnemyKind.SENTINEL -> if (dist < 8f) 0f else 0.45f
                EnemyKind.HERALD -> 1.05f
                EnemyKind.MATRIARCH -> if (dist < 8.5f) -0.15f else 0.85f
                EnemyKind.INQUISITOR -> if (dist < 10f) -0.25f else 0.92f
                EnemyKind.ARCHON -> if (dist < 9f) -0.2f else 0.75f
                EnemyKind.SAPPER -> 1.35f
                EnemyKind.MORTAR -> if (dist < 12f) -0.2f else 0.45f
                EnemyKind.RIFTWEAVER -> 1.15f
                EnemyKind.HARPOONER -> 1.10f
                EnemyKind.GATEKEEPER -> if (dist < 10f) -0.2f else 0.70f
            }
            val targetVx = dirX * desiredSpeed * moveWeight + sepX
            val targetVz = dirZ * desiredSpeed * moveWeight + sepZ
            eVx[i] += (targetVx - eVx[i]) * min(1f, dt * 4.5f)
            eVz[i] += (targetVz - eVz[i]) * min(1f, dt * 4.5f)
            eX[i] += eVx[i] * dt
            eZ[i] += eVz[i] * dt

            when (kind) {
                EnemyKind.SQUID -> eY[i] = 2.2f + sin(ePulsePhase[i]) * 0.35f
                EnemyKind.ORACLE -> eY[i] = 3.1f + sin(ePulsePhase[i]) * 0.4f
                EnemyKind.WRAITH -> eY[i] = 1.35f + sin(ePulsePhase[i] * 1.4f) * 0.25f
                EnemyKind.SERAPH -> eY[i] = 3.4f + sin(ePulsePhase[i] * 1.1f) * 0.45f
                EnemyKind.SENTINEL -> eY[i] = 1.85f + sin(ePulsePhase[i] * 0.8f) * 0.18f
                EnemyKind.HERALD -> eY[i] = 2.5f + sin(ePulsePhase[i] * 0.9f) * 0.45f
                EnemyKind.INQUISITOR -> eY[i] = 1.85f + sin(ePulsePhase[i] * 0.7f) * 0.22f
                EnemyKind.ARCHON -> eY[i] = 4.6f + sin(ePulsePhase[i] * 0.5f) * 0.65f
                else -> Unit
            }

            val r = hypot(eX[i], eZ[i])
            if (r > ARENA_RADIUS - 1.4f) {
                eX[i] *= (ARENA_RADIUS - 1.4f) / r
                eZ[i] *= (ARENA_RADIUS - 1.4f) / r
            }

            eAttackTimer[i] -= dt * frenzy * settings.difficulty.attackRateMult
            if (eAttackTimer[i] < 0.78f && eAttackTimer[i] > 0f) {
                val prevT = eTelegraph[i]
                eTelegraph[i] = (1f - eAttackTimer[i] / 0.78f).coerceIn(0f, 1f)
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
                        eVx[i] += dirX * 16.5f; eVz[i] += dirZ * 16.5f
                    }
                    EnemyKind.LEECH -> {
                        eAttackTimer[i] = 1.6f + randFloat() * 0.6f
                        eVx[i] += dirX * 18.5f; eVz[i] += dirZ * 18.5f
                    }
                    EnemyKind.ORACLE -> {
                        eAttackTimer[i] = 3.6f + randFloat() * 1.0f
                        val ringCount = if (elite != EliteAffix.NONE) 8 else 5
                        for (k in 0 until ringCount) {
                            val a = (k.toFloat() / ringCount) * PI.toFloat() * 2f + ePulsePhase[i]
                            spawnProjectile(
                                friendly = false, x = eX[i], y = eY[i] * 0.65f, z = eZ[i],
                                vx = cos(a) * 10.2f, vy = -0.25f, vz = sin(a) * 10.2f,
                                dmg = 1f, pierce = 0, radius = 0.42f, life = 4.0f, cr = 2.2f, cg = 0.22f, cb = 0.28f
                            )
                        }
                    }
                    EnemyKind.CULTIST -> {
                        eAttackTimer[i] = 2.75f + randFloat() * 0.9f
                        fireEnemyProjectile(eX[i], eY[i] + 0.3f, eZ[i], 15.0f, -0.18f, 0.36f, 1.4f, 0.38f, 2.2f)
                        fireEnemyProjectile(eX[i], eY[i] + 0.3f, eZ[i], 15.0f, 0f, 0.36f, 1.4f, 0.38f, 2.2f)
                        fireEnemyProjectile(eX[i], eY[i] + 0.3f, eZ[i], 15.0f, 0.18f, 0.36f, 1.4f, 0.38f, 2.2f)
                    }
                    EnemyKind.WRAITH -> {
                        eAttackTimer[i] = 2.4f + randFloat() * 0.9f
                        if (dist > 4.2f) {
                            val sideAngle = yaw + (if (randFloat() > 0.5f) 1.05f else -1.05f)
                            val bx = px - sin(sideAngle) * 5.6f
                            val bz = pz - cos(sideAngle) * 5.6f
                            val br = hypot(bx, bz)
                            val scaleB = if (br > ARENA_RADIUS - 2f) (ARENA_RADIUS - 2f) / br else 1f
                            eX[i] = bx * scaleB; eZ[i] = bz * scaleB
                            spawnBurst(eX[i], eY[i], eZ[i], 12, 0.36f, 1.55f, 1.85f, 6.5f)
                            fireEnemyProjectile(eX[i], eY[i], eZ[i], 16.2f, 0f, 0.35f, 0.38f, 1.85f, 2.2f)
                        } else {
                            eVx[i] += dirX * 15f; eVz[i] += dirZ * 15f
                        }
                    }
                    EnemyKind.JUGGERNAUT -> {
                        eAttackTimer[i] = 3.2f + randFloat() * 0.8f
                        triggerRipple(eX[i], eZ[i], 1.85f, 0.78f, 0.22f, 1.25f)
                        spawnDecal(eX[i], eZ[i], 3.2f, 0f)
                        for (k in 0 until 6) {
                            val a = (k / 6f) * PI.toFloat() * 2f + ePulsePhase[i] * 0.4f
                            spawnProjectile(
                                friendly = false, x = eX[i], y = 0.75f, z = eZ[i],
                                vx = cos(a) * 9.5f, vy = 0.05f, vz = sin(a) * 9.5f,
                                dmg = 1f, pierce = 0, radius = 0.44f, life = 3.6f, cr = 2.1f, cg = 0.75f, cb = 0.22f
                            )
                        }
                        if (py < 0.7f && dist < 6.2f) hurtPlayer(eX[i], eZ[i], heavy = true)
                    }
                    EnemyKind.SERAPH -> {
                        eAttackTimer[i] = 2.4f + randFloat() * 0.8f
                        fireEnemyProjectile(eX[i], eY[i], eZ[i], 17.5f, -0.09f, 0.35f, 2.3f, 1.75f, 0.38f)
                        fireEnemyProjectile(eX[i], eY[i], eZ[i], 17.5f, 0.09f, 0.35f, 2.3f, 1.75f, 0.38f)
                    }
                    EnemyKind.SENTINEL -> {
                        eAttackTimer[i] = 2.1f + randFloat() * 0.6f
                        for (k in 0 until 4) {
                            val a = (k / 4f) * PI.toFloat() * 2f + ePulsePhase[i] * 0.35f
                            spawnProjectile(
                                friendly = false, x = eX[i], y = 1.45f, z = eZ[i],
                                vx = cos(a) * 11.5f, vy = -0.1f, vz = sin(a) * 11.5f,
                                dmg = 1f, pierce = 0, radius = 0.38f, life = 3.8f, cr = 2.1f, cg = 1.0f, cb = 0.24f
                            )
                        }
                    }
                    EnemyKind.HERALD -> {
                        eAttackTimer[i] = 2.6f
                        eVx[i] += dirX * 14f; eVz[i] += dirZ * 14f
                        triggerRipple(eX[i], eZ[i], 2.0f, 0.85f, 0.22f, 1.35f)
                        for (k in 0 until 8) {
                            val a = (k / 8f) * PI.toFloat() * 2f + ePulsePhase[i] * 0.5f
                            spawnProjectile(
                                friendly = false, x = eX[i], y = 1.8f, z = eZ[i],
                                vx = cos(a) * 11.2f, vy = -0.2f, vz = sin(a) * 11.2f,
                                dmg = 1f, pierce = 0, radius = 0.45f, life = 4.0f, cr = 2.4f, cg = 0.95f, cb = 0.20f
                            )
                        }
                        fireEnemyProjectile(eX[i], eY[i], eZ[i], 15.8f, 0f, 0.46f, 2.4f, 0.32f, 0.22f)
                    }
                    EnemyKind.MATRIARCH -> {
                        eAttackTimer[i] = 3.0f
                        for (s in -2..2) {
                            fireEnemyProjectile(eX[i], 1.15f, eZ[i], 13.8f, s * 0.16f, 0.40f, 2.1f, 0.24f, 0.72f)
                        }
                        if (activeEnemyCount < MAX_ENEMIES - 10) {
                            spawnRandomEnemy(forceElite = false, forcedKind = EnemyKind.LEECH)
                            spawnRandomEnemy(forceElite = false, forcedKind = EnemyKind.LEECH)
                        }
                    }
                    EnemyKind.INQUISITOR -> {
                        eAttackTimer[i] = 2.55f
                        val sideAngle = yaw + (if (randFloat() > 0.5f) 1.4f else -1.4f)
                        val bx = px - sin(sideAngle) * 10.5f
                        val bz = pz - cos(sideAngle) * 10.5f
                        val br = hypot(bx, bz)
                        val sc = if (br > ARENA_RADIUS - 2f) (ARENA_RADIUS - 2f) / br else 1f
                        eX[i] = bx * sc; eZ[i] = bz * sc
                        spawnBurst(eX[i], eY[i], eZ[i], 16, 1.5f, 0.45f, 2.2f, 7f)
                        for (k in 0 until 6) {
                            val a = (k / 6f) * PI.toFloat() * 2f + ePulsePhase[i]
                            spawnProjectile(
                                friendly = false, x = eX[i], y = 1.65f, z = eZ[i],
                                vx = cos(a) * 11.8f, vy = -0.15f, vz = sin(a) * 11.8f,
                                dmg = 1f, pierce = 0, radius = 0.44f, life = 4.2f, cr = 1.6f, cg = 0.45f, cb = 2.4f
                            )
                        }
                    }
                    EnemyKind.ARCHON -> {
                        val phase2 = eBossPhase[i] == 2
                        eAttackTimer[i] = if (phase2) 2.25f else 3.0f
                        val spiralCount = if (phase2) 12 else 8
                        for (k in 0 until spiralCount) {
                            val a = (k.toFloat() / spiralCount) * PI.toFloat() * 2f + ePulsePhase[i] * 0.7f
                            spawnProjectile(
                                friendly = false, x = eX[i], y = eY[i] - 1.2f, z = eZ[i],
                                vx = cos(a) * (if (phase2) 12.2f else 10.4f),
                                vy = -0.8f,
                                vz = sin(a) * (if (phase2) 12.2f else 10.4f),
                                dmg = 1f, pierce = 0, radius = 0.48f, life = 4.6f,
                                cr = if (phase2) 2.4f else 1.9f,
                                cg = if (phase2) 0.28f else 0.72f,
                                cb = if (phase2) 0.25f else 0.18f
                            )
                        }
                        fireEnemyProjectile(eX[i], eY[i] - 0.6f, eZ[i], 16.5f, 0f, 0.50f, 2.4f, 1.2f, 0.2f)
                        if (phase2 && activeEnemyCount < 16) {
                            spawnRandomEnemy(forceElite = false)
                        }
                    }
                    EnemyKind.SAPPER -> {
                        eAttackTimer[i] = 1.8f
                        if (dist < 3.8f) {
                            spawnBurst(eX[i], eY[i], eZ[i], 20, 2.2f, 0.45f, 0.2f, 8f)
                            hurtPlayer(eX[i], eZ[i], heavy = true)
                            eHp[i] = 0f
                        }
                    }
                    EnemyKind.MORTAR -> {
                        eAttackTimer[i] = 3.6f
                        fireEnemyProjectile(eX[i], eY[i] + 0.8f, eZ[i], 12.0f, 0.12f, 0.55f, 2.8f, 1.1f, 0.22f)
                    }
                    EnemyKind.RIFTWEAVER -> {
                        eAttackTimer[i] = 2.8f
                        fireEnemyProjectile(eX[i], eY[i], eZ[i], 13.8f, 0f, 0.42f, 1.2f, 0.3f, 2.5f)
                    }
                    EnemyKind.HARPOONER -> {
                        eAttackTimer[i] = 2.4f
                        fireEnemyProjectile(eX[i], eY[i], eZ[i], 17.5f, 0f, 0.40f, 0.6f, 1.8f, 2.2f)
                    }
                    EnemyKind.GATEKEEPER -> {
                        val phase2 = eBossPhase[i] == 2
                        eAttackTimer[i] = if (phase2) 2.4f else 3.2f
                        for (k in 0 until (if (phase2) 10 else 6)) {
                            val a = (k.toFloat() / 8f) * PI.toFloat() * 2f + ePulsePhase[i]
                            spawnProjectile(
                                friendly = false, x = eX[i], y = eY[i] - 0.5f, z = eZ[i],
                                vx = cos(a) * 11f, vy = -0.4f, vz = sin(a) * 11f,
                                dmg = 1f, pierce = 0, radius = 0.45f, life = 4.2f,
                                cr = 0.4f, cg = 1.9f, cb = 2.5f
                            )
                        }
                    }
                }
            }

            val toEnemyYaw = atan2(-(eX[i] - px), -(eZ[i] - pz))
            val relAngle = wrapAngle(toEnemyYaw - yaw)
            if (abs(relAngle) > 1.05f && dist < 13.5f) {
                val strength = ((13.5f - dist) / 13.5f * (0.65f + eTelegraph[i] * 0.6f)).coerceIn(0f, 1f)
                if (strength > strongestThreat) {
                    strongestThreat = strength
                    strongestAngle = relAngle
                }
            }

            if (dist < kind.radius + 0.65f && abs(py + 1.0f - eY[i]) < (if (kind.isBoss) 4.5f else 1.95f)) {
                val isHeavyContact = kind.isBoss || kind.isMiniBoss || eElite[i] > 0 || kind == EnemyKind.JUGGERNAUT
                hurtPlayer(eX[i], eZ[i], heavy = isHeavyContact)
            }
        }
        activeEnemyCount = count
        activeBossSlot = bossFound
        activeMiniBossSlot = miniBossFound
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
        val baseX = dx / len; val baseY = dy / len; val baseZ = dz / len
        val c = cos(yawOffset); val s = sin(yawOffset)
        spawnProjectile(
            friendly = false, x = sx, y = sy, z = sz,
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

            // Homing steering for Starburst Alt-Fire
            if (pFriendly[i] && pHoming[i]) {
                var bestIdx = -1
                var bestD = 18f
                for (e in 0 until MAX_ENEMIES) {
                    if (!eActive[e] || eDissolve[e] > 0f || pLastHit[i] == e) continue
                    val d = hypot(eX[e] - pX[i], eZ[e] - pZ[i])
                    if (d < bestD) { bestD = d; bestIdx = e }
                }
                if (bestIdx != -1) {
                    val spd = sqrt(pVx[i] * pVx[i] + pVy[i] * pVy[i] + pVz[i] * pVz[i]).coerceAtLeast(1f)
                    val tx = eX[bestIdx] - pX[i]
                    val ty = eY[bestIdx] - pY[i]
                    val tz = eZ[bestIdx] - pZ[i]
                    val tl = sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(0.01f)
                    val blend = min(1f, dt * 8.5f)
                    val nvx = pVx[i] + ((tx / tl) * spd - pVx[i]) * blend
                    val nvy = pVy[i] + ((ty / tl) * spd - pVy[i]) * blend
                    val nvz = pVz[i] + ((tz / tl) * spd - pVz[i]) * blend
                    val nl = sqrt(nvx * nvx + nvy * nvy + nvz * nvz).coerceAtLeast(0.01f)
                    pVx[i] = (nvx / nl) * spd
                    pVy[i] = (nvy / nl) * spd
                    pVz[i] = (nvz / nl) * spd
                }
            }

            pX[i] += pVx[i] * dt
            pY[i] += pVy[i] * dt
            pZ[i] += pVz[i] * dt

            if (pY[i] <= 0.1f || hypot(pX[i], pZ[i]) > ARENA_RADIUS + 4f) {
                if (pFriendly[i] && pExplosive[i] > 0f) {
                    detonateProjectile(pX[i], max(0.3f, pY[i]), pZ[i], pExplosive[i], pDmg[i])
                }
                if (pY[i] <= 0.1f) spawnDecal(pX[i], pZ[i], 0.9f, 0f)
                spawnBurst(pX[i], max(0.2f, pY[i]), pZ[i], 4, pColorR[i], pColorG[i], pColorB[i], 4f)
                pActive[i] = false
                continue
            }

            if (pFriendly[i]) {
                // Destructible heavy enemy orbs: shooting them down awards sparks + 2% ULT
                var hitOrb = false
                for (o in 0 until MAX_PROJ) {
                    if (!pActive[o] || pFriendly[o] || pRadius[o] < 0.40f) continue
                    val odx = pX[i] - pX[o]
                    val ody = pY[i] - pY[o]
                    val odz = pZ[i] - pZ[o]
                    val hitOrbR = pRadius[i] + pRadius[o] + 0.16f
                    if (odx * odx + ody * ody + odz * odz < hitOrbR * hitOrbR) {
                        pActive[o] = false
                        spawnBurst(pX[o], pY[o], pZ[o], 9, 2.2f, 1.0f, 0.3f, 6.5f)
                        triggerWeaponImpact(pX[o], pY[o], pZ[o], 0.62f, 2.2f, 0.95f, 0.35f)
                        ultCharge = min(1f, ultCharge + 0.02f)
                        hitMarker = max(hitMarker, 0.65f)
                        if (pPierce[i] > 0) pPierce[i]-- else pActive[i] = false
                        hitOrb = true
                        break
                    }
                }
                if (hitOrb && !pActive[i]) continue

                for (e in 0 until MAX_ENEMIES) {
                    if (!eActive[e] || eDissolve[e] > 0f || pLastHit[i] == e) continue
                    val kind = EnemyKind.entries.getOrElse(eKind[e]) { EnemyKind.SQUID }
                    val dx = pX[i] - eX[e]
                    val dy = pY[i] - eY[e]
                    val dz = pZ[i] - eZ[e]
                    val hitR = kind.radius + pRadius[i]
                    if (dx * dx + dy * dy + dz * dz < hitR * hitR) {
                        if (pExplosive[i] > 0f) {
                            detonateProjectile(pX[i], pY[i], pZ[i], pExplosive[i], pDmg[i])
                            pActive[i] = false
                            break
                        }
                        val isWeakspot = pY[i] - eY[e] > kind.radius * 0.28f
                        val isCrit = eMarkTimer[e] > 0f || isWeakspot || (critChance > 0f && randFloat() < critChance)
                        damageEnemy(e, pDmg[i], isCrit = isCrit)
                        if ((chainSpark || hasArtifact(Artifact.STORM_EYE) || currentMutator == ArenaMutator.STORM_SURGE) && isCrit) {
                            spawnChainSpark(e, pDmg[i] * 0.45f)
                        }
                        if (slowOnHit) {
                            eSlowTimer[e] = 2.4f
                            eStatus[e] = eStatus[e] or StatusFlags.SLOWED.bit
                        }
                        if (markOnHit || pHoming[i]) {
                            eMarkTimer[e] = 3.8f
                            eStatus[e] = eStatus[e] or StatusFlags.MARKED.bit
                        }
                        if ((ricochetPerk || synPrismRicochet) && !pHoming[i] && pLife[i] > 0.75f && (pPierce[i] > 0 || (synPrismRicochet && isCrit))) {
                            spawnRicochetBolt(e, pX[i], pY[i], pZ[i], pDmg[i] * 0.55f, pColorR[i], pColorG[i], pColorB[i])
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
                    hurtPlayer(pX[i], pZ[i], heavy = pRadius[i] >= 0.42f)
                }
            }
        }
    }

    private fun triggerWeaponFire(intensity: Float, r: Float, g: Float, b: Float) {
        val clamped = intensity.coerceIn(0f, 1.5f)
        if (clamped >= weaponFirePulse * 0.72f) {
            weaponFireColorR = r.coerceIn(0.15f, 2.6f)
            weaponFireColorG = g.coerceIn(0.12f, 2.6f)
            weaponFireColorB = b.coerceIn(0.12f, 2.6f)
        }
        weaponFirePulse = max(weaponFirePulse, clamped)
        weaponFireAberration = max(weaponFireAberration, (clamped * 0.68f).coerceAtMost(1.25f))
    }

    private fun triggerWeaponImpact(x: Float, y: Float, z: Float, strength: Float, r: Float, g: Float, b: Float) {
        val clamped = strength.coerceIn(0f, 1.4f)
        if (clamped >= weaponImpactIntensity * 0.78f) {
            weaponImpactX = x
            weaponImpactY = y
            weaponImpactZ = z
            weaponImpactColorR = r.coerceIn(0.15f, 2.6f)
            weaponImpactColorG = g.coerceIn(0.12f, 2.6f)
            weaponImpactColorB = b.coerceIn(0.12f, 2.6f)
            weaponImpactAge = 0f
        }
        weaponImpactIntensity = max(weaponImpactIntensity, clamped)
        chromaticAberration = max(chromaticAberration, clamped * 0.66f)
    }

    private fun detonateProjectile(cx: Float, cy: Float, cz: Float, radius: Float, dmg: Float) {
        triggerRipple(cx, cz, 2.1f, 0.32f, 0.28f, 1.35f)
        spawnDecal(cx, cz, radius * 0.65f, 0f)
        spawnBurst(cx, cy, cz, 24, 2.4f, 0.48f, 0.25f, 9.5f)
        triggerWeaponImpact(cx, cy, cz, 1.05f, 2.3f, 0.36f, 0.42f)
        shockwaveDistort = max(shockwaveDistort, 0.72f)
        audio.playEnemyDeath(stereoPan(cx, cz), true)
        for (j in 0 until MAX_ENEMIES) {
            if (!eActive[j] || eDissolve[j] > 0f) continue
            if (hypot(eX[j] - cx, eZ[j] - cz) <= radius) {
                damageEnemy(j, dmg, isCrit = true)
            }
        }
    }

    private fun spawnRicochetBolt(originIdx: Int, x: Float, y: Float, z: Float, dmg: Float, cr: Float, cg: Float, cb: Float) {
        var targetIdx = -1
        var bestD = 12f
        for (j in 0 until MAX_ENEMIES) {
            if (j == originIdx || !eActive[j] || eDissolve[j] > 0f) continue
            val d = hypot(eX[j] - x, eZ[j] - z)
            if (d < bestD) { bestD = d; targetIdx = j }
        }
        if (targetIdx == -1) return
        val dx = eX[targetIdx] - x
        val dy = (eY[targetIdx] + 0.4f) - y
        val dz = eZ[targetIdx] - z
        val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.01f)
        spawnProjectile(
            friendly = true,
            x = x, y = y, z = z,
            vx = (dx / len) * 52f, vy = (dy / len) * 52f, vz = (dz / len) * 52f,
            dmg = dmg, pierce = 0, radius = 0.24f, life = 0.65f,
            cr = cr * 1.15f, cg = cg * 1.15f, cb = cb * 1.15f
        )
    }

    private fun spawnChainSpark(originIdx: Int, dmg: Float) {
        val ox = eX[originIdx]; val oz = eZ[originIdx]
        var hits = 0
        val maxHops = if (synEmberStorm) 4 else 2
        for (j in 0 until MAX_ENEMIES) {
            if (j == originIdx || !eActive[j] || eDissolve[j] > 0f) continue
            if (hypot(eX[j] - ox, eZ[j] - oz) < 7.5f) {
                damageEnemy(j, dmg, isCrit = false)
                hits++
                if (hits >= maxHops) break
            }
        }
    }

    private fun damageEnemy(idx: Int, baseAmount: Float, isCrit: Boolean) {
        val kindId = eKind[idx]
        val kindObj = EnemyKind.entries.getOrElse(kindId) { EnemyKind.SQUID }
        val isBossTarget = kindObj.isBoss
        val isMiniBossTarget = kindObj.isMiniBoss
        val isEliteTarget = eElite[idx] != 0 || isMiniBossTarget || isBossTarget
        val isFlyer = kindObj == EnemyKind.SQUID || kindObj == EnemyKind.ORACLE || kindObj == EnemyKind.SERAPH || isBossTarget

        val squidBonus = if (isFlyer) 1f + bestiaryTier(EnemyKind.SQUID) * 0.05f else 1f
        val juggBonus = if (isEliteTarget) 1f + bestiaryTier(EnemyKind.JUGGERNAUT) * 0.06f else 1f
        val heraldBonus = if (isMiniBossTarget) 1f + bestiaryTier(EnemyKind.HERALD) * 0.08f else 1f
        val archonBonus = if (isBossTarget) 1f + bestiaryTier(EnemyKind.ARCHON) * 0.07f else 1f
        val titanBonus = if (isEliteTarget && titanSlayer) 1.28f else 1f
        val execMarkBonus = if (isEliteTarget && hasArtifact(Artifact.EXECUTIONER_MARK)) 1.25f else 1f
        val frostBonus = if (synFrostCataclysm && eSlowTimer[idx] > 0f) 1.28f else 1f
        val oracleCritBonus = bestiaryTier(EnemyKind.ORACLE) * 0.05f + critBonusMult

        val critMult = if (isCrit) {
            (if (settings.selectedClass == PlayerClass.LANCER) 2.0f else 1.38f) + oracleCritBonus
        } else 1f
        if (isCrit && synOracleHeart) {
            altFireCharge = min(1f, altFireCharge + 0.05f)
        }
        val execMult = if (executeLowHp && eHp[idx] < eMaxHp[idx] * 0.22f) 1.55f else 1f
        val finalDmg = baseAmount * critMult * execMult * squidBonus * juggBonus * heraldBonus * archonBonus * titanBonus * execMarkBonus * frostBonus
        eHp[idx] -= finalDmg
        eHitFlash[idx] = 1f
        hitMarker = 1f
        spawnDamageNumber(
            x = eX[idx] + (randFloat() - 0.5f) * 0.65f,
            y = eY[idx] + (if (isBossTarget) 2.4f else 1.35f) + (randFloat() - 0.5f) * 0.35f,
            z = eZ[idx] + (randFloat() - 0.5f) * 0.65f,
            amount = max(1, finalDmg.toInt()),
            isCrit = isCrit || execMult > 1.1f
        )
        if (isCrit || execMult > 1.1f) {
            advanceContract(kind = 1, amount = 1)
            triggerWeaponImpact(
                eX[idx], eY[idx], eZ[idx],
                strength = if (isBossTarget || isMiniBossTarget) 0.88f else 0.62f,
                r = lastFlashR * 1.55f, g = lastFlashG * 1.55f, b = lastFlashB * 1.55f
            )
        } else {
            triggerWeaponImpact(
                eX[idx], eY[idx], eZ[idx],
                strength = if (isBossTarget || isMiniBossTarget) 0.34f else 0.22f,
                r = lastFlashR * 1.25f, g = lastFlashG * 1.25f, b = lastFlashB * 1.25f
            )
        }
        audio.playHit(stereoPan(eX[idx], eZ[idx]))
        spawnBurst(eX[idx], eY[idx], eZ[idx], 5, 1.5f, 0.85f, 0.35f, 5.5f)

        if (eHp[idx] <= 0f && eDissolve[idx] == 0f) {
            eDissolve[idx] = 0.01f
            val isBoss = isBossTarget
            val isMiniBoss = isMiniBossTarget
            val isElite = eElite[idx] != 0 && !isBoss && !isMiniBoss
            val wasMarked = eMarkTimer[idx] > 0f
            val wasPierced = (eStatus[idx] and StatusFlags.PIERCED.bit) != 0
            val closeRange = hypot(eX[idx] - px, eZ[idx] - pz) < 7.5f
            kills++
            advanceContract(kind = 0, amount = 1)
            vitalityDropCounter++
            val vitReq = if (settings.difficulty == com.example.ember.model.DifficultyTier.ABYSSAL) 22 else 15
            if (vitalityDropCounter >= vitReq) {
                vitalityDropCounter = 0
                spawnGem(eX[idx], max(0.7f, eY[idx]), eZ[idx], 99)
            }
            if (kindId in runKillsByKind.indices) {
                runKillsByKind[kindId]++
            }

            if (settings.selectedClass == PlayerClass.REAPER && closeRange) {
                closeKillsCounter++
                if (closeKillsCounter >= 12) {
                    closeKillsCounter = 0
                    shield = min(maxShield, shield + 1f)
                    showSubtitle("ŻNIWO BLISKOŚCI: +1 TARCZA", 1.5f)
                }
            }

            if (vitalLeechPerk || synGoldenVampire || hasArtifact(Artifact.VAMPIRE_FANG)) {
                leechKillsCounter++
                val req = when {
                    synGoldenVampire -> 12
                    hasArtifact(Artifact.VAMPIRE_FANG) -> 15
                    else -> 18
                }
                if (leechKillsCounter >= req) {
                    leechKillsCounter = 0
                    shield = min(maxShield, shield + 1f)
                    showSubtitle("KRWIOPIJCA: +1 TARCZA", 1.4f)
                }
            }

            if (settings.selectedClass == PlayerClass.ORACLE_HUNTER && wasMarked) {
                spawnChainSpark(idx, 24f * dmgMult)
            }
            if (synNightEclipse && wasMarked) {
                ultCharge = min(1f, ultCharge + 0.025f)
            }
            if (synEternalLoop && (isElite || isMiniBoss || isBoss) && ultActiveTimer > 0f) {
                ultActiveTimer += 1.2f
            }
            val triggerBloodNova = (synBloodLance && wasPierced) ||
                (bloodNovaPerk && (isCrit || closeRange)) ||
                (synBloodEcho && wasMarked)
            if (triggerBloodNova && !inNovaBurst) {
                inNovaBurst = true
                triggerRipple(eX[idx], eZ[idx], 1.85f, 0.25f, 0.28f, 0.9f)
                spawnBurst(eX[idx], eY[idx], eZ[idx], 14, 2.2f, 0.28f, 0.32f, 7.5f)
                for (j in 0 until MAX_ENEMIES) {
                    if (j == idx || !eActive[j] || eDissolve[j] > 0f) continue
                    if (hypot(eX[j] - eX[idx], eZ[j] - eZ[idx]) < 5.2f) {
                        damageEnemy(j, 24f * dmgMult, isCrit = false)
                    }
                }
                inNovaBurst = false
            }

            if (isBoss) {
                bossesKilled++
                hitstopTimer = 0.09f
                slowMoTimer = 0.32f
                shakeMag = 1.25f
                weaponRecoil = 1.0f
                fovDeg = min(98f, fovDeg + 4.2f)
                shockwaveDistort = 1.0f
                triggerWeaponImpact(eX[idx], eY[idx], eZ[idx], 1.35f, 2.4f, 0.85f, 0.32f)
                maxShield += 1f
                shield = maxShield
                triggerRipple(eX[idx], eZ[idx], 1.8f, 1.1f, 0.32f, 1.8f)
                spawnDecal(eX[idx], eZ[idx], 6.8f, 2f)
                spawnBurst(eX[idx], eY[idx], eZ[idx], 72, 2.2f, 1.2f, 0.32f, 14f)
                showSubtitle("ARCHON POKONANY! +1 MAKS. TARCZA", 2.8f)
                narrate("Archon upadł. Wybierz zaginiony artefakt Otchłani.", urgent = true)
                audio.playBossDeath()
                for (g in 0 until 7) {
                    spawnGem(
                        eX[idx] + (randFloat() - 0.5f) * 3.2f,
                        max(1.0f, eY[idx] * 0.5f),
                        eZ[idx] + (randFloat() - 0.5f) * 3.2f,
                        if (g == 0) 99 else 3
                    )
                }
                presentArtifactChoices()
            } else if (isMiniBoss) {
                elitesKilled++
                hitstopTimer = 0.06f
                slowMoTimer = 0.20f
                shakeMag = 0.95f
                weaponRecoil = 1.0f
                shockwaveDistort = 0.72f
                triggerWeaponImpact(eX[idx], eY[idx], eZ[idx], 1.08f, 2.2f, 0.48f, 0.35f)
                triggerRipple(eX[idx], eZ[idx], 2.0f, 0.95f, 0.25f, 1.5f)
                spawnDecal(eX[idx], eZ[idx], 4.8f, 1f)
                spawnBurst(eX[idx], eY[idx], eZ[idx], 42, 2.1f, 0.95f, 0.24f, 11f)
                showSubtitle("${kindObj.title.uppercase()} POKONANY! ARTEFAKT", 2.4f)
                narrate("${kindObj.title} został obalony. Weź swój łup.", urgent = false)
                audio.playEnemyDeath(stereoPan(eX[idx], eZ[idx]), true)
                spawnGem(eX[idx], max(0.8f, eY[idx]), eZ[idx], 99)
                for (g in 0 until 4) {
                    spawnGem(
                        eX[idx] + (randFloat() - 0.5f) * 1.6f,
                        max(0.7f, eY[idx]),
                        eZ[idx] + (randFloat() - 0.5f) * 1.6f,
                        2
                    )
                }
                presentArtifactChoices()
            } else if (isElite) {
                elitesKilled++
                hitstopTimer = max(hitstopTimer, 0.045f)
                shakeMag = max(shakeMag, 0.72f)
                weaponRecoil = max(weaponRecoil, 1.0f)
                fovDeg = min(96f, fovDeg + 2.8f)
                triggerWeaponImpact(eX[idx], eY[idx], eZ[idx], 0.82f, 1.95f, 0.45f, 0.28f)
                spawnDecal(eX[idx], eZ[idx], 3.4f, 1f)
                spawnBurst(eX[idx], eY[idx], eZ[idx], 28, 1.9f, 0.65f, 0.2f, 8.8f)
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
                hitstopTimer = max(hitstopTimer, 0.024f)
                weaponRecoil = max(weaponRecoil, 0.92f)
                shakeMag = max(shakeMag, 0.28f)
                fovDeg = min(94f, fovDeg + 1.8f)
                audio.playEnemyDeath(stereoPan(eX[idx], eZ[idx]), false)
                spawnBurst(eX[idx], eY[idx], eZ[idx], 15, 1.9f, 0.65f, 0.2f, 8.2f)
                val gemCount = when (kindObj) {
                    EnemyKind.JUGGERNAUT, EnemyKind.SENTINEL -> 3
                    EnemyKind.ORACLE, EnemyKind.CULTIST, EnemyKind.WRAITH, EnemyKind.SERAPH -> 2
                    else -> 1
                } + if (currentMutator == ArenaMutator.ELITE_SWARM) 1 else 0
                for (g in 0 until gemCount) {
                    spawnGem(
                        eX[idx] + (randFloat() - 0.5f) * 0.8f,
                        max(0.6f, eY[idx]),
                        eZ[idx] + (randFloat() - 0.5f) * 0.8f,
                        1
                    )
                }
            }
            ultCharge = min(1f, ultCharge + if (isBoss) 0.55f else if (isMiniBoss) 0.35f else if (isElite) 0.18f else 0.055f)
            streak++
            streakTimer = 4.6f
            maxStreak = max(maxStreak, streak)
            if (streak % 18 == 0 && shield < maxShield) {
                shield = min(maxShield, shield + 1f)
                showSubtitle("SERIA ×$streak: +1 TARCZA", 1.5f)
            }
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

    private fun hurtPlayer(srcX: Float, srcZ: Float, heavy: Boolean = false) {
        if (invulnTimer > 0f || mode != GameMode.PLAYING) return
        shield -= 1f
        invulnTimer = 0.95f
        val isCriticalHit = heavy || shield <= 1f
        damageFlash = 1.0f
        chromaticAberration = max(chromaticAberration, if (isCriticalHit) 1.0f else 0.80f)
        heavyDamageDistort = max(heavyDamageDistort, if (isCriticalHit) 1.0f else 0.72f)
        shockwaveDistort = max(shockwaveDistort, if (isCriticalHit) 0.92f else 0.56f)
        shakeMag = max(shakeMag, if (isCriticalHit) 1.0f else 0.84f)
        audio.playHurt(stereoPan(srcX, srcZ))

        // Basalt Heart thorns or Martyr Seal shield-break stun
        if (hasArtifact(Artifact.BASALT_HEART) || hasArtifact(Artifact.MARTYR_SEAL)) {
            triggerRipple(px, pz, 2.0f, 0.35f, 0.30f, 1.2f)
            for (i in 0 until MAX_ENEMIES) {
                if (eActive[i] && eDissolve[i] <= 0f && hypot(eX[i] - px, eZ[i] - pz) < 9.5f) {
                    damageEnemy(i, 36f * dmgMult, isCrit = true)
                    if (hasArtifact(Artifact.MARTYR_SEAL) && eKind[i] != EnemyKind.ARCHON.id) {
                        eStunTimer[i] = max(eStunTimer[i], 2.0f)
                    }
                }
            }
        }

        if (shield <= 0f) {
            mode = GameMode.DEAD
            narrate("Otchłań pochłonęła kolejnego wędrowca. Powstań ponownie.", urgent = true, duration = 4.2f)
            val archonBonusShards = bossesKilled * bestiaryTier(EnemyKind.ARCHON) * 12
            val cultistShardMult = 1f + bestiaryTier(EnemyKind.CULTIST) * 0.06f
            val greedShardMult = 1f + metaRank(MetaUpgrade.GREED_SHARDS) * 0.12f
            val baseShards = (kills * 2 + elitesKilled * 14 + bossesKilled * 60 + wave * 6 + (maxStreak / 2) + contractShardsBonus).coerceAtLeast(10)
            val shardsEarned = ((baseShards + archonBonusShards) * cultistShardMult * greedShardMult * settings.difficulty.shardMult).toInt()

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
                newBestiaryTiers = newTiers,
                artifactsCollected = activeArtifacts.map { it.title },
                weaponUsed = settings.effectiveWeapon().title,
                difficultyTitle = settings.difficulty.title,
                contractsCompleted = contractsCompleted
            )
            lastResult = res
            if (!resultSent) {
                resultSent = true
                onRunFinished(res)
            }
        } else {
            showSubtitle("TARCZA OSŁABŁA", 1.3f)
            if (shield <= 1f && !lowShieldNarrated) {
                lowShieldNarrated = true
                narrate("Ostatnia tarcza drży na krawędzi.", urgent = false)
            }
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
                    val xpMult = (if (eclipseXpBoost) 1.35f else 1f) * (if (hasArtifact(Artifact.ALCHEMIST_ORB)) 1.25f else 1f)
                    xp += v * xpMult
                    streak++
                    streakTimer = 4.6f
                    maxStreak = max(maxStreak, streak)
                    lastFlashR = 0.96f; lastFlashG = 0.72f; lastFlashB = 0.28f
                    lastFlashStrength = max(lastFlashStrength, 0.35f)
                    audio.playGem(streak, stereoPan(gX[i], gZ[i]))
                    if (xp >= xpToNext) {
                        xp -= xpToNext
                        level++
                        xpToNext = 7f + level * 4.2f
                        presentChoices(forcePact = (level % 3 == 0))
                    }
                }
            }
        }
    }

    private fun presentArtifactChoices(keepMode: Boolean = false) {
        val avail = Artifact.entries.filter { !activeArtifacts.contains(it) }
        if (avail.isEmpty()) {
            if (!keepMode) presentChoices(forcePact = false)
            return
        }
        currentChoicePoolMode = ChoiceKind.ARTIFACT
        activeChoices = avail.shuffled().take(3).map { art ->
            UpgradeOption(
                id = "art_${art.name}",
                kind = ChoiceKind.ARTIFACT,
                branch = "ARTEFAKT",
                title = art.title,
                description = art.desc,
                accentHex = art.accentHex,
                rarity = UpgradeRarity.EPIC
            )
        }
        mode = GameMode.CHOICE
        audio.setPaused(true)
    }

    private fun presentChoices(forcePact: Boolean) {
        currentChoicePoolMode = if (forcePact) ChoiceKind.PACT else ChoiceKind.EVOLUTION
        val pool = if (forcePact) {
            listOf(
                UpgradeOption("pact_blood", ChoiceKind.PACT, "PAKT KRWI", "Krwawy Dar", "+48% obrażeń · −1 tarcza", 0xFFE83340, UpgradeRarity.CURSED),
                UpgradeOption("pact_whisper", ChoiceKind.PACT, "PAKT SZEPTU", "Szept Otchłani", "+22% prędkość · szybkie ULT i fale", 0xFFC77DFF, UpgradeRarity.CURSED),
                UpgradeOption("pact_shadow", ChoiceKind.PACT, "PAKT CIENIA", "Zasłona Cienia", "+32% szybkostrzelność · +7 j. magnes", 0xFF2DCAD9, UpgradeRarity.CURSED),
                UpgradeOption("pact_glass", ChoiceKind.PACT, "PAKT SZKŁA", "Ostrze Ze Szkła", "+55% obrażeń · −1 maks. tarcza", 0xFFFFCF75, UpgradeRarity.CURSED),
                UpgradeOption("pact_chaos", ChoiceKind.PACT, "PAKT CHAOSU", "Losowy Dar", "+22% szybkostrzelność + losowy Artefakt", 0xFFC77DFF, UpgradeRarity.CURSED)
            )
        } else {
            listOf(
                UpgradeOption("evo_lance", ChoiceKind.EVOLUTION, "EWOLUCJA", "Lanca", "+2 przebicia · +18% obrażeń", 0xFF2DCAD9, UpgradeRarity.RARE),
                UpgradeOption("evo_sickle", ChoiceKind.EVOLUTION, "EWOLUCJA", "Sierp", "Spowalnia wrogów · +12% tempo", 0xFFE83340, UpgradeRarity.COMMON),
                UpgradeOption("evo_star", ChoiceKind.EVOLUTION, "EWOLUCJA", "Gwiazda", "Piętnuje cele (kryty) · magnes", 0xFFFFC86B, UpgradeRarity.RARE),
                UpgradeOption("evo_aegis", ChoiceKind.EVOLUTION, "EWOLUCJA", "Tarcza Fazowa", "+1 maks. tarcza i odnowienie", 0xFF2DCAD9, UpgradeRarity.RARE),
                UpgradeOption("evo_ember", ChoiceKind.EVOLUTION, "EWOLUCJA", "Żar Serii", "+24% szybkostrzelność · moc Żaru", 0xFFE89B3C, UpgradeRarity.RARE),
                UpgradeOption("evo_bell", ChoiceKind.EVOLUTION, "EWOLUCJA", "Echo Dzwonu", "Szybsze odnowienie Dzwonu", 0xFFC77DFF, UpgradeRarity.COMMON),
                UpgradeOption("evo_twin", ChoiceKind.EVOLUTION, "EWOLUCJA", "Bliźniacze Strzały", "+1 pocisk w salwie · +8% obrażeń", 0xFFFFCF75, UpgradeRarity.EPIC),
                UpgradeOption("evo_venom", ChoiceKind.EVOLUTION, "EWOLUCJA", "Żądło Pustki", "Egzekucja (+55% poniżej 22% HP)", 0xFFE83340, UpgradeRarity.RARE),
                UpgradeOption("evo_spark", ChoiceKind.EVOLUTION, "EWOLUCJA", "Grzmot Serii", "Łańcuchowy przeskok iskry przy krycie", 0xFF39D2C0, UpgradeRarity.RARE),
                UpgradeOption("evo_eclipse", ChoiceKind.EVOLUTION, "EWOLUCJA", "Sfera Zaćmienia", "+35% XP z klejnotów · +6 j. magnes", 0xFFC77DFF, UpgradeRarity.COMMON),
                UpgradeOption("evo_bastion", ChoiceKind.EVOLUTION, "EWOLUCJA", "Korona Bazaltu", "Dzwon odnawia +1 tarczę · +1 maks.", 0xFF2DCAD9, UpgradeRarity.EPIC),
                UpgradeOption("evo_alt_cd", ChoiceKind.EVOLUTION, "ALT-OGIEŃ", "Rytm Alchemii", "−28% odnowienia Alt-Ognia · +22% obr. Alt", 0xFFE89B3C, UpgradeRarity.RARE),
                UpgradeOption("evo_alt_nova", ChoiceKind.EVOLUTION, "ALT-OGIEŃ", "Odłamek Relikwii", "Alt-Ogień wywołuje dodatkowy wybuch AoE", 0xFFFFB703, UpgradeRarity.EPIC),
                UpgradeOption("evo_pierce_crit", ChoiceKind.EVOLUTION, "PRECYZJA", "Grot Zaćmienia", "+1 przebicie · +25% obrażeń krytycznych", 0xFF2DCAD9, UpgradeRarity.RARE),
                UpgradeOption("evo_wind_step", ChoiceKind.EVOLUTION, "MOBILNOŚĆ", "Krok Cienia", "+14% prędkości ruchu · krótszy Zryw", 0xFF39D2C0, UpgradeRarity.COMMON),
                UpgradeOption("evo_titan_slayer", ChoiceKind.EVOLUTION, "ŁOWCA", "Zguba Kolosów", "+28% obr. w elity, mini-bossy i bossy", 0xFFE83340, UpgradeRarity.RARE),
                UpgradeOption("evo_vital_leech", ChoiceKind.EVOLUTION, "WAMPIRYZM", "Krwiopijca", "Co 18 zabójstw odnawia +1 tarczę", 0xFFD92638, UpgradeRarity.EPIC),
                UpgradeOption("evo_sun_aura", ChoiceKind.EVOLUTION, "AURA", "Płomień Katedry", "Pali wrogów wokół gracza co sekundę", 0xFFE89B3C, UpgradeRarity.RARE),
                UpgradeOption("evo_glass_burst", ChoiceKind.EVOLUTION, "SALWA", "Kryształowa Fala", "+1 pocisk w salwie · +18% obrażeń", 0xFFFFCF75, UpgradeRarity.EPIC),
                UpgradeOption("evo_parry_god", ChoiceKind.EVOLUTION, "DZWON", "Mistrz Dzwonu", "+65% obr. parowanych pocisków · szybszy Dzwon", 0xFFC77DFF, UpgradeRarity.RARE),
                UpgradeOption("evo_acrobat", ChoiceKind.EVOLUTION, "MOBILNOŚĆ", "Taniec Pustki", "+1 skok w powietrzu (potrójny skok)", 0xFF39D2C0, UpgradeRarity.COMMON),
                UpgradeOption("evo_ult_surge", ChoiceKind.EVOLUTION, "ZAĆMIENIE", "Pętla Zaćmienia", "+35% ładowania ULT · dłuższe działanie", 0xFFC77DFF, UpgradeRarity.RARE),
                UpgradeOption("evo_magnet_gold", ChoiceKind.EVOLUTION, "RELIKWIARZ", "Złoty Relikwiarz", "+35% XP · +8 j. zasięgu klejnotów", 0xFFFFC86B, UpgradeRarity.COMMON),
                UpgradeOption("evo_berserk", ChoiceKind.EVOLUTION, "TEMPO", "Furia Krawędzi", "Tempo zwiększa obrażenia aż do +35%", 0xFFE83340, UpgradeRarity.EPIC),
                UpgradeOption("evo_ricochet", ChoiceKind.EVOLUTION, "RYKOSZET", "Odbicie Pustki", "+1 przebicie · +12% obrażeń · rykoszet", 0xFF2DCAD9, UpgradeRarity.RARE),
                UpgradeOption("evo_frost_nova", ChoiceKind.EVOLUTION, "MRÓZ", "Mroźna Nova", "Zryw i Dzwon spowalniają wrogów wokół", 0xFF39D2C0, UpgradeRarity.RARE),
                UpgradeOption("evo_alt_echo", ChoiceKind.EVOLUTION, "ALT-OGIEŃ", "Pogłos Relikwii", "+28% obr. Alt-Ognia · zwraca +18% ładunku", 0xFFFFB703, UpgradeRarity.EPIC),
                UpgradeOption("evo_crit_surge", ChoiceKind.EVOLUTION, "PRECYZJA", "Oko Zagłady", "+14% szansy kryta · +22% mocy kryta", 0xFFFFC86B, UpgradeRarity.EPIC),
                UpgradeOption("evo_blood_nova", ChoiceKind.EVOLUTION, "KREW", "Rozbłysk Krwi", "Zabójstwa z bliska lub krytem tworzą falę AoE", 0xFFE83340, UpgradeRarity.RARE),
                UpgradeOption("evo_cascade", ChoiceKind.EVOLUTION, "TEMPO", "Kaskada Żaru", "+18% szybkostrzelności · szybszy Żar", 0xFFE89B3C, UpgradeRarity.RARE)
            )
        }
        activeChoices = pool.shuffled().take(3)
        mode = GameMode.CHOICE
        audio.setPaused(true)
    }

    private fun spawnShrine() {
        val a = randFloat() * (PI.toFloat() * 2f)
        val r = 6.5f + randFloat() * 11f
        shrineActive = true
        shrineX = cos(a) * r
        shrineZ = sin(a) * r
        shrineKind = nextEliteRandInt(3)
        triggerRipple(shrineX, shrineZ, 1.4f, 1.1f, 0.35f, 1.0f)
        spawnBurst(shrineX, 1.5f, shrineZ, 16, 2.2f, 1.6f, 0.4f, 6f)
        val name = when (shrineKind) {
            0 -> "Relikwiarz Artefaktu"
            1 -> "Krwawy Ołtarz"
            else -> "Kapliczka Sanktuarium"
        }
        showSubtitle("POJAWIŁ SIĘ $name!", 2.2f)
        narrate("Na arenie wyłonił się $name.", urgent = false)
    }

    private fun updateShrineProximity() {
        if (!shrineActive) return
        val d = hypot(px - shrineX, pz - shrineZ)
        if (d < 2.2f) {
            shrineActive = false
            val kind = shrineKind
            triggerRipple(shrineX, shrineZ, 2.1f, 1.4f, 0.4f, 1.5f)
            audio.playUpgrade()
            when (kind) {
                0 -> {
                    narrate("Otwierasz Relikwiarz Artefaktu.", urgent = true)
                    presentArtifactChoices()
                }
                1 -> {
                    if (shield > 1f) {
                        shield = max(1f, shield - 1f)
                        dmgMult *= 1.25f
                        showSubtitle("KRWAWY OŁTARZ: −1 TARCZA · +25% OBRAŻEŃ", 2.4f)
                        narrate("Oddajesz tarczę za krwawą siłę.", urgent = false)
                    } else {
                        ultCharge = 1f
                        showSubtitle("KRWAWY OŁTARZ: PEŁNE ULT!", 2.2f)
                    }
                }
                else -> {
                    shield = maxShield
                    bellCharge = 1f
                    altFireCharge = 1f
                    showSubtitle("SANKTUARIUM: PEŁNA TARCZA I ZDOLNOŚCI", 2.3f)
                    narrate("Sanktuarium odnawia twoją tarczę i broń.", urgent = false)
                }
            }
        }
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
            ptX[slot] = x; ptY[slot] = y; ptZ[slot] = z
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
        cr: Float, cg: Float, cb: Float,
        homing: Boolean = false, explosiveRadius: Float = 0f
    ) {
        for (i in 0 until MAX_PROJ) {
            if (!pActive[i]) {
                pActive[i] = true
                pFriendly[i] = friendly
                pHoming[i] = homing
                pExplosive[i] = explosiveRadius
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

    private fun rollWaveContract(wave: Int) {
        contractKind = (wave - 1 + nextEliteRandInt(3)) % 3
        contractProgress = 0
        contractDone = false
        contractTarget = when (contractKind) {
            0 -> (5 + wave * 2).coerceAtMost(20)
            1 -> (4 + wave).coerceAtMost(14)
            else -> (2 + wave / 3).coerceAtMost(5)
        }
    }

    private fun contractLabel(): String = when (contractKind) {
        0 -> "KONTRAKT: ZABIJ $contractProgress/$contractTarget"
        1 -> "KONTRAKT: KRYTY $contractProgress/$contractTarget"
        else -> "KONTRAKT: ALT/DZWON $contractProgress/$contractTarget"
    }

    private fun advanceContract(kind: Int, amount: Int) {
        if (contractDone || contractKind != kind) return
        contractProgress = min(contractTarget, contractProgress + amount)
        if (contractProgress >= contractTarget) {
            contractDone = true
            contractsCompleted++
            contractShardsBonus += 12
            if (shield < maxShield) {
                shield = min(maxShield, shield + 1f)
                showSubtitle("KONTRAKT UKOŃCZONY! +12 ✦ · +1 TARCZA", 2.1f)
            } else {
                ultCharge = min(1f, ultCharge + 0.30f)
                showSubtitle("KONTRAKT UKOŃCZONY! +12 ✦ · +30% ULT", 2.1f)
            }
            xp += 4.0f
            audio.playUpgrade()
            narrate("Kontrakt fali wypełniony. Odbierz łup popiołu.", urgent = false)
        }
    }

    private fun resetPools() {
        eActive.fill(false)
        pActive.fill(false)
        gActive.fill(false)
        relActive.fill(false)
        dnActive.fill(false)
        ripStrength.fill(0f)
        decAlpha.fill(0f)
        hActive.fill(false)
        worldEventLabel = ""
        worldEventProgress = 0f
        activeEnemyCount = 0
        activeBossSlot = -1
        activeMiniBossSlot = -1
        for (i in 96 until MAX_PARTICLES) ptActive[i] = false
    }

    private fun hasAutoFireTarget(): Boolean {
        val fwdX = -sin(yaw) * cos(pitch)
        val fwdY = sin(pitch)
        val fwdZ = -cos(yaw) * cos(pitch)
        for (i in 0 until MAX_ENEMIES) {
            if (!eActive[i] || eDissolve[i] > 0f) continue
            val dx = eX[i] - camX
            val dy = eY[i] - camY
            val dz = eZ[i] - camZ
            val dist = sqrt(dx * dx + dy * dy + dz * dz)
            if (dist < 7.5f) return true
            if (dist <= 30f && dist > 0.01f) {
                val dot = (dx * fwdX + dy * fwdY + dz * fwdZ) / dist
                if (dot >= 0.78f) return true
            }
        }
        return false
    }

    private fun triggerAirSlam(cx: Float, cz: Float) {
        triggerRipple(cx, cz, 1.8f, 0.72f, 0.22f, 1.4f)
        spawnDecal(cx, cz, 4.2f, 1f)
        spawnBurst(cx, 0.6f, cz, 26, 2.0f, 0.85f, 0.25f, 10f)
        shakeMag = max(shakeMag, 0.72f)
        chromaticAberration = max(chromaticAberration, 0.42f)
        shockwaveDistort = max(shockwaveDistort, 0.55f)
        audio.playEnemyDeath(0f, true)
        val slamMult = 1f + bestiaryTier(EnemyKind.MATRIARCH) * 0.06f
        for (i in 0 until MAX_ENEMIES) {
            if (!eActive[i] || eDissolve[i] > 0f) continue
            val dx = eX[i] - cx
            val dz = eZ[i] - cz
            val d = hypot(dx, dz)
            if (d < 7.5f) {
                damageEnemy(i, 38f * dmgMult * slamMult, isCrit = true)
                eStunTimer[i] = max(eStunTimer[i], 0.9f)
                if (d > 0.05f && eKind[i] != EnemyKind.ARCHON.id) {
                    eVx[i] += (dx / d) * 14f
                    eVz[i] += (dz / d) * 14f
                }
            }
        }
    }

    private fun spawnRandomRelic() {
        for (i in 0 until MAX_RELICS) {
            if (!relActive[i]) {
                val a = randFloat() * (PI.toFloat() * 2f)
                val r = 6f + randFloat() * 12f
                relActive[i] = true
                relX[i] = cos(a) * r
                relZ[i] = sin(a) * r
                relKind[i] = nextEliteRandInt(3)
                relLife[i] = 16f
                spawnBurst(relX[i], 1.2f, relZ[i], 10, 2.2f, 1.5f, 0.4f, 5.5f)
                return
            }
        }
    }

    private fun updateRelics(dt: Float) {
        for (i in 0 until MAX_RELICS) {
            if (!relActive[i]) continue
            relLife[i] -= dt
            if (relLife[i] <= 0f) {
                relActive[i] = false
                continue
            }
            if (hypot(px - relX[i], pz - relZ[i]) < 2.2f) {
                val kind = relKind[i]
                relActive[i] = false
                audio.playUpgrade()
                when (kind) {
                    0 -> {
                        frenzyTimer = 6.5f
                        speedPulse = 1f
                        triggerRipple(relX[i], relZ[i], 2.1f, 1.15f, 0.22f, 1.2f)
                        showSubtitle("RELIKWIA FURII: +45% TEMPA OGNIA", 2.0f)
                    }
                    1 -> {
                        shield = min(maxShield, shield + 1f)
                        ultCharge = min(1f, ultCharge + 0.25f)
                        triggerRipple(relX[i], relZ[i], 2.2f, 0.22f, 0.28f, 1.2f)
                        showSubtitle("RELIKWIA KRWI: +1 TARCZA · +25% ULT", 2.0f)
                    }
                    else -> {
                        bellCharge = 1f
                        altFireCharge = 1f
                        dashCooldown = 0f
                        triggerRipple(relX[i], relZ[i], 0.28f, 1.85f, 2.2f, 1.2f)
                        showSubtitle("RELIKWIA BURZY: GOTOWE ZDOLNOŚCI", 2.0f)
                    }
                }
            }
        }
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
            val relAngle = atan2(rightDot, fwdDot)
            val kindObj = EnemyKind.entries.getOrElse(eKind[i]) { EnemyKind.SQUID }
            val isPriority = eElite[i] != 0 || kindObj.isBoss || kindObj.isMiniBoss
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
        val mbIdx = activeMiniBossSlot
        val mbValid = mbIdx in 0 until MAX_ENEMIES && eActive[mbIdx] && eDissolve[mbIdx] <= 0f
        val mbKind = if (mbValid) EnemyKind.entries.getOrElse(eKind[mbIdx]) { EnemyKind.HERALD } else null
        val cutDur = if (mode == GameMode.CUTSCENE_BOSS) BOSS_CUTSCENE_DURATION else INTRO_CUTSCENE_DURATION
        val activeWep = settings.effectiveWeapon()

        val shrinePromptText = if (shrineActive && hypot(px - shrineX, pz - shrineZ) < 7.2f) {
            when (shrineKind) {
                0 -> "ZBLIŻ SIĘ DO RELIKWIARZA ARTEFAKTU"
                1 -> "KRWAWY OŁTARZ: −1 TARCZA ZA +25% OBR."
                else -> "SANKTUARIUM: WEJDŹ ABY ODNOWIĆ SIŁY"
            }
        } else ""

        val pc = settings.selectedClass
        val effDmgMult = effectiveDamageMult()
        val overdriveMult = 1f + (runWeaponLevel - 1) * 0.08f
        val ultRoF = if (ultActiveTimer > 0f) 1.48f else 1f
        val frenzyRoF = if (frenzyTimer > 0f) 1.45f else 1f
        val pylonRoF = if (pylonBoostActive) 1.28f else 1f
        val emberRoF = 1f + bloodEmber * 0.22f
        val tempoRoF = 1f + (tempoMultiplier - 1f) * 0.25f
        val leechRoF = 1f + bestiaryTier(EnemyKind.LEECH) * 0.04f
        val shotsPerSec = (fireRateMult * ultRoF * frenzyRoF * pylonRoF * emberRoF * tempoRoF * leechRoF) / activeWep.fireRate
        val effCritChance = critChance.coerceIn(0f, 1f)
        val effCritMult = (if (pc == PlayerClass.LANCER) 2.0f else 1.38f) + bestiaryTier(EnemyKind.ORACLE) * 0.05f + critBonusMult
        val effPellets = activeWep.pelletCount + (if (twinBolts) 1 else 0) + (if (ultActiveTimer > 0f) 1 else 0)
        val avgCritFactor = 1f + effCritChance * (effCritMult - 1f)
        val estDps = activeWep.damage * effDmgMult * overdriveMult * (1f + bloodEmber * 0.25f) *
            (if (ultActiveTimer > 0f) 1.38f else 1f) * effPellets * shotsPerSec * avgCritFactor
        val penitentHaste = if (pc == PlayerClass.PENITENT && shield <= 1f) 1.15f else 1f
        val effMoveSpeed = pc.moveSpeed * moveMult * penitentHaste *
            (1f + (tempoMultiplier - 1f) * 0.25f) *
            (if (ultActiveTimer > 0f) 1.25f else 1f) *
            (if (frenzyTimer > 0f) 1.20f else 1f)
        val effAltCd = max(1.6f, activeWep.altFireCooldown * altFireCdMult)
        val effMagnetRange = 6.5f + gemMagnetBonus + bloodEmber * 2.8f + (if (pylonBoostActive) 3.5f else 0f)

        val hints = ArrayList<String>(4)
        for (syn in SynergyDef.entries) {
            if (activeSynergies.contains(syn.title)) continue
            val hasA = activeEvolutions.contains(syn.partA) || activePacts.contains(syn.partA)
            val hasB = activeEvolutions.contains(syn.partB) || activePacts.contains(syn.partB)
            if (hasA && !hasB) {
                hints.add("${syn.title}: masz ${syn.partA} + brakuje ${syn.partB}")
            } else if (hasB && !hasA) {
                hints.add("${syn.title}: masz ${syn.partB} + brakuje ${syn.partA}")
            }
            if (hints.size >= 4) break
        }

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
            maxJumps = maxJumps,
            shield = shield,
            maxShield = maxShield,
            ultCharge = ultCharge,
            bellCharge = bellCharge,
            dashCharge = (1f - dashCooldown / dashCooldownBase).coerceIn(0f, 1f),
            altFireCharge = altFireCharge,
            altFireName = activeWep.altFireName,
            activeWeaponName = activeWep.title,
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
            bossName = if (bValid) "ARCHON ZAĆMIENIA · FAZA ${eBossPhase[bIdx]}" else "",
            bossHpRatio = if (bValid) (eHp[bIdx] / max(1f, eMaxHp[bIdx])).coerceIn(0f, 1f) else 0f,
            bossPhase = if (bValid) eBossPhase[bIdx] else 1,
            miniBossActive = mbValid && !bValid,
            miniBossName = mbKind?.title?.uppercase() ?: "",
            miniBossHpRatio = if (mbValid) (eHp[mbIdx] / max(1f, eMaxHp[mbIdx])).coerceIn(0f, 1f) else 0f,
            subtitleText = subtitleText,
            subtitleAlpha = (subtitleTimer / 0.5f).coerceIn(0f, 1f),
            narratorLine = narratorBanner,
            narratorAlpha = (narratorBannerTimer / 0.6f).coerceIn(0f, 1f),
            runMutatorBadge = currentMutator.shortBadge,
            shrinePrompt = shrinePromptText,
            contractText = if (contractDone) "KONTRAKT UKOŃCZONY ✓" else contractLabel(),
            contractProgress = if (contractTarget > 0) (contractProgress.toFloat() / contractTarget.toFloat()).coerceIn(0f, 1f) else 0f,
            runWeaponLevel = runWeaponLevel,
            difficultyLabel = settings.difficulty.title,
            rerollsRemaining = rerollsRemaining,
            cutsceneProgress = (cutsceneTimer / cutDur).coerceIn(0f, 1f),
            cutsceneAct = cutsceneAct,
            cutsceneTitle = cutsceneTitle,
            cutsceneSubtitle = cutsceneSubtitle,
            choices = activeChoices,
            result = lastResult,
            activeEvolutions = activeEvolutions.toList(),
            activePacts = activePacts.toList(),
            activeSynergies = activeSynergies.toList(),
            activeArtifacts = activeArtifacts.map { it.title },
            codexKind = codexKind,
            fpsEstimate = fpsEstimate,
            hdrActive = hdrActive,
            autoFireEnabled = settings.autoFire,
            frenzyActive = frenzyTimer > 0f,
            className = pc.displayName,
            classPassiveTitle = pc.passiveTitle,
            classPassiveDesc = pc.passiveDesc,
            altFireDesc = activeWep.altFireDesc,
            altFireDescription = activeWep.altFireDesc,
            worldEventLabel = worldEventLabel,
            worldEventProgress = worldEventProgress,
            activeWeaponColorHex = activeWep.colorHex,
            dmgMultEffective = effDmgMult * overdriveMult,
            shotsPerSecEffective = shotsPerSec,
            moveSpeedEffective = effMoveSpeed,
            critChanceEffective = effCritChance,
            critMultEffective = effCritMult,
            pierceTotal = pierceCount,
            altCooldownSec = effAltCd,
            bellCooldownEffectiveSec = bellCooldownSec,
            magnetRangeEffective = effMagnetRange,
            estimatedDps = estDps,
            nearSynergyHints = hints,
            damageNumbers = damageNumbers,
            enemyMarkers = enemyMarkers,
            radarBlips = computeRadarBlips()
        )
    }

    private fun stereoPan(worldX: Float, worldZ: Float): Float {
        val dx = worldX - px
        val dz = worldZ - pz
        val len = hypot(dx, dz).coerceAtLeast(0.01f)
        val rX = cos(yaw); val rZ = -sin(yaw)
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
