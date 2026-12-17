package com.example.model

enum class AssetMode(val wireName: String) {
    BUILTIN("builtin"),
    SINGLE("single"),
    LAYERED("layered");

    companion object {
        fun fromWire(value: String?): AssetMode = when (value?.trim()?.lowercase()) {
            "single" -> SINGLE
            "layered" -> LAYERED
            else -> BUILTIN
        }
    }
}

enum class AssetSource(val label: String) {
    STARTER("Starter"),
    PACK("Drop-In Pack"),
    CUSTOM("Custom Image"),
    FALLBACK("Fallback")
}

enum class AssetKind(val wireName: String) {
    CHARACTER("character"),
    BACKGROUND("background");

    companion object {
        fun fromWire(value: String): AssetKind =
            if (value == BACKGROUND.wireName) BACKGROUND else CHARACTER
    }
}

data class CharacterLayerPaths(
    val hairBack: String? = null,
    val torso: String? = null,
    val head: String? = null,
    val eyesByExpression: Map<CharacterExpression, String> = emptyMap(),
    val mouthClosed: String? = null,
    val mouthHalf: String? = null,
    val mouthOpen: String? = null,
    val hairFront: String? = null,
    val armsByAction: Map<CharacterAction, String> = emptyMap(),
    val prop: String? = null
)

data class BackgroundLayerPaths(
    val sky: String? = null,
    val far: String? = null,
    val mid: String? = null,
    val foreground: String? = null
)

data class CharacterDefinition(
    val id: String,
    val displayName: String,
    val role: String,
    val accentHex: String,
    val archetype: String = "Striker",
    val tags: List<String> = emptyList(),
    val packId: String = StarterCatalog.CORE_PACK_ID,
    val assetBaseDir: String = "",
    val mode: AssetMode = AssetMode.BUILTIN,
    val imagePath: String? = null,
    val layers: CharacterLayerPaths? = null,
    val fallbackBuiltinId: String = StarterCatalog.CHAR_REN,
    val voicePitch: Float = 1.0f,
    val voiceRate: Float = 1.0f,
    val isCustomSlot: Boolean = false
) {
    fun matchesQuery(query: String): Boolean {
        if (query.isBlank()) return true
        val q = query.trim().lowercase()
        return displayName.lowercase().contains(q) ||
            id.lowercase().contains(q) ||
            role.lowercase().contains(q) ||
            archetype.lowercase().contains(q) ||
            tags.any { it.lowercase().contains(q) }
    }
}

data class BackgroundDefinition(
    val id: String,
    val displayName: String,
    val mood: String,
    val category: String = "Urban",
    val tags: List<String> = emptyList(),
    val packId: String = StarterCatalog.CORE_PACK_ID,
    val assetBaseDir: String = "",
    val mode: AssetMode = AssetMode.BUILTIN,
    val imagePath: String? = null,
    val layers: BackgroundLayerPaths? = null,
    val fallbackBuiltinId: String = StarterCatalog.BG_ROOFTOP
) {
    fun matchesQuery(query: String): Boolean {
        if (query.isBlank()) return true
        val q = query.trim().lowercase()
        return displayName.lowercase().contains(q) ||
            id.lowercase().contains(q) ||
            mood.lowercase().contains(q) ||
            category.lowercase().contains(q) ||
            tags.any { it.lowercase().contains(q) }
    }
}

data class LoadedPackSummary(
    val packId: String,
    val packName: String,
    val version: String,
    val sourcePath: String,
    val characterCount: Int,
    val backgroundCount: Int
)

data class AnimePackManifest(
    val packId: String,
    val packName: String,
    val version: String,
    val style: String,
    val characters: List<CharacterDefinition>,
    val backgrounds: List<BackgroundDefinition>,
    val loadedPacks: List<LoadedPackSummary> = emptyList(),
    val warnings: List<String> = emptyList(),
    val loadedFromAssets: Boolean = false
)

