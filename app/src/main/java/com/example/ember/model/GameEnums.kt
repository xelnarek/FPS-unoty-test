package com.example.ember.model

enum class GameMode {
    MENU,
    CUTSCENE_INTRO,
    CUTSCENE_BOSS,
    FLY_IN,
    PLAYING,
    PAUSED,
    CHOICE,
    DEAD,
    CODEX,
    OPTIONS
}

enum class ArenaType(
    val label: String,
    val subtitle: String,
    val accentHex: Long
) {
    OPEN_ABYSS(
        "Otwarta Otchłań",
        "Płonące koksowniki i wolna przestrzeń do szybkich zrywów",
        0xFFE89B3C
    ),
    CATHEDRAL(
        "Katedra Dzwonu",
        "Monumentalne łuki, sztandary, światło pustki i wielki pogłos",
        0xFFC77DFF
    ),
    ECLIPSE_ALTAR(
        "Ołtarz Zaćmienia",
        "4 pylony mocy przyspieszające ULT pod krwawym zaćmieniem",
        0xFFE83340
    )
}

enum class QualityPreset(
    val label: String,
    val autoScale: Float,
    val shadowSize: Int,
    val parallaxSteps: Int,
    val bloomPasses: Int,
    val fxaa: Boolean,
    val maxParticles: Int,
    val textureSize: Int,
    val anisoTarget: Float
) {
    LOW("Low", 0.72f, 0, 1, 0, false, 180, 256, 2f),
    MEDIUM("Medium", 0.85f, 512, 2, 2, false, 360, 512, 4f),
    HIGH("High", 1.0f, 1024, 4, 3, true, 640, 512, 8f),
    ULTRA("Ultra", 1.0f, 2048, 6, 4, true, 960, 512, 16f)
}

enum class FpsCap(val label: String, val fps: Int) {
    FPS_30("30", 30),
    FPS_60("60", 60),
    FPS_90("90", 90),
    FPS_120("120", 120),
    MAX("MAX", 0)
}

enum class PlayerClass(
    val displayName: String,
    val ultName: String,
    val tagline: String,
    val passiveTitle: String,
    val passiveDesc: String,
    val weaponModelId: Int, // 0 relic rifle, 1 twin rail lance, 2 sawed reaper, 3 bell cantor
    val fireRate: Float,
    val damage: Float,
    val projectileSpeed: Float,
    val pelletCount: Int,
    val spread: Float,
    val moveSpeed: Float,
    val maxShield: Float,
    val colorHex: Long
) {
    WANDERER(
        "Wędrowiec", "Rozłam Żaru", "Zrównoważony ogień i szybki zryw",
        "Płomień Szlaku", "Zryw ładuje się szybciej, Żar Serii rośnie +25%", 0,
        0.132f, 25f, 46f, 1, 0.011f, 8.8f, 2f, 0xFFE89B3C
    ),
    LANCER(
        "Kustosz Lancy", "Przebicie Pustki", "Szybka lanca przebijająca wrogów",
        "Ostrze Próżni", "Startuje z 2 przebiciami; 2× kryt w naznaczone cele", 1,
        0.23f, 46f, 60f, 1, 0.003f, 8.4f, 2f, 0xFF2DCAD9
    ),
    REAPER(
        "Żniwiarz Popiołu", "Wir Sierpa", "Rozproszona salwa na krótki dystans",
        "Żniwo Bliskości", "Co 12 zabójstw z bliska regeneruje +1 tarczę", 2,
        0.39f, 17f, 40f, 5, 0.072f, 9.2f, 2f, 0xFFE83340
    ),
    CANTOR(
        "Kantor Dzwonu", "Rezonans Katedry", "Fale dźwiękowe spowalniają hordę",
        "Liturgia Echa", "Dzwon ładuje się +30% szybciej i leczy +1 tarczę", 3,
        0.185f, 30f, 43f, 2, 0.024f, 8.5f, 3f, 0xFF9D4EDD
    ),
    ORACLE_HUNTER(
        "Łowca Gwiazd", "Piętno Zaćmienia", "Szybkie serie wzmacniające klejnoty",
        "Rozbłysk Piętna", "Naznaczeni wrogowie wybuchają odłamkami po śmierci", 0,
        0.092f, 18f, 50f, 1, 0.016f, 8.9f, 2f, 0xFFFFC86B
    ),
    PENITENT(
        "Pokutnik", "Krwawy Wyrok", "Potężne obrażenia, ryzykowna tarcza",
        "Krawędź Zagłady", "+45% obrażeń i +15% tempa przy 1 tarczy", 1,
        0.26f, 56f, 49f, 1, 0.007f, 9.5f, 1f, 0xFFD92638
    ),
    WARDEN(
        "Strażnik Progu", "Bastion Bazaltu", "Wyższa tarcza i kontrola krawędzi",
        "Mur Otchłani", "Potężna tarcza i szersza fala uderzeniowa Dzwonu", 3,
        0.165f, 27f, 44f, 2, 0.020f, 8.1f, 4f, 0xFF39D2C0
    )
}

