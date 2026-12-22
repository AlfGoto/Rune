# Quest Types: amounts and conditions

- **You need to:** count an amount instead of 1 per action (blocks moved), or only draw a Quest Type for some players (wings).
- **Use:** `QuestType.measuredBy(event -> amount)` and `.onlyDrawnFor(player -> …)` (`gameplay.quests`).
- **Never:** your own `JobActionEvent` listener that adds Quest progress, or a redraw after the draw.
