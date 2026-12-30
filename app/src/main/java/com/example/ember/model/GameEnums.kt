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
    val counterDesc: String,
    val loreClassification: String,
    val omenQuote: String,
    val loreText: String
) {
    SQUID(
        0, "Squid", "Zwiastun Pustki",
        55f, 0.92f, 4.3f, false, false,
        "Lewitująca głowonoga sylwetka z mackami. Wystrzeliwuje zsynchronizowane szkarłatne pociski po krótkim rozbłysku.",
        "Przerywaj ładowanie trafieniami lub odbij pociski Dzwonem jako kontrę.",
        "KLASYFIKACJA I · PŁÓD BEZGWIEZDNY",
        "„Gdy dzwon milczy zbyt długo, woda pod posadzką zaczyna śnić o mackach.”",
        "Pierwsze ze stworzeń, które przecisnęły się przez pękniętą kopułę Zaćmienia. Nie posiada kości ani wzroku — orientuje się wyłącznie po biciu serca ofiary i drganiach żaru w powietrzu."
    ),
    SPIDER(
        1, "Spider", "Tkacz Bazaltu",
        85f, 1.08f, 6.4f, false, false,
        "Agresywny łowca pędzący po mokrym bazalcie. Przyczaja się i wykonuje błyskawiczną szarżę.",
        "Wykonaj Idealny Zryw tuż przed szarżą, aby spowolnić czas i zyskać +25% ULT.",
        "KLASYFIKACJA II · CHITYNA PROGU",
        "„Słychać go wcześniej niż widać: sześć odnóży skrobiących zastygłą lawę.”",
        "Obsydianowe pająki wykluwają się w szczelinach pękających płyt areny. Ich pancerz składa się ze stopionego popiołu i nerwów byłych pielgrzymów, dzięki czemu reagują ułamkiem sekundy na każdy ruch."
    ),
    ORACLE(
        2, "Oracle", "Oko Otchłani",
        145f, 1.25f, 2.7f, false, false,
        "Lewitujący obelisk z okiem. Rzuca wirujący pierścień ognia i kontroluje przestrzeń.",
        "Zniszcz Lancą lub ULT. Jego rdzeń pęka żarem wraz ze spadkiem zdrowia.",
        "KLASYFIKACJA III · ŚWIADEK ZAĆMIENIA",
        "„Nie patrz w źrenicę obelisku, bo zapamiętasz imiona swoich poprzednich wcieleń.”",
        "Kamienna kolumna wyrwana z dawnego obserwatorium Katedry, ożywiona przez czarną gwiazdę. Wewnątrz kamiennej skorupy płonie płynne słońce, które wyznacza rytm krwawych pierścieni."
    ),
    CULTIST(
        3, "Kultysta", "Kapłan Progu",
        98f, 0.96f, 3.8f, false, false,
        "Zakapturzony heretyk niosący kadzidło pustki. Posyła potrójną salwę ametystowych sigili.",
        "Szybko wyeliminuj zanim ustawi kąt ognia lub odbij jego salwę Dzwonem.",
        "KLASYFIKACJA IV · CHÓR POPĘKANYCH UST",
        "„Modlitwa bez głosu pali gardło lepiej niż żar; zostaje tylko fioletowy dym.”",
        "Dawni akolici Wielkiego Dzwonu, którzy dobrowolnie wypalili oczy woskiem zaćmienia. Zamiast litanii śpiewają geometryczne klątwy, materializujące w powietrzu ostre ametystowe pieczęcie."
    ),
    WRAITH(
        4, "Cień Otchłani", "Skrytobójca Pustki",
        74f, 0.88f, 5.6f, false, false,
        "Widmowa zjawa z podwójnymi kosami. Przenika przestrzeń i pojawia się z boku gracza przed cięciem.",
        "Śledź kompas-radar wokół celownika i wykonaj Zryw w bok, gdy pojawi się znak „!”.",
        "KLASYFIKACJA V · FAŁDA PRZESTRZENI",
        "„Każdy skok przez pustkę zostawia za tobą cień. Ten cień w końcu po ciebie wraca.”",
        "Echa zrywów, których nie udało się dokończyć. Cień nie biega po podłodze — składa czasoprzestrzeń w wąską szczelinę i wyskakuje dokładnie tam, gdzie gracz odwrócił wzrok."
    ),
    JUGGERNAUT(
        5, "Kolos Bazaltu", "Opancerzony Tytan",
        245f, 1.48f, 2.35f, false, false,
        "Masywny strażnik z obsydianu i żaru. Uderza w ziemię, wywołując falę uderzeniową na bazalcie.",
        "Trzymaj dystans i celuj w żarzący rdzeń głowy (trafienia krytyczne) lub ogłusz Dzwonem.",
        "KLASYFIKACJA VI · ŻYWA KATAPULTA",
        "„Filary katedry nie runęły ze starości. Część z nich po prostu wstała.”",
        "Zlepione magmą bloki katedralnych przypór, spięte brązowymi obręczami pokuty. Każdy jego krok wywołuje sejsmiczny wstrząs, a jedynym czułym punktem pozostaje odsłonięty piec na szczycie korpusu."
    ),
    LEECH(
        6, "Pijawka Krwi", "Krwiożerczy Rój",
        42f, 0.72f, 7.2f, false, false,
        "Błyskawiczny pasożyt sunący tuż nad płytami. Atakuje całymi stadami i wysysa tarczę z bliska.",
        "Rozbij rój Żniwiarzem lub Alt-Ogniem zanim otoczy cię na krawędzi.",
        "KLASYFIKACJA VII · SZEPT ŻYŁ",
        "„Jedna jest tylko ukłuciem. Dwanaście potrafi zgasić tarczę zanim zdążysz nabrać tchu.”",
        "Larwalna forma krwawego zaćmienia, przyciągana przez samą obecność naładowanej tarczy. Pijawki komunikują się dźwiękiem o częstotliwości tętna, synchronizując okrążenie ofiary."
    ),
    SERAPH(
        7, "Upadły Serafin", "Skrzydlaty Sędzia",
        125f, 1.12f, 3.5f, false, false,
        "Złocisty anioł o pękniętej aureoli. Unosi się wysoko i wystrzeliwuje zbieżne bliźniacze promienie.",
        "Celuj w świetlistą koronę i zrywaj w bok w momencie rozbłysku skrzydeł.",
        "KLASYFIKACJA VIII · ZŁAMANA AUREOLA",
        "„Kiedy niebo pękło na pół, jego posłańcy zachowali skrzydła, ale zapomnieli litości.”",
        "Posągowy konstrukt z pozłacanego brązu i spalonych piór. Jego aureola obraca się jak celownik słoneczny, skupiając dwa krzyżujące się promienie nad głową heretyka."
    ),
    SENTINEL(
        8, "Wieża Żaru", "Strażnik Obelisku",
        180f, 1.18f, 1.45f, false, false,
        "Ciężka pływająca wieżyczka z brązu i obsydianu. Miota rotacyjne krzyżowe salwy ognia.",
        "Idealny cel dla Lancy Próżni i Alt-Ognia – nie ma dużego tempa ucieczki.",
        "KLASYFIKACJA IX · LATARNIA OBLĘŻENIA",
        "„Obraca się wolniej niż wiatr, lecz nigdy nie zasypia i nie przerywa ognia.”",
        "Starożytna maszyna strażnicza Katedry, przeprogramowana przez puls Archona. W jej mosiężnym wnętrzu krąży niewygasły żagiew z pierwszego dnia zaćmienia."
    ),
    HERALD(
        9, "Herold Popiołu", "Mini-Boss · Zwiastun Żaru",
        480f, 1.65f, 4.1f, true, false,
        "Skrzydlaty czempion o ognistej koronie. Doskakuje nad gracza i zasypuje arenę meteorytowym pierścieniem.",
        "Skocz nad falą uderzeniową lub wykonaj Miażdżący Zryw; pokonanie daje Artefakt.",
        "CZEMPION PROGU · KORONA POPIOŁU",
        "„Jego przybycie zwiastuje deszcz iskier i zapach spalonego mosiądzu.”",
        "Najwyższy generał płonących zastępów, wywyższony podczas upadku zewnętrznych murów. Nosi na skroniach rozżarzoną obręcz Dzwonu, która zamienia każdy upadek z wysokości w krąg ognia."
    ),
    MATRIARCH(
        10, "Matka Pająków", "Mini-Boss · Pani Gniazda",
        560f, 1.78f, 3.6f, true, false,
        "Masywna pajęcza królowa o szkarłatnym odwłoku. Przywołuje Pijawki i pluje wachlarzem jadowitych kul.",
        "Priorytetowo niszcz ją Alt-Ogniem i Dzwonem zanim zapełni arenę rojem.",
        "CZEMPION PROGU · MATKA ROJU",
        "„Pod bazaltową płytą kryją się setki kokonów. Wszystkie biją w jednym rytmie.”",
        "Prastary organizm gnieżdżący się w podziemnych katakumbach pod Katedrą. Jej szkarłatny odwłok przechowuje krew setek poległych wędrowców, zasilając kolejne mioty Pijawek."
    ),
    INQUISITOR(
        11, "Arcyinkwizytor", "Mini-Boss · Sędzia Katedry",
        520f, 1.56f, 3.9f, true, false,
        "Wysoki kardynał pustki z rogatym pastorałem. Teleportuje się po arenie i posyła ametystową gwiazdę.",
        "Odbij jego gwiazdę Dzwonem – każde parowanie zadaje mu ogromne obrażenia krytyczne.",
        "CZEMPION PROGU · SĘDZIA WIECZNOŚCI",
        "„Wyrok zapadł zanim otwarto bramy. My jesteśmy jedynie echem pieczęci.”",
        "Ostatni żywy hierarcha starego zakonu, który zawarł przymierze z Zaćmieniem w zamian za nieśmiertelność z popiołu. Jego rogaty pastorał otwiera krótkie tunele między filarami."
    ),
    ARCHON(
        12, "Archon", "Archon Zaćmienia",
        980f, 2.25f, 2.6f, false, true,
        "Tytaniczna istota z płonącym okiem i wirującymi pierścieniami. W II fazie przywołuje burzę pocisków i sługi.",
        "Korzystaj z Pylonów, Idealnego Zrywu i parowania Dzwonem. Pokonanie daje +1 maks. tarczę i Artefakt.",
        "BYT NAJWYŻSZY · WŁADCA PĘKNIĘTEGO NIEBA",
        "„Nie jest bogiem. Jest blizną na niebie, która nauczyła się patrzeć w dół.”",
        "Suweren Zaćmienia uwięziony dokładnie nad Wielkim Dzwonem Katedry. Dwa koncentryczne pierścienie mosiądzu i płonąca źrenica kierują grawitacją całej areny. Gdy jego pancerz pęka w II fazie, sam horyzont zaczyna krwawić."
    ),
    SAPPER(
        13, "Saper Otchłani", "Żywy Ładunek Pustki",
        68f, 0.95f, 6.8f, false, false,
        "Szybki biegacz z pulsującym rdzeniem niestabilnego żaru. Doskakuje i detonuje w pobliżu.",
        "Zestrzel go z dystansu lub wykonaj zryw tuż przed wybuchem, by zniwelować falę uderzeniową.",
        "KLASYFIKACJA X · ZARZEWIE MINY",
        "„Nie szukają przetrwania. Szukają jedynie momentu, by pęknąć razem z tobą.”",
        "Zmutowane konstrukty akolitów niosące w piersiach stopioną rudę Zaćmienia, która reaguje eksplozją na bliskość żaru wędrowca."
    ),
    MORTAR(
        14, "Moździerz Bazaltu", "Artyleria Przymierza",
        210f, 1.35f, 1.8f, false, false,
        "Ciężka stacjonarna wieża miotająca moździerzowe kule ognia po stromym łuku paraboli.",
        "Obserwuj czerwone cienie uderzeń na posadzce i nie stój w miejscu.",
        "KLASYFIKACJA XI · KANONADA PROGU",
        "„Kiedy niebo grzmi podwójnie, drugi strzał już spada na arenę.”",
        "Starożytne machiny oblężnicze zakotwiczone w płytach bazaltu, zasilane krystalicznym popiołem."
    ),
    RIFTWEAVER(
        15, "Tkacz Szczelin", "Manipulator Przestrzeni",
        135f, 1.15f, 3.6f, false, false,
        "Lewitujący pająk szczelinowy otwierający tunele czasoprzestrzenne i posyłający zakrzywione igły.",
        "Przerwij tkanie szczelin salwą z broni lub użyj fali Dzwonu, aby zamknąć jego portale.",
        "KLASYFIKACJA XII · PRZĘDZA CZARNEJ GWIAZDY",
        "„Przestrzeń wokół niego marszczy się jak tafla wody przed uderzeniem pioruna.”",
        "Byt żerujący na pęknięciach kontinuum wywołanych biciem Wielkiego Dzwonu."
    ),
    HARPOONER(
        16, "Harpunnik Cienia", "Łowca Krwawego Haka",
        110f, 1.05f, 5.2f, false, false,
        "Zwinny łowca miotający ściągające harpuny z cienia, ograniczając swobodę zrywu.",
        "Wykonaj Idealny Zryw w bok przy rozbłysku lin, aby uniknąć przyciągnięcia w tłum.",
        "KLASYFIKACJA XIII · KOTWICA PUSTKI",
        "„Żelazny łańcuch nie dzwoni, dopóki hak nie wbije się w pancerz.”",
        "Strażnik katedralnych fos uzbrojony w cierniste kotwice odlane z popiołu poległych pielgrzymów."
    ),
    GATEKEEPER(
        17, "Odźwierny Progu", "Boss Bramy Zaćmienia",
        1250f, 2.45f, 2.4f, false, true,
        "Kolosalny strażnik wrót Zaćmienia. Włada błękitną plazmą pustki i przywołuje pancerne obeliski.",
        "Niszcz pylonowe klatki, wykonuj zrywy przez promienie i paruj Dzwonem jego fale uderzeniowe.",
        "BYT NAJWYŻSZY · KLUCZNIK CZARNEJ GWIAZDY",
        "„Za jego plecami nie ma już powrotu do światła — jest tylko brama, która nigdy się nie zamyka.”",
        "Pierwotny tytan powołany do strzeżenia wrót między wymiarami. W II fazie otwiera bezpośredni wyłom w próżni."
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
            SAPPER -> "${prefix}+${eff * 5}% odporności na wybuchy i rozszczepienia"
            MORTAR -> "${prefix}+${eff * 6}% szybkości pocisków i zasięgu"
            RIFTWEAVER -> "${prefix}+${eff * 6}% szansy na krytyk w fazie zrywu"
            HARPOONER -> "${prefix}+${eff * 5}% obr. od broni na dystans"
            GATEKEEPER -> "${prefix}+${eff * 8}% obr. w bossów, +${eff * 15} Odłamków za Gatekeepera"
        }
    }
}

