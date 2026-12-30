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

enum class DifficultyTier(
    val title: String,
    val subtitle: String,
    val enemySpeedMult: Float,
    val enemyHpMult: Float,
    val attackRateMult: Float,
    val bonusShield: Float,
    val shardMult: Float,
    val colorHex: Long
) {
    ACOLYTE(
        "Łagodny",
        "+1 tarcza startowa, wolniejsi wrogowie, wyższe dropy leczenia",
        0.78f, 0.82f, 0.78f, 1f, 0.90f, 0xFF39D2C0
    ),
    WANDERER(
        "Normalny",
        "+1 tarcza startowa, zbalansowane tempo fal i sprawiedliwy start",
        0.92f, 0.95f, 0.92f, 1f, 1.0f, 0xFFE89B3C
    ),
    ABYSSAL(
        "Otchłań",
        "Klasyczne bezlitosne tempo, +22% HP wrogów i +35% Odłamków Popiołu",
        1.14f, 1.22f, 1.16f, 0f, 1.35f, 0xFFE83340
    )
}

enum class WeaponDef(
    val id: Int,
    val title: String,
    val subtitle: String,
    val fireRate: Float,
    val damage: Float,
    val projectileSpeed: Float,
    val pelletCount: Int,
    val spread: Float,
    val altFireName: String,
    val altFireDesc: String,
    val altFireCooldown: Float,
    val colorHex: Long
) {
    RELIC_RIFLE(
        0, "Karabin Relikwii", "Precyzyjny ogień żaru",
        0.132f, 25f, 46f, 1, 0.011f,
        "Salwa Żaru", "Potrójna przeszywająca wiązka ognia i odłamków", 4.4f, 0xFFE89B3C
    ),
    VOID_LANCE(
        1, "Lanca Próżni", "Przebijające pociski dużego kalibru",
        0.23f, 46f, 60f, 1, 0.003f,
        "Promień Pustki", "Skupiony strzał przebijający cały szereg wrogów (2.2× kryt)", 5.0f, 0xFF2DCAD9
    ),
    SAWED_REAPER(
        2, "Żniwiarz Popiołu", "Dwulufowa strzelba rozpryskowa",
        0.39f, 17f, 40f, 5, 0.072f,
        "Grzmot Kartacza", "Potężny wystrzał 10 odłamków odrzucający hordę", 4.8f, 0xFFE83340
    ),
    BELL_CANTOR(
        3, "Kanon Dzwonu", "Rezonator fal dźwiękowych",
        0.185f, 30f, 43f, 2, 0.024f,
        "Fala Rezonansu", "Ogłusza i spowalnia wrogów wokół gracza", 5.8f, 0xFF9D4EDD
    ),
    SUNBURST_CARBINE(
        4, "Karabinek Zaćmienia", "Szybkie złote serie gwiezdne",
        0.092f, 18f, 50f, 1, 0.016f,
        "Gwiezdne Groty", "5 samonaprowadzających pocisków piętnujących cele", 4.6f, 0xFFFFC86B
    ),
    BLOOD_MORTAR(
        5, "Krwawy Moździerz", "Ciężkie runiczne pociski pokuty",
        0.27f, 56f, 48f, 1, 0.007f,
        "Kula Pokuty", "Eksplodująca kula krwi raniąca obszarowo", 5.4f, 0xFFD92638
    ),
    BASTION_STAFF(
        6, "Laska Bastionu", "Podwójne runy bazaltowe",
        0.165f, 27f, 44f, 2, 0.020f,
        "Egida Progu", "Czyści wrogie pociski z przodu, odpycha i regeneruje tarczę", 6.2f, 0xFF39D2C0
    );

    companion object {
        fun byId(id: Int): WeaponDef = entries.firstOrNull { it.id == id } ?: RELIC_RIFLE
    }
}

