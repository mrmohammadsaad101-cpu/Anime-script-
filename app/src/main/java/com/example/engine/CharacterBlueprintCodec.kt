package com.example.engine

import org.json.JSONObject

/** Stable, version-tolerant persistence for hand-built vector characters. */
object CharacterBlueprintCodec {
    private const val VERSION = 1

    fun encode(blueprint: ShonenCharacterBlueprint): String = JSONObject().apply {
        put("version", VERSION)
        put("hair", blueprint.hair.name)
        put("outfit", blueprint.outfit.name)
        put("accessory", blueprint.accessory.name)
        put("build", blueprint.build.name)
        put("eyes", blueprint.eyeShape.name)
        put("weapon", blueprint.weapon.name)
        put("palette", JSONObject().apply {
            put("skin", blueprint.palette.skin)
            put("skinShadow", blueprint.palette.skinShadow)
            put("hair", blueprint.palette.hair)
            put("hairShadow", blueprint.palette.hairShadow)
            put("hairHighlight", blueprint.palette.hairHighlight)
            if (blueprint.palette.hairTipAccent == null) put("hairTipAccent", JSONObject.NULL)
            else put("hairTipAccent", blueprint.palette.hairTipAccent)
            put("eyeIrisTop", blueprint.palette.eyeIrisTop)
            put("eyeIrisBottom", blueprint.palette.eyeIrisBottom)
            put("jacket", blueprint.palette.jacket)
            put("jacketShadow", blueprint.palette.jacketShadow)
            put("jacketTrim", blueprint.palette.jacketTrim)
            put("shirt", blueprint.palette.shirt)
            put("accent", blueprint.palette.accent)
            put("accentShadow", blueprint.palette.accentShadow)
            put("aura", blueprint.palette.aura)
        })
    }.toString()

    fun decode(json: String?): ShonenCharacterBlueprint? {
        if (json.isNullOrBlank()) return null
        return runCatching {
            val root = JSONObject(json)
            val paletteJson = root.getJSONObject("palette")
            fun enumValue(value: String, entries: Array<out Enum<*>>): Enum<*>? =
                entries.firstOrNull { it.name == value }
            val hair = enumValue(root.getString("hair"), HairStyle.entries.toTypedArray()) as? HairStyle ?: return null
            val outfit = enumValue(root.getString("outfit"), OutfitStyle.entries.toTypedArray()) as? OutfitStyle ?: return null
            val accessory = enumValue(root.getString("accessory"), FaceAccessory.entries.toTypedArray()) as? FaceAccessory ?: return null
            val build = enumValue(root.getString("build"), BuildType.entries.toTypedArray()) as? BuildType ?: return null
            val eyes = enumValue(root.getString("eyes"), EyeShape.entries.toTypedArray()) as? EyeShape ?: return null
            val weapon = enumValue(root.getString("weapon"), WeaponProp.entries.toTypedArray()) as? WeaponProp ?: return null
            val palette = ShonenCharacterPalette(
                skin = paletteJson.getInt("skin"),
                skinShadow = paletteJson.getInt("skinShadow"),
                hair = paletteJson.getInt("hair"),
                hairShadow = paletteJson.getInt("hairShadow"),
                hairHighlight = paletteJson.getInt("hairHighlight"),
                hairTipAccent = if (paletteJson.isNull("hairTipAccent")) null else paletteJson.getInt("hairTipAccent"),
                eyeIrisTop = paletteJson.getInt("eyeIrisTop"),
                eyeIrisBottom = paletteJson.getInt("eyeIrisBottom"),
                jacket = paletteJson.getInt("jacket"),
                jacketShadow = paletteJson.getInt("jacketShadow"),
                jacketTrim = paletteJson.getInt("jacketTrim"),
                shirt = paletteJson.getInt("shirt"),
                accent = paletteJson.getInt("accent"),
                accentShadow = paletteJson.getInt("accentShadow"),
                aura = paletteJson.getInt("aura")
            )
            ShonenCharacterBlueprint(hair, outfit, accessory, build, eyes, weapon, palette)
        }.getOrNull()
    }
}
