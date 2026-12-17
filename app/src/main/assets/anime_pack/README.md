# AnimeScript 2D — Drop-In & Multi-Pack Asset Format (`assets/anime_pack/`)

Place custom shonen anime PNG/WebP/JPG assets inside this folder and register them in `manifest.json` or as modular expansion packs.

## Resolution Priority
1. **Device-picked custom image** (selected via the Android Photo Picker in the **Assets** tab)
2. **Drop-in pack asset** (`single` or `layered`, resolved relative to the pack's folder first, then `assets/anime_pack/`)
3. **Built-in shonen anime library** (28 characters & 25 multi-layer stages — automatic crash-free fallback if any file is missing or unreadable)

## Bulk / Multi-Pack Discovery
`AnimePackLoader` merges packs in this order (later packs override matching IDs while keeping all 28/25 built-in entries available):
1. `assets/anime_pack/manifest.json` (plus any paths in its `"includes": [...]` array)
2. Any `*.json` file placed in `assets/anime_pack/packs/`
3. Any grouped subfolder containing `assets/anime_pack/<folder>/manifest.json`

```text
app/src/main/assets/anime_pack/
├── manifest.json                 # Root manifest (optional "includes": [...])
├── packs/
│   ├── shonen_vanguard_pack.json # Auto-discovered expansion pack
│   └── tournament_arc.json
├── season_two/
│   ├── manifest.json             # Auto-discovered grouped subfolder pack
│   ├── characters/
│   └── backgrounds/
├── characters/
└── backgrounds/
```

## Single-Image Character Example
```json
{
  "id": "kenji_sato",
  "displayName": "Kenji Sato",
  "role": "Wandering Ronin",
  "archetype": "Swordsman",
  "tags": ["samurai", "katana", "blade", "scar"],
  "accentHex": "#14B8A6",
  "mode": "single",
  "imagePath": "characters/kenji_single.png",
  "fallbackBuiltinId": "kenji_sato"
}
```

## Multi-Part Layered Character Example
All layer paths share the same transparent canvas bounds (recommended `1024x1280` PNG).
```json
{
  "id": "ren_layered",
  "displayName": "Ren (Layered)",
  "role": "Hero",
  "archetype": "Striker",
  "tags": ["hero", "scarf", "flame"],
  "accentHex": "#FF3B4E",
  "mode": "layered",
  "layers": {
    "hairBack": "characters/ren/hair_back.png",
    "torso": "characters/ren/torso.png",
    "head": "characters/ren/head.png",
    "eyesByExpression": {
      "neutral": "characters/ren/eyes_neutral.png",
      "determined": "characters/ren/eyes_determined.png",
      "shocked": "characters/ren/eyes_shocked.png",
      "happy": "characters/ren/eyes_happy.png",
      "angry": "characters/ren/eyes_angry.png",
      "smug": "characters/ren/eyes_smug.png",
      "exhausted": "characters/ren/eyes_exhausted.png"
    },
    "mouthClosed": "characters/ren/mouth_closed.png",
    "mouthHalf": "characters/ren/mouth_half.png",
    "mouthOpen": "characters/ren/mouth_open.png",
    "hairFront": "characters/ren/hair_front.png",
    "armsByAction": {
      "idle": "characters/ren/arms_idle.png",
      "talk": "characters/ren/arms_talk.png",
      "point": "characters/ren/arms_point.png",
      "dash": "characters/ren/arms_dash.png",
      "clash": "characters/ren/arms_clash.png",
      "powerUp": "characters/ren/arms_power_up.png",
      "dodge": "characters/ren/arms_dodge.png"
    },
    "prop": "characters/ren/scarf_prop.png"
  },
  "fallbackBuiltinId": "ren_kuroda"
}
```

## Multi-Layer Parallax Background Example
```json
{
  "id": "rooftop_custom",
  "displayName": "Custom Rooftop",
  "mood": "dramatic",
  "category": "Rooftop",
  "tags": ["school", "sunset", "crimson"],
  "mode": "layered",
  "layers": {
    "sky": "backgrounds/rooftop/sky.png",
    "far": "backgrounds/rooftop/far.png",
    "mid": "backgrounds/rooftop/mid.png",
    "foreground": "backgrounds/rooftop/foreground.png"
  },
  "fallbackBuiltinId": "rooftop_sunset"
}
```