enum class PlayerClass(
    val displayName: String,
    val ultName: String,
    val tagline: String,
    val passiveTitle: String,
    val passiveDesc: String,
    val defaultWeapon: WeaponDef,
    val moveSpeed: Float,
    val maxShield: Float,
    val colorHex: Long
) {
    WANDERER(
        "Wędrowiec", "Rozłam Żaru", "Zrównoważony ogień i szybki zryw",
        "Płomień Szlaku", "Zryw ładuje się szybciej, Żar Serii rośnie +25%",
        WeaponDef.RELIC_RIFLE, 8.8f, 2f, 0xFFE89B3C
    ),
    LANCER(
        "Kustosz Lancy", "Przebicie Pustki", "Szybka lanca przebijająca wrogów",
        "Ostrze Próżni", "Startuje z 2 przebiciami; 2× kryt w naznaczone cele",
        WeaponDef.VOID_LANCE, 8.4f, 2f, 0xFF2DCAD9
    ),
    REAPER(
        "Żniwiarz Popiołu", "Wir Sierpa", "Rozproszona salwa na krótki dystans",
        "Żniwo Bliskości", "Co 12 zabójstw z bliska regeneruje +1 tarczę",
        WeaponDef.SAWED_REAPER, 9.2f, 2f, 0xFFE83340
    ),
    CANTOR(
        "Kantor Dzwonu", "Rezonans Katedry", "Fale dźwiękowe spowalniają hordę",
        "Liturgia Echa", "Dzwon ładuje się +30% szybciej i leczy +1 tarczę",
        WeaponDef.BELL_CANTOR, 8.5f, 3f, 0xFF9D4EDD
    ),
    ORACLE_HUNTER(
        "Łowca Gwiazd", "Piętno Zaćmienia", "Szybkie serie wzmacniające klejnoty",
        "Rozbłysk Piętna", "Naznaczeni wrogowie wybuchają odłamkami po śmierci",
        WeaponDef.SUNBURST_CARBINE, 8.9f, 2f, 0xFFFFC86B
    ),
    PENITENT(
        "Pokutnik", "Krwawy Wyrok", "Potężne obrażenia, ryzykowna tarcza",
        "Krawędź Zagłady", "+45% obrażeń i +15% tempa przy 1 tarczy",
        WeaponDef.BLOOD_MORTAR, 9.5f, 1f, 0xFFD92638
    ),
    WARDEN(
        "Strażnik Progu", "Bastion Bazaltu", "Wyższa tarcza i kontrola krawędzi",
        "Mur Otchłani", "Potężna tarcza i szersza fala uderzeniowa Dzwonu",
        WeaponDef.BASTION_STAFF, 8.1f, 4f, 0xFF39D2C0
    );

    val weaponModelId: Int get() = defaultWeapon.id
    val fireRate: Float get() = defaultWeapon.fireRate
    val damage: Float get() = defaultWeapon.damage
    val projectileSpeed: Float get() = defaultWeapon.projectileSpeed
    val pelletCount: Int get() = defaultWeapon.pelletCount
    val spread: Float get() = defaultWeapon.spread
}

