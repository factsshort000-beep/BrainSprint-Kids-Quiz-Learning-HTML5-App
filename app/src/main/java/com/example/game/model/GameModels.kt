package com.example.game.model

import androidx.compose.ui.graphics.Color

enum class BiomeType(
    val chapterIndex: Int,
    val displayName: String,
    val subtitle: String,
    val skyTop: Color,
    val skyHorizon: Color,
    val mountainFar: Color,
    val mountainNear: Color,
    val groundSide: Color,
    val trackSurface: Color,
    val trackHighlight: Color,
    val laneLine: Color,
    val curbColor: Color,
    val accentColor: Color,
    val musicTempoBpm: Int,
    val musicRootMidi: Int
) {
    GREEN_VALLEY(
        chapterIndex = 1,
        displayName = "Green Valley",
        subtitle = "Sunlit Emerald Meadows",
        skyTop = Color(0xFF1A5699),
        skyHorizon = Color(0xFF7BD3EA),
        mountainFar = Color(0xFF2D6B8E),
        mountainNear = Color(0xFF287A5C),
        groundSide = Color(0xFF2D935A),
        trackSurface = Color(0xFF2C3E55),
        trackHighlight = Color(0xFF39506D),
        laneLine = Color(0xFF63E6BE),
        curbColor = Color(0xFF63E6BE),
        accentColor = Color(0xFF63E6BE),
        musicTempoBpm = 124,
        musicRootMidi = 60
    ),
    NEON_CITY(
        chapterIndex = 2,
        displayName = "Neon City",
        subtitle = "Electric Cyber Skyline",
        skyTop = Color(0xFF0A1229),
        skyHorizon = Color(0xFF1D3E78),
        mountainFar = Color(0xFF162752),
        mountainNear = Color(0xFF1F366B),
        groundSide = Color(0xFF101A2B),
        trackSurface = Color(0xFF17233B),
        trackHighlight = Color(0xFF223458),
        laneLine = Color(0xFF42D9F5),
        curbColor = Color(0xFF42D9F5),
        accentColor = Color(0xFF42D9F5),
        musicTempoBpm = 132,
        musicRootMidi = 62
    ),
    DESERT_HIGHWAY(
        chapterIndex = 3,
        displayName = "Desert Highway",
        subtitle = "Golden Canyon Dunes",
        skyTop = Color(0xFF254B82),
        skyHorizon = Color(0xFFFFB76B),
        mountainFar = Color(0xFFAD5C45),
        mountainNear = Color(0xFF8C4233),
        groundSide = Color(0xFFD99552),
        trackSurface = Color(0xFF423A46),
        trackHighlight = Color(0xFF544B59),
        laneLine = Color(0xFFFFD166),
        curbColor = Color(0xFFFFD166),
        accentColor = Color(0xFFFFD166),
        musicTempoBpm = 128,
        musicRootMidi = 57
    ),
    SNOW_MOUNTAIN(
        chapterIndex = 4,
        displayName = "Snow Mountain",
        subtitle = "Frostbite Alpine Ridge",
        skyTop = Color(0xFF14365C),
        skyHorizon = Color(0xFFBCE6FA),
        mountainFar = Color(0xFF6B9EC9),
        mountainNear = Color(0xFF4A7AA3),
        groundSide = Color(0xFFDDF1FC),
        trackSurface = Color(0xFF284361),
        trackHighlight = Color(0xFF365980),
        laneLine = Color(0xFF56B4E9),
        curbColor = Color(0xFFEAF7FF),
        accentColor = Color(0xFF56B4E9),
        musicTempoBpm = 130,
        musicRootMidi = 64
    ),
    JUNGLE_RUINS(
        chapterIndex = 5,
        displayName = "Jungle Ruins",
        subtitle = "Ancient Temple Bridges",
        skyTop = Color(0xFF113D3A),
        skyHorizon = Color(0xFF65C99C),
        mountainFar = Color(0xFF1C5C4B),
        mountainNear = Color(0xFF174A3D),
        groundSide = Color(0xFF205E3E),
        trackSurface = Color(0xFF3F453B),
        trackHighlight = Color(0xFF525A4D),
        laneLine = Color(0xFF63E6BE),
        curbColor = Color(0xFFFFD166),
        accentColor = Color(0xFF63E6BE),
        musicTempoBpm = 134,
        musicRootMidi = 58
    ),
    SUNSET_CANYON(
        chapterIndex = 6,
        displayName = "Sunset Canyon",
        subtitle = "Crimson Sky Bridges",
        skyTop = Color(0xFF2D1B4E),
        skyHorizon = Color(0xFFFF7E6B),
        mountainFar = Color(0xFF7D3459),
        mountainNear = Color(0xFF592544),
        groundSide = Color(0xFFA64548),
        trackSurface = Color(0xFF2F283D),
        trackHighlight = Color(0xFF423854),
        laneLine = Color(0xFFFFD166),
        curbColor = Color(0xFF42D9F5),
        accentColor = Color(0xFFFF9F68),
        musicTempoBpm = 136,
        musicRootMidi = 61
    ),
    LAVA_ZONE(
        chapterIndex = 7,
        displayName = "Lava Zone",
        subtitle = "Volcanic Basalt Core",
        skyTop = Color(0xFF1E0B14),
        skyHorizon = Color(0xFF9C2925),
        mountainFar = Color(0xFF4D181B),
        mountainNear = Color(0xFF331114),
        groundSide = Color(0xFF261215),
        trackSurface = Color(0xFF291F24),
        trackHighlight = Color(0xFF3B2B32),
        laneLine = Color(0xFFFF7B3D),
        curbColor = Color(0xFFF05B64),
        accentColor = Color(0xFFF05B64),
        musicTempoBpm = 140,
        musicRootMidi = 55
    ),
    CLOUD_BRIDGES(
        chapterIndex = 8,
        displayName = "Cloud Bridges",
        subtitle = "Stratosphere Skyway",
        skyTop = Color(0xFF15457A),
        skyHorizon = Color(0xFF8BE2FF),
        mountainFar = Color(0xFFA3DDF5),
        mountainNear = Color(0xFFCDEFFD),
        groundSide = Color(0xFF4FA0CC),
        trackSurface = Color(0xFF274D73),
        trackHighlight = Color(0xFF366594),
        laneLine = Color(0xFFFFFFFF),
        curbColor = Color(0xFF42D9F5),
        accentColor = Color(0xFF42D9F5),
        musicTempoBpm = 142,
        musicRootMidi = 65
    ),
    SKY_TEMPLE(
        chapterIndex = 9,
        displayName = "Sky Temple",
        subtitle = "Celestial Gold Sanctuary",
        skyTop = Color(0xFF1B234A),
        skyHorizon = Color(0xFF7B6CE6),
        mountainFar = Color(0xFF393678),
        mountainNear = Color(0xFF292859),
        groundSide = Color(0xFF222347),
        trackSurface = Color(0xFF2E3359),
        trackHighlight = Color(0xFF3F4575),
        laneLine = Color(0xFFFFD166),
        curbColor = Color(0xFFFFD166),
        accentColor = Color(0xFFFFD166),
        musicTempoBpm = 144,
        musicRootMidi = 63
    ),
    SPACE_RUN(
        chapterIndex = 10,
        displayName = "Space Run",
        subtitle = "Orbital Starway Finale",
        skyTop = Color(0xFF050914),
        skyHorizon = Color(0xFF1B2B5C),
        mountainFar = Color(0xFF111C3D),
        mountainNear = Color(0xFF0B132B),
        groundSide = Color(0xFF080E1F),
        trackSurface = Color(0xFF121D38),
        trackHighlight = Color(0xFF1E2E57),
        laneLine = Color(0xFF42D9F5),
        curbColor = Color(0xFF63E6BE),
        accentColor = Color(0xFF42D9F5),
        musicTempoBpm = 148,
        musicRootMidi = 67
    );

    companion object {
        fun forChapter(chapter: Int): BiomeType =
            entries.firstOrNull { it.chapterIndex == chapter } ?: GREEN_VALLEY
    }
}