data class CharacterAssetStatus(
    val definition: CharacterDefinition,
    val activeSource: AssetSource,
    val customFilePath: String? = null,
    val diagnosticNote: String? = null
)

data class BackgroundAssetStatus(
    val definition: BackgroundDefinition,
    val activeSource: AssetSource,
    val customFilePath: String? = null,
    val diagnosticNote: String? = null
)

data class AssetCacheStats(
    val fullImageCount: Int = 0,
    val thumbnailCount: Int = 0,
    val approxMemoryKb: Int = 0
)

object StarterCatalog {
    const val CORE_PACK_ID = "shonen_starter_v1"

    // Original 4 starter characters (preserved verbatim)
    const val CHAR_REN = "ren_kuroda"
    const val CHAR_SORA = "sora_takahashi"
    const val CHAR_HANA = "hana_mizuki"
    const val CHAR_KURO = "kuro_vanguard"

    // Original 6 starter backgrounds (preserved verbatim)
    const val BG_ROOFTOP = "rooftop_sunset"
    const val BG_DOJO = "dojo_arena"
    const val BG_CYBER = "cyber_alley"
    const val BG_CLIFF = "storm_cliff"
    const val BG_ACADEMY = "academy_hallway"
    const val BG_SHRINE = "moonlit_shrine"

