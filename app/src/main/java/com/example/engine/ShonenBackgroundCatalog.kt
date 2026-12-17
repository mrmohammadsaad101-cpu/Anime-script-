package com.example.engine

import android.graphics.Color
import com.example.model.StarterCatalog

enum class StageTemplate {
    ROOFTOP,
    URBAN_ALLEY,
    LANTERN_STREET,
    OVERPASS_BRIDGE,
    SUBWAY_STATION,
    MOUNTAIN_DOJO,
    FOREST_TRAINING,
    WATERFALL_CLIFF,
    SHIP_DECK,
    BAMBOO_GROVE,
    SAKURA_RIVER,
    VOLCANO_CRATER,
    SHRINE_STAIRS,
    RUINED_TEMPLE,
    TOURNAMENT_ARENA,
    ECLIPSE_CANYON,
    ACADEMY_HALL,
    ACADEMY_COURTYARD,
    MOONLIT_SHRINE,
    CLIFF_STORM
}

enum class CelestialType {
    NONE,
    SUN_GLOW,
    FULL_MOON,
    CRESCENT_MOON,
    SOLAR_ECLIPSE,
    FLOODLIGHTS
}

enum class AtmosphereType {
    NONE,
    EMBERS,
    DUST_MOTES,
    RAIN,
    LIGHTNING_SPARKS,
    FIREFLIES,
    SAKURA_PETALS,
    AUTUMN_LEAVES,
    BAMBOO_LEAVES,
    LANTERN_GLOW,
    MIST_SPRAY
}

enum class ForegroundFrame {
    WIRES_AND_RAILS,
    PILLARS,
    POWER_CABLES,
    ROCK_CRAGS,
    TORII_BEAM,
    BAMBOO_STALKS,
    SHIP_RIGGING,
    STADIUM_BANNERS,
    NONE
}

data class BackgroundBlueprint(
    val template: StageTemplate,
    val skyTop: Int,
    val skyMid: Int,
    val skyHorizon: Int,
    val celestial: CelestialType,
    val celestialColor: Int,
    val farColor: Int,
    val midPrimary: Int,
    val midSecondary: Int,
    val groundTop: Int,
    val groundBottom: Int,
    val accent: Int,
    val atmosphere: AtmosphereType,
    val foreground: ForegroundFrame
)

object ShonenBackgroundCatalog {

    private fun c(hex: String): Int = Color.parseColor(hex)

    private fun bp(
        tpl: StageTemplate,
        sT: String, sM: String, sH: String,
        cel: CelestialType, celC: String,
        far: String, m1: String, m2: String,
        gT: String, gB: String, acc: String,
        atmo: AtmosphereType, fg: ForegroundFrame
    ) = BackgroundBlueprint(
        tpl, c(sT), c(sM), c(sH), cel, c(celC),
        c(far), c(m1), c(m2), c(gT), c(gB), c(acc), atmo, fg
    )

