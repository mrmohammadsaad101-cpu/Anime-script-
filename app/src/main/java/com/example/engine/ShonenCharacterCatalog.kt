package com.example.engine

import android.graphics.Color
import com.example.model.StarterCatalog

enum class HairStyle {
    SPIKY_HERO,
    SWEPT_RIVAL,
    HIGH_PONYTAIL,
    SWEPT_BACK_MENTOR,
    LONG_WILD_LION,
    TWIN_TAILS,
    SAMURAI_TOP_KNOT,
    CURTAIN_BOB,
    FLAME_UPWARD,
    MESSY_SHAG,
    SLICK_CAPTAIN,
    BRAIDED_WARRIOR,
    SHORT_CROP_FADE,
    LONG_STRAIGHT_FLOW,
    CURLY_CROWN,
    UNDERCUT_RIDGE,
    SIDE_BRAID,
    DOUBLE_BUNS,
    WAVY_SHOULDER,
    FEATHERED_LAYERS
}

enum class OutfitStyle {
    BATTLE_JACKET_SCARF,
    TRENCH_PENDANT,
    HAORI_VEST,
    MENTOR_CLOAK_PAULDRONS,
    MARTIAL_GI,
    CAPTAIN_COAT,
    SHINOBI_VEST,
    ACADEMY_BLAZER,
    CYBER_HOODIE,
    SHRINE_ROBE,
    CELESTIAL_KIMONO,
    TECH_ARMOR,
    STREETWEAR,
    ROYAL_UNIFORM,
    BATTLE_DRESS,
    EXPLORER_CLOAK,
    ORACLE_ROBE
}

enum class FaceAccessory {
    NONE,
    CHEEK_SCAR,
    EYE_SCAR_VERTICAL,
    NOSE_BANDAGE,
    FOREHEAD_HEADBAND,
    EYEPATCH_LEFT,
    SHARP_GLASSES,
    VISOR_SHADES,
    LOWER_FACE_MASK,
    CHEEK_MARKS,
    HORN_CREST,
    EARRINGS_DROP,
    FRECKLES,
    STAR_MARK,
    MONOCLE,
    CROWN,
    FLOWER_CLIP,
    EAR_CUFF,
    MOON_MARK,
    FACE_PAINT
}

enum class BuildType(val shoulderFactor: Float, val headFactor: Float, val neckFactor: Float, val chinY: Float) {
    HEROIC(0.265f, 0.136f, 0.056f, -0.495f),
    SLIM_AGILE(0.218f, 0.128f, 0.046f, -0.506f),
    BROAD_TITAN(0.305f, 0.142f, 0.068f, -0.488f),
    COMPACT_YOUTH(0.232f, 0.138f, 0.048f, -0.508f),
    ATHLETIC(0.278f, 0.132f, 0.055f, -0.497f),
    TALL_SLENDER(0.246f, 0.130f, 0.051f, -0.501f),
    STOCKY(0.292f, 0.144f, 0.067f, -0.489f),
    ELEGANT(0.224f, 0.134f, 0.049f, -0.505f)
}

enum class EyeShape(val widthFactor: Float, val heightFactor: Float, val lashFactor: Float) {
    SHARP_SHONEN(0.042f, 0.025f, 1.25f),
    WIDE_BRIGHT(0.045f, 0.032f, 1.40f),
    NARROW_COOL(0.044f, 0.020f, 1.20f),
    FIERCE_SLANT(0.043f, 0.023f, 1.38f),
    ROUND_INNOCENT(0.047f, 0.035f, 1.25f),
    HOODED_MYSTERY(0.046f, 0.018f, 1.34f),
    SOFT_ALMOND(0.041f, 0.027f, 1.12f),
    STAR_BRIGHT(0.049f, 0.034f, 1.42f)
}

enum class WeaponProp {
    KATANA,
    GAUNTLET,
    TWIN_DAGGER,
    SPEAR_STAFF,
    ENERGY_BLADE,
    GREATSWORD,
    FAN_TALISMAN,
    ARC_BOW,
    CELESTIAL_ORB,
    WAR_HAMMER,
    CHAIN_SICKLE,
    BOOMERANG,
    RUNIC_WAND
}