fun PlayerClass.altFireName(): String = when (this) {
    PlayerClass.WANDERER -> "ROZŁUP"
    PlayerClass.LANCER -> "RAIL"
    PlayerClass.REAPER -> "SALWA"
    PlayerClass.CANTOR -> "REZON"
    PlayerClass.ORACLE_HUNTER -> "PIĘTNO"
    PlayerClass.PENITENT -> "WYROK"
    PlayerClass.WARDEN -> "BASTION"
}

fun PlayerClass.altFireDescription(): String = when (this) {
    PlayerClass.WANDERER -> "Ciężki pocisk przebijający kilka celów."
    PlayerClass.LANCER -> "Potrójna salwa przebijających wiązek."
    PlayerClass.REAPER -> "Szeroki, bliski stożek odłamków."
    PlayerClass.CANTOR -> "Fala dźwięku rani i ogłusza pobliskich wrogów."
    PlayerClass.ORACLE_HUNTER -> "Piętno nakłada krytyczne oznaczenie i wyzwala iskry."
    PlayerClass.PENITENT -> "Skoncentrowany pocisk z wysokimi obrażeniami."
    PlayerClass.WARDEN -> "Impuls obronny odpycha napastników i odnawia tarczę."
}

enum class EnemyKind(
    val id: Int,
    val title: String,
    val subtitle: String,
    val baseHp: Float,
    val radius: Float,
    val speed: Float,
    val isBoss: Boolean,
    val threatDesc: String,
    val counterDesc: String
) {
    SQUID(
        0, "Squid", "Zwiastun Pustki",
        55f, 0.92f, 4.3f, false,
        "Lewitująca głowonoga sylwetka z mackami. Wystrzeliwuje zsynchronizowane szkarłatne pociski po krótkim rozbłysku.",
        "Przerywaj ładowanie trafieniami lub odbij pociski Dzwonem jako kontrę."
    ),
    SPIDER(
        1, "Spider", "Tkacz Bazaltu",
        85f, 1.08f, 6.4f, false,
        "Agresywny łowca pędzący po mokrym bazalcie. Przyczaja się i wykonuje błyskawiczną szarżę.",
        "Wykonaj Idealny Zryw tuż przed szarżą, aby spowolnić czas i zyskać +25% ULT."
    ),
    ORACLE(
        2, "Oracle", "Oko Otchłani",
        145f, 1.25f, 2.7f, false,
        "Lewitujący obelisk z okiem. Rzuca wirujący pierścień ognia i kontroluje przestrzeń.",
        "Zniszcz Lancą lub ULT. Jego rdzeń pęka żarem wraz ze spadkiem zdrowia."
    ),
    CULTIST(
        3, "Kultysta", "Kapłan Progu",
        98f, 0.96f, 3.8f, false,
        "Zakapturzony heretyk niosący kadzidło pustki. Posyła potrójną salwę ametystowych sigili.",
        "Szybko wyeliminuj zanim ustawi kąt ognia lub odbij jego salwę Dzwonem."
    ),
    ARCHON(
        4, "Archon", "Archon Zaćmienia",
        980f, 2.25f, 2.6f, true,
        "Tytaniczna istota z płonącym okiem i wirującymi pierścieniami. W II fazie przywołuje burzę pocisków i sługi.",
        "Korzystaj z Pylonów, Idealnego Zrywu i parowania Dzwonem. Pokonanie daje +1 maks. tarczę i fontannę klejnotów."
    ),
    BRUTE(
        5, "Brute", "Rozbijacz Bazaltu",
        230f, 1.42f, 3.45f, false,
        "Ciężki kolos z pancerzem z bazaltu. Sygnalizuje szarżę, a potem rozbija podłoże falą uderzeniową.",
        "Nie uciekaj po prostej. Zmyłka w bok po rozbłysku przerywa jego linię natarcia."
    ),
    WRAITH(
        6, "Wraith", "Widmo Rozdarcia",
        92f, 0.82f, 5.7f, false,
        "Smukły łowca fazowy, który obiega gracza i znika przed krótką, wachlarzową salwą.",
        "Pilnuj radaru. Po teleportacji jest krótko odsłonięty i podatny na serię."
    ),
    MORTAR(
        7, "Mortar", "Moździerz Pustki",
        170f, 1.05f, 2.15f, false,
        "Ciężki artylerzysta trzyma dystans i oznacza fragment areny przed ostrzałem z góry.",
        "Nie stój w czerwonym kręgu. Przerwij przygotowanie strzału lub zmień pozycję."
    ),
    RIFTWEAVER(
        8, "Riftweaver", "Tkacz Szczelin",
        205f, 1.18f, 3.15f, false,
        "Kapłan szczelin krąży wokół celu, wypluwa spiralne pociski i okresowo przyzywa sługi.",
        "Priorytetowy cel. Długie ignorowanie Tkacza szybko zamienia arenę w pułapkę."
    ),
    GATEKEEPER(
        9, "Gatekeeper", "Strażnik Bram Zaćmienia",
        1480f, 2.58f, 2.25f, true,
        "Strażnik poziomu zamyka przejścia ścianami energii, rozrzuca kliny pocisków i przyzywa elitarną eskortę.",
        "Obserwuj telegraphy, przeskakuj przez szczeliny w ścianach i atakuj po zakończeniu salwy."
    );

    val bestiaryThresholds: IntArray
        get() = when (this) {
            ARCHON -> intArrayOf(1, 3, 7)
            GATEKEEPER -> intArrayOf(1, 2, 5)
            CULTIST -> intArrayOf(10, 30, 70)
            else -> intArrayOf(15, 45, 100)
        }

    fun bestiaryTierFor(kills: Int): Int {
        val t = bestiaryThresholds
        return when {
            kills >= t[2] -> 3
            kills >= t[1] -> 2
            kills >= t[0] -> 1
            else -> 0
        }
    }

    fun bestiaryNextTargetFor(kills: Int): Int {
        val t = bestiaryThresholds
        return when {
            kills < t[0] -> t[0]
            kills < t[1] -> t[1]
            kills < t[2] -> t[2]
            else -> t[2]
        }
    }

    fun bestiaryBonusLabel(tier: Int): String {
        val lv = tier.coerceIn(0, 3)
        val eff = if (lv == 0) 1 else lv
        val prefix = if (lv == 0) "Próg I: " else ""
        return when (this) {
            SQUID -> "${prefix}+${eff * 5}% obr. przeciw latającym"
            SPIDER -> "${prefix}+${String.format(java.util.Locale.US, "%.2f", eff * 0.35f)} j. okna Idealnego Zrywu, +${eff * 4}% ULT"
            ORACLE -> "${prefix}+${eff * 5}% obr. krytycznych"
            CULTIST -> "${prefix}−${String.format(java.util.Locale.US, "%.1f", eff * 0.6f)} s Dzwonu, +${eff * 6}% Odłamków"
            ARCHON -> "${prefix}+${eff * 7}% obr. w bossów, +${eff * 12} Odłamków za Archona"
            BRUTE -> "${prefix}+${eff * 6}% obrażeń przeciw ciężkim wrogom"
            WRAITH -> "${prefix}+${eff * 0.25f} s dłuższego okna po teleportacji"
            MORTAR -> "${prefix}+${eff * 6}% odporności na ostrzał obszarowy"
            RIFTWEAVER -> "${prefix}+${eff * 5}% obrażeń przeciw przyzwanym sługom"
            GATEKEEPER -> "${prefix}+${eff * 8}% obrażeń w Strażników, +${eff * 18} Odłamków za Strażnika"
        }
    }
}