    private val blueprints: Map<String, BackgroundBlueprint> = mapOf(
        // 1-6: Original Core Starters (first 4 use generated drawables when available, with these as matching fallback + atmosphere!)
        StarterCatalog.BG_ROOFTOP to bp(
            StageTemplate.ROOFTOP, "#1E1B4B", "#D62839", "#FFE599",
            CelestialType.SUN_GLOW, "#FFD166", "#2A1F3D", "#4A3A5C", "#251E33",
            "#52566B", "#2F3242", "#FF9F1C", AtmosphereType.EMBERS, ForegroundFrame.WIRES_AND_RAILS
        ),
        StarterCatalog.BG_DOJO to bp(
            StageTemplate.MOUNTAIN_DOJO, "#3D2414", "#8C522B", "#FFE9B8",
            CelestialType.SUN_GLOW, "#FFF3C4", "#6B4423", "#5C351C", "#3A1F0F",
            "#A66838", "#5E351A", "#FFD166", AtmosphereType.DUST_MOTES, ForegroundFrame.PILLARS
        ),
        StarterCatalog.BG_CYBER to bp(
            StageTemplate.URBAN_ALLEY, "#080C20", "#171A40", "#2A245C",
            CelestialType.CRESCENT_MOON, "#E0F2FE", "#101530", "#1B2140", "#0E1226",
            "#151B33", "#090C1A", "#18E0FF", AtmosphereType.RAIN, ForegroundFrame.POWER_CABLES
        ),
        StarterCatalog.BG_CLIFF to bp(
            StageTemplate.CLIFF_STORM, "#0F0C29", "#302B63", "#F7971E",
            CelestialType.NONE, "#22D3EE", "#1E1A3D", "#2B2847", "#141224",
            "#32354A", "#141621", "#22D3EE", AtmosphereType.LIGHTNING_SPARKS, ForegroundFrame.ROCK_CRAGS
        ),
        StarterCatalog.BG_ACADEMY to bp(
            StageTemplate.ACADEMY_HALL, "#1E6CE0", "#5EC2FF", "#FFE4B5",
            CelestialType.SUN_GLOW, "#FFF7DC", "#4D79B8", "#D9CEBE", "#8D5B3C",
            "#C7A782", "#806247", "#FFD166", AtmosphereType.DUST_MOTES, ForegroundFrame.NONE
        ),
        StarterCatalog.BG_SHRINE to bp(
            StageTemplate.MOONLIT_SHRINE, "#080B1A", "#182147", "#2E3B70",
            CelestialType.FULL_MOON, "#F5F7FF", "#141B36", "#D62839", "#8F1926",
            "#2A324D", "#131726", "#FFD166", AtmosphereType.FIREFLIES, ForegroundFrame.TORII_BEAM
        ),

        // 7-25: Expanded Multi-Layer Shonen Stages
        "rooftop_golden" to bp(
            StageTemplate.ROOFTOP, "#0F4C81", "#38BDF8", "#FDE68A",
            CelestialType.SUN_GLOW, "#FFFBEB", "#3B6EA5", "#CBD5E1", "#64748B",
            "#B4BECB", "#707B8C", "#FBBF24", AtmosphereType.SAKURA_PETALS, ForegroundFrame.WIRES_AND_RAILS
        ),
        "rooftop_night" to bp(
            StageTemplate.ROOFTOP, "#050712", "#111A3A", "#1E2F63",
            CelestialType.CRESCENT_MOON, "#E0F2FE", "#0B1126", "#1E293B", "#0F172A",
            "#283247", "#111622", "#38BDF8", AtmosphereType.LIGHTNING_SPARKS, ForegroundFrame.WIRES_AND_RAILS
        ),
        "rooftop_rain" to bp(
            StageTemplate.ROOFTOP, "#151D2B", "#2C3B52", "#64748B",
            CelestialType.NONE, "#CBD5E1", "#1E293B", "#334155", "#1E2530",
            "#3B4759", "#1B222E", "#7DD3FC", AtmosphereType.RAIN, ForegroundFrame.WIRES_AND_RAILS
        ),
        "rain_alley" to bp(
            StageTemplate.URBAN_ALLEY, "#0B101B", "#1A2236", "#312E59",
            CelestialType.NONE, "#F8FAFC", "#111624", "#282E42", "#171B29",
            "#20273B", "#0D111C", "#FF3B4E", AtmosphereType.RAIN, ForegroundFrame.POWER_CABLES
        ),
        "lantern_district" to bp(
            StageTemplate.LANTERN_STREET, "#1A0D2E", "#5B1E47", "#E76F51",
            CelestialType.FULL_MOON, "#FFE8C2", "#2D1436", "#3D1F2E", "#210F19",
            "#3B2A38", "#1A111A", "#FFB703", AtmosphereType.LANTERN_GLOW, ForegroundFrame.POWER_CABLES
        ),
        "highway_overpass" to bp(
            StageTemplate.OVERPASS_BRIDGE, "#1C194A", "#B51748", "#FFBA08",
            CelestialType.SUN_GLOW, "#FFE66D", "#2E204A", "#3B2F4A", "#1C1629",
            "#4A4E5E", "#242733", "#FF9F1C", AtmosphereType.EMBERS, ForegroundFrame.WIRES_AND_RAILS
        ),
        "subway_platform" to bp(
            StageTemplate.SUBWAY_STATION, "#0E131F", "#1A2235", "#24304A",
            CelestialType.NONE, "#FFFFFF", "#101624", "#2B364F", "#182030",
            "#475569", "#1E293B", "#FACC15", AtmosphereType.DUST_MOTES, ForegroundFrame.PILLARS
        ),
        "mountain_dojo" to bp(
            StageTemplate.MOUNTAIN_DOJO, "#1E293B", "#C2410C", "#FDE68A",
            CelestialType.SUN_GLOW, "#FEF3C7", "#475569", "#5C2D16", "#36180A",
            "#9A5B2F", "#522C14", "#FB923C", AtmosphereType.AUTUMN_LEAVES, ForegroundFrame.PILLARS
        ),
        "training_grounds" to bp(
            StageTemplate.FOREST_TRAINING, "#1D4ED8", "#60A5FA", "#DCFCE7",
            CelestialType.SUN_GLOW, "#FEF9C3", "#166534", "#14532D", "#052E16",
            "#B58D5E", "#6E4F30", "#4ADE80", AtmosphereType.DUST_MOTES, ForegroundFrame.NONE
        ),
        "waterfall_basin" to bp(
            StageTemplate.WATERFALL_CLIFF, "#0369A1", "#38BDF8", "#E0F2FE",
            CelestialType.SUN_GLOW, "#FFFFFF", "#1E3A5F", "#334155", "#1E293B",
            "#0EA5E9", "#075985", "#BAE6FD", AtmosphereType.MIST_SPRAY, ForegroundFrame.ROCK_CRAGS
        ),
        "storm_sea_deck" to bp(
            StageTemplate.SHIP_DECK, "#090D1A", "#162A4A", "#3B6978",
            CelestialType.NONE, "#E0F2FE", "#0D1B2A", "#4A2C1D", "#29160E",
            "#6B3F26", "#381F12", "#38BDF8", AtmosphereType.RAIN, ForegroundFrame.SHIP_RIGGING
        ),
        "bamboo_grove" to bp(
            StageTemplate.BAMBOO_GROVE, "#052E16", "#166534", "#BBF7D0",
            CelestialType.SUN_GLOW, "#DCFCE7", "#14532D", "#15803D", "#0B3D1F",
            "#3F4F3C", "#1B241A", "#86EFAC", AtmosphereType.BAMBOO_LEAVES, ForegroundFrame.BAMBOO_STALKS
        ),
        "sakura_riverbank" to bp(
            StageTemplate.SAKURA_RIVER, "#2563EB", "#93C5FD", "#FCE7F3",
            CelestialType.SUN_GLOW, "#FFF1F2", "#60A5FA", "#F472B6", "#DB2777",
            "#4ADE80", "#15803D", "#FBCFE8", AtmosphereType.SAKURA_PETALS, ForegroundFrame.NONE
        ),
        "volcanic_caldera" to bp(
            StageTemplate.VOLCANO_CRATER, "#1A0505", "#6B0F1A", "#F97316",
            CelestialType.NONE, "#FDE047", "#2B0D0E", "#3B1B1B", "#1A0B0B",
            "#2E2323", "#120C0C", "#FF5400", AtmosphereType.EMBERS, ForegroundFrame.ROCK_CRAGS
        ),
        "shrine_stairs" to bp(
            StageTemplate.SHRINE_STAIRS, "#1B1233", "#6D28D9", "#FDBA74",
            CelestialType.FULL_MOON, "#FEF3C7", "#2E1A47", "#DC2626", "#7F1D1D",
            "#475569", "#1E293B", "#F59E0B", AtmosphereType.FIREFLIES, ForegroundFrame.TORII_BEAM
        ),
        "ruined_temple" to bp(
            StageTemplate.RUINED_TEMPLE, "#1A142E", "#5C2B48", "#F4A261",
            CelestialType.CRESCENT_MOON, "#FFE8C8", "#2B1E38", "#6B6B7A", "#3B3B47",
            "#52525E", "#23232B", "#22D3EE", AtmosphereType.FIREFLIES, ForegroundFrame.ROCK_CRAGS
        ),
        "tournament_stadium" to bp(
            StageTemplate.TOURNAMENT_ARENA, "#0C1445", "#1D3557", "#457B9D",
            CelestialType.FLOODLIGHTS, "#FFFBEB", "#1B263B", "#334155", "#1E293B",
            "#E2D9C5", "#9C927E", "#FF3B4E", AtmosphereType.DUST_MOTES, ForegroundFrame.STADIUM_BANNERS
        ),
        "eclipse_wasteland" to bp(
            StageTemplate.ECLIPSE_CANYON, "#09040A", "#3B0718", "#991B1B",
            CelestialType.SOLAR_ECLIPSE, "#FF3B4E", "#240B12", "#4A2020", "#1F0D0D",
            "#5C3A2E", "#241510", "#FF3B4E", AtmosphereType.EMBERS, ForegroundFrame.ROCK_CRAGS
        ),
        "academy_courtyard" to bp(
            StageTemplate.ACADEMY_COURTYARD, "#1D4ED8", "#60A5FA", "#E0F2FE",
            CelestialType.SUN_GLOW, "#FEF9C3", "#64748B", "#E8DFD1", "#94A3B8",
            "#CBD5E1", "#64748B", "#F472B6", AtmosphereType.SAKURA_PETALS, ForegroundFrame.NONE
        )
    )

    fun getBlueprint(builtinId: String): BackgroundBlueprint {
        return blueprints[builtinId] ?: blueprints.getValue(StarterCatalog.BG_ROOFTOP)
    }

    val allIds: Set<String> get() = blueprints.keys
}