enum class Artifact(
    val title: String,
    val desc: String,
    val accentHex: Long,
    val archiveCode: String,
    val originSource: String,
    val omenQuote: String,
    val loreText: String,
    val synergyHint: String
) {
    BASALT_HEART(
        "Serce Bazaltu",
        "+1 maks. tarcza i wybuch kolców przy ciosie",
        0xFF2DCAD9,
        "RELIKT I · KATEDRALNY",
        "Relikwiarz Areny · Mini-Bossy · Archon",
        "„Kamień nauczył się bić w chwili, gdy wchłonął pierwsze pęknięcie tarczy.”",
        "Skrystalizowany rdzeń wyrwany z piersi pierwotnego Kolosa. Kiedy tarcza posiadacza ulega naruszeniu, bazaltowe igły wystrzeliwują promieniście, przebijając napastników zanim cofną się w cień.",
        "Najmocniejsze ze Strażnikiem Progu (bazowo 4 tarcze) i ewolucją Odwetu Cierni."
    ),
    CROWN_OF_ASH(
        "Korona Żaru",
        "Płonąca aura pali pobliskich wrogów co sekundę",
        0xFFE89B3C,
        "RELIKT II · OFIARNY",
        "Herold Popiołu · Relikwiarz Areny",
        "„Kto wkłada obręcz żaru, nie potrzebuje pochodni — sam staje się pożogą.”",
        "Pęknięta diadema stopiona z brązu koksowników Otchłani. Unosi się tuż nad hełmem wędrowca, wypalając roje Pijawek i Pająków samym zbliżeniem.",
        "Tworzy niszczący pierścień ognia ze Żniwiarzem Popiołu i agresywnym Zrywem."
    ),
    VOID_PENDULUM(
        "Wahadło Pustki",
        "−18% czasu odnowienia Alt-Ognia, Dzwonu i Zrywu",
        0xFFC77DFF,
        "RELIKT III · CHRONO-OKKULT",
        "Arcyinkwizytor · Relikwiarz Areny",
        "„W katedrze bez słońca czas odmierza tylko drżenie mosiądzu.”",
        "Ciężarek wyrzeźbiony z czarnego szkliwa wahający się wbrew grawitacji. Jego ciche tykanie przyspiesza ładowanie wszystkich zaklęć i skraca czas między zrywami.",
        "Kluczowy relikt dla Kantora Dzwonu i taktyk opartych na ciągłym parowaniu Dzwonem."
    ),
    VAMPIRE_FANG(
        "Kieł Wampira",
        "Co 15 zabójstw regeneruje +1 tarczę",
        0xFFE83340,
        "RELIKT IV · KRWAWY",
        "Kapliczka Krwi · Matka Pająków",
        "„Każda zgaszona iskra wroga przedłuża oddech twojej tarczy o jedną sekundę.”",
        "Złamany kieł pradawnej bestii spod katakumb, wciąż ciepły w dotyku. Wchłania resztki esencji z pokonanych rojem sług, spajając pęknięcia w pancerzu.",
        "Kumuluje się z pasywką Żniwiarza Popiołu i perkiem Krwiożercy podczas fal Pijawek."
    ),
    STORM_EYE(
        "Oko Burzy",
        "Trafienia krytyczne wywołują łańcuchową błyskawicę",
        0xFF39D2C0,
        "RELIKT V · AETHERYCZNY",
        "Relikwiarz Areny · Archon Zaćmienia",
        "„Gdy źrenica pęka na ułamek sekundy, wyładowanie szuka najbliższego serca.”",
        "Szklana soczewka ze szczytu Wyroczni, zamknięta w srebrnej oprawie. Każdy krytyczny cios otwiera wyładowanie łukowe przeskakujące po stłoczonych wrogach.",
        "Dewastujące w połączeniu z Kustoszem Lancy (2× kryt) i Ołtarzem Alchemika."
    ),
    BLOOD_CHALICE(
        "Krwawy Kielich",
        "+38% obrażeń gdy posiadasz ≤ 1 tarczę",
        0xFFD92638,
        "RELIKT VI · POKUTNY",
        "Kapliczka Krwi · Mini-Bossy",
        "„Im cieńsza ściana między życiem a nicością, tym ostrzejsza stal.”",
        "Rytualny kielich z ciemnego brązu, który napełnia się jedynie w obliczu agonii. Kiedy zostaje ostatnia tarcza, broń wibruje karmazynowym ogniem.",
        "Stworzony dla Pokutnika (pasywka przy 1 tarczy daje łącznie ponad +80% obrażeń)."
    ),
    SHADOW_FEATHER(
        "Pióro Cienia",
        "+1 dodatkowy skok w powietrzu (potrójny skok)",
        0xFF9D4EDD,
        "RELIKT VII · ETAPOWY",
        "Relikwiarz Areny · Serafini",
        "„Upadłe anioły nie spadały z nieba — schodziły po niewidzialnych stopniach.”",
        "Zwęglona lotka Upadłego Serafina zachowująca ułamek dawnej lewitacji. Pozwala zmienić kierunek wysoko nad falami uderzeniowymi Archona i Kolosa.",
        "Daje pełne bezpieczeństwo nad falami Herolda i umożliwia ataki z góry Moździerzem."
    ),
    GLASS_LANCE(
        "Szklana Lanca",
        "+32% obrażeń i +1 przebicie",
        0xFFFFCF75,
        "RELIKT VIII · PRYZMATYCZNY",
        "Relikwiarz Areny · Wybory Artefaktów",
        "„Ostrze tak cienkie, że przecina cień zanim dotrze do ciała.”",
        "Kruchliwy odłamek pryzmatu Zaćmienia o krawędzi ostrej jak promień. Zwiększa surową moc każdego strzału i pozwala kulom przechodzić na wylot przez szeregi.",
        "Wzmacnia zarówno pojedyncze strzały Lancy Próżni, jak i grad pocisków Żniwiarza."
    ),
    ECLIPSE_CLOCK(
        "Zegar Zaćmienia",
        "Idealny Zryw dłużej spowalnia czas i rani wrogów",
        0xFFE89B3C,
        "RELIKT IX · TEMPORALNY",
        "Relikwiarz Areny · Pylony Zaćmienia",
        "„Kto uciekł przed ciosem o szerokość włosa, kradnie wrogom całe uderzenie serca.”",
        "Zatrzymany zegar słoneczny ze wskazówkami z kości słoniowej. Rozszerza okno Idealnego Zrywu i uwalnia rozbłysk raniący ścigające cię cienie.",
        "Znakomite z Wędrowcem oraz przy walce z Pająkami i Arcyinkwizytorem."
    ),
    MARTYR_SEAL(
        "Pieczęć Męczennika",
        "Pęknięcie tarczy wywołuje falę ogłuszającą wrogów",
        0xFFE83340,
        "RELIKT X · OBRONNY",
        "Kapliczka Krwi · Strażnicy Katedry",
        "„Upadek na kolana bywa tylko sygnałem do kontrofensywy.”",
        "Żelazny sygnet noszony przez obrońców dolnej nawy. W chwili utraty tarczy uwalnia czystą falę dźwiękową, dając bezcenne półtorej sekundy na odskok.",
        "Ratuje życie w trybie Otchłań i pozwala natychmiast przejść do kontrataku Alt-Ogniem."
    ),
    ALCHEMIST_ORB(
        "Sfera Alchemika",
        "+40% XP z klejnotów i +5 j. magnesu",
        0xFF2DCAD9,
        "RELIKT XI · ALCHEMICZNY",
        "Relikwiarz Areny · Wieże Żaru",
        "„Popiół i kryształ duszy przyciągają się jak żelazo i magnes Dzwonu.”",
        "Wirująca szklana kula z płynnym złotem i rtęcią. Rozciąga pole magnetyczne wokół postaci i destyluje więcej wiedzy z każdego upuszczonego klejnotu.",
        "Pozwala błyskawicznie zdobywać wyższe poziomy Ewolucji i Paktów we wczesnych falach."
    ),
    EXECUTIONER_MARK(
        "Piętno Kata",
        "+25% obrażeń przeciw elitom, mini-bossom i bossom",
        0xFFFFB703,
        "RELIKT XII · SUWERENNY",
        "Archon Zaćmienia · Mini-Bossy",
        "„Znak wypalony w brązie oznacza cele zbyt potężne, by zginąć przypadkiem.”",
        "Starożytna pieczęć katedralnych egzekutorów, reagująca na aurę elit i władców Otchłani. Kieruje pełen impet pocisków prosto w najgroźniejsze byty na arenie.",
        "Obowiązkowe wzmocnienie na fazy Archona Zaćmienia oraz fale Pancernej i Krwawej Elity."
    )
}

