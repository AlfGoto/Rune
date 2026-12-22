# Agility: design (grilling with Alfred, 2026-11-29, continued 2026-12-22)

**Status: design done, being built** (map #952). **Built:** the Job, XP on foot (walk, sprint, jump, climb, swim), XP in boats, on mounts and while gliding (#958), **less XP in a small area** (#957), Milestone Caches, the key reader and **Dash on foot** (#960), **Dash while gliding** (see "Dash while gliding, as built"), **Double Jump Ranks** (#969), **Moon Jump** (see "Built"), **Ground Slam** (see "Ground Slam, as built"), **Dive Bomb** (see "Dive Bomb, as built"), **Auto-step** (see "Auto-step, as built"), the **Elytra Rune** with its wings while gliding (see "Elytra, as built") and **Faster gliding** (see "Faster gliding"). **Not built yet:** everything else below (movement Caches, the other new Runes, Icarus, Quests). Terms are in `../../CONTEXT.md`. Every number lives in config and is tuned by playtests. "Small decision" = picked by Claude, can be tuned.

**Agility** (FR: **Parcours**): the Job for moving around the world.
_Avoid_: Parkour, Travel, Traversal

## Built
- **The Job**, XP on foot, in boats, on mounts and gliding (see "XP"), and Milestone Caches.
- **Less XP in a small area** (#957): see "XP".
- **Moon Jump** (`moon_jump`, #965), for the player on foot. Small decisions:
  - Gravity is normal only **while** sneak is held in the air. Letting go floats again. On the ground, sneaking changes nothing, so a sneak jump is a normal jump.
  - Off while gliding.
  - A rider gets normal gravity. Changing the mount comes with #973.
  - Each low gravity jump: a ring of white glints and a soft chime.
  - Fall damage is vanilla. So from about Rank 7, landing your own jump can hurt a little.
  - Not built yet: on a mount (#973), leaning Agility Rune Caches (#959).
- **Ground Slam** (`ground_slam`, #964): see "Ground Slam, as built".
- **Double Jump Ranks** (`double_jump`, #969): +1 jump per Rank (see "Scaling").
- **Elytra Rune** (`elytra`, #970) and its wings (#974): see "Elytra, as built".

## XP (Alfred, 2026-11-29)
- **What counts:** walking, sprinting, jumping, climbing, swimming, boats, elytra gliding (rockets included), mounts (horse, camel, strider...). Taming and breeding stay with Ranching. Minecarts never count.
- **XP = distance really travelled**, with less and less XP inside a small area (circles and loops are pointless). Small decision: XP starts to drop after 5 minutes within 32 blocks, and comes back when the player leaves.
- **Small area, built** (#957, small decisions, numbers in `config/agility.yml`, `agility.small-area`):
  - The player's position is remembered every 5 s, for 15 minutes.
  - "In the area" = remembered positions within 32 blocks of where the player is now. Standing still counts too.
  - Up to 5 minutes: full XP. Then it drops evenly to 0 at 10 minutes.
  - Leaving the area gives full XP again (within 5 s). Coming back soon is still reduced.
  - Rejoining resets nothing. A server restart does. Another world is another area.
  - Reduced XP: the movement `JobActionEvent` has `fullXp()` false, so Quests will not count it. At 0 XP there is no event.
  - No message: the action bar shows the smaller XP, then nothing.
  - It reuses the kill anti-farm, now called `RepeatGuard`.
- **0 XP when the player does not move by themselves:** water currents, bubble columns, pistons, slime launchers, knockback, or a vehicle or mount with no player input.
- Small decisions: moving with a Rune (Dash, Take-off, Flying Sword...) counts. Falling does not: only the horizontal distance counts, except climbing, so a Charged Jump on the spot gives nothing.
- **Every block gives the same XP, whatever the mode** (Alfred, 2026-12-22, "for now"; replaces "same XP per minute for every mode"). Faster modes level faster.
- Small decisions: 0.1 XP per block, so the first level takes 500 blocks. Account Rate 0.5, because a player also moves while doing every other Job.
- **Built (#956), on foot** (small decisions, numbers in `config/agility.yml`):
  - Positions are read every 4 ticks. XP comes in groups of 10 blocks per mode (+1 XP), each with one movement `JobActionEvent`.
  - Nothing counts without a movement key, or against the keys held (currents, pushes). A player who holds a key with the current keeps the XP.
  - After a knockback or a piston (slime launchers), nothing counts for 10 ticks, then until the player lands.
  - Faster than 3 blocks per tick = a teleport, counts nothing.
  - Climbing counts up and down.
  - Swim = swimming or afloat. Wading in shallow water is walking.
  - A Rune move with no key held (a tool dash) counts nothing.
  - Movement drops no Cache on the ground (Caches in the inventory are not built yet).
- **Built (#958), boats, mounts and gliding** (small decisions, same 0.1 XP per block, horizontal distance):
  - Only the first rider steers: a passenger earns nothing. Minecarts give nothing.
  - **Boat** (water, ice, land): counts only while holding forward or backward, and going that way (seen from the boat). Turning with left or right alone gives nothing.
  - **Mounts with a saddle** (horse, donkey, mule, camel, nautilus...) and the **Happy Ghast with a harness**: the same rule as on foot. A llama cannot be steered.
  - **Pig and strider:** they need a saddle and the rider holding their stick, but no key. It counts going the way the rider looks. AFK guard: after 10 s with no view turn and no key, nothing counts.
  - **Gliding:** no key needed, every direction counts, rockets included.
  - Getting on or off a vehicle counts nothing for that read.
  - The teleport limit is 8 blocks per tick in a boat, on a mount or gliding (blue ice, fast dives).
  - A push (knockback, piston) while riding or gliding only lasts the 10 ticks.
- To watch in playtests: flying covers many more blocks than walking. If walking feels useless, go back to a value per mode.

## Rune Caches (Alfred, 2026-12-22)
- **Moving gives Agility Rune Caches, put directly in the inventory** (nothing drops on the ground behind the player).
- Small decisions: shared chance (Job XP x 0.05%, so about 1 Cache per 20,000 blocks), a sound when one arrives, dropped at the feet only if the inventory is full.

## Runes (list chosen by Alfred, 2026-12-22)
Runes go on the player or on armor, on **one given piece whenever it makes sense**. **The button depends on the Rune.** So Player Runes and Armor Runes can now be active (they were always passive before).
Pieces, Rarities (except Dash: "could be Common") and most buttons are small decisions.

| Rune | Goes on | Rarity | Button | Effect | Rank raises |
|---|---|---|---|---|---|
| Dash | player | Common | double-tap a movement key on foot, Space in a boat or while gliding | See below | distance, shorter cooldown |
| Auto-step (**built**) | leggings | Uncommon | none | Walks up blocks without jumping | step height |
| Charged Jump | leggings | Rare | hold sneak, then Space | The longer the hold, the higher the jump, with no limit (Alfred). A charging sound rises while holding | blocks gained per 0.5 s |
| Moon Jump (**built**) | boots | Rare | none | Lower gravity: high, floaty jumps; sneaking in the air falls normally | lower gravity |
| Ground Slam (**built**) | boots | Rare | sneak in the air, at least 4 blocks up | Crashes down and damages mobs around; more height = more damage; no fall damage | damage, radius |
| Wall Climb | chestplate | Epic | forward against a wall, in the air | Climbs the wall for a short time | climb time |
| Take-off | chestplate | Common | Space in the air when no jump is left, with wings | Launches the player up with the wings open; no cooldown | height |
| Dive Bomb (**built**) | helmet | Epic | none, hit the ground fast while gliding | Explosion that hurts mobs; no damage to the player, no broken blocks | damage, radius |
| Elytra (**built**) | chestplate | Legendary | Space in the air, like vanilla | The chestplate becomes wings and keeps its armor | no Rank |

- **Dash, one Rune for three modes:** on foot, double-tap forward, back, left or right to dash in that direction (Alfred); while gliding, a boost like a firework rocket, faster and faster with the Rank (Alfred); in a boat, a turbo, faster with the Rank too.
- Small decisions: no dash while sneaking. Double-tapping forward also starts a vanilla sprint, so that sprint starts with a dash; the sprint key alone never dashes.
- **The Dash cooldown never goes below 4 s** (Alfred), whatever the source (Recharge Rune included). After Rank 5 only the distance grows.
- **Several Dash sources make one longer Dash, never a second Dash:** the distances (and boost speeds) add up and the shortest cooldown counts.
- **Dash on foot is built** (#960), gliding too (#961, see below). Boat is not. Small decisions taken while building it:
  - A double tap = two presses of the same key within 300 ms (config `input.double-tap-ms`), with no other direction pressed in between. So double-tapping two keys together (forward + left) never dashes.
  - Dash does not reuse `gameplay.area.Dash` (the push of Tree / Ore / Dig Dash): that one pushes towards a block, with a speed cap.
  - The push has a small hop. In the air it is weaker than on the ground (less friction), and it levels the player out. Fall damage still counts.
  - No dash while riding, gliding or flying. Swimming counts as on foot.
  - Dash is a general Rune for now (no Job yet, like Ground Slam and the Elytra Rune): any Cache can give it.
  - Recharge shortens its cooldown, down to 4 s.
- **Space in the air, in this order: Double Jump until no jump is left, then Take-off** (Alfred), which opens the wings. Without the Take-off Rune, the wings just open. Take-off fires once, until the player lands.
- **Charged Jump gives normal fall damage** (Alfred): the player needs a plan to land (Ground Slam, Feather Falling, a Gale Tunic, wings).
- **Ground Slam hurts hostile mobs only**, never players or animals (small decision, close to the Zap rule).
- **Dive Bomb hurts every mob**, passive ones too (animals, villagers, pets) (Alfred, 2026-12-22). Never players or Allays (the same "every mob" rule as the Laser).
- **On a mount, the player's Runes take effect on the mount** (Alfred). There is no mount Rune.
  - Small decisions: Swiftness, Moon Jump, Auto-step, Soul Speed, Frost Walker and Feather Falling change the mount instead of the rider. Dash (double-tap) pushes the mount. Runes that need sneak (Charged Jump, Ground Slam) do nothing, because sneaking dismounts. Wall Climb, Double Jump, Take-off and Dive Bomb do nothing either.
  - The effect ends when the player gets off.
- No extra hunger cost, and no on/off switch: Runes can be swapped for free (small decisions).
- Gliding wears the chestplate like a vanilla elytra (Unbreaking helps). A Broken chestplate stops gliding (small decision).
- The wings only show while gliding; on the ground the chestplate keeps its look (small decision).
- Every Rune has its own particles and sound (small decisions, picked when built).
- **Double Jump: +1 jump per Rank, no Max Rank**, still Epic (Alfred; **built**, #969). One press of Space in the air = one jump.
- **Already built, now Agility Runes:** Swiftness, Double Jump (Alfred). Small decision: also Feather Falling, Soul Speed, Depth Strider, Swift Sneak and Frost Walker, so Agility Caches lean towards them.
- To prototype first: Wall Climb, and Dash in a boat or on a mount (the player's game computes the movement, so they can feel jerky).

### Scaling (Alfred, 2026-12-22: funny and mostly without limits; starting values)
Heights and distances are in blocks. 2 HP = 1 heart.

| Rune | What grows | Rank 1, 2, 3, 4, 5 | Max Rank |
|---|---|---|---|
| Dash | Distance | 2, 4, 6, 8, 10 | none |
| Dash | Cooldown | 10, 8.5, 7, 5.5, 4 s, then stays at 4 s | |
| Dash (gliding, boat) | Boost speed, Rank 1 = a normal rocket (small decision) | +0, 20, 40, 60, 80% | none |
| Charged Jump | Blocks gained per 0.5 s of charge, no maximum charge time | 0.5, 1, 1.5, 2, 2.5 | none |
| Take-off | Launch height | 10, 15, 20, 25, 30 | none |
| Dive Bomb | Damage | 10, 15, 20, 25, 30 HP | none |
| Ground Slam | Damage per block fallen, no maximum height | 1, 1.5, 2, 2.5, 3 HP | none |
| Dive Bomb, Ground Slam | Radius | 3, 4, 5, 6, 7, then stays at 8 (lag) | |
| Wall Climb | Climb time, about 4 blocks per second, back on landing | 1, 1.5, 2, 2.5, 3 s | none |
| Moon Jump | Gravity | -10, -20, -30, -40, -50% | 9 |
| Auto-step | Step height | 1, 1.5, 2 | 3 |
| Double Jump | Extra jumps | 1, 2, 3, 4, 5 | none |
| Elytra | No Rank | | |

- Dash, Charged Jump, Take-off and Dive Bomb scaling: Alfred. Dash distance raised from +1 to +2 per Rank (Alfred, 2026-12-22). The other rows are small decisions in the same spirit.
- Capacity Cost is the shared rule (Rarity base + 1 per Rank above 1). Elytra costs 8, so it needs a Rare chestplate or better.
- No launch limit in the design: flying really high is the fun (Alfred).

### Dash while gliding, as built (small decisions, #961)
- Numbers: `config/runes.yml`, `runes.dash`.
- **Space while gliding** = a rocket boost (`fireworkBoost`, a plain rocket: no item used, no damage). It lasts as long as that rocket (about 1 to 1.5 s).
- Rank 1 is a vanilla rocket. Above it, the server also sets the speed along the look while the rocket flies (a normal rocket = 1.7 blocks per tick).
- Several sources: their speeds add up (140% + 180% = 320%), the shortest cooldown counts.
- Same cooldown as the Dash on foot: one starts it, both wait.
- **The press that opens the wings never boosts:** Space does nothing for 3 ticks after they open.
- No boost while sneaking, like on foot.
- Any wings count (vanilla elytra, Elytra Rune).
- Look: a burst of air and blue flames, on top of the rocket's trail.

### Ground Slam, as built (small decisions, #964)
- Numbers: `config/ground_slam.yml`. It has **no Job yet** (like Swiftness and Double Jump).
- Starts on the sneak press, with no ground less than 4 blocks under the feet. Water and lava count as ground.
- Falls straight down at 2.5 blocks per tick. Damage counts **full blocks** from where the slam started.
- Mob armor reduces the damage, like any hit. It is not a melee hit: the held weapon's Runes and Traits add nothing.
- **No impact** (and nothing else happens) if the player lands in water or lava, grabs a ladder, opens wings, flies, teleports, or stops going down for 1 s (slime bounce).
- Look: a dive sound and trail, then rings of cracked ground out to the radius. The sound and debris grow with the height, up to 40 blocks.
- The impact is `Impact.strike` (`gameplay.impact`), shared with Dive Bomb.

### Dive Bomb, as built (small decisions, #972)
- Numbers: `config/dive_bomb.yml`. It has **no Job yet**, like Ground Slam.
- **Speed needed: 1.4 blocks per tick** (28 blocks/s) when landing. A firework rocket flies at about 1.7. A steep dive reaches it too.
- The speed is the total speed (down and forward): a fast, low landing explodes too.
- Only the first touch after the air is a landing. Sliding along the ground never explodes again.
- Any wings count (vanilla elytra, Elytra Rune, Icarus): it only checks that the player is gliding.
- The explosion is like the Ground Slam impact: mob armor reduces it, and the held weapon adds nothing.
- That landing gives no fall damage and no crash damage. Hitting a wall in the air is not a landing: it hurts as usual.
- Landing in water or lava: nothing.
- Look: a big blast, a ring of smoke and sparks at the radius, two explosion sounds. No fire.

### Auto-step, as built (small decisions, #967)
- Numbers: `config/runes.yml`.
- Step height 1 / 1.5 / 2 blocks (a vanilla player steps 0.6). Sneaking turns it off at once.
- With Worm Form (or any other step height) the highest value counts (`AttributeLayers.raiseTo`).
- A small puff and a soft hop on each step higher than a vanilla one (small decision).
- It has **no Job yet**, like Ground Slam.
- Not built yet: taking effect on the mount.

### Elytra, as built (small decisions, #970)
- Numbers: `config/runes.yml`. It has **no Job yet**, like Ground Slam.
- The chestplate gets the vanilla `glider` component, written at every redraw. The game does the rest.
- **As a vanilla elytra, the wings stop at 1 durability left**, so gliding alone never makes the chestplate Broken.
- **Wings show only while gliding** (#974). A vanilla wings layer also shows on the ground, so the worn chestplate takes a second equipment file, `<asset>_gliding` (the same chestplate + the wings), only in the air.
  - Every Rune chestplate has one. A new armor line: run `export_all.py agility` (a test fails without it).
  - The other chestplates get the Elytra Rune wings. Icarus gets its own (`icarus_gliding`, ready for when it is built).
  - Only the look changes. It is undone when the glide ends, or the piece is taken off, dropped, or the player dies or quits (and on join, after a crash).
- With Double Jump, the wings open once no jump is left.

## Faster gliding (Alfred, 2026-12-22; built, #1004)
- **A faster player also glides faster: +25% speed = 25% faster gliding** than the same flight without the bonus.
- **Every speed bonus counts together:** Swiftness, the Gale Hood and Trousers, a vanilla Speed potion, and any future source (it reads the movement speed attribute, not a list).
- **Sprinting and slowdowns do not count.** Gliding is never slower than vanilla.
- **Rockets and the gliding Dash get the same %.**
- Any wings count (vanilla elytra, Elytra Rune, later Icarus). No design cap.

As built (small decisions):
- **Gliding:** no velocity is sent. The player's gravity is raised by the same % while they glide. The player's own game computes the flight, so it is smooth.
  - Same flight path, only faster: you go as far for the same height, and lose height faster per second.
  - No snowball: long level flight settles at a stable speed.
- **Rockets:** gravity does not change a rocket's push, so the server sets the velocity along the look while the rocket flies (a normal rocket = 1.7 blocks per tick, `agility.glide.rocket-speed`).
- A speed bonus from holding something counts too (a dagger in hand).
- Because you really go faster, hitting a wall hurts more, and a Dive Bomb is easier to reach.
- **Slow Falling:** vanilla limits gravity, so there is no gliding bonus while falling with it.
- **Technical limit:** Minecraft caps gravity at 1 (12.5 times normal), so gliding stops getting faster above +1150%.

## Gear
- No tool.
- Vanilla elytras stay usable, with no Capacity and no Runes. They are not Locked Gear (Alfred, 2026-11-29).
- **Removed:** the "Élan" armor set. 1.1 has no Job armor, and Gale is the movement line.
- **No Rune Elytras** (Alfred, 2026-12-22; replaces the named elytra line of 2026-11-29). The Legendary **Elytra Rune** makes any Rune chestplate glide instead.
- The Elytra Rune can come from any Cache that gives Agility Runes, so flying before the End is possible but very rare. Accepted.
- **No Agility Relic for now** (Alfred, 2026-12-22).

### Icarus (Alfred's idea, 2026-12-22; working name)
- **A craftable Legendary chestplate: the Upgrade of the Legendary Gale Tunic.** Not a Relic, because it is crafted.
- **Trait:** built-in wings (same effect as the Elytra Rune), built-in Rank 5 Dash (10 blocks, 4 s; Alfred), and it keeps the Gale Tunic's Trait (no fall damage). Nothing else is built in: Take-off stays a Rune.
- A Dash Rune adds its blocks on top: with a Rank 3 Rune, 16 blocks every 4 s.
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
- They only give Milestone Caches: Agility has no recipe to unlock. **Built.**

## Textures needed (Claude Design first)
- **Done (2026-12-22):** logos of the 9 new Runes, see `../art-direction.md`, "Agility Runes" (Dash, Auto-step, Charged Jump, Moon Jump, Ground Slam, Wall Climb, Take-off, Dive Bomb, Elytra).
- **Drawn (2026-12-22, #955), in the pack:** Icarus (animated icon, worn chestplate, wings) and the wings of the Elytra Rune, see `../art-direction.md`, "Icarus and the wings". The wings show in game while gliding (**built**, #974).
- The Agility Job icon already exists.

## Later, not in this Job
- **Teleportation and ender pearls** (Pearl Rider, Blink, Recall...): they belong to a future hidden **Magic** Job, unlocked with the Laser, as magic x agility combos (Alfred, 2026-12-22).
- Not chosen for now: wall run, wall jump, slide, grappling hook, hover, tandem, mount Runes, other boat Runes.
- No Agility Allay Rune for now (Alfred, 2026-12-22). Idea kept: an Allay that catches the player before a deadly fall.