data class ShonenCharacterPalette(
    val skin: Int,
    val skinShadow: Int,
    val hair: Int,
    val hairShadow: Int,
    val hairHighlight: Int,
    val hairTipAccent: Int?,
    val eyeIrisTop: Int,
    val eyeIrisBottom: Int,
    val jacket: Int,
    val jacketShadow: Int,
    val jacketTrim: Int,
    val shirt: Int,
    val accent: Int,
    val accentShadow: Int,
    val aura: Int
)

data class ShonenCharacterBlueprint(
    val hair: HairStyle,
    val outfit: OutfitStyle,
    val accessory: FaceAccessory,
    val build: BuildType,
    val eyeShape: EyeShape,
    val weapon: WeaponProp,
    val palette: ShonenCharacterPalette
)

data class CharacterPalettePreset(val name: String, val palette: ShonenCharacterPalette)

object ShonenCharacterCatalog {

    private fun c(hex: String): Int = Color.parseColor(hex)

    private fun pal(
        skin: String, skinSh: String,
        hair: String, hairSh: String, hairHi: String, hairTip: String?,
        eyeT: String, eyeB: String,
        jkt: String, jktSh: String, jktTrim: String,
        shirt: String, acc: String, accSh: String, aura: String
    ) = ShonenCharacterPalette(
        c(skin), c(skinSh), c(hair), c(hairSh), c(hairHi), hairTip?.let(::c),
        c(eyeT), c(eyeB), c(jkt), c(jktSh), c(jktTrim),
        c(shirt), c(acc), c(accSh), c(aura)
    )

