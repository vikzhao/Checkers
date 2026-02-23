import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Scanner;
import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;


/**
 * This class represents the reinforcement learning player.
 */
public class RLPlayer extends Player{

    public int kingPromotions = 0;

    public Map<String, Map<String, Double>> qTable = new HashMap<>();

    private double alpha = 0.5;
    private double gamma = 0.9;
    public double epsilon = 1.0;

    private Random rand = new Random();

    public RLPlayer(boolean isRed) {
            super(isRed);
    }
    
    /**
     * Encodes the current board state into a string.
     * @param board The board.
     * @return The encoded board.
     */
    public String encodeBoard(Board board) {
        StringBuilder sb = new StringBuilder();
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece piece = board.getPiece(row, col);
                if (piece == null) {
                    sb.append('.');
                } else if (piece.isRed()) {
                    sb.append(piece.isKing() ? 'R' : 'r');
                } else {
                    sb.append(piece.isKing() ? 'B' : 'b');
                }
            }
        }
        return sb.toString();
    }

    /**
     * Converts moves to a string.
     * @param move The lsit of moves.
     * @return The string of moves.
     */
    private String moveToString(int[] move) {
        return move[0] + "-" + move[1] + "-" + move[2] + "-" + move[3];
    }

    /**
     * Uses epsilon greedy to get the best move
     * @param board
     * @return
     */
    public int[] getMove(Board board) {
        // Get state and init Q vals
        // Explore or exploit
        // Explore: choose rand move
        // Exploit: max val
        List<int[]> validMoves = getAllValidMoves(board, isRed());
    
        if (validMoves.isEmpty()) {
            return null; 
        } 

        String currentState = encodeBoard(board);

        // Init values
        qTable.putIfAbsent(currentState, new HashMap<>());
        Map<String, Double> stateActions = qTable.get(currentState);
        for (int[] move : validMoves) {
            String moveKey = moveToString(move);
            stateActions.putIfAbsent(moveKey, 0.0);
        }

        // Implement e greedy
        if (rand.nextDouble() < epsilon) {
            return validMoves.get(rand.nextInt(validMoves.size()));
        } else {
            // Pick best q val
            int[] bestMove = validMoves.get(0);
            double bestQVal = stateActions.get(moveToString(bestMove));

            for (int[] move : validMoves) {
                String moveKey = moveToString(move);
                double q = stateActions.get(moveKey);
                if (q > bestQVal) {
                    bestQVal = q;
                    bestMove = move;
                }
            }
            return bestMove;
        }
    }


    /**
     * FInds and validates al possible moves for a player given board state.
     * @param board The current board
     * @param isRed True if red player, otherwise false
     * @return The list of all possible moves
     */
    List<int[]> getAllValidMoves(Board board, boolean isRed) {
        List<int[]> jumpMoves = new ArrayList<>();
        List<int[]> regularMoves = new ArrayList<>();
    
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece piece = board.getPiece(row, col);
                if (piece != null && piece.isRed() == isRed) {
                    for (int[] dir : new int[][]{{1, 1}, {1, -1}, {-1, 1}, {-1, -1}}) {
                        int midRow = row + dir[0];
                        int midCol = col + dir[1];
                        int endRow = row + 2 * dir[0];
                        int endCol = col + 2 * dir[1];
    
                        // Check for jump
                        if (board.isValidMove(row, col, endRow, endCol, isRed)) {
                            jumpMoves.add(new int[]{row, col, endRow, endCol});
                        }
    
                        // Check regular move if no jump found yet
                        else if (board.isValidMove(row, col, midRow, midCol, isRed)) {
                            regularMoves.add(new int[]{row, col, midRow, midCol});
                        }
                    }
                }
            }
        }
    
        // If jumps exist, tak eit
        return !jumpMoves.isEmpty() ? jumpMoves : regularMoves;
    }
    
    /**
     * Updates q value with the max
     * @param oldBoard The old board
     * @param actionTaken The action taken
     * @param newBoard The new board
     * @param reward The reward
     */
    public void updateQ(Board oldBoard, int[] actionTaken, Board newBoard, double reward) {
        String state = encodeBoard(oldBoard);
        String actionKey = moveToString(actionTaken);
        String nextState = encodeBoard(newBoard);
    
        // Check q table states and actions
        qTable.putIfAbsent(state, new HashMap<>());
        qTable.putIfAbsent(nextState, new HashMap<>());
        qTable.get(state).putIfAbsent(actionKey, 0.0);
    
        // get max arg
        double maxArg = 0.0;
        Map<String, Double> nextStateActions = qTable.get(nextState);
        for (double qValue : nextStateActions.values()) {
            if (qValue > maxArg) {
                maxArg = qValue;
            }
        }
        
        // Update q
        double oldQ = qTable.get(state).get(actionKey);
        double newQ = oldQ + alpha * (reward + gamma * maxArg - oldQ);
 
        qTable.get(state).put(actionKey, newQ);
    }

    /**
     * Assigns the reward of the action
     * @param oldBoard The old board
     * @param newBoard The new board
     * @param isRedTurn Red player's turn if true
     * @param playerWon True if player won and flas eotherwise 
     * @return
     */
    public double getReward(Board oldBoard, Board newBoard, boolean isRedTurn, boolean playerWon) {
        // Game outcome +200 full elim, else +150
        if (playerWon) {
            if (!newBoard.hasPieces(!isRedTurn)) {
                return 200.0;  
            } else {
                return 150.0; 
            }
        }
    
        if (!newBoard.hasPieces(isRedTurn)) {
            return -100.0;  
        }
    
        // Track captures
        int oldRedCaptures = oldBoard.getRedCaptures();
        int oldBlackCaptures = oldBoard.getBlackCaptures();
        int newRedCaptures = newBoard.getRedCaptures();
        int newBlackCaptures = newBoard.getBlackCaptures();
    
        int capturedDiff = isRedTurn
            ? (newRedCaptures - oldRedCaptures)
            : (newBlackCaptures - oldBlackCaptures);
    
        double reward = 0.0;
        // reward captures
        if (capturedDiff > 0) {
            reward += capturedDiff * 90.0;  
        }
    
        // reward promotions
        int oldKings = isRedTurn ? oldBoard.getRedKings() : oldBoard.getBlackKings();
        int newKings = isRedTurn ? newBoard.getRedKings() : newBoard.getBlackKings();
        int promotionDiff = newKings - oldKings;
    
        if (promotionDiff > 0) {
            reward += promotionDiff * 50.0;  
        }
    
        // Slight penality for random moves
        if (capturedDiff == 0 && promotionDiff == 0) {
            reward = -1.0;
        }
    
        return reward;
    }
    
    
    

    /**
     * Saves q table to a file
     * @param filename The name of file
     */
    public void saveQTableCSV(String filename) {
        try (PrintWriter writer = new PrintWriter(new FileWriter(filename))) {
            // CSV header
            writer.println("state,action,qvalue");  
            for (Map.Entry<String, Map<String, Double>> stateEntry : qTable.entrySet()) {
                String state = stateEntry.getKey();
                for (Map.Entry<String, Double> actionEntry : stateEntry.getValue().entrySet()) {
                    String action = actionEntry.getKey();
                    double q = actionEntry.getValue();
                    writer.printf("%s,%s,%.8f%n", state, action, q);
                }
            }
            System.out.println("Q-table saved to " + filename + " (CSV)");
        } catch (IOException e) {
            System.err.println("Failed to save Q-table: " + e.getMessage());
        }
    }

    /**
     * Loads q table 
     * @param filename The name of the file
     */
    public void loadQTableCSV(String filename) {
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            qTable.clear();
            // Skip header
            String line = reader.readLine(); 
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(",", 3);
                if (parts.length < 3) continue;
                String state = parts[0];
                String action = parts[1];
                double qValue = Double.parseDouble(parts[2]);

                qTable.computeIfAbsent(state, k -> new HashMap<>()).put(action, qValue);
            }
            System.out.println("Q-table loaded from " + filename + " (CSV)");
        } catch (IOException e) {
            System.err.println("Failed to load Q-table: " + e.getMessage());
        }
    }


    public void saveEpsilon(String filename) {
        try (FileOutputStream fos = new FileOutputStream(filename)) {
            fos.write(Double.toString(epsilon).getBytes());
            System.out.println("Epsilon saved to " + filename);
        } catch (IOException e) {
            System.err.println("Failed to save epsilon: " + e.getMessage());
        }
    }

    public void loadEpsilon(String filename) {
    try (Scanner scanner = new Scanner(new FileInputStream(filename))) {
        if (scanner.hasNextDouble()) {
            epsilon = scanner.nextDouble();
            System.out.println("Epsilon loaded from " + filename + ": " + epsilon);
        }
    } catch (IOException e) {
        System.err.println("Failed to load epsilon: " + e.getMessage());
    }
}

        
}
