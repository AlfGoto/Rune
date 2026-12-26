# Rune — Domain Glossary

An RPG layer for Minecraft: players level Jobs by playing, and customise themselves and their gear with Runes.

## Progression

**Test content** — A Rune, item, recipe or Blueprint whose id starts with `test_`. Only debug commands give it. Loot pools, the Cache reel and the recipe book skip it. One rule: `TestContent.isTest(id)`.

**Job** — A line of activity that earns Job XP from specific in-game actions. There are 10: Mining, Excavation, Woodcutting, Farming, Ranching, Fishing, Combat, Archery, Alchemy, Agility.

**Combat** — The melee Job: kills with a sword-like weapon (sword, dagger, axe, trident; the weapon decides). Kill XP grows with the Danger Level where the mob died. Details in `docs/jobs/combat-archery.md`.
_Avoid_: Sword job, Swordsmanship

**Archery** — The ranged Job: kills with a bow-like weapon (bow, crossbow, wand). Kill XP grows with the Danger Level where the mob died. Details in `docs/jobs/combat-archery.md`.
_Avoid_: Bow job

**Mining** — The Job for natural pickaxe blocks (stone-family blocks and ores), whatever tool breaks them.

**Excavation** (FR: Excavation) — The Job for every natural block a shovel mines (dirt, sand, gravel, clay, snow, soul sand, mud…), plus archaeology (brushing) as a small bonus that nothing requires. Finds supply its crafting ingredients.

**Find** (FR: Trouvaille) — A rare custom item that can drop from a Job Action, in any Job (1.1: was Excavation-only). Each Find comes from certain blocks or places (e.g. amber from jungle dirt, a Golden Sapling from leaves). Each Job sets how common its Finds are: Excavation Finds are frequent and are the ingredients of its gear; other Jobs' Finds are rare and gate the high tiers of armor and gear. A Find gives no Cache roll. Each Job can give bonus Job XP for its Finds, by Rarity (D11): Excavation's is on (other Jobs: none); the block always gives its normal XP. It drops with a sound and a particle so the player notices it.

**Agility** (FR: Parcours) — The Job for moving around the world: walking, sprinting, jumping, climbing, swimming, boats, elytra and mounts. XP comes from distance actually travelled, with diminishing returns inside a small area; minecarts and being carried or pushed give nothing. It has no tool and no armor of its own: it gives movement Runes for the player and for armor. Details in `docs/jobs/agility.md`.
_Avoid_: Parkour, Travel, Traversal

**Speed bonus** — Every modifier that raises the movement speed (Swiftness, Gale, a Speed potion, a dagger in hand). Sprinting and slowdowns never count. It also makes gliding faster by the same %. Details in `docs/jobs/agility/faster-gliding.md`.

**Farming** (FR: Agriculture) — The Job for harvesting crops at full growth, by hand or with any tool. Crops are the one exception to the placed-block rule: a crop counts when it grew, not when it was planted. XP follows how long the crop takes to grow. Cooking is not part of it. Its gear is the Rune Hoe line and the Gourd Cleaver (a pumpkin and melon axe). Hoes also mine the vanilla hoe blocks (hay bales, leaves, wart blocks…), so speed effects work on them (Affinity on a hoe gives +1 drop chance, not speed). Details in `docs/jobs/farming.md`.
_Avoid_: Gardening

**Harvest** — The Farming Job Action: breaking a crop at its last growth stage (or right-clicking a berry bush or glow berries). Breaking a crop early gives nothing. Plants that grow in a stack (sugar cane, cactus, bamboo, kelp) give XP for every block that grew; when the player breaks one, the blocks above it fall and each gives its own XP. Bone meal and instant growth effects give ×0.25 XP.

**Cascade** — When a player breaks a sugar cane, cactus, bamboo or kelp block, the blocks above it are broken as the player, top down. Each gives full XP, a Cache roll and a Mastery count. Sneaking stops it. Piston, water, TNT and villager breaks are not player breaks and give nothing.

