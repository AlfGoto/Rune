# Repeater with firework rockets

Decided with Alfred (2026-12-23, #1021): one reload with a rocket = **3 rockets**, one per click.

## Rules
- The reload uses **one** rocket.
- The 2nd and 3rd are the **same rocket** (same stars, same flight duration).
- Infinity rolls once, on the reload (it can save the rocket).
- The count is on the crossbow item, so a relog keeps it (like bolts).
- Bolts and rockets **never mix**: the next shot is a copy of the one just fired.

## Small decisions
- The number of rockets is the number of bolts (`traits.repeater.bolts`). No separate value.
- Each rocket shot costs the crossbow its usual vanilla durability.
- If the shot event gives no rocket item, it is rebuilt from the flying rocket's firework data.
- Runes on rockets are not part of this.
