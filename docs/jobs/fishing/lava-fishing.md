# Lava fishing: build decisions

The rules are in `../fishing.md`, "Fishing Spots" and "Runes". Numbers: `config/lava_fishing.yml`. Code: `gameplay.fishing.LavaBobbers`. Small decisions, can be tuned.

## Nether spots
- Same rules as any spot (3x3, 2 deep, air above), in lava, in the five Nether biomes. No sky needed.
- Lava anywhere else never gets a spot.
- Look: a ring of blue soul flames (easy to see on lava), lava pops and smoke. Code: `visuals.feedback.LavaFishingLook`.

## Who can fish in lava
- The rod in the **main hand** must give the effect `lava_fishing`: the Lava Fishing Rune (Epic, Max Rank 1). The Magma rods bind the same effect.
- Without it, the bobber **burns** (smoke and a hiss) as soon as it touches lava.
- Losing the effect while the bobber floats (Rune removed) also burns it.

## The bobber
Vanilla bobbers only float and bite in water. The cheapest way that looks right:

1. The bobber **rides an empty item display** just above the lava surface. A passenger does not move by itself, so there is no sinking and no jitter, also on the player's screen. No resource pack, no packets.
   - **It never enters the lava block** (`fishing.lava.float-height` minus `bite-dip` stays at 1.03 or more). The player's game sets a bobber that touches lava on fire by itself, and the server cannot hide it. A riding bobber still drops 0.03 each tick before it is put back.
2. The bite is timed by the plugin, with the bobber's own wait and lure times (so faster-bite effects work in lava too). A `BiteSpeed` (Golden Spot) speeds up this countdown, not the catch window.
3. The plugin fires the vanilla fishing events (lured, bite, missed, caught). The spot rule, loot, XP and Quests need nothing special.

- A bite: the bobber dips, with a splash and a lava pop. It can be caught for 1 to 2 s, like in vanilla.
- A catch costs the rod 1 durability and gives 1 to 6 vanilla XP, like in vanilla (`fishing.lava.catch-xp-min` and `catch-xp-max`).
- The bobber is removed when the player leaves, dies, changes hotbar slot, or goes too far.

## The catch
- The item flies to the player and **cannot burn** (invulnerable, no flames).
- If it has not arrived after 1.5 s (it hit a ledge), it is brought to the player.
- If the player leaves or dies before that, the catch is removed: no loot, as in vanilla. Nobody else can pick it up later.

## Loot
- The shared table. Only the fish change with the spot family.
- **Fish are exclusive to their environment:** lava gives only lava fish, never a water fish. Water never gives a lava fish.
- The 3 lava fish (kind weight): Magma Fish `magma_fish` (60), Ghostray `ghostray` (25), Bone Pike `bone_pike` (15). Code: `content.rewards.NetherFishModule`.
- Sizes, cooking and effects are the same as for water fish: `fish-sizes.md`, `cooked-fish.md`.
- Paper base: a raw lava fish cannot be eaten, nor cooked into a vanilla fish. It has no vanilla use (cats, trades, brewing). Cooked, it is a vanilla cooked cod with its own look.