enum class EliteAffix(val label: String, val colorHex: Long) {
    NONE("", 0x00000000),
    ARMORED("Pancerna", 0xFF2DCAD9),
    FRENZIED("Szalona", 0xFFFFB703),
    BLOOD("Krwawa", 0xFFE83340),
    PHASED("Fazowa", 0xFF39D2C0),
    BROOD("Rojowa", 0xFFFFC86B),
    VOIDBOUND("Pustki", 0xFFC77DFF)
}

enum class StatusFlags(val bit: Int) {
    PIERCED(1),
    SLOWED(2),
    MARKED(4),
    STUNNED(8)
}

enum class ChoiceKind {
    EVOLUTION,
    PACT,
    SYNERGY
}

enum class MetaUpgrade(
    val title: String,
    val desc: String,
    val baseCost: Int,
    val costStep: Int,
    val maxRank: Int,
    val accentHex: Long
) {
    EMBER_POWER("Żar Ofiary", "+6% obrażeń za poziom", 40, 35, 5, 0xFFE83340),
    RITUAL_HASTE("Rytm Rytuału", "+5% szybkostrzelności za poziom", 45, 40, 5, 0xFFE89B3C),
    WARD_SHELL("Pancerz Bazaltu", "+1 maks. tarcza (poz. 3 i 5)", 90, 90, 5, 0xFF2DCAD9),
    SOUL_MAGNET("Przyciąganie Popiołu", "+2 j. zasięgu klejnotów", 35, 30, 5, 0xFFFFCF75),
    BELL_ECHO("Głos Dzwonu", "−1.1 s odnowienia Dzwonu", 55, 45, 5, 0xFFC77DFF),
    ECLIPSE_WILL("Wola Zaćmienia", "+12% startowego ULT", 40, 35, 5, 0xFF39D2C0)
}