enum class EnemyKind(
    val id: Int,
    val title: String,
    val subtitle: String,
    val baseHp: Float,
    val radius: Float,
    val speed: Float,
    val isMiniBoss: Boolean,
    val isBoss: Boolean,
    val threatDesc: String,
    val counterDesc: String
) {
    SQUID(
        0, "Squid", "Zwiastun Pustki",
        55f, 0.92f, 4.3f, false, false,
        "Lewitująca głowonoga sylwetka z mackami. Wystrzeliwuje zsynchronizowane szkarłatne pociski po krótkim rozbłysku.",
        "Przerywaj ładowanie trafieniami lub odbij pociski Dzwonem jako kontrę."
    ),
    SPIDER(
        1, "Spider", "Tkacz Bazaltu",
        85f, 1.08f, 6.4f, false, false,
        "Agresywny łowca pędzący po mokrym bazalcie. Przyczaja się i wykonuje błyskawiczną szarżę.",
        "Wykonaj Idealny Zryw tuż przed szarżą, aby spowolnić czas i zyskać +25% ULT."
    ),
    ORACLE(
        2, "Oracle", "Oko Otchłani",
        145f, 1.25f, 2.7f, false, false,
        "Lewitujący obelisk z okiem. Rzuca wirujący pierścień ognia i kontroluje przestrzeń.",
        "Zniszcz Lancą lub ULT. Jego rdzeń pęka żarem wraz ze spadkiem zdrowia."
    ),
    CULTIST(
        3, "Kultysta", "Kapłan Progu",
        98f, 0.96f, 3.8f, false, false,
        "Zakapturzony heretyk niosący kadzidło pustki. Posyła potrójną salwę ametystowych sigili.",
        "Szybko wyeliminuj zanim ustawi kąt ognia lub odbij jego salwę Dzwonem."
    ),
    WRAITH(
        4, "Cień Otchłani", "Skrytobójca Pustki",
        74f, 0.88f, 5.6f, false, false,
        "Widmowa zjawa z podwójnymi kosami. Przenika przestrzeń i pojawia się z boku gracza przed cięciem.",
        "Śledź kompas-radar wokół celownika i wykonaj Zryw w bok, gdy pojawi się znak „!”."
    ),
    JUGGERNAUT(
        5, "Kolos Bazaltu", "Opancerzony Tytan",
        245f, 1.48f, 2.35f, false, false,
        "Masywny strażnik z obsydianu i żaru. Uderza w ziemię, wywołując falę uderzeniową na bazalcie.",
        "Trzymaj dystans i celuj w żarzący rdzeń głowy (trafienia krytyczne) lub ogłusz Dzwonem."
    ),
    LEECH(
        6, "Pijawka Krwi", "Krwiożerczy Rój",
        42f, 0.72f, 7.2f, false, false,
        "Błyskawiczny pasożyt sunący tuż nad płytami. Atakuje całymi stadami i wysysa tarczę z bliska.",
        "Rozbij rój Żniwiarzem lub Alt-Ogniem zanim otoczy cię na krawędzi."
    ),
    SERAPH(
        7, "Upadły Serafin", "Skrzydlaty Sędzia",
        125f, 1.12f, 3.5f, false, false,
        "Złocisty anioł o pękniętej aureoli. Unosi się wysoko i wystrzeliwuje zbieżne bliźniacze promienie.",
        "Celuj w świetlistą koronę i zrywaj w bok w momencie rozbłysku skrzydeł."
    ),
    SENTINEL(
        8, "Wieża Żaru", "Strażnik Obelisku",
        180f, 1.18f, 1.45f, false, false,
        "Ciężka pływająca wieżyczka z brązu i obsydianu. Miota rotacyjne krzyżowe salwy ognia.",
        "Idealny cel dla Lancy Próżni i Alt-Ognia – nie ma dużego tempa ucieczki."
    ),
    HERALD(
        9, "Herold Popiołu", "Mini-Boss · Zwiastun Żaru",
        480f, 1.65f, 4.1f, true, false,
        "Skrzydlaty czempion o ognistej koronie. Doskakuje nad gracza i zasypuje arenę meteorytowym pierścieniem.",
        "Skocz nad falą uderzeniową lub wykonaj Miażdżący Zryw; pokonanie daje Artefakt."
    ),
    MATRIARCH(
        10, "Matka Pająków", "Mini-Boss · Pani Gniazda",
        560f, 1.78f, 3.6f, true, false,
        "Masywna pajęcza królowa o szkarłatnym odwłoku. Przywołuje Pijawki i pluje wachlarzem jadowitych kul.",
        "Priorytetowo niszcz ją Alt-Ogniem i Dzwonem zanim zapełni arenę rojem."
    ),
    INQUISITOR(
        11, "Arcyinkwizytor", "Mini-Boss · Sędzia Katedry",
        520f, 1.56f, 3.9f, true, false,
        "Wysoki kardynał pustki z rogatym pastorałem. Teleportuje się po arenie i posyła ametystową gwiazdę.",
        "Odbij jego gwiazdę Dzwonem – każde parowanie zadaje mu ogromne obrażenia krytyczne."
    ),
    ARCHON(
        12, "Archon", "Archon Zaćmienia",
        980f, 2.25f, 2.6f, false, true,
        "Tytaniczna istota z płonącym okiem i wirującymi pierścieniami. W II fazie przywołuje burzę pocisków i sługi.",
        "Korzystaj z Pylonów, Idealnego Zrywu i parowania Dzwonem. Pokonanie daje +1 maks. tarczę i Artefakt."
    ),
    SAPPER(
        13, "Saper Szczelin", "Inżynier Min Pustki",
        155f, 0.98f, 2.9f, false, false,
        "Stawia runiczne ładunki i wyrasta z nich tymczasowe kolce, zamykając bezpieczne przejścia.",
        "Nie ścigaj go po arenie. Rozbrajaj presję, niszcząc go przed rozstawieniem kolejnych pułapek."
    ),
    MORTAR(
        14, "Moździerz Pustki", "Artylerzysta Otchłani",
        185f, 1.16f, 1.8f, false, false,
        "Trzyma dystans i oznacza fragment areny przed bombardowaniem z góry.",
        "Czerwony krąg to strefa śmierci. Zmień pozycję podczas odliczania i ukarz go po salwie."
    ),
    RIFTWEAVER(
        15, "Tkacz Szczelin", "Kapłan Rozdarcia",
        220f, 1.14f, 2.65f, false, false,
        "Krąży wokół celu, wypluwa spiralne pociski i przyzywa sługi przez otwarte szczeliny.",
        "Priorytetowy cel. Długie ignorowanie Tkacza zmienia arenę w gęstą sieć pocisków."
    ),
    HARPOONER(
        16, "Łańcuchowy Oprawca", "Łowca na Uwięzi",
        195f, 1.24f, 3.15f, false, false,
        "Wystrzeliwuje kotwicę, która po trafieniu ściąga gracza w stronę niebezpiecznej strefy.",
        "Zryw w bok zerwie łańcuch. Nie pozwól mu ustawić cię przy krawędzi."
    ),
    GATEKEEPER(
        17, "Strażnik Bram Zaćmienia", "Strażnik Poziomu",
        1580f, 2.48f, 2.1f, false, true,
        "Monumentalny strażnik zamyka przejścia kolumnami energii, rozrzuca kliny pocisków i przyzywa elitarną eskortę.",
        "Przeskakuj przez kolce, opuszczaj oznaczone strefy i atakuj po zakończeniu wachlarza pocisków."
    );

    val categoryLabel: String
        get() = when {
            isBoss -> "BOSS"
            isMiniBoss -> "MINI-BOSS"
            else -> "ZWYKŁY"
        }

    val bestiaryThresholds: IntArray
        get() = when {
            isBoss -> intArrayOf(1, 3, 7)
            isMiniBoss -> intArrayOf(2, 5, 12)
            this == CULTIST || this == JUGGERNAUT || this == SENTINEL || this == SERAPH -> intArrayOf(10, 30, 70)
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
            WRAITH -> "${prefix}+${eff * 5}% szybkości ruchu i krótszy Zryw"
            JUGGERNAUT -> "${prefix}+${eff * 6}% obr. przeciw elitom i opancerzonym"
            LEECH -> "${prefix}+${eff * 4}% szybkostrzelności przeciw rojom"
            SERAPH -> "${prefix}−${eff * 7}% odnowienia Alt-Ognia"
            SENTINEL -> "${prefix}+${eff * 1.5f} j. zasięgu magnesu klejnotów"
            HERALD -> "${prefix}+${eff * 8}% obrażeń przeciw Mini-Bossom"
            MATRIARCH -> "${prefix}+${eff * 6}% obrażeń od strefy Dzwonu i Zrywu"
            INQUISITOR -> "${prefix}+${eff * 8}% obrażeń odbitych parowaniem"
            ARCHON -> "${prefix}+${eff * 7}% obr. w bossów, +${eff * 12} Odłamków za Archona"
            SAPPER -> "${prefix}+${eff * 6}% obrażeń przeciw pułapkom i przyzwanym obiektom"
            MORTAR -> "${prefix}+${eff * 6}% odporności na ostrzał obszarowy"
            RIFTWEAVER -> "${prefix}+${eff * 5}% obrażeń przeciw przyzwanym sługom"
            HARPOONER -> "${prefix}+${eff * 0.25f} s dłuższego okna na zerwanie łańcucha"
            GATEKEEPER -> "${prefix}+${eff * 8}% obrażeń w Strażników, +${eff * 18} Odłamków za Strażnika"
        }
    }
}