**Fishing** (FR: Pêche) — The Job for fishing with a rod, in water or lava. A peaceful support Job: it supplies Runes to every other Job. Its rods come only from fished Blueprints, never from Job Levels. Details in `docs/jobs/fishing.md`.

**Fishing Spot** (FR: Coin de pêche) — A small area of water or lava, shown by particles, where players can fish. Nothing can be fished outside one. Spots appear and disappear over time, and every player shares them. New ones only appear around a player holding a fishing rod or a Trident.
_Avoid_: fishing zone, fishing hole

**Extra catch** (FR: Prise en plus) — A 2nd or 3rd item from one reel-in, given by a rod Trait or a Rune. Each one is a full catch, with its own loot roll, XP, Quest progress and Mastery. 3 catches at most per reel-in.

**Golden Spot** (FR: Coin doré) — A Fishing Spot turned gold for a short time by the Leviathan Relic: everyone who fishes there gets faster bites and much better odds.

**Spot Rune** (FR: Rune de coin de pêche) — A Rune on a fishing rod that changes the Fishing Spots around the player while the rod is in the main hand: Frequent Spots (more spots at the same time), Lasting Spots (they stay longer). The best value of the players nearby counts; values never add up between players.

**Fish Size** (FR: Taille) — How big a fished fish is: Small, Medium, Big, Huge or Giant. The size is the fish's Rarity (Common → Legendary): bigger is rarer. Fish of the same kind and size stack.
_Avoid_: centimetres, weight

**Woodcutting** — The Job for natural axe blocks (logs, wood, Nether stems, giant mushroom blocks, mangrove roots, structure planks…) plus leaves, whatever tool breaks them. Axe blocks that are crops (pumpkins, melons, cocoa, bamboo) belong to Farming; bee nests and beehives belong to Ranching.
_Avoid_: Foraging, Lumberjack

**Felled Tree** — A tree counts as felled when the player breaks the last natural log of its trunk: the logs of the same wood type connected to the one they broke. Cutting only the top of a tree does not fell it. Effects that say "per tree" (replanting, tree Quests) count Felled Trees (except Reforestation: it counts trees grown from saplings).

**Custom Block** (FR: Bloc custom) — A block that is not in vanilla, shown as a vanilla block in disguise (ADR 0006). A solid one (tungsten ore) is a note block on a reserved note (20–24) with its own texture; a Custom crop (golden carrot) is a vanilla crop with a tag, seen by its sparkles. It has its own Job XP, drops and mining time, and solids can generate in new chunks. Limits: a solid sounds like a note block (wood), and only 5 solids fit (notes 20–24).

