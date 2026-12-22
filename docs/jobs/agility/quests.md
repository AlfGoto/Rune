# Agility Quests

Design: `../agility.md`, "Quests". Numbers: `config/agility_quests.yml`. Decisions taken while building (#976), all small:

- **Names:** Run, Swim, Boat, Climb, Glide (FR: Courir, Nager, Bateau, Grimper, Planer). Icons: leather boots, water bucket, oak boat, ladder, elytra.
- **Run** is the on foot Quest: walking, sprinting and jumping. **Mounts count for no Quest** (not in the list).
- Progress moves in the same groups as the XP (10 blocks). Blocks moved just before the Quest was drawn can be part of the first group.
- **Wings** = an elytra, or a chestplate with the `glider` component (Elytra Rune), worn when the Quest is drawn (new or rerolled). A Glide Quest already drawn stays when the wings come off.
- The action bar shows the Quest progress, like every other Quest.
