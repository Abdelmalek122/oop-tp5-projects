# Snake Game

Project 2 is a Java Swing version of Snake played on a 24 × 18 board. Eat fruit to grow, avoid the walls, stones, and your own body, and try to get onto the local top-five leaderboard.

## Build & Run

You need JDK 17 or newer. On Windows, double-click `run.bat`. The first launch may download Maven and project dependencies.

To launch from a terminal:

```bash
mvnw.cmd compile exec:java
```

On macOS or Linux, use `./mvnw compile exec:java`. Run the tests with `mvnw.cmd test` on Windows or `./mvnw test` elsewhere (81 JUnit tests).

High scores are stored in `data/highscores.csv` relative to the working directory.
Pass `-Dorchard.snake.scores=<path>` to use a different file:

```bash
mvnw.cmd -Dorchard.snake.scores=C:/temp/scores.csv compile exec:java
```

## Features

- **Classic Snake rules:** steer a growing snake around the grid; fruit grows the
  snake by one segment and is worth 10 points; food always respawns on a free cell.
- **Three ways to lose:** walls, stone obstacles, and your own body end the run.
  A 180° reversal is rejected, and a two-turn input buffer makes quick corners
  responsive. Chasing your own tail is legal because the tail vacates its cell on
  the same tick.
- **Ready, pause, restart:** the game opens in a *Ready* state and waits for your
  first direction key. `P` pauses or resumes (queued turns survive a pause), `R`
  resets everything and starts a fresh run immediately.
- **Levels and difficulty:** every 3 fruits advance a level (max level 8), add 3
  more stones (4 at level 1 up to a cap of 25), and speed up the tick from 160 ms
  down to 65 ms. New stones never spawn inside a 2-cell guard around the snake's
  head, on the snake, or on/next to the fruit.
- **Different runs:** food and stones are placed with `java.util.Random`, so
  every run differs; a win condition triggers if the snake ever fills the board
  ("Orchard full!").
- **Generated sound:** start, eat, level-up, pause, and game-over effects are
  synthesized as 16-bit PCM tones at runtime (`javax.sound.sampled`) — no audio
  files. Playback runs on a daemon thread and degrades silently without an audio
  device.
- **Persistent top five:** positive scores are saved to `data/highscores.csv`
  (score, level, date), sorted by score, then level, then newest date. The loader
  tolerates malformed or hand-edited files, and only the first game over of a run
  is recorded.
- **Orchard After Dark theme:** deep pine surfaces, a cream-to-green snake with
  directional eyes and a flicking coral tongue, pulsing fruit halo, beveled slate
  stones, honey-gold focus ring and accents, and keycap-style control hints.

## Controls

| Action | Keys |
|---|---|
| Start / steer | Arrow keys or `W A S D` (AZERTY: `Z Q S D` physical positions work too) |
| Pause / resume | `P` |
| Restart run | `R` |

The board holds keyboard focus (gold outline); clicking the board restores focus
after switching windows.

## Project Structure

```text
snake-game/
├── README.md
├── pom.xml                       # Java 17, JUnit 5, exec-maven-plugin
└── src/
    ├── main/java/fr/ensta/tp5/snake/
    │   ├── SnakeApp.java                 # entry point (EDT)
    │   ├── model/
    │   │   ├── GameModel.java            # rules, state machine, levels, spawning (no Swing)
    │   │   ├── Snake.java                # head-first body, growth, tail-vacating collision
    │   │   ├── Direction.java            # UP/DOWN/LEFT/RIGHT with dx, dy, opposite()
    │   │   ├── Cell.java                 # immutable (col, row)
    │   │   ├── Food.java                 # immutable food record
    │   │   ├── Obstacle.java             # immutable obstacle record
    │   │   ├── GameState.java            # READY, RUNNING, PAUSED, GAME_OVER
    │   │   └── TickResult.java           # moved, ateFood, leveledUp, gameOver
    │   ├── score/
    │   │   ├── HighScore.java            # record + "best first" ordering
    │   │   └── HighScoreManager.java     # tolerant CSV load, top-5 insert, atomic-ish save
    │   ├── audio/
    │   │   └── SoundPlayer.java          # PCM tone synthesis + async SourceDataLine playback
    │   ├── theme/
    │   │   └── GameTheme.java            # palette, font fallbacks, card/keycap painters
    │   └── view/
    │       ├── GameFrame.java            # window, Timer loop, controller, high-score/sound wiring
    │       ├── GamePanel.java            # Graphics2D board, overlays, focus ring, key mapping
    │       └── SidebarPanel.java         # ScoreCard, HighScoresCard, ControlsCard
    └── test/java/fr/ensta/tp5/snake/
        ├── model/                        # SnakeTest, GameModelTest, GameModelFlowTest
        ├── score/                        # HighScoreTest, HighScoreManagerTest
        └── audio/                        # SoundPlayerTest
```

## How it is put together

- **Model:** `GameModel` is the single source of truth. It has no Swing imports
  and takes an injectable `Random`, so tests step it tick by tick with exact,
  deterministic layouts.
- **View:** `GamePanel` only reads the model and paints the board with
  `Graphics2D`; `SidebarPanel` holds three custom-painted cards; `GameFrame`
  composes the fixed 1068 × 636 layout and a `HeaderPanel` status pill.
- **Controller:** `GameFrame` owns the `javax.swing.Timer`, translates
  `GamePanel.InputListener` callbacks into model calls, adjusts the timer delay
  on level-ups, records scores once per run, and triggers sound effects from
  `TickResult`.
- **Theme:** `GameTheme` centralises the palette, antialiasing hints, font
  fallbacks (Bahnschrift / Segoe UI / Cascadia Mono), rounded cards, and two-tone
  keycaps.

## Verification

- `mvnw.cmd test` — 81 tests, 0 failures (rules, collisions, level curve, high-score
  persistence and corruption handling, PCM synthesis).
- `mvnw.cmd compile exec:java` — launched on Windows with a real window; verified
  start from Ready, fruit pickup and growth, level-ups with extra stones and
  faster ticks, pause/resume, game over overlay, top-five CSV persistence, and
  restart with `R`.
