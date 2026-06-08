import java.util.ArrayList;
import java.util.List;

/**
 * Class for the board in checkers.
 * 
 * @author vzhao
 */
public class Board {
    private final Piece[][] board = new Piece[8][8];
    private int redKings = 0;
    private int blackKings = 0;
    private int redCaptures = 0;
    private int blackCaptures = 0;

    /**
     * Constructor for Board.
     */
    public Board() {
        setupBoard();
    }

    public Board(boolean skipSetup) {
        if (!skipSetup) {
            setupBoard();
        }
    }
    

    /**
     * Set up board for start of game.
     */
    private void setupBoard() {
        // Iterate through each cell of board 
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                // Only place pieces on "dark" cells on first and last 3 columns.
                if ((row + col) % 2 == 1) {
                    if (row < 3) {
                        board[row][col] = new Piece(true);
                    } else if (row > 4) {
                        board[row][col] = new Piece(false);
                    }
                }
            }
        }
    }

    /**
     * Method for moving a checkers piece.
     * @param startX The starting row.
     * @param startY The starting column.
     * @param endX The ending row.
     * @param endY The ending column.
     * @param isRedTurn Player turn.
     * @param isSim Simualted move or real move.
     * @return Array with row, col of final move.
     */
    public Integer[] movePiece(int startX, int startY, int endX, int endY, boolean isRedTurn, boolean isSim) {
        Integer[] finalMove = new Integer[]{null, null};
    
        if (!isValidMove(startX, startY, endX, endY, isRedTurn)) {
            return finalMove;
        }
    
        Piece piece = board[startX][startY];
    
        // Move piece
        board[endX][endY] = piece;
        board[startX][startY] = null;
    
        finalMove[0] = endX;
        finalMove[1] = endY;
    
        // Check for jump and remove opponent piece
        boolean isJump = Math.abs(startX - endX) == 2;
        if (isJump) {
            int jumpedX = Math.abs(startX + endX) / 2;
            int jumpedY = Math.abs(startY + endY) / 2;
            Piece captured = board[jumpedX][jumpedY];
    
            if (captured != null && !isSim) {
                // Only count and print for real moves
                if (isRedTurn) redCaptures++;
                else blackCaptures++;
    
                // System.out.println((isRedTurn ? "Red" : "Black") + " captured a piece at (" + jumpedX + ", " + jumpedY + ")");
            }
    
            board[jumpedX][jumpedY] = null;
    
            // Check if there are more possible jumps
            Integer[] nextJump = canJump(endX, endY);
            if (nextJump[0] != null) {
                finalMove = movePiece(endX, endY, nextJump[0], nextJump[1], isRedTurn, isSim);
                if (!isSim) {
                    // System.out.println((isRedTurn ? "Red" : "Black") +
                    //     " must continue jumping. Jumping to " + nextJump[0] + ", " + nextJump[1]);
                }
            }
        }
    
        // Promote to king if reaching the opposite end
        if (!isSim) {
            Piece endPiece = board[finalMove[0]][finalMove[1]];
            if (endPiece != null && !endPiece.isKing()) {
                boolean promote = (endPiece.isRed() && finalMove[0] == 7) || (!endPiece.isRed() && finalMove[0] == 0);
                if (promote) {
                    endPiece.promote();
                    if (endPiece.isRed()) {
                        redKings++;
                    } else {
                        blackKings++;
                    }
                    // System.out.println("========== " + (endPiece.isRed() ? "Red" : "Black") + " piece promoted to KING at (" + finalMove[0] + ", " + finalMove[1] + ")");
                }                
            }
        }

        return finalMove;
    }
    

    /**
     * Method checks if move is valid.
     * @param startX The starting row.
     * @param startY The starting column.
     * @param endX The ending row.
     * @param endY The ending column.
     * @param isRedTurn Player's turn.
     * @return The row, col of final move.
     */
    public boolean isValidMove(int startX, int startY, int endX, int endY, boolean isRedTurn) {
        // Check if x,y in bounds
        if (startX < 0 || startX >= 8 || startY < 0 || startY >= 8 ||
        endX < 0 || endX >= 8 || endY < 0 || endY >= 8) {
            return false; 
        }

        Piece piece = board[startX][startY];

        // Check if cells are empty
        if (piece == null || board[endX][endY] != null) {
            return false;
        }

        // Check piece ownership 
        if (piece.isRed() != isRedTurn) {
            return false;
        }

        // Set direction, red moves down (+1), black moves up (-1)
        int direction = (piece.isRed() ? 1 : -1);

        // Check for 1 step move
        if (Math.abs(startX - endX) == 1 && Math.abs(startY - endY) == 1) {
            if (piece.isKing() || (endX - startX == direction)) {
                return true;
            }
        }

        // Check for jump move 
        if (Math.abs(startX - endX) == 2 && Math.abs(startY - endY) == 2) {
            // Non-kings must jump in their forward direction
            if (!piece.isKing() && (endX - startX) != 2 * direction) {
                return false;
            }
            int jumpedX = (startX + endX) / 2;
            int jumpedY = (startY + endY) / 2;
            Piece jumpedPiece = board[jumpedX][jumpedY];

            // Check if jumped piece exists and belongs to other player
            if (jumpedPiece != null && jumpedPiece.isRed() != piece.isRed()) {
                return true;
            }
        }

        return false;
    }
    
    /**
     * Method checks if a piece and continue jumping.
     * @param x The starting row.
     * @param y The starting column.
     * @return The row, col for final move.
     */
    private Integer[] canJump(int x, int y) {
        Integer[] endXY = new Integer[]{null, null};

        Piece piece = board[x][y];
        if (piece == null) {
            return endXY;
        }

        // Directions to check for jump
        int[] directions;
        if (piece.isKing()) {
            // Kings can move up and down
            directions = new int[]{-1,1};
        } else if (piece.isRed()) {
            // Red moves down (1)
            directions = new int[]{1};
        } else {
            // Black moves up (-1)
            directions = new int[]{-1};
        }

        // Iterate through all possible directions and check for jump
        for (int dx : directions) {
            for (int dy : new int[]{1,-1}) {
                // x,y of piece being jumped over
                int midX = x + dx;
                int midY = y + dy;
                // x,y of destination
                int endX = x + 2 * dx;
                int endY = y + 2 * dy;
                // Check if jump is within bounds
                if (endX >= 0 && endX < 8 && endY >= 0 && endY < 8 &&
                    midX >= 0 && midX < 8 && midY >= 0 && midY < 8 &&
                    // Check if opponent piece is being jumped over and landing space is empty
                    board[midX][midY] != null && board[midX][midY].isRed() != piece.isRed() &&
                    board[endX][endY] == null) {
                        // Return next jump
                        endXY[0] = endX;
                        endXY[1] = endY;
                        return endXY;
                    }
            }
        }
        return endXY;
    }

    /**
     * Checks if board has pieces of a given color.
     * @param isRed Whether pieces to check is red.
     * @return True if pieces exist, false otherwise.
     */
    public boolean hasPieces(boolean isRed) {
        // Iterate thrugh board
        for (int row = 0; row < 8; row ++) {
            for (int col = 0; col < 8; col ++) {
                Piece piece = getPiece(row, col);
                if (piece != null && piece.isRed() == isRed) {
                    return true;
                }
            }
        }
        return false;
    } 
    
    /**
     * Method checks if player has legal moves left.
     * @param isRed Whether the player is red or black.
     * @return True if moves exist, false otherwise.
     */
    public boolean hasLegalMoves(boolean isRed) {
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece piece = getPiece(row, col);
                if (piece != null && piece.isRed() == isRed) {
                    if (canMove(piece, row, col)) {
                        return true;
                    }
                }
            }
        }
        return false; 
    }
    
    /**
     * Helper method to check if a piece has valid moves.
     * @param piece The piece to check.
     * @param row The row of the piece.
     * @param col The column of the piece.
     * @return True if valid moves exist, false otherwise.
     */
    private boolean canMove(Piece piece, int row, int col) {
        int[][] directions;

        if (piece.isKing()) {
            directions = new int[][]{{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
        } else if (piece.isRed()) {
            directions = new int[][]{{1, 1}, {1, -1}};
        } else {
            directions = new int[][]{{-1, 1}, {-1, -1}};
        }      

        for (int[] dir : directions) {
            int newRow = row + dir[0];
            int newCol = col + dir[1];

            if (isValidMove(row, col, newRow, newCol, piece.isRed())) {
            return true;
            }
        }
        // Check if there are valid jumps
        Integer[] jumpMove = canJump(row, col);
        return jumpMove[0] != null;
    }
    /**
     * Method returns piece given x any y position.
     * @param x The x position of a piece.
     * @param y The y position of a piece.
     * @return The piece at [x,y].
     */
    public Piece getPiece(int x, int y) {
        return board[x][y];
    }

    /**
     * Method returns true if cell is empty.
     * @param x The x position of a cell.
     * @param y The y position of a cell.
     * @return True if empty, else false.
     */
    public boolean isEmpty(int x, int y) {
        return board[x][y] == null;
    }

    /**
     * Makes a deep copy of current board.
     * @return The new board.
     */
    public Board copy() {
        Board deepCopyBoard = new Board(true);
    
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                if (this.board[row][col] != null) {
                    deepCopyBoard.board[row][col] = new Piece(this.board[row][col]);
                } else {
                    deepCopyBoard.board[row][col] = null;
                }
            }
        }
    
        deepCopyBoard.redCaptures = this.redCaptures;
        deepCopyBoard.blackCaptures = this.blackCaptures;
        deepCopyBoard.redKings = this.redKings;
        deepCopyBoard.blackKings = this.blackKings;
    
        return deepCopyBoard;
    }
    

    /**
     * Method prints out board.
     */
    public void printBoard() {
        // Print column numbers
        System.out.print("  ");
        for (int col = 0; col < 8; col++) {
            System.out.print(col + " ");
        }
        System.out.println(); 
    
        for (int row = 0; row < 8; row++) {
            // Print row number
            System.out.print(row + " ");
    
            for (int col = 0; col < 8; col++) {
                if (board[row][col] == null) {
                    System.out.print(". "); 
                } else if (board[row][col].isRed()) {
                    System.out.print(board[row][col].isKing() ? "R " : "r ");
                } else {
                    System.out.print(board[row][col].isKing() ? "B " : "b ");
                }
            }
            System.out.println(); 
        }
    }

    public int getRedCaptures() {
        return redCaptures;
    }
    
    public int getBlackCaptures() {
        return blackCaptures;
    }
    
    public int getRedKings() {
        return redKings;
    }
    
    public int getBlackKings() {
        return blackKings;
    }

    /**
     * Returns all valid moves for the given player as {startRow, startCol, endRow, endCol}.
     * @param isRed True for the red player, false for black.
     * @return List of valid moves.
     */
    public List<int[]> getValidMoves(boolean isRed) {
        List<int[]> moves = new ArrayList<>();
        int[] deltas = {-2, -1, 1, 2};
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece piece = board[row][col];
                if (piece == null || piece.isRed() != isRed) continue;
                for (int dr : deltas) {
                    for (int dc : deltas) {
                        if (Math.abs(dr) != Math.abs(dc)) continue; // must be diagonal
                        int endRow = row + dr;
                        int endCol = col + dc;
                        if (isValidMove(row, col, endRow, endCol, isRed)) {
                            moves.add(new int[]{row, col, endRow, endCol});
                        }
                    }
                }
            }
        }
        return moves;
    }

}
