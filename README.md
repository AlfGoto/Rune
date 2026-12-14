# Rune

An RPG layer for Minecraft: players level Jobs by playing, and customise themselves and their gear with Runes.

Rune is a Paper server plugin. Players join with a vanilla client. See `CONTEXT.md` and `docs/` for the design.

## Requirements

- Java 25
- No other install: Gradle comes from the wrapper.

## Build

```
./gradlew build
```

The plugin jar is in `build/libs/`.

## Run a local server

```
./gradlew runServer
```

- Starts Paper with the plugin in the `run/` folder.
- Look for `Rune enabled` in the log.
- Join `localhost` with a vanilla client.
- First run: accept the EULA in `run/eula.txt`, then run it again.

## Minecraft version

It lives in **one** place: `minecraftVersion` in `gradle.properties`.

## Other game versions (ViaVersion)

**Players on older game versions can join.** Install two free plugins on the server:

- **ViaVersion**
- **ViaBackwards**

Rules:

- The server stays on the **latest Minecraft version** (see `gradle.properties`).
- The oldest client is **1.21.4**. Items use the 1.21.4+ model format. Older clients would see plain paper.
- There is **no legacy resource pack**.

## License

MIT, see `LICENSE`.
