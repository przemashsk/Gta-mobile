package com.example.data.model

object MissionCatalog {
    // World grid uses block pitch = 72f, road centers at multiples of 72f: -144, -72, 0, 72, 144
    val missions: List<MissionDefinition> = listOf(
        MissionDefinition(
            id = "m_neon_courier",
            title = "Kurier Neonów",
            district = "Centrum Biznesowe",
            description = "Przewieź zaszyfrowany dysk przez 4 punkty kontrolne w Śródmieściu zanim minie czas.",
            type = MissionType.COURIER_CHECKPOINTS,
            rewardCash = 1800,
            rewardRespect = 120,
            startX = 0f,
            startZ = 18f,
            targetPoints = listOf(
                72f to 0f,
                144f to -72f,
                0f to -144f,
                -72f to 0f
            ),
            timeLimitSec = 75f,
            initialWantedStars = 0
        ),
        MissionDefinition(
            id = "m_hot_package",
            title = "Gorący Towar",
            district = "Dzielnica Portowa",
            description = "Odbierz ładunek z doków i dostarcz do kryjówki. Policja już namierza Twój sygnał!",
            type = MissionType.HOT_PACKAGE_CHASE,
            rewardCash = 2600,
            rewardRespect = 180,
            startX = -144f,
            startZ = 144f,
            targetPoints = listOf(
                -144f to 144f,
                72f to 72f,
                144f to -144f
            ),
            timeLimitSec = 85f,
            initialWantedStars = 2
        ),
        MissionDefinition(
            id = "m_apex_heist",
            title = "Kradzież Apexa",
            district = "Bulwar Nadmorski",
            description = "Przejmij prototypowy supersamochód przy Plazie i odstaw go do Warsztatu.",
            type = MissionType.VEHICLE_HEIST,
            rewardCash = 3400,
            rewardRespect = 240,
            startX = 144f,
            startZ = 72f,
            targetPoints = listOf(
                144f to 72f,
                -72f to -72f
            ),
            timeLimitSec = 90f,
            initialWantedStars = 2
        ),
        MissionDefinition(
            id = "m_police_escape",
            title = "Ucieczka przed Obławą",
            district = "Komisariat Główny",
            description = "Przetrwaj 3-gwiazdkową obławę policyjną w centrum i zgub radiowozy poza strefą!",
            type = MissionType.POLICE_SURVIVAL,
            rewardCash = 4000,
            rewardRespect = 300,
            startX = 72f,
            startZ = -72f,
            targetPoints = listOf(
                -144f to -144f
            ),
            timeLimitSec = 60f,
            initialWantedStars = 3
        ),
        MissionDefinition(
            id = "m_night_circuit",
            title = "Nocny Wyścig",
            district = "Aleja Klubowa",
            description = "Pobij rekord pętli ulicznej przez najbardziej oświetlone arterie Metro Vice.",
            type = MissionType.STREET_RACE,
            rewardCash = 4800,
            rewardRespect = 360,
            startX = -72f,
            startZ = 72f,
            targetPoints = listOf(
                72f to 72f,
                144f to 0f,
                72f to -144f,
                -144f to -72f,
                -72f to 72f
            ),
            timeLimitSec = 80f,
            initialWantedStars = 1
        ),
        MissionDefinition(
            id = "m_convoy_strike",
            title = "Skok na Konwój",
            district = "Strefa Przemysłowa",
            description = "Przechwyć opancerzony cel w dzielnicy magazynowej i ucieknij przed 4-gwiazdkowym pościgiem.",
            type = MissionType.CONVOY_INTERCEPT,
            rewardCash = 6500,
            rewardRespect = 500,
            startX = -144f,
            startZ = -72f,
            targetPoints = listOf(
                0f to 144f,
                144f to 144f,
                -72f to -144f
            ),
            timeLimitSec = 100f,
            initialWantedStars = 4
        )
    )
}