data class UpgradeOption(
    val id: String,
    val kind: ChoiceKind,
    val branch: String,
    val title: String,
    val description: String,
    val accentHex: Long
)

data class GameSettings(
    val quality: QualityPreset = QualityPreset.HIGH,
    val arena: ArenaType = ArenaType.CATHEDRAL,
    val hdrEnabled: Boolean = true,
    val autoResolution: Boolean = true,
    val fpsCap: FpsCap = FpsCap.FPS_60,
    val grayscaleDebug: Boolean = false,
    val reducedShake: Boolean = false,
    val aimAssist: Boolean = true,
    val threatArc: Boolean = true,
    val sensitivity: Float = 1.0f,
    val gyroEnabled: Boolean = false,
    val gyroSensitivity: Float = 1.0f,
    val cathedralVoices: Boolean = true,
    val sfxVolume: Float = 0.85f,
    val droneVolume: Float = 0.55f,
    val selectedClass: PlayerClass = PlayerClass.WANDERER
)

data class UserProfile(
    val bestTimeSec: Float = 0f,
    val bestKills: Int = 0,
    val bestStreak: Int = 0,
    val totalRuns: Int = 0,
    val lastSeed: Long = 0L,
    val hardwareNote: String = "Nie wykryto",
    val settings: GameSettings = GameSettings(),
    val bestPerClass: Map<String, Float> = emptyMap(),
    val ashShards: Int = 0,
    val bossesSlain: Int = 0,
    val metaRanks: Map<String, Int> = emptyMap(),
    val introSeen: Boolean = false,
    val classMastery: Map<String, Int> = emptyMap(),
    val bestiaryKills: Map<String, Int> = emptyMap()
) {
    fun metaRank(u: MetaUpgrade): Int = (metaRanks[u.name] ?: 0).coerceIn(0, u.maxRank)
    fun masteryXp(pc: PlayerClass): Int = classMastery[pc.name] ?: 0
    fun masteryLevel(pc: PlayerClass): Int = (1 + masteryXp(pc) / 120).coerceIn(1, 5)
    fun bestiaryCount(k: EnemyKind): Int = bestiaryKills[k.name] ?: 0
    fun bestiaryTier(k: EnemyKind): Int = k.bestiaryTierFor(bestiaryCount(k))
    fun bestiaryNextTarget(k: EnemyKind): Int = k.bestiaryNextTargetFor(bestiaryCount(k))
}

