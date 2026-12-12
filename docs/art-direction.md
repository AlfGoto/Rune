# Art direction — item textures & menus (2026-11-15)

Validated on texture batch v2: pickaxes, axes, components, menu icons, first two menus.

## References
- **Vanilla Java 26.x item art** is the base. Every pickaxe and axe uses the exact vanilla 26.x template (checked pixel-for-pixel against `iron_pickaxe.png` / `iron_axe.png`); only palettes and a few pixels change. Same 45° diagonal, same 1px dark outline, 3–4 shade ramps, vanilla stick colours.
- **Vanilla palettes** for every material: flint, coal, copper (+ exposed / weathered / oxidized), iron, gold, diamond, netherite, obsidian / crying obsidian, amethyst, prismarine, echo shard / sculk, emerald, redstone, bone, raw iron, magma, blaze / breeze rod, each wood's planks + log, etc. Source used: 26.1 textures from the `minecraft-assets` npm package.
- **Tinkers' Construct** for how tools are built: visible parts — head, binding knot (where head meets handle), handle, grip, pommel. Theme shows in the head's material and colour, not in extra detail.
- **Vanilla GUI** (`generic_54`) for menus: same frame, bevels and slot style, with small Rune accents (rune glyphs, gold slot brackets).

## Rules
- Strict 16×16, no anti-aliasing, no glow, no rarity borders (the name colour shows Rarity).
- Upgrade lines look related: each step is the previous tool, upgraded (bands, tips or cores carry over).
- Copper has 4 oxidation stages; waxed copies add a small honeycomb gloss (vanilla waxed items look identical, so we add a tell).
- Tools use `minecraft:item/handheld`; other items `minecraft:item/generated`.
- File names: snake_case English; tools with their own name have no suffix (`tunneler.png`, `briseroc.png`, `worldpick.png`, `starbreaker.png`, `worldheart.png`, `yggdrasil.png`, `timberfall.png`…).

