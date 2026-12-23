# Lure and Luck of the Sea: build decisions

The rules are in `../fishing.md`, "Runes". Numbers: `config/lure.yml`, `config/luck_of_the_sea.yml`, `config/bite_speed.yml`. Small decisions, can be tuned.

Ids: Runes `lure` and `luck_of_the_sea`, effects `bite_speed` and `fishing_luck` (rods bind the same effects).
French names are the vanilla ones: Appât, Chance de la mer.

- **Only the rod in the main hand counts.** Its Trait and Runes add up.
- **Bite speed** shortens the vanilla wait for a bite (5 to 30 s). The fish then swims to the bobber as in vanilla.
- **Floor:** the wait never drops under 20% of vanilla (`fishing.bite.min-wait-percent`), so 1 to 6 s at best.
- Bite speed is set **when the line is cast**. Luck is read **when the catch is reeled in**.
- So casting with a Lure rod and reeling with a Luck rod gives both. **Accepted:** it gives the same as one rod with both Runes.
- **Luck** only changes which entry comes inside a kind, never the share of a kind (`loot.md`).
- No hidden vanilla enchantment on the rod.