enum class Artifact(
    val title: String,
    val desc: String,
    val accentHex: Long
) {
    BASALT_HEART("Serce Bazaltu", "+1 maks. tarcza i wybuch kolców przy ciosie", 0xFF2DCAD9),
    CROWN_OF_ASH("Korona Żaru", "Płonąca aura pali pobliskich wrogów co sekundę", 0xFFE89B3C),
    VOID_PENDULUM("Wahadło Pustki", "−18% czasu odnowienia Alt-Ognia, Dzwonu i Zrywu", 0xFFC77DFF),
    VAMPIRE_FANG("Kieł Wampira", "Co 15 zabójstw regeneruje +1 tarczę", 0xFFE83340),
    STORM_EYE("Oko Burzy", "Trafienia krytyczne wywołują łańcuchową błyskawicę", 0xFF39D2C0),
    BLOOD_CHALICE("Krwawy Kielich", "+38% obrażeń gdy posiadasz ≤ 1 tarczę", 0xFFD92638),
    SHADOW_FEATHER("Pióro Cienia", "+1 dodatkowy skok w powietrzu (potrójny skok)", 0xFF9D4EDD),
    GLASS_LANCE("Szklana Lanca", "+32% obrażeń i +1 przebicie", 0xFFFFCF75),
    ECLIPSE_CLOCK("Zegar Zaćmienia", "Idealny Zryw dłużej spowalnia czas i rani wrogów", 0xFFE89B3C),
    MARTYR_SEAL("Pieczęć Męczennika", "Pęknięcie tarczy wywołuje falę ogłuszającą wrogów", 0xFFE83340),
    ALCHEMIST_ORB("Sfera Alchemika", "+40% XP z klejnotów i +5 j. magnesu", 0xFF2DCAD9),
    EXECUTIONER_MARK("Piętno Kata", "+25% obrażeń przeciw elitom, mini-bossom i bossom", 0xFFFFB703)
}