## Hoes (Farming, 2026-11-29)
- Template: vanilla 26.x `iron_hoe` (blade on top, collar where it wraps the stick, the stick tip above the collar, 45° handle). Its handle outline is `181818` (the pickaxe's is `281e0b`): the kit treats both as the darkest stick shade.
- Same ladder as the other tools. Rare sharpens the blade into a hooked tip; Epic deepens the blade one pixel up; Legendary puts its gold finial on the stick tip.
- **Every hoe still reads as a hoe** (Alfred, 2026-11-29): a special hoe is a better hoe, never another object. Bigger blades keep the vanilla head (blade on top, meeting the collar) and grow from it (`long_blade`): Reaper's Hoe = a longer blade whose tip hooks down; Scythe = the biggest blade, netherite back, dark handle; Harvest Moon = a pale-gold curved blade, star gem, wheat pommel; Verdant Heart = a leaf-green blade with a sprout, vines on the handle, a small heart pommel; Eden = the Harvest Moon hoe + leaf tips, vines, the small heart and a gold finial. Horn of Plenty = a ribbed gold horn spilling crops on the collar.
- Concepts and validation: Design canvas "Rune textures — Farming" (https://claude.ai/artifact/9GbiEQ2npTTMbXHtrVp4nx), validated by Alfred 2026-11-29.
- Lands hoes: blade in the place's material (Jungle leaf green, Ocean prismarine, Desert sand, Nether wart), handle in its plant (bamboo, kelp, cactus, crimson stem).
- Gourd Cleaver (axe template): a square cleaver blade, pumpkin on top, melon rind below, a seed in the notch.
- Crop palettes (`palettes.py`, "crops & Farming") are hand-picked, not sampled: crop textures mix hues (a carrot has green leaves).

## Plain items (2026-11-29)
- Rune items that are not tools, armor or Finds live in `v3/items.py`.
- Everflow Bucket: the vanilla water bucket with a pale blue-ice rim, brighter water, a white glint and two extra highlights on the bucket (Epic, no gold).

## Bounty armor (Farming, 2026-11-29)
- `armor.py`, `FARMING`: Common leather with a straw cap and a patched vest; Uncommon chainmail + green cloth trim; Rare iron + gold trim, golden-carrot emblem; Epic diamond + vine trim; Legendary netherite + gold: a wheat-sheaf crown, crops spilling over the mantle's shoulders, a clover on each knee, a sprout on each boot.
- Worn layers `rune:farming_<rarity>` are the base material, like the other sets.

## Fanciness ladder (same for every Job)
| Rarity | What it adds |
|---|---|
| Common | vanilla shape, a few material pixels, string/stone binding knot |
| Uncommon | + Reinforced Handle look (leather grip, iron end cap), metal knot |
| Rare | + gold Gem Setting knot with a gem, sharpened tips, themed handle (blaze rod, logs…); wood axes get a diamond-honed edge |
| Epic | + special head shape (heavy / wide pickaxe head, bigger axe blade), two materials, dark handle + pommel |
| Legendary | + gold finial above the head, gold filigree, gem pommel; double-bit axes |
| Relic / Fused | unique silhouette built around its motif (Warden antennae, Starbreaker star, evoker-fang blade…) |

## Menus (v3 free-form, 2026-11-23)
Menus are drawn as interfaces, not as chest grids (Alfred: "way better"). Every Codex menu is a 6-row chest whose whole window is drawn in its title.

**How it works** (`visuals.menu.MenuCanvas`)
- **Background**: one 176×222 glyph of the `rune:menus` font (`ascent` 13 puts its top on the window's top), drawn freely by `tools/texture-gen/v3/menus.py`. Buttons are drawn in it.
- **Clicks** still happen on the 18 px slot grid: a drawn button is covered by **invisible items** (`Button.invisible`, item model `rune:menu_blank`) carrying the tooltip and the click. Hovering shows the vanilla white square.
- **Real items** (Runes, the player's head, Quest and Job icons) sit in slots **cut out** of the background (transparent), so the item shows whatever Minecraft draws first. An empty one gets `rune:menu_empty` (a dark recess) so the grey vanilla slot never shows. Back, Reroll, Tokens are drawn, not cut out.
- **Live text and bars** are more glyphs in the title. The cursor is moved with space glyphs of `rune:menus` (``… = −1, −2 … −256 px, ``… = +1 … +256). A font row sits at one height only, so the pack builder generates one font per family and height: `rune:menu/<family>_<y>` (y 3–140 = top of the capitals in window pixels), from `menu_font.json` (written by `menufont.py`). Families: `normal` (vanilla glyphs + French / Latin accents), `shadow` (same + baked drop shadow, for dark backgrounds), `small` (3×5 capitals: numbers, long translations), `bars` (progress-bar pieces 1–16 px in green / aqua / gold / purple).
- **Translations**: text drawn in a menu is measured on the server, so it uses the server's copy of the lang files in the player's language (`MenuStrings`, French if the client is in French). Text wider than its box switches to `small`, then is cut with "..". Tooltips stay normal translatable components.
- **Live images** (fixed height, any x): Quest notes in the 5 Tier colours, the Capacity orb in 11 fill steps, page arrows. A menu showing live data rebuilds its title when the data changes (`Menu.retitle` moves the items to a new window and reopens it).
- Only menus with a fixed layout get this; `PagedMenu` (debug) stays a plain chest.

| Menu | Look | Slots |
|---|---|---|
| Rune Codex | an open book: left page = player head (gold frame), name, Level, XP bar, Capacity bar; right page = 3 chapter buttons (Jobs oak, Quests parchment, Runes amethyst) with a 16 px icon, the name and a live value (Lv 14, 2 / 3, 5 / 8) | head 11; chapters 4 × 2 from 5 / 23 / 41 |
| Runes | an altar: 8 sockets in a ring around a Capacity orb that fills up; a leather satchel with the Runes in the inventory (18 per page) | sockets 3, 5, 15, 24, 32, 30, 20, 11; orb 12–14, 21–23; satchel 36–53; Back 27, pages 26 / 35 |
| Gear Loadout | the Runes altar again, for one Rune Tool or Rune Armor piece (right-click it in the inventory), **Niche** look (chosen 2026-11-28, "less crowded"): the opened item sits in a lit arched niche that replaces the left pillar (a display copy, gold ring); the title is the item's Rarity gem + its name in its Rarity colour; its sockets (1 to 5) are the first ones of the ring, the others are painted as sealed stone plugs (one background per slot count, `gear_1`…`gear_5`, no item on them); its own Capacity in the orb, only the Runes that fit; no slot is marked (no gold ring, no "R"/"D" letter, decided 2026-11-29: every Active Rune fires on right-click, in any slot; an Active Rune's tooltip says "Right-click to use"). Concepts: Design canvas "Rune — Gear loadout & icônes de Jobs" (https://claude.ai/artifact/AkfAwgEqUTW4SbcvGaWeLX) | same sockets and satchel as Runes; item 9; no Back button, Esc closes |
| Quests | a notice board: 3 notes with a border and header in the Tier colour, icon (the item the Quest is about: a vanilla item or a Rune item such as a Rune Tool, declared by each Quest Type with `shownAs` / `shownAsRuneItem`; no icon = the Tier dye; groups like wood or crop types use one fixed item; a Quest Type of a future Job must declare one), goal on 2 lines, progress bar, Tier; a copper reroll button under each | notes 3 × 5 from 0 / 3 / 6 (icon 10 / 13 / 16); reroll 46 / 49 / 52; Tokens 47; Back 53 |
| Jobs | Account banner with its XP bar, then one card per planned Job, 6 per page (`JobsMenu.PLANNED`, design order): a playable Job shows icon, level, XP bar, name; a Job not built yet is a grey locked card (padlock, grey icon `menu_locked_<job>`, name, tooltip "Not playable yet"); "Coming soon" only fills spots past the last Job | banner 0–8; cards 3 × 2 from 9, 12, 15, 27, 30, 33; pages 48 / 50; Back 49 |
| Cache reel | a vault: the opened Cache drawn x2 on top, a reel of 9 slots under gold pointers where Runes of random Rarities spin (fast, then slowing) and stop on the best reward, with a near miss next to it; then the frame lights up in the colour of that best Rarity and the rewards show centred, with "Rewards" under it; a sound per Rarity (firework for Legendary) | reel 18–26 (centre 22) |

The layout constants live in `menus.py` (art) and the Java menus (`CodexMenus`, `RunesMenu`, `QuestsMenu`, `JobsMenu`): change both together. Concepts and final renders: Design canvas "Rune textures — Menus and Rarity icons" (https://claude.ai/artifact/1uAJAkpFQivpaveKqcnVzN).

## Runes (layered, 2026-11-22)
A Rune texture is never drawn whole: it is one `minecraft:item/generated` model with stacked layers, all 16×16 on the same canvas. Generator: `tools/texture-gen/v3/runes.py`; contact sheets on the Design canvas "Rune textures — Runes (layered)" (https://claude.ai/artifact/A7xpaMRtAFm31sr1MMZNzH).

| Layer | File | One per | Rule |
|---|---|---|---|
| 0 stone | `item/rune/base/<rarity>.png` | Rarity | Common stone · Uncommon stone + copper corners · Rare deepslate + gold corners + diamond setting · Epic obsidian + crying obsidian rim + netherite corners · Legendary netherite + gold frame and finial, **animated sparkles** (12 frames × 2 ticks, `.mcmeta`) |
| 1 logo | `item/rune/logo/<rune>.png` | Rune | 8×8 symbol in the centre (x4–11, y3–10) + 1px engraving shadow below-right |
| 2 socket | `item/rune/socket/<rune>_<variant>.png` | variant | only Specialist, Affinity, Sanctuary, Resistance: the logo has an empty socket, this layer paints the material in |
| last numeral | `item/rune/rank/<n>[_max].png` | Rank | Roman numeral on the bottom strip, white with a dark edge; gold (`_max`) when Rank = Max Rank |

**How a Rune gets its look**
- **Stone = the Rune's Rarity**, never anything else. Same material ladder as the tools and armor.
- **Logo = what the Rune does**, one symbol per effect, readable at 16 px. Colour = the material of the thing it acts on (Haste yellow, Fortune emerald, Smelt flame, Veinminer diamond, wood Runes leaf green + log brown). Two colours max (primary + secondary ramp from `palettes.py`).
- **Variants share the logo.** `Specialist: <ore / wood>`, `Affinity: <place>`, `Sanctuary: <biome>` differ only by the socket colour = that ore / wood / place's vanilla palette. A new variant is one line in `VARIANTS`.
- **Rank = numeral.** 3-pixel font (I, V, X). I → XX fit (XVIII is the widest); higher Ranks show XX. Max Rank I Runes (Silk Touch, Replant) show no numeral. Runes with no Max Rank (Deepstride, Canopy Stride) go I → XX, never gold.
- The logo area and the numeral strip stay clean on every stone: decoration (corners, frame, sparkles) stays on the rim or outside the stone.

**In the pack**: item definition `rune:<rune id>` (`haste`, `specialist_diamond`, `affinity_lush_caves`…) is a `range_dispatch` on `custom_model_data` `floats[0]` = the Rank; it picks model `rune:item/rune/<id>_<rank>`. Missing value = Rank I. The Max Rank (gold numeral) is baked from `RUNES` in `runes.py` (= the Job docs): if a Max Rank changes in config, change it there and re-export. The plugin sets the item model to the Rune id, and `visuals.itemrendering.RuneModelRenderer` writes the Rank into `custom_model_data` on every redraw (creation and Rank-up).

| Rune | Rarity | Max Rank | Logo |
|---|---|---|---|
| Haste | Common | V | lightning bolt |
| Sturdy | Common | IV | iron shield |
| Specialist: <ore / wood> | Common | III | ring with a gem socket |
| Fortune | Uncommon | III | emerald four-leaf clover |
| Magnet | Uncommon | III | red horseshoe magnet, iron tips |
| Ore Sense | Uncommon | III | cyan eye |
| Affinity: <place> | Uncommon | III | map pin with a socket |
| Deepstride | Uncommon | — | cyan arrow pointing down |
| Leaf Fall | Uncommon | III | falling leaf |
| Orchard | Uncommon | III | apple |
| Canopy Stride | Uncommon | — | leather boot with a leaf |
| Smelt | Rare | III | flame |
| Cache Hunter | Rare | III | gold key |
| Ore Dash | Rare | III | breeze arrow with speed lines |
| Replant | Rare | I | sapling |
| Tree Dash | Rare | III | tree with speed lines |
| Sanctuary: <biome> | Rare | III | pink heart with a socket |
| Blast Mine | Epic | III | red burst |
| Ore Bloom | Epic | V | pink flower on a stem |
| Silk Touch | Epic | I | spool of purple thread |
| Treefeller | Epic | III | falling tree |
| Boomerang | Epic | III | wooden boomerang |
| Great Blast | Legendary | III | big flame burst, white core |
| Veinminer | Legendary | III | diamond vein |
| Great Fell | Legendary | III | three trees |
| Vitality | Rare | V | red heart |
| Aegis | Rare | VII | yellow absorption heart (same shape as Vitality, gold instead of red) |
| Resistance: <damage type> | Uncommon | V | iron-rimmed shield with a socket: fire = flame, blast = redstone, projectile = flint, fall = breeze |
| Swiftness | Uncommon | V | double chevron in Swiftness-potion blue |
| Double Jump | Epic | I | two white up-chevrons over a breeze puff |
| Growth | Common | 150 (Ranks above XX show XX, gold at 150) | grey player, big green arrow up |
| Shrink | Common | IX | grey player (same as Growth), big red arrow down |
| Sweep | Epic | IV | iron blade arc over three wheat stalks |
| Bloom | Epic | III | a plant with bright green bone-meal particles |
| Harvest Wave | Legendary | III | wheat ear inside a blue ring, with a radius line to the ring |

- Farming sockets (2026-11-29): Specialist gets one per crop (wheat, carrot, potato, beetroot, pumpkin, melon, nether wart, sugar cane, cactus, bamboo, cocoa, berries; crop palettes), Affinity gets Mushroom Fields (red mushroom).

## Rune Cache and Rune Codex (2026-11-22)
- **Rune Cache** `rune_cache_<rarity>`: a sealed coffer (`caches.py`). Body wood + metal bands + a seal in the **Rarity's name colour** (white, green, aqua, magenta, gold): Common oak + cobblestone · Uncommon spruce + copper · Rare dark oak + gold · Epic obsidian + crying obsidian · Legendary netherite + gold, same animated sparkles as the Legendary stone.
- **Rune Codex** `rune_codex`: the vanilla 26.1 book, indigo leather, gold corners, a glowing cyan rune on the cover.

## Rarity icons (2026-11-23)
One 7×7 gem per Rarity, in the Rarity's name colour, in the `rune:glyphs` font (`\ue000` Common … `\ue004` Legendary; bitmap height 8, ascent 7 like vanilla text). The shape grows with Rarity: Common pebble · Uncommon rhombus · Rare cut gem · Epic crystal cluster · Legendary crown. Generator: `tools/texture-gen/v3/icons.py`. In code: `Glyphs.rarity(rarity)` (always white, or the text colour tints it) and `Text.rarityLine(rarity)` = icon + space + name, used for the Rarity line of every item and the Quest Tier.

## Job icons (2026-11-28)
One 8×8 mini vanilla tool per Job in the `rune:glyphs` font, next to the Rarity icons (`\ue010` Mining = iron pickaxe, `\ue011` Woodcutting = iron axe; bitmap height 8, ascent 7). Drawn from `iron_pickaxe` / `iron_axe` shrunk to 8×8: same 45° handle in vanilla stick brown, iron head (pickaxe: arc with the long prong down the right; axe: wedge blade on the upper-left of the handle's top). Generator: `JOB_SHAPES` in `tools/texture-gen/v3/icons.py`. In code: `Glyphs.withJobIcon(jobId, text)` = icon + space + text, used on the Job XP action bar and the Job level-up subtitle. A Job with no icon yet shows its text alone; a new Job = one line in `JOB_SHAPES` and one in `Glyphs.JOBS`. Concepts: Design canvas "Rune — Gear loadout & icônes de Jobs" (https://claude.ai/artifact/AkfAwgEqUTW4SbcvGaWeLX).
- Farming icon (``): a mini iron hoe (flat blade hooking down on the left, same 45° handle as the other Job icons).
## Blueprint (2026-11-28)
A Blueprint is never drawn by hand: it is the paper plus an ink drawing of the item it unlocks, so a new craftable Legendary gets its Blueprint with no new art. One `minecraft:item/generated` model, two 16×16 layers. Generator: `tools/texture-gen/v3/blueprints.py`.

| Layer | File | One per | Rule |
|---|---|---|---|
| 0 paper | `item/blueprint/paper.png` | — | parchment sheet (Quests menu parchment ramp), dark edge, curled bottom-right corner, gold wax seal bottom-left (Legendary name colour: every Blueprint unlocks a Legendary) |
| 1 ink | `item/blueprint/ink/<id>.png` | Blueprint | built from the item's own exported texture: its outline (pixels next to transparency) = dark ink, its darker pixels (below 80% of its median brightness) = light ink, the rest = bare paper. Ink = Codex indigo. Never drawn over the seal or the curl |

- Paper everywhere + ink only: a Blueprint never looks like the item itself, even in a full inventory, and the drawing keeps the item's exact silhouette, so you know which Legendary it unlocks.
- Outline + one shading tone only: full shading muddies at 16 px.
- **In the pack**: item definition `rune:blueprint` is a `select` on `custom_model_data` `strings[0]` = the Blueprint id; it picks model `rune:item/blueprint/<id>` (paper + ink). Any other id (e.g. `test_blueprint`) shows the plain paper (`rune:item/blueprint`). In the plugin, `BlueprintModelRenderer` writes the Blueprint id on every redraw.
- **A new Blueprint**: its item texture must exist; add its id to `BLUEPRINTS` in `blueprints.py`, run `python3 tools/texture-gen/export_all.py blueprints` (only the Blueprints, no vanilla assets needed). `BlueprintModelsTest` fails if a drawing's model or ink is missing or not in `files.txt`.
- Drawn: Briseroc, Elder Axe, Heart of the Mountain, Elder's Bark, Crown of the Depths, Stag's Hooves, Roots of the World, Treetop Stride, Step of the Chasm, Crown of the Grove; Farming (2026-11-29): Horn of Plenty, Crown of Plenty, Mantle of the Harvest, Meadow Stride, Furrow Step.

## Excavation (2026-11-29)
All textures of the Excavation Job, same rules as Mining and Woodcutting. Generators: `v3/tools.py` (shovels), `v3/finds.py` (Finds), `v3/armor.py` (Trove armor), `v3/runes.py`, `v3/blueprints.py`, `v3/icons.py`.

- **Shovels**: `minecraft:item/handheld`, built on the vanilla iron shovel (blade top right, 45° handle). Rune shovels + the Copper shovel in its 4 oxidation stages (`copper`, `exposed`, `weathered`, `oxidized`) and 4 waxed copies.
- **Finds**: 9 items, `minecraft:item/generated`, one 16×16 PNG each (amber, ancient bone, crystallized soul, fossil, frost crystal, fulgurite, raw nugget, seashell, truffle). Palettes sampled from vanilla textures (`resin_clump`, `bone`, `soul_sand`, `nautilus_shell`...).
- **Trove armor**: 5 sets (`rune:excavation_<rarity>`), 4 icons + 1 worn layer pair each. Names: Digger's (Common), Delver's (Uncommon), Geologist's (Rare), Telluric (Epic); Legendary pieces Crown of the Deep Earth, Heart of the Earth, Dune Stride, Sand Step. Materials (base · trim · accent): Common leather · none · sand; Uncommon dirt · iron · sand; Rare red sand · iron · raw gold; Epic deepslate · amber · raw gold; Legendary sand · gold · amber. Slot marks: helmet = dust-brow band, chestplate = strata stripe, leggings = knee pads, boots = toe caps.
- **Runes**: 4 logos (`dig_dash`, `great_dig`, `prospector`, `tunnel`). Affinity sockets: Beach, Desert, Soul Sand Valley and **Frozen Peaks** (`affinity_frozen_peaks`, packed ice: the Place of the Frost Shovel, not the existing `mountains` socket). Specialist sockets: Clay, Dirt, Gravel, Sand, Snow. The Clay socket is flat (vanilla clay is nearly one tone): tune later.
- **Blueprints**: 6, generated by `blueprints.py` from the item textures (Telluric Spade, Crown of the Deep Earth, Heart of the Earth, Dune Stride, Sand Step, Eldorado Shovel).
- **Job icons**: `` Excavation = iron shovel (blade upper right), `` Agility = iron boot with a feather (8×8, same ramp as the pickaxe and axe). Agility also has a locked menu icon (`menu_locked_agility`).

## Relic animations (2026-11-30)
Every Relic and Fused Relic (15) has an **animated texture** and **particles while held**.

**Texture.** Vanilla animation: a vertical strip of 16×16 frames + a `.mcmeta` next to the PNG.
- Frame 0 = the still texture. 6 frames, `frametime: 5` (30-tick loop), `interpolate: false`.
- Only the motif moves: a few pixels dim, blend or drift. Same rules as every item: 16×16, no anti-aliasing, no glow, vanilla palettes.
- Made by `tools/texture-gen/v3/relic_animations.py` (one function per Relic, list `RELICS`); `export_all.py` writes the strip + `.mcmeta` and lists both in `files.txt`.

| Relic | Animation |
|---|---|
| Warden Pickaxe | Sculk antennae pulse (cyan dims, brightens: a Warden heartbeat) |
| Starbreaker | Star rays twinkle one by one |
| Worldheart | Core beats twice like a heart + sculk pulse |
| Timberfall | A leaf pixel drifts down past the head |
| Evoker's Hatchet | Fang edge snaps open / closed |
| Creaking Axe | Creaking eyes blink (orange on / off) |
| Motherroot | Roots creep: green light runs along them |
| Worldfeller | Fangs snap + a leaf drifts down |
| Grovewarden | Eyes blink + roots pulse |
| Sandworm | A sand grain trickles off the blade, the worm segments ripple |
| Tidecarver | A wave crest (light pixel) rolls down the blade |
| Rift | The crack opens and closes, purple light inside |
| Harvest Moon | A glint runs along the crescent, the wheat sheaf sways |
| Verdant Heart | The heart beats twice, the sprout sways |
| Eden | The heart beats + the leaf tips pulse |

**Particles.** While a Relic is in the **main hand** (not the off hand, not the inventory), a few vanilla particles spawn in front of the player, seen by nearby players.
- One repeating task for the server (`visuals/relicparticles`), every `visuals.relic-particles.interval-ticks` (default 10). `visuals.relic-particles.enabled: false` starts no task (after `/reload` or restart).
- The choice lives on the Relic's definition: `ToolSpec.withParticles(...)`, constants in `content/items/RelicLooks`. A new Relic adds one constant.
- "Rare" = a chance per pulse, not every pulse.
- Counts per pulse: 3 per particle (6 for witch). Tripled from the first version (2026-12-02), tune in `RelicLooks`.

| Relic | Particles |
|---|---|
| Warden Pickaxe | sculk soul, rare sculk charge pop |
| Starbreaker | end rod |
| Worldheart | sculk soul + end rod |
| Timberfall | green tinted leaves (falling leaves) |
| Evoker's Hatchet | witch (the evoker spell look) |
| Creaking Axe | pale oak leaves |
| Motherroot | spore blossom air + rare happy villager |
| Worldfeller | witch + green tinted leaves |
| Grovewarden | pale oak leaves + spore blossom air |
| Sandworm | falling dust (sand) |
| Tidecarver | dripping water + rare bubble pop |
| Rift | reverse portal + falling dust (sand) |
| Harvest Moon | wax on (gold sparks) |
| Verdant Heart | happy villager |
| Eden | happy villager + spore blossom air |

## Tooling
- **Pin the npm `minecraft-assets` version** (palettes are sampled from it): another version re-colours ~56 existing PNGs on export. Open: the version giving 0 drift on `main` is not pinned yet (no `package.json` in `tools/texture-gen`).
- Generator: `tools/texture-gen/` (Python + Pillow, see its README). A colour change is a one-line edit; `export_all.py` rebuilds every PNG and pack file.
- Open points: real poplar palette (no poplar texture in 26.1, colours invented); some Relic loose pixels (hanging moss / roots) to check in game.
- Next batches: Gear Loadout background (Niche: the item in a lit niche, sealed sockets). Done: Blueprint (2026-11-28), Job icons, menus v3 (Codex, Runes, Quests, Jobs, Cache reel).
