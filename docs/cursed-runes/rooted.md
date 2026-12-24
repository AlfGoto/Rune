# Cursed: Rooted (#1082)

Small decisions taken while building. The design itself: `docs/cursed-runes.md`.

- **Walking is a horizontal move.** A move up or down counts only while gliding, swimming, climbing or flying: a jump on the spot keeps you still. Being pushed, riding and boats count as moving.
- The position is read every 2 ticks. Still after `still-seconds` (0.5).
- **The bonus adds to the other bonuses** (Stacking). **The curse comes after**, and multiplies the result.
- The price is the power x `price-ratio` (0.5).
- On a weapon: Attack Speed (hits, draw, reload, wand and laser clock, copies). On a tool: mining speed. An axe gets both.
- Mining: the speed changes in the middle of a block when you start or stop walking.
- Look (`RootedLook`): a ring of hanging roots around the feet, only with the item in hand. No sound.