    private val blueprints: Map<String, ShonenCharacterBlueprint> = mapOf(
        // 1-4: Original Core Starters (exact look preserved)
        StarterCatalog.CHAR_REN to ShonenCharacterBlueprint(
            HairStyle.SPIKY_HERO, OutfitStyle.BATTLE_JACKET_SCARF, FaceAccessory.NONE,
            BuildType.HEROIC, EyeShape.SHARP_SHONEN, WeaponProp.ENERGY_BLADE,
            pal("#FDE2CE", "#DFB298", "#1B1F30", "#0E101A", "#4B5578", "#FF3B4E", "#B45309", "#FBBF24", "#1E2942", "#111728", "#FF3B4E", "#F8FAFC", "#FF3B4E", "#9E1627", "#FF3B4E")
        ),
        StarterCatalog.CHAR_SORA to ShonenCharacterBlueprint(
            HairStyle.SWEPT_RIVAL, OutfitStyle.TRENCH_PENDANT, FaceAccessory.NONE,
            BuildType.HEROIC, EyeShape.NARROW_COOL, WeaponProp.KATANA,
            pal("#FBE6D8", "#DFBBAE", "#E3ECFA", "#9FB2D1", "#FFFFFF", "#38BDF8", "#0284C7", "#22D3EE", "#EEF4FC", "#B9C9E0", "#1D4ED8", "#151C2F", "#18E0FF", "#0284C7", "#18E0FF")
        ),
        StarterCatalog.CHAR_HANA to ShonenCharacterBlueprint(
            HairStyle.HIGH_PONYTAIL, OutfitStyle.HAORI_VEST, FaceAccessory.NONE,
            BuildType.SLIM_AGILE, EyeShape.WIDE_BRIGHT, WeaponProp.TWIN_DAGGER,
            pal("#FFE5D4", "#E4B6A0", "#FF6B2B", "#C23B13", "#FFD166", "#FFB703", "#047857", "#34D399", "#C81D3A", "#801024", "#FFB800", "#FFF8EE", "#FFB800", "#C98A00", "#FFB800")
        ),
        StarterCatalog.CHAR_KURO to ShonenCharacterBlueprint(
            HairStyle.SWEPT_BACK_MENTOR, OutfitStyle.MENTOR_CLOAK_PAULDRONS, FaceAccessory.CHEEK_SCAR,
            BuildType.BROAD_TITAN, EyeShape.NARROW_COOL, WeaponProp.GREATSWORD,
            pal("#E8C2A8", "#C29276", "#2B3045", "#161926", "#7C88B0", "#CBD5E1", "#5B21B6", "#A78BFA", "#232838", "#131621", "#10B981", "#1A1F2C", "#374151", "#1F2937", "#8B5CF6")
        ),

        // 5-28: Expanded Shonen Roster
        "kenji_sato" to ShonenCharacterBlueprint(
            HairStyle.SAMURAI_TOP_KNOT, OutfitStyle.HAORI_VEST, FaceAccessory.EYE_SCAR_VERTICAL,
            BuildType.HEROIC, EyeShape.FIERCE_SLANT, WeaponProp.KATANA,
            pal("#F5D5BE", "#CFA386", "#16202A", "#0B1016", "#3E5469", "#14B8A6", "#065F46", "#2DD4BF", "#0F2F33", "#091D20", "#14B8A6", "#E2E8F0", "#14B8A6", "#0F766E", "#14B8A6")
        ),
        "akira_fujimoto" to ShonenCharacterBlueprint(
            HairStyle.FLAME_UPWARD, OutfitStyle.MARTIAL_GI, FaceAccessory.NOSE_BANDAGE,
            BuildType.HEROIC, EyeShape.FIERCE_SLANT, WeaponProp.GAUNTLET,
            pal("#F8D9C2", "#D4A98B", "#2E1A47", "#190C29", "#7E4CC2", "#F97316", "#C2410C", "#FB923C", "#F97316", "#B45309", "#1E1B4B", "#141622", "#F97316", "#9A3412", "#F97316")
        ),
        "mei_lin" to ShonenCharacterBlueprint(
            HairStyle.BRAIDED_WARRIOR, OutfitStyle.SHRINE_ROBE, FaceAccessory.EARRINGS_DROP,
            BuildType.SLIM_AGILE, EyeShape.WIDE_BRIGHT, WeaponProp.SPEAR_STAFF,
            pal("#FDE4D2", "#DEB79E", "#3B1320", "#200810", "#87324D", null, "#B45309", "#FDE047", "#065F46", "#043B2C", "#FACC15", "#FFFBEB", "#10B981", "#047857", "#10B981")
        ),
        "daiki_ironfist" to ShonenCharacterBlueprint(
            HairStyle.SHORT_CROP_FADE, OutfitStyle.MARTIAL_GI, FaceAccessory.FOREHEAD_HEADBAND,
            BuildType.BROAD_TITAN, EyeShape.FIERCE_SLANT, WeaponProp.GAUNTLET,
            pal("#C98E68", "#9B6544", "#3D2418", "#21120B", "#7A4C36", null, "#991B1B", "#F87171", "#F1F5F9", "#CBD5E1", "#EF4444", "#18181B", "#EF4444", "#991B1B", "#EF4444")
        ),
        "yuki_shimizu" to ShonenCharacterBlueprint(
            HairStyle.LONG_STRAIGHT_FLOW, OutfitStyle.TRENCH_PENDANT, FaceAccessory.EARRINGS_DROP,
            BuildType.SLIM_AGILE, EyeShape.NARROW_COOL, WeaponProp.KATANA,
            pal("#FFF0E8", "#E0C6BC", "#D8F0FF", "#97C0E0", "#FFFFFF", "#38BDF8", "#0369A1", "#7DD3FC", "#172554", "#0E1736", "#7DD3FC", "#F8FAFC", "#38BDF8", "#0284C7", "#38BDF8")
        ),
        "kaede_morita" to ShonenCharacterBlueprint(
            HairStyle.MESSY_SHAG, OutfitStyle.CYBER_HOODIE, FaceAccessory.VISOR_SHADES,
            BuildType.COMPACT_YOUTH, EyeShape.SHARP_SHONEN, WeaponProp.TWIN_DAGGER,
            pal("#F9DEC9", "#D7B296", "#18211B", "#0B100D", "#4D7C0F", "#84CC16", "#3F6212", "#A3E635", "#1F2937", "#111827", "#84CC16", "#0F172A", "#84CC16", "#4D7C0F", "#84CC16")
        ),
        "tatsuya_goda" to ShonenCharacterBlueprint(
            HairStyle.SLICK_CAPTAIN, OutfitStyle.CAPTAIN_COAT, FaceAccessory.EYEPATCH_LEFT,
            BuildType.BROAD_TITAN, EyeShape.FIERCE_SLANT, WeaponProp.GREATSWORD,
            pal("#E4B796", "#B88664", "#27272A", "#141417", "#71717A", "#FACC15", "#B91C1C", "#FCA5A5", "#F8FAFC", "#CBD5E1", "#EAB308", "#18181B", "#DC2626", "#7F1D1D", "#DC2626")
        ),
        "reina_kaguya" to ShonenCharacterBlueprint(
            HairStyle.LONG_WILD_LION, OutfitStyle.CAPTAIN_COAT, FaceAccessory.NONE,
            BuildType.SLIM_AGILE, EyeShape.FIERCE_SLANT, WeaponProp.KATANA,
            pal("#FDE5D8", "#DFB9A6", "#B91C1C", "#6E0E0E", "#FB7185", "#FDA4AF", "#881337", "#FB7185", "#1E1B2E", "#100E1A", "#F59E0B", "#FFF1F2", "#E11D48", "#881337", "#E11D48")
        ),
        "haruto_nishida" to ShonenCharacterBlueprint(
            HairStyle.CURTAIN_BOB, OutfitStyle.ACADEMY_BLAZER, FaceAccessory.SHARP_GLASSES,
            BuildType.HEROIC, EyeShape.NARROW_COOL, WeaponProp.FAN_TALISMAN,
            pal("#FBE3D3", "#DAB8A3", "#172554", "#0C1433", "#3B82F6", null, "#0369A1", "#38BDF8", "#1E293B", "#0F172A", "#0EA5E9", "#F8FAFC", "#0EA5E9", "#0369A1", "#0EA5E9")
        ),
        "rin_hayashi" to ShonenCharacterBlueprint(
            HairStyle.TWIN_TAILS, OutfitStyle.SHINOBI_VEST, FaceAccessory.CHEEK_MARKS,
            BuildType.COMPACT_YOUTH, EyeShape.WIDE_BRIGHT, WeaponProp.TWIN_DAGGER,
            pal("#FFE7D9", "#E3BEA9", "#EC4899", "#9D174D", "#FBCFE8", "#F472B6", "#6B21A8", "#E879F9", "#2E1065", "#1A083B", "#EC4899", "#18181B", "#EC4899", "#9D174D", "#EC4899")
        ),
        "jin_kurosawa" to ShonenCharacterBlueprint(
            HairStyle.SWEPT_RIVAL, OutfitStyle.SHINOBI_VEST, FaceAccessory.LOWER_FACE_MASK,
            BuildType.HEROIC, EyeShape.NARROW_COOL, WeaponProp.KATANA,
            pal("#F2D8C9", "#CBB0A0", "#11131A", "#07080C", "#3F465E", "#94A3B8", "#991B1B", "#EF4444", "#272E3F", "#151924", "#64748B", "#0F1117", "#64748B", "#334155", "#EF4444")
        ),
        "master_takeda" to ShonenCharacterBlueprint(
            HairStyle.LONG_WILD_LION, OutfitStyle.SHRINE_ROBE, FaceAccessory.CHEEK_SCAR,
            BuildType.BROAD_TITAN, EyeShape.NARROW_COOL, WeaponProp.SPEAR_STAFF,
            pal("#DCAE8C", "#B0805E", "#E2E8F0", "#94A3B8", "#FFFFFF", null, "#4C1D95", "#C084FC", "#312E81", "#1B194D", "#E2E8F0", "#F8FAFC", "#A855F7", "#6B21A8", "#A855F7")
        ),
        "aoi_nakamura" to ShonenCharacterBlueprint(
            HairStyle.SHORT_CROP_FADE, OutfitStyle.CYBER_HOODIE, FaceAccessory.NOSE_BANDAGE,
            BuildType.COMPACT_YOUTH, EyeShape.WIDE_BRIGHT, WeaponProp.GAUNTLET,
            pal("#FDE1CE", "#DCB49A", "#0284C7", "#075985", "#7DD3FC", "#22D3EE", "#0E7490", "#67E8F9", "#F1F5F9", "#CBD5E1", "#06B6D4", "#0F172A", "#06B6D4", "#0E7490", "#06B6D4")
        ),
        "natsu_hoshino" to ShonenCharacterBlueprint(
            HairStyle.FLAME_UPWARD, OutfitStyle.BATTLE_JACKET_SCARF, FaceAccessory.EARRINGS_DROP,
            BuildType.HEROIC, EyeShape.SHARP_SHONEN, WeaponProp.ENERGY_BLADE,
            pal("#D99B72", "#AE714B", "#F59E0B", "#B45309", "#FEF08A", "#EF4444", "#065F46", "#34D399", "#1C1917", "#0C0A09", "#F59E0B", "#FAFAF9", "#F8FAFC", "#CBD5E1", "#F59E0B")
        ),
        "shiori_endou" to ShonenCharacterBlueprint(
            HairStyle.LONG_STRAIGHT_FLOW, OutfitStyle.TRENCH_PENDANT, FaceAccessory.SHARP_GLASSES,
            BuildType.SLIM_AGILE, EyeShape.NARROW_COOL, WeaponProp.FAN_TALISMAN,
            pal("#FAE2D6", "#D9B9AA", "#3B0764", "#1F0338", "#A855F7", null, "#581C87", "#D8B4FE", "#F5F3FF", "#DDD6FE", "#7C3AED", "#1E1B4B", "#7C3AED", "#4C1D95", "#7C3AED")
        ),
        "ryuji_ogawa" to ShonenCharacterBlueprint(
            HairStyle.SLICK_CAPTAIN, OutfitStyle.ACADEMY_BLAZER, FaceAccessory.EYEPATCH_LEFT,
            BuildType.HEROIC, EyeShape.FIERCE_SLANT, WeaponProp.GREATSWORD,
            pal("#F3CEB4", "#CCA082", "#FACC15", "#CA8A04", "#FEF9C3", null, "#92400E", "#FBBF24", "#18181B", "#09090B", "#EAB308", "#DC2626", "#EAB308", "#A16207", "#EAB308")
        ),
        "koga_arashi" to ShonenCharacterBlueprint(
            HairStyle.MESSY_SHAG, OutfitStyle.SHINOBI_VEST, FaceAccessory.LOWER_FACE_MASK,
            BuildType.HEROIC, EyeShape.SHARP_SHONEN, WeaponProp.TWIN_DAGGER,
            pal("#EFCBB2", "#C79E83", "#475569", "#1E293B", "#94A3B8", "#22C55E", "#166534", "#4ADE80", "#14532D", "#0A2E19", "#22C55E", "#111827", "#22C55E", "#15803D", "#22C55E")
        ),
        "saki_ito" to ShonenCharacterBlueprint(
            HairStyle.CURTAIN_BOB, OutfitStyle.SHRINE_ROBE, FaceAccessory.NONE,
            BuildType.SLIM_AGILE, EyeShape.WIDE_BRIGHT, WeaponProp.FAN_TALISMAN,
            pal("#FFEAE0", "#E3C3B5", "#FB7185", "#BE123C", "#FFE4E6", null, "#B45309", "#FBBF24", "#FFFDFB", "#E7E0D8", "#E11D48", "#E11D48", "#FB7185", "#BE123C", "#FB7185")
        ),
        "raiden_baku" to ShonenCharacterBlueprint(
            HairStyle.FLAME_UPWARD, OutfitStyle.MENTOR_CLOAK_PAULDRONS, FaceAccessory.HORN_CREST,
            BuildType.BROAD_TITAN, EyeShape.FIERCE_SLANT, WeaponProp.ENERGY_BLADE,
            pal("#B57B59", "#875336", "#E0F2FE", "#7DD3FC", "#FFFFFF", "#22D3EE", "#A16207", "#FDE047", "#0F172A", "#060A14", "#22D3EE", "#1E293B", "#22D3EE", "#0E7490", "#22D3EE")
        ),
        "taro_yamamoto" to ShonenCharacterBlueprint(
            HairStyle.SPIKY_HERO, OutfitStyle.MARTIAL_GI, FaceAccessory.FOREHEAD_HEADBAND,
            BuildType.COMPACT_YOUTH, EyeShape.WIDE_BRIGHT, WeaponProp.GAUNTLET,
            pal("#FADCC6", "#D6AF93", "#6B3A24", "#3D1F12", "#B86E4B", null, "#1D4ED8", "#60A5FA", "#1D4ED8", "#1E3A8A", "#FACC15", "#F8FAFC", "#FACC15", "#CA8A04", "#3B82F6")
        ),
        "mika_tsukino" to ShonenCharacterBlueprint(
            HairStyle.HIGH_PONYTAIL, OutfitStyle.HAORI_VEST, FaceAccessory.EYE_SCAR_VERTICAL,
            BuildType.SLIM_AGILE, EyeShape.SHARP_SHONEN, WeaponProp.KATANA,
            pal("#F4D9C8", "#CFAEA0", "#1E1B4B", "#0E0C29", "#6366F1", "#C084FC", "#6D28D9", "#E879F9", "#292524", "#171413", "#C084FC", "#1E1B4B", "#C084FC", "#7E22CE", "#C084FC")
        ),
        "sensei_ayane" to ShonenCharacterBlueprint(
            HairStyle.BRAIDED_WARRIOR, OutfitStyle.TRENCH_PENDANT, FaceAccessory.NONE,
            BuildType.SLIM_AGILE, EyeShape.NARROW_COOL, WeaponProp.SPEAR_STAFF,
            pal("#F9E1D2", "#D7B7A5", "#DDD6FE", "#A78BFA", "#FFFFFF", null, "#0F766E", "#2DD4BF", "#881337", "#4C0519", "#FDE68A", "#FFFBEB", "#F43F5E", "#9F1239", "#F43F5E")
        ),
        "leo_ashburn" to ShonenCharacterBlueprint(
            HairStyle.SHORT_CROP_FADE, OutfitStyle.CYBER_HOODIE, FaceAccessory.VISOR_SHADES,
            BuildType.HEROIC, EyeShape.SHARP_SHONEN, WeaponProp.GAUNTLET,
            pal("#7C4B31", "#542E1B", "#141418", "#08080A", "#3B3B45", "#FB923C", "#C2410C", "#FDBA74", "#27272A", "#141417", "#FB923C", "#F8FAFC", "#FB923C", "#C2410C", "#FB923C")
        ),
        "vex_kurogane" to ShonenCharacterBlueprint(
            HairStyle.CURTAIN_BOB, OutfitStyle.SHINOBI_VEST, FaceAccessory.HORN_CREST,
            BuildType.HEROIC, EyeShape.FIERCE_SLANT, WeaponProp.ENERGY_BLADE,
            pal("#E6CFC2", "#BFA395", "#1F0A10", "#0D0406", "#9F1239", "#2DD4BF", "#0F766E", "#5EEAD4", "#181C24", "#0C0E14", "#2DD4BF", "#090B10", "#2DD4BF", "#0F766E", "#2DD4BF")
        )
    )