enum class ObstacleType {
    RED_BARRIER,      // Jump over or switch lane
    WOODEN_CRATE,     // Jump over or switch lane
    LOW_GATE,         // Slide under or switch lane
    TRAFFIC_CONE,     // Switch lane (or high jump)
    MOVING_BARRIER,   // Slides horizontally across lanes
    ROAD_GAP,         // Jump across or switch lane
    ROTATING_GATE,    // Alternating barrier/gate timing obstacle (Ch 5+)
    FALLING_HAZARD    // Telegraphed shadow meteor/rock impact (Ch 7+)
}

enum class PowerUpType(
    val label: String,
    val durationSec: Float,
    val color: Color
) {
    MAGNET("Magnet", 8.5f, Color(0xFF42D9F5)),
    SHIELD("Shield", 14.0f, Color(0xFF63E6BE)),
    DOUBLE_COINS("2x Coins", 10.0f, Color(0xFFFFD166)),
    SPEED_BOOST("Turbo", 4.5f, Color(0xFF56B4E9))
}

enum class RunnerSkin(
    val id: String,
    val title: String,
    val subtitle: String,
    val priceCoins: Int,
    val primaryColor: Color,
    val secondaryColor: Color,
    val visorColor: Color,
    val trailColor: Color
) {
    AERO_STRIKER(
        id = "aero_striker",
        title = "Aero Striker",
        subtitle = "Standard Sky Runner Suit",
        priceCoins = 0,
        primaryColor = Color(0xFF42D9F5),
        secondaryColor = Color(0xFF1A2D4D),
        visorColor = Color(0xFFFFD166),
        trailColor = Color(0xFF56B4E9)
    ),
    SOLAR_FLARE(
        id = "solar_flare",
        title = "Solar Flare",
        subtitle = "Golden Champion Armor",
        priceCoins = 250,
        primaryColor = Color(0xFFFFD166),
        secondaryColor = Color(0xFF9C2925),
        visorColor = Color(0xFF42D9F5),
        trailColor = Color(0xFFFF9F43)
    ),
    EMERALD_NINJA(
        id = "emerald_ninja",
        title = "Emerald Ninja",
        subtitle = "Jade Mint Stealth Gear",
        priceCoins = 600,
        primaryColor = Color(0xFF63E6BE),
        secondaryColor = Color(0xFF14453D),
        visorColor = Color(0xFFFFD166),
        trailColor = Color(0xFF63E6BE)
    ),
    COSMIC_PHANTOM(
        id = "cosmic_phantom",
        title = "Cosmic Phantom",
        subtitle = "Orbital Elite Exo-Suit",
        priceCoins = 1200,
        primaryColor = Color(0xFFA78BFA),
        secondaryColor = Color(0xFF101A2B),
        visorColor = Color(0xFF42D9F5),
        trailColor = Color(0xFF42D9F5)
    );

    companion object {
        fun fromId(id: String): RunnerSkin =
            entries.firstOrNull { it.id == id } ?: AERO_STRIKER
    }
}

