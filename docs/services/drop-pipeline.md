# Change drops

- **You need to:** change block drops (Smelt, Fortune, multiply, send to the inventory).
- **Use:** `DropPipeline.register(Stage.REPLACE / MULTIPLY / ROUTE, step)`.
- **Never:** a `BlockDropItemEvent` handler.