    val palettePresets: List<CharacterPalettePreset> by lazy {
        blueprints.map { (id, blueprint) ->
            val name = id.split('_').joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
            CharacterPalettePreset(name, blueprint.palette)
        }.distinctBy { it.palette }
    }

    fun randomBlueprint(random: kotlin.random.Random = kotlin.random.Random.Default): ShonenCharacterBlueprint =
        ShonenCharacterBlueprint(
            hair = HairStyle.entries.random(random),
            outfit = OutfitStyle.entries.random(random),
            accessory = FaceAccessory.entries.random(random),
            build = BuildType.entries.random(random),
            eyeShape = EyeShape.entries.random(random),
            weapon = WeaponProp.entries.random(random),
            palette = palettePresets.random(random).palette
        )

    fun randomPalette(random: kotlin.random.Random = kotlin.random.Random.Default): ShonenCharacterPalette =
        palettePresets.random(random).palette

    fun accentHex(palette: ShonenCharacterPalette): String =
        String.format(java.util.Locale.US, "#%06X", 0xFFFFFF and palette.accent)

    fun getBlueprint(builtinId: String, customAccentHex: String? = null): ShonenCharacterBlueprint {
        val base = blueprints[builtinId] ?: blueprints.getValue(StarterCatalog.CHAR_REN)
        if (customAccentHex.isNullOrBlank() || blueprints.containsKey(builtinId)) return base
        val parsed = runCatching { Color.parseColor(customAccentHex) }.getOrNull() ?: return base
        return base.copy(
            palette = base.palette.copy(
                hairTipAccent = parsed,
                jacketTrim = parsed,
                accent = parsed,
                aura = parsed
            )
        )
    }

    val allIds: Set<String> get() = blueprints.keys
}
