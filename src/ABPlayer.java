import java.util.ArrayList;
import java.util.List;

public class ABPlayer extends Player{
    
    // Max depth for game tree
    private static final int MAX_DEPTH = 5;
    
    /**
     * Constructor for Alpha Beta Player.
     * @param isRed True if red player, false otherwise
     */
    public ABPlayer(boolean isRed) {
        super(isRed);
    }

    /**
     * Evaluates current board state by assigning values to pieces on the board.
     * Red player gets positive values and black player gets negative.
     * Kings are worth 5 pts and regular pieces are worth 3 pts. 
     * @param board The current board
     * @return The accumulative score
     */
    private int evaluateBoard(Board board) {
        int score = 0;
        int redMoves = getAllValidMoves(board, true).size();
        int blackMoves = getAllValidMoves(board, false).size();
    
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece piece = board.getPiece(row, col);
                if (piece != null) {
                    int value = piece.isKing() ? 5 : 3;
                    
                    // Values capturing opponetn piece
                    if (canCapture(board, row, col)) {
                        value += 2;
                    }
                    // Pieces closer to being king get more value
                    if (!piece.isKing()) {
                        value += piece.isRed() ? (7 - row) * 0.1 : row * 0.1;
                    }
                    // Penalty if the piece can be capturedf
                    if (isInDanger(board, row, col, piece.isRed())) {
                        value -= 1.5;
                    }
                    score += piece.isRed() ? value : -value;
                }
            }
        }
    
        // Bonus for more valid mvoes
        score += 0.2 * (redMoves - blackMoves);
    
        return score;
    }
    
    /**
     * Checks if a piece on the board can be captured by opponent
     * @param board
     * @param row
     * @param col
     * @param isRed
     * @return
     */
    private boolean isInDanger(Board board, int row, int col, boolean isRed) {
        int direction = isRed ? -1 : 1;
        for (int dx : new int[]{direction}) {
            for (int dy : new int[]{1, -1}) {
                int attackerRow = row + dx;
                int attackerCol = col + dy;
                int landingRow = row - dx;
                int landingCol = col - dy;
    
                if (attackerRow < 0 || attackerRow >= 8 || attackerCol < 0 || attackerCol >= 8) continue;
                if (landingRow < 0 || landingRow >= 8 || landingCol < 0 || landingCol >= 8) continue;
    
                Piece attacker = board.getPiece(attackerRow, attackerCol);
                if (attacker != null && attacker.isRed() != isRed) {
                    if (board.isEmpty(landingRow, landingCol)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Checks if a piece can capture opponent
     * @param board
     * @param row
     * @param col
     * @return
     */
    private boolean canCapture(Board board, int row, int col) {
        Piece piece = board.getPiece(row, col);
        if (piece == null) return false;
    
        int[] directions = piece.isKing() ? new int[]{1, -1} : (piece.isRed() ? new int[]{1} : new int[]{-1});
    
        for (int dx : directions) {
            for (int dy : new int[]{1, -1}) {
                int midX = row + dx;
                int midY = col + dy;
                int endX = row + 2 * dx;
                int endY = col + 2 * dy;
    
                if (endX < 0 || endX >= 8 || endY < 0 || endY >= 8) continue;
                if (midX < 0 || midX >= 8 || midY < 0 || midY >= 8) continue;
    
                Piece midPiece = board.getPiece(midX, midY);
                if (midPiece != null && midPiece.isRed() != piece.isRed() && board.isEmpty(endX, endY)) {
                    return true;
                }
            }
        }
    
        return false;
    }
    

    /**
     * FInds and validates al possible moves for a player given board state.
     * @param board The current board
     * @param isRed True if red player, otherwise false
     * @return The list of all possible moves
     */
    private List<int[]> getAllValidMoves(Board board, boolean isRed) {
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
    
        // If jumps exist, take them
        return !jumpMoves.isEmpty() ? jumpMoves : regularMoves;
    }
    
    /**
     * Minimax algorithm with alpha beta pruning.
     * @param board The current board
     * @param depth Remaining depth
     * @param alpha The alpha value
     * @param beta The beta value
     * @param maxPlayer True if maximizing player, false otherwise
     * @return The best value of the board
     */
    private int minimaxABP(Board board, int depth, int alpha, int beta, boolean maxPlayer) {
        // Base case for when depth is reached or no moves left
        if (depth == 0 || !board.hasPieces(true) || !board.hasPieces(false)) {
            return evaluateBoard(board);
        }

        // Max player changes alpha
        if (maxPlayer) {
            // Set the best max value to -infinity
            int maxVal = Integer.MIN_VALUE;
            for (int[] move : getAllValidMoves(board, true)) {
                Board tempBoard = board.copy();
                tempBoard.movePiece(move[0], move[1], move[2], move[3], maxPlayer, true);
                // Call minimax on other player
                int val = minimaxABP(tempBoard, depth - 1, alpha, beta, false);
                maxVal = Math.max(maxVal, val);
                // Update alpha
                alpha = Math.max(maxVal, alpha);
                // Prune
                if (beta <= alpha) {
                    break;
                }
            }
            return maxVal;
        } else {
            int minVal = Integer.MAX_VALUE;
            for (int[] move : getAllValidMoves(board, false)) {
                Board tempBoard = board.copy();
                tempBoard.movePiece(move[0], move[1], move[2], move[3], maxPlayer, true);
                // Call minimax on other player
                int val = minimaxABP(tempBoard, depth - 1, alpha, beta, true);
                minVal = Math.min(minVal, val);
                // Update alpha
                beta = Math.min(minVal, beta);
                // Prune
                if (beta <= alpha) {
                    break;
                }
            } 
            return minVal;            
        }
    }

    public int[] getMove(Board board) {
        int[] bestMove = null;
        int bestValue = isRed() ? Integer.MIN_VALUE : Integer.MAX_VALUE;
        // Get all moves
        List<int[]> moves = getAllValidMoves(board, isRed());
        // Try each move
        for (int[] move : moves) {
            Board tempBoard = board.copy();
            tempBoard.movePiece(move[0], move[1], move[2], move[3], isRed(), true);
            int moveValue = minimaxABP(tempBoard, MAX_DEPTH, Integer.MIN_VALUE, Integer.MAX_VALUE, !isRed());
            // Update best move
            if ((isRed() && moveValue > bestValue) || (!isRed() && moveValue < bestValue)) {
                bestValue = moveValue;
                bestMove = move;
            }
        }
        return bestMove;
    }
}
