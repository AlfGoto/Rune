# An Allay action

- **You need to:** make the Allay do something (fly to a spot, act, fly back).
- **Use:** `AllayService.send(player, spot, held, atSpot)` (`held` = item in its hand, kept after the trip); each Allay Rune registers its item with `registerHeld(effectId, item)`; an action with no trip (the Allay Marksman shoots from where it is) shows its item with `show(player, item)`; break blocks in `atSpot` with `BlockBreaker.Options.ALLAY` (its drops and XP go to the player by themselves; replants use `Replanter`).
- **Never:** Moving the Allay yourself.
