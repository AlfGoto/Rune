# Allay Squire, Allay Marksman, Allay Medic

Part of `../combat-archery.md`. Numbers live in config. The Allay itself: `../../allay.md`.

- **Q45. Combat Allay target:** Allay Squire and Allay Marksman go for the **hostile mob nearest to the player**.
- **Allay Squire and Allay Marksman: Epic, no Rank** (chosen with the textures, validated by Alfred 2026-12-20).
- **Q10/Q32. Allay Squire** (sword-like weapons): the Allay attacks with that weapon and its effects. **Its own copy of the attack cooldown**: it hits whenever its bar is full, whatever the player does.
  - Code: a 1-tick `Heartbeat` beat on the weapon in the hotbar or offhand (`ActiveEffects.allayTool`, D34): held or not. `WeaponCopy.advance` is its own attack bar. At a full bar it picks the nearest hostile mob to the player (`ZapTargets`, `runes.allay_squire.range` = 16 blocks), sends the Allay (`AllayService.send`) and hits with `WeaponCopies.hit` when it arrives. No mob, or Allay still away: the bar waits full.
  - Works from any weapon in the hotbar or offhand, held or not (D34: the best one wins).
- **Q19/Q32. Allay Marksman** (bow-like weapons): the Allay shoots with that weapon and its effects, whenever its own copy of the bow is fully drawn (or its laser cooldown is ready).
  - Code: `content.runes.AllayMarksmanModule`, config `runes.allay_marksman`. A 1-tick `Heartbeat` beat on the weapon in the hotbar or offhand (`ActiveEffects.allayTool`, D34): held or not. The Allay shoots **from where it is** (no trip), with a `WeaponCopy`.
  - **Effects carried:** Damage %, Attack Speed, Multishot, Wither, Laser, Homing (arrows), Longbow fast arrows, Repeater's 3 bolts, Phoenix burst, Ghast / Sunfire fireball (its own count), a wand's own laser. Kills give Archery XP and count for Quests with that weapon.
  - Small decisions: range **16** blocks from the player; only a mob **the Allay can see**; the first shot is ready at once; a ready shot waits while there is no mob (it looks again every **5 ticks**). **No ammo, no durability** used. Arrows aim at the middle of the mob, raised for gravity.
  - Small decisions: **Multishot = a cone** like the player's own shot (the "different mobs" rule is the bow turret's). Repeater bolts leave **10 ticks** apart (`bolt-gap-ticks`), so all three hit; the reload starts after the last. A laser uses the laser cooldown (Laser Rune) or the wand's Attack Speed; the player's Recharge does not apply.
  - Small decisions: **an Allay shot only hurts hostile mobs.** Arrows fly through everything else (player, pets, villagers, Allays); beams, fire burst and fireball skip them.
  - `CopyShotEvent` also reaches the bow turret: it now gets the Longbow's fast arrows and the Phoenix burst.
  - Not carried: Scoped Bow's zoom and glow (they are for the player's own eyes); homing beams (the Allay already aims them at the mob).
- **Q18/Q32. Allay Medic** (player, Rare): throws **Instant Health I** at its player when not at full health. Cooldown **5 / 4 / 3 / 2 s** by Rank, Max Rank 4.
  - Code: a 4-tick `Heartbeat` beat checks health and the `CooldownService` key `allay_medic`. It needs the Allay present.
  - The heal is the vanilla Instant Health I effect on the player only (2 hearts). The "throw" is a particle arc (`allay_medic` preset), not a real potion entity, so it never heals mobs or other players.
  - The Allay holds a splash potion. Config `runes.allay_medic`.
- Allay Rune names start with "Allay" (existing rule, `CONTEXT.md`): Squire, Marksman, Medic are **Allay Squire, Allay Marksman, Allay Medic**.
