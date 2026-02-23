import java.util.Scanner;

/**
 * Class for checkers game logic and flow.
 * 
 * @author vzhao
 */
public class App {
    private Board board;
    private ABPlayer redPlayer;
    // private Player blackPlayer;
    private boolean isRedTurn;
    private final Scanner scanner = new Scanner(System.in);

    /**
     * Method initializes board and players for a checkers game.
     */
    public void setupGame() {
        board = new Board();
        redPlayer = new ABPlayer(true);
        // blackPlayer = new Player(false);
        isRedTurn = false;
    }

    /**
     * Method prints out board and starts a game of checkers.
     */
    public void playGame() {

        // print board
        // ask user for move
        // validate move
        // upodate board/ move piece
        // check for promotion
        // check if game over
        // switch turns
        // repeart
        while (true) {
            board.printBoard();

            if (isRedTurn) {
                int[] move = redPlayer.getMove(board);
                
                // Validate move
                Integer[] pieceMoved = board.movePiece(move[0], move[1], move[2], move[3], isRedTurn, false);
                if (pieceMoved[0] == null) {
                    System.out.println("Invalid move! Please try again.");
                    continue;
                }

                System.out.println("Red moved from (" + move[0] + ", " + move[1] + ") to ("+ move[2] + ", " + move[3] + ")");
                System.out.println("Total Captures | Red: " + board.getRedCaptures() + " | Black: " + board.getBlackCaptures());


                // Check for promotion
                // Piece movedPiece = board.getPiece(pieceMoved[0], pieceMoved[1]);
                // // System.out.println(pieceMoved[0] + ", " + pieceMoved[1]);
                // System.out.println("----------------------------------------------------------------------");
                // if (movedPiece != null && movedPiece.isRed() == isRedTurn && (pieceMoved[0] == 0 || pieceMoved[0] == 7)) {
                //     movedPiece.promote();
                //     System.out.println("Red's piece has been promoted to king.");
                // }

                // Check if game is over
                if (checkWinCondition()) {
                    System.out.println((isRedTurn ? "Red wins!" : "Black wins!"));
                    break;
                }
                switchTurn();
            } else {
                // Ask user for move
                System.out.println(isRedTurn ? "Red's turn (F to forfeit): \nEnter move (startX startY endX endY) ": 
                    "Black" + "'s turn (F to forfeit): \nEnter move (startX startY endX endY) ");
                String input = scanner.nextLine().trim();

                // Handle forfeit and end game.
                if (input.equalsIgnoreCase("F")) {
                    System.out.println(isRedTurn ? "Red has forfeited. Black wins!" : "Black has forfeited. Red wins!");
                    break;
                } 

                // Parse input
                String[] coords = input.split(" ");
                // Validate input length and data type
                if (coords.length != 4) {
                    System.out.println("Invalid input! Please try again (startX startY endX endY).");
                    continue;
                }

                int startX, startY, endX, endY;

                try {
                    startX = Integer.parseInt(coords[0]);
                    startY = Integer.parseInt(coords[1]);
                    endX = Integer.parseInt(coords[2]);
                    endY = Integer.parseInt(coords[3]);
                } catch (NumberFormatException e) {
                    System.out.println("Invalid input! Please try again and make sure values are numbers.");
                    continue;
                }

                // System.out.println("You enetered: " + input);

                // Validate move
                Integer[] pieceMoved = board.movePiece(startX, startY, endX, endY, isRedTurn, false);
                if (pieceMoved[0] == null) {
                    System.out.println("Invalid move! Please try again.");
                    continue;
                }

                System.out.println("Black moved from (" + startX + ", " + startY + ") to ("+ endX + ", " + endY + ")");
                System.out.println("Total Captures | Red: " + board.getRedCaptures() + " | Black: " + board.getBlackCaptures());

                // // Check for promotion
                // Piece movedPiece = board.getPiece(pieceMoved[0], pieceMoved[1]);
                // // System.out.println(pieceMoved[0] + ", " + pieceMoved[1]);
                // System.out.println("----------------------------------------------------------------------");
                // if (movedPiece != null && movedPiece.isRed() == isRedTurn && (pieceMoved[0] == 0 || pieceMoved[0] == 7)) {
                //     movedPiece.promote();
                //     System.out.println("Yay! Your piece has been promoted to king.");
                // }

                // Check if game is over
                if (checkWinCondition()) {
                    System.out.println((isRedTurn ? "Red wins!" : "Black wins!"));
                    break;
                }
                switchTurn();
            }
        }
        scanner.close();
    }

    /**
     * Method switches players' turns.
     */
    public void switchTurn() {
        isRedTurn = !isRedTurn;
    }

    /**
     * Method checks if win conditions are met.
     * @return True if a win condition is met, false otherwise.
     */
    public boolean checkWinCondition() {
        // Check if players has no pieces left
        boolean redHasPieces = board.hasPieces(true);
        boolean blackHasPieces = board.hasPieces(false);

        if (!redHasPieces) {
            System.out.println("Black wins! Red has no pieces left.");
            return true;
        } 
        if (!blackHasPieces) {
            System.out.println("Red wins! Black has no pieces left.");
            return true;
        }

        // // Check if one player has no legal moves left
        // boolean redHasMoves = board.hasLegalMoves(true);
        // boolean blackHasMoves = board.hasLegalMoves(false);

        // if (!redHasMoves) {
        //     System.out.println("Black wins! Red has no legal moves left.");
        //     return true;
        // } 
        // if (!blackHasMoves) {
        //     System.out.println("Red wins! Black has no legal moves left.");
        //     return true;
        // }
        // No win conditions met, continue game
        return false; 
    }


    public static void main(String[] args) throws Exception {
        App game = new App();
        game.setupGame();
        game.playGame();
    }
}