enum class ArenaMutator(
    val title: String,
    val shortBadge: String,
    val desc: String
) {
    NONE("Cisza przed Burzą", "", "Standardowe prawa Otchłani"),
    BLOOD_FRENZY("Krwawy Przypływ", "KRWAWA FALA", "+25% tempa wrogów i +25% twoich obrażeń"),
    LOW_GRAVITY("Niska Grawitacja", "NISKA GRAW.", "Wyższe skoki i dłuższy czas w powietrzu"),
    STORM_SURGE("Burza Wyładowań", "BURZA ISKIER", "Krytyki częściej przeskakują między wrogami"),
    ELITE_SWARM("Rój Elit", "RÓJ ELIT", "Więcej elit oraz obfitsze dropy klejnotów"),
    ECLIPSE_HASTE("Pośpiech Zaćmienia", "POŚPIECH", "−25% czasu odnowienia Alt-Ognia i Zrywu")
}

enum class UpgradeRarity(val label: String, val accentHex: Long) {
    COMMON("ZWYKŁY", 0xFFD9CDBA),
    RARE("RZADKI", 0xFF2DCAD9),
    EPIC("EPICKI", 0xFFC77DFF),
    CURSED("PRZEKLĘTY", 0xFFE83340)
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
    SYNERGY,
    ARTIFACT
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
    ECLIPSE_WILL("Wola Zaćmienia", "+12% startowego ULT", 40, 35, 5, 0xFF39D2C0),
    CRIT_MASTERY("Oko Kata", "+6% szansy i mocy trafień krytycznych", 45, 40, 5, 0xFFFFB703),
    ALCHEMIST_ALT("Alchemia Strzału", "−8% odnowienia i +10% obr. Alt-Ognia", 50, 45, 5, 0xFF2DCAD9),
    GREED_SHARDS("Relikwia Popiołu", "+12% Odłamków Popiołu (poz. 3: +1 Przelosowanie)", 65, 55, 5, 0xFFC77DFF)
}

