# ── Build stage ──────────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app
COPY src/ src/
RUN mkdir -p bin && javac -d bin src/*.java

# ── Run stage ─────────────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Compiled classes
COPY --from=build /app/bin/ bin/

# Web UI (served by GameServer at runtime)
COPY static/ static/

# RL state files — mount /app as a volume to persist changes across restarts:
#   docker run -p 8080:8080 -v "$(pwd)/data:/app" checkers
COPY epsilon.txt games_played.txt ./

EXPOSE 8080

# Default: web UI mode (open http://localhost:8080 in your browser)
# To run the CLI game:    docker run -it checkers App
# To run the RL trainer:  docker run -it checkers Trainer
ENTRYPOINT ["java", "-cp", "bin"]
CMD ["GameServer"]
