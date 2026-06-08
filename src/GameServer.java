import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.concurrent.Executors;

/**
 * HTTP server that serves the Checkers web UI and a simple REST API.
 *
 * Endpoints:
 *   GET  /            → serves static/index.html
 *   GET  /api/state   → current board state as JSON
 *   POST /api/move    → {"startX":r,"startY":c,"endX":r,"endY":c}  (human/Black)
 *   POST /api/reset   → start a new game
 */
public class GameServer {

    // ── Shared game state ────────────────────────────────────────────────────
    private static Board     board;
    private static ABPlayer  aiPlayer;
    private static boolean   isRedTurn; // false = human (Black), true = AI (Red)
    private static boolean   gameOver;
    private static String    winner;

    /** Guards all access to the mutable game state. */
    private static final Object LOCK = new Object();

    // ── Entry point ──────────────────────────────────────────────────────────
    public static void main(String[] args) throws IOException {
        resetGame();

        int port = (args.length > 0) ? Integer.parseInt(args[0]) : 8080;
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/api/state",  new StateHandler());
        server.createContext("/api/move",   new MoveHandler());
        server.createContext("/api/reset",  new ResetHandler());
        server.createContext("/",           new StaticHandler());   // must be last (catch-all)

        server.setExecutor(Executors.newFixedThreadPool(4));
        server.start();
        System.out.println("Checkers UI → http://localhost:" + port);
    }

    // ── Game helpers ─────────────────────────────────────────────────────────
    private static void resetGame() {
        board     = new Board();
        aiPlayer  = new ABPlayer(true);  // AI plays Red
        isRedTurn = false;               // Black (human) moves first
        gameOver  = false;
        winner    = null;
    }

    /** Returns the winning side name, or null if the game is still ongoing. */
    private static String computeWinner() {
        if (!board.hasPieces(true))  return "Black";
        if (!board.hasPieces(false)) return "Red";
        return null;
    }

    // ── JSON serialisation ───────────────────────────────────────────────────
    private static String stateJson() {
        StringBuilder sb = new StringBuilder(512);
        sb.append("{");
        sb.append("\"isRedTurn\":").append(isRedTurn).append(',');
        sb.append("\"gameOver\":").append(gameOver).append(',');
        sb.append("\"winner\":");
        if (winner == null) sb.append("null");
        else sb.append('"').append(winner).append('"');
        sb.append(',');
        sb.append("\"redCaptures\":").append(board.getRedCaptures()).append(',');
        sb.append("\"blackCaptures\":").append(board.getBlackCaptures()).append(',');

        // Board 8×8
        sb.append("\"board\":[");
        for (int row = 0; row < 8; row++) {
            sb.append('[');
            for (int col = 0; col < 8; col++) {
                Piece p = board.getPiece(row, col);
                if (p == null) {
                    sb.append("null");
                } else {
                    sb.append("{\"isRed\":").append(p.isRed())
                      .append(",\"isKing\":").append(p.isKing()).append('}');
                }
                if (col < 7) sb.append(',');
            }
            sb.append(']');
            if (row < 7) sb.append(',');
        }
        sb.append("],");

        // Valid moves for the current player
        sb.append("\"validMoves\":[");
        if (!gameOver) {
            List<int[]> moves = board.getValidMoves(isRedTurn);
            for (int i = 0; i < moves.size(); i++) {
                int[] m = moves.get(i);
                sb.append('[').append(m[0]).append(',').append(m[1]).append(',')
                  .append(m[2]).append(',').append(m[3]).append(']');
                if (i < moves.size() - 1) sb.append(',');
            }
        }
        sb.append("]}");
        return sb.toString();
    }