data class UpgradeOption(
    val id: String,
    val kind: ChoiceKind,
    val branch: String,
    val title: String,
    val description: String,
    val accentHex: Long,
    val rarity: UpgradeRarity = UpgradeRarity.COMMON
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
    val baseFovDeg: Float = 104f,
    val autoFire: Boolean = true,
    val gyroEnabled: Boolean = false,
    val gyroSensitivity: Float = 1.0f,
    val cathedralVoices: Boolean = true,
    val narratorEnabled: Boolean = true,
    val sfxVolume: Float = 0.85f,
    val droneVolume: Float = 0.55f,
    val selectedClass: PlayerClass = PlayerClass.WANDERER,
    val selectedWeaponId: Int = -1,
    val difficulty: DifficultyTier = DifficultyTier.WANDERER
) {
    fun effectiveWeapon(): WeaponDef =
        if (selectedWeaponId in 0 until WeaponDef.entries.size) {
            WeaponDef.byId(selectedWeaponId)
        } else {
            selectedClass.defaultWeapon
        }
}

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
    val isMiniBoss: Boolean = false,
    val isBoss: Boolean,
    val showHpBar: Boolean = false,
    val affixOrdinal: Int = 0,
    val affixLabel: String,
    val affixColorHex: Long,
    val telegraphing: Boolean,
    val telegraphProgress: Float = 0f,
    val bossPhase: Int = 1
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
    val newBestiaryTiers: List<String> = emptyList(),
    val artifactsCollected: List<String> = emptyList(),
    val weaponUsed: String = "",
    val difficultyTitle: String = "",
    val contractsCompleted: Int = 0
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
    val maxJumps: Int = 2,
    val shield: Float = 2f,
    val maxShield: Float = 2f,
    val ultCharge: Float = 0f,
    val bellCharge: Float = 1f,
    val dashCharge: Float = 1f,
    val altFireCharge: Float = 1f,
    val altFireName: String = "ALT",
    val activeWeaponName: String = "",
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
    val miniBossActive: Boolean = false,
    val miniBossName: String = "",
    val miniBossHpRatio: Float = 0f,
    val subtitleText: String = "",
    val subtitleAlpha: Float = 0f,
    val narratorLine: String = "",
    val narratorAlpha: Float = 0f,
    val runMutatorBadge: String = "",
    val shrinePrompt: String = "",
    val contractText: String = "",
    val contractProgress: Float = 0f,
    val runWeaponLevel: Int = 1,
    val difficultyLabel: String = "",
    val rerollsRemaining: Int = 2,
    val cutsceneProgress: Float = 0f,
    val cutsceneAct: Int = 0,
    val cutsceneTitle: String = "",
    val cutsceneSubtitle: String = "",
    val choices: List<UpgradeOption> = emptyList(),
    val result: RunResult? = null,
    val activeEvolutions: List<String> = emptyList(),
    val activePacts: List<String> = emptyList(),
    val activeSynergies: List<String> = emptyList(),
    val activeArtifacts: List<String> = emptyList(),
    val codexKind: EnemyKind = EnemyKind.SQUID,
    val fpsEstimate: Int = 60,
    val hdrActive: Boolean = false,
    val autoFireEnabled: Boolean = true,
    val frenzyActive: Boolean = false,
    val altFireDescription: String = "",
    val worldEventLabel: String = "",
    val worldEventProgress: Float = 0f,
    val damageNumbers: List<DamageNumberHud> = emptyList(),
    val enemyMarkers: List<EnemyMarkerHud> = emptyList(),
    val radarBlips: List<RadarBlipHud> = emptyList()
)