enum class LoreChapter(
    val romanNumeral: String,
    val title: String,
    val classification: String,
    val epigraph: String,
    val chronicle: String,
    val fieldNote: String,
    val accentHex: Long,
    val artPlateOrdinal: Int
) {
    ECLIPSE_OVER_CATHEDRAL(
        "I",
        "Zaćmienie Nad Katedrą",
        "KSIĘGA POCZĄTKU · ARCHIWUM KATEDRY",
        "„Nie słońce zgasło tamtego wieczoru — to czarna źrenica otworzyła się nad iglicami i wypiła kolory świata.”",
        "Przed Zaćmieniem Zatopiona Katedra była jedynie latarnią żeglarzy na krawędzi bazaltowego morza. Gdy niebo rozdarł purpurowy horyzont, kamienne łuki stężały w bezczasie, a koksowniki zaczęły płonąć ogniem karmionym popiołem dawnych modlitw. Od tamtej pory każdy, kto przekroczy Próg, słyszy jedynie wiatr niosący echa dawnych chórów.",
        "Zwróć uwagę na arenę Katedra Dzwonu: łuki i sztandary nadają kierunek orientacji podczas szybkich Zrywów.",
        0xFFC77DFF,
        0
    ),
    GREAT_BELL_OF_VOID(
        "II",
        "Wielki Dzwon Próżni",
        "LITURGIA ODRZUTU · KSIĘGA DŹWIĘKU",
        "„Spiż nie słucha modlitw. Spiż pamięta tylko uderzenie, które łamie wrogie pociski w locie.”",
        "Zawieszony piętnaście sążni ponad środkiem areny Dzwon odlano z przetopionych mieczy i dzwonków pokutnych. Jego dźwięk nie rozchodzi się w powietrzu — rozcina czasoprzestrzeń koncentryczną falą, odwracając pęd wystrzelonych przeciw wędrowcowi sigili i zamieniając gniew wrogów w broń przeciw nim samym.",
        "Uderzenie Dzwonem w chwili lotu ametystowej gwiazdy Arcyinkwizytora lub salwy Kultystów odbija je ze zwielokrotnioną mocą krytyczną.",
        0xFFE89B3C,
        1
    ),
    CANON_OF_SEVEN_ASHES(
        "III",
        "Siedmiu Wybrańców Progu",
        "REJESTR ZBROJOWNI · ZAPIS KLAS",
        "„Każdy przyszedł z innym orężem i innym grzechem, lecz wszyscy płacą tym samym popiołem.”",
        "W kronikach przetrwały imiona siedmiu archetypów: od Wędrowca i Kustosza Lancy przez Kantora Dzwonu aż po Pokutnika igrającego ze śmiercią na jednej tarczy. Każdy może chwycić dowolną z siedmiu relikwiowych broni w Zbrojowni, łącząc własną pasywkę i ULT z unikalnym strzałem alternatywnym.",
        "Eksperymentuj z zamianą broni w menu: np. Strażnik Progu z Lancą Próżni lub Pokutnik z Krwawym Moździerzem zmieniają tempo całej wyprawy.",
        0xFF2DCAD9,
        3
    ),
    BLOOD_PYLONS_AND_SHARDS(
        "IV",
        "Pylony i Cykl Popiołu",
        "TRAKTAT OŁTARZOWY · MECHANIKA PYLONU",
        "„Krew wsiąka w bazalt, lecz żar z niej wydobyty karmi odłamki dla następnego wcielenia.”",
        "Na Ołtarzu Zaćmienia cztery starożytne pylony pulsują karmazynowym światłem. Zbliżenie się do nich przyspiesza regenerację superumiejętności, lecz przyciąga elitarną straż. Po śmierci śmiertelna powłoka rozpada się w popiół, a zebrane Odłamki Popiołu pozostają na Ołtarzu ulepszeń na zawsze.",
        "Odwiedzaj zakładkę OŁTARZ w Opcjach po każdym biegu, by na stałe wzmacniać moc, szybkostrzelność i dodatkowe Przelosowania.",
        0xFFE83340,
        2
    ),
    ANATOMY_OF_ARCHON(
        "V",
        "Anatomia Archona",
        "RAPORT NAJWYŻSZY · BYT XII",
        "„Gdy pierwsza skorupa pęka, niebo otwiera się szerzej — i wtedy zaczyna się prawdziwy sąd.”",
        "Archon Zaćmienia nie jest zwykłym władcą hordy: jest żywą pieczęcią utrzymującą wyrwę nad bazaltową platformą. W pierwszej fazie bada intruza precyzyjnymi salwami; poniżej połowy zdrowia przechodzi w stan wściekłości, otaczając platformę wirującymi pierścieniami ognia i wzywając posiłki.",
        "Obserwuj pierścienie telegrafowania ataku nad głowami Mini-Bossów i Archona — rosnący czerwony sigil daje dokładny czas na Zryw.",
        0xFFFFB703,
        2
    ),
    FORGOTTEN_RELIQUARY(
        "VI",
        "Przymierza i Przeobrażenia",
        "KODEKS HERETYCKI · EWOLUCJE I PAKTY",
        "„Zwykła stal rdzewieje w popiele. Dopiero pakt ze strachem daje broni głos.”",
        "Zebrane z pokonanych wrogów klejnoty budzą w broni ukryte ścieżki: od błyskawic łańcuchowych po Pakt Cienia przyspieszający serie. Najsilniejsze Relikty drzemią jednak w kapliczkach areny oraz w ciałach Mini-Bossów — ich zdobycie potrafi całkowicie odwrócić losy beznadziejnej fali.",
        "Kontrakty fal i kapliczki pojawiające się na arenie przyspieszają zdobywanie Odłamków oraz rzadkich Artefaktów.",
        0xFF39D2C0,
        0
    )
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
    PACT,
    SYNERGY,
    ARTIFACT
}