    val defaultCharacters: List<CharacterDefinition> = listOf(
        // 1-4: Core Starters (preserved)
        CharacterDefinition(CHAR_REN, "Ren Kuroda", "Crimson Striker", "#FF3B4E", "Striker", listOf("hero", "protagonist", "scarf", "flame", "boy"), fallbackBuiltinId = CHAR_REN, voicePitch = 1.02f, voiceRate = 1.05f),
        CharacterDefinition(CHAR_SORA, "Sora Takahashi", "Azure Strategist", "#18E0FF", "Rival", listOf("rival", "cool", "silver", "ice", "trench"), fallbackBuiltinId = CHAR_SORA, voicePitch = 0.90f, voiceRate = 0.98f),
        CharacterDefinition(CHAR_HANA, "Hana Mizuki", "Solar Duelist", "#FFB800", "Striker", listOf("heroine", "girl", "ponytail", "energetic", "ally"), fallbackBuiltinId = CHAR_HANA, voicePitch = 1.24f, voiceRate = 1.08f),
        CharacterDefinition(CHAR_KURO, "Sensei Kuro", "Iron Mentor", "#8B5CF6", "Mentor", listOf("sensei", "master", "teacher", "scar", "cloak"), fallbackBuiltinId = CHAR_KURO, voicePitch = 0.78f, voiceRate = 0.92f),

        // 5-28: Expanded Shonen Roster (28 total!)
        CharacterDefinition("kenji_sato", "Kenji Sato", "Wandering Ronin", "#14B8A6", "Swordsman", listOf("samurai", "katana", "blade", "topknot", "scar"), fallbackBuiltinId = "kenji_sato", voicePitch = 0.88f, voiceRate = 0.96f),
        CharacterDefinition("akira_fujimoto", "Akira Fujimoto", "Tempest Brawler", "#F97316", "Rival", listOf("hotheaded", "rival", "fighter", "flame", "bandage"), fallbackBuiltinId = "akira_fujimoto", voicePitch = 0.96f, voiceRate = 1.09f),
        CharacterDefinition("mei_lin", "Mei Lin", "Jade Lotus Fist", "#10B981", "Martial Artist", listOf("kungfu", "girl", "braid", "agile", "monk"), fallbackBuiltinId = "mei_lin", voicePitch = 1.22f, voiceRate = 1.04f),
        CharacterDefinition("daiki_ironfist", "Daiki Ironfist", "Gale Crusher", "#EF4444", "Martial Artist", listOf("heavy", "powerhouse", "brawler", "headband", "tank"), fallbackBuiltinId = "daiki_ironfist", voicePitch = 0.74f, voiceRate = 0.94f),
        CharacterDefinition("yuki_shimizu", "Yuki Shimizu", "Frost Blade", "#38BDF8", "Swordsman", listOf("ice", "calm", "girl", "katana", "noble"), fallbackBuiltinId = "yuki_shimizu", voicePitch = 1.18f, voiceRate = 0.95f),
        CharacterDefinition("kaede_morita", "Kaede Morita", "Neon Phantom", "#84CC16", "Trickster", listOf("hacker", "visor", "speed", "street", "rogue"), fallbackBuiltinId = "kaede_morita", voicePitch = 1.08f, voiceRate = 1.12f),
        CharacterDefinition("tatsuya_goda", "Captain Tatsuya", "Vanguard Commander", "#DC2626", "Captain", listOf("captain", "leader", "eyepatch", "coat", "pirate", "general"), fallbackBuiltinId = "tatsuya_goda", voicePitch = 0.76f, voiceRate = 0.92f),
        CharacterDefinition("reina_kaguya", "Reina Kaguya", "Scarlet Empress", "#E11D48", "Captain", listOf("captain", "queen", "girl", "fierce", "commander"), fallbackBuiltinId = "reina_kaguya", voicePitch = 1.10f, voiceRate = 1.00f),
        CharacterDefinition("haruto_nishida", "Haruto Nishida", "Grand Analyst", "#0EA5E9", "Tactician", listOf("glasses", "smart", "genius", "student", "strategist"), fallbackBuiltinId = "haruto_nishida", voicePitch = 0.95f, voiceRate = 1.02f),
        CharacterDefinition("rin_hayashi", "Rin Hayashi", "Kunoichi Spark", "#EC4899", "Trickster", listOf("ninja", "girl", "twintails", "stealth", "playful"), fallbackBuiltinId = "rin_hayashi", voicePitch = 1.30f, voiceRate = 1.12f),
        CharacterDefinition("jin_kurosawa", "Jin Kurosawa", "Silent Fang", "#64748B", "Swordsman", listOf("assassin", "mask", "ninja", "dark", "katana"), fallbackBuiltinId = "jin_kurosawa", voicePitch = 0.84f, voiceRate = 0.93f),
        CharacterDefinition("master_takeda", "Master Takeda", "Mountain Elder", "#A855F7", "Mentor", listOf("elder", "grandmaster", "old", "wise", "monk"), fallbackBuiltinId = "master_takeda", voicePitch = 0.70f, voiceRate = 0.86f),
        CharacterDefinition("aoi_nakamura", "Aoi Nakamura", "Sky Runner", "#06B6D4", "Ally", listOf("friend", "sidekick", "youth", "cheerful", "scout"), fallbackBuiltinId = "aoi_nakamura", voicePitch = 1.12f, voiceRate = 1.07f),
        CharacterDefinition("natsu_hoshino", "Natsu Hoshino", "Sunburst Breaker", "#F59E0B", "Striker", listOf("fire", "hero", "scarf", "sunny", "earrings"), fallbackBuiltinId = "natsu_hoshino", voicePitch = 1.05f, voiceRate = 1.08f),
        CharacterDefinition("shiori_endou", "Shiori Endou", "Twilight Oracle", "#7C3AED", "Tactician", listOf("glasses", "girl", "mystic", "scholar", "calm"), fallbackBuiltinId = "shiori_endou", voicePitch = 1.15f, voiceRate = 0.96f),
        CharacterDefinition("ryuji_ogawa", "Ryuji Ogawa", "Rogue Delinquent", "#EAB308", "Rival", listOf("blond", "punk", "eyepatch", "rival", "tough"), fallbackBuiltinId = "ryuji_ogawa", voicePitch = 0.86f, voiceRate = 1.06f),
        CharacterDefinition("koga_arashi", "Koga Arashi", "Mist Shinobi", "#22C55E", "Trickster", listOf("ninja", "shinobi", "mask", "headband", "wind"), fallbackBuiltinId = "koga_arashi", voicePitch = 0.92f, voiceRate = 1.00f),
        CharacterDefinition("saki_ito", "Saki Ito", "Shrine Maiden", "#FB7185", "Ally", listOf("miko", "healer", "girl", "shrine", "spirit", "kind"), fallbackBuiltinId = "saki_ito", voicePitch = 1.28f, voiceRate = 1.01f),
        CharacterDefinition("raiden_baku", "Raiden Baku", "Thunder Sovereign", "#22D3EE", "Captain", listOf("lightning", "boss", "villain", "horns", "titan"), fallbackBuiltinId = "raiden_baku", voicePitch = 0.72f, voiceRate = 0.90f),
        CharacterDefinition("taro_yamamoto", "Taro Yamamoto", "Rising Disciple", "#3B82F6", "Martial Artist", listOf("rookie", "student", "kid", "eager", "gi"), fallbackBuiltinId = "taro_yamamoto", voicePitch = 1.18f, voiceRate = 1.10f),
        CharacterDefinition("mika_tsukino", "Mika Tsukino", "Eclipse Hunter", "#C084FC", "Swordsman", listOf("hunter", "girl", "scar", "blade", "night"), fallbackBuiltinId = "mika_tsukino", voicePitch = 1.14f, voiceRate = 1.02f),
        CharacterDefinition("sensei_ayane", "Sensei Ayane", "Crimson Instructor", "#F43F5E", "Mentor", listOf("mentor", "teacher", "woman", "elegant", "spear"), fallbackBuiltinId = "sensei_ayane", voicePitch = 1.08f, voiceRate = 0.96f),
        CharacterDefinition("leo_ashburn", "Leo Ashburn", "Pulse Engineer", "#FB923C", "Ally", listOf("mechanic", "ally", "visor", "tech", "friend"), fallbackBuiltinId = "leo_ashburn", voicePitch = 0.94f, voiceRate = 1.04f),
        CharacterDefinition("vex_kurogane", "Vex Kurogane", "Obsidian Tactician", "#2DD4BF", "Tactician", listOf("villain", "antagonist", "mastermind", "horns", "cyber"), fallbackBuiltinId = "vex_kurogane", voicePitch = 0.85f, voiceRate = 0.95f)
    )

