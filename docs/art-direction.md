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
- File names: snake_case English; tools with their own name have no suffix (`tunneler.png`, `briseroc.png`, `starbreaker.png`, `worldheart.png`, `timberfall.png`…).

## Hoes (Farming, 2026-11-29)
- Template: vanilla 26.x `iron_hoe` (blade on top, collar where it wraps the stick, the stick tip above the collar, 45° handle). Its handle outline is `181818` (the pickaxe's is `281e0b`): the kit treats both as the darkest stick shade.
- Same ladder as the other tools. Rare sharpens the blade into a hooked tip; Epic deepens the blade one pixel up; Legendary puts its gold finial on the stick tip.
- **Every hoe still reads as a hoe** (Alfred, 2026-11-29): a special hoe is a better hoe, never another object. Bigger blades keep the vanilla head (blade on top, meeting the collar) and grow from it (`long_blade`): Reaper's Hoe = a longer blade whose tip hooks down; Scythe = the biggest blade, netherite back, dark handle; Harvest Moon = a pale-gold curved blade, star gem, wheat pommel; Verdant Heart = a leaf-green blade with a sprout, vines on the handle, a small heart pommel; Eden = the Harvest Moon hoe + leaf tips, vines, the small heart and a gold finial. Horn of Plenty = a ribbed gold horn spilling crops on the collar.
- Concepts and validation: Design canvas "Rune textures — Farming" (https://claude.ai/artifact/9GbiEQ2npTTMbXHtrVp4nx), validated by Alfred 2026-11-29.
- Gourd Cleaver (axe template): a square cleaver blade, pumpkin on top, melon rind below, a seed in the notch.
- Crop palettes (`palettes.py`, "crops & Farming") are hand-picked, not sampled: crop textures mix hues (a carrot has green leaves).

## Plain items (2026-11-29)
- Rune items that are not tools, armor or Finds live in `v3/items.py`.
- Everflow Bucket: the vanilla water bucket with a pale blue-ice rim, brighter water, a white glint and two extra highlights on the bucket (Epic, no gold).

## Armor lines (2026-12-19, design tickets #616, #620, #624, #628)
One generator per line in `tools/texture-gen/v3/` (`bulwark.py` holds the shared engine: `Face`, `paint`, ramps). Every UV island is two ASCII maps, MATERIAL | SHADE; a Rarity is a table "material -> ramp". Each Rarity = one equipment asset `rune:<line>_<rarity>` (64×32 layers `humanoid` + `humanoid_leggings`) + four 16×16 icons `<line>_<rarity>_<piece>`. `export_all.py armor` rebuilds only them.

| Line | Look | Material ladder (Common → Legendary) |
|---|---|---|
| Bulwark (tank) | heavy knight plate: great helm with open eye slits and a comb, diagonal pauldron rims, mail between plates, war belt, tassets, knee cops, pointed greaves | leather + iron kettle hat → iron → iron/gold (cross on the visor) → iron/diamond → netherite/iron with a coronet |
| Gale (movement) | cloth and leather, open hood, bare arms, baldric, torn hem, wrapped legs; wings on hood and boots from Rare | linen → ranger green + one feather → sky blue/gold, white wings → phantom/breeze → white/breeze, gold wings |
| Storm (damage) | open barbute with a spike, a lightning bolt across the cuirass, small serrated pauldrons, bare upper arms, jagged hems; horns from Rare | leather/copper → copper/iron → weathered copper → dark steel/lightning → black steel, white-hot lightning, gold studs |
| Verdant (survival) | bark helm under a leaf crown, bark breastplate with a vine, leaf pauldrons and skirt, a vine around the bare arm; antlers from Rare | bark + dull moss → leaves + red berries → dark bark, pink flowers → birch/gold flowers → birch in blossom, gold antlers |

- Helmets also paint the hat part of the texture (comb, visor, brim, coronet, wings, horns, leaf crown, antlers). Not checked in game yet.
- Open points: Storm legs read as horizontal stripes; Verdant Common, Uncommon and Rare look too alike; Storm reuses the Bulwark icon shapes (chestplate, leggings, boots), Verdant reuses the Gale ones.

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
| Jobs | Account banner with its XP bar, then one card per planned Job, 6 per page (`JobsMenu.PLANNED`, design order): a playable Job shows icon, level, XP bar, name; a Job not built yet is a grey locked card (padlock, grey icon `menu_locked_<job>`, name, tooltip "Not playable yet"); a spot past the last Job is the same grey card left blank (no name, icon or tooltip, 2026-12-21, Alfred) | banner 0–8; cards 3 × 2 from 9, 12, 15, 27, 30, 33; pages 48 / 50; Back 49 |
| Job page | opened by clicking a playable Job's card in Jobs (`JobPageMenu`, background `CODEX_JOB`): Job icon (slot 0), name, level, XP bar and the Job's ribbon; then 4 rows per page, **one per unlocked item** from `JobUnlocks.build` without Caches (level plaque, the item's icon, its name; rows of levels not reached yet are greyed). Hover = the item's own tooltip plus one line "Lv N · Click to see the recipe". Click = the recipe in a read-only vanilla crafting table window (`RecipeView`); Esc / E returns to the same page. | icon 0; rows 9 / 18 / 27 / 36 (item in the next slot); Back 45; Previous 52; Next 53 (D41-23) |
| Transmutation | opened by right-clicking a vanilla enchanting table (`visuals.transmutation`, background `TRANSMUTATION`, see "Transmutation menu"): 3 inputs, a Transmute button, 1 output. Click a Rune in your inventory = picked for the next input (only a list: nothing leaves the inventory until Transmute, so closing, quitting or a full inventory never loses a Rune); click an input = taken back. The button takes 1 of each pick and gives the result (dropped at your feet if the inventory is full); the result then shows in the output slot. Sneaking with an item keeps placing blocks. (D22, D23) | inputs 10, 20, 28; output 25; button 39–41 |
| Cache reel | a vault: the opened Cache drawn x2 on top, a reel of 9 slots under gold pointers where Runes of random Rarities spin (fast, then slowing) and stop on the best reward, with a near miss next to it; then the frame lights up in the colour of that best Rarity and the rewards show centred, with "Rewards" under it; a sound per Rarity (firework for Legendary) | reel 18–26 (centre 22) |

The layout constants live in `menus.py` (art) and the Java menus (`CodexMenus`, `RunesMenu`, `QuestsMenu`, `JobsMenu`): change both together. Concepts and final renders: Design canvas "Rune textures — Menus and Rarity icons" (https://claude.ai/artifact/1uAJAkpFQivpaveKqcnVzN).

## Runes (layered, 2026-11-22)
A Rune texture is never drawn whole: it is one `minecraft:item/generated` model with stacked layers, all 16×16 on the same canvas. Generator: `tools/texture-gen/v3/runes.py`; contact sheets on the Design canvas "Rune textures — Runes (layered)" (https://claude.ai/artifact/A7xpaMRtAFm31sr1MMZNzH).

| Layer | File | One per | Rule |
|---|---|---|---|
| 0 stone | `item/rune/base/<rarity>.png` | Rarity | Common stone · Uncommon stone + copper corners · Rare deepslate + gold corners + diamond setting · Epic obsidian + crying obsidian rim + netherite corners · Legendary netherite + gold frame and finial, **animated sparkles** (12 frames × 2 ticks, `.mcmeta`) |
| 1 logo | `item/rune/logo/<rune>.png` | Rune | 8×8 symbol in the centre (x4–11, y3–10) + 1px engraving shadow below-right |
| 2 socket | `item/rune/socket/<variant id>.png` | variant | only the Protections: the logo has an empty socket, this layer paints the material in |
| last numeral | `item/rune/rank/<n>[_max].png` | Rank | Roman numeral on the bottom strip, white with a dark edge; gold (`_max`) when Rank = Max Rank |

**How a Rune gets its look**
- **Stone = the Rune's Rarity**, never anything else. Same material ladder as the tools and armor.
- **Logo = what the Rune does**, one symbol per effect, readable at 16 px. Colour = the material of the thing it acts on (Efficiency yellow, Fortune emerald, Smelt flame, Veinminer diamond, wood Runes leaf green + log brown). Two colours max (primary + secondary ramp from `palettes.py`).
- **Variants share the logo.** The Protections (Fire, Blast, Projectile Protection, Feather Falling) differ only by the socket colour. A new variant is one line in `VARIANTS`.
- **Rank = numeral.** 3-pixel font (I, V, X). I → XX fit (XVIII is the widest); higher Ranks show XX. Max Rank I Runes (Silk Touch, Replant) show no numeral. Runes with no Max Rank (Deepstride, Canopy Stride) go I → XX, never gold.
- The logo area and the numeral strip stay clean on every stone: decoration (corners, frame, sparkles) stays on the rim or outside the stone.

**In the pack**: item definition `rune:<rune id>` (`efficiency`, `fire_protection`…) is a `range_dispatch` on `custom_model_data` `floats[0]` = the Rank; it picks model `rune:item/rune/<id>_<rank>`. Missing value = Rank I. The Max Rank (gold numeral) is baked from `RUNES` in `runes.py` (= the Job docs): if a Max Rank changes in config, change it there and re-export. The plugin sets the item model to the Rune id, and `visuals.itemrendering.RuneModelRenderer` writes the Rank into `custom_model_data` on every redraw (creation and Rank-up).

| Rune | Rarity | Max Rank | Logo |
|---|---|---|---|
| Efficiency | Common | V | lightning bolt |
| Unbreaking | Uncommon | IV | iron shield |
| Fortune | Uncommon | III | emerald four-leaf clover |
| Magnet | Uncommon | none (1 Rank) | red horseshoe magnet, iron tips |
| Ore Sense | Uncommon | III | cyan eye |
| Deepstride | Uncommon | — | cyan arrow pointing down |
| Leaf Fall | Uncommon | III | falling leaf |
| Orchard | Uncommon | III | apple |
| Canopy Stride | Uncommon | — | leather boot with a leaf |
| Smelt | Rare | II | flame |
| Cache Hunter | Rare | II | gold key |
| Ore Dash | Rare | III | breeze arrow with speed lines |
| Replant | Rare | I | sapling |
| Tree Dash | Rare | III | tree with speed lines |
| Blast Mine | Epic | III | red burst |
| Ore Bloom | Epic | V | pink flower on a stem |
| Silk Touch | Epic | I | spool of purple thread |
| Treefeller | Epic | III | falling tree |
| Boomerang | Epic | — | wooden boomerang |
| Great Blast | Legendary | III | big flame burst, white core |
| Veinminer | Legendary | III | diamond vein |
| Great Fell | Legendary | III | three trees |
| Vitality | Rare | V | red heart |
| Aegis | Rare | VII | yellow absorption heart (same shape as Vitality, gold instead of red) |
| Protections (logo `protection`) | Protection Common, the others Uncommon | III (Feather Falling V) | iron-rimmed shield with a socket: Fire Protection = flame, Blast Protection = redstone, Projectile Protection = flint, Feather Falling = breeze |
| Swiftness | Uncommon | V | double chevron in Swiftness-potion blue |
| Double Jump | Epic | — (Ranks above XX show XX) | two white up-chevrons over a breeze puff |
| Growth | Common | 150 (Ranks above XX show XX, gold at 150) | grey player, big green arrow up |
| Shrink | Common | IX | grey player (same as Growth), big red arrow down |
| Sweep | Epic | IV | iron blade arc over three wheat stalks |
| Bloom | Epic | III | a plant with bright green bone-meal particles |
| Harvest Wave | Legendary | III | wheat ear inside a blue ring, with a radius line to the ring |

- Farming sockets: the Affinity and Specialist crop sockets were removed in 1.1 (D3, D4).

## Runes: 1.1 logos (2026-12-16)
Six logos from the validated Design canvas: https://claude.ai/artifact/6E1ADY86Vh2drVrN1reBcr (tickets #644, #659).

| Rune | Logo |
|---|---|
| Zap | electric arc |
| Light Step | feather |
| Plow | hoe |
| Worm Form | worm |
| Ender Pocket | ender chest with a "+" |
| Life Sight | eye over a health bar |

- Zap and Worm Form had no own logo: Zap models had no logo layer, Worm Form used the Dig Dash logo. Both now use `logo/zap.png` and `logo/worm_form.png`.
- Grids live in `tools/texture-gen/v3/runes.py`.
- A logo can give **hand-picked colours** (a dict, with a `_shadow` key) instead of two material ramps.

## Allay Runes (2026-12-19, design ticket #676)
Validated Design canvas: https://claude.ai/artifact/MQRUQjqCHUrt6NUnpuQdjD (Alfred: "perfect"). Ported pixel for pixel into `tools/texture-gen/v3/runes.py`.

- **Own stone per Rarity:** `item/rune/base/allay_<rarity>.png` = the normal stone + `tell()` (Allay-blue wings on both sides, bigger with Rarity). Rare: the gem becomes an Allay crystal. Common / Uncommon: a small cyan inlay at the top centre. Legendary: animated like the normal one (same `.mcmeta`), gold-tipped wings.
- **Wiring:** a Rune with `RuneLook.ALLAY` uses `allay_<rarity>` as layer 0 (`runes.base_name`). Every Allay Rune module sets `.model(ID)`: its own item definition and one model per Rank.
- **9 logos** `logo/allay_<name>.png` (collector, guardian, prospector, miner, leaf_clearer, forester, digger, harvester, gardener): hand-picked colours (Allay blue ramp `c2f3ff` / `5fd0f2` / `2b8ec7` + the material colours), shadow `0a1420`. Grids live in `ALLAY_RUNES`.
- The canvas shows every logo on `allay_rare`; the pack uses each Rune's real Rarity (Collector and Guardian are Epic).
- Nothing on the canvas needed hand drawing: everything is generated.

## Combat & Archery (2026-12-20, batch 1)
Generator `tools/texture-gen/v3/weapons.py`; list in `docs/jobs/combat-archery.md`, "Textures". Canvas: https://claude.ai/artifact/GGPMHV82CUBN26T9q8WW5S
- **Swords**: the vanilla 26.x `iron_sword`, recoloured by part: blade (x − y ≥ −2), guard (vanilla `6b6b6b` / `969696`), grip (stick shades), pommel (bottom-left 3×3). Ladder: Common = oak guard + string lashing · Uncommon = iron guard and pommel, leather grip · Rare = gold guard + gem, sharp tip · Epic = blade one pixel wider, a fuller line, dark grip, netherite pommel · Legendary = gold pommel with a gem, flared guard tips.
- **Bows**: 4 textures each (`bow`, `bow_pulling_0..2`). Limbs (stick shades), grip (`6b6b6b` / `969696`), string (`444444`), tips (the limb ends). The nocked arrow stays vanilla. Ladder: Common = flint tips, string grip · Uncommon = iron tips, leather grip · Rare = gold tips and grip + gem · Epic = dark limbs + a band of a second material, netherite tips · Legendary = gold tips and filigree. Options: `curl` (recurve tips), `long` (longer tips), `scope` (brass scope + Echo Lens), `string` colour.
- **Wands** (`v3/wands.py`): one frame each (a wand fires a laser: no pull frames). Staff on the vanilla stick diagonal (3 px per row), crystal shard at the top right in the wand's laser colour. Ladder: Common = stick + blaze-rod collar, small quartz · Uncommon = spruce, leather wrap, iron collar · Rare = dark oak, gold setting with prongs + gem · Epic = obsidian, amethyst inlays, dark fork round the shard · Legendary = gold filigree spiral, gold star points, gem. Ghast Wand = blaze rod + ghast head holding a ghast tear; Sunfire (Fused) = blaze rod + gold, set ghast tear, fire feathers, flame shard.
- **Daggers** (batch 2, #822): their own shape, not a short sword (like mod daggers: Spartan Weaponry, Minecraft Dungeons). A straight double-edged blade, one pixel wider than a sword's and about two thirds as long, with a bright central ridge and a long sharp point; a crossguard bar in a contrasting material; a grip half as long as the blade; a pommel. Ladder: Common = one-edged flint knife lashed to a stick with string, no guard · Uncommon = plain iron guard · Rare = thick gold guard + gem, wrapped grip, gold pommel · Epic = netherite guard with tips swept to the blade, soul-wrapped grip, a second material on the ridge.
- **Polish of swords and daggers** (`v3/blades_polish.py`, 2026-12-22): stay close to the vanilla sword; a few pixels, never a new silhouette. **The outline always goes all the way round the tip** (without it the sword looks cut). One clean line down the middle of the blade, no dotted lines. Dark blades get a lit edge so they read in a grey slot.
- **Crossbows** (`v3/crossbows.py`, 2026-12-22): the 6 vanilla frames recoloured by part (limbs, stock, butt, stirrup, string). Iron = iron limbs, spruce stock · Repeater = netherite limbs, gold tips and butt, redstone magazine, 3 bolts when loaded · Siege = netherite limbs, obsidian stock, crying obsidian string and tips. The nocked arrow and the firework stay vanilla.
- **Combat Relics**: Wither Blade = black blade, purple wither line, wither skull guard with purple eyes, gold pommel · Warden's Fang = barbed deep-sculk dagger, soul-cyan ridge, Warden antennae on the guard tips, echo gem · Oblivion (Fused) = the Wither Blade with a purple and cyan line and the Warden antennae.
- **Rune logos**: Damage (red-guard sword), Attack Speed (sword + speed lines), Smite (zombie head), Bane of Arthropods (spider), Blade Orbit (sword on a ring), Turret (bow on a tripod), Multishot (three arrows), Laser (pink-white beam), Arrow Rain (falling arrows over the area edge), Wither (bone skull, purple drips), Allay Squire / Marksman / Medic (Allay + sword / bow / Instant Health potion). Batch 2: Infinity (gold infinity loop over an arrow), Sword Arrow (sword flying like an arrow, fletching on the pommel), Homing (arrow curving into a red target), Flying Sword (figure standing on a big flat sword). Fire Aspect (a sword blade in flames; not Smelt's lone flame).

## Agility Runes (2026-12-22)
Ten logos, validated by Alfred on the Design canvas https://claude.ai/artifact/QhKXDt87RGyP7E6eWPsayC. Rule for them: **the logo shows what the Rune does** (a small player in blue doing it, when possible).

| Rune | Rarity | Max Rank | Logo |
|---|---|---|---|
| Dash | Common | — | a player running, speed lines behind |
| Auto-step | Uncommon | 3 | an arrow going up grass steps |
| Charged Jump | Rare | — | a charge bar, a player going up |
| Ice Skater | Uncommon | — | a red ice skate on ice |
| Moon Jump | Rare | 9 | a player floating in a crescent moon |
| Ground Slam | Rare | — | a big arrow cracking the ground |
| Wall Climb | Legendary | 1 | a ladder: oak rails and rungs |
| Take-off | Common | — | a winged player, flames under the feet |
| Dive Bomb | Epic | — | the same player, head down into an explosion |
| Elytra | Legendary | 1 | the elytra wings |

- **Ice Skater is texture only:** Alfred dropped the Rune (2026-12-22). Its logo stays in the pack; do not build the Rune.
- Grids live in `tools/texture-gen/v3/runes.py` (`AGILITY`), with hand-picked colours. The player is brighter on the dark stones (Rare, Epic).
- Runes with no Max Rank show XX above Rank 20, like the others.

### Icarus and the wings (2026-12-22, design ticket #955)
Canvas: https://claude.ai/artifact/QhKXDt87RGyP7E6eWPsayC, board "Icarus and the wings". Generator: `tools/texture-gen/v3/icarus.py`, `export_all.py agility`.
- **Icarus** = the last form of the Legendary Gale Tunic: same white, breeze blue and gold. New: a gold harness crossed on the chest, two gold wing mounts on the back, white feathers on the shoulders and the hem with **sun-burnt amber tips**, a few drops of cream **wax**. No gem.
- **Icon** `item/icarus.png`: 6 frames, `frametime: 5`. A glint runs down the harness, a drop of wax falls from each wing.
- **Icarus wings** `entity/equipment/wings/icarus.png`: gold arm, white feathers, amber only on the outer feathers (closer to the sun).
- **Elytra Rune wings** `entity/equipment/wings/elytra_rune.png`: vanilla elytra outline, pale lilac skin (colours of the Rune logo), four ribs, a light edge. Neutral, so they fit the four armor lines.
- Vanilla elytra layout: only the outer face (36, 2) and the leading edge are painted.
- Equipment file `rune:icarus` has the chestplate only, because a `wings` layer also shows on the ground. The wings are in `<asset>_gliding` files (one per chestplate, `leather_gliding` for the vanilla look), worn only while gliding.

## Cursed Runes (2026-12-24, design tickets #1087 and #1072)
Validated Design canvas: https://claude.ai/artifact/EhePBeTQS9FiRDM24nvMXk. Generator: `tools/texture-gen/v3/cursed.py`; `export_all.py cursed` exports only these files. Design: `docs/cursed-runes.md`.

- **Cursed is its own tier, outside the five Rarities.** The five `RARITIES` of `runes.py` never have it. Only the gem strip of `icons.py` has it, as a sixth gem.
- **Stone** `base/cursed.png`: same tablet, black, four red cracks on the rim, **a light runs along each crack** (12 frames × 3 ticks). `base/allay_cursed.png`: the same with the big Allay wings. The logo area and the Rank strip stay clean.
- **Name colour:** `#E8323C`. A darker red is hard to read on a tooltip.
- **Gem** `\ue005` in `rune:glyphs`: a gem split in two, right after Legendary.
- **Cache** `rune_cache_cursed`: the same coffer as the others, black with dark red bands. No chain, no lock. The red seal beats, embers rise around it (12 frames × 3 ticks).
- **Opening menu** (`rune:menus`): `reel_glow_cursed` = `\ue165`, `reel_cache_cursed` = `\ue16e`.
- **Logos: one object, readable in one second at inventory size.** Hand-picked colours.

| Rune | Stone | Max Rank | Logo |
|---|---|---|---|
| Glass | Cursed | 3 | pale blue glass heart with a crack |
| Rooted | Cursed | 3 | boot with green roots under it |
| Blood Price | Cursed | 1 | drop of blood |
| Vampire | Cursed | 4 | two white fangs, red tips |
| Greed | Cursed | 3 | two stacks of gold coins |
| Feral Allay (`allay_feral`) | Cursed (Allay) | 3 | Allay head, red eyes, teeth |
| Shotgun | Cursed | 3 | pink beams bursting from one point |
| Barrage | Cursed | 3 | three red arrows, flying diagonally (Multishot's stand upright) |
| Heavy Hand | Cursed | 3 | stone fist |
| Colossus | Cursed | 3 | head of a stone giant, orange eyes |
| Overdrive | Cursed | 3 | pickaxe with a red-hot head |
| Gambler | Cursed | 3 | white die |
| Berserk | Cursed | 3 | angry red eyes and teeth |
| Necromancer | Cursed | 3 | skull, blue flames in the eyes |
| Veinstrike | Legendary | 3 | sword with a gold zigzag on the blade |
| Quicksand | Epic | 4 | sand spiral |
| Echo | Legendary | 1 | amethyst dot with two waves |

- **Quicksand is texture only:** Alfred dropped the Rune (2026-12-24). Its logo stays in the pack; do not build the Rune.

## Rune Cache and Rune Codex (2026-11-22)
- **Rune Cache** `rune_cache_<rarity>`: a sealed coffer (`caches.py`). Body wood + metal bands + a seal in the **Rarity's name colour** (white, green, aqua, magenta, gold): Common oak + cobblestone · Uncommon spruce + copper · Rare dark oak + gold · Epic obsidian + crying obsidian · Legendary netherite + gold, same animated sparkles as the Legendary stone.
- **Rune Codex** `rune_codex`: the vanilla 26.1 book, indigo leather, gold corners, a glowing cyan rune on the cover.

## Codex Job page and the "?" button (2026-12-19, design ticket #689)
Validated canvas (the reference, match it pixel for pixel): https://claude.ai/artifact/BcnyYYX9yF5bjXQhm1MfaB. Generator: `codex_job()`, `ribbon()` and `help_bookmark()` in `tools/texture-gen/v3/menus.py`.
- **Job page** `gui/menu/codex_job.png` (background glyph `` of `rune:menus`): an open Codex page, parchment on indigo cover with gold corners. Header = Job icon in a gold frame, name line, Job XP groove. Then 4 unlock rows (card + gold-topped level plaque + cut-out item slot + name line) and Back.
- **Ribbon** `gui/menu/codex_job_ribbon_<job>.png` (mining, woodcutting, excavation, farming, combat, archery, agility, fishing): live 12×30 bookmark per Job (``..``), at x 155, y 3. Colours in `JOB_COLOURS`. A new Job = one line there.
- **"?" button**: the `codex` background now has a red ribbon, wax seal and gold "?" at slot 4 (x 79..96, y 17..34). Click = closes the menu and sends a clickable chat link "Open the Rune wiki" to rune-minecraft.com (invisible `Button` on slot 4, `CodexMenus.HELP_SLOT`) (D41-32). No other pixel of `codex.png` changed: today's slots work as before.
- **Slots of the Job page:** Job icon **0** · row plaques **9, 18, 27, 36** · row items **10, 19, 28, 37** (cut out) · Back **45** · Previous **52** · Next **53** (live arrows).
- **Live text:** Job name (28, 8) · level small (28, 19) · XP bar fill (29, 28) width 117 · level tag centred in the plaque (x 16, y row+5) · row name (46, row+5) width 118.
- **Recipe** (Alfred, 2026-12-19, #690): no drawn grid and no glyphs. Hover a row = the item's real tooltip + "Lv N · Click to see the recipe". Click = `RecipeView`, a vanilla crafting table window (`InventoryType.WORKBENCH`, a `Menu`, so every click is cancelled) with the real items; closing it reopens the Job page (`RecipeViewListener`). Clicking an ingredient that has a Rune recipe (`RecipeBook.forResult`, any Job Level) opens that recipe in a new `RecipeView` whose parent is the current one: the parents are the back stack, so Esc goes back one step. Such ingredients get the tooltip line "Click to see the recipe"; vanilla ingredients do nothing.

## Transmutation menu (2026-12-20, design ticket #662)
Validated canvas (the reference, match it pixel for pixel): https://claude.ai/artifact/NuVBK4jF9XAGCjMMYWFf95. Generator: `tools/texture-gen/v3/transmutation.py` (imports `menus.py`; registered in `BACKGROUNDS` and `images()`).
- **Look:** an enchanting table room. Obsidian floor, red cloth with cyan corner diamonds, a floating open book, purple glyph streams from the 3 inputs into the book and from the book to the output.
- **Background** `gui/menu/transmutation.png` (glyph `` of `rune:menus`), 176×222. **Live image** `gui/menu/transmutation_glow.png` (58×22, glyph ``) at (59, 87) when the 3 inputs are valid.
- **Slots:** inputs **10, 20, 28** (cut out, amethyst sockets) · output **25** (cut out, gold ring) · Transmute button **39, 40, 41** (drawn plaque, 3 invisible items carry the click) · row 5 = hint plaque, live text only, no slot.
- **Live text:** title centred at y 6 · button label centred in the plaque (y 95) · hint small text centred at y 114.
- **Input:** click a Rune in the inventory → first empty input; click an input → the Rune goes back.
- No baked words: text is live, in the player's language.

## Rarity icons (2026-11-23)
One 7×7 gem per Rarity, in the Rarity's name colour, in the `rune:glyphs` font (`\ue000` Common … `\ue004` Legendary; bitmap height 8, ascent 7 like vanilla text). The shape grows with Rarity: Common pebble · Uncommon rhombus · Rare cut gem · Epic crystal cluster · Legendary crown. A sixth icon, `\ue005`, is the **Cursed** gem (a gem split in two): Cursed is outside the five Rarities (see "Cursed Runes"). Generator: `tools/texture-gen/v3/icons.py`. In code: `Glyphs.rarity(rarity)` (always white, or the text colour tints it) and `Text.rarityLine(rarity)` = icon + space + name, used for the Rarity line of every item and the Quest Tier.

## Job icons (2026-11-28)
One 8×8 mini vanilla tool per Job in the `rune:glyphs` font, next to the Rarity icons (`\ue010` Mining = iron pickaxe, `\ue011` Woodcutting = iron axe; bitmap height 8, ascent 7). Drawn from `iron_pickaxe` / `iron_axe` shrunk to 8×8: same 45° handle in vanilla stick brown, iron head (pickaxe: arc with the long prong down the right; axe: wedge blade on the upper-left of the handle's top). Generator: `JOB_SHAPES` in `tools/texture-gen/v3/icons.py`. In code: `Glyphs.withJobIcon(jobId, text)` = icon + space + text, used on the Job XP action bar and the Job level-up subtitle. A Job with no icon yet shows its text alone; a new Job = one line in `JOB_SHAPES` and one in `Glyphs.JOBS`. Concepts: Design canvas "Rune — Gear loadout & icônes de Jobs" (https://claude.ai/artifact/AkfAwgEqUTW4SbcvGaWeLX).
- Farming icon (``): a mini iron hoe (flat blade hooking down on the left, same 45° handle as the other Job icons).
- Combat icon (`\ue016`): a mini iron sword, blade to the upper right, guard across the handle. Archery icon (`\ue017`): a mini bow, iron grip, string on the diagonal (2026-12-22).

## Blueprint (2026-11-28)
A Blueprint is never drawn by hand: it is the paper plus an ink drawing of the item it unlocks, so a new craftable Legendary gets its Blueprint with no new art. One `minecraft:item/generated` model, two 16×16 layers. Generator: `tools/texture-gen/v3/blueprints.py`.

| Layer | File | One per | Rule |
|---|---|---|---|
| 0 paper | `item/blueprint/paper.png` | — | parchment sheet (Quests menu parchment ramp), dark edge, curled bottom-right corner, gold wax seal bottom-left (gold for every Rarity: the name and the Rarity line show the Rarity) |
| 1 ink | `item/blueprint/ink/<id>.png` | Blueprint | built from the item's own exported texture: its outline (pixels next to transparency) = dark ink, its darker pixels (below 80% of its median brightness) = light ink, the rest = bare paper. Ink = Codex indigo. Never drawn over the seal or the curl |

- Paper everywhere + ink only: a Blueprint never looks like the item itself, even in a full inventory, and the drawing keeps the item's exact silhouette, so you know which Legendary it unlocks.
- Outline + one shading tone only: full shading muddies at 16 px.
- **In the pack**: item definition `rune:blueprint` is a `select` on `custom_model_data` `strings[0]` = the Blueprint id; it picks model `rune:item/blueprint/<id>` (paper + ink). Any other id (e.g. `test_blueprint`) shows the plain paper (`rune:item/blueprint`). In the plugin, `BlueprintModelRenderer` writes the Blueprint id on every redraw.
- **A new Blueprint**: its item texture must exist; add its id to `BLUEPRINTS` in `blueprints.py`, run `python3 tools/texture-gen/export_all.py blueprints` (only the Blueprints, no vanilla assets needed). `BlueprintModelsTest` fails if a drawing's model or ink is missing.
- Drawn: Briseroc, Elder Axe, Telluric Spade, Eldorado Shovel, Horn of Plenty, Kingsblade, Skypiercer, Starfall Wand and the 18 craftable fishing rods. The armor Blueprints were removed in 1.1 (D6).

## Excavation (2026-11-29)
All textures of the Excavation Job, same rules as Mining and Woodcutting. Generators: `v3/tools.py` (shovels), `v3/finds.py` (Finds), `v3/runes.py`, `v3/blueprints.py`, `v3/icons.py`.

- **Shovels**: `minecraft:item/handheld`, built on the vanilla iron shovel (blade top right, 45° handle). Rune shovels + the Copper shovel in its 4 oxidation stages (`copper`, `exposed`, `weathered`, `oxidized`) and 4 waxed copies.
- **Finds**: 9 items, `minecraft:item/generated`, one 16×16 PNG each (amber, ancient bone, crystallized soul, fossil, frost crystal, fulgurite, raw nugget, seashell, truffle). Palettes sampled from vanilla textures (`resin_clump`, `bone`, `soul_sand`, `nautilus_shell`...).
- **Runes**: 4 logos (`dig_dash`, `great_dig`, `prospector`, `tunnel`). Affinity sockets: Beach, Desert, Soul Sand Valley and **Frozen Peaks** (`affinity_frozen_peaks`, packed ice: the Frozen Peaks Place, not the existing `mountains` socket). The Specialist sockets were removed in 1.1 (D4).
- **Blueprints**: 2, generated by `blueprints.py` from the item textures (Telluric Spade, Eldorado Shovel).
- **Job icons**: `` Excavation = iron shovel (blade upper right), `` Agility = iron boot with a feather (8×8, same ramp as the pickaxe and axe). Agility also has a locked menu icon (`menu_locked_agility`).

## Fishing (2026-12-22, design tickets #940–#943)
All textures of the Fishing Job, from the Design canvas https://claude.ai/artifact/2Db5HJzTN3QNvFsXEUAAaR (validated by Alfred). `export_all.py fishing` rebuilds only them. The ids below are the ids to use. No item or Rune uses them yet, except `test_fishing_rod` (look of `reed_rod`).

| What | Ids | Generator | Model |
|---|---|---|---|
| New fish, raw and cooked | `tuna`, `flying_fish`, `sailfish`, `glowfin`, `crystal_blindfish`, `mosscarp`, `magma_fish`, `ghostray`, `bone_pike` + `cooked_<id>` | `v3/fish.py` (raw and cooked share one pixel map) | `generated` |
| Cooked vanilla fish | `cooked_tropical_fish`, `cooked_pufferfish` (raw stays vanilla) | `v3/fish.py` | `generated` |
| Finds and junk | `black_pearl`, `glowing_scale`, `ember_scale`, `golden_hook`, `old_boot` | `v3/fishing_items.py` | `generated` |
| Swift rods | `reed_rod`, `minnow_rod`, `kingfisher_rod`, `stormreel_rod` | `v3/rods.py` | rod |
| Lucky, Bountiful, Magma rods | 12 ids (`docs/jobs/fishing.md`, "Rods") | `v3/rods_other.py` | rod |
| Legendary rods and Relic | `tidecaller`, `worldfisher`, `leviathan` | `v3/rods_top.py` | rod |

- **Rod model** (like the vanilla fishing rod): `<id>.png` = line in, `<id>_cast.png` = line out, both `minecraft:item/handheld_rod`. Item definition `rune:<id>` is a `condition` on `minecraft:fishing_rod/cast`.
- **Leviathan animation:** both textures are 6-frame strips, `frametime: 5`, `interpolate: false`. The eye dims then glows, a light runs up the scales from tail to head. Its held particles come with the Relic.
- **Rune logos** (`v3/runes.py`, `FISHING_RUNES`): Frequent Spots (blue fish + green "+"), Lasting Spots (hourglass full of water), Lava Fishing (rod with its hook over lava): from the canvas. Lure (red and white float) and Luck of the Sea (gold glint over waves): generated, small decision.
- **Job icon:** `` = vanilla fishing rod shrunk to 8×8 (rod on the same diagonal, line, hook). `Glyphs.JOBS` gets its line with the Job registration.
- **Blueprints:** the 18 craftable rods have their ink drawing (`blueprints.py`). Leviathan has none (never crafted).

## Relic animations (2026-11-30)
Every Relic and Fused Relic has an **animated texture** and **particles while held**.

**Texture.** Vanilla animation: a vertical strip of 16×16 frames + a `.mcmeta` next to the PNG.
- Frame 0 = the still texture. 6 frames, `frametime: 5` (30-tick loop), `interpolate: false`.
- Only the motif moves: a few pixels dim, blend or drift. Same rules as every item: 16×16, no anti-aliasing, no glow, vanilla palettes.
- Made by `tools/texture-gen/v3/relic_animations.py` (one function per Relic, list `RELICS`); `export_all.py` writes the strip + `.mcmeta`.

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
| Wither Blade | A purple pulse climbs the wither line, the skull's eyes glow |
| Warden's Fang | The soul ridge beats like the Warden's heart, the antennae answer |
| Oblivion | Both: the pulse climbs, the eyes glow, the antennae beat |
| Phoenix Bow | Flames run along the bow in a wave (idle and each pulling frame) |
| Ghast Wand | The ghast tear glows and fades, the tentacles sway |
| Sunfire (Fused) | A wave of heat climbs the flame shard, the feather tips flicker, an ember rises (`wands.sunfire_frames`) |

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

## Repair Kit, Mending and Renewal (2026-12-16, design ticket #700)
Canvas (validated by Alfred): https://claude.ai/artifact/PQaFRec2DMzDWgVV5gmtuG
- **Repair Kit:** plain 16×16 item, a toolbox with an amber plate and a teal spark. Grid in `v3/items.py` (`repair_kit`).
- **Mending** (Rare): grey anvil with a green sparkle. **Renewal** (Rare): cyan ring around a gold hourglass.
- Both logos are 8×8 at x4..11 / y3..10 with a 1 px shadow below-right, like every Rune logo. **Their colours are exact hex values** (`CUSTOM_LOGOS` in `v3/runes.py`), not a material ramp: the canvas wins.
- Same stone per Rarity, same Rank numerals as every other Rune.

## God Emperor of Sand (shovel Relic, 2026-12-16)
Texture of the shovel Relic (the item itself comes with its own ticket). Canvas validated by Alfred: https://claude.ai/artifact/FMA3MqX7uYPg2hcuPp3ap7 (design ticket #653).

- File: `god_emperor_of_sand.png`, `minecraft:item/handheld`, built on the vanilla 26.1 `iron_shovel` (same outline, 45° handle).
- Blade → sand ramp (4 shades). Handle → worm segments (a dark ring every 3 px along the diagonal). Dark outline `2a1a0e`.
- Motif: round sandworm mouth on the blade (teeth ring, dark spice throat), orange spice collar and pommel. Still reads as a shovel.
- Animation: 6 frames, `frametime: 5`, `interpolate: false`. One spice-orange glint pixel runs around the mouth.
- Made by `tools/texture-gen/v3/god_emperor.py` (own module, hooked in `export_all.py`; the glint animation is not in `RELICS`).
- Particles and Trait: with the Relic ticket.

## Tooling
- **Pin the npm `minecraft-assets` version** (palettes are sampled from it): another version re-colours ~56 existing PNGs on export. Open: the version giving 0 drift on `main` is not pinned yet (no `package.json` in `tools/texture-gen`).
- Generator: `tools/texture-gen/` (Python + Pillow, see its README). A colour change is a one-line edit; `export_all.py` rebuilds every PNG and pack file.
- Open points: real poplar palette (no poplar texture in 26.1, colours invented); some Relic loose pixels (hanging moss / roots) to check in game.
- Next batches: Gear Loadout background (Niche: the item in a lit niche, sealed sockets). Done: Blueprint (2026-11-28), Job icons, menus v3 (Codex, Runes, Quests, Jobs, Cache reel).
