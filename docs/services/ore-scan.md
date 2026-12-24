# Scan blocks in an area

- **You need to:** scan an area for ores or other blocks without lag.
- **Use:** `OreScan.findSlice(center, offsets, from, to, filter, out)`: call it once per slice from a `Heartbeat`, keep a per-player cursor. Skips unloaded chunks (never loads one); `filter` = natural-ore check. Other blocks (Leaf Clearer): `OreScan.findMatching(..., match, out)`.
- **Never:** a loop over `Shapes.sphere` in one tick, your own `isChunkLoaded` + `StoneFamily.isOre`.
