# Agility: design (grilling with Alfred, 2026-11-29, continued 2026-12-22)

**Status: design done, nothing built** (only its locked card in the Codex Jobs page and its planned wiki page exist). Next: textures with Claude Design, then the build map. Terms are in `../../CONTEXT.md`. Every number lives in config and is tuned by playtests. "Small decision" = picked by Claude, can be tuned.

**Agility** (FR: **Parcours**): the Job for moving around the world.
_Avoid_: Parkour, Travel, Traversal

## XP (Alfred, 2026-11-29)
- **What counts:** walking, sprinting, jumping, climbing, swimming, boats, elytra gliding (rockets included), mounts (horse, camel, strider...). Taming and breeding stay with Ranching. Minecarts never count.
- **XP = distance really travelled**, with less and less XP inside a small area (circles and loops are pointless).
- **0 XP when the player does not move by themselves:** water currents, bubble columns, pistons, slime launchers, knockback, or a vehicle or mount with no player input.
- **Same XP per minute for every mode:** fast modes give less per block. Swimming and climbing give a little more per minute.
- Small decisions: about 30 XP per minute of travel. Account Rate 0.5, because a player also moves while doing every other Job.

## Rune Caches (Alfred, 2026-12-22)
- **Moving gives Agility Rune Caches, put directly in the inventory** (nothing drops on the ground behind the player).
- Small decisions: shared chance (Job XP x 0.05%), a sound when one arrives, dropped at the feet only if the inventory is full.

## Runes (list chosen by Alfred, 2026-12-22)
Runes go on the player or on armor, on **one given piece whenever it makes sense**. **The button depends on the Rune.** So Player Runes and Armor Runes can now be active (they were always passive before).
Pieces, Rarities (except Dash: "could be Common") and most buttons are small decisions.

| Rune | Goes on | Rarity | Button | Effect | Rank raises |
|---|---|---|---|---|---|
| Dash | player | Common | double-tap a movement key on foot, Space in a boat or while gliding | See below | shorter cooldown |
| Auto-step | leggings | Uncommon | none | Walks up full blocks without jumping | step height |
| Charged Jump | leggings | Rare | hold sneak, then Space | The longer the hold, the higher the jump. A charging sound rises while holding | max height |
| Ice Skater | boots | Uncommon | none, while sprinting | Slides and builds speed; sneaking stops it | top speed |
| Moon Jump | boots | Rare | none | Lower gravity: high, floaty jumps; sneaking in the air falls normally | lower gravity |
| Ground Slam | boots | Rare | sneak in the air, at least 4 blocks up | Crashes down and damages mobs around; more height = more damage; no fall damage | damage, radius |
| Wall Climb | chestplate | Epic | forward against a wall, in the air | Climbs the wall for a short time | climb time |
| Take-off | chestplate | Epic | Space just after a jump, with wings | Launches the player up with the wings open; cooldown | height, cooldown |
| Dive Bomb | helmet | Epic | none, hit the ground fast while gliding | Explosion that hurts mobs; no damage to the player, no broken blocks | damage, radius |
| Elytra | chestplate | Legendary | Space in the air, like vanilla | The chestplate becomes wings and keeps its armor | no Rank |