data class LevelConfig(
    val levelNumber: Int,
    val chapterNumber: Int,
    val levelInChapter: Int,
    val biome: BiomeType,
    val title: String,
    val targetDistanceMeters: Float,
    val baseSpeedMps: Float,
    val maxSpeedMps: Float,
    val obstacleIntervalMeters: Float,
    val coinDensity: Float,
    val powerUpIntervalMeters: Float,
    val doubleBlockChance: Float,
    val isBossStage: Boolean,
    val allowedObstacles: List<ObstacleType>,
    val waveSeed: Long
) {
    val estimatedDurationSec: Float
        get() = targetDistanceMeters / ((baseSpeedMps + maxSpeedMps) * 0.5f)
}

data class TrackObstacle(
    val id: Int,
    val distanceM: Float,
    val lane: Int, // 0, 1, 2
    val type: ObstacleType,
    val moveDirection: Int = 0, // -1 or 1 for MOVING_BARRIER
    val moveSpeed: Float = 0.85f,
    val phaseOffset: Float = 0f
)

data class TrackCoin(
    val id: Int,
    val distanceM: Float,
    val lane: Int,
    val heightOffset: Float = 0f // > 0 for jump arcs
)

data class TrackPowerUp(
    val id: Int,
    val distanceM: Float,
    val lane: Int,
    val type: PowerUpType
)

data class GeneratedTrack(
    val levelConfig: LevelConfig,
    val obstacles: List<TrackObstacle>,
    val coins: List<TrackCoin>,
    val powerUps: List<TrackPowerUp>
)
