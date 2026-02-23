import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Scanner;

public class Trainer {

    private RLPlayer rlPlayer;
    private Player abPlayer;
    private int rlWins = 0;
    private int abWins = 0;
    private int rlWinsByNoPieces = 0;
    private int rlWinsByNoMoves = 0;
    private int abWinsByNoPieces = 0;
    private int abWinsByNoMoves = 0;    
    private int rlKingPromotions = 0;
    private int rlMoveDraw = 0;
    private int trainingGames = 100;

    /**
     * Constructor for the class, creates both players.
     */
    public Trainer() {
        rlPlayer = new RLPlayer(true);  
        // abPlayer = new RandomPlayer(false);   
        abPlayer = new ABPlayer(false);   
        // abPlayer = new SemiRandomPlayer(false);

    }

    /**
     * Plays rlPLayer against abPlayer to train
     */
    public void train() {
        for (int game = 1; game <= trainingGames; game++) {
            System.out.println(game);
            Board board = new Board();
            // ABPlayer goes first
            boolean isRedTurn = false;  
            int moveCount = 0;
            int moveLimit = 100;
    
            while (true) {
                // Copy board before move
                Board oldBoard = board.copy();  
                int[] move;
    
                if (isRedTurn) {
                    move = rlPlayer.getMove(board);
                } else {
                    move = abPlayer.getMove(board);
                }
    
                if (move == null) {
                    if (isRedTurn) {
                        // System.out.println("RLPlayer has no legal moves.");
                        abWins++;
                        abWinsByNoMoves++;
                    } else {
                        // System.out.println("ABPlayer has no legal moves.");
                        rlWins++;
                        rlWinsByNoMoves++;
                    }
                    break;
                }
    
                if (isRedTurn) {
                    // System.out.println("RLPlayer (Red) move: (" + move[0] + "," + move[1] + ") to (" + move[2] + "," + move[3] + ")");
                } else {
                    // System.out.println("ABPlayer (Black) move: (" + move[0] + "," + move[1] + ") to (" + move[2] + "," + move[3] + ")");
                }
    
                board.movePiece(move[0], move[1], move[2], move[3], isRedTurn, false);
                Board newBoard = board.copy(); 
    
                // Check for game over
                boolean rlLost = !board.hasPieces(true) || !board.hasLegalMoves(true);
                boolean rlWon = !board.hasPieces(false) || !board.hasLegalMoves(false);
                boolean gameOver = rlLost || rlWon;
                
                // Check for king promotion by comapreing old and new board
                if (isRedTurn) {
                    int oldKings = oldBoard.getRedKings();
                    int newKings = newBoard.getRedKings();
                    rlPlayer.kingPromotions += (newKings - oldKings);
                
                    double reward = rlPlayer.getReward(oldBoard, newBoard, true, rlWon);
                    rlPlayer.updateQ(oldBoard, move, newBoard, reward);
                }                
    
                if (gameOver) {
                    if (rlWon) {
                        rlWins++;
                        if (!board.hasPieces(false)) {
                            rlWinsByNoPieces++;
                        } else {
                            rlWinsByNoMoves++;
                        }
                    } else if (rlLost) {
                        abWins++;
                        if (!board.hasPieces(true)) {
                            abWinsByNoPieces++;
                        } else {
                            abWinsByNoMoves++;
                        }
                    }
                    break;
                }
                
                // Move limit to 100 because of loops - caused by chasing kings?
                moveCount++;
                if (moveCount >= moveLimit) {
                    System.out.println("Game " + game + ": move limit reached — ending as draw.");
                    rlMoveDraw++;
                    // No king chasing!
                    if (isRedTurn) {
                        double reward = -10.0;
                        rlPlayer.updateQ(oldBoard, move, newBoard, reward);
                    }
                    break;
                }

                isRedTurn = !isRedTurn;
            }
    
            // Count RLPlayer promotions and reset
            rlKingPromotions += rlPlayer.kingPromotions;
            rlPlayer.kingPromotions = 0;
    
            // Epsilon decay
            double decayRate = 0.99995;
            double minEpsilon = 0.05;
            if (rlPlayer.epsilon > minEpsilon) {
                rlPlayer.epsilon *= decayRate;
            }
    
            if (game % 1000 == 0) {
                System.out.printf("Training game %d completed. Epsilon: %.4f%n", game, rlPlayer.epsilon);
            }
        }
    
        System.out.println("Training complete.");
        System.out.println("=======Results=========");
        System.out.println("RLPlayer Wins: " + rlWins);
        System.out.println("   - by eliminating ABPlayer pieces: " + rlWinsByNoPieces);
        System.out.println("   - by trapping ABPlayer (no legal moves): " + rlWinsByNoMoves);
        System.out.println("ABPlayer Wins: " + abWins);
        System.out.println("   - by eliminating RLPlayer pieces: " + abWinsByNoPieces);
        System.out.println("   - by trapping RLPlayer (no legal moves): " + abWinsByNoMoves);
        System.out.println("Total Games:   " + (rlWins + abWins));
        System.out.println("Q-table size: " + rlPlayer.qTable.size());
        System.out.println("RLPlayer King Promotions: " + rlKingPromotions);
        System.out.println("RLPlayer Move Draws: " + rlMoveDraw);
    }
    
    private int loadTotalGames(String filename) {
        try (Scanner scanner = new Scanner(new File(filename))) {
            return scanner.hasNextInt() ? scanner.nextInt() : 0;
        } catch (IOException e) {
            System.out.println("No total games file found. Starting at 0.");
            return 0;
        }
    }

    private void saveTotalGames(String filename, int totalGames) {
        try (PrintWriter writer = new PrintWriter(new FileWriter(filename))) {
            writer.println(totalGames);
            System.out.println("Total games saved: " + totalGames);
        } catch (IOException e) {
            System.err.println("Failed to save total games: " + e.getMessage());
        }
    }


    public static void main(String[] args) {
        Trainer trainer = new Trainer();

        trainer.rlPlayer.loadQTableCSV("qtable.csv");
        trainer.rlPlayer.loadEpsilon("epsilon.txt");

        int priorTotal = trainer.loadTotalGames("games_played.txt");
        trainer.train();
        int newTotal = priorTotal + trainer.trainingGames;

        trainer.saveTotalGames("games_played.txt", newTotal);
        trainer.rlPlayer.saveQTableCSV("qtable.csv");
        trainer.rlPlayer.saveEpsilon("epsilon.txt");

        System.out.println("Total games played across all sessions: " + newTotal);
    }
   
    
}