- **Dash, one Rune for three modes:** on foot, double-tap forward, back, left or right to dash in that direction (Alfred); while gliding, exactly the effect of a firework rocket; in a boat, a turbo.
- Small decisions: no dash while sneaking. Double-tapping forward also starts a vanilla sprint, so that sprint starts with a dash; the sprint key alone never dashes.
- Dash cooldown: 10 s at Rank 1 down to 4 s at Rank 5 (Max Rank), so rockets stay useful.
- **Several Dash sources add up into one faster Dash, never a second Dash** (normal Stacking). The value is the recharge speed: 100% at Rank 1, +37.5% per Rank, cooldown = 10 s / total. Icarus (100%) + a Rank 5 Rune (250%) = 350%, about 2.9 s. The Recharge Rune then shortens it like any other cooldown.
- Space in the air, in this order: Take-off if it is ready and the player has wings, then Double Jump, then normal gliding.
- **Already built, now Agility Runes:** Swiftness, Double Jump (Alfred). Small decision: also Feather Falling, Soul Speed, Depth Strider, Swift Sneak and Frost Walker, so Agility Caches lean towards them.
- To prototype first: Wall Climb and Boat Dash (the player's game computes the movement, so they can feel jerky), and Space shared by Double Jump, Take-off and gliding.

### Scaling (small decisions, starting values)
Height and distance are in blocks. 2 HP = 1 heart.

| Rune | What grows | Rank 1 | Rank 2 | Rank 3 | Rank 4 | Rank 5 |
|---|---|---|---|---|---|---|
| Dash | Cooldown | 10 s | 7.3 s | 5.7 s | 4.7 s | 4 s |
| Charged Jump | Height at full charge (1.5 s) | 4 | 6 | 8 | 10 | 12 |
| Auto-step | Step height | 1 | 1.5 | 2 | | |
| Ice Skater | Top speed bonus, reached after 3 s of sprint | +20% | +35% | +50% | | |
| Moon Jump | Gravity | -20% | -35% | -50% | | |
| Ground Slam | Damage per block fallen (20 blocks counted at most) | 1 HP | 1.5 HP | 2 HP | | |
| Ground Slam | Radius | 3 | 4 | 5 | | |
| Wall Climb | Climb time (about 4 blocks per second), back on landing | 1 s | 1.5 s | 2 s | | |
| Take-off | Launch height | 15 | 20 | 25 | | |
| Take-off | Cooldown | 30 s | 25 s | 20 s | | |
| Dive Bomb | Damage | 10 HP | 15 HP | 20 HP | | |
| Dive Bomb | Radius | 3 | 4 | 5 | | |
| Elytra | No Rank | | | | | |

- Capacity Cost is the shared rule (Rarity base + 1 per Rank above 1). Elytra costs 8, so it needs a Rare chestplate or better (Capacity 10).
- Charged Jump does not protect from fall damage: Feather Falling or a Gale Tunic does.
- Only Dash and Take-off have a cooldown.

## Gear
- No tool.
- Vanilla elytras stay usable, with no Capacity and no Runes. They are not Locked Gear (Alfred, 2026-11-29).
- **Removed:** the "Élan" armor set. 1.1 has no Job armor, and Gale is the movement line.
- **No Rune Elytras** (Alfred, 2026-12-22; replaces the named elytra line of 2026-11-29). The Legendary **Elytra Rune** makes any Rune chestplate glide instead.
- The Elytra Rune can come from any Cache that gives Agility Runes, so flying before the End is possible but very rare. Accepted.
- **No Agility Relic for now** (Alfred, 2026-12-22).

### Icarus (Alfred's idea, 2026-12-22; working name)
- **A craftable Legendary chestplate: the Upgrade of the Legendary Gale Tunic.** Not a Relic, because it is crafted.
- **Trait:** built-in wings (same effect as the Elytra Rune), built-in Dash (same as a Rank 1 Dash Rune), and it keeps the Gale Tunic's Trait (no fall damage). Nothing else is built in: Take-off stays a Rune.
- **Its Blueprint is really hard to get:** End City chests only, 1% per chest, Agility Level 25 (small decisions).
- Recipe (small decision): Legendary Gale Tunic + elytra + Legendary Core + 2 netherite blocks.
- Runes carry over, as for every Upgrade. If the Elytra Rune was installed, it does nothing more and can be taken out.

## Quests (small decisions)
Base sizes are for the Common Tier; the Tier multiplies them. Only distance that gave full XP counts.

| Quest | Base |
|---|---|
| On foot | 1,000 blocks |
| Swim | 200 blocks |
| Boat | 800 blocks |
| Climb | 100 blocks |
| Glide | 1,500 blocks, only given to a player wearing wings |

## Agility Levels (small decision)
- They only give Milestone Caches: Agility has no recipe to unlock.

## Textures needed (Claude Design first)
- Logos of the 10 new Runes (Dash, Auto-step, Charged Jump, Ice Skater, Moon Jump, Ground Slam, Wall Climb, Take-off, Dive Bomb, Elytra).
- Icarus: icon, worn chestplate and wings. The wings shown by the Elytra Rune on any chestplate.
- The Agility Job icon already exists.

## Later, not in this Job
- **Teleportation and ender pearls** (Pearl Rider, Blink, Recall...): they belong to a future hidden **Magic** Job, unlocked with the Laser, as magic x agility combos (Alfred, 2026-12-22).
- Not chosen for now: wall run, wall jump, slide, grappling hook, hover, tandem, mount Runes, other boat Runes.
