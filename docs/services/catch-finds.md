# A Find from a fishing catch

- **You need to:** add a Find that comes from a catch.
- **Use:** `FindDef` with `FindSource.CATCH` (`source: catch` in `finds.<id>`), added to `FishingLoot` as a `Kind.FINDS` entry for its spot families, with the Find's `chance` as weight. See `content.finds.FishingFindsModule`.
- **Never:** a roll in a fishing listener. `FindEngine` never rolls this source.
