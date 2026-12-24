# Hide the held tool

- **You need to:** hide the held tool while a Rune is active.
- **Use:** `RuneSpec.hidesTool()` + `ToolHider.activeWhen(runeId, player -> isActive)` (`gameplay.runes`). Model `rune:hidden`; it restores itself on end, slot change, move, drop, join. A Relic Trait with no Rune: `ToolHider.hideWhen((player, tool) -> …)` (God Emperor of Sand).
- **Never:** Your own `setItemModel`, your own restore.