    // ── HTTP utilities ────────────────────────────────────────────────────────
    private static void sendJson(HttpExchange ex, int code, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void sendError(HttpExchange ex, int code, String msg) throws IOException {
        sendJson(ex, code, "{\"error\":\"" + msg + "\"}");
    }

    /** Reads a single integer field from a flat JSON object without a library. */
    private static int jsonInt(String json, String key) {
        String needle = '"' + key + "\":";
        int idx = json.indexOf(needle);
        if (idx < 0) throw new IllegalArgumentException("Missing key: " + key);
        idx += needle.length();
        int end = idx;
        while (end < json.length() && (Character.isDigit(json.charAt(end)) || json.charAt(end) == '-')) end++;
        return Integer.parseInt(json.substring(idx, end));
    }

    // ── Handlers ──────────────────────────────────────────────────────────────

    /** Serves files from the ./static/ directory. */
    static class StaticHandler implements HttpHandler {
        private static final File STATIC_DIR;
        static {
            try {
                STATIC_DIR = new File("./static").getCanonicalFile();
            } catch (IOException e) {
                throw new ExceptionInInitializerError(e);
            }
        }

        @Override
        public void handle(HttpExchange ex) throws IOException {
            String path = ex.getRequestURI().getPath();
            if (path.equals("/") || path.equals("/index.html")) {
                path = "/static/index.html";
            } else {
                path = "/static" + path;
            }

            // Resolve and guard against path traversal
            File requested = new File("." + path).getCanonicalFile();
            if (!requested.getCanonicalPath().startsWith(STATIC_DIR.getCanonicalPath())) {
                byte[] body = "Forbidden".getBytes(StandardCharsets.UTF_8);
                ex.sendResponseHeaders(403, body.length);
                ex.getResponseBody().write(body);
                ex.getResponseBody().close();
                return;
            }

            if (!requested.exists() || !requested.isFile()) {
                byte[] body = "Not Found".getBytes(StandardCharsets.UTF_8);
                ex.sendResponseHeaders(404, body.length);
                ex.getResponseBody().write(body);
                ex.getResponseBody().close();
                return;
            }

            byte[] bytes = Files.readAllBytes(requested.toPath());
            String ct = path.endsWith(".html") ? "text/html; charset=utf-8"
                      : path.endsWith(".css")  ? "text/css"
                      : path.endsWith(".js")   ? "text/javascript"
                      : "application/octet-stream";
            ex.getResponseHeaders().set("Content-Type", ct);
            ex.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    /** GET /api/state */
    static class StateHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            if (!"GET".equals(ex.getRequestMethod())) {
                ex.sendResponseHeaders(405, -1);
                return;
            }
            synchronized (LOCK) {
                sendJson(ex, 200, stateJson());
            }
        }
    }

    /** POST /api/move — human (Black) submits a move; AI reply is automatic. */
    static class MoveHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            if (!"POST".equals(ex.getRequestMethod())) {
                ex.sendResponseHeaders(405, -1);
                return;
            }

            String body;
            try (InputStream is = ex.getRequestBody()) {
                body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            }

            int startX, startY, endX, endY;
            try {
                startX = jsonInt(body, "startX");
                startY = jsonInt(body, "startY");
                endX   = jsonInt(body, "endX");
                endY   = jsonInt(body, "endY");
            } catch (Exception e) {
                sendError(ex, 400, "Invalid request body");
                return;
            }

            synchronized (LOCK) {
                if (gameOver) {
                    sendError(ex, 400, "Game is already over");
                    return;
                }
                if (isRedTurn) {
                    sendError(ex, 400, "Not your turn");
                    return;
                }

                // ── Human (Black) move ──────────────────────────────────────
                Integer[] moved = board.movePiece(startX, startY, endX, endY, false, false);
                if (moved[0] == null) {
                    sendError(ex, 400, "Invalid move");
                    return;
                }

                winner = computeWinner();
                if (winner != null) {
                    gameOver = true;
                    sendJson(ex, 200, stateJson());
                    return;
                }

                // ── AI (Red) reply ──────────────────────────────────────────
                isRedTurn = true;
                try {
                    int[] aiMove = aiPlayer.getMove(board);
                    board.movePiece(aiMove[0], aiMove[1], aiMove[2], aiMove[3], true, false);
                } catch (Exception e) {
                    // AI has no moves — human wins
                    winner = "Black";
                    gameOver = true;
                    sendJson(ex, 200, stateJson());
                    return;
                }

                winner = computeWinner();
                if (winner != null) {
                    gameOver = true;
                } else {
                    isRedTurn = false;
                }

                sendJson(ex, 200, stateJson());
            }
        }
    }

    /** POST /api/reset */
    static class ResetHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            if (!"POST".equals(ex.getRequestMethod())) {
                ex.sendResponseHeaders(405, -1);
                return;
            }
            synchronized (LOCK) {
                resetGame();
                sendJson(ex, 200, stateJson());
            }
        }
    }
}