    val defaultBackgrounds: List<BackgroundDefinition> = listOf(
        // 1-6: Core Starters (preserved)
        BackgroundDefinition(BG_ROOFTOP, "Rooftop Sunset", "dramatic", "Rooftop", listOf("school", "sunset", "crimson", "city", "fence"), fallbackBuiltinId = BG_ROOFTOP),
        BackgroundDefinition(BG_DOJO, "Dojo Arena", "training", "Dojo & Training", listOf("dojo", "wood", "sparring", "indoor", "gold"), fallbackBuiltinId = BG_DOJO),
        BackgroundDefinition(BG_CYBER, "Neo-Tokyo Night", "night", "Urban", listOf("city", "neon", "street", "cyber", "rain"), fallbackBuiltinId = BG_CYBER),
        BackgroundDefinition(BG_CLIFF, "Stormy Cliff", "climax", "Nature & Sea", listOf("cliff", "storm", "lightning", "mountain", "duel"), fallbackBuiltinId = BG_CLIFF),
        BackgroundDefinition(BG_ACADEMY, "Academy Hall", "school", "Academy", listOf("school", "corridor", "hallway", "day", "windows"), fallbackBuiltinId = BG_ACADEMY),
        BackgroundDefinition(BG_SHRINE, "Moonlit Shrine", "mystic", "Shrine & Ruins", listOf("shrine", "moon", "torii", "night", "temple"), fallbackBuiltinId = BG_SHRINE),

        // 7-25: Expanded Multi-Layer Shonen Stages (25 total!)
        BackgroundDefinition("rooftop_golden", "Golden Dawn Roof", "hopeful", "Rooftop", listOf("morning", "dawn", "gold", "roof", "school", "clouds"), fallbackBuiltinId = "rooftop_golden"),
        BackgroundDefinition("rooftop_night", "Midnight Tower Roof", "tense", "Rooftop", listOf("night", "skyscraper", "moon", "city", "roof"), fallbackBuiltinId = "rooftop_night"),
        BackgroundDefinition("rooftop_rain", "Rainy Rooftop", "melancholy", "Rooftop", listOf("rain", "storm", "roof", "sad", "overcast"), fallbackBuiltinId = "rooftop_rain"),
        BackgroundDefinition("rain_alley", "Rain-Slicked Alley", "gritty", "Urban", listOf("alley", "alleyway", "rain", "dark", "backstreet"), fallbackBuiltinId = "rain_alley"),
        BackgroundDefinition("lantern_district", "Lantern Festival Street", "festive", "Urban", listOf("lantern", "festival", "market", "edo", "evening"), fallbackBuiltinId = "lantern_district"),
        BackgroundDefinition("highway_overpass", "Sunset Overpass", "dramatic", "Urban", listOf("bridge", "overpass", "highway", "river", "sunset"), fallbackBuiltinId = "highway_overpass"),
        BackgroundDefinition("subway_platform", "Neon Metro Station", "tense", "Urban", listOf("subway", "train", "station", "underground", "metro"), fallbackBuiltinId = "subway_platform"),
        BackgroundDefinition("mountain_dojo", "Ancient Mountain Dojo", "serene", "Dojo & Training", listOf("mountain", "dojo", "autumn", "sunrise", "ancient"), fallbackBuiltinId = "mountain_dojo"),
        BackgroundDefinition("training_grounds", "Forest Training Grounds", "training", "Dojo & Training", listOf("training", "forest", "woods", "field", "camp"), fallbackBuiltinId = "training_grounds"),
        BackgroundDefinition("waterfall_basin", "Dragon Waterfall", "serene", "Nature & Sea", listOf("waterfall", "river", "mist", "rocks", "nature"), fallbackBuiltinId = "waterfall_basin"),
        BackgroundDefinition("storm_sea_deck", "Storm-Tossed Ship Deck", "action", "Nature & Sea", listOf("ship", "sea", "ocean", "pirate", "boat", "deck", "waves"), fallbackBuiltinId = "storm_sea_deck"),
        BackgroundDefinition("bamboo_grove", "Emerald Bamboo Grove", "mystic", "Nature & Sea", listOf("bamboo", "forest", "green", "duel", "samurai"), fallbackBuiltinId = "bamboo_grove"),
        BackgroundDefinition("sakura_riverbank", "Sakura Riverbank", "hopeful", "Nature & Sea", listOf("sakura", "cherry", "river", "park", "spring", "petals"), fallbackBuiltinId = "sakura_riverbank"),
        BackgroundDefinition("volcanic_caldera", "Volcanic Caldera", "climax", "Nature & Sea", listOf("volcano", "lava", "fire", "magma", "crater", "boss"), fallbackBuiltinId = "volcanic_caldera"),
        BackgroundDefinition("shrine_stairs", "Thousand Torii Stairs", "mystic", "Shrine & Ruins", listOf("stairs", "torii", "shrine", "gate", "steps"), fallbackBuiltinId = "shrine_stairs"),
        BackgroundDefinition("ruined_temple", "Ruined Sky Temple", "epic", "Shrine & Ruins", listOf("ruins", "temple", "ancient", "pillars", "broken", "castle"), fallbackBuiltinId = "ruined_temple"),
        BackgroundDefinition("tournament_stadium", "Grand Tournament Arena", "action", "Arena", listOf("stadium", "arena", "tournament", "ring", "colosseum", "crowd"), fallbackBuiltinId = "tournament_stadium"),
        BackgroundDefinition("eclipse_wasteland", "Eclipse Battleground", "climax", "Arena", listOf("eclipse", "wasteland", "desert", "canyon", "finale", "final"), fallbackBuiltinId = "eclipse_wasteland"),
        BackgroundDefinition("academy_courtyard", "Academy Courtyard", "school", "Academy", listOf("courtyard", "school", "campus", "gate", "day"), fallbackBuiltinId = "academy_courtyard")
    )

