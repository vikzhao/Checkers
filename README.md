# Vicky's Checkers Demo

A browser-playable Checkers game with an AI opponent, built as a college project to explore classical and reinforcement-learning game-playing agents.

You play as **Black**. The AI plays as **Red** using a minimax Alpha-Beta search. A second agent — the RL Player — can be trained separately and learns entirely through self-play.

---

## Project Structure

```
src/
  App.java          # CLI entry point (text-based game loop)
  GameServer.java   # HTTP server — serves the web UI + REST API
  Board.java        # Board state, move validation, piece management
  Piece.java        # Piece model (colour, king status)
  Player.java       # Abstract base class for all players
  ABPlayer.java     # Minimax + alpha-beta pruning AI (your opponent)
  RLPlayer.java     # Q-learning reinforcement learning agent
  Trainer.java      # Runs RLPlayer vs ABPlayer training sessions
  RandomPlayer.java       # Moves randomly (baseline)
  SemiRandomPlayer.java   # Mostly random, prefers captures
static/
  index.html        # Single-file web UI (drag-and-drop board)
Dockerfile          # Multi-stage build; defaults to web server mode
epsilon.txt         # Persisted RL exploration rate
games_played.txt    # Total training games completed across sessions
```

---

## Running with Docker (recommended)

### Web UI
```bash
docker build -t checkers .
docker run -p 8080:8080 checkers
# open http://localhost:8080
```

### CLI game (text-based)
```bash
docker run -it checkers App
```

### RL training
```bash
# Mount a local directory to persist the Q-table and epsilon between runs
docker run -it -v "$(pwd)/data:/app" checkers Trainer
```

---

## How the AI Works

### Alpha-Beta Player (`ABPlayer`)
The opponent uses **minimax search with alpha-beta pruning** to depth 5. It evaluates board positions by weighing:
- Piece count (kings worth more than regular pieces)
- Mobility (number of available moves)
- Capture threats and danger exposure
- Advancement toward king promotion

Mandatory jumps are enforced — if a capture is available it will always be taken.

### Reinforcement Learning Player (`RLPlayer`)
The RL agent learns via **Q-learning** — a model-free algorithm that maps `(board state, move)` pairs to expected cumulative rewards. Key design choices:

| Parameter | Value |
|---|---|
| Learning rate α | 0.5 |
| Discount factor γ | 0.9 |
| Starting epsilon | 1.0 (fully random) |
| Min epsilon | 0.05 |
| Epsilon decay | 0.99995 per game |
| Move limit per game | 100 (draw penalty applied) |

**Reward shaping:** positive rewards for captures and king promotions; negative rewards for losing pieces, losing the game, and repetitive play that hits the move limit.

**Persistence:** after each training session the Q-table is written to `qtable.csv` and the current epsilon to `epsilon.txt`, so training can be resumed across container runs.

> **Current training state:** ~1,021,210 games played — epsilon has decayed to ≈ 0.05 (near-fully exploitative).

---

## Web UI Controls

| Action | How |
|---|---|
| Select a piece | Click any black piece |
| Move | Click a highlighted green square, or drag-and-drop |
| New game | Click **New Game** |
| Rules & about | Click **ℹ How to Play & About** |

---

## Tech Stack

- **Java 21** — no external dependencies; HTTP server uses the built-in `com.sun.net.httpserver`
- **Docker** — multi-stage build (`eclipse-temurin:21-jdk-alpine` → `eclipse-temurin:21-jre-alpine`)
- **Vanilla HTML/CSS/JS** — zero frontend dependencies

