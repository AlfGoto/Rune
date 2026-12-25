# Cursed: Glass (#1081)

Small decisions taken while building. The design itself: `docs/cursed-runes.md`.

- **Damage counts for every weapon hit:** melee, sweep, arrows, bolts, rockets, tridents, lasers, weapon copies, arrow lightning.
- **Either hand:** it is a player curse, so hits from the main hand and the off hand both count.
- **Not for what hurts by itself:** Zap, Allay Guardian, Thorns, crashes, Storm armor lightning, fire.
- Wither is a share of the hit, so it grows with it, once.
- Warden's Fang's flat extra is not multiplied, as for every damage %.
- **Max health:** cut after every other bonus (`AttributeLayers.cut`). When the Rune is removed, max health comes back; health does not refill.
- Look: a few glass shards and a tinkle on the mob hit; a heavier crack when an entity hits you (`GlassLook`). No crack for fire, fall or starvation.
- Textures: the Glass logos of the Cursed textures.