enum class SynergyDef(
    val title: String,
    val partA: String,
    val partB: String,
    val effectSummary: String,
    val accentHex: Long
) {
    BLOOD_LANCE(
        "Krwawa Lanca",
        "Lanca",
        "Pakt Krwi",
        "+28% obr. · +1 przebicie · zabójstwa przebiciem wywołują Krwawy Wybuch AoE",
        0xFFE83340
    ),
    BELL_JUDGMENT(
        "Sąd Dzwonu",
        "Echo Dzwonu",
        "Korona Bazaltu",
        "−1.5 s odnowienia Dzwonu · Dzwon uderza podwójnie i odnawia pełną tarczę",
        0xFFC77DFF
    ),
    EMBER_STORM(
        "Burza Żaru",
        "Żar Serii",
        "Grzmot Serii",
        "+20% szybkostrzelności · iskry łańcuchowe skaczą aż na 4 wrogów",
        0xFFFFB703
    ),
    NIGHT_ECLIPSE(
        "Nocne Zaćmienie",
        "Gwiazda",
        "Pakt Cienia",
        "+8 j. magnesu · +12% szybkości · piętnowani wrogowie dają +2.5% ULT",
        0xFF2DCAD9
    ),
    ALCHEMIST_JUDGMENT(
        "Sąd Alchemika",
        "Rytm Alchemii",
        "Odłamek Relikwii",
        "−22% CD Alt-Ognia · +25% obr. Alt · Alt-Ogień wypuszcza 2 pociski tropiące",
        0xFFFFCF75
    ),
    GOLDEN_VAMPIRE(
        "Złoty Krwiopijca",
        "Krwiopijca",
        "Furia Krawędzi",
        "+18% obr. · odnawia tarczę co 12 zabójstw (+1 tarcza natychmiast)",
        0xFFD92638
    ),
    IMMORTAL_BASTION(
        "Nieśmiertelny Bastion",
        "Tarcza Fazowa",
        "Mistrz Dzwonu",
        "+1 maks. tarcza · parowanie Dzwonem skraca CD Alt-Ognia o 50%",
        0xFF2DCAD9
    ),
    SHARD_STORM(
        "Burza Odłamków",
        "Płomień Katedry",
        "Zguba Kolosów",
        "+22% obr. · aura Płomienia Katedry zadaje kryty elity i bossom",
        0xFFE89B3C
    ),
    PRISM_RICOCHET(
        "Pryzmat Odbicia",
        "Odbicie Pustki",
        "Grot Zaćmienia",
        "+20% mocy krytów · przebijający strzał rozszczepia rykoszetujący pocisk",
        0xFF2DCAD9
    ),
    FROST_CATACLYSM(
        "Lodowy Kataklizm",
        "Mroźna Nova",
        "Sierp",
        "+18% obr. · spowolnieni wrogowie otrzymują +28% dodatkowych obrażeń",
        0xFF39D2C0
    ),
    BLOOD_ECHO(
        "Krwawy Pogłos",
        "Pogłos Relikwii",
        "Rozbłysk Krwi",
        "Alt-Ogień piętnuje trafionych · zabicie piętnowanego wywołuje Krwawą Novę",
        0xFFE83340
    ),
    ORACLE_HEART(
        "Serce Wyroczni",
        "Oko Zagłady",
        "Bliźniacze Strzały",
        "+10% szansy kryta · każde trafienie krytyczne ładuje +5% Alt-Ognia",
        0xFFFFC86B
    ),
    ETERNAL_LOOP(
        "Pętla Wieczności",
        "Pętla Zaćmienia",
        "Kaskada Żaru",
        "+15% szybkostrzelności · zabicie Elity lub Bossa wydłuża ULT o +1.2 s",
        0xFFC77DFF
    ),
    PHANTOM_FLIGHT(
        "Widmowy Lot",
        "Krok Cienia",
        "Taniec Pustki",
        "+12% prędkości ruchu · Zryw uwalnia raniącą falę próżni",
        0xFF39D2C0
    );

    fun matches(evolutions: Collection<String>, pacts: Collection<String>): Boolean {
        val hasA = evolutions.contains(partA) || pacts.contains(partA)
        val hasB = evolutions.contains(partB) || pacts.contains(partB)
        return hasA && hasB
    }

    companion object {
        fun byTitle(title: String): SynergyDef? = entries.firstOrNull { it.title == title }
    }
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

enum class ForgedRune(
    val title: String,
    val subtitle: String,
    val cost: Int,
    val targetWeapon: WeaponDef,
    val synergyName: String,
    val bonusDesc: String,
    val accentHex: Long
) {
    BLOOD_LANCE(
        "Runa Krwawej Lancy", "Katalizator Lancy i Pustki",
        75, WeaponDef.VOID_LANCE, "Lanca Przeznaczenia",
        "+15% startowych obrażeń Lancy i faworyzacja ewolucji Przebicia",
        0xFF2DCAD9
    ),
    BELL_RESONANCE(
        "Runa Rezonansu Dzwonu", "Katalizator Fal Dźwiękowych",
        85, WeaponDef.BELL_CANTOR, "Sąd Dzwonu",
        "+20% obszaru fali Dzwonu i startowe odnowienie −1.5 s",
        0xFFC77DFF
    ),
    EMBER_TYPHOON(
        "Runa Burzy Żaru", "Katalizator Relikwii Płomienia",
        70, WeaponDef.RELIC_RIFLE, "Płomień Szlaku",
        "+1 pocisk na serię i natychmiastowy bonus do Żaru Serii",
        0xFFE89B3C
    ),
    ECLIPSE_NOVA(
        "Runa Zaćmienia Gwiazd", "Katalizator Złotych Promieni",
        80, WeaponDef.SUNBURST_CARBINE, "Nocne Zaćmienie",
        "+2 samonaprowadzające groty przy wystrzale Alt-Ognia",
        0xFFFFC86B
    ),
    MORTAR_PENITENCE(
        "Runa Pokuty Moździerza", "Katalizator Ciężkiego Wybuchu",
        90, WeaponDef.BLOOD_MORTAR, "Krwawy Zmierzch",
        "+35% promienia wybuchu pocisków i spowolnienie trafionych wrogów",
        0xFFE83340
    ),
    BASTION_AEGIS(
        "Runa Egidy Bastionu", "Katalizator Tarczy Bazaltu",
        85, WeaponDef.BASTION_STAFF, "Nieśmiertelny Bastion",
        "Pociski Alt-Egidy odbijają 100% wrogiego ognia i natychmiast ładują tarczę",
        0xFF39D2C0
    )
}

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
    val difficulty: DifficultyTier = DifficultyTier.WANDERER,
    val filmGrainEnabled: Boolean = true,
    val filmGrainIntensity: Float = 0.50f,
    val chromaticAberrationEnabled: Boolean = true,
    val chromaticIntensity: Float = 1.0f,
    val motionBlurEnabled: Boolean = false,
    val motionBlurIntensity: Float = 0.50f,
    val acesExposure: Float = 1.0f,
    val acesContrast: Float = 1.0f,
    val dofEnabled: Boolean = true,
    val dofStrength: Float = 0.50f,
    val hudButtonScale: Float = 1.0f,
    val stickScale: Float = 1.0f,
    val fireButtonOffsetDp: Float = 0f,
    val actionButtonsOffsetDp: Float = 0f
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
    val bestiaryKills: Map<String, Int> = emptyMap(),
    val discoveredArtifacts: Set<String> = emptySet(),
    val forgedRunes: Set<String> = emptySet()
) {
    fun metaRank(u: MetaUpgrade): Int = (metaRanks[u.name] ?: 0).coerceIn(0, u.maxRank)
    fun masteryXp(pc: PlayerClass): Int = classMastery[pc.name] ?: 0
    fun masteryLevel(pc: PlayerClass): Int = (1 + masteryXp(pc) / 120).coerceIn(1, 5)
    fun bestiaryCount(k: EnemyKind): Int = bestiaryKills[k.name] ?: 0
    fun bestiaryTier(k: EnemyKind): Int = k.bestiaryTierFor(bestiaryCount(k))
    fun bestiaryNextTarget(k: EnemyKind): Int = k.bestiaryNextTargetFor(bestiaryCount(k))
    fun isArtifactDiscovered(a: Artifact): Boolean = a.name in discoveredArtifacts || a.title in discoveredArtifacts
    fun isRuneForged(r: ForgedRune): Boolean = r.name in forgedRunes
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
    val className: String = "",
    val classPassiveTitle: String = "",
    val classPassiveDesc: String = "",
    val altFireDesc: String = "",
    val altFireDescription: String = "",
    val worldEventLabel: String = "",
    val worldEventProgress: Float = 0f,
    val isInspecting: Boolean = false,
    val inspectProgress: Float = 0f,
    val activeWeaponColorHex: Long = 0xFFE89B3C,
    val dmgMultEffective: Float = 1f,
    val shotsPerSecEffective: Float = 1f,
    val moveSpeedEffective: Float = 9.8f,
    val critChanceEffective: Float = 0f,
    val critMultEffective: Float = 1.38f,
    val pierceTotal: Int = 0,
    val altCooldownSec: Float = 4f,
    val bellCooldownEffectiveSec: Float = 13f,
    val magnetRangeEffective: Float = 6.5f,
    val estimatedDps: Float = 0f,
    val nearSynergyHints: List<String> = emptyList(),
    val damageNumbers: List<DamageNumberHud> = emptyList(),
    val enemyMarkers: List<EnemyMarkerHud> = emptyList(),
    val radarBlips: List<RadarBlipHud> = emptyList()
)