**Job Action** — An in-game action that grants Job XP to exactly one Job (e.g. breaking a diamond ore → Mining). Different actions grant different amounts (diamond ≫ stone). For blocks, the block decides the Job, not the tool (wood broken with a pickaxe → Woodcutting). For kills, the weapon decides (bow kill → Archery, sword kill → Combat). A block only counts when the player breaks it themselves (with a tool, a tool's effect, or by hand) — not by TNT or creepers. Blocks placed by a player, and blocks created by fluids (cobblestone/basalt generators), never give Job XP, in any Job; obsidian is the exception, and Farming crops are the other (a crop counts when it grew, not when it was planted). Blocks that give no Job XP also get no multiplied drops (Fortune, Smelt, Triple…), no Find and no Cache roll.

**Job XP** — Points earned in a single Job. Not to be confused with vanilla XP.

**Job Level** — A Job's level, derived from its Job XP. No design cap (technical cap: 10 000); unlocks get rarer at high levels. Job Levels give recipes and Rune Caches, never passive stats. Job Levels never give a Blueprint (removed, issue #797).

**Account XP** — A separate pool fed by every Job XP gain, multiplied by that Job's **Account Rate** (harder Jobs feed it faster).

**Account Level** — Level derived from Account XP. Sets Rune Capacity up to a cap.

**Vanilla XP** — Minecraft's own green experience bar. Not used for Job progression. Spent on repairing Rune gear (a small fixed cost per Repair Kit at the anvil; the Mending Rune also turns picked-up XP into durability) and some Evolutions. Vanilla enchanting does not exist in Rune.

## Runes

**Rune** — A physical item that grants an effect when installed. A Rune that copies a vanilla enchantment has exactly the vanilla name (Efficiency, Unbreaking, Feather Falling…). Has a Rarity, a Rank, a Capacity Cost, and a list of compatible places (player, tool types, armor pieces). In code, each compatible place is a `Fit`. Runes that share an effect but differ in a parameter (e.g. Fire Protection vs Blast Protection, both Armor Runes) are different Runes.
_Avoid_: enchantment (for a Rune); invented names for vanilla effects (Sturdy, Haste, Resistance: Fall)

**Effect** — "When a Trigger fires, if its Conditions pass, do an action." Registered by id. It holds no numbers: a Rune or a Trait binds it to a base value and a growth per Rank. Runes and Traits are both built on Effects.

**Effect preset** — The look and sound of one Effect, played by Visuals when `EffectUsedEvent` fires. One preset per effect id, one burst per use (never one particle per block). Code: `visuals.feedback.EffectPresets`.

**Trigger** — The game event an Effect listens to (block break, click…). It also tells which player the event is about.

**Condition** — A check an Effect makes after its Trigger fires. All Conditions must pass, or the action does not run. A Condition can read the event, the player, the Rank and the value.

**Allay** — A companion that follows a player while at least one of their Allay Runes is active (installed on the player, on worn armor or on a tool in the hotbar or offhand). One Allay per player; it does the effects of all their active Allay Runes, stays within 10 blocks except while doing an action, follows across dimensions, and can never be duplicated or killed for loot (1.1).

**Allay action** — One trip of the Allay: it flies to a spot, does its action there, flies back. A late Allay ends the trip with no action. Done by `AllayService.send`.

**Allay Rune** — A Rune whose effect is done by the Allay (e.g. Allay Collector, Allay Miner). Every Allay Rune name starts with "Allay" (exception: Feral Allay, a Cursed Rune). Fits the player, armor or a tool depending on the Rune. Must be strong and visible, never a small passive boost. Has its own Rune look.

**Weapon family** — Sword-like weapons (sword, dagger, axe, trident; Combat) and bow-like weapons (bow, crossbow, wand; Archery). A Rune that fits one weapon of a family fits all of them (exception: Shotgun fits wands only).

**Attack Speed** (FR: Vitesse d'attaque) — How many full-power actions a weapon makes per second: fully drawn shots (bow, crossbow), shots (wand, laser), fully charged hits (sword, dagger, axe, trident). Can be below or above 1. Also the name of the Rune that raises it by a %.

**Dagger** (FR: Dague) — A sword-like weapon (Combat): twice the sword's Attack Speed for 45% of its damage, and faster move speed while held.

**Wand** (FR: Baguette) — A bow-like weapon (Archery) that fires a laser by default, in the colour of its Rarity, and looks like a mage staff. The Laser Rune does nothing on it.
_Avoid_: magic bow, staff

**Trident** — The one trident of Rune: a Rare sword-like weapon (Combat) that is also thrown and always comes back (Loyalty built in). Every trident a player gets is this one. Details in `docs/jobs/combat-archery/trident.md`.

**Turret** (FR: Tourelle) — An Active Rune for both weapon families: it places a copy of the weapon on the ground where the player looks (or at their feet). A bow turret shoots, a sword turret damages the area around it. The player keeps the weapon in hand; firing the Rune again removes the turret. Rank = how long it stays.
_Avoid_: planted weapon

**Infinity** — A Rare Rune on a bow or crossbow: +25% chance per Rank that a shot does not use its arrow (Rank 4 = never). The chance adds to the built-in Infinity of the bow line, capped at 100%. Does nothing on a laser.
_Avoid_: free arrows

**Sword Arrow** (postponed, do not build) — A Legendary Rune on a sword-like weapon: the player's bow or crossbow shoots that sword instead of the arrow. It hits with the sword's effects and drops where it lands (the bow's Infinity chance keeps it in the inventory). Never with a laser.

**Homing** — A Legendary Rune for bow-like weapons: every projectile (arrows, firework rockets of a Rune crossbow, Multishot extras, sword arrows) bends to hit a hostile mob. A laser beam bends too.
_Avoid_: auto target, aimbot

**Flying Sword** — A Legendary Active Rune on a sword-like weapon: the player flies standing on a big copy of the sword. When the flight ends the sword stays parked in the air (solid, players can stand on it) until its owner clicks it to take it back.

**Weapon copy** — Anything that acts with a weapon in place of the player: a Turret, the Allay of Allay Squire or Allay Marksman, a Boomerang throw, an Arrow Rain, Blade Orbit swords. It carries every effect of its weapon (Runes and Trait), as if the player used it: Multishot on a bow turret shoots several different mobs; Blade Orbit also circles a sword turret and the Allay Squire.

**Wither** (Rune) — A Legendary Rune for both weapon families: each hit makes the mob take 50% of that hit's damage again over 10 s. Each hit adds its own, so they stack. Not the vanilla Wither status effect, not the Wither boss.
_Avoid_: Bleed

**Fire Aspect** (Rune, FR: Aura de feu) — An Uncommon Rune for both weapon families: a hit lights the mob for 4 s, 1 fire damage per second per Rank. A new hit restarts the fire; fires never stack. Not Smelt. The Blaze Sword has Rank 1 built in (its Trait).

**Player Rune** — A Rune installed on the player. Usually passive (e.g. Swiftness, Growth, Shrink); a movement Rune such as Dash can be active, with its own button (see Dash). Kept on death. Every Player Rune is player-only: it fits `PLAYER` and never goes in armor (see `docs/player-runes.md`).

**Armor Rune** — A Rune installed in a piece of Rune Armor. Usually passive; a movement Rune can be active, with its own button (e.g. Ground Slam: sneak in the air). Only Runes whose Fits name that armor piece can go here; Player Runes (`PLAYER`) never do. Travels with the armor. Examples: Fire, Blast and Projectile Protection (every piece), Feather Falling (boots only).

**Dash** (FR: Ruée) — An Agility Player Rune: a burst of speed on foot (double-tap a direction), a rocket boost while gliding, a turbo in a boat, a push on a mount. Several sources make one longer Dash, never a second one. Tree Dash, Ore Dash and Dig Dash are different Runes (Tool Runes that go to a block).

**Steered Mount** (FR: Monture dirigée) — The mount a player controls: they are its first rider, and it is saddled or harnessed (a pig or strider also needs its stick in hand). It earns Agility XP, and the rider's movement Runes act on it. A boat or a minecart is not one, and a passenger steers nothing.

**Elytra** (Rune) — A Legendary chestplate Rune: the chestplate becomes wings and keeps its armor. A vanilla elytra is still a normal item, with no Runes.
_Avoid_: Rune Elytra (dropped gear line)

**Tool Rune** — A Rune installed in a Rune Tool. Passive or Active. Travels with the tool.

**Active Rune** — A Rune the player triggers, which then usually goes on cooldown. On a tool: a right-click (air or block) with that tool. On the player or armor (Agility Runes): each Rune has its own button.

**Active Rune right-click** — Every Active Rune on a Rune Tool fires on the same right-click, in air or on a block, in any Rune slot. There are no Active Slots. Each Rune has its own cooldown; one that is recharging is skipped, the others still fire. Left-click triggers nothing. Not fired on interactable blocks or with a usable off-hand item (a crossbow's rockets don't count: they are its ammo). Sneaking = plain tool: while sneaking, right-click fires no skill and vanilla comes back (Shift + right-click strips, paths, tills); without Shift a tool with an active skill never does those. **Bow-like weapons** (bow, crossbow, wand), the **trident** and **fishing rods**: right-click is already their use, so their Active Runes fire with **sneak + right-click** (right-click alone shoots, throws or casts), the one exception to "sneaking = plain tool". A trident with an Active Rune does not throw on sneak + right-click. The shield has no Active Runes for now.

**Rarity** — Tier shared by Runes, Rune Tools, Rune Armor, Rune Caches and Quests (as Quest Tier): Common, Uncommon, Rare, Epic, Legendary. Legendary is reserved for game-changing effects (e.g. Veinminer). On a Rune Cache, Rarity does not guarantee the Rarity of its contents (see Rune Cache).

**Cursed** (FR: Maudit) — Its own tier, **outside the five Rarities**, in dark red. Only Cursed Runes and the Cursed Cache are Cursed: never a Quest Tier, gear or a normal Rune Cache. A Cursed Rune only comes from a **Cursed Cache** (one Cursed Rune, Rank 1, nothing else), never from another Cache, fishing, a Quest or Transmutation, and can't be put in a Transmutation. Capacity Cost 2 at every Rank; three identical ones rank up as usual.
_Avoid_: sixth Rarity, a Rarity above Legendary

**Rank** — A Rune's upgrade level. Three identical Runes of rank N combine at a smithing table into one of rank N+1. Each Rune has its own **Max Rank**, set by what makes sense for its effect; a Rune can also have no Max Rank (e.g. Deepstride), since each Rank needs three Runes of the Rank below. A Rune's value is a **base value** plus a **fixed step per Rank** (e.g. 5%, +5 per Rank: 5, 10, 15…). With no Max Rank the value keeps growing with no limit; going far past what is useful is allowed. The Max Rank is checked when ranking up, never at run time. A timed Active Rune can have a **toggle Rank** (e.g. Worm Form Rank 4): no duration, a click turns it on and the next click turns it off.

**Rune description** — The line(s) in a Rune's tooltip that say its exact change at the item's Rank ("Mines 16% faster"). It is a lang template with named placeholders (`{value}`, `{cooldown}`…) filled from the Rune's values and `config.yml`, wrapped to 160 px per language. A Rune with no description key shows none, but every registered non-test Rune must have one (a test checks it, in EN and FR, and that it wraps to 2 lines at most).

**Trait description** — The short text on a Rune Tool or Rune Armor piece that says what the Trait does, with its numbers from `config.yml` ("Mines 15% faster, 100 durability"). Same engine as a Rune description (the one lang key `rune.trait.<id>`). It says drawbacks too, and the rule and max of a Trait that changes in play.

**Zap** — One hit from a Zap effect on one hostile mob.

**Volley** — One round of shots or zaps from one copy of the Rune.

**Stacking** — When the same effect comes from several sources (a Trait and a Rune, different Runes sharing an effect such as variants, or the same Rune in several Loadouts), their values add up. Every effect has a value, so everything stacks. Chance effects can go above 100%: each full 100% is a guaranteed trigger and the rest is the chance of one more (e.g. Smelt at 150% always smelts once and has a 50% chance to smelt the result again: cobblestone → stone → smooth stone). Exceptions: Silk Touch is on/off and turns off drop-changing effects (Fortune, Smelt, Ore Bloom) on its tool; Zap does not add up: each copy (player socket or armor piece) fires its own zap with its own Rank. **Damage %** does not add up either: every damage source multiplies (+100% and +100% on 10 damage = 40, not 30); everything else still adds up.

**Transmutation** (FR: Transmutation) — At an enchanting table: 3 different Runes of the same Rarity become 1 random other Rune of that Rarity, at the lowest Rank of the three (1.1).

**Capacity** — Budget limiting which Runes can be installed together. Player Capacity comes from Account Level (capped). A Rune Tool's or Rune Armor's Capacity comes from its Rarity, can be raised or lowered by its Trait, and for Rune Tools grows with Mastery.

**Capacity Cost** — What a Rune consumes from Capacity; depends on its Rarity and Rank, unless the Rune sets its own (an override for pure utility Runes, e.g. Light Step costs 1).

**Mastery** — Extra Capacity a Rune Tool earns through use: +1 each time it performs a set number of valuable Job Actions (e.g. ores mined for a pickaxe, logs for an axe, natural blocks dug for a shovel, crops harvested for a hoe, kills for a weapon, catches in a Fishing Spot for a rod), up to +75% of its base Capacity. Rune Armor has no Mastery.

**Loadout** — The set of Runes currently installed on a player, a tool or an armor piece. Holds at most one copy of each Rune (see One copy per Loadout). Can be changed freely at any time. Players have 8 Player Rune slots. A Rune Tool's or Rune Armor piece's Loadout opens by right-clicking that item in the inventory.

**Active Effects** — The per-player snapshot of what is active on a player: the Runes and Traits on the player, in each armor slot and in the main hand. Read once and kept until the item changes. A Broken armor piece gives nothing. Fires an event when it changes.

**One copy per Loadout** — A Loadout never holds the same Rune twice, whatever the Ranks. To get more of an effect, the player ranks the Rune up. Variants are different Runes, so they can sit together (Fire Protection and Blast Protection). The same Rune can still be in several Loadouts (the player and an armor piece) when its Fits allow it; those copies stack. A Loadout saved with a duplicate before this rule keeps it: only new installs are checked.

**Rune Cache** — A sealed item containing a random reward (usually Runes). Dropped by Job Actions, found in loot and villager trades where vanilla had enchanted books, and given by Quests; the player opens it whenever they choose. Every Cache rolls the same loot table; the Cache's Rarity only shifts the odds and the quantity of what it gives (a Legendary Cache may give several Epic Runes instead of a Legendary one). A Cache dropped by a Job leans towards that Job's Runes. Cursed Cache: its own table, see Cursed.

**Cache reel** — The spinning menu shown when a Rune Cache is opened, a Drawn menu: items of random Rarities scroll under a pointer and slow down, then it lands on the best Rarity among the loot, lights up in that colour, plays a sound and shows every reward. Closing it early still gives the loot. Display only: the loot is rolled before the reel. A Cursed Cache's reel spins Cursed Runes only, with no near miss.

**Loot Table** — A named weighted list of rewards (Runes, items, Job XP, Account XP, Reroll Tokens). A Rarity (Cache Rarity or Quest Tier) shifts its odds and how many times it is rolled. Rolling gives nothing by itself: it returns the results, and the caller gives them. Details in `docs/rewards.md`. Test with `/rune loot roll <table> [rarity] [job]`.

**Rune Codex** — The item every player carries that opens the Rune menus (Jobs, Quests, Runes).

**Drawn menu** — How every Rune menu with a fixed layout looks: the whole window is a picture drawn for it, not a chest grid. The Rune Codex is an open book, the Runes page an altar, Quests a set of cards in the Tier colour, Jobs a wall of job cards, the Cache reel a vault. Buttons are part of the picture; invisible items over them carry the click and the tooltip. Live text, numbers, bars and images (a filling orb, a card in the Tier colour) are drawn too, in the player's language. A new menu should be designed freely around what it shows, then laid on the slot grid only for its clicks. How it works: `docs/art-direction.md`, "Menus".
_Avoid_: glass-pane borders, plain chest grids for a menu with a fixed layout

**Unlock Tree** — Rune's tab in the vanilla advancement screen (`L` key). One horizontal line per Job, one node per Job Level that unlocks something (recipe or Blueprint; never a Milestone Cache). Display only: Job Level is the source of truth.
_Avoid_: skill tree (Job Levels never give passive stats)

**Stone family** — The blocks Ore Sense and Ore Bloom treat as stone: stone, deepslate, granite, diorite, andesite, tuff and netherrack.

**Block Reveal** — A visual that outlines chosen blocks through walls for one player, for a set time. Only that player sees it, and it is removed when the time ends, when the block is broken (any player, any cause, batched in one task per tick), when the player leaves, when its chunk unloads and when the plugin stops. One display per block per player: a second reveal only pushes back the end time (a display lost to a chunk unload is respawned). Used by Ore Sense, Bone, Warden Pickaxe and Worldheart. Test it with `/rune debug reveal <radius>` (outlines ores for 10 seconds).

## World

**Danger Level** (FR: Niveau de danger) — How dangerous a spot is: it starts from a flat base (20 in the Overworld and the End, 50 in the Nether), then grows with the distance from the world spawn (faster in the Nether; the End like the Overworld), plus a night bonus in the Overworld that does not apply underground. Mobs get stronger with it (speed capped at a baby zombie's) and new mob types (pillagers, vindicators, ravagers…) start spawning at set Danger Levels. Never based on the player's progress.

**Rune Bearer** (FR: Porteur de Rune) — A rare hostile mob that carries a Rune and uses it against players. Only natural spawns far from the world spawn (by Danger Level), at most one within 64 blocks. It glows in the Rune's Rarity colour, the Rune floats above its head, and its Rank follows the Danger Level (`docs/rune-bearers.md`).

## Places

**Place** — A biome or a structure a player can stand in (Lush Caves, Taiga, Mineshaft…). A Place matches one or more Minecraft biome or structure keys. Place Quests and some Finds are built on Places. No gear or Rune is ever stronger because of the Place (1.1: Affinity and Sanctuary Runes removed), except the Grovewarden's forest bonus, which stays (D3). Structure Places count only inside the structure's pieces, not its whole bounding box. `/rune where` lists the Places the player is in.

## Gear

**Rune Tool** — A named tool or weapon obtained through Jobs (e.g. Briseroc). Has a fixed Rarity, a Trait, a Harvest Tier, Rune slots and Capacity that grow with Rarity.

**Rune Armor** — A named armor piece, the armor counterpart of a Rune Tool: fixed Rarity, Trait, Rune slots (for Armor Runes), Capacity. Every piece belongs to an Armor Line.

**Armor Line** — A themed armor family with a full 4-piece set at every Rarity, Common → Legendary; each piece Upgrades from the same piece one Rarity below. Its effects grow with Rarity. Each line is unlocked by one Job (Bulwark → Mining, Storm → Woodcutting, Gale → Farming, Verdant → Excavation), but its recipes mix materials of several Jobs (never all four). Lines: Bulwark (tank), Gale (movement), Storm (damage), Verdant (survival). No set bonus.
_Avoid_: Job armor, armor set (for a line)

**Trait** — A Rune Tool's or Rune Armor's built-in effect, independent of installed Runes (e.g. Ironbound Pickaxe has more Capacity). A Trait can share its effect with Runes; they stack (see Stacking). A Trait can be a bonus, a drawback, or both (e.g. faster but less durable), including more or less Capacity. A Trait is a list of **Trait bindings**: an effect id, a value (can be negative) and a **Scale**.

**Scale** — A number from 0 to 1 for a player and an item (e.g. `always` = 1). A Trait binding's final value = value × Scale. Registered by id, like Effects.

**Oxidation** — The Copper Trait: a Copper tool goes through 4 stages (Copper, Exposed, Weathered, Oxidized) as it breaks blocks, and is faster at each. **Wax** (a honeycomb and the tool in the crafting grid) locks the stage for good.

**Momentum** — A Trait: the more blocks (logs, for an axe; crops and hoe blocks, for a hoe) the player breaks in a row, the faster the tool, up to a cap. A pause of 2 seconds resets it.

**Harvest Tier** — Which blocks a Rune Tool can harvest (vanilla's stone / iron / diamond tiers). Defaults from the tool's Rarity (Common = stone-tier, Uncommon = iron-tier, Rare and above = diamond-tier); a tool can be one tier above or below its default as a bonus or drawback.

**Upgrade** — Crafting a new, better-named Rune Tool or Rune Armor piece whose recipe consumes one or more existing pieces (e.g. Obsidian Pickaxe → Briseroc). The result keeps the installed Runes that fit its slots and Capacity; the rest go to the player's inventory, or drop on the ground if it is full. The result usually looks like a more advanced version of its ingredients. Pieces can also stand alone, outside any Upgrade line. A craftable Legendary or a Fused Relic keeps the bonuses of the Traits of the pieces it consumes, without their drawbacks, so it is never weaker than its ingredients (e.g. Briseroc keeps Obsidian's durability, not its slowness).

**Evolve** — What a few special Rune Tools or Rune Armor pieces can do: move up to the next Rarity while keeping their identity (same name, same item). Each such piece has its own **Evolution** condition (materials, a usage milestone, or both). Unlike Upgrade, no new item is crafted.

**Component** — A crafted intermediate item used in Rune gear recipes (e.g. Reinforced Handle, Gem Setting, Legendary Core). Components are shared by every Job, not tied to one.

**Relic** — A Legendary Rune Tool or Rune Armor piece that cannot be crafted from regular materials, with effects stronger than craftable Legendaries. Found only, extremely rarely: in the chests or vaults of a structure that fits its Job (any structure, surface or underground, e.g. Ancient City for Mining, Woodland Mansion for Woodcutting), or as a reward of a Legendary-tier Quest of the matching Job (pickaxe Relics only from Mining Quests, axe Relics only from Woodcutting Quests). Fishing is the exception: its Relic is only fished up. Each Relic has its own loot tables. A Relic can only drop for a player at Job Level 25 or more in its Job. A Relic can only be Upgraded into a Fused Relic.

**Fused Relic** — A Relic whose recipe consumes two Relics of the same Job plus outrageously expensive materials. The strongest gear of its Job; still Legendary (no extra Rarity). It cannot be found, only fused, and cannot be Upgraded further.

**Starter Recipe** — A cheap Common Rune Tool or Rune Armor recipe that every player knows from the start, made only from early-game materials.

**Blueprint** — An item that unlocks the recipe for a craftable Rune Tool or Rune Armor piece (Legendary gear, or a rod; not a Relic). It shows the Rarity of the item it unlocks. Each Blueprint has its own source: structure chests, a vault, or a Quest reward (never a Job Level). Fishing is the exception: every Rune rod, whatever its Rarity, needs a Blueprint, and it only comes from fishing. Briseroc, Telluric Spade, Elder Axe and Horn of Plenty drop from structure chests and Legendary Quests of their Job. The player right-clicks it to use it: the recipe is unlocked for good and the Blueprint is consumed. Its id is its recipe's id. It looks like a parchment sheet with an ink drawing of the item it unlocks.

**Broken** — State of a Rune Tool or Rune Armor piece at 0 durability: unusable but keeps its Runes. Repaired at an anvil. Repair Runes (Mending, Renewal) never repair a Broken item.

**Repair Kit** (FR: Kit de réparation) — The item that repairs Rune Tools and Rune Armor at the anvil, in place of the vanilla repair material: each Repair Kit restores a share of max durability, for a small fixed vanilla XP cost that never grows (no "Too Expensive!"). Crafted from materials of several Jobs (a diamond, an Amber, a golden carrot, pale oak logs) and found in Rune Caches. The vanilla repair material (planks, leather) only repairs Common Rune gear.

**Locked Gear** — Any vanilla stone, iron, gold, diamond or netherite tool or weapon, and all vanilla armor (leather included). Can't be crafted or used. Vanilla wooden tools remain craftable and usable but have no Capacity.
_Avoid_: Locked Tool (old name, too narrow now that armor is included)

## Quests

**Quest** — A Job-specific objective with a reward. A player always has exactly 3 active, each from a random eligible Job. Completing one immediately draws a new one. Every Quest is a Quest Type (Collect, Place, Tool…) drawn at a Quest Tier.
_Avoid_: daily quest (Quests never reset on a timer)

**Quest Type** — The kind of objective a Quest asks for (e.g. Collect, Place, Depth, Variety, Reforestation). Each Job has its own list of Quest Types.

**Quest Variant** — What one Quest of a Quest Type asks for, picked at the draw and kept with the Quest (the Fishing Place Quest: open sky, cave or Nether). Not a Rune variant (different Runes sharing an effect, like Fire Protection and Blast Protection).

**Quest Tier** — A Quest's difficulty and loot level, using the five Rarities (Common → Legendary). The Tier multiplies the objective's size and improves the reward odds. It is drawn at random; the higher the player's Job Level, the more the odds lean towards hard Tiers. Epic Quests need Job Level 15, Legendary Quests Job Level 25.

**Quest Eligibility** — A Job only supplies Quests once the player reaches its minimum Job Level (1 for gathering Jobs, 2 for crafting-type Jobs like Alchemy).

**Reroll Token** — Lets a player replace one active Quest. One is earned per world day; at most 3 can be held.
