# Architecture: what to use, when

**Read this before writing code.** If a service below does the job, use it. **Never write your own copy.**
If none fits, say so in the PR (one line: what was missing). Do not add a new shared service on your own.

Get a service in a module with `ctx.get(X.class)`. Layers (ADR 0003): Content → Gameplay → Foundations; nothing depends on Visuals.

## Services

| You need to… | Use | Never |
|---|---|---|
| **Add a Rune** | `RuneSpec.configured(ctx, id).rarity(…).fits(…).register()` (`gameplay.runes`). Active Runes add `.active(effectSupplier)` (and `.cooldown(…)` if needed). Numbers in `config/runes.yml` | `new Rune(…)`, an empty Effect as a name |
| **Add an armor line** (4 pieces × 5 Rarities) | `ArmorLine.named(line, job)` (`gameplay.crafting`): ids, Trait per piece (values in `traits.<line>_<piece>.<rarity>`), materials, levels. Builds the 20 pieces and 20 recipes (16 Upgrades, Runes carry over). `.rareMaterials(Rarity, …)` swaps 1 to 3 material cells for rare Finds (Golden Sapling, Golden Log, golden seeds), `.equipment(…)` sets the worn look. Register it in its own module (see `TestArmorLineModule`, `GaleLineModule`, `BulwarkModule`, `StormArmorLineModule`, `VerdantArmorModule`; lines: `docs/armor-lines.md`) | 80 hand-written pieces and recipes |
| Read a Rune / Trait value on a player | `ActiveEffects.total(player, id)`; per armor piece: `perPiece`; held tool only: `tool(player)` | `loadout.sources(…)` + `Stacking.total` in a listener |
| React when a player's Runes or gear change | `LoadoutChangeEvent` (install / uninstall / Rank), `ActiveEffects` refreshes itself | Polling items every tick |
| Refuse removing a Rune | `LoadoutGuard`, registered with `ctx.get(LoadoutGuards.class).register(…)` | A check inside a menu |
| **Transmutation** (3 Runes → 1, D22/D23) | `Transmutation.transmute(inputs, pool, random)` (`gameplay.runes`, pure). Pool = `RuneRegistry.obtainable()` mapped with `Transmutation.Entry.of` | Your own Rarity / Rank / test-Rune filter in a menu |
| **Break extra blocks** (area, vein, Boomerang, Allay) | `BlockBreaker.breakAll(player, blocks, Options.EFFECT / TOOL / ALLAY)`. Start check: `BlockBreaker.startsArea(event)`. It spreads big breaks over ticks (D43) | `player.breakBlock` in a loop, `breakNaturally`, your own guard |
| **Scan ores in an area** (Prospector, D43) | `OreScan.findSlice(center, offsets, from, to, filter, out)`: call it once per slice from a `Heartbeat`, keep a per-player cursor. Skips unloaded chunks (never loads one); `filter` = natural-ore check. Other blocks (Leaf Clearer): `OreScan.findMatching(..., match, out)` | A loop over `Shapes.sphere` in one tick, your own `isChunkLoaded` + `StoneFamily.isOre` |
| Know if a broken block was placed / bone-mealed | `event.origin()` (`BlockOrigin`) on `RuneBlockBreakEvent`; `origin.mayMultiply()` | Reading `BlockTracker` tags in a drop / Find listener |
| **Change drops** (Smelt, Fortune, multiply, send to inventory) | `DropPipeline.register(Stage.REPLACE / MULTIPLY / ROUTE, step)` | A `BlockDropItemEvent` handler |
| Store ItemStacks as text (Player storage, saves) | `ItemStackCodec.encode / decode` (`storage`, Base64 of Paper item bytes) | Your own serializer |
| Tag or check placed blocks | `BlockTracker` (in-memory cache over chunk PDC) | Your own PDC storage for blocks |
| A cooldown | `CooldownService.start(player, key, seconds)` / `remaining` / `blocked`. Key = Rune id or `trait:<id>`. Recharge is applied for you. Cooldown from the **end** of an effect: `startAfter(player, key, effectSeconds, cooldownSeconds)` at the start, then `start` at the real end (Worm Form). A "ready again" cue: listen to `CooldownReadyEvent` (fired once per ended cooldown by `sweep(player)`, from `Heartbeat`), never poll `remaining` | A `Map<UUID, Long>` |
| Something every N ticks per player | `Heartbeat.every(ticks, phase, (player, effects) -> …)`. Use `phase` to spread work (Zap: 0/5/10/15) | `runTaskTimer` |
| Change speed, scale, step height… for a while | `AttributeLayers.set / clear(owner, attribute, effectId)` (layers compose) | `new AttributeModifier` in a feature |
| The Danger Level of a spot (mob boost, mob types) | `ctx.get(DangerLevel.class).at(location)` (`gameplay.danger`); numbers in `config/danger.yml`; rule in `docs/danger.md` | Your own distance / night maths |
| Blocks in an area | `Shapes.square / disc / box / cylinder / sphere / cube / line / cone(…, cap)` (`foundations.area`) | Nested `for x / y / z` loops |
| The player's **Allay** (spawn / follow / protect) | `AllayService` (`gameplay.allay`), driven by `ActiveEffectsChangedEvent`; an Allay Rune = `RuneSpec….look(RuneLook.ALLAY)`. `docs/allay.md` | Spawning an Allay yourself, a second Allay |
| **An Allay action** (fly to a spot, act, fly back) | `AllayService.send(player, spot, held, atSpot)` (`held` = item in its hand, kept after the trip); each Allay Rune registers its item with `registerHeld(effectId, item)`; break blocks in `atSpot` with `BlockBreaker.Options.ALLAY` (its drops and XP go to the player by themselves; replants use `Replanter`) | Moving the Allay yourself |
| **Hide the held tool** while a Rune is active (first person, hotbar) | `RuneSpec.hidesTool()` + `ToolHider.activeWhen(runeId, player -> isActive)` (`gameplay.runes`). Model `rune:hidden`; it restores itself on end, slot change, move, drop, join. A Relic Trait with no Rune: `ToolHider.hideWhen((player, tool) -> …)` (God Emperor of Sand) | Your own `setItemModel`, your own restore |
| **Zap** a hostile mob (target picker) | `ZapTargets.hostilesNear(from, radius, count)` (`gameplay.zap`): hostile mobs only, nearest first. Look: the `allay_guardian` preset (arc + crackle), fired once per target with the target's block in `blocks` | Your own entity scan or arc particles |
| **Damage of a shot arrow** | `ShotWeapon.damageOf(projectile)` (`gameplay.weapons`); `remember(projectile, damage)` when a Rune shoots on its own (Turret, Arrow Rain, Allay Marksman). The weapon copy is `WeaponCopy` (next row) | Your own PDC key on arrows |
| **Weapon copy** (something that hits or shoots with a weapon in place of the player, carrying every effect: Turret, Allay Squire; later Arrow Rain, Blade Orbit, Boomerang, Allay Marksman) | `WeaponCopies.copyOf(player, tool)` (`gameplay.weapons`) takes a `WeaponCopy` snapshot (weapon, base damage, base Attack Speed, **all** effect sources). `copy.hitDamage()` (damage % multiplied), `copy.perSecond()` (Attack Speed Rune), `WeaponCopy.advance(charge, perSecond)` = the copy's own attack clock (call it each tick). `WeaponCopies.hit(copy, owner, target)` damages **as the owner** (so Wither, Smite, kill XP see it) and is not multiplied twice. Targets: `ZapTargets`. A bow-like copy will add its shot here and call `ShotWeapon.remember` | Your own damage maths, `target.damage` in a feature, re-reading the player's main hand |
| **Weapon damage %** (Damage Rune, later Runes that add damage %) | `WeaponDamage.apply(base, sources)` (`gameplay.weapons`): every damage % source multiplies (+100% and +100% on 10 = 40). A new damage % effect adds its id to `WeaponDamage.EFFECT_IDS`; one that only counts against a mob type (Smite, Bane of Arthropods) goes in `WeaponDamage.AGAINST` and gets its type check in `WeaponDamageListener.typesOf`. Main hand only (a bow shot from the offhand gets no %). Melee hits are handled by `WeaponDamageListener` (only `ENTITY_ATTACK`: sweep hits stay vanilla); a shot's arrow carries the % of the main-hand weapon that shot it (`BowShotListener`). A weapon copy that shoots calls `WeaponDamage.apply` with its own sources, then `ShotWeapon.remember` | Adding damage % with `Stacking.total`, your own `setDamage` factor |
| **Attack Speed of a weapon** (sword-like hits, bow draw, crossbow reload; later Turret, Allay, Laser cooldown) | `AttackSpeed` (`gameplay.weapons`): base = full-power actions per second (`ToolStats.attackSpeed`), the `attack_speed` effect is a % that multiplies it (`AttackSpeed.multiplier(percent)`, `perSecond(base, percent)`). The `Heartbeat` beat already applies it to the main-hand weapon. A feature on its own clock reads `Stacking.total(AttackSpeed.EFFECT, effects.tool(player))` | Your own attack-speed attribute, your own draw-timer code |
| **Extra projectiles** (Multishot) | `Multishot.extra(sources)` (`gameplay.weapons`) = how many extra shots; `Multishot.yawOffset(index, step)` = their fan. Bow shots are done by `MultishotListener` (copies the arrow with `Entity.copy`, so damage and effects carry). Turret, Arrow Rain and Laser call the same two methods | Your own Multishot count or spread |
| **A laser shot** (Laser Rune, wands, Arrow Rain's beams) | `LaserShot.fire(player, effectId, range, damage)` (`gameplay.weapons`): straight beam from the eyes, stops at the first solid block, hurts **every** mob on its line (arrow damage type, so the melee % is not applied twice), fires `EffectUsedEvent` (center = beam end, radius = length). The colour is the preset of `effectId` (`laser` = Epic light purple; a wand adds a preset in its Rarity colour). Cooldown: `LaserShot.cooldownSeconds(base, attackSpeedPercent)` + `CooldownService`. Damage: weapon damage through `WeaponDamage.apply` | Your own ray trace, your own beam particles, `target.damage(amount, player)` (melee cause) |
| Dash towards a block | `Dash` (`gameplay.area`) | Your own velocity code |
| Show something to **one player only** | `PrivateDisplays.showBlock / showText / showTextOn(entity) / fakeBlock`. Outline ores: `BlockReveal` | Spawning a display everyone sees, `sendBlockChange` yourself |
| Particles / sound when an effect fires | `EffectUsedEvent.fire(player, effectId, center, blocks, radius)`; the look is a preset in `visuals/feedback/EffectPresets` | `spawnParticle` / `playSound` in gameplay or content |
| **A Find** (rare item from a Job action) | `FindDef` with a `FindSource` (`BLOCK`, `FELLED_TREE`, `LEAVES`, `HARVEST`) in `FindRegistry`; per-Job XP in `config/finds.yml` | Your own roll in a listener |
| Something that counts as a Job action (Quests, Caches) | Listen to `JobActionEvent`. A kill fires `JobActionEvent.kill(…)` (kill spot, weapon; `gameplay.combat.KillXpListener`) | Re-checking natural blocks yourself |
| Replant: take 1 matching seed / sapling from the inventory and plant it | `Replanter.plant(player, block, data, item)` (`gameplay.planting`): none in the inventory = no plant, Creative pays nothing, not a `placed` block. Used by tree and crop Replant; the Allay's Harvester (built) and Forester reuse it | Your own `removeItem` + `setBlockData` |
| A whole tree was cut | `TreeFelled` (once per tree) | Your own trunk scan |
| A right-click use on an item | `Triggers.addClickUse` (stops vanilla stripping / tilling) | Cancelling `PlayerInteractEvent` yourself |
| What a Job Level unlocks | `JobUnlocks` (`gameplay.jobs`): Unlock Tree, Codex, wiki. In game, take the nodes from `JobUnlockSource` (provided by `JobUnlocksModule`, Gameplay) | Rebuilding the list, or a second `JobUnlocks.build` call |
| Runes that can drop / be rolled | `RuneRegistry.obtainable()` | Filtering `test_` yourself |
| Is this test content? | `TestContent.isTest(id)` | `startsWith("test_")` |
| Give loot / open a Cache | `LootRoller.roll` (pure), `Caches` | Your own weights |
| World-gen ore | `OreVeins.add(new OreVein(…))` | Your own populator |
| A config number | `config/<module>.yml` + `ctx.config()`. The bundled file is the only default | A default value in code |
| Player-facing text | Lang files EN + FR (`lang/en_us`, `lang/fr_fr`), `Text` helpers | A hardcoded string |
| A menu | `Menu` + `MenuCanvas` (Drawn menus, `docs/art-direction.md`). A menu that reads the player's own items overrides `Menu.clickPlayerInventory` (Transmutation does) | A raw `Inventory` |
| Item name / lore | `ItemRenderer` (Visuals, via `ItemRedrawer`) | Setting lore in gameplay |

## Rules that go with them

- **Placed blocks never multiply drops** and give no Finds: always go through `BlockOrigin` (D39).
- **Area work has a budget**: never break or scan thousands of blocks in one tick yourself (D43).
- **One feature = new files**, registered by its own module (ADR 0004). Don't edit a shared file to add one.
- When you add a service, add **one row** to this table in the same PR.
