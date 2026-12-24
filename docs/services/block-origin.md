# Block origin

- **You need to:** know if a broken block was placed or bone-mealed.
- **Use:** `event.origin()` (`BlockOrigin`) on `RuneBlockBreakEvent`; `origin.mayMultiply()`.
- **Never:** Reading `BlockTracker` tags in a drop / Find listener.