data class DamageNumberHud(
    val xNorm: Float,
    val yNorm: Float,
    val amount: Int,
    val isCrit: Boolean,
    val alpha: Float
)

data class EnemyMarkerHud(
    val xNorm: Float,
    val yNorm: Float,
    val hpRatio: Float,
    val isElite: Boolean,
    val isBoss: Boolean,
    val affixLabel: String,
    val affixColorHex: Long,
    val telegraphing: Boolean
)

data class RadarBlipHud(
    val angleRad: Float,
    val distNorm: Float,
    val isPriority: Boolean
)

data class RunResult(
    val timeSec: Float,
    val previousBestSec: Float,
    val isNewPb: Boolean,
    val kills: Int,
    val elitesKilled: Int,
    val bossesKilled: Int = 0,
    val maxStreak: Int,
    val waveReached: Int,
    val eliteSeed: Long,
    val playerClass: PlayerClass,
    val arena: ArenaType,
    val ashShardsEarned: Int = 0,
    val perfectDashes: Int = 0,
    val parries: Int = 0,
    val maxTempo: Float = 1f,
    val killsByKind: Map<String, Int> = emptyMap(),
    val newBestiaryTiers: List<String> = emptyList()
)

data class HudSnapshot(
    val mode: GameMode = GameMode.MENU,
    val timeSec: Float = 0f,
    val wave: Int = 1,
    val gems: Int = 0,
    val xpProgress: Float = 0f,
    val level: Int = 1,
    val streak: Int = 0,
    val bloodEmber: Float = 0f,
    val tempoMultiplier: Float = 1f,
    val adrenalineActive: Boolean = false,
    val pylonBoostActive: Boolean = false,
    val jumpsRemaining: Int = 2,
    val shield: Float = 2f,
    val maxShield: Float = 2f,
    val ultCharge: Float = 0f,
    val bellCharge: Float = 1f,
    val dashCharge: Float = 1f,
    val kills: Int = 0,
    val elitesKilled: Int = 0,
    val bossesKilled: Int = 0,
    val enemyCount: Int = 0,
    val eliteSeed: Long = 0L,
    val hitMarker: Float = 0f,
    val damageFlash: Float = 0f,
    val perfectDashFlash: Float = 0f,
    val parryFlash: Float = 0f,
    val threatArcAngleRad: Float = 0f,
    val threatArcStrength: Float = 0f,
    val bossActive: Boolean = false,
    val bossName: String = "",
    val bossHpRatio: Float = 0f,
    val bossPhase: Int = 1,
    val subtitleText: String = "",
    val subtitleAlpha: Float = 0f,
    val cutsceneProgress: Float = 0f,
    val cutsceneAct: Int = 0,
    val cutsceneTitle: String = "",
    val cutsceneSubtitle: String = "",
    val choices: List<UpgradeOption> = emptyList(),
    val result: RunResult? = null,
    val activeEvolutions: List<String> = emptyList(),
    val activePacts: List<String> = emptyList(),
    val activeSynergies: List<String> = emptyList(),
    val codexKind: EnemyKind = EnemyKind.SQUID,
    val fpsEstimate: Int = 60,
    val hdrActive: Boolean = false,
    val damageNumbers: List<DamageNumberHud> = emptyList(),
    val enemyMarkers: List<EnemyMarkerHud> = emptyList(),
    val radarBlips: List<RadarBlipHud> = emptyList(),
    val altFireCharge: Float = 1f,
    val altFireLabel: String = "ALT",
    val altFireDescription: String = "",
    val classAbilityHint: String = "",
    val worldEventLabel: String = "",
    val worldEventProgress: Float = 0f
)