    val characterArchetypes: List<String> = listOf(
        "All", "Striker", "Rival", "Swordsman", "Martial Artist", "Captain", "Tactician", "Trickster", "Mentor", "Ally"
    )

    val backgroundCategories: List<String> = listOf(
        "All", "Rooftop", "Urban", "Dojo & Training", "Nature & Sea", "Shrine & Ruins", "Arena", "Academy"
    )

    fun normalizeCharacterId(
        raw: String?,
        availableIds: Set<String>,
        catalog: List<CharacterDefinition> = defaultCharacters
    ): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return availableIds.firstOrNull() ?: CHAR_REN
        val lower = trimmed.lowercase()
        val compact = lower.replace(" ", "_").replace("-", "_")
        val flat = compact.replace("_", "")

        // 1. Exact ID or displayName match
        availableIds.firstOrNull {
            val il = it.lowercase()
            il == lower || il == compact || il.replace("_", "") == flat
        }?.let { return it }

        catalog.firstOrNull {
            it.id in availableIds && it.displayName.lowercase().replace(" ", "") == flat
        }?.let { return it.id }

        // 2. Token-based scoring across archetype, role, name, and tags
        val tokens = lower.split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }
        if (tokens.isNotEmpty()) {
            var bestId: String? = null
            var bestScore = 0
            for (def in catalog) {
                if (def.id !in availableIds) continue
                var score = 0
                val haystack = "${def.id} ${def.displayName} ${def.role} ${def.archetype} ${def.tags.joinToString(" ")}".lowercase()
                for (tok in tokens) {
                    if (def.tags.any { it.equals(tok, ignoreCase = true) }) score += 4
                    else if (def.archetype.lowercase().contains(tok)) score += 3
                    else if (haystack.contains(tok)) score += 2
                }
                if (score > bestScore) {
                    bestScore = score
                    bestId = def.id
                }
            }
            if (bestId != null && bestScore >= 2) return bestId
        }
        return if (CHAR_REN in availableIds) CHAR_REN else (availableIds.firstOrNull() ?: CHAR_REN)
    }

    fun normalizeBackgroundId(
        raw: String?,
        availableIds: Set<String>,
        catalog: List<BackgroundDefinition> = defaultBackgrounds
    ): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return availableIds.firstOrNull() ?: BG_ROOFTOP
        val lower = trimmed.lowercase()
        val compact = lower.replace(" ", "_").replace("-", "_")
        val flat = compact.replace("_", "")

        // 1. Exact ID or displayName match
        availableIds.firstOrNull {
            val il = it.lowercase()
            il == lower || il == compact || il.replace("_", "") == flat
        }?.let { return it }

        catalog.firstOrNull {
            it.id in availableIds && it.displayName.lowercase().replace(" ", "") == flat
        }?.let { return it.id }

        // 2. Token-based scoring across category, mood, displayName, and tags
        val tokens = lower.split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }
        if (tokens.isNotEmpty()) {
            var bestId: String? = null
            var bestScore = 0
            for (def in catalog) {
                if (def.id !in availableIds) continue
                var score = 0
                val haystack = "${def.id} ${def.displayName} ${def.category} ${def.mood} ${def.tags.joinToString(" ")}".lowercase()
                for (tok in tokens) {
                    if (def.tags.any { it.equals(tok, ignoreCase = true) }) score += 4
                    else if (def.category.lowercase().contains(tok) || def.mood.lowercase() == tok) score += 3
                    else if (haystack.contains(tok)) score += 2
                }
                if (score > bestScore) {
                    bestScore = score
                    bestId = def.id
                }
            }
            if (bestId != null && bestScore >= 2) return bestId
        }
        return if (BG_ROOFTOP in availableIds) BG_ROOFTOP else (availableIds.firstOrNull() ?: BG_ROOFTOP)
    }
}
