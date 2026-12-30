package com.example.ember.game

import com.example.ember.audio.AudioEngine3D
import com.example.ember.model.ArenaType
import com.example.ember.model.ChoiceKind
import com.example.ember.model.EliteAffix
import com.example.ember.model.EnemyKind
import com.example.ember.model.GameMode
import com.example.ember.model.GameSettings
import com.example.ember.model.HudSnapshot
import com.example.ember.model.PlayerClass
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
        const val MAX_ENEMIES = 48
        const val MAX_PROJ = 160
        const val MAX_GEMS = 120
        const val MAX_PARTICLES = 960
        const val MAX_RIPPLES = 4
        const val MAX_DECALS = 16
        const val FIXED_DT = 1f / 60f
        const val FLY_IN_DURATION = 0.95f
        private const val GRAVITY = 24f
    }

    val input = GameInput()

    @Volatile var settings = GameSettings()
    @Volatile var mode = GameMode.MENU
    @Volatile var codexKind = EnemyKind.SQUID
    @Volatile var bestTimeSec = 0f

    // Player state
    var px = 0f
    var py = 0f
    var pz = 9f
    var vx = 0f
    var vy = 0f
    var vz = 0f
    var yaw = 0f   // radians, 0 looks toward -Z
    var pitch = 0f // radians
    var grounded = true
    var coyoteTimer = 0f
    var jumpBufferTimer = 0f
    var dashBufferTimer = 0f
    var dashTimer = 0f
    var dashCooldown = 0f
    var dashDirX = 0f
    var dashDirZ = 0f

    var shield = 2f
    var maxShield = 2f
    var invulnTimer = 0f
    var ultCharge = 0f
    var ultActiveTimer = 0f
    var bellCharge = 1f
    var fireTimer = 0f
    var hitstopTimer = 0f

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
    var lastFlashR = 0.91f
    var lastFlashG = 0.61f
    var lastFlashB = 0.24f
    var lastFlashStrength = 0f
    var speedPulse = 0f
    var shockwaveDistort = 0f
    var chromaticAberration = 0f

    // Menu & fly-in camera
    var flyInTimer = 0f
    var menuOrbitTime = 0f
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
    var xpToNext = 8f
    var level = 1
    var streak = 0
    var streakTimer = 0f
    var maxStreak = 0
    var kills = 0
    var elitesKilled = 0
    var eliteSeed = 0L
    var spawnTimer = 0f
    var bellCooldownSec = 13f
    var atmosphereArc = 0f // 0 = cold basalt, 0.5 = copper ember, 1 = blood eclipse

    // Active modifiers from Evolutions & Pacts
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
    val activeEvolutions = mutableListOf<String>()
    val activePacts = mutableListOf<String>()

    // Feedback & subtitles
    var hitMarker = 0f
    var damageFlash = 0f
    var threatArcAngle = 0f
    var threatArcStrength = 0f
    private var subtitleText = ""
    private var subtitleTimer = 0f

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
    val eDissolve = FloatArray(MAX_ENEMIES) // 0 alive, >0..1 dissolving
    val eAttackTimer = FloatArray(MAX_ENEMIES)
    val eTelegraph = FloatArray(MAX_ENEMIES) // 0..1 glow before attack
    val eStunTimer = FloatArray(MAX_ENEMIES)
    val eSlowTimer = FloatArray(MAX_ENEMIES)
    val eMarkTimer = FloatArray(MAX_ENEMIES)
    val ePulsePhase = FloatArray(MAX_ENEMIES)
    var activeEnemyCount = 0

    // Projectiles pool (player + enemy)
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

    // XP Gems pool
    val gActive = BooleanArray(MAX_GEMS)
    val gX = FloatArray(MAX_GEMS)
    val gY = FloatArray(MAX_GEMS)
    val gZ = FloatArray(MAX_GEMS)
    val gVy = FloatArray(MAX_GEMS)
    val gLife = FloatArray(MAX_GEMS)
    val gValue = IntArray(MAX_GEMS)
    val gPhase = FloatArray(MAX_GEMS)

    // Particles pool (ash, sparks, dissolve embers, shockwave flecks)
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

    // Floor reactive ripples (Bell / ULT)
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

    init {
        seedAmbientAsh()
    }

    fun startRun(instant: Boolean = false) {
        val pc = settings.selectedClass
        resetPools()
        px = 0f; py = 0f; pz = 11f
        vx = 0f; vy = 0f; vz = 0f
        yaw = 0f; pitch = -0.02f
        grounded = true
        coyoteTimer = 0f
        jumpBufferTimer = 0f
        dashBufferTimer = 0f
        dashTimer = 0f
        dashCooldown = 0f

        maxShield = pc.maxShield
        shield = maxShield
        invulnTimer = 0f
        ultCharge = 0.25f
        ultActiveTimer = 0f
        bellCharge = 1f
        fireTimer = 0f
        hitstopTimer = 0f

        fovDeg = 76f
        strafeTilt = 0f
        landingDip = 0f
        weaponRecoil = 0f
        shakeMag = 0f
        bloodEmber = 0f
        lastFlashStrength = 0f
        speedPulse = 0f
        shockwaveDistort = 0f
        chromaticAberration = 0f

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
        eliteSeed = (System.nanoTime() xor 0x5A5A3C3CL) and 0x7FFFFFFFL
        eliteRngState = (eliteSeed.toULong() shl 17) xor 0x9E3779B97F4A7C15UL
        spawnTimer = 0.45f
        bellCooldownSec = 13f
        atmosphereArc = 0f

        dmgMult = 1f
        fireRateMult = 1f
        moveMult = 1f
        gemMagnetBonus = 0f
        pierceCount = if (pc == PlayerClass.LANCER) 2 else 0
        slowOnHit = pc == PlayerClass.CANTOR
        markOnHit = pc == PlayerClass.ORACLE_HUNTER
        bloodPact = false
        whisperPact = false
        shadowPact = false
        activeEvolutions.clear()
        activePacts.clear()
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

        seedAmbientAsh()
        spawnWaveOpening()

        if (instant) {
            mode = GameMode.PLAYING
            flyInTimer = FLY_IN_DURATION
            syncPlayerCamera()
        } else {
            mode = GameMode.FLY_IN
            flyInTimer = 0f
            showSubtitle("PRÓG OTCHŁANI OTWIERA SIĘ", 2.2f)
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
            "evo_ember" -> { fireRateMult *= 1.24f; bloodEmber = max(bloodEmber, 0.5f); activeEvolutions.add("Żar Serii") }
            "evo_bell" -> { bellCooldownSec = max(6f, bellCooldownSec - 2.8f); bellCharge = 1f; activeEvolutions.add("Echo Dzwonu") }
            "pact_blood" -> { bloodPact = true; dmgMult *= 1.48f; maxShield = max(1f, maxShield - 1f); shield = min(shield, maxShield); activePacts.add("Pakt Krwi") }
            "pact_whisper" -> { whisperPact = true; moveMult *= 1.22f; ultCharge = min(1f, ultCharge + 0.45f); activePacts.add("Pakt Szeptu") }
            "pact_shadow" -> { shadowPact = true; fireRateMult *= 1.32f; gemMagnetBonus += 7f; activePacts.add("Pakt Cienia") }
        }
        activeChoices = emptyList()
        mode = GameMode.PLAYING
        triggerRipple(px, pz, 0.62f, 0.31f, 0.87f, 1.0f)
        audio.setPaused(false)
        showSubtitle(option.title.uppercase(), 1.8f)
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0f, 0.05f)
        menuOrbitTime += dt

        // Update codex turntable even when idle
        if (mode == GameMode.CODEX) {
            codexYaw += input.codexDragYaw * 0.0085f + dt * 0.42f
            codexPitch = (codexPitch + input.codexDragPitch * 0.005f).coerceIn(-0.45f, 0.65f)
            input.codexDragYaw = 0f
            input.codexDragPitch = 0f
            updateParticlesOnly(dt * 0.7f)
            return
        }

        if (mode == GameMode.MENU || mode == GameMode.OPTIONS) {
            val parX = input.menuParallaxX * 1.8f
            val parY = input.menuParallaxY * 0.9f
            camX = sin(menuOrbitTime * 0.22f) * 15f + parX
            camZ = cos(menuOrbitTime * 0.22f) * 15f
            camY = 6.2f + sin(menuOrbitTime * 0.35f) * 0.9f + parY
            camYaw = atan2(-camX, -camZ)
            camPitch = -0.24f
            updateRipplesAndDecals(dt)
            updateParticlesOnly(dt)
            audio.setPaused(false)
            audio.updateMix(
                settings.sfxVolume, settings.droneVolume, settings.cathedralVoices,
                settings.arena, 0.1f, 0f, false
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
                settings.arena, atmosphereArc, 0f, true
            )
            return
        }

        if (mode == GameMode.FLY_IN) {
            flyInTimer += dt
            val interrupt = input.firing || abs(input.moveX) > 0.1f || abs(input.moveY) > 0.1f
            val u = (flyInTimer / FLY_IN_DURATION).coerceIn(0f, 1f)
            val ease = 1f - (1f - u) * (1f - u) * (1f - u)
            val startX = sin(menuOrbitTime * 0.22f) * 15f
            val startZ = cos(menuOrbitTime * 0.22f) * 15f
            val startY = 6.2f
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

        // Fixed timestep combat simulation
        accumulator += dt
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
        val newWave = 1 + (runTime / 18f).toInt()
        if (newWave > wave) {
            wave = newWave
            showSubtitle("FALA $wave", 1.9f)
            audio.playCathedralVoice()
            spawnWaveOpening()
        }
        atmosphereArc = (runTime / 150f).coerceIn(0f, 1f)

        // Look input + optional soft aim assist
        val sens = 0.0042f * settings.sensitivity
        yaw -= input.pendingYawDelta * sens
        pitch = (pitch - input.pendingPitchDelta * sens).coerceIn(-1.15f, 1.15f)
        input.pendingYawDelta = 0f
        input.pendingPitchDelta = 0f

        if (settings.aimAssist && input.firing) {
            applySoftAimAssist(dt)
        }

        // Buffers & movement
        if (input.jumpPressed) { jumpBufferTimer = 0.14f; input.jumpPressed = false }
        if (input.dashPressed) { dashBufferTimer = 0.14f; input.dashPressed = false }
        if (input.ultPressed) { tryTriggerUlt(); input.ultPressed = false }
        if (input.bellPressed) { tryRingBell(); input.bellPressed = false }

        if (jumpBufferTimer > 0f) jumpBufferTimer -= dt
        if (dashBufferTimer > 0f) dashBufferTimer -= dt
        if (dashCooldown > 0f) dashCooldown = max(0f, dashCooldown - dt)
        if (invulnTimer > 0f) invulnTimer = max(0f, invulnTimer - dt)
        if (ultActiveTimer > 0f) ultActiveTimer = max(0f, ultActiveTimer - dt)

        bellCharge = min(1f, bellCharge + dt / bellCooldownSec)
        ultCharge = min(1f, ultCharge + dt * if (whisperPact) 0.032f else 0.02f)

        val fwdX = -sin(yaw)
        val fwdZ = -cos(yaw)
        val rightX = cos(yaw)
        val rightZ = -sin(yaw)

        val wishX = rightX * input.moveX + fwdX * input.moveY
        val wishZ = rightZ * input.moveX + fwdZ * input.moveY
        val wishLen = hypot(wishX, wishZ)
        val normWishX = if (wishLen > 0.001f) wishX / max(1f, wishLen) else 0f
        val normWishZ = if (wishLen > 0.001f) wishZ / max(1f, wishLen) else 0f

        val speed = settings.selectedClass.moveSpeed * moveMult * if (ultActiveTimer > 0f) 1.25f else 1f
        if (dashBufferTimer > 0f && dashCooldown <= 0f) {
            dashBufferTimer = 0f
            dashTimer = 0.18f
            dashCooldown = 1.15f
            invulnTimer = max(invulnTimer, 0.2f)
            if (wishLen > 0.05f) {
                dashDirX = wishX / wishLen
                dashDirZ = wishZ / wishLen
            } else {
                dashDirX = fwdX
                dashDirZ = fwdZ
            }
            speedPulse = 1f
            audio.playDash()
        }

        if (dashTimer > 0f) {
            dashTimer -= dt
            vx = dashDirX * 22f
            vz = dashDirZ * 22f
        } else {
            val accel = if (grounded) 14f else 6.5f
            vx += (normWishX * speed - vx) * min(1f, accel * dt)
            vz += (normWishZ * speed - vz) * min(1f, accel * dt)
        }

        if (grounded) coyoteTimer = 0.12f else coyoteTimer = max(0f, coyoteTimer - dt)
        if (jumpBufferTimer > 0f && coyoteTimer > 0f) {
            vy = 9.2f
            grounded = false
            coyoteTimer = 0f
            jumpBufferTimer = 0f
        }

        val wasGrounded = grounded
        vy -= GRAVITY * dt
        px += vx * dt
        py += vy * dt
        pz += vz * dt
        if (py <= 0f) {
            if (!wasGrounded && vy < -4f) {
                landingDip = min(0.28f, abs(vy) * 0.02f)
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
            damageFlash = max(damageFlash, 0.2f)
        }

        // Dynamic camera & weapon polish
        val shakeScale = if (settings.reducedShake) 0.25f else 1.0f
        val targetFov = 76f + (if (dashTimer > 0f) 9f else 0f) + (if (ultActiveTimer > 0f) 6f else 0f)
        fovDeg += (targetFov - fovDeg) * min(1f, dt * 10f)
        val targetTilt = -input.moveX * 0.045f * shakeScale
        strafeTilt += (targetTilt - strafeTilt) * min(1f, dt * 10f)
        landingDip *= (1f - min(1f, dt * 10f))
        weaponRecoil *= (1f - min(1f, dt * 14f))
        weaponSwayX += ((-input.moveX * 0.045f) - weaponSwayX) * min(1f, dt * 8f)
        weaponSwayY += ((if (grounded) sin(walkBobPhase) * 0.015f else 0.02f) - weaponSwayY) * min(1f, dt * 8f)
        walkBobPhase += dt * hypot(vx, vz) * (if (grounded) 1.4f else 0.2f)
        shakeMag = max(0f, shakeMag - dt * 2.8f)
        lastFlashStrength = max(0f, lastFlashStrength - dt * 5.2f)
        speedPulse = max(0f, speedPulse - dt * 3.0f)
        shockwaveDistort = max(0f, shockwaveDistort - dt * 2.2f)
        chromaticAberration = max(0f, chromaticAberration - dt * 2.8f)
        hitMarker = max(0f, hitMarker - dt * 5.0f)
        damageFlash = max(0f, damageFlash - dt * 2.2f)
        if (subtitleTimer > 0f) subtitleTimer = max(0f, subtitleTimer - dt)

        // Streak & Blood Ember decay
        if (streakTimer > 0f) {
            streakTimer -= dt
            if (streakTimer <= 0f) streak = 0
        }
        val targetEmber = (streak / 20f).coerceIn(0f, 1f)
        bloodEmber += (targetEmber - bloodEmber) * min(1f, dt * 3.5f)

        // Weapon fire
        fireTimer = max(0f, fireTimer - dt)
        if (input.firing && fireTimer <= 0f) {
            fireWeapon()
        }

        // Spawning enemies
        spawnTimer -= dt
        val maxActiveForWave = min(MAX_ENEMIES - 6, 6 + wave * 3)
        if (spawnTimer <= 0f && activeEnemyCount < maxActiveForWave) {
            val rate = max(0.55f, 2.2f - wave * 0.14f)
            spawnTimer = rate
            spawnRandomEnemy(forceElite = (randFloat() < (0.09f + wave * 0.02f).coerceAtMost(0.32f)))
        }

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
            false
        )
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
        val ultRoF = if (ultActiveTimer > 0f) 1.45f else 1f
        fireTimer = pc.fireRate / (fireRateMult * ultRoF)
        weaponRecoil = 1f
        lastFlashR = ((pc.colorHex shr 16) and 0xFF) / 255f
        lastFlashG = ((pc.colorHex shr 8) and 0xFF) / 255f
        lastFlashB = (pc.colorHex and 0xFF) / 255f
        lastFlashStrength = 0.85f
        shakeMag = max(shakeMag, 0.16f)

        val fwdX = -sin(yaw) * cos(pitch)
        val fwdY = sin(pitch)
        val fwdZ = -cos(yaw) * cos(pitch)
        val rX = cos(yaw)
        val rZ = -sin(yaw)

        val dmg = pc.damage * dmgMult * (1f + bloodEmber * 0.22f) * (if (ultActiveTimer > 0f) 1.35f else 1f)
        val pellets = if (ultActiveTimer > 0f) pc.pelletCount + 1 else pc.pelletCount
        for (i in 0 until pellets) {
            val spX = (randFloat() - 0.5f) * pc.spread * 2f
            val spY = (randFloat() - 0.5f) * pc.spread * 2f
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
                cr = 1.4f * lastFlashR,
                cg = 1.4f * lastFlashG,
                cb = 1.4f * lastFlashB
            )
        }
        audio.playFire(0.92f + randFloat() * 0.18f)
    }

    private fun tryTriggerUlt() {
        if (ultCharge < 1f) return
        ultCharge = 0f
        ultActiveTimer = 5.5f
        val pc = settings.selectedClass
        lastFlashR = ((pc.colorHex shr 16) and 0xFF) / 255f
        lastFlashG = ((pc.colorHex shr 8) and 0xFF) / 255f
        lastFlashB = (pc.colorHex and 0xFF) / 255f
        lastFlashStrength = 1.6f
        shockwaveDistort = 0.95f
        chromaticAberration = 0.72f
        speedPulse = 0.9f
        shakeMag = max(shakeMag, 0.75f)
        triggerRipple(px, pz, lastFlashR, lastFlashG, lastFlashB, 1.3f)
        spawnDecal(px, pz, 5.2f, 2f)

        // Radial burst damage + pushback
        for (i in 0 until MAX_ENEMIES) {
            if (!eActive[i] || eDissolve[i] > 0f) continue
            val dx = eX[i] - px
            val dz = eZ[i] - pz
            val d = hypot(dx, dz)
            if (d < 16f) {
                damageEnemy(i, 70f * dmgMult, isCrit = true)
                if (d > 0.01f) {
                    eVx[i] += (dx / d) * 14f
                    eVz[i] += (dz / d) * 14f
                }
                eStunTimer[i] = max(eStunTimer[i], 1.1f)
            }
        }
        spawnBurst(px, 1.2f, pz, 34, lastFlashR * 1.6f, lastFlashG * 1.6f, lastFlashB * 1.6f, 11f)
        showSubtitle("ULT: ${pc.ultName.uppercase()}", 2.1f)
        audio.playUlt()
    }

    private fun tryRingBell() {
        if (bellCharge < 1f) return
        bellCharge = 0f
        lastFlashR = 0.62f
        lastFlashG = 0.31f
        lastFlashB = 0.87f
        lastFlashStrength = 1.9f
        shockwaveDistort = 1.0f
        chromaticAberration = 0.85f
        shakeMag = max(shakeMag, 0.9f)
        triggerRipple(0f, 0f, 0.62f, 0.31f, 0.87f, 1.5f)
        spawnDecal(px, pz, 4.0f, 1f)

        // Clear enemy projectiles + stun enemies
        for (i in 0 until MAX_PROJ) {
            if (pActive[i] && !pFriendly[i]) {
                spawnBurst(pX[i], pY[i], pZ[i], 2, 0.7f, 0.4f, 1.2f, 4f)
                pActive[i] = false
            }
        }
        for (i in 0 until MAX_ENEMIES) {
            if (!eActive[i] || eDissolve[i] > 0f) continue
            eStunTimer[i] = max(eStunTimer[i], 2.2f)
            eStatus[i] = eStatus[i] or StatusFlags.STUNNED.bit
            damageEnemy(i, 38f * dmgMult, isCrit = false)
        }
        shield = min(maxShield, shield + 0.5f)
        showSubtitle("DZWON POD KATEDRĄ", 2.1f)
        audio.playBell()
    }

    private fun spawnWaveOpening() {
        val count = min(4, 2 + wave / 2)
        for (i in 0 until count) {
            spawnRandomEnemy(forceElite = (i == 0 && wave >= 2 && wave % 2 == 0))
        }
    }

    private fun spawnRandomEnemy(forceElite: Boolean) {
        var slot = -1
        for (i in 0 until MAX_ENEMIES) {
            if (!eActive[i]) { slot = i; break }
        }
        if (slot == -1) return

        val kindRoll = randFloat()
        val kind = when {
            wave >= 2 && kindRoll > 0.76f -> EnemyKind.ORACLE
            kindRoll > 0.40f -> EnemyKind.SPIDER
            else -> EnemyKind.SQUID
        }
        val eliteAffix = if (forceElite) {
            val eRoll = nextEliteRandInt(3)
            when (eRoll) {
                0 -> EliteAffix.ARMORED
                1 -> EliteAffix.FRENZIED
                else -> EliteAffix.BLOOD
            }
        } else EliteAffix.NONE

        val angle = randFloat() * (PI.toFloat() * 2f)
        val dist = 16.5f + randFloat() * 5.2f
        val sx = cos(angle) * dist
        val sz = sin(angle) * dist

        val hpScale = (1f + (wave - 1) * 0.22f) * when (eliteAffix) {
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
        }
        eZ[slot] = sz
        eVx[slot] = 0f
        eVz[slot] = 0f
        eYaw[slot] = atan2(px - sx, pz - sz)
        eHp[slot] = hp
        eMaxHp[slot] = hp
        eHitFlash[slot] = 0f
        eDissolve[slot] = 0f
        eAttackTimer[slot] = 1.4f + randFloat() * 1.6f
        eTelegraph[slot] = 0f
        eStunTimer[slot] = 0f
        eSlowTimer[slot] = 0f
        eMarkTimer[slot] = 0f
        ePulsePhase[slot] = randFloat() * 6.28f

        spawnBurst(sx, eY[slot], sz, 10, 0.9f, 0.35f, 1.2f, 5f)
        if (eliteAffix != EliteAffix.NONE) {
            showSubtitle("ELITA: ${eliteAffix.label.uppercase()} ${kind.title.uppercase()}", 2.0f)
        }
    }

    private fun updateEnemies(dt: Float) {
        var count = 0
        var strongestThreat = 0f
        var strongestAngle = 0f

        for (i in 0 until MAX_ENEMIES) {
            if (!eActive[i]) continue
            if (eDissolve[i] > 0f) {
                eDissolve[i] += dt * 1.75f
                if (eDissolve[i] >= 1f) {
                    eActive[i] = false
                }
                continue
            }
            count++
            ePulsePhase[i] += dt * 3.1f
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

            val kind = EnemyKind.entries[eKind[i]]
            val elite = EliteAffix.entries[eElite[i]]
            val dx = px - eX[i]
            val dz = pz - eZ[i]
            val dist = hypot(dx, dz).coerceAtLeast(0.01f)
            val dirX = dx / dist
            val dirZ = dz / dist
            eYaw[i] = atan2(dx, dz)

            // Separation steering so silhouettes never fuse
            var sepX = 0f
            var sepZ = 0f
            for (j in 0 until MAX_ENEMIES) {
                if (j == i || !eActive[j] || eDissolve[j] > 0f) continue
                val sdx = eX[i] - eX[j]
                val sdz = eZ[i] - eZ[j]
                val sd = hypot(sdx, sdz)
                val minSep = 2.4f
                if (sd in 0.001f..minSep) {
                    val push = (minSep - sd) / minSep
                    sepX += (sdx / sd) * push * 5.2f
                    sepZ += (sdz / sd) * push * 5.2f
                }
            }

            val slowFactor = if (eSlowTimer[i] > 0f) 0.55f else 1f
            val frenzy = if (elite == EliteAffix.FRENZIED) 1.38f else 1f
            val desiredSpeed = kind.speed * slowFactor * frenzy

            val moveWeight = when (kind) {
                EnemyKind.SQUID -> if (dist < 7f) -0.25f else 1f
                EnemyKind.SPIDER -> 1.15f
                EnemyKind.ORACLE -> if (dist < 11f) -0.35f else 0.7f
            }
            val targetVx = dirX * desiredSpeed * moveWeight + sepX
            val targetVz = dirZ * desiredSpeed * moveWeight + sepZ
            eVx[i] += (targetVx - eVx[i]) * min(1f, dt * 4.5f)
            eVz[i] += (targetVz - eVz[i]) * min(1f, dt * 4.5f)
            eX[i] += eVx[i] * dt
            eZ[i] += eVz[i] * dt

            // Floating hover height
            if (kind != EnemyKind.SPIDER) {
                val baseH = if (kind == EnemyKind.SQUID) 2.2f else 3.1f
                eY[i] = baseH + sin(ePulsePhase[i]) * 0.35f
            }

            // Clamp inside platform
            val r = hypot(eX[i], eZ[i])
            if (r > ARENA_RADIUS - 1.2f) {
                eX[i] *= (ARENA_RADIUS - 1.2f) / r
                eZ[i] *= (ARENA_RADIUS - 1.2f) / r
            }

            // Telegraph & attack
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
                        eAttackTimer[i] = 2.6f + randFloat() * 1.1f
                        fireEnemyProjectile(eX[i], eY[i], eZ[i], 13.5f, 0f, 0.38f)
                        if (elite != EliteAffix.NONE) {
                            fireEnemyProjectile(eX[i], eY[i], eZ[i], 12.8f, 0.16f, 0.36f)
                            fireEnemyProjectile(eX[i], eY[i], eZ[i], 12.8f, -0.16f, 0.36f)
                        }
                    }
                    EnemyKind.SPIDER -> {
                        eAttackTimer[i] = 2.2f + randFloat() * 0.8f
                        eVx[i] += dirX * 15f
                        eVz[i] += dirZ * 15f
                    }
                    EnemyKind.ORACLE -> {
                        eAttackTimer[i] = 3.8f + randFloat() * 1.0f
                        val ringCount = if (elite != EliteAffix.NONE) 8 else 5
                        for (k in 0 until ringCount) {
                            val a = (k.toFloat() / ringCount) * PI.toFloat() * 2f + ePulsePhase[i]
                            spawnProjectile(
                                friendly = false,
                                x = eX[i], y = eY[i] * 0.7f, z = eZ[i],
                                vx = cos(a) * 9.5f, vy = -0.3f, vz = sin(a) * 9.5f,
                                dmg = 1f, pierce = 0, radius = 0.42f, life = 4.0f,
                                cr = 2.1f, cg = 0.22f, cb = 0.28f
                            )
                        }
                    }
                }
            }

            // Diegetic rear threat detection
            val toEnemyYaw = atan2(-(eX[i] - px), -(eZ[i] - pz))
            val relAngle = wrapAngle(toEnemyYaw - yaw)
            if (abs(relAngle) > 1.05f && dist < 13f) {
                val strength = ((13f - dist) / 13f * (0.65f + eTelegraph[i] * 0.6f)).coerceIn(0f, 1f)
                if (strength > strongestThreat) {
                    strongestThreat = strength
                    strongestAngle = relAngle
                }
            }

            // Melee collision with player
            if (dist < kind.radius + 0.65f && abs(py + 1.0f - eY[i]) < 1.85f) {
                hurtPlayer(eX[i], eZ[i])
            }
        }
        activeEnemyCount = count
        threatArcStrength += (strongestThreat - threatArcStrength) * min(1f, dt * 8f)
        threatArcAngle = strongestAngle
    }

    private fun fireEnemyProjectile(sx: Float, sy: Float, sz: Float, speed: Float, yawOffset: Float, radius: Float) {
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
            cr = 2.2f, cg = 0.2f, cb = 0.25f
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
                        damageEnemy(e, pDmg[i], isCrit = eMarkTimer[e] > 0f)
                        if (slowOnHit) {
                            eSlowTimer[e] = 2.2f
                            eStatus[e] = eStatus[e] or StatusFlags.SLOWED.bit
                        }
                        if (markOnHit) {
                            eMarkTimer[e] = 3.5f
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

    private fun damageEnemy(idx: Int, baseAmount: Float, isCrit: Boolean) {
        val mult = if (isCrit) 1.35f else 1f
        eHp[idx] -= baseAmount * mult
        eHitFlash[idx] = 1f
        hitMarker = 1f
        audio.playHit(stereoPan(eX[idx], eZ[idx]))
        spawnBurst(eX[idx], eY[idx], eZ[idx], 5, 1.5f, 0.85f, 0.35f, 5.5f)

        if (eHp[idx] <= 0f && eDissolve[idx] == 0f) {
            eDissolve[idx] = 0.01f
            val isElite = eElite[idx] != 0
            kills++
            if (isElite) {
                elitesKilled++
                hitstopTimer = 0.032f
                shakeMag = max(shakeMag, 0.6f)
                spawnDecal(eX[idx], eZ[idx], 3.2f, 1f)
            }
            ultCharge = min(1f, ultCharge + if (isElite) 0.18f else 0.055f)
            streak++
            streakTimer = 4.2f
            maxStreak = max(maxStreak, streak)
            audio.playEnemyDeath(stereoPan(eX[idx], eZ[idx]), isElite)
            spawnBurst(eX[idx], eY[idx], eZ[idx], if (isElite) 26 else 14, 1.9f, 0.65f, 0.2f, 8.2f)

            val gemCount = if (isElite) 4 else 1 + if (eKind[idx] == 2) 1 else 0
            for (g in 0 until gemCount) {
                spawnGem(
                    eX[idx] + (randFloat() - 0.5f) * 0.8f,
                    max(0.6f, eY[idx]),
                    eZ[idx] + (randFloat() - 0.5f) * 0.8f,
                    if (isElite) 2 else 1
                )
            }
        }
    }

    private fun hurtPlayer(srcX: Float, srcZ: Float) {
        if (invulnTimer > 0f || mode != GameMode.PLAYING) return
        shield -= 1f
        invulnTimer = 0.9f
        damageFlash = 1.0f
        chromaticAberration = 0.65f
        shakeMag = max(shakeMag, 0.85f)
        audio.playHurt(stereoPan(srcX, srcZ))

        if (shield <= 0f) {
            mode = GameMode.DEAD
            val isNewPb = runTime > bestTimeSec
            val res = RunResult(
                timeSec = runTime,
                previousBestSec = bestTimeSec,
                isNewPb = isNewPb,
                kills = kills,
                elitesKilled = elitesKilled,
                maxStreak = maxStreak,
                waveReached = wave,
                eliteSeed = eliteSeed,
                playerClass = settings.selectedClass,
                arena = settings.arena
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
        val magnetRange = 6.2f + gemMagnetBonus + bloodEmber * 2.5f
        for (i in 0 until MAX_GEMS) {
            if (!gActive[i]) continue
            gLife[i] -= dt
            gPhase[i] += dt * 4.5f
            if (gLife[i] <= 0f) { gActive[i] = false; continue }

            val dx = px - gX[i]
            val dz = pz - gZ[i]
            val d = hypot(dx, dz)
            if (d < magnetRange && d > 0.01f) {
                val pull = 12f + (magnetRange - d) * 2.5f
                gX[i] += (dx / d) * pull * dt
                gZ[i] += (dz / d) * pull * dt
                gY[i] += (1.1f - gY[i]) * min(1f, dt * 6f)
            } else {
                gVy[i] -= 12f * dt
                gY[i] += gVy[i] * dt
                if (gY[i] < 0.45f) { gY[i] = 0.45f; gVy[i] = 0f }
            }

            if (d < 1.15f) {
                gActive[i] = false
                gems += gValue[i]
                xp += gValue[i]
                streak++
                streakTimer = 4.2f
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

    private fun presentChoices() {
        val isPact = level % 3 == 0
        val pool = if (isPact) {
            listOf(
                UpgradeOption("pact_blood", ChoiceKind.PACT, "PAKT KRWI", "Krwawy Dar", "+48% obrażeń · −1 tarcza", 0xFFE83340),
                UpgradeOption("pact_whisper", ChoiceKind.PACT, "PAKT SZEPTU", "Szept Otchłani", "+22% prędkość · szybkie ULT", 0xFF9D4EDD),
                UpgradeOption("pact_shadow", ChoiceKind.PACT, "PAKT CIENIA", "Zasłona Cienia", "+32% szybkostrzelność · +7 j. magnes", 0xFF2DCAD9)
            )
        } else {
            listOf(
                UpgradeOption("evo_lance", ChoiceKind.EVOLUTION, "EWOLUCJA", "Lanca", "+2 przebicia · +18% obrażeń", 0xFF2DCAD9),
                UpgradeOption("evo_sickle", ChoiceKind.EVOLUTION, "EWOLUCJA", "Sierp", "Spowalnia wrogów · +12% tempo", 0xFFE83340),
                UpgradeOption("evo_star", ChoiceKind.EVOLUTION, "EWOLUCJA", "Gwiazda", "Piętnuje cele (+35% kryt) · magnes", 0xFFFFC86B),
                UpgradeOption("evo_aegis", ChoiceKind.EVOLUTION, "EWOLUCJA", "Tarcza Fazowa", "+1 maks. tarcza i odnowienie", 0xFF2DCAD9),
                UpgradeOption("evo_ember", ChoiceKind.EVOLUTION, "EWOLUCJA", "Żar Serii", "+24% szybkostrzelność · moc Żaru", 0xFFE89B3C),
                UpgradeOption("evo_bell", ChoiceKind.EVOLUTION, "EWOLUCJA", "Echo Dzwonu", "Krótszy czas odnowienia Dzwonu", 0xFF9D4EDD)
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
        yaw += bestYawDelta * min(1f, dt * 4.2f)
    }

    private fun updateRipplesAndDecals(dt: Float) {
        for (i in 0 until MAX_RIPPLES) {
            if (ripStrength[i] > 0f) {
                ripRadius[i] += dt * 22f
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
                // Recycle ambient ash gently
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
        val a = randFloat() * 6.283f
        val r = randFloat() * 24f
        ptX[i] = cos(a) * r
        ptY[i] = 0.5f + randFloat() * 14f
        ptZ[i] = sin(a) * r
        ptVx[i] = (randFloat() - 0.5f) * 0.9f
        ptVy[i] = 0.45f + randFloat() * 0.7f
        ptVz[i] = (randFloat() - 0.5f) * 0.9f
        ptMaxLife[i] = 4f + randFloat() * 5f
        ptLife[i] = ptMaxLife[i]
        ptSize[i] = 0.08f + randFloat() * 0.14f
        val ember = randFloat() > 0.65f
        if (ember) {
            ptR[i] = 1.6f; ptG[i] = 0.75f; ptB[i] = 0.25f
        } else {
            ptR[i] = 0.5f; ptG[i] = 0.54f; ptB[i] = 0.62f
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
                gVy[i] = 4.2f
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
        gActive.fill(false)
        ripStrength.fill(0f)
        decAlpha.fill(0f)
        activeEnemyCount = 0
        for (i in 96 until MAX_PARTICLES) ptActive[i] = false
    }

    fun shouldPublishSnapshot(): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastSnapshotMs >= 45L) {
            lastSnapshotMs = now
            return true
        }
        return false
    }

    fun buildSnapshot(fpsEstimate: Int, hdrActive: Boolean): HudSnapshot = HudSnapshot(
        mode = mode,
        timeSec = runTime,
        wave = wave,
        gems = gems,
        xpProgress = (xp / xpToNext).coerceIn(0f, 1f),
        level = level,
        streak = streak,
        bloodEmber = bloodEmber,
        shield = shield,
        maxShield = maxShield,
        ultCharge = ultCharge,
        bellCharge = bellCharge,
        dashCharge = (1f - dashCooldown / 1.15f).coerceIn(0f, 1f),
        kills = kills,
        elitesKilled = elitesKilled,
        enemyCount = activeEnemyCount,
        eliteSeed = eliteSeed,
        hitMarker = hitMarker,
        damageFlash = damageFlash,
        threatArcAngleRad = threatArcAngle,
        threatArcStrength = if (settings.threatArc) threatArcStrength else 0f,
        subtitleText = subtitleText,
        subtitleAlpha = (subtitleTimer / 0.5f).coerceIn(0f, 1f),
        choices = activeChoices,
        result = lastResult,
        activeEvolutions = activeEvolutions.toList(),
        activePacts = activePacts.toList(),
        codexKind = codexKind,
        fpsEstimate = fpsEstimate,
        hdrActive = hdrActive
    )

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
