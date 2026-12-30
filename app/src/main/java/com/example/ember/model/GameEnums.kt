package com.example.ember.model

enum class GameMode {
    MENU,
    FLY_IN,
    PLAYING,
    PAUSED,
    CHOICE,
    DEAD,
    CODEX,
    OPTIONS
}

enum class ArenaType(val label: String) {
    OPEN_ABYSS("Otwarta Otchłań"),
    CATHEDRAL("Katedra")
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
    ULTRA("Ultra", 1.0f, 2048, 6, 4, true, 960, 1024, 16f)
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
        0.135f, 24f, 44f, 1, 0.012f, 8.6f, 2f, 0xFFE89B3C
    ),
    LANCER(
        "Kustosz Lancy", "Przebicie Pustki", "Szybka lanca przebijająca wrogów",
        0.24f, 44f, 56f, 1, 0.004f, 8.2f, 2f, 0xFF2DCAD9
    ),
    REAPER(
        "Żniwiarz Popiołu", "Wir Sierpa", "Rozproszona salwa na krótki dystans",
        0.42f, 16f, 38f, 5, 0.075f, 9.0f, 2f, 0xFFE83340
    ),
    CANTOR(
        "Kantor Dzwonu", "Rezonans Katedry", "Fale dźwiękowe spowalniające hordę",
        0.19f, 29f, 41f, 2, 0.025f, 8.4f, 3f, 0xFF9D4EDD
    ),
    ORACLE_HUNTER(
        "Łowca Gwiazd", "Piętno Zaćmienia", "Szybkie serie wzmacniające klejnoty",
        0.095f, 17f, 48f, 1, 0.018f, 8.8f, 2f, 0xFFFFC86B
    ),
    PENITENT(
        "Pokutnik", "Krwawy Wyrok", "Potężne obrażenia, ryzykowna tarcza",
        0.28f, 52f, 46f, 1, 0.008f, 9.3f, 1f, 0xFFD92638
    ),
    WARDEN(
        "Strażnik Progu", "Bastion Bazaltu", "Wyższa tarcza i kontrola krawędzi",
        0.17f, 26f, 42f, 2, 0.022f, 7.9f, 4f, 0xFF39D2C0
    )
}

enum class EnemyKind(
    val id: Int,
    val title: String,
    val subtitle: String,
    val baseHp: Float,
    val radius: Float,
    val speed: Float,
    val threatDesc: String,
    val counterDesc: String
) {
    SQUID(
        0, "Squid", "Zwiastun Pustki",
        55f, 0.92f, 4.1f,
        "Lewitująca głowonoga sylwetka z mackami. Wystrzeliwuje zsynchronizowane szkarłatne pociski po krótkim rozbłysku.",
        "Przerywaj ładowanie trafieniami lub odbij pociski Dzwonem. Świetny cel do nabijania serii klejnotów."
    ),
    SPIDER(
        1, "Spider", "Tkacz Bazaltu",
        85f, 1.08f, 6.2f,
        "Agresywny łowca pędzący po mokrym bazalcie. Telegraphuje szarżę przyczajeniem i purpurowo-szkarłatnym pulsem.",
        "Zryw w bok z wykorzystaniem strafe tilt. Spowolnienie Sierpa wybija go z rytmu ataku."
    ),
    ORACLE(
        2, "Oracle", "Oko Otchłani",
        145f, 1.25f, 2.5f,
        "Lewitujący obelisk z okiem. Rzuca pierścień ognia i przywołuje presję w strefie mgły wojny.",
        "Zniszcz w pierwszej kolejności Lancą lub ULT. Jego rdzeń pęka żarem wraz ze spadkiem HP."
    )
}

enum class EliteAffix(val label: String, val colorHex: Long) {
    NONE("", 0x00000000),
    ARMORED("Pancerna", 0xFF2DCAD9),
    FRENZIED("Szalona", 0xFFFFB703),
    BLOOD("Krwawa", 0xFFE83340)
}

enum class StatusFlags(val bit: Int) {
    PIERCED(1),
    SLOWED(2),
    MARKED(4),
    STUNNED(8)
}

enum class ChoiceKind {
    EVOLUTION,
    PACT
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
    val arena: ArenaType = ArenaType.OPEN_ABYSS,
    val hdrEnabled: Boolean = true,
    val autoResolution: Boolean = true,
    val fpsCap: FpsCap = FpsCap.FPS_60,
    val grayscaleDebug: Boolean = false,
    val reducedShake: Boolean = false,
    val aimAssist: Boolean = true,
    val threatArc: Boolean = true,
    val sensitivity: Float = 1.0f,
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
    val bestPerClass: Map<String, Float> = emptyMap()
)

data class RunResult(
    val timeSec: Float,
    val previousBestSec: Float,
    val isNewPb: Boolean,
    val kills: Int,
    val elitesKilled: Int,
    val maxStreak: Int,
    val waveReached: Int,
    val eliteSeed: Long,
    val playerClass: PlayerClass,
    val arena: ArenaType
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
    val shield: Float = 2f,
    val maxShield: Float = 2f,
    val ultCharge: Float = 0f,
    val bellCharge: Float = 1f,
    val dashCharge: Float = 1f,
    val kills: Int = 0,
    val elitesKilled: Int = 0,
    val enemyCount: Int = 0,
    val eliteSeed: Long = 0L,
    val hitMarker: Float = 0f,
    val damageFlash: Float = 0f,
    val threatArcAngleRad: Float = 0f,
    val threatArcStrength: Float = 0f,
    val subtitleText: String = "",
    val subtitleAlpha: Float = 0f,
    val choices: List<UpgradeOption> = emptyList(),
    val result: RunResult? = null,
    val activeEvolutions: List<String> = emptyList(),
    val activePacts: List<String> = emptyList(),
    val codexKind: EnemyKind = EnemyKind.SQUID,
    val fpsEstimate: Int = 60,
    val hdrActive: Boolean = false
)
