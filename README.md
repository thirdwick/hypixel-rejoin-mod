# Hypixel Rejoin

Client-side Forge 1.8.9 mod with OneConfig settings.

## Usage
- Tracks recent Hypixel games; lobby visits are not re-queue targets.
- Use `/rejoin` or the quick re-queue keybind to return to the most recent supported game. The keybind starts unbound.
- Enable confirmation to require a second key press or `/rejoin confirm` within 10 seconds. Use `/rejoin list` to view recent games.
- The mod checks game mode with `/locraw` on Hypixel world changes. It sends `/play` only when you request a re-queue.

## Build
Requires JDK 17. Run `gradlew.bat build`.
The distributable jar is written to `build/libs/` with the `-all.jar` classifier.
